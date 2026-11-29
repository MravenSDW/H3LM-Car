package com.h3lm.car;

import android.app.Activity;
import android.location.Location;
import android.view.View;
import android.widget.FrameLayout;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.libraries.navigation.*;

/** The official Navigation SDK provides both Google map and guidance. */
final class GoogleNavigation {
    private static String installedKey;
    private final Activity activity;
    private final FrameLayout frame;
    private final View fallback;
    private final java.util.function.Consumer<String> message;
    private NavigationView view;
    private Navigator navigator;
    private GoogleMap map;
    private boolean started,resumed,closed,guiding;
    private boolean voice=true;private String state="Mapa awaryjna";
    GoogleNavigation(Activity activity,FrameLayout frame,View fallback,java.util.function.Consumer<String> message){this.activity=activity;this.frame=frame;this.fallback=fallback;this.message=message;}
    void init(String key,boolean night){
        if(key==null||key.trim().isEmpty()||closed)return;state="Łączenie z Google…";
        try{
            if(installedKey==null){NavigationApi.setApiKey(key);installedKey=key;}
            else if(!installedKey.equals(key)){state="Wymagane ponowne uruchomienie";message.accept("Aby zmienić klucz Google, zamknij i uruchom H3LM ponownie.");return;}
            NavigationApi.getNavigator(activity,new NavigationApi.NavigatorListener(){
                @Override public void onNavigatorReady(Navigator n){if(closed||activity.isFinishing())return;navigator=n;try{view=new NavigationView(activity);view.onCreate(null);view.setNavigationUiEnabled(false);view.setForceNightMode(night?ForceNightMode.FORCE_NIGHT:ForceNightMode.FORCE_DAY);frame.addView(view,0,new FrameLayout.LayoutParams(-1,-1));if(started)view.onStart();if(resumed)view.onResume();view.getMapAsync(g->{if(closed)return;map=g;state="Google Maps aktywne";fallback.setVisibility(View.GONE);if(activity.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED)g.setMyLocationEnabled(true);g.getUiSettings().setZoomControlsEnabled(false);g.getUiSettings().setMyLocationButtonEnabled(false);view.setRecenterButtonEnabled(false);});}catch(Exception ex){message.accept("Nie można uruchomić mapy Google; pozostaje mapa awaryjna.");closeView();}}
                @Override public void onError(int code){if(!closed){state="Google: błąd "+code;message.accept("Google Navigation niedostępna (kod "+code+"). Sprawdź klucz, billing i usługi Google Play.");}}
            });
        }catch(Exception|LinkageError ex){state="Google niedostępne";message.accept("Google Navigation niedostępna. Pozostaje mapa awaryjna.");}
    }
    String status(){return state;}
    boolean ready(){return navigator!=null&&map!=null&&!closed;}
    void night(boolean enabled){if(view!=null)view.setForceNightMode(enabled?ForceNightMode.FORCE_NIGHT:ForceNightMode.FORCE_DAY);}
    void voice(boolean enabled){voice=enabled;if(navigator!=null)navigator.setAudioGuidance(enabled?Navigator.AudioGuidance.VOICE_ALERTS_AND_GUIDANCE:Navigator.AudioGuidance.SILENT);}
    void zoom(int delta){if(map!=null)map.animateCamera(CameraUpdateFactory.zoomBy(delta));}
    private void followHeading(){if(map!=null && activity.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED){try{map.followMyLocation(GoogleMap.CameraPerspective.TILTED);}catch(SecurityException ex){message.accept("Google: brak dostępu do lokalizacji.");}}}
    void recenter(Location p){if(map!=null&&guiding)followHeading();else center(p);}
    void center(Location p){if(map!=null&&p!=null&&!guiding)map.animateCamera(CameraUpdateFactory.newLatLng(new LatLng(p.getLatitude(),p.getLongitude())));}
    void destination(double lat,double lon){if(!ready())return;try{Waypoint point=Waypoint.builder().setLatLng(lat,lon).build();navigator.setDestination(point).setOnResultListener(status->{if(closed)return;if(status==Navigator.RouteStatus.OK){view.setNavigationUiEnabled(true);view.setSpeedometerEnabled(true);view.setSpeedLimitIconEnabled(true);voice(voice);navigator.startGuidance();guiding=true;followHeading();}else message.accept("Google: nie udało się obliczyć trasy ("+status+").");});}catch(Exception e){message.accept("Google: nie można rozpocząć prowadzenia.");}}
    void clear(){if(navigator!=null&&guiding){navigator.stopGuidance();navigator.clearDestinations();guiding=false;if(view!=null)view.setNavigationUiEnabled(false);}}
    void start(){started=true;if(view!=null)view.onStart();}
    void resume(){resumed=true;if(view!=null)view.onResume();}
    void pause(){resumed=false;if(view!=null)view.onPause();}
    void stop(){started=false;if(view!=null)view.onStop();}
    private void closeView(){if(view!=null){frame.removeView(view);view.onDestroy();view=null;}fallback.setVisibility(View.VISIBLE);map=null;}
    void destroy(){closed=true;clear();closeView();}
}
