package com.h3lm.car;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.media.MediaMetadata;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.maplibre.android.MapLibre;
import org.maplibre.android.maps.*;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.annotations.*;
import java.util.concurrent.*;

public class MainActivity extends Activity implements LocationListener {
    private static final int BG=0xff09090b, CARD=0xff18181c, RED=0xffe50932, WHITE=0xfff4f4f5, MUTED=0xffa0a0aa;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private LinearLayout root, rail, body, status, dash, right, drive, mediaCard;
    private FrameLayout screen, mapFrame;
    private TextView clock, speed, gps, title, artist, play, weather, routeInfo;
    private ImageView cover;
    private Bitmap lastCover;
    private Marker gpsMarker, destinationMarker;
    private Polyline routeLine;
    private LatLng destination;
    private String destinationLabel="";
    private OnlineData.Route lastRoute;
    private final ExecutorService network=Executors.newFixedThreadPool(2);
    private long lastWeather=0;
    private int routeRequest=0;
    private MapView mapView;
    private MapLibreMap map;
    private LocationManager locations;
    private Location lastLocation;
    private SharedPreferences prefs;
    private MediaController media;
    private boolean follow=true, active=false, started=false, mapReady=false;
    private String page="Start";
    private final Runnable tick=new Runnable(){ public void run(){
        if(!active)return;
        clock.setText(new java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()));
        if(lastLocation==null || SystemClock.elapsedRealtimeNanos()-lastLocation.getElapsedRealtimeNanos()>10_000_000_000L) {
            speed.setText("—"); gps.setText("GPS · brak aktualnego sygnału");
        }
        refreshMedia();
        if(prefs.getBoolean("weather",false)&&lastLocation!=null&&(lastWeather==0||SystemClock.elapsedRealtime()-lastWeather>900000))refreshWeather();
        handler.postDelayed(this,1000);
    }};

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("h3lm",MODE_PRIVATE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        MapLibre.getInstance(this);
        build(b); immersive();
        locations=(LocationManager)getSystemService(LOCATION_SERVICE);
    }
    private int d(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable bg(int c,int radius){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(d(radius));return g;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private TextView button(String s,Runnable f){TextView t=text(s,15,WHITE,true);t.setGravity(Gravity.CENTER);t.setPadding(d(12),d(8),d(12),d(8));t.setMinHeight(d(48));t.setBackground(bg(CARD,12));t.setOnClickListener(v->f.run());return t;}
    private void gap(LinearLayout l,int n){View v=new View(this);l.addView(v,l.getOrientation()==LinearLayout.VERTICAL?new LinearLayout.LayoutParams(1,d(n)):new LinearLayout.LayoutParams(d(n),1));}
    private void immersive(){getWindow().getDecorView().setSystemUiVisibility(5894|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);}
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)immersive();}
    private void build(Bundle saved){
        root=row();root.setBackgroundColor(BG);root.setPadding(d(8),d(8),d(8),d(8));
        rail=col();rail.setGravity(Gravity.CENTER_HORIZONTAL);root.addView(rail,new LinearLayout.LayoutParams(d(86),-1));gap(root,8);
        ImageView logo=new ImageView(this);logo.setImageResource(com.h3lm.car.R.drawable.brand);logo.setScaleType(ImageView.ScaleType.CENTER_INSIDE);rail.addView(logo,new LinearLayout.LayoutParams(-1,d(62)));
        for(String name:new String[]{"Start","Mapa","Muzyka","Aplikacje","Garaż","System"}){
            TextView nav=button(name,()->show(name));rail.addView(nav,new LinearLayout.LayoutParams(-1,0,1));gap(rail,6);
        }
        body=col();root.addView(body,new LinearLayout.LayoutParams(0,-1,1));
        status=row();status.setGravity(Gravity.CENTER_VERTICAL);body.addView(status,new LinearLayout.LayoutParams(-1,d(40)));
        TextView label=text("H3LM  /  CAR",16,RED,true);status.addView(label,new LinearLayout.LayoutParams(0,-1,1));
        weather=text("Pogoda · wyłączona",13,MUTED,false);status.addView(weather);gap(status,14);
        clock=text("--:--",18,WHITE,true);status.addView(clock);
        gap(body,6);screen=new FrameLayout(this);body.addView(screen,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        dash=row();mapFrame=new FrameLayout(this);mapFrame.setBackground(bg(CARD,16));mapFrame.setClipToOutline(true);
        mapView=new MapView(this);mapView.onCreate(saved);mapFrame.addView(mapView,new FrameLayout.LayoutParams(-1,-1));
        mapView.getMapAsync(m->{map=m;mapReady=true;applyStyle();map.setCameraPosition(new CameraPosition.Builder().target(new LatLng(51.90,4.68)).zoom(13).build()); map.addOnCameraMoveStartedListener(reason->{if(reason==1)follow=false;});});
        LinearLayout mapControls=row();mapControls.setPadding(d(8),d(8),d(8),d(8));
        mapControls.addView(button("Szukaj celu",this::search));gap(mapControls,6);mapControls.addView(button("GPS",()->{follow=true;center();}));
        FrameLayout.LayoutParams top=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT);mapFrame.addView(mapControls,top);
        LinearLayout zoom=col();zoom.setPadding(d(8),d(8),d(8),d(8));zoom.addView(button("+",()->zoom(1)));gap(zoom,6);zoom.addView(button("−",()->zoom(-1)));mapFrame.addView(zoom,new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.CENTER_VERTICAL));
        LinearLayout routeBar=row();routeBar.setGravity(Gravity.CENTER_VERTICAL);routeBar.setPadding(d(8),d(6),d(8),d(6));routeBar.setBackground(bg(CARD,12));
        routeInfo=text("Gotowy do jazdy",13,WHITE,true);routeBar.addView(routeInfo,new LinearLayout.LayoutParams(0,-2,1));
        gap(routeBar,6);routeBar.addView(button("Jedź",()->{if(destination!=null)openNavigation(destination);else search();}));gap(routeBar,4);routeBar.addView(button("×",this::clearRoute));
        FrameLayout.LayoutParams bottom=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);bottom.setMargins(d(8),0,d(8),d(26));mapFrame.addView(routeBar,bottom);
        right=col();right.setPadding(d(8),0,0,0);
        drive=col();drive.setGravity(Gravity.CENTER);drive.setBackground(bg(CARD,16));drive.setPadding(d(8),d(8),d(8),d(8));
        gps=text("GPS · oczekiwanie",12,MUTED,false);drive.addView(gps);
        speed=text("—",66,WHITE,true);drive.addView(speed);
        drive.addView(text("km/h",16,RED,true));right.addView(drive,new LinearLayout.LayoutParams(-1,0,1));gap(right,8);
        mediaCard=mediaPanel();right.addView(mediaCard,new LinearLayout.LayoutParams(-1,0,1.2f));
        dash.addView(mapFrame,new LinearLayout.LayoutParams(0,-1,60));dash.addView(right,new LinearLayout.LayoutParams(0,-1,40));
        screen.addView(dash,new FrameLayout.LayoutParams(-1,-1));show("Start");
    }
    private LinearLayout mediaPanel(){
        LinearLayout l=col();l.setBackground(bg(CARD,16));l.setPadding(d(14),d(10),d(14),d(10));l.setGravity(Gravity.CENTER_VERTICAL);
        l.addView(text("MULTIMEDIA",12,RED,true));
        LinearLayout song=row();song.setGravity(Gravity.CENTER_VERTICAL);
        cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setImageResource(R.drawable.brand);cover.setBackground(bg(BG,10));cover.setClipToOutline(true);song.addView(cover,new LinearLayout.LayoutParams(d(64),d(64)));gap(song,10);
        LinearLayout metadata=col();title=text("Brak aktywnego odtwarzacza",19,WHITE,true);title.setMaxLines(2);metadata.addView(title);
        artist=text("Spotify · Bluetooth · radio",13,MUTED,false);artist.setMaxLines(1);metadata.addView(artist);song.addView(metadata,new LinearLayout.LayoutParams(0,-2,1));l.addView(song);gap(l,8);
        LinearLayout controls=row();
        controls.addView(button("‹‹",()->transport(0)),new LinearLayout.LayoutParams(0,-2,1));gap(controls,4);
        play=button("▶",()->transport(1));controls.addView(play,new LinearLayout.LayoutParams(0,-2,1));gap(controls,4);
        controls.addView(button("››",()->transport(2)),new LinearLayout.LayoutParams(0,-2,1));l.addView(controls);gap(l,6);
        LinearLayout shortcuts=row();shortcuts.addView(button("Spotify",()->launchPackage("com.spotify.music")),new LinearLayout.LayoutParams(0,-2,1));gap(shortcuts,4);shortcuts.addView(button("Radio",this::launchRadio),new LinearLayout.LayoutParams(0,-2,1));l.addView(shortcuts);return l;
    }
    private void show(String name){
        page=name;
        if(screen.getChildCount()>1)screen.removeViewAt(1);
        dash.setVisibility((name.equals("Start")||name.equals("Mapa")||name.equals("Muzyka"))?View.VISIBLE:View.GONE);
        right.setVisibility(name.equals("Mapa")?View.GONE:View.VISIBLE);
        mapFrame.setVisibility(name.equals("Muzyka")?View.GONE:View.VISIBLE);
        drive.setVisibility(name.equals("Muzyka")||!prefs.getBoolean("speedWidget",true)?View.GONE:View.VISIBLE);
        mediaCard.setVisibility(name.equals("Start")&&!prefs.getBoolean("mediaWidget",true)?View.GONE:View.VISIBLE);
        cover.setLayoutParams(new LinearLayout.LayoutParams(d(name.equals("Muzyka")?160:64),d(name.equals("Muzyka")?160:64)));
        int ratio=prefs.getInt("ratio",60);
        mapFrame.setLayoutParams(new LinearLayout.LayoutParams(0,-1,ratio));
        right.setLayoutParams(new LinearLayout.LayoutParams(0,-1,100-ratio));
        if(name.equals("System")||name.equals("Aplikacje")||name.equals("Garaż"))screen.addView(name.equals("System")?settingsPanel():name.equals("Garaż")?garagePanel():appsPanel(),new FrameLayout.LayoutParams(-1,-1));
        for(int i=0;i<rail.getChildCount();i++){View v=rail.getChildAt(i);if(v instanceof TextView){TextView t=(TextView)v;t.setBackground(bg(name.contentEquals(t.getText())?RED:CARD,12));}}
    }
    private View settingsPanel(){
        ScrollView scroll=new ScrollView(this);LinearLayout l=col();l.setPadding(d(16),d(10),d(16),d(10));scroll.addView(l);
        l.addView(text("System",28,WHITE,true));gap(l,12);
        l.addView(text("Proporcje mapy i multimediów",16,WHITE,true));
        SeekBar ratio=new SeekBar(this);ratio.setMax(40);ratio.setProgress(prefs.getInt("ratio",60)-30);l.addView(ratio);
        ratio.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){prefs.edit().putInt("ratio",p+30).apply();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        l.addView(button("Układy: 70/30 · 50/50 · 60/40",()->new android.app.AlertDialog.Builder(this).setTitle("Układ Dashboardu").setItems(new String[]{"Mapa 70%","Zrównoważony 50%","Domyślny 60%"},(a,i)->{ratio.setProgress(new int[]{40,20,30}[i]);}).show()));
        for(String key:new String[]{"speedWidget","mediaWidget"}){Switch toggle=new Switch(this);toggle.setText(key.equals("speedWidget")?"Prędkościomierz":"Widget multimediów");toggle.setChecked(prefs.getBoolean(key,true));toggle.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean(key,on).apply());l.addView(toggle);}
        Switch w=new Switch(this);w.setText("Pogoda online (Open-Meteo, przybliżona lokalizacja)");w.setChecked(prefs.getBoolean("weather",false));w.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("weather",on).apply();lastWeather=0;if(on)refreshWeather();else weather.setText("Pogoda · wyłączona");});l.addView(w);
        l.addView(button("Motyw mapy: ciemny / jasny",()->{prefs.edit().putBoolean("light",!prefs.getBoolean("light",false)).apply();applyStyle();}));gap(l,8);
        l.addView(button("Zezwól na sterowanie multimediami",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));gap(l,8);
        l.addView(button("Włącz dostęp do GPS",this::requestGps));gap(l,8);
        l.addView(button("Wybierz aplikację radia",this::chooseRadio));gap(l,8);
        l.addView(button("Wi-Fi",()->startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS))));gap(l,8);
        l.addView(button("Bluetooth",()->startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))));gap(l,8);
        l.addView(text("Jasność ekranu H3LM",16,WHITE,true));
        SeekBar brightness=new SeekBar(this);brightness.setMax(90);brightness.setProgress(prefs.getInt("brightness",100)-10);l.addView(brightness);
        brightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){prefs.edit().putInt("brightness",p+10).apply();setBrightness();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        l.addView(button("Ustaw H3LM jako ekran główny",()->startActivity(new Intent(Settings.ACTION_HOME_SETTINGS))));gap(l,8);
        l.addView(text("H3LM Car · Red Precision · 0.2.0",14,MUTED,false));return scroll;
    }
    private View appsPanel(){
        ScrollView scroll=new ScrollView(this);LinearLayout l=col();l.setPadding(d(12),d(12),d(12),d(12));scroll.addView(l);
        l.addView(text("Aplikacje",28,WHITE,true));gap(l,10);
        Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(launcher,0);
        Set<String> favorites=new HashSet<>(prefs.getStringSet("favorites",Collections.emptySet()));
        apps.sort(Comparator.comparing((ResolveInfo a)->!favorites.contains(a.activityInfo.packageName)).thenComparing(a->a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT)));
        l.addView(text("Przytrzymaj aplikację, aby przypiąć ją na początku listy.",13,MUTED,false));gap(l,8);
        LinearLayout line=null;int count=0;
        for(ResolveInfo a:apps){if(a.activityInfo.packageName.equals(getPackageName()))continue;
            if(count%4==0){line=row();l.addView(line);gap(l,8);}
            String label=a.loadLabel(getPackageManager()).toString();String pkg=a.activityInfo.packageName;TextView b=button((favorites.contains(pkg)?"★ ":"")+label,()->launchPackage(pkg));
            b.setOnLongClickListener(v->{if(!favorites.add(pkg))favorites.remove(pkg);prefs.edit().putStringSet("favorites",new HashSet<>(favorites)).apply();show("Aplikacje");return true;});
            b.setCompoundDrawablesWithIntrinsicBounds(null,a.loadIcon(getPackageManager()),null,null);line.addView(b,new LinearLayout.LayoutParams(0,d(90),1));gap(line,6);count++;
        }return scroll;
    }
    private void launchPackage(String pkg){
        Intent i=getPackageManager().getLaunchIntentForPackage(pkg);
        if(i==null){Toast.makeText(this,"Nie znaleziono aplikacji",Toast.LENGTH_SHORT).show();show("Aplikacje");return;}
        try{startActivity(i);}catch(ActivityNotFoundException ex){Toast.makeText(this,"Nie można uruchomić aplikacji",Toast.LENGTH_SHORT).show();}
    }
    private void launchRadio(){String pkg=prefs.getString("radioPackage","");if(pkg.isEmpty())chooseRadio();else launchPackage(pkg);}
    private void chooseRadio(){
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);apps.removeIf(a->a.activityInfo.packageName.equals(getPackageName()));
        apps.sort(Comparator.comparing(a->a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT)));
        String[] names=new String[apps.size()];for(int i=0;i<names.length;i++)names[i]=apps.get(i).loadLabel(getPackageManager()).toString();
        new android.app.AlertDialog.Builder(this).setTitle("Wybierz zainstalowaną aplikację radia").setItems(names,(a,b)->prefs.edit().putString("radioPackage",apps.get(b).activityInfo.packageName).apply()).setNegativeButton("Anuluj",null).show();
    }
    private void setBrightness(){WindowManager.LayoutParams attrs=getWindow().getAttributes();attrs.screenBrightness=prefs.getInt("brightness",100)/100f;getWindow().setAttributes(attrs);}
    private View garagePanel(){
        ScrollView scroll=new ScrollView(this);LinearLayout l=col();l.setPadding(d(16),d(12),d(16),d(12));scroll.addView(l);
        l.addView(text("Garaż",28,WHITE,true));gap(l,8);
        l.addView(text(prefs.getString("car","Škoda Octavia III Combi · 2014"),20,WHITE,true));gap(l,6);
        l.addView(button("Edytuj profil pojazdu",()->{EditText input=new EditText(this);input.setText(prefs.getString("car","Škoda Octavia III Combi · 2014"));new android.app.AlertDialog.Builder(this).setTitle("Profil pojazdu").setView(input).setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(a,b)->{prefs.edit().putString("car",input.getText().toString()).apply();show("Garaż");}).show();}));gap(l,8);
        l.addView(text("Dziennik serwisowy",18,RED,true));gap(l,8);
        l.addView(button("+ Dodaj wpis",this::addService));gap(l,8);
        String log=prefs.getString("serviceLog","");
        l.addView(text(log.isEmpty()?"Brak wpisów. Dodaj naprawę, wymianę oleju lub koszt.":log,16,WHITE,false));
        l.addView(text("Dane wpisywane ręcznie — brak odczytu OBD i CAN.",13,MUTED,false));return scroll;
    }
    private void addService(){
        LinearLayout form=col();form.setPadding(d(20),0,d(20),0);
        EditText task=new EditText(this);task.setHint("Co wykonano?");form.addView(task);
        EditText km=new EditText(this);km.setHint("Przebieg (opcjonalnie)");km.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);form.addView(km);
        EditText cost=new EditText(this);cost.setHint("Koszt € (opcjonalnie)");cost.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);form.addView(cost);
        new android.app.AlertDialog.Builder(this).setTitle("Nowy wpis serwisowy").setView(form).setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(a,b)->{
            String description=task.getText().toString().trim();if(description.isEmpty())return;
            String date=new java.text.SimpleDateFormat("dd.MM.yyyy",Locale.getDefault()).format(new Date());
            String row=date+"   "+description+(km.length()>0?" · "+km.getText()+" km":"")+(cost.length()>0?" · "+cost.getText()+" €":"");
            prefs.edit().putString("serviceLog",row+"\n\n"+prefs.getString("serviceLog","")).apply();show("Garaż");
        }).show();
    }
    private void applyStyle(){if(mapReady)map.setStyle("https://tiles.openfreemap.org/styles/"+(prefs.getBoolean("light",false)?"liberty":"dark"));}
    private void zoom(int delta){if(map!=null)map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.zoomBy(delta),250);}
    private void center(){if(map!=null&&lastLocation!=null)map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLng(new LatLng(lastLocation.getLatitude(),lastLocation.getLongitude())),350);}
    private void search(){EditText e=new EditText(this);e.setSingleLine();e.setHint("Adres lub miejsce");new android.app.AlertDialog.Builder(this).setTitle("Dokąd jedziemy?").setView(e).setNegativeButton("Anuluj",null).setNeutralButton("Otwórz w innej aplikacji",(a,b)->externalQuery(e.getText().toString())).setPositiveButton("Szukaj",(a,b)->geocode(e.getText().toString().trim())).show();}
    private void geocode(String q){
        if(q.isEmpty())return;
        if(!Geocoder.isPresent()){externalQuery(q);return;}
        routeInfo.setText("Wyszukiwanie…");
        network.execute(()->{try{
            List<Address> results=new Geocoder(this).getFromLocationName(q,5);
            runOnUiThread(()->{if(isFinishing()||isDestroyed())return;if(results==null||results.isEmpty()){routeInfo.setText("Nie znaleziono miejsca");externalQuery(q);return;}
                String[] labels=new String[results.size()];for(int i=0;i<labels.length;i++)labels[i]=results.get(i).getAddressLine(0);
                new android.app.AlertDialog.Builder(this).setTitle("Wybierz miejsce").setItems(labels,(d,i)->{Address a=results.get(i);selectDestination(new LatLng(a.getLatitude(),a.getLongitude()),labels[i]);}).setNegativeButton("Anuluj",null).show();
            });
        }catch(Exception ex){runOnUiThread(()->{if(!isDestroyed()){routeInfo.setText("Brak wyników online");externalQuery(q);}});}});
    }
    private void externalQuery(String q){if(q.trim().isEmpty())return;try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+Uri.encode(q.trim()))));}catch(ActivityNotFoundException ex){Toast.makeText(this,"Brak aplikacji nawigacyjnej",Toast.LENGTH_SHORT).show();}}
    private void openNavigation(LatLng p){Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("google.navigation:q="+p.getLatitude()+","+p.getLongitude()));try{startActivity(i);}catch(ActivityNotFoundException ex){externalQuery(p.getLatitude()+","+p.getLongitude());}}
    private void selectDestination(LatLng p,String label){
        clearRoute();destination=p;destinationLabel=label;follow=false;routeInfo.setText(label);show("Mapa");
        if(map!=null){destinationMarker=map.addMarker(new MarkerOptions().position(p).title(label));map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(p,14),350);}
        if(!freshLocation())return;
        new android.app.AlertDialog.Builder(this).setTitle("Podgląd trasy").setMessage("Obliczenie podglądu wysyła pozycję i cel do publicznego serwera OSRM. To podgląd testowy, nie nawigacja na żywo.").setNegativeButton("Nie teraz",null).setPositiveButton("Oblicz",(a,b)->previewRoute()).show();
    }
    private boolean freshLocation(){return lastLocation!=null&&SystemClock.elapsedRealtimeNanos()-lastLocation.getElapsedRealtimeNanos()<10_000_000_000L;}
    private void previewRoute(){if(!freshLocation()||destination==null)return;Location start=new Location(lastLocation);LatLng end=destination;int token=++routeRequest;routeInfo.setText("Obliczanie trasy…");
        network.execute(()->{try{OnlineData.Route r=OnlineData.preview(start,end.getLatitude(),end.getLongitude());runOnUiThread(()->{if(isDestroyed()||token!=routeRequest)return;lastRoute=r;if(map!=null)routeLine=map.addPolyline(new PolylineOptions().addAll(r.points).color(RED).width(5));routeInfo.setText(String.format(Locale.getDefault(),"%.1f km · ok. %d min · %s",r.metres/1000,Math.round(r.seconds/60),destinationLabel));});}
        catch(Exception ex){runOnUiThread(()->{if(!isDestroyed()&&token==routeRequest)routeInfo.setText("Podgląd niedostępny · użyj Jedź");});}});
    }
    private void clearRoute(){routeRequest++;destination=null;lastRoute=null;if(map!=null){if(routeLine!=null)map.removePolyline(routeLine);if(destinationMarker!=null)map.removeMarker(destinationMarker);}routeLine=null;destinationMarker=null;routeInfo.setText("Gotowy do jazdy");}
    private void refreshWeather(){if(!prefs.getBoolean("weather",false)||!freshLocation())return;lastWeather=SystemClock.elapsedRealtime();Location l=new Location(lastLocation);weather.setText("Pogoda · aktualizacja…");
        network.execute(()->{try{String result=OnlineData.weather(l);runOnUiThread(()->{if(!isDestroyed()&&prefs.getBoolean("weather",false))weather.setText(result);});}catch(Exception ex){runOnUiThread(()->{if(!isDestroyed()&&prefs.getBoolean("weather",false))weather.setText("Pogoda · offline");});}});
    }
    private void refreshMedia(){try{
        MediaSessionManager mgr=(MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);
        List<MediaController> sessions=mgr.getActiveSessions(new ComponentName(this,MediaAccess.class));media=null;
        for(MediaController c:sessions){if(media==null)media=c;if(c.getPlaybackState()!=null&&c.getPlaybackState().getState()==PlaybackState.STATE_PLAYING){media=c;break;}}
        if(media==null){title.setText("Brak aktywnego odtwarzacza");artist.setText("Uruchom swoją muzykę");play.setText("▶");if(lastCover!=null){lastCover=null;cover.setImageResource(R.drawable.brand);}return;}
        MediaMetadata m=media.getMetadata();String t=m==null?null:m.getString(MediaMetadata.METADATA_KEY_TITLE),a=m==null?null:m.getString(MediaMetadata.METADATA_KEY_ARTIST);
        title.setText(t==null?"Odtwarzacz":t);artist.setText(a==null?media.getPackageName():a);play.setText(media.getPlaybackState()!=null&&media.getPlaybackState().getState()==PlaybackState.STATE_PLAYING?"Ⅱ":"▶");
        Bitmap art=m==null?null:m.getBitmap(MediaMetadata.METADATA_KEY_ART);if(art==null&&m!=null)art=m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);if(art!=lastCover){lastCover=art;if(art==null)cover.setImageResource(R.drawable.brand);else cover.setImageBitmap(art);}
    }catch(SecurityException ex){title.setText("Podłącz multimedia");artist.setText("System → dostęp do powiadomień");media=null;}}
    private void transport(int action){if(media==null){show("Aplikacje");return;}MediaController.TransportControls c=media.getTransportControls();if(action==0)c.skipToPrevious();else if(action==2)c.skipToNext();else if(media.getPlaybackState()!=null&&media.getPlaybackState().getState()==PlaybackState.STATE_PLAYING)c.pause();else c.play();}
    private void requestGps(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);}else startGps();}
    private void startGps(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;try{locations.removeUpdates(this);locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this);}catch(SecurityException|IllegalArgumentException ex){gps.setText("GPS · niedostępny");}}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==10&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startGps();}
    @Override public void onLocationChanged(Location l){lastLocation=l;gps.setText("GPS · "+Math.round(l.getAccuracy())+" m");speed.setText(l.hasSpeed()?String.valueOf(Math.round(l.getSpeed()*3.6f)):"—");if(map!=null){LatLng p=new LatLng(l.getLatitude(),l.getLongitude());if(gpsMarker==null)gpsMarker=map.addMarker(new MarkerOptions().position(p).title("Moja pozycja"));else gpsMarker.setPosition(p);}if(follow)center();if(prefs.getBoolean("weather",false)&&lastWeather==0)refreshWeather();}
    @Override public void onProviderEnabled(String p){}
    @Override public void onProviderDisabled(String p){lastLocation=null;speed.setText("—");}
    @Override public void onStatusChanged(String p,int s,Bundle e){}
    @Override public void onStart(){super.onStart();mapView.onStart();started=true;}
    @Override public void onResume(){super.onResume();mapView.onResume();active=true;setBrightness();handler.post(tick);if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)startGps();else if(!prefs.getBoolean("asked",false)){prefs.edit().putBoolean("asked",true).apply();requestGps();}}
    @Override public void onPause(){active=false;handler.removeCallbacks(tick);if(locations!=null)locations.removeUpdates(this);mapView.onPause();super.onPause();}
    @Override public void onStop(){started=false;mapView.onStop();super.onStop();}
    @Override public void onDestroy(){network.shutdownNow();mapView.onDestroy();super.onDestroy();}
    @Override public void onLowMemory(){super.onLowMemory();mapView.onLowMemory();}
    @Override public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);mapView.onSaveInstanceState(b);}
    @Override public void onBackPressed(){if(!page.equals("Start"))show("Start");}
}
