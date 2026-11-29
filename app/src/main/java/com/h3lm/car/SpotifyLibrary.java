package com.h3lm.car;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** OAuth PKCE public client; no client secret. Token material stays in process memory. */
final class SpotifyLibrary {
    private static final String REDIRECT="http://127.0.0.1:8765/callback";
    private static volatile String access="", refresh="", client="";
    private static volatile long expires;
    private static final java.util.concurrent.ExecutorService io=java.util.concurrent.Executors.newSingleThreadExecutor();
    static boolean connected(){return !access.isEmpty()||!refresh.isEmpty();}
    static void disconnect(){access="";refresh="";client="";expires=0;}
    static void connect(Activity activity,String id,java.util.function.Consumer<String> result){
        if(!id.matches("[a-fA-F0-9]{32}")){result.accept("Nieprawidłowy Client ID.");return;}
        io.execute(()->{try(ServerSocket server=new ServerSocket()){server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),8765));server.setSoTimeout(120000);
            String verifier=random(),state=random(),challenge=Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)),Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);
            Uri url=Uri.parse("https://accounts.spotify.com/authorize").buildUpon().appendQueryParameter("client_id",id).appendQueryParameter("response_type","code").appendQueryParameter("redirect_uri",REDIRECT).appendQueryParameter("code_challenge_method","S256").appendQueryParameter("code_challenge",challenge).appendQueryParameter("state",state).appendQueryParameter("scope","user-library-read playlist-read-private playlist-read-collaborative user-modify-playback-state").build();
            activity.runOnUiThread(()->{try{activity.startActivity(new Intent(Intent.ACTION_VIEW,url));}catch(Exception e){result.accept("Brak przeglądarki.");}});
            String code=null;long end=System.currentTimeMillis()+120000;while(System.currentTimeMillis()<end&&code==null){server.setSoTimeout((int)Math.max(1,end-System.currentTimeMillis()));try(Socket socket=server.accept()){socket.setSoTimeout(5000);BufferedReader in=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.US_ASCII));String first=in.readLine();if(first==null||first.length()>8192)continue;String[] parts=first.split(" ");Uri uri=parts.length>=2?Uri.parse(parts[1]):null;boolean valid=uri!=null&&"/callback".equals(uri.getPath())&&state.equals(uri.getQueryParameter("state"));if(valid)code=uri.getQueryParameter("code");String body=code!=null?"Spotify authorization received. Return to H3LM.":"Authorization not accepted.";socket.getOutputStream().write(("HTTP/1.1 "+(code!=null?"200 OK":"400 Bad Request")+"\r\nContent-Type: text/plain; charset=UTF-8\r\nContent-Length: "+body.getBytes(StandardCharsets.UTF_8).length+"\r\nConnection: close\r\n\r\n"+body).getBytes(StandardCharsets.UTF_8));if(valid&&code==null)throw new IOException("Odmowa autoryzacji");}}
            if(code==null)throw new IOException("Brak odpowiedzi");JSONObject tokens=token("grant_type=authorization_code&client_id="+enc(id)+"&code="+enc(code)+"&redirect_uri="+enc(REDIRECT)+"&code_verifier="+enc(verifier));client=id;save(tokens);activity.runOnUiThread(()->result.accept("Spotify połączone."));
        }catch(Exception e){activity.runOnUiThread(()->result.accept("Nie udało się połączyć Spotify. Sprawdź Client ID, adres przekierowania i dostęp konta."));}});
    }
    private static String random(){byte[] b=new byte[32];new SecureRandom().nextBytes(b);return Base64.encodeToString(b,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);}
    private static String enc(String s)throws Exception{return URLEncoder.encode(s,"UTF-8");}
    private static JSONObject token(String body)throws Exception{return request("https://accounts.spotify.com/api/token","POST",body,"application/x-www-form-urlencoded",null);}
    private static synchronized void save(JSONObject t)throws Exception{access=t.getString("access_token");refresh=t.optString("refresh_token",refresh);expires=System.currentTimeMillis()+t.optLong("expires_in",3600)*1000L-30000;}
    private static synchronized String tokenValue()throws Exception{if(System.currentTimeMillis()>=expires){if(refresh.isEmpty())throw new IOException("Zaloguj się ponownie");save(token("grant_type=refresh_token&client_id="+enc(client)+"&refresh_token="+enc(refresh)));}return access;}
    static JSONObject page(int tab,int offset)throws Exception{String endpoint=tab==1?"albums":tab==2?"playlists":"tracks";return request("https://api.spotify.com/v1/me/"+endpoint+"?limit=20&offset="+offset,"GET",null,null,tokenValue());}
    static void play(String uri)throws Exception{if(!uri.matches("spotify:(album|playlist|track):[A-Za-z0-9]+"))throw new IOException("Nieprawidłowy utwór");JSONObject body=new JSONObject();if(uri.startsWith("spotify:track:"))body.put("uris",new JSONArray().put(uri));else body.put("context_uri",uri);request("https://api.spotify.com/v1/me/player/play","PUT",body.toString(),"application/json",tokenValue());}
    private static JSONObject request(String url,String method,String body,String type,String token)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(12000);c.setRequestMethod(method);if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type",type);try(OutputStream out=c.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}}
        try{int status=c.getResponseCode();if(status==204)return new JSONObject();if(status!=200)throw new IOException("Spotify HTTP "+status);try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>3000000)throw new IOException();}return new JSONObject(out.toString("UTF-8"));}}finally{c.disconnect();}
    }
}
