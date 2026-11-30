package com.h3lm.car;

import android.app.Service;
import android.content.Intent;
import android.os.*;
import com.google.android.libraries.mapsplatform.turnbyturn.TurnByTurnManager;
import com.google.android.libraries.mapsplatform.turnbyturn.model.NavInfo;

/** Receives the documented Google Navigation turn-by-turn feed inside this app. */
public final class NavFeedService extends Service {
    private static NavInfo latest;
    private static long received;
    private Messenger messenger;
    static void reset(){latest=null;received=0;}
    static NavInfo current(){return SystemClock.elapsedRealtime()-received<=5000?latest:null;}
    @Override public void onCreate(){
        super.onCreate();
        TurnByTurnManager manager=TurnByTurnManager.createInstance();
        messenger=new Messenger(new Handler(Looper.getMainLooper(),msg->{
            if(msg.what!=TurnByTurnManager.MSG_NAV_INFO)return false;
            try{latest=manager.readNavInfoFromBundle(msg.getData());received=SystemClock.elapsedRealtime();}catch(RuntimeException e){reset();}
            return true;
        }));
    }
    @Override public IBinder onBind(Intent intent){return messenger.getBinder();}
    @Override public void onDestroy(){reset();super.onDestroy();}
}
