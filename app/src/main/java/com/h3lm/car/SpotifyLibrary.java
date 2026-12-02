package com.h3lm.car;

import android.app.Activity;
import android.content.Intent;
import android.content.Context;
import android.net.Uri;
import android.util.Base64;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** OAuth PKCE public client. Session encrypted with a device-bound Android Keystore key. */
final class SpotifyLibrary {
    private static final String REDIRECT="http://127.0.0.1:8765/callback";
    private static volatile String access="", refresh="", client="";
    private static volatile long expires;
    private static Context context;
    private static boolean restored;private static final java.util.concurrent.atomic.AtomicBoolean authorizing=new java.util.concurrent.atomic.AtomicBoolean();
    private static final String KEY_ALIAS="h3lm_spotify_session_v1";
    private static final java.util.concurrent.ExecutorService io=java.util.concurrent.Executors.newSingleThreadExecutor();
    static boolean connected(){return !access.isEmpty()||!refresh.isEmpty();}
    static String clientId(){return client;}
    static synchronized void disconnect(){access="";refresh="";client="";expires=0;if(context!=null)context.getSharedPreferences("h3lm_spotify_session",Context.MODE_PRIVATE).edit().clear().apply();}
    private static SecretKey storageKey()throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);java.security.Key existing=ks.getKey(KEY_ALIAS,null);if(existing instanceof SecretKey)return (SecretKey)existing;KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());return generator.generateKey();}
    static synchronized void restore(Context c){context=c.getApplicationContext();if(restored)return;restored=true;try{android.content.SharedPreferences p=context.getSharedPreferences("h3lm_spotify_session",Context.MODE_PRIVATE);String data=p.getString("encrypted","");if(data.isEmpty())return;Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,storageKey(),new GCMParameterSpec(128,Base64.decode(p.getString("iv",""),Base64.NO_WRAP)));JSONObject t=new JSONObject(new String(cipher.doFinal(Base64.decode(data,Base64.NO_WRAP)),StandardCharsets.UTF_8));access=t.optString("access");refresh=t.optString("refresh");client=t.optString("client");expires=t.optLong("expires");}catch(Exception e){disconnect();}}
    private static void persist()throws Exception{if(context==null)return;JSONObject t=new JSONObject().put("access",access).put("refresh",refresh).put("client",client).put("expires",expires);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,storageKey());byte[] data=cipher.doFinal(t.toString().getBytes(StandardCharsets.UTF_8));if(!context.getSharedPreferences("h3lm_spotify_session",Context.MODE_PRIVATE).edit().putString("encrypted",Base64.encodeToString(data,Base64.NO_WRAP)).putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).commit())throw new IOException("Nie udało się zapisać sesji Spotify");}
    static void connect(Activity activity,String id,java.util.function.Consumer<String> result){
        restore(activity);
        if(!id.matches("[a-fA-F0-9]{32}")){result.accept("Nieprawidłowy Client ID.");return;}
        if(!authorizing.compareAndSet(false,true)){result.accept("Autoryzacja już trwa. Wróć do otwartej strony Spotify.");return;}
        io.execute(()->{try(ServerSocket server=new ServerSocket()){server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),8765));server.setSoTimeout(120000);
            String verifier=random(),state=random(),challenge=Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)),Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);
            Uri url=Uri.parse("https://accounts.spotify.com/authorize").buildUpon().appendQueryParameter("client_id",id).appendQueryParameter("response_type","code").appendQueryParameter("redirect_uri",REDIRECT).appendQueryParameter("code_challenge_method","S256").appendQueryParameter("code_challenge",challenge).appendQueryParameter("state",state).appendQueryParameter("scope","app-remote-control user-library-read playlist-read-private playlist-read-collaborative user-modify-playback-state user-read-playback-state user-read-currently-playing").build();
            activity.runOnUiThread(()->{try{activity.startActivity(new Intent(Intent.ACTION_VIEW,url));}catch(Exception e){result.accept("Brak przeglądarki.");}});
            String code=null;long end=System.currentTimeMillis()+120000;while(System.currentTimeMillis()<end&&code==null){server.setSoTimeout((int)Math.max(1,end-System.currentTimeMillis()));try(Socket socket=server.accept()){socket.setSoTimeout(5000);BufferedReader in=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.US_ASCII));String first=in.readLine();if(first==null||first.length()>8192)continue;String[] parts=first.split(" ");Uri uri=parts.length>=2?Uri.parse(parts[1]):null;boolean valid=uri!=null&&"/callback".equals(uri.getPath())&&state.equals(uri.getQueryParameter("state"));if(valid)code=uri.getQueryParameter("code");String body=code!=null?"Spotify authorization received. Return to H3LM.":"Authorization not accepted.";socket.getOutputStream().write(("HTTP/1.1 "+(code!=null?"200 OK":"400 Bad Request")+"\r\nContent-Type: text/plain; charset=UTF-8\r\nContent-Length: "+body.getBytes(StandardCharsets.UTF_8).length+"\r\nConnection: close\r\n\r\n"+body).getBytes(StandardCharsets.UTF_8));if(valid&&code==null)throw new IOException("Odmowa autoryzacji");}}
            if(code==null)throw new IOException("Brak odpowiedzi");JSONObject tokens=token("grant_type=authorization_code&client_id="+enc(id)+"&code="+enc(code)+"&redirect_uri="+enc(REDIRECT)+"&code_verifier="+enc(verifier));synchronized(SpotifyLibrary.class){client=id;refresh="";save(tokens);}activity.runOnUiThread(()->result.accept("Spotify połączone."));
        }catch(Exception e){String msg=e instanceof java.net.SocketTimeoutException?"Spotify: brak odpowiedzi przeglądarki (120 s).":e instanceof ApiError?"Spotify Web API: HTTP "+((ApiError)e).status:"Spotify: "+e.getClass().getSimpleName()+". Sprawdź Client ID i przekierowanie.";activity.runOnUiThread(()->result.accept(msg));}finally{authorizing.set(false);}});
    }
    private static String random(){byte[] b=new byte[32];new SecureRandom().nextBytes(b);return Base64.encodeToString(b,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);}
    private static String enc(String s)throws Exception{return URLEncoder.encode(s,"UTF-8");}
    private static JSONObject token(String body)throws Exception{return request("https://accounts.spotify.com/api/token","POST",body,"application/x-www-form-urlencoded",null);}
    private static synchronized void save(JSONObject t)throws Exception{access=t.getString("access_token");String next=t.optString("refresh_token","");if(!next.isEmpty())refresh=next;expires=System.currentTimeMillis()+t.optLong("expires_in",3600)*1000L-30000;persist();}
    private static synchronized String tokenValue()throws Exception{if(access.isEmpty()||System.currentTimeMillis()>=expires){if(refresh.isEmpty())throw new IOException("Zaloguj się ponownie");try{save(token("grant_type=refresh_token&client_id="+enc(client)+"&refresh_token="+enc(refresh)));}catch(ApiError e){if(e.status==400||e.status==401)disconnect();throw e;}}return access;}
    private static JSONObject api(String path,String method,String body)throws Exception{String url="https://api.spotify.com/v1/"+path;String token=tokenValue();try{return request(url,method,body,body==null?null:"application/json",token);}catch(ApiError e){if(e.status!=401)throw e;synchronized(SpotifyLibrary.class){if(access.equals(token))expires=0;}return request(url,method,body,body==null?null:"application/json",tokenValue());}}
    static JSONObject savedPlaylists(int offset)throws Exception{return api("me/playlists?limit=20&offset="+offset,"GET",null);}
    static JSONObject savedTracks(int offset)throws Exception{return api("me/tracks?limit=20&offset="+offset,"GET",null);}
    static JSONObject page(int tab,int offset)throws Exception{return tab==2?savedPlaylists(offset):tab==1?api("me/albums?limit=20&offset="+offset,"GET",null):savedTracks(offset);}
    static JSONObject search(String query)throws Exception{return api("search?q="+enc(query)+"&type=track%2Cplaylist&limit=10","GET",null);}
    static JSONObject profile()throws Exception{return api("me","GET",null);}
    static JSONObject children(String uri,int offset)throws Exception{if(!uri.matches("spotify:(album|playlist):[A-Za-z0-9]+"))throw new IOException("Nieprawidłowa kolekcja");String[] part=uri.split(":");return api((part[1].equals("album")?"albums/"+part[2]+"/tracks":"playlists/"+part[2]+"/items")+"?limit=20&offset="+offset,"GET",null);}
    static void play(String uri)throws Exception{if(!uri.matches("spotify:(album|playlist|track):[A-Za-z0-9]+"))throw new IOException("Nieprawidłowy utwór");JSONObject body=new JSONObject();if(uri.startsWith("spotify:track:"))body.put("uris",new JSONArray().put(uri));else body.put("context_uri",uri);api("me/player/play","PUT",body.toString());}
    static final class ApiError extends IOException{final int status;ApiError(int s){super("Spotify HTTP "+s);status=s;}}
    private static JSONObject request(String url,String method,String body,String type,String token)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(12000);c.setRequestMethod(method);if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type",type);try(OutputStream out=c.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}}
        try{int status=c.getResponseCode();if(status==204)return new JSONObject();if(status!=200)throw new ApiError(status);try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>3000000)throw new IOException();}return new JSONObject(out.toString("UTF-8"));}}finally{c.disconnect();}
    }
}
