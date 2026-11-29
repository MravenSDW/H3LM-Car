package com.h3lm.car;

import android.Manifest;
import android.app.Activity;
import android.app.DatePickerDialog;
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
    private static final int BG=0xff08090b, CARD=0xff111316, RED=0xffe50932, WHITE=0xfff4f4f5, MUTED=0xffa0a0aa, BORDER=0xff35383e;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private LinearLayout root, rail, body, status, dash, right, drive, mediaCard;
    private FrameLayout screen, mapFrame;
    private TextView clock, gps, title, artist, play, weather, routeInfo, elapsed, duration, sourceLabel, statusGps;
    private CockpitGauge gauge;
    private LinearLayout routeBar, mediaBody, metadata, sources, controls;
    private SeekBar progress;
    private boolean seeking, fullMedia;
    private String settingsCategory="Ogólne";
    private boolean tripActive=false;
    private long tripStart;
    private float tripMetres;
    private Location tripPoint;
    private TextView tripStatus;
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
            gauge.setSpeed(-1); gps.setText("GPS · brak sygnału");statusGps.setText("GPS —");statusGps.setTextColor(MUTED);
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
    private GradientDrawable outline(int color,int radius,int stroke){GradientDrawable g=bg(color,radius);g.setStroke(d(1),stroke);return g;}
    private TextView button(String s,Runnable f){TextView t=text(s,13,WHITE,false);t.setGravity(Gravity.CENTER);t.setSingleLine();t.setPadding(d(10),0,d(10),0);t.setMinHeight(d(40));t.setBackground(outline(CARD,6,BORDER));t.setOnClickListener(v->f.run());return t;}
    private void gap(LinearLayout l,int n){View v=new View(this);l.addView(v,l.getOrientation()==LinearLayout.VERTICAL?new LinearLayout.LayoutParams(1,d(n)):new LinearLayout.LayoutParams(d(n),1));}
    private void immersive(){getWindow().getDecorView().setSystemUiVisibility(5894|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);}
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)immersive();}
    private void build(Bundle saved){
        root=col();root.setBackgroundColor(BG);
        status=row();status.setGravity(Gravity.CENTER_VERTICAL);status.setPadding(d(14),0,d(14),0);root.addView(status,new LinearLayout.LayoutParams(-1,d(38)));
        TextView label=text("H3LM",18,RED,true);status.addView(label);gap(status,5);status.addView(text("CAR",16,WHITE,false));gap(status,12);
        TextView slash=text("/",21,RED,false);status.addView(slash);
        View spacer=new View(this);status.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
        statusGps=text("GPS —",12,MUTED,false);status.addView(statusGps);gap(status,16);
        weather=text("",12,MUTED,false);status.addView(weather);gap(status,16);
        clock=text("--:--",18,WHITE,true);status.addView(clock);
        View divider=new View(this);divider.setBackgroundColor(BORDER);root.addView(divider,new LinearLayout.LayoutParams(-1,d(1)));
        LinearLayout content=row();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        rail=col();rail.setBackgroundColor(0xff0b0c0e);rail.setGravity(Gravity.CENTER_HORIZONTAL);content.addView(rail,new LinearLayout.LayoutParams(d(58),-1));
        for(String name:new String[]{"Start","Mapa","Muzyka","Aplikacje","Garaż","System"}){
            NavIcon nav=new NavIcon(this,name);nav.setOnClickListener(v->show(name));rail.addView(nav,new LinearLayout.LayoutParams(-1,0,1));
        }
        body=col();body.setPadding(d(7),d(7),d(7),d(7));content.addView(body,new LinearLayout.LayoutParams(0,-1,1));
        screen=new FrameLayout(this);body.addView(screen,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        dash=row();mapFrame=new FrameLayout(this);mapFrame.setBackground(bg(CARD,6));mapFrame.setClipToOutline(true);
        mapView=new MapView(this);mapView.onCreate(saved);mapFrame.addView(mapView,new FrameLayout.LayoutParams(-1,-1));
        mapView.getMapAsync(m->{map=m;mapReady=true;applyStyle();map.setCameraPosition(new CameraPosition.Builder().target(new LatLng(51.90,4.68)).zoom(13).build()); map.addOnCameraMoveStartedListener(reason->{if(reason==1)follow=false;});});
        LinearLayout mapControls=row();mapControls.setPadding(d(8),d(8),d(8),d(8));
        TextView searchBar=button("⌕   Dokąd jedziemy?",this::search);searchBar.setGravity(Gravity.CENTER_VERTICAL);searchBar.setBackground(outline(0xe6111316,6,0xff676b72));mapControls.addView(searchBar,new LinearLayout.LayoutParams(d(218),d(39)));
        FrameLayout.LayoutParams top=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT);mapFrame.addView(mapControls,top);
        LinearLayout zoom=col();zoom.setPadding(d(8),d(8),d(8),d(8));for(String symbol:new String[]{"+","−","◎"}){TextView z=button(symbol,()->{if(symbol.equals("◎")){follow=true;center();}else zoom(symbol.equals("+")?1:-1);});z.setTextSize(22);z.setBackground(outline(0xe6111316,24,0xff777b82));zoom.addView(z,new LinearLayout.LayoutParams(d(42),d(42)));gap(zoom,5);}mapFrame.addView(zoom,new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.BOTTOM));
        routeBar=col();routeBar.setPadding(d(10),d(8),d(10),d(8));routeBar.setBackground(outline(0xf5111316,7,BORDER));
        routeInfo=text("",13,WHITE,true);routeInfo.setMaxLines(3);routeBar.addView(routeInfo);gap(routeBar,6);
        LinearLayout routeActions=row();TextView go=button("Rozpocznij nawigację",()->{if(destination!=null)openNavigation(destination);});go.setBackground(bg(RED,5));routeActions.addView(go,new LinearLayout.LayoutParams(0,d(42),1));gap(routeActions,6);routeActions.addView(button("×",this::clearRoute));routeBar.addView(routeActions);
        FrameLayout.LayoutParams bottom=new FrameLayout.LayoutParams(d(250),-2,Gravity.BOTTOM|Gravity.LEFT);bottom.setMargins(d(8),0,d(8),d(28));mapFrame.addView(routeBar,bottom);routeBar.setVisibility(View.GONE);
        right=col();right.setPadding(d(8),0,0,0);
        drive=col();drive.setGravity(Gravity.CENTER);drive.setBackground(outline(CARD,6,BORDER));drive.setPadding(d(8),d(4),d(8),d(5));
        gauge=new CockpitGauge(this);drive.addView(gauge,new LinearLayout.LayoutParams(-1,0,1));
        gps=text("GPS · oczekiwanie",11,MUTED,false);gps.setGravity(Gravity.CENTER);drive.addView(gps,new LinearLayout.LayoutParams(-1,d(20)));
        right.addView(drive,new LinearLayout.LayoutParams(-1,0,1));gap(right,7);
        mediaCard=mediaPanel();right.addView(mediaCard,new LinearLayout.LayoutParams(-1,0,1.2f));
        dash.addView(mapFrame,new LinearLayout.LayoutParams(0,-1,60));dash.addView(right,new LinearLayout.LayoutParams(0,-1,40));
        screen.addView(dash,new FrameLayout.LayoutParams(-1,-1));show("Start");
    }
    private LinearLayout mediaPanel(){
        LinearLayout l=col();l.setBackground(outline(CARD,6,BORDER));l.setPadding(d(12),d(8),d(12),d(8));l.setGravity(Gravity.CENTER_VERTICAL);
        sourceLabel=text("MULTIMEDIA",12,RED,true);l.addView(sourceLabel,new LinearLayout.LayoutParams(-1,d(20)));
        mediaBody=row();mediaBody.setGravity(Gravity.CENTER_VERTICAL);l.addView(mediaBody,new LinearLayout.LayoutParams(-1,0,1));
        cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setImageResource(R.drawable.brand);cover.setBackground(bg(BG,6));cover.setClipToOutline(true);mediaBody.addView(cover,new LinearLayout.LayoutParams(d(66),d(66)));gap(mediaBody,10);
        metadata=col();metadata.setGravity(Gravity.CENTER_VERTICAL);mediaBody.addView(metadata,new LinearLayout.LayoutParams(0,-1,1));
        sources=row();sources.addView(button("Spotify",()->launchPackage("com.spotify.music")),new LinearLayout.LayoutParams(0,d(34),1));gap(sources,6);sources.addView(button("Radio",this::launchRadio),new LinearLayout.LayoutParams(0,d(34),1));metadata.addView(sources);sources.setVisibility(View.GONE);
        title=text("Brak odtwarzania",16,WHITE,true);title.setMaxLines(2);metadata.addView(title);
        artist=text("Wybierz źródło dźwięku",12,MUTED,false);artist.setSingleLine(true);artist.setEllipsize(android.text.TextUtils.TruncateAt.END);metadata.addView(artist);
        progress=new SeekBar(this);progress.setMax(1000);progress.setPadding(0,0,0,0);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));progress.setThumbTintList(android.content.res.ColorStateList.valueOf(WHITE));metadata.addView(progress,new LinearLayout.LayoutParams(-1,d(22)));
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){}public void onStartTrackingTouch(SeekBar s){seeking=true;}public void onStopTrackingTouch(SeekBar s){seeking=false;try{if(media!=null&&media.getMetadata()!=null&&media.getPlaybackState()!=null&&(media.getPlaybackState().getActions()&PlaybackState.ACTION_SEEK_TO)!=0)media.getTransportControls().seekTo(media.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION)*s.getProgress()/1000);}catch(Exception ignored){}}});
        LinearLayout times=row();elapsed=text("—",10,MUTED,false);duration=text("—",10,MUTED,false);times.addView(elapsed,new LinearLayout.LayoutParams(0,-2,1));times.addView(duration);metadata.addView(times);
        controls=row();controls.setGravity(Gravity.CENTER);l.addView(controls,new LinearLayout.LayoutParams(-1,d(46)));
        for(int i=0;i<3;i++){final int action=i;TextView b=button(new String[]{"◀▏","▶","▏▶"}[i],()->transport(action));b.setTextSize(18);b.setBackground(i==1?bg(RED,30):bg(Color.TRANSPARENT,6));controls.addView(b,new LinearLayout.LayoutParams(d(46),d(42)));if(i==1)play=b;if(i<2)gap(controls,12);}
        return l;
    }
    private void show(String name){
        page=name;
        if(screen.getChildCount()>1)screen.removeViewAt(1);
        dash.setVisibility((name.equals("Start")||name.equals("Mapa")||name.equals("Muzyka"))?View.VISIBLE:View.GONE);
        right.setVisibility(name.equals("Mapa")?View.GONE:View.VISIBLE);
        mapFrame.setVisibility(name.equals("Muzyka")?View.GONE:View.VISIBLE);
        drive.setVisibility(name.equals("Muzyka")||!prefs.getBoolean("speedWidget",true)?View.GONE:View.VISIBLE);
        mediaCard.setVisibility(name.equals("Start")&&!prefs.getBoolean("mediaWidget",true)?View.GONE:View.VISIBLE);
        fullMedia=name.equals("Muzyka");
        int available=getResources().getDisplayMetrics().heightPixels;
        int art=fullMedia?Math.min(d(218),(int)(available*.53f)):Math.min(d(65),(int)(available*.15f));
        cover.setLayoutParams(new LinearLayout.LayoutParams(art,art));
        LinearLayout.LayoutParams controlsLayout=new LinearLayout.LayoutParams(-1,d(46));controlsLayout.leftMargin=fullMedia?art+d(10):0;controls.setLayoutParams(controlsLayout);
        title.setTextSize(fullMedia?25:15);artist.setTextSize(fullMedia?17:11);sources.setVisibility(fullMedia?View.VISIBLE:View.GONE);
        sourceLabel.setVisibility(fullMedia?View.GONE:View.VISIBLE);
        if(name.equals("Start")&&!prefs.getBoolean("speedWidget",true)&&!prefs.getBoolean("mediaWidget",true))right.setVisibility(View.GONE);
        int ratio=prefs.getInt("ratio",60);
        mapFrame.setLayoutParams(new LinearLayout.LayoutParams(0,-1,ratio));
        right.setLayoutParams(new LinearLayout.LayoutParams(0,-1,100-ratio));
        if(name.equals("System")||name.equals("Aplikacje")||name.equals("Garaż"))screen.addView(name.equals("System")?settingsPanel():name.equals("Garaż")?garagePanel():appsPanel(),new FrameLayout.LayoutParams(-1,-1));
        for(int i=0;i<rail.getChildCount();i++){View v=rail.getChildAt(i);if(v instanceof NavIcon)((NavIcon)v).select(name.equals(((NavIcon)v).name));}
    }
    private View settingsPanel(){
        LinearLayout split=row();LinearLayout categories=col();categories.setPadding(d(4),d(4),d(6),d(4));split.addView(categories,new LinearLayout.LayoutParams(d(145),-1));
        for(String name:new String[]{"Ogólne","Wyświetlacz","Dashboard","Dźwięk","Nawigacja","Pojazd","Prywatność","Informacje"}){TextView item=button(name,()->{settingsCategory=name;show("System");});item.setGravity(Gravity.CENTER_VERTICAL);item.setBackground(name.equals(settingsCategory)?outline(0xff350b16,5,RED):bg(Color.TRANSPARENT,0));categories.addView(item,new LinearLayout.LayoutParams(-1,0,1));}
        ScrollView scroll=new ScrollView(this);LinearLayout l=col();l.setPadding(d(8),d(4),d(8),d(6));scroll.addView(l);split.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
        l.addView(text(settingsCategory,19,WHITE,true));gap(l,8);
        if(settingsCategory.equals("Dashboard")){
        l.addView(text("Proporcje mapy i multimediów",16,WHITE,true));
        SeekBar ratio=new SeekBar(this);ratio.setMax(40);ratio.setProgress(prefs.getInt("ratio",60)-30);l.addView(ratio);
        ratio.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){prefs.edit().putInt("ratio",p+30).apply();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        l.addView(button("Układy: 70/30 · 50/50 · 60/40",()->new android.app.AlertDialog.Builder(this).setTitle("Układ Dashboardu").setItems(new String[]{"Mapa 70%","Zrównoważony 50%","Domyślny 60%"},(a,i)->{ratio.setProgress(new int[]{40,20,30}[i]);}).show()));
        for(String key:new String[]{"speedWidget","mediaWidget"}){Switch toggle=new Switch(this);toggle.setText(key.equals("speedWidget")?"Prędkościomierz":"Widget multimediów");toggle.setChecked(prefs.getBoolean(key,true));toggle.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean(key,on).apply());l.addView(toggle);}
        }else if(settingsCategory.equals("Prywatność")){
        Switch w=new Switch(this);w.setText("Pogoda online (Open-Meteo)");w.setChecked(prefs.getBoolean("weather",false));w.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("weather",on).apply();lastWeather=0;if(on)refreshWeather();else weather.setText("");});l.addView(w);
        l.addView(button("Dostęp do lokalizacji",this::requestGps));
        }else if(settingsCategory.equals("Nawigacja")){
        l.addView(button("Motyw mapy: ciemny / jasny",()->{prefs.edit().putBoolean("light",!prefs.getBoolean("light",false)).apply();applyStyle();}));gap(l,8);
        l.addView(button("Włącz dostęp do GPS",this::requestGps));gap(l,8);
        }else if(settingsCategory.equals("Dźwięk")){
        l.addView(button("Dostęp do multimediów",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));gap(l,8);
        l.addView(button("Wybierz aplikację radia",this::chooseRadio));gap(l,8);
        l.addView(button("Bluetooth",()->startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))));gap(l,8);
        }else if(settingsCategory.equals("Wyświetlacz")){
        l.addView(text("Jasność ekranu H3LM",16,WHITE,true));
        SeekBar brightness=new SeekBar(this);brightness.setMax(90);brightness.setProgress(prefs.getInt("brightness",100)-10);l.addView(brightness);
        brightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){prefs.edit().putInt("brightness",p+10).apply();setBrightness();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        }else if(settingsCategory.equals("Pojazd")){
        l.addView(button("Otwórz garaż",()->show("Garaż")));
        }else if(settingsCategory.equals("Informacje")){
        l.addView(text("H3LM Car · Red Precision · 0.4.0",14,MUTED,false));
        l.addView(text("MapLibre • OpenStreetMap • OpenFreeMap",12,MUTED,false));
        }else{
        l.addView(button("Wi-Fi",()->startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS))));gap(l,8);
        l.addView(button("Ustaw H3LM jako ekran główny",()->startActivity(new Intent(Settings.ACTION_HOME_SETTINGS))));gap(l,8);
        }return split;
    }
    private View appsPanel(){
        LinearLayout container=col();container.setPadding(d(6),d(6),d(6),d(6));LinearLayout filter=row();container.addView(filter);
        EditText query=new EditText(this);query.setSingleLine();query.setTextSize(14);query.setHint("Szukaj aplikacji…");query.setPadding(d(12),0,d(10),0);query.setBackground(outline(CARD,6,BORDER));filter.addView(query,new LinearLayout.LayoutParams(0,d(40),1));gap(filter,8);
        final boolean[] onlyFavorites={false};TextView favButton=button("☆ Ulubione",()->{});filter.addView(favButton,new LinearLayout.LayoutParams(d(116),d(40)));gap(container,8);
        ScrollView scroll=new ScrollView(this);LinearLayout l=col();scroll.addView(l);container.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(launcher,0);
        Set<String> favorites=new HashSet<>(prefs.getStringSet("favorites",Collections.emptySet()));
        apps.sort(Comparator.comparing((ResolveInfo a)->!favorites.contains(a.activityInfo.packageName)).thenComparing(a->a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT)));
        Runnable render=()->{l.removeAllViews();LinearLayout line=null;int count=0;String q=query.getText().toString().toLowerCase(Locale.ROOT);
        for(ResolveInfo a:apps){String label=a.loadLabel(getPackageManager()).toString();String pkg=a.activityInfo.packageName;if(pkg.equals(getPackageName())||!label.toLowerCase(Locale.ROOT).contains(q)||(onlyFavorites[0]&&!favorites.contains(pkg)))continue;
            if(count%5==0){line=row();l.addView(line);gap(l,7);}
            LinearLayout tile=col();tile.setGravity(Gravity.CENTER);tile.setPadding(d(3),d(5),d(3),d(5));tile.setBackground(outline(CARD,7,BORDER));tile.setOnClickListener(v->launchPackage(pkg));tile.setOnLongClickListener(v->{if(!favorites.add(pkg))favorites.remove(pkg);prefs.edit().putStringSet("favorites",new HashSet<>(favorites)).apply();show("Aplikacje");return true;});
            ImageView icon=new ImageView(this);icon.setImageDrawable(a.loadIcon(getPackageManager()));icon.setScaleType(ImageView.ScaleType.FIT_CENTER);tile.addView(icon,new LinearLayout.LayoutParams(d(36),d(36)));gap(tile,4);
            TextView caption=text((favorites.contains(pkg)?"★ ":"")+label,11,WHITE,false);caption.setGravity(Gravity.CENTER);caption.setMaxLines(2);caption.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(caption,new LinearLayout.LayoutParams(-1,d(28)));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,d(84),1);lp.setMargins(d(3),0,d(3),0);line.addView(tile,lp);count++;
        }if(line!=null&&count%5!=0){for(int i=count%5;i<5;i++)line.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));}if(count==0)l.addView(text("Brak aplikacji",14,MUTED,false));};
        query.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){render.run();}public void afterTextChanged(android.text.Editable e){}});
        favButton.setOnClickListener(v->{onlyFavorites[0]=!onlyFavorites[0];favButton.setText(onlyFavorites[0]?"★ Ulubione":"☆ Ulubione");render.run();});render.run();return container;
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
        LinearLayout split=row();split.setPadding(d(4),d(4),d(4),d(4));
        LinearLayout car=col();car.setPadding(d(12),d(10),d(12),d(10));car.setBackground(outline(CARD,6,BORDER));split.addView(car,new LinearLayout.LayoutParams(0,-1,46));gap(split,8);
        car.addView(text("MÓJ POJAZD",12,RED,true),new LinearLayout.LayoutParams(-1,d(22)));
        ImageView image=new ImageView(this);image.setImageResource(R.drawable.octavia);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setContentDescription("Wizualizacja niebieskiej Škody Octavii");car.addView(image,new LinearLayout.LayoutParams(-1,0,1));
        TextView model=text(prefs.getString("car","Škoda Octavia III Combi"),17,WHITE,true);model.setMaxLines(2);car.addView(model);
        car.addView(text(prefs.getString("carDetails","2014 · 1.6 TDI · 81 kW"),12,MUTED,false));gap(car,7);
        car.addView(button("Edytuj profil",this::editCar),new LinearLayout.LayoutParams(-1,d(40)));
        LinearLayout cards=col();split.addView(cards,new LinearLayout.LayoutParams(0,-1,54));
        LinearLayout first=row();cards.addView(first,new LinearLayout.LayoutParams(-1,0,1));
        first.addView(garageTile("SERWIS","Przypomnienia",prefs.getString("serviceReminder","Ustaw termin serwisu"),this::reminderDialog),new LinearLayout.LayoutParams(0,-1,1));gap(first,8);
        LinearLayout trips=garageTile("GPS","Ostatnia podróż",tripText(),this::tripDialog);tripStatus=(TextView)trips.getChildAt(2);first.addView(trips,new LinearLayout.LayoutParams(0,-1,1));gap(cards,8);
        LinearLayout second=row();cards.addView(second,new LinearLayout.LayoutParams(-1,0,1));
        second.addView(garageTile("MAPA","Nawigacja","Otwórz mapę",()->show("Mapa")),new LinearLayout.LayoutParams(0,-1,1));gap(second,8);
        second.addView(garageTile("AUDIO","Radio","Otwórz radio samochodowe",this::launchRadio),new LinearLayout.LayoutParams(0,-1,1));return split;
    }
    private LinearLayout garageTile(String tag,String heading,String subtitle,Runnable action){
        LinearLayout tile=col();tile.setPadding(d(12),d(10),d(10),d(10));tile.setGravity(Gravity.CENTER_VERTICAL);tile.setBackground(outline(CARD,6,BORDER));tile.setOnClickListener(v->action.run());tile.setFocusable(true);
        tile.addView(text(tag,11,RED,true));TextView h=text(heading,17,WHITE,true);h.setMaxLines(2);tile.addView(h);TextView sub=text(subtitle,12,MUTED,false);sub.setMaxLines(3);tile.addView(sub);return tile;
    }
    private void editCar(){
        LinearLayout form=col();form.setPadding(d(20),0,d(20),0);EditText name=new EditText(this);name.setText(prefs.getString("car","Škoda Octavia III Combi"));form.addView(name);EditText details=new EditText(this);details.setText(prefs.getString("carDetails","2014 · 1.6 TDI · 81 kW"));form.addView(details);
        new android.app.AlertDialog.Builder(this).setTitle("Profil pojazdu").setView(form).setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(a,b)->{prefs.edit().putString("car",name.getText().toString().trim()).putString("carDetails",details.getText().toString().trim()).apply();show("Garaż");}).show();
    }
    private void reminderDialog(){
        new android.app.AlertDialog.Builder(this).setTitle("Przypomnienie serwisowe").setItems(new String[]{"Wymiana oleju","Rozrząd","Przegląd APK","Inny serwis"},(a,i)->{
            String[] kinds={"Wymiana oleju","Rozrząd","Przegląd APK","Inny serwis"};Calendar now=Calendar.getInstance();new DatePickerDialog(this,(view,y,m,day)->{String value=kinds[i]+" · "+String.format(Locale.ROOT,"%02d.%02d.%04d",day,m+1,y);prefs.edit().putString("serviceReminder",value).apply();show("Garaż");},now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH)).show();
        }).setNegativeButton("Anuluj",null).show();
    }
    private String tripText(){return tripActive?String.format(Locale.getDefault(),"Pomiar · %.1f km",tripMetres/1000f):prefs.getString("lastTrip","Brak zapisanej podróży");}
    private void tripDialog(){
        if(tripActive){new android.app.AlertDialog.Builder(this).setTitle("Pomiar podróży").setMessage(tripText()).setNegativeButton("Kontynuuj",null).setPositiveButton("Zakończ",(a,b)->finishTrip()).show();return;}
        new android.app.AlertDialog.Builder(this).setTitle("Ostatnia podróż").setMessage(tripText()+"\n\nPomiar GPS działa, gdy H3LM jest widoczny, i zapisuje tylko dystans oraz czas.").setNegativeButton("Zamknij",null).setPositiveButton("Rozpocznij",(a,b)->{if(!freshLocation()){Toast.makeText(this,"Poczekaj na sygnał GPS",Toast.LENGTH_SHORT).show();requestGps();return;}tripActive=true;tripStart=SystemClock.elapsedRealtime();tripMetres=0;tripPoint=null;show("Garaż");}).show();
    }
    private void finishTrip(){if(!tripActive)return;long min=Math.max(0,(SystemClock.elapsedRealtime()-tripStart)/60000);prefs.edit().putString("lastTrip",String.format(Locale.getDefault(),"%.1f km · %d min",tripMetres/1000f,min)).apply();tripActive=false;tripPoint=null;if(page.equals("Garaż"))show("Garaż");}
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
    private void applyStyle(){if(mapReady)map.setStyle("https://tiles.openfreemap.org/styles/"+(prefs.getBoolean("light",false)?"liberty":"fiord"));}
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
        clearRoute();destination=p;destinationLabel=label;follow=false;routeInfo.setText(label);routeBar.setVisibility(View.VISIBLE);show("Mapa");
        if(map!=null){destinationMarker=map.addMarker(new MarkerOptions().position(p).title(label));map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(p,14),350);}
        if(!freshLocation())return;
        new android.app.AlertDialog.Builder(this).setTitle("Podgląd trasy").setMessage("Obliczenie podglądu wysyła pozycję i cel do publicznego serwera OSRM. To podgląd testowy, nie nawigacja na żywo.").setNegativeButton("Nie teraz",null).setPositiveButton("Oblicz",(a,b)->previewRoute()).show();
    }
    private boolean freshLocation(){return lastLocation!=null&&SystemClock.elapsedRealtimeNanos()-lastLocation.getElapsedRealtimeNanos()<10_000_000_000L;}
    private void previewRoute(){if(!freshLocation()||destination==null)return;Location start=new Location(lastLocation);LatLng end=destination;int token=++routeRequest;routeInfo.setText("Obliczanie trasy…");
        network.execute(()->{try{OnlineData.Route r=OnlineData.preview(start,end.getLatitude(),end.getLongitude());runOnUiThread(()->{if(isDestroyed()||token!=routeRequest)return;lastRoute=r;if(map!=null)routeLine=map.addPolyline(new PolylineOptions().addAll(r.points).color(RED).width(5));routeInfo.setText(String.format(Locale.getDefault(),"%.1f km · ok. %d min · %s",r.metres/1000,Math.round(r.seconds/60),destinationLabel));});}
        catch(Exception ex){runOnUiThread(()->{if(!isDestroyed()&&token==routeRequest)routeInfo.setText("Podgląd niedostępny · użyj Jedź");});}});
    }
    private void clearRoute(){routeRequest++;destination=null;lastRoute=null;if(map!=null){if(routeLine!=null)map.removePolyline(routeLine);if(destinationMarker!=null)map.removeMarker(destinationMarker);}routeLine=null;destinationMarker=null;routeInfo.setText("");routeBar.setVisibility(View.GONE);}
    private void refreshWeather(){if(!prefs.getBoolean("weather",false)||!freshLocation())return;lastWeather=SystemClock.elapsedRealtime();Location l=new Location(lastLocation);weather.setText("Pogoda · aktualizacja…");
        network.execute(()->{try{String result=OnlineData.weather(l);runOnUiThread(()->{if(!isDestroyed()&&prefs.getBoolean("weather",false))weather.setText(result);});}catch(Exception ex){runOnUiThread(()->{if(!isDestroyed()&&prefs.getBoolean("weather",false))weather.setText("Pogoda · offline");});}});
    }
    private void refreshMedia(){try{
        MediaSessionManager mgr=(MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);
        List<MediaController> sessions=mgr.getActiveSessions(new ComponentName(this,MediaAccess.class));media=null;
        for(MediaController c:sessions){if(media==null)media=c;if(c.getPlaybackState()!=null&&c.getPlaybackState().getState()==PlaybackState.STATE_PLAYING){media=c;break;}}
        if(media==null){title.setText("Brak odtwarzania");artist.setText("Uruchom swoją muzykę");play.setText("▶");resetProgress();sourceLabel.setText("MULTIMEDIA");if(lastCover!=null){lastCover=null;cover.setImageResource(R.drawable.brand);}return;}
        MediaMetadata m=media.getMetadata();String t=m==null?null:m.getString(MediaMetadata.METADATA_KEY_TITLE),a=m==null?null:m.getString(MediaMetadata.METADATA_KEY_ARTIST);
        title.setText(t==null?"Odtwarzacz":t);artist.setText(a==null?media.getPackageName():a);play.setText(media.getPlaybackState()!=null&&media.getPlaybackState().getState()==PlaybackState.STATE_PLAYING?"Ⅱ":"▶");
        sourceLabel.setText(media.getPackageName().equals("com.spotify.music")?"SPOTIFY":"MULTIMEDIA");
        PlaybackState state=media.getPlaybackState();long total=m==null?0:m.getLong(MediaMetadata.METADATA_KEY_DURATION);
        if(state!=null&&total>0&&state.getPosition()>=0){long pos=state.getPosition();if(state.getState()==PlaybackState.STATE_PLAYING)pos+=(long)((SystemClock.elapsedRealtime()-state.getLastPositionUpdateTime())*state.getPlaybackSpeed());pos=Math.max(0,Math.min(total,pos));if(!seeking)progress.setProgress((int)(pos*1000/total));progress.setEnabled((state.getActions()&PlaybackState.ACTION_SEEK_TO)!=0);elapsed.setText(time(pos));duration.setText(time(total));}else resetProgress();
        Bitmap art=m==null?null:m.getBitmap(MediaMetadata.METADATA_KEY_ART);if(art==null&&m!=null)art=m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);if(art!=lastCover){lastCover=art;if(art==null)cover.setImageResource(R.drawable.brand);else cover.setImageBitmap(art);}
    }catch(SecurityException ex){title.setText("Podłącz multimedia");artist.setText("Dotknij ▶, aby nadać dostęp");media=null;resetProgress();}}
    private String time(long ms){long s=ms/1000;return String.format(Locale.ROOT,"%d:%02d",s/60,s%60);}
    private void resetProgress(){if(!seeking)progress.setProgress(0);progress.setEnabled(false);elapsed.setText("—");duration.setText("—");}
    private void transport(int action){if(media==null){if(action==1)startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));else show("Aplikacje");return;}MediaController.TransportControls c=media.getTransportControls();if(action==0)c.skipToPrevious();else if(action==2)c.skipToNext();else if(media.getPlaybackState()!=null&&media.getPlaybackState().getState()==PlaybackState.STATE_PLAYING)c.pause();else c.play();}
    private void requestGps(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);}else startGps();}
    private void startGps(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)return;try{locations.removeUpdates(this);locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this);}catch(SecurityException|IllegalArgumentException ex){gps.setText("GPS · niedostępny");}}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==10&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startGps();}
    @Override public void onLocationChanged(Location l){lastLocation=l;gps.setText("GPS · dokładność "+Math.round(l.getAccuracy())+" m");statusGps.setText("GPS ●");statusGps.setTextColor(0xff65c879);gauge.setSpeed(l.hasSpeed()?Math.round(l.getSpeed()*3.6f):-1);if(map!=null){LatLng p=new LatLng(l.getLatitude(),l.getLongitude());if(gpsMarker==null)gpsMarker=map.addMarker(new MarkerOptions().position(p).title("Moja pozycja").icon(locationIcon()));else gpsMarker.setPosition(p);}if(follow)center();if(prefs.getBoolean("weather",false)&&lastWeather==0)refreshWeather();if(tripActive&&l.hasAccuracy()&&l.getAccuracy()<=25){if(tripPoint!=null){float distance=tripPoint.distanceTo(l);double seconds=(l.getElapsedRealtimeNanos()-tripPoint.getElapsedRealtimeNanos())/1e9;if(seconds>0&&seconds<=15&&distance>=3&&distance/seconds<=80)tripMetres+=distance;}tripPoint=new Location(l);if(tripStatus!=null&&page.equals("Garaż"))tripStatus.setText(tripText());}}
    private Icon locationIcon(){int size=d(28);Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);android.graphics.Canvas c=new android.graphics.Canvas(b);android.graphics.Paint p=new android.graphics.Paint(3);android.graphics.Path arrow=new android.graphics.Path();arrow.moveTo(size*.5f,size*.06f);arrow.lineTo(size*.91f,size*.9f);arrow.lineTo(size*.5f,size*.70f);arrow.lineTo(size*.09f,size*.9f);arrow.close();p.setColor(RED);c.drawPath(arrow,p);p.setColor(WHITE);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(d(1.5f));c.drawPath(arrow,p);return IconFactory.getInstance(this).fromBitmap(b);}
    @Override public void onProviderEnabled(String p){}
    @Override public void onProviderDisabled(String p){lastLocation=null;gauge.setSpeed(-1);statusGps.setText("GPS —");statusGps.setTextColor(MUTED);}
    @Override public void onStatusChanged(String p,int s,Bundle e){}
    @Override public void onStart(){super.onStart();mapView.onStart();started=true;}
    @Override public void onResume(){super.onResume();mapView.onResume();active=true;setBrightness();handler.post(tick);if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)startGps();else if(!prefs.getBoolean("asked",false)){prefs.edit().putBoolean("asked",true).apply();requestGps();}}
    @Override public void onPause(){active=false;handler.removeCallbacks(tick);if(tripActive)finishTrip();if(locations!=null)locations.removeUpdates(this);mapView.onPause();super.onPause();}
    @Override public void onStop(){started=false;mapView.onStop();super.onStop();}
    @Override public void onDestroy(){network.shutdownNow();mapView.onDestroy();super.onDestroy();}
    @Override public void onLowMemory(){super.onLowMemory();mapView.onLowMemory();}
    @Override public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);mapView.onSaveInstanceState(b);}
    @Override public void onBackPressed(){if(!page.equals("Start"))show("Start");}
}
