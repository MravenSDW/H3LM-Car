package com.h3lm.car;

import android.app.Activity;
import android.graphics.Bitmap;
import com.spotify.android.appremote.api.*;
import com.spotify.protocol.types.*;
import java.util.function.Consumer;

/** Public Spotify App Remote API; no private endpoints or session impersonation. */
final class SpotifyRemote {
    private SpotifyAppRemote remote;
    private boolean closed, connecting;
    boolean ready(){return remote!=null&&remote.isConnected();}
    void connect(Activity activity,String client,Runnable success,Consumer<String> failure){
        connect(activity,client,true,success,failure);
    }
    void connect(Activity activity,String client,boolean prompt,Runnable success,Consumer<String> failure){
        if(ready()){success.run();return;}
        if(connecting)return;
        if(!client.matches("[a-fA-F0-9]{32}")){failure.accept("Najpierw skonfiguruj Client ID Spotify.");return;}
        connecting=true;
        ConnectionParams params=new ConnectionParams.Builder(client)
            .setRedirectUri("http://127.0.0.1:8765/callback").showAuthView(prompt).build();
        SpotifyAppRemote.connect(activity,params,new Connector.ConnectionListener(){
            private boolean wasConnected;
            @Override public void onConnected(SpotifyAppRemote value){
                connecting=false;
                if(closed){SpotifyAppRemote.disconnect(value);return;}
                wasConnected=true;remote=value;activity.runOnUiThread(success);
            }
            @Override public void onFailure(Throwable error){
                connecting=false;remote=null;
                if(!closed&&!wasConnected)activity.runOnUiThread(()->failure.accept(error.getClass().getSimpleName()));
            }
        });
    }
    void browse(ListItem parent,int offset,Consumer<ListItems> success,Consumer<String> failure){
        if(!ready()){failure.accept("Połącz aplikację Spotify.");return;}
        var call=parent==null?remote.getContentApi().getRecommendedContentItems(ContentApi.ContentType.AUTOMOTIVE):remote.getContentApi().getChildrenOfItem(parent,20,offset);
        call.setResultCallback(success::accept);call.setErrorCallback(e->failure.accept(e.getClass().getSimpleName()));
    }
    void play(ListItem item,Runnable success,Consumer<String> failure){
        if(!ready()){failure.accept("Spotify rozłączone.");return;}
        var call=remote.getContentApi().playContentItem(item);
        call.setResultCallback(v->success.run());call.setErrorCallback(e->failure.accept(e.getClass().getSimpleName()));
    }
    void playUri(String uri,Runnable success,Consumer<String> failure){
        if(!ready()){failure.accept("Spotify rozłączone.");return;}
        var call=remote.getPlayerApi().play(uri);
        call.setResultCallback(v->success.run());call.setErrorCallback(e->failure.accept(e.getClass().getSimpleName()));
    }
    void image(ListItem item,Consumer<Bitmap> result){
        if(!ready()||item.imageUri==null)return;
        remote.getImagesApi().getImage(item.imageUri).setResultCallback(result::accept);
    }
    void close(){closed=true;if(remote!=null)SpotifyAppRemote.disconnect(remote);remote=null;}
    void disconnect(){if(remote!=null)SpotifyAppRemote.disconnect(remote);remote=null;}
}
