package com.h3lm.car;

import android.app.Activity;
import android.location.Location;
import android.view.View;
import android.widget.FrameLayout;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.CameraPosition;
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
    private boolean started,resumed,closed,guiding,compact=true,pending,customPanel,customManeuver,feedRegistered,renderVisible=true,viewStarted,viewResumed;
    private int routeGeneration;private boolean initializing;
    private Location position;
    private Runnable changed=()->{};
    private Runnable gesture=()->{};
    private boolean voice=true;private String state="Mapa awaryjna";
    private final Navigator.ArrivalListener arrival;
    GoogleNavigation(Activity activity,FrameLayout frame,View fallback,java.util.function.Consumer<String> message){this.activity=activity;this.frame=frame;this.fallback=fallback;this.message=message;arrival=event->{if(event.isFinalDestination()&&guiding){clear();this.message.accept("Dotarłeś do celu.");}};}
    void init(String key,boolean night){
        if(key==null||key.trim().isEmpty()||closed||initializing||ready())return;initializing=true;state="Łączenie z Google…";
        try{
            if(installedKey==null){NavigationApi.setApiKey(key);installedKey=key;}
            else if(!installedKey.equals(key)){initializing=false;state="Wymagane ponowne uruchomienie";message.accept("Aby zmienić klucz Google, zamknij i uruchom H3LM ponownie.");return;}
            NavigationApi.getNavigator(activity,new NavigationApi.NavigatorListener(){
                @Override public void onNavigatorReady(Navigator n){initializing=false;if(closed||activity.isFinishing()||activity.isDestroyed())return;navigator=n;try{view=new NavigationView(activity);view.onCreate(null);view.setNavigationUiEnabled(false);view.setForceNightMode(night?ForceNightMode.FORCE_NIGHT:ForceNightMode.FORCE_DAY);frame.addView(view,0,new FrameLayout.LayoutParams(-1,-1));syncLifecycle();view.getMapAsync(g->{if(closed||activity.isDestroyed()||view==null)return;map=g;state="Google Maps aktywne";fallback.setVisibility(View.GONE);if(activity.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED)try{g.setMyLocationEnabled(true);}catch(SecurityException ignored){}g.setBuildingsEnabled(false);g.getUiSettings().setZoomControlsEnabled(false);g.getUiSettings().setMyLocationButtonEnabled(false);updateControls();if(position!=null)center(position);else{g.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(0,0),2));if(renderVisible)followHeading();}changed.run();});}catch(Exception|LinkageError ex){state="Mapa Google niedostępna";message.accept("Nie można uruchomić mapy Google; pozostaje mapa awaryjna.");closeView();changed.run();}}
                @Override public void onError(int code){initializing=false;if(!closed){state="Google: błąd "+code;message.accept("Google Navigation niedostępna (kod "+code+"). Sprawdź klucz, billing i usługi Google Play.");}}
            });
        }catch(Exception|LinkageError ex){initializing=false;state="Google niedostępne";message.accept("Google Navigation niedostępna. Pozostaje mapa awaryjna.");}
    }
    String status(){return state;}
    boolean ready(){return navigator!=null&&map!=null&&!closed;}
    boolean guiding(){return guiding||pending;}
    void onChanged(Runnable r){changed=r;}
    void onGesture(Runnable r){gesture=r;if(map!=null)map.setOnCameraMoveStartedListener(reason->{if(reason==GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE)gesture.run();});}
    void compact(boolean c){compact=c;updateControls();}
    void panel(boolean enabled,boolean maneuverAvailable){if(customPanel!=enabled||customManeuver!=maneuverAvailable){customPanel=enabled;customManeuver=maneuverAvailable;updateControls();}}
    private void updateControls(){if(view!=null){view.setRecenterButtonEnabled(false);view.setReportIncidentButtonEnabled(false);view.setSpeedometerEnabled(!compact);view.setSpeedLimitIconEnabled(true);view.setEtaCardEnabled(!compact&&!customPanel);view.setHeaderEnabled(!customManeuver);}}
    boolean activeGuidance(){return guiding;}
    private void startFeed(){NavFeedService.reset();try{navigator.addArrivalListener(arrival);feedRegistered=navigator.registerServiceForNavUpdates(activity.getPackageName(),NavFeedService.class.getName(),1);}catch(RuntimeException|LinkageError e){feedRegistered=false;}}
    private void stopFeed(){if(navigator!=null){try{navigator.removeArrivalListener(arrival);if(feedRegistered)navigator.unregisterServiceForNavUpdates();}catch(RuntimeException ignored){}}feedRegistered=false;NavFeedService.reset();}
    com.google.android.libraries.mapsplatform.turnbyturn.model.NavInfo navInfo(){return guiding&&feedRegistered?NavFeedService.current():null;}
    String eta(){if(!guiding||navigator==null)return "";try{TimeAndDistance t=navigator.getCurrentTimeAndDistance();if(t==null)return "";int min=Math.max(0,(t.getSeconds()+59)/60);String distance=t.getMeters()<1000?t.getMeters()+" m":String.format(java.util.Locale.getDefault(),"%.1f km",t.getMeters()/1000.0);return (min>=60?(min/60)+" h "+(min%60)+" min":min+" min")+" · "+distance+" · "+new java.text.SimpleDateFormat("HH:mm",java.util.Locale.getDefault()).format(new java.util.Date(System.currentTimeMillis()+t.getSeconds()*1000L));}catch(Exception e){return "";}}
    void night(boolean enabled){if(view!=null)view.setForceNightMode(enabled?ForceNightMode.FORCE_NIGHT:ForceNightMode.FORCE_DAY);}
    void voice(boolean enabled){voice=enabled;if(navigator!=null)navigator.setAudioGuidance(enabled?Navigator.AudioGuidance.VOICE_ALERTS_AND_GUIDANCE:Navigator.AudioGuidance.SILENT);}
    void zoom(int delta){if(map!=null)map.animateCamera(CameraUpdateFactory.zoomBy(delta));}
    private void followHeading(){if(map!=null && activity.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED){try{map.setMyLocationEnabled(true);map.followMyLocation(GoogleMap.CameraPerspective.TOP_DOWN_HEADING_UP);updateControls();}catch(SecurityException ex){message.accept("Google: brak dostępu do lokalizacji.");}}}
    void recenter(Location p){if(p!=null)position=new Location(p);if(map!=null&&(guiding||p==null))followHeading();else if(p!=null)center(p);else message.accept("Oczekiwanie na sygnał GPS.");}
    void rememberLocation(Location p){if(p!=null)position=new Location(p);}
    void center(Location p){if(p!=null)position=new Location(p);if(renderVisible&&map!=null&&position!=null&&!guiding){if(activity.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED&&!map.isMyLocationEnabled())try{map.setMyLocationEnabled(true);}catch(SecurityException ignored){}CameraPosition old=map.getCameraPosition();CameraPosition.Builder b=new CameraPosition.Builder(old).target(new LatLng(position.getLatitude(),position.getLongitude())).zoom(old.zoom<5?16:old.zoom);if(position.hasBearing()&&position.hasSpeed()&&position.getSpeed()>2.2f&&(!position.hasBearingAccuracy()||position.getBearingAccuracyDegrees()<35))b.bearing(position.getBearing());b.tilt(0);map.moveCamera(CameraUpdateFactory.newCameraPosition(b.build()));}}
    void destination(double lat,double lon){if(!ready())return;final int generation=++routeGeneration;pending=true;changed.run();try{Waypoint point=Waypoint.builder().setLatLng(lat,lon).build();navigator.setDestination(point).setOnResultListener(status->{if(closed||generation!=routeGeneration)return;pending=false;try{if(status==Navigator.RouteStatus.OK){view.setNavigationUiEnabled(true);voice(voice);startFeed();navigator.startGuidance();guiding=true;followHeading();updateControls();}else message.accept("Google: nie udało się obliczyć trasy ("+status+").");}catch(RuntimeException|LinkageError e){guiding=false;stopFeed();message.accept("Google: nie można uruchomić prowadzenia.");}changed.run();});}catch(Exception e){pending=false;stopFeed();changed.run();message.accept("Google: nie można rozpocząć prowadzenia.");}}
    void clear(){routeGeneration++;pending=false;stopFeed();customPanel=false;customManeuver=false;if(navigator!=null){try{if(guiding)navigator.stopGuidance();navigator.clearDestinations();}catch(Exception ignored){}}guiding=false;if(view!=null){view.setNavigationUiEnabled(false);updateControls();}if(position!=null)center(position);changed.run();}
    void rendering(boolean visible){boolean changed=visible!=renderVisible;renderVisible=visible;syncLifecycle();if(changed&&visible&&viewResumed){if(guiding)followHeading();else if(position!=null)center(position);}}
    void start(){started=true;syncLifecycle();}
    void resume(){resumed=true;syncLifecycle();}
    void pause(){resumed=false;syncLifecycle();}
    void stop(){started=false;syncLifecycle();}
    private void syncLifecycle(){if(view==null)return;boolean wantStarted=started&&renderVisible,wantResumed=wantStarted&&resumed;if(viewResumed&&!wantResumed){view.onPause();viewResumed=false;}if(viewStarted&&!wantStarted){view.onStop();viewStarted=false;}if(wantStarted&&!viewStarted){view.onStart();viewStarted=true;}if(wantResumed&&!viewResumed){view.onResume();viewResumed=true;}view.setVisibility(renderVisible?View.VISIBLE:View.GONE);}
    private void closeView(){if(view!=null){renderVisible=false;syncLifecycle();frame.removeView(view);view.onDestroy();view=null;}fallback.setVisibility(View.VISIBLE);map=null;}
    void destroy(){closed=true;changed=()->{};try{clear();}catch(RuntimeException|LinkageError ignored){}try{closeView();}catch(RuntimeException|LinkageError ignored){}}
}

