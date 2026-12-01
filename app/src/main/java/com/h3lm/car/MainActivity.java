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
    private int BG=0xff090a0c, CARD=0xff121316, RED=0xffed0033, WHITE=0xfff5f5f5, MUTED=0xffa0a0a5, BORDER=0xff303238;
    private static final String[] THEMES={"Red Precision","Blue Precision","Emerald","Amber","Carbon","Custom"};
    private static final int[] ACCENTS={0xffed0033,0xff168aff,0xff10c991,0xffffa51f,0xffbfc5cd,0xffb44cec};
    private static final String[] WIDGETS={"Mapa","Muzyka","Prędkość","Pogoda","Zegar","Samochód","Podróż","Skróty"};
    private static final String[] KEYS={"mapWidget","mediaWidget","speedWidget","weatherWidget","clockWidget","carWidget","tripWidget","appsWidget"};
    private boolean dayMode, queueOpen=false;
    private LinearLayout queuePanel, dashExtras;
    private TextView dashClock,dashWeather,dashTrip,tripDistance,tripTime,tripAverage,shuffle,repeat,queueButton;
    private String queueSignature="";
    private String preferredMedia="";
    private final LinearLayout[] sourceTiles=new LinearLayout[5];
    private final String[] SOURCE_NAMES={"Spotify","YT Music","Bluetooth","Radio","Lokalne"};
    private String artworkKey="";
    private LinearLayout musicTabs,musicLibrary,titleRow,miniPlayer;
    private ImageView miniCover;
    private TextView miniTitle,miniArtist,miniPlay;
    private long lastConnectivityRefresh,lastDiagnosticRefresh,lastMapFollowRefresh;
    private String selectionSignature="",sourceSignature="";
    private final ExecutorService artworkExecutor=Executors.newFixedThreadPool(2);
    private final android.util.LruCache<String,Bitmap> artworkCache=new android.util.LruCache<String,Bitmap>(8*1024*1024){@Override protected int sizeOf(String key,Bitmap value){return value.getByteCount();}};
    private TextView favoriteButton, sourcePicker;
    private int musicTab=0, spotifyOffset=0;private volatile int libraryRequest=0;
    private final SpotifyRemote spotifyRemote=new SpotifyRemote();
    private final ArrayList<com.spotify.protocol.types.ListItem> remotePath=new ArrayList<>();
    private int selectedSource=-1;
    private android.graphics.drawable.Drawable albumBackdrop;
    private LinearLayout timesRow;
    private View mediaSpacerA,mediaSpacerB;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private LinearLayout root, rail, body, status, dash, right, drive, mediaCard;
    private FrameLayout screen, mapFrame;
    private TextView bluetoothStatus,wifiStatus,pageTitle,clock, gps, title, artist, play, weather, routeInfo, elapsed, duration, sourceLabel, statusGps;
    private CockpitGauge gauge;
    private LinearLayout routeBar, mediaBody, metadata, sources, controls;
    private TextView mapSearch, routeEta, endNavigation;
    private LinearLayout activeRouteControls;
    private LinearLayout navigationPanel;
    private View navigationGap;
    private ImageView maneuverIcon;
    private TextView maneuverGlyph;
    private LinearLayout maneuverCard;
    private LinearLayout mapZoom;
    private boolean remotePlaylistFallback;
    private TextView maneuverDistance,maneuverRoad,navDestination,navTime,navArrival,navLimit;
    private android.graphics.Bitmap lastManeuverBitmap;
    private SeekBar progress;
    private boolean seeking, fullMedia;
    private String settingsCategory="";private int garageTab=0;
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
    private MapView mapView; private GoogleNavigation google;
    private MapLibreMap map;
    private LocationManager locations;
    private com.google.android.gms.location.FusedLocationProviderClient fusedLocation;
    private com.google.android.gms.location.LocationCallback fusedCallback;
    private final Set<String> locationProviders=new LinkedHashSet<>();
    private String fusedState="Nie sprawdzono",locationSource="";
    private boolean locationRunning=false,mapLibStarted=false,mapLibResumed=false;
    private TextView dashboardSwap,miniManeuver,miniRoad,miniStatus,miniEta;
    private boolean dashboardMusic,largeMedia;
    private final Map<String,TextView> diagnosticValues=new LinkedHashMap<>();
    private String spotifyDiagnostic="Nie testowano";
    private boolean spotifyChecking;
    private final Map<Integer,android.bluetooth.BluetoothProfile> bluetoothProfiles=new HashMap<>();
    private final Set<Integer> bluetoothRequested=new HashSet<>();
    private Location lastLocation,limitOrigin;private final Map<String,Location> speedAnchors=new HashMap<>(); private org.json.JSONObject limitRoads; private long limitFetched,limitAttempt; private boolean limitLoading;
    private int currentRoadLimit=-1;private String speedSource="Oczekiwanie na sygnał",limitStatus="Oczekiwanie na pozycję";private long estimatedAt,lastDirectAt;private String estimateProvider="";private int estimatedKmh=-1;
    private SharedPreferences prefs;
    private MediaController media;
    private boolean follow=true, active=false, started=false, mapReady=false;
    private long followPausedAt,lastGpsAttempt;private ImageButton locateControl;
    private void pauseFollowing(){follow=false;followPausedAt=SystemClock.elapsedRealtime();updateFollowControl();}
    private void updateFollowControl(){if(locateControl!=null){locateControl.setAlpha(follow?1f:.65f);locateControl.setContentDescription(follow?"Moja lokalizacja · śledzenie aktywne":"Moja lokalizacja · wznów śledzenie");}}
    private void resumeFollowing(){follow=true;followPausedAt=0;updateFollowControl();if(!mapWanted())return;if(google!=null&&google.ready())google.recenter(freshLocation()?lastLocation:null);else if(freshLocation())center();}

    private String page="Start";
    private final Runnable tick=new Runnable(){ public void run(){
        if(!active)return;
        if(prefs.getString("appearance","Nocny").equals("Auto")){int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);if(dayMode!=(hour>=7&&hour<19)){recreate();return;}}
        long now=SystemClock.elapsedRealtime();if(now-lastConnectivityRefresh>=5000){lastConnectivityRefresh=now;refreshConnectivity();}setTextChanged(clock,new java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()));
        if(dashClock!=null)dashClock.setText(clock.getText());
        if(dashWeather!=null)dashWeather.setText(weather.length()==0?"Pogoda wyłączona":weather.getText());
        if(dashTrip!=null)dashTrip.setText(tripText());
        if(page.equals("Garaż"))updateTripStats();
        if(hasLocationPermission()&&locationEnabled()&&(!locationRunning||(!freshLocation()&&now-lastGpsAttempt>=30000)))startGps();
        if(followPausedAt>0&&mapWanted()&&!searching()&&(destination==null||google!=null&&google.activeGuidance())&&prefs.getBoolean("autoFollowGps",true)&&now-followPausedAt>=15000)resumeFollowing();
        if(lastDirectAt>0&&now-lastDirectAt>5000&&speedSource.equals("Bezpośredni odczyt GPS")){lastDirectAt=0;speedSource="Odczyt prędkości wygasł";gauge.setSpeed(-1,false);}
        if(estimatedKmh>=0&&now-estimatedAt>5000){estimatedKmh=-1;speedSource="Szacunek wygasł";gauge.setSpeed(-1,false);}
        if(!freshLocation()) {
            speedAnchors.clear();lastDirectAt=0;estimatedKmh=-1;currentRoadLimit=-1;speedSource="Brak świeżego GPS";limitStatus="Brak świeżej pozycji";gauge.setSpeed(-1,false); gauge.setLimit(-1,prefs.getBoolean("speedLimitEnabled",false),false,0); gps.setText(!hasPreciseLocation()?"GPS · wymagaj dokładnej lokalizacji":!locationEnabled()?"GPS · lokalizacja wyłączona":"GPS · oczekiwanie na sygnał");statusGps.setText("GPS —");statusGps.setTextColor(MUTED);
        }
        refreshMedia();if(fullMedia)refreshLibrarySelection();if(page.equals("Start")||page.equals("Mapa")){updateRouteControls();refreshMiniNavigation();}if(!diagnosticValues.isEmpty()&&now-lastDiagnosticRefresh>=3000){lastDiagnosticRefresh=now;refreshDiagnostics();}
        if(prefs.getBoolean("weather",false)&&lastLocation!=null&&(lastWeather==0||SystemClock.elapsedRealtime()-lastWeather>900000))refreshWeather();
        handler.postDelayed(this,prefs.getBoolean("lowPowerUi",true)&&!fullMedia&&!page.equals("Start")?2000:1000);
    }};

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("h3lm",MODE_PRIVATE);
        loadPalette();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        MapLibre.getInstance(this);
        SpotifyLibrary.restore(this);locations=(LocationManager)getSystemService(LOCATION_SERVICE);
        dashboardMusic=prefs.getBoolean("dashboardMusicFocus",prefs.getString("preset","Navigation").equals("Media Focus"));
        build(b); immersive();google=new GoogleNavigation(this,mapFrame,mapView,m->Toast.makeText(this,m,Toast.LENGTH_LONG).show());google.onChanged(()->{google.onGesture(this::pauseFollowing);updateRouteControls();syncMapRendering();refreshDiagnostics();});google.onGesture(this::pauseFollowing);google.center(lastLocation);syncMapRendering();String key=getSharedPreferences("h3lm_google",MODE_PRIVATE).getString("key","");if(!key.isEmpty()){google.voice(prefs.getBoolean("googleVoice",true));google.init(key,!prefs.getBoolean("light",dayMode));}
        if(b!=null){settingsCategory=b.getString("settingsCategory","");show(b.getString("page","Start"));}
    }
    @android.annotation.SuppressLint("MissingPermission") private void refreshConnectivity(){try{android.net.wifi.WifiManager wifi=(android.net.wifi.WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);boolean on=wifi!=null&&wifi.isWifiEnabled();wifiStatus.setText(on?"Wi-Fi ●":"Wi-Fi —");wifiStatus.setTextColor(on?WHITE:MUTED);}catch(Exception ignored){}try{if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){bluetoothStatus.setText("BT ?");return;}android.bluetooth.BluetoothAdapter bt=android.bluetooth.BluetoothAdapter.getDefaultAdapter();boolean on=bt!=null&&bt.isEnabled();bluetoothStatus.setText(on?"BT ●":"BT —");bluetoothStatus.setTextColor(on?WHITE:MUTED);}catch(Exception ignored){bluetoothStatus.setText("BT ?");}}
    private void loadPalette(){
        int index=Math.max(0,Math.min(5,prefs.getInt("theme",0)));RED=index==5?prefs.getInt("customColor",ACCENTS[5]):ACCENTS[index];
        String mode=prefs.getString("appearance","Nocny");int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);dayMode=mode.equals("Dzienny")||(mode.equals("Auto")&&hour>=7&&hour<19);
        if(dayMode){BG=0xffe7eaee;CARD=0xfff7f8fa;WHITE=0xff1b2027;MUTED=0xff5d6672;BORDER=0xffc0c8d2;if(index==4)RED=0xff596574;}
    }
    private int tint(){return (RED&0xffffff)|0x26000000;}
    private boolean widget(String key){return prefs.getBoolean(key,key.equals("mapWidget")||key.equals("speedWidget")||key.equals("mediaWidget"));}
    private float uiScale(){android.util.DisplayMetrics m=getResources().getDisplayMetrics();return LayoutMetrics.scale(m.widthPixels,m.heightPixels,m.density);}
    private int d(float v){return v==0?0:LayoutMetrics.pixels(v,getResources().getDisplayMetrics().density,uiScale());}
    private GradientDrawable bg(int c,int radius){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(d(radius));return g;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size*uiScale());t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private GradientDrawable outline(int color,int radius,int stroke){GradientDrawable g=bg(color,Math.max(10,radius));g.setStroke(d(1),stroke);return g;}
    private GradientDrawable premium(int stroke,boolean selected){int top=dayMode?0xfff9f9fa:0xff1a1b1e;int bottom=dayMode?CARD:0xff0b0c0e;if(selected){top=blend(top,RED,.24f);bottom=blend(bottom,RED,.12f);}GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});g.setCornerRadius(d(14));g.setStroke(d(1),stroke);return g;}
    private int blend(int a,int b,float t){return Color.rgb((int)(Color.red(a)*(1-t)+Color.red(b)*t),(int)(Color.green(a)*(1-t)+Color.green(b)*t),(int)(Color.blue(a)*(1-t)+Color.blue(b)*t));}
    private TextView button(String s,Runnable f){TextView t=text(s,13,WHITE,false);t.setGravity(Gravity.CENTER);t.setSingleLine();t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setPadding(d(10),0,d(10),0);t.setMinHeight(d(40));t.setBackground(premium(BORDER,false));t.setOnClickListener(v->f.run());return t;}
    private void gap(LinearLayout l,int n){View v=new View(this);l.addView(v,l.getOrientation()==LinearLayout.VERTICAL?new LinearLayout.LayoutParams(1,d(n)):new LinearLayout.LayoutParams(d(n),1));}
    private void immersive(){getWindow().getDecorView().setSystemUiVisibility(5894|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);}
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)immersive();}
    private void build(Bundle saved){
        root=col();root.setBackgroundColor(BG);
        status=row();status.setGravity(Gravity.CENTER_VERTICAL);status.setPadding(d(14),0,d(14),0);root.addView(status,new LinearLayout.LayoutParams(-1,d(38)));
        TextView label=text("H3LM",18,WHITE,true);status.addView(label);gap(status,5);status.addView(text("CAR",18,RED,true));gap(status,12);
        TextView slash=text("/",21,RED,false);status.addView(slash);gap(status,12);pageTitle=text("",16,WHITE,true);status.addView(pageTitle);
        View spacer=new View(this);status.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
        dashboardSwap=button("⇄ Zmień układ",this::toggleDashboard);dashboardSwap.setBackground(outline(CARD,8,RED));dashboardSwap.setTextColor(RED);status.addView(dashboardSwap,new LinearLayout.LayoutParams(d(112),d(30)));gap(status,8);
        bluetoothStatus=text("BT —",12,MUTED,true);status.addView(bluetoothStatus);gap(status,14);wifiStatus=text("Wi-Fi —",12,MUTED,true);status.addView(wifiStatus);gap(status,14);statusGps=text("GPS —",12,MUTED,false);status.addView(statusGps);gap(status,16);
        weather=text("",12,MUTED,false);weather.setVisibility(View.GONE);gap(status,16);
        clock=text("--:--",18,WHITE,true);status.addView(clock);
        View divider=new View(this);divider.setBackgroundColor(BORDER);root.addView(divider,new LinearLayout.LayoutParams(-1,d(1)));
        LinearLayout content=row();root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        rail=col();rail.setBackgroundColor(BG);rail.setGravity(Gravity.CENTER_HORIZONTAL);content.addView(rail,new LinearLayout.LayoutParams(Math.max(d(48),Math.min(d(92),(int)(getResources().getDisplayMetrics().widthPixels*.075f))),-1));
        for(String name:new String[]{"Start","Mapa","Muzyka","Aplikacje","Garaż","System"}){
            NavIcon nav=new NavIcon(this,name);nav.palette(RED,WHITE);nav.setOnClickListener(v->{if(name.equals("System"))settingsCategory="";if(name.equals("Muzyka")&&!page.equals("Muzyka"))musicTab=4;show(name);});rail.addView(nav,new LinearLayout.LayoutParams(-1,0,1));
        }
        body=col();body.setPadding(d(12),d(10),d(12),d(22));body.setBackground(new AmbientBackground(BG,RED,dayMode));content.addView(body,new LinearLayout.LayoutParams(0,-1,1));
        screen=new FrameLayout(this);body.addView(screen,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        dash=row();mapFrame=new FrameLayout(this);mapFrame.setBackground(bg(CARD,14));mapFrame.setClipToOutline(true);
        mapView=new MapView(this);mapView.onCreate(saved);mapFrame.addView(mapView,new FrameLayout.LayoutParams(-1,-1));
        mapView.getMapAsync(m->{map=m;mapReady=true;applyStyle();map.setCameraPosition(new CameraPosition.Builder().target(freshLocation()?new LatLng(lastLocation.getLatitude(),lastLocation.getLongitude()):new LatLng(0,0)).zoom(freshLocation()?16:2).build()); map.addOnCameraMoveStartedListener(reason->{if(reason==1)pauseFollowing();});if(follow&&freshLocation())center();});
        LinearLayout mapControls=row();mapControls.setPadding(d(8),d(8),d(8),d(8));
        mapSearch=button("⌕   Dokąd jedziemy?",this::search);mapSearch.setTextSize(17*uiScale());mapSearch.setGravity(Gravity.CENTER_VERTICAL);mapSearch.setBackground(outline(0xbb0b0d10,8,0x55ffffff));mapSearch.setTextColor(Color.WHITE);mapControls.addView(mapSearch,new LinearLayout.LayoutParams(d(255),d(50)));
        FrameLayout.LayoutParams top=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT);mapFrame.addView(mapControls,top);
        LinearLayout zoom=row();zoom.setGravity(Gravity.CENTER_VERTICAL);for(String symbol:new String[]{"+","−"}){TextView z=button(symbol,()->zoom(symbol.equals("+")?1:-1));z.setTextSize(22*uiScale());z.setTextColor(Color.WHITE);z.setBackground(outline(0x77090b0e,24,0x66ffffff));z.setContentDescription(symbol.equals("+")?"Powiększ mapę":"Pomniejsz mapę");zoom.addView(z,new LinearLayout.LayoutParams(d(42),d(42)));gap(zoom,5);}ImageButton locate=new ImageButton(this);locate.setImageResource(R.drawable.ic_map_location);locate.setScaleType(ImageView.ScaleType.FIT_CENTER);locate.setPadding(d(10),d(10),d(10),d(10));locate.setBackground(outline(0x77090b0e,24,0x66ffffff));locateControl=locate;updateFollowControl();locate.setOnClickListener(v->{if(!hasLocationPermission()||!locationEnabled()){requestGps();return;}resumeFollowing();if(!freshLocation()){startGps();Toast.makeText(this,"Oczekiwanie na aktualną pozycję GPS",Toast.LENGTH_SHORT).show();}});zoom.addView(locate,new LinearLayout.LayoutParams(d(42),d(42)));FrameLayout.LayoutParams zoomPosition=new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.BOTTOM);zoomPosition.rightMargin=d(8);zoomPosition.bottomMargin=d(48);mapFrame.addView(zoom,zoomPosition);
        mapZoom=zoom;zoomPosition.bottomMargin=d(8);zoom.setLayoutParams(zoomPosition);
        routeBar=col();routeBar.setPadding(d(10),d(8),d(10),d(8));routeBar.setBackground(outline(CARD,7,BORDER));
        routeInfo=text("",13,WHITE,true);routeInfo.setMaxLines(3);routeBar.addView(routeInfo);gap(routeBar,6);
        LinearLayout routeActions=row();TextView go=button("Rozpocznij nawigację",()->{if(destination!=null)openNavigation(destination);});go.setBackground(bg(RED,5));routeActions.addView(go,new LinearLayout.LayoutParams(0,d(42),1));gap(routeActions,6);routeActions.addView(button("×",this::clearRoute));routeBar.addView(routeActions);
        FrameLayout.LayoutParams bottom=new FrameLayout.LayoutParams(d(250),-2,Gravity.BOTTOM|Gravity.LEFT);bottom.setMargins(d(8),0,d(8),d(28));mapFrame.addView(routeBar,bottom);routeBar.setVisibility(View.GONE);
        activeRouteControls=row();activeRouteControls.setGravity(Gravity.CENTER_VERTICAL);activeRouteControls.setPadding(d(6),d(3),d(6),d(3));activeRouteControls.setBackground(outline(0xcc101216,12,0x55ffffff));endNavigation=button("✕  Zakończ",this::clearRoute);endNavigation.setTextColor(Color.WHITE);endNavigation.setBackground(bg(RED,8));activeRouteControls.addView(endNavigation,new LinearLayout.LayoutParams(d(96),d(35)));routeEta=text("",12,Color.WHITE,true);routeEta.setPadding(d(7),0,d(5),0);activeRouteControls.addView(routeEta);FrameLayout.LayoutParams routeOverlay=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);routeOverlay.bottomMargin=d(8);mapFrame.addView(activeRouteControls,routeOverlay);activeRouteControls.setVisibility(View.GONE);
        right=col();right.setPadding(d(8),0,0,0);
        drive=col();drive.setGravity(Gravity.CENTER);drive.setBackground(premium(BORDER,false));drive.setPadding(d(8),d(4),d(8),d(5));
        gauge=new CockpitGauge(this);gauge.palette(RED,WHITE,MUTED,BORDER);gauge.setGaugeStyle(prefs.getInt("gaugeStyle",0));gauge.setLimit(-1,prefs.getBoolean("speedLimitEnabled",false),false,0);drive.addView(gauge,new LinearLayout.LayoutParams(-1,0,1));
        gps=text("GPS · oczekiwanie",11,MUTED,false);gps.setGravity(Gravity.CENTER);drive.addView(gps,new LinearLayout.LayoutParams(-1,d(20)));
        right.addView(drive,new LinearLayout.LayoutParams(-1,0,1));gap(right,7);
        mediaCard=mediaPanel();right.addView(mediaCard,new LinearLayout.LayoutParams(-1,0,1.2f));
        dash.addView(mapFrame,new LinearLayout.LayoutParams(0,-1,60));dash.addView(right,new LinearLayout.LayoutParams(0,-1,40));
        screen.addView(dash,new FrameLayout.LayoutParams(-1,-1));show("Start");
    }
    private LinearLayout mediaPanel(){
        LinearLayout l=col();l.setBackground(outline(CARD,6,BORDER));l.setPadding(d(12),d(8),d(12),d(8));l.setGravity(Gravity.CENTER_VERTICAL);
        musicTabs=row();musicTabs.setVisibility(View.GONE);l.addView(musicTabs,new LinearLayout.LayoutParams(-1,d(32)));
        sourceLabel=text("MULTIMEDIA",12,RED,true);l.addView(sourceLabel,new LinearLayout.LayoutParams(-1,d(20)));
        mediaBody=row();mediaBody.setGravity(Gravity.CENTER_VERTICAL);l.addView(mediaBody,new LinearLayout.LayoutParams(-1,0,1));
        cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.FIT_CENTER);cover.setImageResource(R.drawable.brand);cover.setBackground(bg(BG,6));cover.setClipToOutline(true);cover.setOnClickListener(v->{musicTab=0;show("Muzyka");});mediaBody.addView(cover,new LinearLayout.LayoutParams(d(66),d(66)));gap(mediaBody,10);
        metadata=col();metadata.setGravity(Gravity.CENTER_VERTICAL);mediaBody.addView(metadata,new LinearLayout.LayoutParams(0,-1,1));
        title=text("Brak odtwarzania",16,WHITE,true);title.setMaxLines(2);titleRow=row();titleRow.setGravity(Gravity.CENTER_VERTICAL);titleRow.addView(title,new LinearLayout.LayoutParams(0,-2,1));favoriteButton=button("♡",this::toggleFavorite);favoriteButton.setTextSize(23);favoriteButton.setBackground(bg(Color.TRANSPARENT,0));titleRow.addView(favoriteButton,new LinearLayout.LayoutParams(d(38),d(38)));metadata.addView(titleRow);
        artist=text("Wybierz źródło dźwięku",12,MUTED,false);artist.setSingleLine(true);artist.setEllipsize(android.text.TextUtils.TruncateAt.END);metadata.addView(artist);
        sourcePicker=button("Źródło ▾",this::showSourceMenu);sourcePicker.setBackground(premium(BORDER,false));sources=row();for(int i=0;i<SOURCE_NAMES.length;i++){final int idx=i;LinearLayout tile=row();tile.setGravity(Gravity.CENTER);tile.setPadding(d(4),0,d(4),0);tile.setBackground(outline(Color.TRANSPARENT,7,BORDER));tile.setContentDescription(SOURCE_NAMES[i]);tile.setOnClickListener(v->selectSource(idx));sourceTiles[i]=tile;ImageView icon=new ImageView(this);icon.setImageDrawable(sourceIcon(i));icon.setScaleType(ImageView.ScaleType.FIT_CENTER);tile.addView(icon,new LinearLayout.LayoutParams(d(14),d(14)));gap(tile,3);TextView caption=text(SOURCE_NAMES[i],10,WHITE,false);caption.setSingleLine();caption.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(caption);sources.addView(tile,new LinearLayout.LayoutParams(0,d(30),1));if(i<4)gap(sources,4);}metadata.addView(sources);sources.setVisibility(View.GONE);
        progress=new SeekBar(this);progress.setMax(1000);progress.setPadding(0,0,0,0);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));progress.setThumbTintList(android.content.res.ColorStateList.valueOf(WHITE));metadata.addView(progress,new LinearLayout.LayoutParams(-1,d(22)));
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){}public void onStartTrackingTouch(SeekBar s){seeking=true;}public void onStopTrackingTouch(SeekBar s){seeking=false;try{if(media!=null&&media.getMetadata()!=null&&media.getPlaybackState()!=null&&(media.getPlaybackState().getActions()&PlaybackState.ACTION_SEEK_TO)!=0)media.getTransportControls().seekTo(media.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION)*s.getProgress()/1000);}catch(Exception ignored){}}});
        timesRow=row();elapsed=text("—",10,MUTED,false);duration=text("—",10,MUTED,false);timesRow.addView(elapsed,new LinearLayout.LayoutParams(0,-2,1));timesRow.addView(duration);metadata.addView(timesRow);
        controls=row();controls.setGravity(Gravity.CENTER);l.addView(controls,new LinearLayout.LayoutParams(-1,d(46)));
        shuffle=glyph("shuffle","Losowo",()->customMediaAction("shuffle"),false);controls.addView(shuffle,new LinearLayout.LayoutParams(d(38),d(38)));
        for(int i=0;i<3;i++){final int action=i;TextView b=glyph(new String[]{"prev","play","next"}[i],new String[]{"Poprzedni","Odtwórz / pauza","Następny"}[i],()->transport(action),i==1);controls.addView(b,new LinearLayout.LayoutParams(d(46),d(42)));if(i==1)play=b;}
        repeat=glyph("repeat","Powtarzaj",()->customMediaAction("repeat"),false);controls.addView(repeat,new LinearLayout.LayoutParams(d(38),d(38)));
        queueButton=glyph("queue","Kolejka",()->{queueOpen=!queueOpen;show("Muzyka");},false);controls.addView(queueButton,new LinearLayout.LayoutParams(d(38),d(38)));
        musicLibrary=col();musicLibrary.setVisibility(View.GONE);l.addView(musicLibrary,new LinearLayout.LayoutParams(-1,0,1));
        miniPlayer=row();miniPlayer.setGravity(Gravity.CENTER_VERTICAL);miniPlayer.setPadding(d(8),d(4),d(8),d(4));miniPlayer.setBackground(bg(dayMode?0xffd5e6db:0xff173326,12));miniCover=new ImageView(this);miniCover.setScaleType(ImageView.ScaleType.FIT_CENTER);miniCover.setImageResource(R.drawable.brand);miniPlayer.addView(miniCover,new LinearLayout.LayoutParams(d(42),d(42)));gap(miniPlayer,8);LinearLayout miniInfo=col();miniTitle=text("Brak odtwarzania",14,WHITE,true);miniTitle.setSingleLine();miniArtist=text("",11,MUTED,false);miniArtist.setSingleLine();miniInfo.addView(miniTitle);miniInfo.addView(miniArtist);miniPlayer.addView(miniInfo,new LinearLayout.LayoutParams(0,-2,1));miniInfo.setOnClickListener(v->{musicTab=0;renderMusicTabs();});miniPlayer.addView(glyph("prev","Poprzedni",()->transport(0),false),new LinearLayout.LayoutParams(d(42),d(42)));miniPlay=glyph("play","Odtwórz / pauza",()->transport(1),true);miniPlay.setBackground(bg(0xff1db954,100));miniPlayer.addView(miniPlay,new LinearLayout.LayoutParams(d(44),d(44)));miniPlayer.addView(glyph("next","Następny",()->transport(2),false),new LinearLayout.LayoutParams(d(42),d(42)));miniPlayer.addView(glyph("queue","Kolejka",()->{queueOpen=!queueOpen;show("Muzyka");},false),new LinearLayout.LayoutParams(d(42),d(42)));l.addView(miniPlayer,new LinearLayout.LayoutParams(-1,d(54)));miniPlayer.setVisibility(View.GONE);
        return l;
    }
    private TextView glyph(String key,String label,Runnable action,boolean main){MediaGlyph g=new MediaGlyph(this,key,main?Color.WHITE:WHITE);g.setContentDescription(label);g.setBackground(main?bg(RED,100):bg(Color.TRANSPARENT,0));g.setOnClickListener(v->action.run());return g;}
    private void detach(View v){if(v.getParent() instanceof ViewGroup)((ViewGroup)v.getParent()).removeView(v);}
    private void weighted(LinearLayout parent,View v,float weight){detach(v);parent.addView(v,parent.getOrientation()==LinearLayout.HORIZONTAL?new LinearLayout.LayoutParams(0,-1,weight):new LinearLayout.LayoutParams(-1,0,weight));v.setVisibility(View.VISIBLE);}
    private LinearLayout extraWidget(String label,TextView value,Runnable action){
        LinearLayout card=col();card.setPadding(d(8),d(5),d(8),d(5));card.setGravity(Gravity.CENTER);card.setBackground(outline(CARD,6,BORDER));card.addView(text(label,11,RED,true));value.setGravity(Gravity.CENTER);card.addView(value);if(action!=null)card.setOnClickListener(v->action.run());return card;
    }
    private View carWidget(){LinearLayout card=col();card.setPadding(d(8),d(6),d(8),d(6));card.setBackground(outline(CARD,6,BORDER));card.addView(text("MÓJ POJAZD",12,RED,true));ImageView img=new VehicleArt(this,prefs.getString("registration",""));card.addView(img,new LinearLayout.LayoutParams(-1,0,1));card.addView(text(prefs.getString("car","Škoda Octavia III Combi"),13,WHITE,true));card.setOnClickListener(v->show("Garaż"));return card;}
    private View widgetView(String key){
        switch(key){
            case "mapWidget":return page.equals("Start")&&dashboardMusic&&widget("mediaWidget")?miniNavigationCard():mapFrame;
            case "mediaWidget":return mediaCard;
            case "speedWidget":return drive;
            case "carWidget":return carWidget();
            case "clockWidget":dashClock=text(clock.getText().toString(),22,WHITE,true);return extraWidget("ZEGAR",dashClock,null);
            case "weatherWidget":dashWeather=text(weather.length()==0?"Pogoda wyłączona":weather.getText().toString(),15,WHITE,true);return extraWidget("POGODA",dashWeather,()->{settingsCategory="System";show("System");});
            case "tripWidget":dashTrip=text(tripText(),14,WHITE,true);return extraWidget("PODRÓŻ",dashTrip,()->show("Garaż"));
            default:return extraWidget("SKRÓTY",text("Ulubione aplikacje",14,WHITE,true),()->show("Aplikacje"));
        }
    }
    private void toggleDashboard(){dashboardMusic=!dashboardMusic;prefs.edit().putBoolean("dashboardMusicFocus",dashboardMusic).apply();show("Start");}
    private View miniNavigationCard(){
        LinearLayout card=col();card.setPadding(d(10),d(7),d(10),d(7));card.setBackground(premium(BORDER,false));
        LinearLayout heading=row();heading.setGravity(Gravity.CENTER_VERTICAL);heading.addView(text("NAWIGACJA",12,RED,true),new LinearLayout.LayoutParams(0,-2,1));TextView open=button("Pokaż mapę",this::toggleDashboard);heading.addView(open,new LinearLayout.LayoutParams(d(108),d(30)));card.addView(heading);
        LinearLayout detail=row();detail.setGravity(Gravity.CENTER_VERTICAL);miniManeuver=text("",32,WHITE,true);miniManeuver.setGravity(Gravity.CENTER);detail.addView(miniManeuver,new LinearLayout.LayoutParams(d(49),d(48)));LinearLayout labels=col();miniRoad=text("",16,WHITE,true);miniRoad.setMaxLines(2);labels.addView(miniRoad);miniEta=text("",11,MUTED,false);labels.addView(miniEta);detail.addView(labels,new LinearLayout.LayoutParams(0,-2,1));card.addView(detail,new LinearLayout.LayoutParams(-1,0,1));
        miniStatus=text("Mapa wstrzymana · tryb oszczędny",11,MUTED,false);card.addView(miniStatus);return card;
    }
    private void refreshMiniNavigation(){
        if(miniRoad==null)return;
        boolean activeRoute=google!=null&&google.activeGuidance();com.google.android.libraries.mapsplatform.turnbyturn.model.NavInfo info=activeRoute?google.navInfo():null;
        com.google.android.libraries.mapsplatform.turnbyturn.model.StepInfo step=info==null?null:info.getCurrentStep();Integer distance=info==null?null:info.getDistanceToCurrentStepMeters();
        String symbol=step==null?"":maneuverSymbol(step.getManeuver());miniManeuver.setText(symbol.isEmpty()?"⌖":symbol);
        String road=step==null?"":step.getFullRoadName();String instruction=step==null?"":step.getFullInstructionText();
        miniRoad.setText(activeRoute?(road!=null&&!road.isEmpty()?road:instruction!=null&&!instruction.isEmpty()?instruction:"Wskazówki głosowe"):"Dokąd jedziemy?");
        miniEta.setText(activeRoute?(distance!=null&&distance>=0?navigationDistance(distance):"Otwórz mapę, aby zobaczyć manewr"):"Brak aktywnej trasy");
        miniStatus.setText("Mapa wstrzymana · "+(activeRoute?"trasa aktywna":"tryb oszczędny"));
    }
    private boolean mapWanted(){return mapFrame!=null&&mapFrame.getParent()!=null&&(page.equals("Start")||page.equals("Mapa"));}
    private void syncMapRendering(){if(mapView==null)return;boolean visible=mapWanted();boolean wantStarted=started&&visible&&(google==null||!google.ready()),wantResumed=wantStarted&&active;
        if(mapLibResumed&&!wantResumed){mapView.onPause();mapLibResumed=false;}if(mapLibStarted&&!wantStarted){mapView.onStop();mapLibStarted=false;}
        if(wantStarted&&!mapLibStarted){mapView.onStart();mapLibStarted=true;}if(wantResumed&&!mapLibResumed){mapView.onResume();mapLibResumed=true;}
        if(google!=null)google.rendering(visible);if(visible&&active&&follow){if(freshLocation())center();else if(google!=null&&google.ready())google.recenter(null);}
    }
    private void arrange(String name){
        detach(mapFrame);detach(mediaCard);detach(drive);dash.removeAllViews();right.removeAllViews();dash.setOrientation(LinearLayout.HORIZONTAL);dashClock=null;dashWeather=null;dashTrip=null;queuePanel=null;queueSignature="";
        if(name.equals("Mapa")){weighted(dash,mapFrame,70);navigationGap=new View(this);dash.addView(navigationGap,new LinearLayout.LayoutParams(d(8),1));navigationPanel=buildNavigationPanel();dash.addView(navigationPanel,new LinearLayout.LayoutParams(0,-1,30));navigationPanel.setVisibility(View.GONE);navigationGap.setVisibility(View.GONE);return;}
        if(name.equals("Muzyka")){weighted(dash,mediaCard,queueOpen?65:100);if(queueOpen){View separator=new View(this);separator.setBackgroundColor(BORDER);dash.addView(separator,new LinearLayout.LayoutParams(d(1),-1));queuePanel=col();queuePanel.setPadding(d(9),d(7),d(8),d(7));queuePanel.setBackground(premium(BORDER,false));weighted(dash,queuePanel,35);renderQueue();}return;}
        if(!name.equals("Start"))return;
        String preset=prefs.getString("preset","Navigation");
        String primary=preset.equals("Digital Cockpit")?"carWidget":preset.equals("Media Focus")?"mediaWidget":"mapWidget";
        String[] order=prefs.getString("widgetOrder","mapWidget,mediaWidget,speedWidget,carWidget,clockWidget,weatherWidget,tripWidget,appsWidget").split(",");
        ArrayList<String> enabled=new ArrayList<>();for(String k:order)if(widget(k)&&Arrays.asList(KEYS).contains(k)&&!enabled.contains(k))enabled.add(k);
        if(enabled.isEmpty()){weighted(dash,extraWidget("DASHBOARD",text("Wybierz widżety w ustawieniach",16,WHITE,true),()->{settingsCategory="Dashboard";show("System");}),1);return;}
        if(!enabled.contains(primary)||prefs.getBoolean("customLayout",false))primary=enabled.get(0);
        if(enabled.contains("mapWidget")&&enabled.contains("mediaWidget")&&(dashboardMusic||prefs.contains("dashboardMusicFocus")))primary=dashboardMusic?"mediaWidget":"mapWidget";
        int ratio=prefs.getInt("ratio",60);ArrayList<String> small=new ArrayList<>();List<String> major=Arrays.asList("mapWidget","mediaWidget","speedWidget","carWidget");enabled.remove(primary);
        for(String k:new ArrayList<>(enabled))if(!major.contains(k)){small.add(k);enabled.remove(k);}
        dash.setOrientation(LinearLayout.VERTICAL);LinearLayout main=row();weighted(dash,main,1);
        weighted(main,widgetView(primary),enabled.isEmpty()?100:ratio);
        if(!enabled.isEmpty()){gap(main,7);right.setPadding(0,0,0,0);weighted(main,right,100-ratio);for(int i=0;i<enabled.size();i++){weighted(right,widgetView(enabled.get(i)),1);if(i+1<enabled.size())gap(right,5);}}
        if(!small.isEmpty()){gap(dash,6);LinearLayout strip=row();dash.addView(strip,new LinearLayout.LayoutParams(-1,d(62)));for(int i=0;i<small.size();i++){weighted(strip,widgetView(small.get(i)),1);if(i+1<small.size())gap(strip,5);}}
    }
    private void show(String name){
        if(!name.equals("Muzyka")){libraryRequest++;libraryTrackRows.clear();selectionSignature="";}
        if(searching())closeSearch();
        String oldPage=page;page=name;if((name.equals("Start")||name.equals("Mapa"))&&!name.equals(oldPage)&&destination==null&&prefs.getBoolean("autoFollowGps",true)){follow=true;followPausedAt=0;updateFollowControl();}pageTitle.setText(name.equals("Start")?"":name.equals("Mapa")?"Nawigacja":name.equals("Muzyka")?"Multimedia":name.equals("System")?"Ustawienia":name);
        dashboardSwap.setVisibility(name.equals("Start")&&widget("mapWidget")&&widget("mediaWidget")?View.VISIBLE:View.GONE);diagnosticValues.clear();miniManeuver=null;miniRoad=null;miniEta=null;miniStatus=null;
        if(screen.getChildCount()>1)screen.removeViewAt(1);
        dash.setVisibility((name.equals("Start")||name.equals("Mapa")||name.equals("Muzyka"))?View.VISIBLE:View.GONE);
        arrange(name);
        fullMedia=name.equals("Muzyka");largeMedia=fullMedia||name.equals("Start")&&dashboardMusic&&widget("mapWidget")&&widget("mediaWidget");
        body.setBackground(fullMedia?bg(BG,0):new AmbientBackground(BG,RED,dayMode));if(google!=null)google.compact(name.equals("Start"));updateRouteControls();syncMapRendering();refreshMiniNavigation();
        layoutMedia();
        if(name.equals("System")||name.equals("Aplikacje")||name.equals("Garaż"))screen.addView(name.equals("System")?settingsPanel():name.equals("Garaż")?garagePanel():appsPanel(),new FrameLayout.LayoutParams(-1,-1));
        for(int i=0;i<rail.getChildCount();i++){View v=rail.getChildAt(i);if(v instanceof NavIcon)((NavIcon)v).select(name.equals(((NavIcon)v).name));}
    }
    private void layoutMedia(){
        detach(controls);detach(progress);detach(timesRow);metadata.removeAllViews();
        title.setTextSize((largeMedia?29:17)*uiScale());artist.setTextSize((largeMedia?18:13)*uiScale());elapsed.setTextSize((largeMedia?12:10)*uiScale());duration.setTextSize((largeMedia?12:10)*uiScale());
        sources.setVisibility(View.GONE);sourceLabel.setVisibility(fullMedia?View.GONE:View.VISIBLE);
        shuffle.setVisibility(fullMedia?View.VISIBLE:View.GONE);repeat.setVisibility(fullMedia?View.VISIBLE:View.GONE);queueButton.setVisibility(fullMedia&&!queueOpen?View.VISIBLE:View.GONE);
        for(int i=0;i<controls.getChildCount();i++){View v=controls.getChildAt(i);boolean main=v==play;int size=d(largeMedia?(main?72:44):(main?38:30));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(size,size);lp.setMargins(d(largeMedia?8:3),0,d(largeMedia?8:3),0);v.setLayoutParams(lp);}
        miniPlayer.setVisibility(fullMedia&&musicTab!=0?View.VISIBLE:View.GONE);musicTabs.setVisibility(fullMedia?View.VISIBLE:View.GONE);favoriteButton.setVisibility(fullMedia?View.VISIBLE:View.GONE);
        if(largeMedia){
            mediaCard.setPadding(d(14),d(10),d(14),d(10));metadata.setPadding(0,d(14),0,d(12));metadata.setGravity(Gravity.CENTER_VERTICAL);
            metadata.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));metadata.addView(sourcePicker,new LinearLayout.LayoutParams(d(100),d(30)));gap(metadata,8);metadata.addView(titleRow);gap(metadata,3);metadata.addView(artist);metadata.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));
            detach(progress);detach(timesRow);mediaCard.addView(progress,new LinearLayout.LayoutParams(-1,d(24)));mediaCard.addView(timesRow);mediaCard.addView(controls,new LinearLayout.LayoutParams(-1,d(78)));metadata.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));
            applyAlbumAmbient(false);if(fullMedia)renderMusicTabs();else{mediaBody.setVisibility(View.VISIBLE);musicLibrary.setVisibility(View.GONE);progress.setVisibility(View.VISIBLE);timesRow.setVisibility(View.VISIBLE);controls.setVisibility(View.VISIBLE);}
        }else{
            mediaBody.setVisibility(View.VISIBLE);musicLibrary.setVisibility(View.GONE);progress.setVisibility(View.VISIBLE);timesRow.setVisibility(View.VISIBLE);controls.setVisibility(View.VISIBLE);mediaCard.setPadding(d(10),d(6),d(10),d(6));metadata.setPadding(0,0,0,0);metadata.setGravity(Gravity.CENTER_VERTICAL);metadata.addView(titleRow);metadata.addView(artist);metadata.addView(progress,new LinearLayout.LayoutParams(-1,d(20)));metadata.addView(timesRow);
            mediaCard.addView(controls,new LinearLayout.LayoutParams(-1,d(42)));applyAlbumAmbient(false);
        }
        mediaCard.post(()->{if(mediaCard.getWidth()<=0)return;int h=mediaCard.getHeight(),w=mediaCard.getWidth();int size=largeMedia?Math.min((int)(w*.44f),Math.max(d(36),mediaBody.getHeight()-d(10))):Math.min(d(95),(int)(h*.47f));size=Math.max(d(28),size);cover.setLayoutParams(new LinearLayout.LayoutParams(size,size));});
    }
    private void renderMusicTabs(){
        libraryRequest++;libraryTrackRows.clear();selectionSignature="";applyAlbumAmbient(false);musicTabs.removeAllViews();if(musicTab==1)musicTab=2;String[] labels={"Dla Ciebie","Szukaj","Biblioteka","Ulubione","Odtwarzacz"};int[] ids={4,5,2,3,0};miniPlayer.setVisibility(musicTab==0?View.GONE:View.VISIBLE);for(int i=0;i<labels.length;i++){final int idx=ids[i];TextView b=button(labels[i],()->{musicTab=idx;spotifyOffset=0;collectionUri="";remotePlaylistFallback=false;remotePath.clear();renderMusicTabs();});b.setBackground(idx==musicTab?bg(musicTab==0?RED:0xff1db954,18):bg(dayMode?0xffe1e4e7:0xff1b1d20,18));if(idx==musicTab)b.setTextColor(Color.WHITE);musicTabs.addView(b,new LinearLayout.LayoutParams(0,d(30),1));if(i<labels.length-1)gap(musicTabs,6);}
        mediaBody.setVisibility(musicTab==0?View.VISIBLE:View.GONE);musicLibrary.setVisibility(musicTab==0?View.GONE:View.VISIBLE);progress.setVisibility(musicTab==0?View.VISIBLE:View.GONE);timesRow.setVisibility(musicTab==0?View.VISIBLE:View.GONE);controls.setVisibility(musicTab==0?View.VISIBLE:View.GONE);if(musicTab==0)return;musicLibrary.removeAllViews();musicLibrary.setPadding(d(12),d(12),d(12),d(12));if(musicTab==5){renderSpotifySearch();return;}if(musicTab==4||musicTab==2&&remotePlaylistFallback){renderRemoteLibrary();return;}if(SpotifyLibrary.connected()){renderSpotifyLibrary();return;}musicLibrary.addView(button("Połącz bibliotekę Spotify",this::configureSpotify));gap(musicLibrary,8);if(musicTab==2){musicLibrary.addView(button("Playlisty polecane przez Spotify",this::showRemotePlaylists));gap(musicLibrary,8);}
        if(musicTab==3){musicLibrary.addView(text("Ulubione w H3LM",18,WHITE,true));gap(musicLibrary,7);Set<String> saved=prefs.getStringSet("favoriteTracks",Collections.emptySet());if(saved.isEmpty())musicLibrary.addView(text("Zapisz utwór sercem w odtwarzaczu.",13,MUTED,false));else{ScrollView scroll=new ScrollView(this);LinearLayout list=col();scroll.addView(list);musicLibrary.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));for(String s:saved){String[] parts=s.split("\\|",4);if(parts.length==4){TextView item=button(parts[2]+" · "+parts[3],()->{if(media!=null&&media.getPackageName().equals(parts[0])&&!parts[1].isEmpty()&&media.getPlaybackState()!=null&&(media.getPlaybackState().getActions()&PlaybackState.ACTION_PLAY_FROM_MEDIA_ID)!=0)media.getTransportControls().playFromMediaId(parts[1],null);else launchPackage(parts[0]);});list.addView(item);gap(list,5);}}}return;}
        musicLibrary.addView(text(musicTab==1?"Albumy":"Playlisty",18,WHITE,true));gap(musicLibrary,7);String info=musicTab==1&&media!=null&&media.getMetadata()!=null?media.getMetadata().getString(MediaMetadata.METADATA_KEY_ALBUM):musicTab==2&&media!=null&&media.getQueueTitle()!=null?media.getQueueTitle().toString():null;
        if(info!=null&&!info.isEmpty())musicLibrary.addView(text((musicTab==1?"Aktualny album: ":"Aktualna kolejka: ")+info,15,WHITE,true));gap(musicLibrary,8);musicLibrary.addView(text("Pełna biblioteka zależy od dostępu udostępnianego przez źródło.",12,MUTED,false));gap(musicLibrary,8);musicLibrary.addView(button("Otwórz bibliotekę w odtwarzaczu",()->{if(media!=null)launchPackage(media.getPackageName());else if(selectedSource>=0)selectSource(selectedSource);else selectSource(0);}));
    }
    private void renderSpotifySearch(){
        ++libraryRequest;musicLibrary.removeAllViews();LinearLayout bar=row();EditText query=new EditText(this);query.setSingleLine();query.setTextColor(WHITE);query.setHintTextColor(MUTED);query.setHint("Utwór, wykonawca lub playlista");bar.addView(query,new LinearLayout.LayoutParams(0,d(48),1));gap(bar,8);
        ScrollView scroll=new ScrollView(this);LinearLayout results=col();scroll.addView(results);
        Runnable run=()->{String term=query.getText().toString().trim();if(term.isEmpty())return;if(!SpotifyLibrary.connected()){configureSpotify();return;}final int request=++libraryRequest;results.removeAllViews();results.addView(text("Szukam…",14,MUTED,false));network.execute(()->{try{org.json.JSONObject data=SpotifyLibrary.search(term);runOnUiThread(()->{if(isDestroyed()||request!=libraryRequest||musicTab!=5||!fullMedia)return;results.removeAllViews();spotifyRows=results;libraryTrackRows.clear();selectionSignature="";org.json.JSONObject tracks=data.optJSONObject("tracks");org.json.JSONArray items=tracks==null?null:tracks.optJSONArray("items");results.addView(text("Utwory",19,WHITE,true));if(items!=null)for(int i=0;i<items.length();i++){org.json.JSONObject track=items.optJSONObject(i);if(track!=null)spotifyTrack(track);}org.json.JSONObject playlists=data.optJSONObject("playlists");org.json.JSONArray collections=playlists==null?null:playlists.optJSONArray("items");results.addView(text("Playlisty",19,WHITE,true));spotifyGridCount=0;spotifyGridRow=null;if(collections!=null)for(int i=0;i<collections.length();i++){org.json.JSONObject item=collections.optJSONObject(i);if(item!=null&&!item.optString("uri").isEmpty())spotifyTile(item,2);}if((items==null||items.length()==0)&&(collections==null||collections.length()==0))results.addView(text("Brak wyników",14,MUTED,false));});}catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&request==libraryRequest){results.removeAllViews();results.addView(text("Nie udało się wyszukać. Sprawdź konto i internet.",14,MUTED,false));}});}});};
        bar.addView(button("Szukaj",run),new LinearLayout.LayoutParams(d(95),d(48)));query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);query.setOnEditorActionListener((v,id,event)->{if(id==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){run.run();return true;}return false;});musicLibrary.addView(bar);gap(musicLibrary,8);musicLibrary.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
    }
    private void configureSpotify(){if(SpotifyLibrary.connected()){new android.app.AlertDialog.Builder(this).setTitle("Spotify · konto").setMessage("Biblioteka Web API: połączona. App Remote: "+(spotifyRemote.ready()?"połączone":"niepołączone")+". Możesz odnowić zgodę bez usuwania poprzedniej sesji.").setNegativeButton("Zamknij",null).setNeutralButton("Rozłącz",(d,i)->{SpotifyLibrary.disconnect();spotifyRemote.disconnect();getSharedPreferences("h3lm_spotify",MODE_PRIVATE).edit().remove("remoteApproved").apply();if(page.equals("Muzyka"))renderMusicTabs();}).setPositiveButton("Odnów zgodę",(d,i)->authorizeSpotify()).show();return;}authorizeSpotify();}
    private void authorizeSpotify(){EditText id=new EditText(this);id.setSingleLine();id.setHint("Spotify Client ID");id.setText(spotifyClient());new android.app.AlertDialog.Builder(this).setTitle("Autoryzacja Spotify").setMessage("Zaloguj się na to samo konto co w aplikacji Spotify. Redirect URI: http://127.0.0.1:8765/callback. W Spotify Developer wybierz Web API i Android SDK. Nie wpisuj Client Secret.").setView(id).setNegativeButton("Anuluj",null).setPositiveButton("Autoryzuj",(d,i)->{String value=id.getText().toString().trim();SpotifyLibrary.connect(this,value,m->{if(isDestroyed())return;if(m.equals("Spotify połączone.")){getSharedPreferences("h3lm_spotify",MODE_PRIVATE).edit().putString("client",value).remove("remoteApproved").apply();spotifyRemote.disconnect();}Toast.makeText(this,m,Toast.LENGTH_LONG).show();if(page.equals("Muzyka"))renderMusicTabs();});}).show();}
    private void spotifyRemoteError(String error){if(isDestroyed())return;new android.app.AlertDialog.Builder(this).setTitle("Spotify · "+error).setMessage("Sprawdź, czy oficjalne Spotify jest zainstalowane i zalogowane. W Spotify Developer wybierz Android SDK, dodaj pakiet com.h3lm.car oraz SHA-1 aktualnego APK:\n89:F1:95:B8:0E:5F:01:CD:07:CB:88:33:A8:2C:3E:31:50:BF:6A:FA\nRedirect URI: http://127.0.0.1:8765/callback. Następnie odnów zgodę.").setPositiveButton("Odnów zgodę",(a,b)->authorizeSpotify()).setNeutralButton("Spotify Developer",(a,b)->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://developer.spotify.com/dashboard")))).setNegativeButton("Zamknij",null).show();}
    private String collectionUri="",collectionName="",collectionArt="";
    private ScrollView spotifyScroll;private LinearLayout spotifyRows,spotifyGridRow;private TextView spotifyLoading;private int spotifyGridCount;private boolean spotifyBusy,spotifyMore,derivedAlbums;
    private final Set<String> derivedAlbumUris=new HashSet<>();private final List<LibraryTrackRow> libraryTrackRows=new ArrayList<>();private TextView spotifyHeading;
    private void renderSpotifyLibrary(){
        final int token=++libraryRequest;spotifyOffset=0;spotifyBusy=false;spotifyMore=true;spotifyGridCount=0;spotifyGridRow=null;derivedAlbums=false;derivedAlbumUris.clear();libraryTrackRows.clear();selectionSignature="";spotifyHeading=null;
        musicLibrary.removeAllViews();
        LinearLayout heading=row();heading.setGravity(Gravity.CENTER_VERTICAL);
        if(!collectionUri.isEmpty()){
            heading.addView(button("‹",()->{collectionUri="";renderSpotifyLibrary();}),new LinearLayout.LayoutParams(d(44),d(42)));
            gap(heading,7);ImageView art=new ImageView(this);art.setScaleType(ImageView.ScaleType.FIT_CENTER);heading.addView(art,new LinearLayout.LayoutParams(d(64),d(64)));loadSpotifyImage(art,collectionArt);gap(heading,8);
            TextView name=text(collectionName,19,WHITE,true);name.setMaxLines(2);heading.addView(name,new LinearLayout.LayoutParams(0,-2,1));heading.addView(button("▶",()->playSpotify(collectionUri)),new LinearLayout.LayoutParams(d(48),d(48)));gap(heading,5);heading.addView(button("Spotify ↗",()->openSpotify(collectionUri)),new LinearLayout.LayoutParams(d(89),d(42)));
        }else{spotifyHeading=text(musicTab==1?"Twoje albumy":musicTab==2?"Twoje playlisty":"Ulubione utwory",20,WHITE,true);heading.addView(spotifyHeading,new LinearLayout.LayoutParams(0,-2,1));TextView open=button("Spotify ↗",()->launchPackage("com.spotify.music"));open.setBackground(bg(dayMode?0xffe1e4e7:0xff25272a,18));heading.addView(open,new LinearLayout.LayoutParams(d(96),d(36)));}
        musicLibrary.addView(heading);gap(musicLibrary,6);
        if(collectionUri.isEmpty()){TextView account=text("Spotify · sprawdzanie konta…",12,MUTED,false);musicLibrary.addView(account);network.execute(()->{try{org.json.JSONObject profile=SpotifyLibrary.profile();String name=profile.optString("display_name",profile.optString("id",""));runOnUiThread(()->{if(!isDestroyed()&&token==libraryRequest)account.setText(name.isEmpty()?"Spotify · konto połączone":"Spotify · "+name);});}catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&token==libraryRequest)account.setText("Spotify · nie udało się potwierdzić konta");});}});}
        spotifyScroll=new ScrollView(this);spotifyScroll.setVerticalScrollBarEnabled(false);spotifyRows=col();spotifyScroll.addView(spotifyRows);musicLibrary.addView(spotifyScroll,new LinearLayout.LayoutParams(-1,0,1));
        spotifyLoading=text("",12,MUTED,false);musicLibrary.addView(spotifyLoading);
        spotifyScroll.setOnScrollChangeListener((v,x,y,ox,oy)->{if(token==libraryRequest&&spotifyMore&&!spotifyBusy&&y+spotifyScroll.getHeight()>=spotifyRows.getHeight()-d(100))loadSpotifyPage(token);});
        loadSpotifyPage(token);
    }
    private void loadSpotifyPage(int token){
        if(token!=libraryRequest||spotifyBusy||!spotifyMore)return;spotifyBusy=true;spotifyLoading.setText("Pobieranie…");final int tab=musicTab,offset=spotifyOffset;final String contextUri=collectionUri;
        final boolean wasDerived=derivedAlbums;network.execute(()->{try{org.json.JSONObject first=contextUri.isEmpty()?SpotifyLibrary.page(wasDerived?3:tab,offset):SpotifyLibrary.children(contextUri,offset);boolean derive=wasDerived;if(contextUri.isEmpty()&&tab==1&&offset==0&&!wasDerived&&(first.optJSONArray("items")==null||first.optJSONArray("items").length()==0)){first=SpotifyLibrary.page(3,0);derive=true;}final org.json.JSONObject data=first;final boolean useDerived=derive;runOnUiThread(()->{
            if(isDestroyed()||token!=libraryRequest||musicTab!=tab||!page.equals("Muzyka"))return;
            derivedAlbums=useDerived;if(derivedAlbums&&spotifyHeading!=null)spotifyHeading.setText("Albumy z ulubionych utworów");org.json.JSONArray items=data.optJSONArray("items");int count=items==null?0:items.length();
            for(int i=0;i<count;i++){org.json.JSONObject entry=items.optJSONObject(i);if(entry==null)continue;org.json.JSONObject obj;
                if(!contextUri.isEmpty()){if(contextUri.startsWith("spotify:playlist:")){obj=entry.optJSONObject("item");if(obj==null)obj=entry.optJSONObject("track");}else obj=entry;}
                else if(useDerived){org.json.JSONObject track=entry.optJSONObject("track");obj=track==null?null:track.optJSONObject("album");if(obj!=null&&!derivedAlbumUris.add(obj.optString("uri")))continue;}
                else obj=tab==1?entry.optJSONObject("album"):tab==3?entry.optJSONObject("track"):entry;
                if(obj==null||obj.optString("uri").isEmpty())continue;
                if(contextUri.isEmpty()&&(tab==1||tab==2))spotifyTile(obj,tab);else spotifyTrack(obj);
            }
            spotifyBusy=false;spotifyOffset=offset+count;spotifyMore=count>0&&!data.isNull("next")&&!data.optString("next").isEmpty();spotifyLoading.setText("");if(spotifyOffset==0){if(tab==2&&contextUri.isEmpty()&&spotifyRemote.ready()){showRemotePlaylists();return;}libraryEmpty(tab==1?"Nie ma zapisanych albumów":"Spotify nie zwróciło elementów",tab==2?"Spotify nie udostępnia zapisanych playlist przez Web API. Możesz przeglądać polecane playlisty i Radio.":tab==1?"Zapisz album lub polub utwory w Spotify.":"Sprawdź konto i uprawnienia biblioteki.",null);if(contextUri.isEmpty()){if(tab==2){spotifyRows.addView(button("Playlisty polecane przez Spotify",this::showRemotePlaylists));gap(spotifyRows,6);}spotifyRows.addView(button("Odnów zgodę Spotify",this::authorizeSpotify));gap(spotifyRows,6);spotifyRows.addView(button("Odśwież bibliotekę",this::renderSpotifyLibrary));}}
            spotifyScroll.post(()->{if(token==libraryRequest&&spotifyMore&&!spotifyBusy&&spotifyRows.getHeight()<=spotifyScroll.getHeight()+d(60))loadSpotifyPage(token);});
        });}catch(Exception ex){runOnUiThread(()->{if(isDestroyed()||token!=libraryRequest||!page.equals("Muzyka"))return;spotifyBusy=false;spotifyMore=false;spotifyLoading.setText("");boolean forbidden=ex instanceof SpotifyLibrary.ApiError&&((SpotifyLibrary.ApiError)ex).status==403;String msg=forbidden?"Spotify udostępnia utwory tylko z playlist, których jesteś właścicielem lub współtwórcą.":ex instanceof SpotifyLibrary.ApiError&&((SpotifyLibrary.ApiError)ex).status==429?"Limit zapytań Spotify. Spróbuj później.":"Sprawdź połączenie i spróbuj ponownie.";if(forbidden&&!contextUri.isEmpty())libraryEmpty("Zawartość niedostępna w H3LM",msg,()->openSpotify(contextUri));else libraryEmpty("Nie udało się wczytać",msg,SpotifyLibrary.connected()?this::renderSpotifyLibrary:this::configureSpotify);});}});
    }
    private void libraryEmpty(String title,String detail,Runnable action){LinearLayout empty=col();empty.setGravity(Gravity.CENTER);empty.setPadding(d(10),d(25),d(10),d(18));TextView glyph=text("♫",35,0xff1db954,true);glyph.setGravity(Gravity.CENTER);empty.addView(glyph);gap(empty,8);TextView heading=text(title,18,WHITE,true);heading.setGravity(Gravity.CENTER);empty.addView(heading);gap(empty,6);TextView desc=text(detail,13,MUTED,false);desc.setGravity(Gravity.CENTER);empty.addView(desc);if(action!=null){gap(empty,10);TextView b=button(collectionUri.isEmpty()?"Ponów":"Otwórz Spotify",action);b.setBackground(bg(0xff1db954,20));b.setTextColor(Color.WHITE);empty.addView(b,new LinearLayout.LayoutParams(d(180),d(40)));}spotifyRows.addView(empty,new LinearLayout.LayoutParams(-1,-2));}
    private String spotifyArt(org.json.JSONObject obj){if(obj==null)return "";org.json.JSONObject album=obj.optJSONObject("album");org.json.JSONArray images=(album==null?obj:album).optJSONArray("images");if(images!=null&&images.length()>0&&images.optJSONObject(0)!=null)return images.optJSONObject(0).optString("url");return "";}
    private String spotifyArtists(org.json.JSONObject obj){org.json.JSONArray a=obj.optJSONArray("artists");StringBuilder names=new StringBuilder();if(a!=null)for(int i=0;i<a.length();i++){org.json.JSONObject artist=a.optJSONObject(i);if(artist!=null){if(names.length()>0)names.append(", ");names.append(artist.optString("name"));}}return names.toString();}
    private void spotifyTile(org.json.JSONObject obj,int tab){
        int columns=queueOpen?3:4;if(spotifyGridCount%columns==0){spotifyGridRow=row();spotifyGridRow.setWeightSum(columns);spotifyRows.addView(spotifyGridRow,new LinearLayout.LayoutParams(-1,-2));}
        String uri=obj.optString("uri"),name=obj.optString("name"),art=spotifyArt(obj);
        LinearLayout tile=col();tile.setPadding(d(10),d(8),d(10),d(9));tile.setGravity(Gravity.CENTER_HORIZONTAL);tile.setBackground(bg(dayMode?0xffe1e4e7:0xff17191c,10));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(d(4),d(4),d(4),d(4));spotifyGridRow.addView(tile,lp);
        ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setBackground(bg(CARD,9));image.setClipToOutline(true);tile.addView(image,new LinearLayout.LayoutParams(-1,d(130)));tile.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{int size=Math.min(r-l-d(20),d(160));if(size>0&&image.getLayoutParams().height!=size)image.setLayoutParams(new LinearLayout.LayoutParams(size,size));});loadSpotifyImage(image,art);
        gap(tile,5);TextView title=text(name,14,WHITE,true);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(title,new LinearLayout.LayoutParams(-1,d(38)));
        String sub=tab==1?spotifyArtists(obj):obj.optJSONObject("owner")==null?"Playlist":obj.optJSONObject("owner").optString("display_name","Playlist");TextView desc=text(sub,11,MUTED,false);desc.setSingleLine(true);desc.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(desc);
        tile.setOnClickListener(v->{collectionUri=uri;collectionName=name;collectionArt=art;if(musicTab==5){musicTab=2;renderMusicTabs();}else renderSpotifyLibrary();});spotifyGridCount++;
    }
    private static final class LibraryTrackRow{final LinearLayout row;final TextView title,indicator;final String name,artist;LibraryTrackRow(LinearLayout row,TextView title,TextView indicator,String name,String artist){this.row=row;this.title=title;this.indicator=indicator;this.name=name;this.artist=artist;}}
    private void refreshLibrarySelection(){if(!fullMedia||musicTab==0)return;String currentTitle=title==null?"":title.getText().toString(),currentArtist=artist==null?"":artist.getText().toString();String sig=currentTitle+"|"+currentArtist+"|"+libraryTrackRows.size()+"|"+(media==null?"":media.getPackageName());if(sig.equals(selectionSignature))return;selectionSignature=sig;for(LibraryTrackRow entry:libraryTrackRows){boolean now=media!=null&&media.getPackageName().equals("com.spotify.music")&&entry.name.equalsIgnoreCase(currentTitle)&&(!entry.artist.isEmpty()&&currentArtist.toLowerCase(Locale.ROOT).contains(entry.artist.split(",")[0].toLowerCase(Locale.ROOT)));entry.title.setTextColor(now?0xff1db954:WHITE);entry.indicator.setText(now?"▮▮▮":"");entry.row.setBackgroundColor(now?(dayMode?0xffd5f0df:0xff163021):Color.TRANSPARENT);}}
    private void spotifyTrack(org.json.JSONObject obj){
        String name=obj.optString("name"),uri=obj.optString("uri"),artistName=spotifyArtists(obj),art=spotifyArt(obj);if(art.isEmpty())art=collectionArt;
        LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(d(6),d(5),d(7),d(5));ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setBackground(bg(CARD,7));image.setClipToOutline(true);line.addView(image,new LinearLayout.LayoutParams(d(49),d(49)));loadSpotifyImage(image,art);gap(line,12);LinearLayout labels=col();labels.setGravity(Gravity.CENTER_VERTICAL);TextView label=text(name,16,WHITE,true);label.setSingleLine(true);label.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(label);TextView sub=text(artistName,12,MUTED,false);sub.setSingleLine(true);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(sub);line.addView(labels,new LinearLayout.LayoutParams(0,-1,1));TextView indicator=text("",14,0xff1db954,true);indicator.setGravity(Gravity.CENTER);line.addView(indicator,new LinearLayout.LayoutParams(d(36),-1));long ms=obj.optLong("duration_ms",0);TextView duration=text(ms>0?String.format(Locale.ROOT,"%d:%02d",ms/60000,(ms/1000)%60):"",12,MUTED,false);duration.setGravity(Gravity.CENTER);line.addView(duration,new LinearLayout.LayoutParams(d(48),-1));TextView menu=button("⋯",()->{});menu.setContentDescription("Opcje utworu");menu.setBackground(bg(Color.TRANSPARENT,0));menu.setTextSize(25*uiScale());menu.setOnClickListener(v->{android.widget.PopupMenu popup=new android.widget.PopupMenu(this,menu);popup.getMenu().add("Odtwórz").setOnMenuItemClickListener(item->{playSpotify(uri);return true;});popup.getMenu().add("Otwórz w Spotify").setOnMenuItemClickListener(item->{openSpotify(uri);return true;});popup.show();});line.addView(menu,new LinearLayout.LayoutParams(d(46),d(40)));line.setOnClickListener(v->playSpotify(uri));spotifyRows.addView(line,new LinearLayout.LayoutParams(-1,d(62)));View divider=new View(this);divider.setBackgroundColor(dayMode?0xffd5d8dc:0xff202225);spotifyRows.addView(divider,new LinearLayout.LayoutParams(-1,d(1)));libraryTrackRows.add(new LibraryTrackRow(line,label,indicator,name,artistName));refreshLibrarySelection();
    }
    private void playSpotify(String uri){
        if(spotifyRemote.ready()){spotifyRemote.playUri(uri,()->{},e->playWebSpotify(uri));return;}
        playWebSpotify(uri);
    }
    private String spotifyClient(){String id=SpotifyLibrary.clientId();return id.isEmpty()?getSharedPreferences("h3lm_spotify",MODE_PRIVATE).getString("client",""):id;}
    private void reconnectSpotify(){if(!spotifyRemote.ready()&&getSharedPreferences("h3lm_spotify",MODE_PRIVATE).getBoolean("remoteApproved",false)&&!spotifyClient().isEmpty())spotifyRemote.connect(this,spotifyClient(),false,()->{if(!isDestroyed()&&page.equals("Muzyka")&&(musicTab==4||musicTab==2&&remotePlaylistFallback))renderRemoteLibrary();},e->{});}
    private void playWebSpotify(String uri){network.execute(()->{try{SpotifyLibrary.play(uri);}catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;new android.app.AlertDialog.Builder(this).setTitle("Odtwarzanie Spotify").setMessage("Połącz natywną aplikację Spotify, aby odtwarzać bez wybierania urządzenia w Web API.").setPositiveButton("Połącz i odtwórz",(a,b)->spotifyRemote.connect(this,spotifyClient(),()->spotifyRemote.playUri(uri,()->{},this::spotifyMessage),this::spotifyMessage)).setNeutralButton("Otwórz Spotify",(a,b)->openSpotify(uri)).setNegativeButton("Anuluj",null).show();});}});}
    private void spotifyMessage(String message){runOnUiThread(()->{if(!isDestroyed())Toast.makeText(this,message,Toast.LENGTH_LONG).show();});}
    private void showRemotePlaylists(){remotePlaylistFallback=true;remotePath.clear();renderRemoteLibrary();}
    private boolean remoteVisible(int token){return !isDestroyed()&&token==libraryRequest&&(musicTab==4||musicTab==2&&remotePlaylistFallback)&&page.equals("Muzyka");}
    private void renderRemoteLibrary(){
        final int token=++libraryRequest;musicLibrary.removeAllViews();
        if(!spotifyRemote.ready()){
            musicLibrary.addView(text(remotePlaylistFallback?"Spotify · Polecane playlisty":"Spotify · Dla Ciebie",20,WHITE,true));gap(musicLibrary,8);
            musicLibrary.addView(text("Polecane kolekcje dostępne przez oficjalną aplikację Spotify. Nie wszystkie playlisty Radio są udostępniane.",13,MUTED,false));gap(musicLibrary,12);
            musicLibrary.addView(button("Połącz aplikację Spotify",()->{if(spotifyClient().isEmpty()){configureSpotify();return;}spotifyRemote.connect(this,spotifyClient(),()->{getSharedPreferences("h3lm_spotify",MODE_PRIVATE).edit().putBoolean("remoteApproved",true).apply();if(remoteVisible(token))renderRemoteLibrary();},this::spotifyRemoteError);}));gap(musicLibrary,6);
            musicLibrary.addView(button("Odnów zgodę i sprawdź konto",this::authorizeSpotify));
            return;
        }
        com.spotify.protocol.types.ListItem parent=remotePath.isEmpty()?null:remotePath.get(remotePath.size()-1);
        LinearLayout heading=row();heading.setGravity(Gravity.CENTER_VERTICAL);
        if(parent!=null){heading.addView(button("‹",()->{remotePath.remove(remotePath.size()-1);renderRemoteLibrary();}),new LinearLayout.LayoutParams(d(44),d(40)));gap(heading,8);}
        heading.addView(text(parent==null?(remotePlaylistFallback?"Polecane playlisty i Radio":"Dla Ciebie · Spotify"):parent.title,19,WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
        if(remotePlaylistFallback&&parent==null)heading.addView(button("Zapisane ↻",()->{remotePlaylistFallback=false;remotePath.clear();renderSpotifyLibrary();}),new LinearLayout.LayoutParams(d(94),d(40)));
        if(parent!=null&&parent.playable)heading.addView(button("▶",()->spotifyRemote.play(parent,()->{},this::spotifyMessage)),new LinearLayout.LayoutParams(d(48),d(40)));
        musicLibrary.addView(heading);gap(musicLibrary,8);
        ScrollView scroll=new ScrollView(this);LinearLayout list=col();scroll.addView(list);musicLibrary.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        loadRemotePage(parent,0,list,token);
    }
    private void loadRemotePage(com.spotify.protocol.types.ListItem parent,int offset,LinearLayout list,int token){
        TextView state=text("Pobieranie…",13,MUTED,false);list.addView(state);
        spotifyRemote.browse(parent,offset,result->runOnUiThread(()->{
            if(!remoteVisible(token))return;list.removeView(state);
            if(result==null||result.items==null||result.items.length==0){if(offset==0)list.addView(text("Spotify nie udostępniło tutaj żadnych elementów.",14,MUTED,false));return;}
            boolean grid=parent==null;for(com.spotify.protocol.types.ListItem item:result.items){if(item!=null&&(item.hasChildren||item.uri!=null&&(item.uri.startsWith("spotify:playlist:")||item.uri.startsWith("spotify:station:"))))grid=true;}
            LinearLayout tileRow=null;int cell=0,columns=queueOpen?3:4;
            for(com.spotify.protocol.types.ListItem item:result.items){
                if(item==null)continue;
                if(grid){
                    if(cell%columns==0){tileRow=row();tileRow.setWeightSum(columns);list.addView(tileRow,new LinearLayout.LayoutParams(-1,-2));}
                    final com.spotify.protocol.types.ListItem entry=item;
                    LinearLayout tile=col();tile.setPadding(d(6),d(6),d(6),d(6));tile.setBackground(bg(dayMode?0xffe1e4e7:0xff202226,10));LinearLayout.LayoutParams tileParams=new LinearLayout.LayoutParams(0,-2,1);tileParams.setMargins(d(3),d(3),d(3),d(3));tileRow.addView(tile,tileParams);
                    FrameLayout artwork=new FrameLayout(this);artwork.setBackground(bg(0xff16372c,8));artwork.setClipToOutline(true);tile.addView(artwork,new LinearLayout.LayoutParams(-1,d(90)));artwork.post(()->{artwork.getLayoutParams().height=artwork.getWidth();artwork.requestLayout();});
                    TextView placeholder=text(item.hasChildren?"♫":"♪",30,0xff1db954,true);placeholder.setGravity(Gravity.CENTER);artwork.addView(placeholder,new FrameLayout.LayoutParams(-1,-1));
                    ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);artwork.addView(image,new FrameLayout.LayoutParams(-1,-1));spotifyRemote.image(item,bitmap->runOnUiThread(()->{if(remoteVisible(token)&&bitmap!=null){image.setImageBitmap(bitmap);placeholder.setVisibility(View.GONE);}}));
                    TextView name=text(item.title==null?"Spotify":item.title,14,WHITE,true);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(name,new LinearLayout.LayoutParams(-1,d(38)));
                    TextView sub=text(item.subtitle==null?"":item.subtitle,11,MUTED,false);sub.setMaxLines(1);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);tile.addView(sub);
                    if(item.hasChildren){tile.setOnClickListener(v->{remotePath.add(entry);renderRemoteLibrary();});if(item.playable)tile.addView(button("▶",()->playRemoteItem(entry)),new LinearLayout.LayoutParams(-1,d(32)));}
                    else if(item.playable)tile.setOnClickListener(v->playRemoteItem(entry));
                    cell++;continue;
                }
                LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(d(4),d(4),d(4),d(4));
                ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setBackground(bg(0xff16372c,6));line.addView(image,new LinearLayout.LayoutParams(d(48),d(48)));spotifyRemote.image(item,bitmap->runOnUiThread(()->{if(remoteVisible(token))image.setImageBitmap(bitmap);}));gap(line,10);
                LinearLayout labels=col();TextView name=text(item.title==null?"Spotify":item.title,15,WHITE,true);name.setMaxLines(2);labels.addView(name);TextView subtitle=text(item.subtitle==null?"":item.subtitle,12,MUTED,false);subtitle.setMaxLines(1);labels.addView(subtitle);line.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
                if(item.playable)line.addView(button("▶",()->playRemoteItem(item)),new LinearLayout.LayoutParams(d(44),d(40)));
                if(item.hasChildren){line.setOnClickListener(v->{remotePath.add(item);renderRemoteLibrary();});line.addView(button("›",()->{remotePath.add(item);renderRemoteLibrary();}),new LinearLayout.LayoutParams(d(42),d(40)));}
                else if(item.playable)line.setOnClickListener(v->playRemoteItem(item));
                list.addView(line,new LinearLayout.LayoutParams(-1,d(60)));
            }
            int next=offset+result.items.length;if(parent!=null&&next<result.total){TextView more=button("Wczytaj więcej",()->loadRemotePage(parent,next,list,token));more.setOnClickListener(v->{list.removeView(more);loadRemotePage(parent,next,list,token);});list.addView(more);}
        }),error->runOnUiThread(()->{if(remoteVisible(token)){state.setText("Spotify: "+error);list.addView(button("Ponów",this::renderRemoteLibrary));}}));
    }
    private void playRemoteItem(com.spotify.protocol.types.ListItem item){spotifyRemote.play(item,()->{},e->{if(item.uri!=null&&item.uri.startsWith("spotify:"))spotifyRemote.playUri(item.uri,()->{},this::spotifyMessage);else spotifyMessage(e);});}
    private void openSpotify(String uri){String[] parts=uri.split(":");if(parts.length!=3||!parts[2].matches("[A-Za-z0-9]+"))return;try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(uri)));}catch(Exception e){startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://open.spotify.com/"+parts[1]+"/"+parts[2])));}}
    private void loadSpotifyImage(ImageView target,String url){if(!url.startsWith("https://i.scdn.co/")&&!url.startsWith("https://image-cdn-ak.spotifycdn.com/")&&!url.startsWith("https://mosaic.scdn.co/"))return;Bitmap hit=artworkCache.get(url);if(hit!=null){target.setImageBitmap(hit);return;}final int generation=libraryRequest;artworkExecutor.execute(()->{if(generation!=libraryRequest||isDestroyed())return;try{java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL(url).openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(5000);c.setReadTimeout(8000);try(java.io.InputStream in=c.getInputStream()){android.graphics.BitmapFactory.Options opts=new android.graphics.BitmapFactory.Options();opts.inSampleSize=2;Bitmap art=android.graphics.BitmapFactory.decodeStream(in,null,opts);if(art!=null){artworkCache.put(url,art);runOnUiThread(()->{if(!isDestroyed()&&generation==libraryRequest&&target.isAttachedToWindow())target.setImageBitmap(art);});}}finally{c.disconnect();}}catch(Exception ignored){}});}
    private String currentTrackKey(){if(media==null||media.getMetadata()==null)return null;MediaMetadata m=media.getMetadata();String id=m.getString(MediaMetadata.METADATA_KEY_MEDIA_ID),t=m.getString(MediaMetadata.METADATA_KEY_TITLE),a=m.getString(MediaMetadata.METADATA_KEY_ARTIST);if(t==null)return null;return media.getPackageName()+"|"+(id==null?"":id.replace("|",""))+"|"+t.replace("|"," ")+"|"+(a==null?"":a.replace("|"," "));}
    private void toggleFavorite(){String key=currentTrackKey();if(key==null)return;Set<String> favorites=new HashSet<>(prefs.getStringSet("favoriteTracks",Collections.emptySet()));if(!favorites.add(key))favorites.remove(key);prefs.edit().putStringSet("favoriteTracks",favorites).apply();favoriteButton.setText(favorites.contains(key)?"♥":"♡");}
    private View settingsPanel(){
        String[] names={"Ogólne","Wygląd","Dashboard","Multimedia","Nawigacja","System"},icons={"System","Wygląd","Dashboard","Muzyka","Mapa","Warstwy"};
        if(settingsCategory.equals("Połączenia"))return connectionsPanel();
        if(settingsCategory.isEmpty()||!Arrays.asList(names).contains(settingsCategory)){LinearLayout landing=col();landing.setPadding(d(20),d(10),d(20),d(22));landing.addView(text("Ustawienia",23,WHITE,true));gap(landing,14);for(int r=0;r<2;r++){LinearLayout line=row();landing.addView(line,new LinearLayout.LayoutParams(-1,0,1));if(r==0)gap(landing,12);for(int c=0;c<3;c++){int n=r*3+c;LinearLayout card=col();card.setGravity(Gravity.CENTER);card.setBackground(premium(BORDER,false));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(d(6),0,d(6),0);line.addView(card,lp);NavIcon icon=new NavIcon(this,icons[n]);icon.palette(RED,RED);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);card.addView(icon,new LinearLayout.LayoutParams(d(68),d(68)));TextView label=text(names[n],18,WHITE,true);label.setGravity(Gravity.CENTER);label.setSingleLine();label.setAutoSizeTextTypeUniformWithConfiguration(Math.max(8,Math.round(10*uiScale())),Math.max(9,Math.round(18*uiScale())),1,android.util.TypedValue.COMPLEX_UNIT_SP);card.addView(label,new LinearLayout.LayoutParams(-1,d(35)));card.addOnLayoutChangeListener((v,l,t,rr,bb,ol,ot,or,ob)->{int size=Math.min(d(90),Math.max(d(24),(bb-t-d(42))*2/3));if(icon.getLayoutParams().width!=size)icon.setLayoutParams(new LinearLayout.LayoutParams(size,size));});card.setContentDescription(names[n]);card.setFocusable(true);card.setDescendantFocusability(android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS);icon.setClickable(false);icon.setFocusable(false);label.setClickable(false);label.setFocusable(false);card.setOnClickListener(v->{settingsCategory=names[n];show("System");});}}return landing;}
        LinearLayout shell=col();shell.setPadding(d(18),d(6),d(18),d(12));LinearLayout heading=row();heading.setGravity(Gravity.CENTER_VERTICAL);heading.addView(button("‹",()->{settingsCategory="";show("System");}),new LinearLayout.LayoutParams(d(48),d(42)));gap(heading,12);heading.addView(text(settingsCategory,22,WHITE,true));shell.addView(heading);gap(shell,10);
        ScrollView scroll=new ScrollView(this);LinearLayout l=col();l.setPadding(d(2),d(2),d(2),d(20));scroll.addView(l);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        switch(settingsCategory){
        case "Dashboard":dashboardSettings(l);gap(l,12);speedSettings(l);break;
        case "Wygląd":themeSettings(l);displaySettings(l);settingRow(l,"Aplikacje","Animacja stron aplikacji",PAGE_ANIMATIONS[pageAnimation()],this::choosePageAnimation);break;
        case "System":settingRow(l,"System","Tryb wydajności",prefs.getBoolean("lowPowerUi",true)?"Oszczędny · ograniczone odświeżanie":"Standardowy",()->{prefs.edit().putBoolean("lowPowerUi",!prefs.getBoolean("lowPowerUi",true)).apply();show("System");});settingRow(l,"System","Centrum połączeń","Status i diagnostyka",this::openConnections);settingRow(l,"System","Informacje o aplikacji","H3LM Car · "+appVersion(),()->new android.app.AlertDialog.Builder(this).setTitle("H3LM Car "+appVersion()).setMessage("MapLibre / OpenStreetMap / OpenFreeMap · Google Navigation (po konfiguracji) · Spotify Web API (po zalogowaniu)").setPositiveButton("OK",null).show());settingRow(l,"Aplikacje","Eksport ustawień","Kopia lokalna",()->backup(true));settingRow(l,"Aplikacje","Import ustawień","Przywróć kopię",()->backup(false));settingRow(l,"System","Przywróć ustawienia domyślne","Zachowaj profil i historię pojazdu",this::resetAppearance);settingRow(l,"Mapa","Dostęp do lokalizacji","GPS i dokładna lokalizacja",this::requestGps);settingRow(l,"System","GitHub","Kod źródłowy",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/MravenSDW/H3LM-Car"))));break;
        case "Nawigacja":settingRow(l,"Mapa","Google Maps",google==null?"Konfiguracja klucza i trybu mapy":google.status(),this::configureGoogle);settingRow(l,"Mapa","Motyw mapy","Ciemny / jasny",()->{prefs.edit().putBoolean("light",!prefs.getBoolean("light",dayMode)).apply();applyStyle();show("System");});settingRow(l,"Mapa","Śledzenie lokalizacji",prefs.getBoolean("autoFollowGps",true)?"Automatyczne wznowienie po przesunięciu mapy":"Wznawiane ręcznie znacznikiem",()->{prefs.edit().putBoolean("autoFollowGps",!prefs.getBoolean("autoFollowGps",true)).apply();show("System");});settingRow(l,"Mapa","Dostęp do GPS","",this::requestGps);Switch voice=new Switch(this);voice.setText("Komunikaty głosowe Google");voice.setTextColor(WHITE);voice.setChecked(prefs.getBoolean("googleVoice",true));voice.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("googleVoice",on).apply();if(google!=null)google.voice(on);});l.addView(voice);speedSettings(l);break;
        case "Multimedia":settingRow(l,"Muzyka","Spotify","Biblioteka i konto",this::configureSpotify);settingRow(l,"Muzyka","Dostęp do multimediów","Sesje Android",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));settingRow(l,"Muzyka","Przypisz radio","",()->chooseSourceApp(3));settingRow(l,"Muzyka","Przypisz Bluetooth","",()->chooseSourceApp(2));settingRow(l,"Muzyka","Przypisz odtwarzacz lokalny","",()->chooseSourceApp(4));break;
        default:settingRow(l,"System","Centrum połączeń","GPS, Google, Spotify, Wi-Fi, Bluetooth i multimedia",this::openConnections);settingRow(l,"System","Wi-Fi",wifiStatus.getText().toString(),()->openSystem(new Intent(Settings.ACTION_WIFI_SETTINGS)));settingRow(l,"System","Bluetooth",bluetoothStatus.getText().toString(),this::configureBluetooth);settingRow(l,"Start","Ustaw H3LM jako ekran główny","Domyślny launcher",()->startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)));break;}
        return shell;
    }
    private String appVersion(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "—";}}
    private void openConnections(){settingsCategory="Połączenia";show("System");}
    private void configureBluetooth(){if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},11);else openSystem(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));}
    private View connectionsPanel(){
        LinearLayout shell=col();shell.setPadding(d(18),d(6),d(18),d(12));LinearLayout heading=row();heading.setGravity(Gravity.CENTER_VERTICAL);heading.addView(button("‹",()->{settingsCategory="Ogólne";show("System");}),new LinearLayout.LayoutParams(d(48),d(42)));gap(heading,10);heading.addView(text("Centrum połączeń",22,WHITE,true),new LinearLayout.LayoutParams(0,-2,1));heading.addView(button("Testuj połączenia",this::testConnections),new LinearLayout.LayoutParams(d(145),d(42)));shell.addView(heading);gap(shell,8);
        ScrollView scroll=new ScrollView(this);LinearLayout list=col();scroll.addView(list);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        diagnosticCard(list,"GPS","Dostęp i lokalizacja",this::requestGps);
        diagnosticCard(list,"Google Maps","Konfiguruj",this::configureGoogle);
        diagnosticCard(list,"Spotify","Konfiguruj",this::configureSpotify);
        diagnosticCard(list,"Wi-Fi / internet","Ustawienia Wi-Fi",()->openSystem(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        diagnosticCard(list,"Bluetooth","Ustawienia Bluetooth",this::configureBluetooth);
        diagnosticCard(list,"Multimedia","Nadaj dostęp",()->openSystem(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        diagnosticCard(list,"CANBUS / pojazd","Sprawdź",this::showVehicleConnection);
        requestBluetoothProfiles();refreshDiagnostics();return shell;
    }
    private void diagnosticCard(LinearLayout parent,String name,String action,Runnable click){LinearLayout card=row();card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(d(12),d(8),d(12),d(8));card.setBackground(premium(BORDER,false));LinearLayout info=col();info.addView(text(name,17,WHITE,true));TextView value=text("Sprawdzanie…",12,MUTED,false);value.setMaxLines(4);info.addView(value);card.addView(info,new LinearLayout.LayoutParams(0,-2,1));gap(card,8);card.addView(button(action,click),new LinearLayout.LayoutParams(d(148),d(42)));parent.addView(card,new LinearLayout.LayoutParams(-1,-2));gap(parent,7);diagnosticValues.put(name,value);}
    private void diagnostic(String key,int color,String detail){TextView v=diagnosticValues.get(key);if(v!=null){String value="●  "+detail;if(!value.contentEquals(v.getText()))v.setText(value);if(v.getCurrentTextColor()!=color)v.setTextColor(color);}}
    private String locationDiagnostic(){String permission=hasPreciseLocation()?"Dokładna lokalizacja":hasLocationPermission()?"Tylko przybliżona lokalizacja":"Brak uprawnień";String fix=freshLocation()?"Pozycja: "+Math.round(lastLocation.getAccuracy())+" m · "+locationSource:"Brak świeżego sygnału";return permission+" · "+(locationEnabled()?"włączona":"wyłączona")+"\n"+fix+"\nŹródła: "+(locationProviders.isEmpty()?"brak":String.join(", ",locationProviders))+" · Google: "+fusedState+"\nPrędkość: "+speedSource+"\nLimit OSM: "+(prefs.getBoolean("speedLimitEnabled",false)?limitStatus:"Wyłączony w ustawieniach");}
    @android.annotation.SuppressLint("MissingPermission") private void requestBluetoothProfiles(){
        if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)return;
        android.bluetooth.BluetoothAdapter bt=android.bluetooth.BluetoothAdapter.getDefaultAdapter();if(bt==null||!bt.isEnabled())return;
        for(int profile:new int[]{android.bluetooth.BluetoothProfile.A2DP,android.bluetooth.BluetoothProfile.HEADSET})if(bluetoothRequested.add(profile))try{
            boolean accepted=bt.getProfileProxy(this,new android.bluetooth.BluetoothProfile.ServiceListener(){
                public void onServiceConnected(int id,android.bluetooth.BluetoothProfile proxy){if(isDestroyed()){bt.closeProfileProxy(id,proxy);return;}bluetoothProfiles.put(id,proxy);refreshDiagnostics();}
                public void onServiceDisconnected(int id){bluetoothProfiles.remove(id);bluetoothRequested.remove(id);refreshDiagnostics();}
            },profile);if(!accepted)bluetoothRequested.remove(profile);
        }catch(RuntimeException e){bluetoothRequested.remove(profile);}
    }
    @android.annotation.SuppressLint("MissingPermission") private String connectedBluetoothNames(){LinkedHashSet<String> names=new LinkedHashSet<>();for(android.bluetooth.BluetoothProfile p:bluetoothProfiles.values())try{for(android.bluetooth.BluetoothDevice device:p.getConnectedDevices()){String name=device.getName();if(name!=null&&!name.isEmpty())names.add(name);}}catch(RuntimeException ignored){}return String.join(", ",names);}
    @android.annotation.SuppressLint("MissingPermission") private void releaseBluetoothProfiles(){android.bluetooth.BluetoothAdapter bt=android.bluetooth.BluetoothAdapter.getDefaultAdapter();if(bt!=null)for(Map.Entry<Integer,android.bluetooth.BluetoothProfile> entry:bluetoothProfiles.entrySet())try{bt.closeProfileProxy(entry.getKey(),entry.getValue());}catch(RuntimeException ignored){}bluetoothProfiles.clear();bluetoothRequested.clear();}
    @android.annotation.SuppressLint("MissingPermission") private void refreshDiagnostics(){
        if(diagnosticValues.isEmpty())return;int green=0xff43c977,yellow=0xffe2ac42,red=0xffed5261,grey=MUTED;
        diagnostic("GPS",!hasLocationPermission()||!locationEnabled()?red:hasPreciseLocation()&&freshLocation()&&lastLocation.getAccuracy()<=50?green:yellow,locationDiagnostic());
        boolean googleConfigured=!getSharedPreferences("h3lm_google",MODE_PRIVATE).getString("key","").isEmpty();String googleStatus=google==null?"Oczekiwanie":google.status();diagnostic("Google Maps",google!=null&&google.ready()?green:googleStatus.contains("błąd")||googleStatus.contains("niedostępne")?red:googleConfigured?yellow:grey,googleConfigured?googleStatus+" · "+(mapWanted()?"renderowanie mapy":"mapa wstrzymana"):"Brak klucza API · mapa awaryjna");
        diagnostic("Spotify",spotifyDiagnostic.startsWith("Błąd")?red:spotifyDiagnostic.startsWith("Konto:")&&spotifyRemote.ready()&&!spotifyDiagnostic.contains("nie udało")?green:SpotifyLibrary.connected()||spotifyRemote.ready()?yellow:grey,(SpotifyLibrary.connected()?"Web API: sesja zapisana":"Web API: brak logowania")+" · "+(spotifyRemote.ready()?"App Remote: aktywne":"App Remote: niepołączone")+"\n"+spotifyDiagnostic);
        try{android.net.ConnectivityManager cm=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);android.net.NetworkCapabilities caps=cm==null?null:cm.getNetworkCapabilities(cm.getActiveNetwork());boolean validated=caps!=null&&caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED),wifiConnected=caps!=null&&caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI);android.net.wifi.WifiManager wm=(android.net.wifi.WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);String ssid="";if(wifiConnected&&wm!=null&&wm.getConnectionInfo()!=null){ssid=wm.getConnectionInfo().getSSID();if(ssid==null||ssid.equals("<unknown ssid>"))ssid="";}diagnostic("Wi-Fi / internet",validated?green:caps!=null?yellow:red,(wifiConnected?"Wi-Fi"+(ssid.isEmpty()?"":" · "+ssid):wm!=null&&wm.isWifiEnabled()?"Wi-Fi włączone, nie jest aktywną siecią":"Wi-Fi wyłączone")+" · "+(validated?"Internet zweryfikowany":caps!=null?"Brak potwierdzenia internetu":"Brak aktywnej sieci"));}catch(Exception e){diagnostic("Wi-Fi / internet",yellow,"Status niedostępny");}
        try{android.bluetooth.BluetoothAdapter bt=android.bluetooth.BluetoothAdapter.getDefaultAdapter();if(bt==null)diagnostic("Bluetooth",grey,"Brak adaptera Bluetooth");else if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED)diagnostic("Bluetooth",yellow,"Wymagane uprawnienie urządzeń w pobliżu");else if(!bt.isEnabled())diagnostic("Bluetooth",grey,"Wyłączony");else{requestBluetoothProfiles();boolean a2dp=bt.getProfileConnectionState(android.bluetooth.BluetoothProfile.A2DP)==android.bluetooth.BluetoothAdapter.STATE_CONNECTED,headset=bt.getProfileConnectionState(android.bluetooth.BluetoothProfile.HEADSET)==android.bluetooth.BluetoothAdapter.STATE_CONNECTED;String names=connectedBluetoothNames();diagnostic("Bluetooth",a2dp||headset?green:yellow,a2dp||headset?"Połączony · "+(names.isEmpty()?(a2dp?"audio A2DP ":"")+(headset?"zestaw głośnomówiący":""):names):"Włączony · brak połączenia audio");}}catch(Exception e){diagnostic("Bluetooth",yellow,"Status niedostępny");}
        String listeners=Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners");boolean allowed=false;if(listeners!=null)for(String s:listeners.split(":")){ComponentName c=ComponentName.unflattenFromString(s);if(c!=null&&c.getPackageName().equals(getPackageName())&&c.getClassName().equals(MediaAccess.class.getName()))allowed=true;}
        diagnostic("CANBUS / pojazd",yellow,VehicleConnectionProbe.diagnosis(this));
        diagnostic("Multimedia",allowed&&media!=null?green:allowed?yellow:red,allowed?(media==null?"Dostęp nadany · brak aktywnej sesji":"Dostęp nadany · "+media.getPackageName()):"Brak dostępu do sesji multimediów");
    }
    private void testConnections(){if(hasLocationPermission()&&locationEnabled())startGps();reconnectSpotify();if(spotifyChecking)return;spotifyDiagnostic=SpotifyLibrary.connected()?"Sprawdzanie konta…":"Brak logowania";refreshDiagnostics();if(!SpotifyLibrary.connected())return;spotifyChecking=true;network.execute(()->{String state;try{org.json.JSONObject account=SpotifyLibrary.profile();state="Konto: "+account.optString("display_name",account.optString("id","połączone"));try{org.json.JSONObject page=SpotifyLibrary.page(2,0);state+=" · playlisty API: "+page.optInt("total",0);}catch(Exception error){state+=" · nie udało się pobrać playlist";}}catch(Exception e){state="Błąd Web API: "+(e instanceof SpotifyLibrary.ApiError?((SpotifyLibrary.ApiError)e).status:e.getClass().getSimpleName());}String result=state;runOnUiThread(()->{spotifyChecking=false;if(!isDestroyed()){spotifyDiagnostic=result;refreshDiagnostics();}});});}
    private void settingRow(LinearLayout parent,String iconName,String label,String subtitle,Runnable action){LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(d(12),0,d(12),0);line.setBackground(premium(BORDER,false));NavIcon icon=new NavIcon(this,iconName);icon.palette(RED,WHITE);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);line.addView(icon,new LinearLayout.LayoutParams(d(50),d(48)));gap(line,7);LinearLayout info=col();info.setGravity(Gravity.CENTER_VERTICAL);info.addView(text(label,16,WHITE,true));if(!subtitle.isEmpty())info.addView(text(subtitle,12,MUTED,false));line.addView(info,new LinearLayout.LayoutParams(0,-1,1));line.addView(text("›",25,MUTED,false));line.setOnClickListener(v->action.run());parent.addView(line,new LinearLayout.LayoutParams(-1,d(62)));gap(parent,8);}
    private void resetAppearance(){new android.app.AlertDialog.Builder(this).setTitle("Przywrócić domyślny wygląd?").setMessage("Profil, historia, źródła muzyki i uprawnienia pozostaną zachowane.").setNegativeButton("Anuluj",null).setPositiveButton("Przywróć",(d,i)->{applyPreset("Navigation");prefs.edit().remove("theme").remove("customColor").remove("appearance").remove("brightness").remove("gaugeStyle").apply();recreate();}).show();}
    private LinearLayout previewCard(String name,int accent,boolean selected,String kind,Runnable action){
        LinearLayout card=col();card.setPadding(d(6),d(5),d(6),d(5));card.setBackground(outline(CARD,7,selected?accent:BORDER));card.setOnClickListener(v->action.run());
        LinearLayout miniature=row();miniature.setBackground(bg(0xff101317,5));card.addView(miniature,new LinearLayout.LayoutParams(-1,d(60)));
        CockpitGauge g=new CockpitGauge(this);g.palette(accent,0xfff4f4f5,0xff9b9fa5,0xff30343a);g.setSpeed(98);
        if(kind.equals("Digital Cockpit")){ImageView img=new ImageView(this);img.setImageResource(R.drawable.octavia_light);img.setScaleType(ImageView.ScaleType.FIT_CENTER);miniature.addView(img,new LinearLayout.LayoutParams(0,-1,1));miniature.addView(g,new LinearLayout.LayoutParams(0,-1,1));}
        else {LinearLayout symbol=col();symbol.setGravity(Gravity.CENTER);symbol.setBackground(bg(0xff20252d,4));TextView icon=text(kind.equals("Media Focus")?"♫":"▲",25,accent,true);icon.setGravity(Gravity.CENTER);symbol.addView(icon);miniature.addView(symbol,new LinearLayout.LayoutParams(0,-1,1));miniature.addView(g,new LinearLayout.LayoutParams(0,-1,1));}
        TextView title=text((selected?"✓ ":"")+name,11,WHITE,true);title.setGravity(Gravity.CENTER);title.setSingleLine();card.addView(title,new LinearLayout.LayoutParams(-1,d(24)));return card;
    }
    private void themeSettings(LinearLayout l){
        l.addView(text("Dopasuj wygląd kokpitu",12,MUTED,false));gap(l,5);LinearLayout modes=row();l.addView(modes);
        for(String mode:new String[]{"Dzienny","Nocny","Auto"}){TextView b=button(mode,()->{prefs.edit().putString("appearance",mode).apply();recreate();});if(mode.equals(prefs.getString("appearance","Nocny"))){b.setBackground(premium(RED,true));b.setTextColor(Color.WHITE);}modes.addView(b,new LinearLayout.LayoutParams(0,d(36),1));gap(modes,4);}
        gap(l,7);for(int r=0;r<2;r++){LinearLayout line=row();l.addView(line);for(int c=0;c<3;c++){final int idx=r*3+c;int accent=idx==5?prefs.getInt("customColor",ACCENTS[5]):ACCENTS[idx];line.addView(themeTile(THEMES[idx],accent,prefs.getInt("theme",0)==idx,()->{if(idx==5)customTheme();else{prefs.edit().putInt("theme",idx).apply();recreate();}}),new LinearLayout.LayoutParams(0,d(112),1));if(c<2)gap(line,7);}gap(l,7);}
    }
    private View themeTile(String name,int accent,boolean selected,Runnable action){LinearLayout card=col();card.setPadding(d(4),d(4),d(4),d(4));card.setBackground(premium(selected?accent:BORDER,false));FrameLayout art=new FrameLayout(this);art.setBackground(new AmbientBackground(dayMode?0xffe7eaee:0xff08090b,accent,dayMode));art.setClipToOutline(true);card.addView(art,new LinearLayout.LayoutParams(-1,0,1));if(selected){TextView check=text("✓",17,Color.WHITE,true);check.setGravity(Gravity.CENTER);check.setBackground(bg(accent,22));art.addView(check,new FrameLayout.LayoutParams(d(30),d(30),Gravity.TOP|Gravity.START));}TextView label=text(name,15,WHITE,true);label.setGravity(Gravity.CENTER);card.addView(label,new LinearLayout.LayoutParams(-1,d(30)));card.setContentDescription(name);card.setOnClickListener(v->action.run());return card;}
    private void customTheme(){
        EditText color=new EditText(this);color.setSingleLine();color.setHint("#E50932");color.setText(String.format(Locale.ROOT,"#%06X",prefs.getInt("customColor",ACCENTS[5])&0xffffff));
        new android.app.AlertDialog.Builder(this).setTitle("Własny kolor").setView(color).setNegativeButton("Anuluj",null).setPositiveButton("Zastosuj",(d,i)->{try{String value=color.getText().toString().trim();if(!value.matches("#[0-9a-fA-F]{6}"))throw new IllegalArgumentException();prefs.edit().putInt("customColor",Color.parseColor(value)).putInt("theme",5).apply();recreate();}catch(Exception ex){Toast.makeText(this,"Wpisz kolor w formacie #RRGGBB",Toast.LENGTH_SHORT).show();}}).show();
    }
    private void dashboardSettings(LinearLayout l){
        l.addView(text("Wybierz układ lub dopasuj własny",12,MUTED,false));gap(l,5);LinearLayout previews=row();l.addView(previews);
        for(String preset:new String[]{"Navigation","Digital Cockpit","Media Focus"}){previews.addView(previewCard(preset,RED,preset.equals(prefs.getString("preset","Navigation")),preset,()->{applyPreset(preset);show("System");}),new LinearLayout.LayoutParams(0,-2,1));gap(previews,6);}
        gap(l,6);l.addView(text("Widżety na Dashboardzie",13,MUTED,true));gap(l,4);
        for(int r=0;r<2;r++){LinearLayout line=row();l.addView(line);for(int c=0;c<4;c++){int i=r*4+c;Switch toggle=new Switch(this);toggle.setText(WIDGETS[i]);toggle.setTextSize(11);toggle.setTextColor(WHITE);toggle.setChecked(widget(KEYS[i]));toggle.setPadding(d(5),0,d(4),0);toggle.setBackground(outline(CARD,5,BORDER));tintSwitch(toggle);toggle.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean(KEYS[i],on).apply());line.addView(toggle,new LinearLayout.LayoutParams(0,d(36),1));if(c<3)gap(line,4);}gap(l,5);}
        LinearLayout actions=row();l.addView(actions);TextView edit=button("Edytuj układ",this::editDashboard);edit.setBackground(bg(RED,5));edit.setTextColor(Color.WHITE);actions.addView(edit,new LinearLayout.LayoutParams(0,d(40),1));gap(actions,6);actions.addView(button("Przywróć domyślny",()->{applyPreset("Navigation");show("System");}),new LinearLayout.LayoutParams(0,d(40),1));
    }
    private void tintSwitch(Switch s){int[][] states={{android.R.attr.state_checked},{}};s.setThumbTintList(new android.content.res.ColorStateList(states,new int[]{RED,0xffb4b7bd}));}
    private void applyPreset(String preset){dashboardMusic=preset.equals("Media Focus");SharedPreferences.Editor e=prefs.edit().putString("preset",preset).putInt("ratio",60).remove("dashboardMusicFocus");for(String key:KEYS)e.putBoolean(key,false);
        if(preset.equals("Digital Cockpit"))e.putBoolean("carWidget",true).putBoolean("speedWidget",true).putBoolean("clockWidget",true);
        else if(preset.equals("Media Focus"))e.putBoolean("mediaWidget",true).putBoolean("mapWidget",true).putBoolean("speedWidget",true);
        else e.putBoolean("mapWidget",true).putBoolean("mediaWidget",true).putBoolean("speedWidget",true);
        e.putBoolean("customLayout",false).putString("widgetOrder","mapWidget,mediaWidget,speedWidget,carWidget,clockWidget,weatherWidget,tripWidget,appsWidget").apply();
    }
    private void editDashboard(){
        if(lastLocation!=null&&lastLocation.hasSpeed()&&lastLocation.getSpeed()>1){Toast.makeText(this,"Edytuj układ na postoju",Toast.LENGTH_SHORT).show();return;}
        LinearLayout form=col();form.setPadding(d(16),d(6),d(16),d(6));form.addView(text("Przytrzymaj i przeciągnij kafelek, aby zmienić kolejność",14,WHITE,true));
        ArrayList<String> order=new ArrayList<>();for(String k:prefs.getString("widgetOrder","mapWidget,mediaWidget,speedWidget,carWidget,clockWidget,weatherWidget,tripWidget,appsWidget").split(","))if(Arrays.asList(KEYS).contains(k)&&!order.contains(k))order.add(k);for(String k:KEYS)if(!order.contains(k))order.add(k);
        Set<String> enabled=new HashSet<>();for(String k:KEYS)if(widget(k))enabled.add(k);int[] width={prefs.getInt("ratio",60)};
        LinearLayout preview=row();preview.setBackground(new AmbientBackground(BG,RED,dayMode));form.addView(preview,new LinearLayout.LayoutParams(-1,d(136)));gap(form,8);
        SeekBar ratio=new SeekBar(this);ratio.setMax(40);ratio.setProgress(Math.max(0,Math.min(40,width[0]-30)));TextView ratioLabel=text("Proporcje: "+width[0]+"/"+(100-width[0]),13,MUTED,true);form.addView(ratioLabel);form.addView(ratio);
        LinearLayout list=col();form.addView(list);Runnable[] redraw=new Runnable[1];redraw[0]=()->{preview.removeAllViews();list.removeAllViews();ArrayList<String> chosen=new ArrayList<>();for(String k:order)if(enabled.contains(k))chosen.add(k);if(!chosen.isEmpty()){TextView first=previewTile(chosen.get(0),order,redraw);preview.addView(first,new LinearLayout.LayoutParams(0,-1,chosen.size()==1?100:width[0]));if(chosen.size()>1){gap(preview,5);LinearLayout side=col();preview.addView(side,new LinearLayout.LayoutParams(0,-1,100-width[0]));for(int i=1;i<chosen.size();i++){side.addView(previewTile(chosen.get(i),order,redraw),new LinearLayout.LayoutParams(-1,0,1));if(i+1<chosen.size())gap(side,3);}}}else preview.addView(text("Włącz co najmniej jeden widżet",14,MUTED,false));
            for(String k:order){int index=Arrays.asList(KEYS).indexOf(k);LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);line.setBackground(premium(BORDER,false));Switch toggle=new Switch(this);toggle.setText(WIDGETS[index]);toggle.setTextColor(WHITE);toggle.setChecked(enabled.contains(k));toggle.setOnCheckedChangeListener((v,on)->{if(on)enabled.add(k);else enabled.remove(k);redraw[0].run();});line.addView(toggle,new LinearLayout.LayoutParams(0,d(42),1));TextView drag=text("↕",19,RED,true);drag.setGravity(Gravity.CENTER);line.addView(drag,new LinearLayout.LayoutParams(d(46),d(42)));drag.setOnLongClickListener(v->{v.startDragAndDrop(ClipData.newPlainText("widget",k),new View.DragShadowBuilder(v),k,0);return true;});line.setOnDragListener((v,e)->dragWidget(e,k,order,redraw));list.addView(line);gap(list,4);}};redraw[0].run();
        ratio.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){width[0]=p+30;ratioLabel.setText("Proporcje: "+width[0]+"/"+(100-width[0]));redraw[0].run();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        ScrollView scroll=new ScrollView(this);scroll.addView(form);new android.app.AlertDialog.Builder(this).setTitle("Edytor Dashboardu").setView(scroll).setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(d,i)->{dashboardMusic=false;SharedPreferences.Editor ed=prefs.edit().remove("dashboardMusicFocus").putBoolean("customLayout",true).putInt("ratio",width[0]).putString("widgetOrder",String.join(",",order));for(String k:KEYS)ed.putBoolean(k,enabled.contains(k));ed.apply();show("System");}).show();
    }
    private TextView previewTile(String key,ArrayList<String> order,Runnable[] redraw){TextView t=text(WIDGETS[Arrays.asList(KEYS).indexOf(key)],13,WHITE,true);t.setGravity(Gravity.CENTER);t.setBackground(premium(RED,false));t.setOnLongClickListener(v->{v.startDragAndDrop(ClipData.newPlainText("widget",key),new View.DragShadowBuilder(v),key,0);return true;});t.setOnDragListener((v,e)->dragWidget(e,key,order,redraw));return t;}
    private boolean dragWidget(DragEvent e,String target,ArrayList<String> order,Runnable[] redraw){if(!(e.getLocalState() instanceof String))return false;String source=(String)e.getLocalState();if(e.getAction()==DragEvent.ACTION_DROP){int a=order.indexOf(source),b=order.indexOf(target);if(a>=0&&b>=0&&a!=b){Collections.swap(order,a,b);handler.post(redraw[0]);}}return true;}
    private View appsPanel(){
        LinearLayout container=col();container.setPadding(d(12),d(6),d(12),d(8));LinearLayout filter=row();filter.setGravity(Gravity.CENTER_VERTICAL);container.addView(filter);
        EditText query=new EditText(this);query.setSingleLine();query.setTextSize(16);query.setTextColor(WHITE);query.setHintTextColor(MUTED);query.setHint("⌕  Szukaj aplikacji…");query.setPadding(d(16),0,d(10),0);query.setBackground(premium(BORDER,false));filter.addView(query,new LinearLayout.LayoutParams(0,d(48),1));gap(filter,12);
        Set<String> favorites=new HashSet<>(prefs.getStringSet("favorites",Collections.emptySet())),hidden=new HashSet<>(prefs.getStringSet("hiddenApps",Collections.emptySet()));
        final boolean[] onlyFavorites={!favorites.isEmpty()};final int[] pageIndex={0},pageCount={1};TextView favButton=button("☆ Ulubione",()->{}),allButton=button("▦ Wszystkie",()->{});filter.addView(favButton,new LinearLayout.LayoutParams(d(132),d(48)));gap(filter,8);filter.addView(allButton,new LinearLayout.LayoutParams(d(132),d(48)));gap(container,12);
        Runnable[] render=new Runnable[1];final SwipeGrid[] gridRef=new SwipeGrid[1];SwipeGrid grid=new SwipeGrid(this,delta->{int next=pageIndex[0]+delta;if(next>=0&&next<pageCount[0]){pageIndex[0]=next;render[0].run();animatePage(gridRef[0],pageAnimation(),delta);}});gridRef[0]=grid;container.addView(grid,new LinearLayout.LayoutParams(-1,0,1));LinearLayout pager=row();pager.setGravity(Gravity.CENTER);container.addView(pager,new LinearLayout.LayoutParams(-1,d(28)));
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
        apps.sort(Comparator.comparing((ResolveInfo a)->!favorites.contains(a.activityInfo.packageName)).thenComparing(a->a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT)));
        render[0]=()->{grid.removeAllViews();pager.removeAllViews();favButton.setBackground(premium(onlyFavorites[0]?RED:BORDER,onlyFavorites[0]));allButton.setBackground(premium(!onlyFavorites[0]?RED:BORDER,!onlyFavorites[0]));ArrayList<ResolveInfo> visible=new ArrayList<>();String q=query.getText().toString().toLowerCase(Locale.ROOT);Set<String> seen=new HashSet<>();
            for(ResolveInfo a:apps){String pkg=a.activityInfo.packageName;if(!pkg.equals(getPackageName())&&!hidden.contains(pkg)&&seen.add(pkg)&&a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT).contains(q)&&(!onlyFavorites[0]||favorites.contains(pkg)))visible.add(a);}
            pageCount[0]=Math.max(1,(visible.size()+11)/12);pageIndex[0]=Math.min(pageIndex[0],pageCount[0]-1);
            for(int r=0;r<2;r++){LinearLayout line=row();grid.addView(line,new LinearLayout.LayoutParams(-1,0,1));if(r==0)gap(grid,10);for(int c=0;c<6;c++){int pos=pageIndex[0]*12+r*6+c;LinearLayout tile=col();tile.setGravity(Gravity.CENTER);LinearLayout.LayoutParams slot=new LinearLayout.LayoutParams(0,-1,1);slot.setMargins(d(5),0,d(5),0);line.addView(tile,slot);if(pos>=visible.size())continue;ResolveInfo a=visible.get(pos);String pkg=a.activityInfo.packageName,label=a.loadLabel(getPackageManager()).toString();tile.setBackground(bg(Color.TRANSPARENT,0));tile.setContentDescription(label);tile.setFocusable(true);tile.setOnClickListener(v->launchPackage(pkg));tile.setOnFocusChangeListener((v,f)->tile.setBackground(f?bg(tint(),12):bg(Color.TRANSPARENT,0)));tile.setOnLongClickListener(v->{if(lastLocation!=null&&lastLocation.hasSpeed()&&lastLocation.getSpeed()>1)return true;new android.app.AlertDialog.Builder(this).setTitle(label).setItems(new String[]{favorites.contains(pkg)?"Usuń z ulubionych":"Dodaj do ulubionych","Ukryj","Informacje"},(d,i)->{if(i==0){if(!favorites.add(pkg))favorites.remove(pkg);prefs.edit().putStringSet("favorites",new HashSet<>(favorites)).apply();render[0].run();}else if(i==1){hidden.add(pkg);prefs.edit().putStringSet("hiddenApps",new HashSet<>(hidden)).apply();render[0].run();}else startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg)));}).show();return true;});
                ImageView icon=new ImageView(this);icon.setImageDrawable(a.loadIcon(getPackageManager()));icon.setScaleType(ImageView.ScaleType.FIT_CENTER);tile.addView(icon,new LinearLayout.LayoutParams(d(64),d(64)));gap(tile,8);TextView caption=text(label,16,WHITE,false);caption.setGravity(Gravity.CENTER);caption.setMaxLines(3);caption.setAutoSizeTextTypeUniformWithConfiguration(Math.max(7,Math.round(9*uiScale())),Math.max(8,Math.round(16*uiScale())),1,android.util.TypedValue.COMPLEX_UNIT_SP);tile.addView(caption,new LinearLayout.LayoutParams(-1,d(42)));tile.addOnLayoutChangeListener((v,l,t,rr,bb,ol,ot,or,ob)->{int size=LayoutMetrics.iconSize(rr-l,bb-t,d(51),d(140));if(icon.getLayoutParams().width!=size)icon.setLayoutParams(new LinearLayout.LayoutParams(size,size));});}}
            TextView prev=button("‹",()->{if(pageIndex[0]>0){pageIndex[0]--;render[0].run();animatePage(grid,pageAnimation(),-1);}});prev.setBackground(bg(Color.TRANSPARENT,0));pager.addView(prev,new LinearLayout.LayoutParams(d(30),-1));TextView indicator=text((pageIndex[0]+1)+" / "+pageCount[0],12,RED,true);indicator.setGravity(Gravity.CENTER);pager.addView(indicator,new LinearLayout.LayoutParams(d(58),-1));TextView next=button("›",()->{if(pageIndex[0]+1<pageCount[0]){pageIndex[0]++;render[0].run();animatePage(grid,pageAnimation(),1);}});next.setBackground(bg(Color.TRANSPARENT,0));pager.addView(next,new LinearLayout.LayoutParams(d(30),-1));};
        query.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){pageIndex[0]=0;render[0].run();}public void afterTextChanged(android.text.Editable e){}});
        favButton.setOnClickListener(v->{onlyFavorites[0]=true;pageIndex[0]=0;render[0].run();});allButton.setOnClickListener(v->{onlyFavorites[0]=false;pageIndex[0]=0;render[0].run();});gap(filter,7);filter.addView(button("⋯",()->{if(lastLocation!=null&&lastLocation.hasSpeed()&&lastLocation.getSpeed()>1)return;String[] packages=hidden.toArray(new String[0]);new android.app.AlertDialog.Builder(this).setTitle("Przywróć ukrytą aplikację").setItems(packages,(d,i)->{hidden.remove(packages[i]);prefs.edit().putStringSet("hiddenApps",new HashSet<>(hidden)).apply();render[0].run();}).setNegativeButton("Zamknij",null).show();}),new LinearLayout.LayoutParams(d(42),d(48)));render[0].run();return container;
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
    private void displaySettings(LinearLayout l){gap(l,12);l.addView(text("Jasność H3LM",16,WHITE,true));SeekBar b=new SeekBar(this);b.setMax(90);b.setProgress(prefs.getInt("brightness",100)-10);l.addView(b);b.setProgressTintList(android.content.res.ColorStateList.valueOf(RED));b.setThumbTintList(android.content.res.ColorStateList.valueOf(WHITE));b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int p,boolean user){if(user){prefs.edit().putInt("brightness",p+10).apply();setBrightness();}}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});}
    private static final String[] PAGE_ANIMATIONS={"Slide","Fade","Cube 3D","Zoom","Card Stack","Brak animacji"};
    private int pageAnimation(){return Math.max(0,Math.min(PAGE_ANIMATIONS.length-1,prefs.getInt("pageAnimation",0)));}
    private void animatePage(View grid,int style,int direction){if(grid==null)return;grid.animate().cancel();grid.setAlpha(1);grid.setTranslationX(0);grid.setScaleX(1);grid.setScaleY(1);grid.setRotationY(0);if(style==5)return;int width=Math.max(d(100),grid.getWidth());switch(style){case 0:grid.setTranslationX(direction*width*.27f);break;case 1:grid.setAlpha(0);break;case 2:grid.setCameraDistance(d(1800));grid.setRotationY(-direction*55);grid.setTranslationX(direction*width*.13f);grid.setAlpha(.5f);break;case 3:grid.setScaleX(.83f);grid.setScaleY(.83f);grid.setAlpha(.25f);break;case 4:grid.setScaleX(.9f);grid.setScaleY(.9f);grid.setTranslationX(direction*width*.19f);grid.setAlpha(.5f);break;}grid.animate().alpha(1).translationX(0).scaleX(1).scaleY(1).rotationY(0).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();}
    private void choosePageAnimation(){LinearLayout form=col();form.setPadding(d(12),d(8),d(12),d(8));LinearLayout preview=row();preview.setGravity(Gravity.CENTER);for(int i=0;i<4;i++){TextView tile=text("▦",28,RED,true);tile.setGravity(Gravity.CENTER);tile.setBackground(bg(CARD,8));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(d(48),d(48));lp.setMargins(d(3),0,d(3),0);preview.addView(tile,lp);}form.addView(preview,new LinearLayout.LayoutParams(-1,d(64)));RadioGroup radio=new RadioGroup(this);final int[] chosen={pageAnimation()};for(int i=0;i<PAGE_ANIMATIONS.length;i++){final int idx=i;RadioButton option=new RadioButton(this);option.setId(View.generateViewId());option.setText(PAGE_ANIMATIONS[i]);option.setChecked(i==chosen[0]);option.setOnClickListener(v->{chosen[0]=idx;animatePage(preview,idx,1);});radio.addView(option);}form.addView(radio);new android.app.AlertDialog.Builder(this).setTitle("Animacja stron aplikacji").setView(form).setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(a,b)->{prefs.edit().putInt("pageAnimation",chosen[0]).apply();show("System");}).show();}
    private void setBrightness(){WindowManager.LayoutParams attrs=getWindow().getAttributes();attrs.screenBrightness=prefs.getInt("brightness",100)/100f;getWindow().setAttributes(attrs);}
    private View garagePanel(){
        LinearLayout shell=col();LinearLayout tabs=row();tabs.setGravity(Gravity.CENTER);shell.addView(tabs,new LinearLayout.LayoutParams(-1,d(43)));for(int i=0;i<2;i++){final int tab=i;TextView t=button(i==0?"Pojazd":"Serwis",()->{garageTab=tab;show("Garaż");});t.setBackground(premium(garageTab==i?RED:BORDER,garageTab==i));tabs.addView(t,new LinearLayout.LayoutParams(0,-1,1));if(i==0)gap(tabs,8);}gap(shell,8);
        int odometer=prefs.getInt("odometer",-1);
        if(garageTab==0){LinearLayout split=row();shell.addView(split,new LinearLayout.LayoutParams(-1,0,1));FrameLayout hero=new FrameLayout(this);split.addView(hero,new LinearLayout.LayoutParams(0,-1,60));ImageView image=new VehicleArt(this,prefs.getString("registration",""));hero.addView(image,new FrameLayout.LayoutParams(-1,-1));gap(split,8);
            ScrollView scroll=new ScrollView(this);split.addView(scroll,new LinearLayout.LayoutParams(0,-1,40));LinearLayout car=col();car.setPadding(d(16),d(12),d(16),d(12));scroll.addView(car);car.setBackground(premium(BORDER,false));car.addView(text("MÓJ POJAZD",13,RED,true));gap(car,8);TextView model=text(prefs.getString("car","Škoda Octavia III Combi"),25,WHITE,true);model.setMaxLines(2);car.addView(model);car.addView(text(prefs.getString("carDetails","2014 · 1.6 TDI · 81 kW"),15,MUTED,false));gap(car,14);
            car.addView(profileLine("Przebieg",odometer<0?"Ustaw ›":String.format(Locale.ROOT,"%,d km  ›",odometer),this::editOdometer),new LinearLayout.LayoutParams(-1,d(40)));car.addView(profileLine("Skrzynia",prefs.getString("transmission","Manualna"),null),new LinearLayout.LayoutParams(-1,d(36)));car.addView(profileLine("Paliwo",prefs.getString("fuel","Diesel"),null),new LinearLayout.LayoutParams(-1,d(36)));car.addView(profileLine("Rejestracja",prefs.getString("registration","Ustaw ›"),this::editCar),new LinearLayout.LayoutParams(-1,d(36)));gap(car,12);car.addView(button("Edytuj profil pojazdu",this::editCar),new LinearLayout.LayoutParams(-1,d(46)));return shell;}
        LinearLayout cards=col();shell.addView(cards,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout schedule=col();schedule.setPadding(d(8),d(5),d(8),d(5));schedule.setBackground(premium(BORDER,false));cards.addView(schedule,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout heading=row();heading.setGravity(Gravity.CENTER_VERTICAL);heading.addView(text("HARMONOGRAM SERWISOWY",16,RED,true),new LinearLayout.LayoutParams(0,d(30),1));heading.addView(button("Historia",this::serviceHistory),new LinearLayout.LayoutParams(d(100),d(36)));gap(heading,4);heading.addView(button("ⓘ",this::serviceInfo),new LinearLayout.LayoutParams(d(40),d(36)));schedule.addView(heading);
        ScrollView scroll=new ScrollView(this);LinearLayout list=col();scroll.addView(list);schedule.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        for(int i=0;i<serviceCount();i++){final int index=i;int km=intervalKm(i),months=intervalMonths(i);java.time.LocalDate last=readDate("serviceDoneDate"+i);ServiceSchedule item=new ServiceSchedule(odometer,prefs.getInt("serviceDoneKm"+i,-1),km,last,months,java.time.LocalDate.now());
            LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(d(5),d(3),d(5),d(3));LinearLayout description=col();description.addView(text(serviceName(i),16,WHITE,true));String interval=(km>0?String.format(Locale.ROOT,"%,d km",km):"")+(months>0?(km>0?" / ":"")+months+" mies.":"");description.addView(text(interval.isEmpty()?"Interwał: ustaw według książki":"Interwał: "+interval,13,MUTED,false));line.addView(description,new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout result=col();int color=!item.known()?MUTED:item.overdue()?0xffed0033:item.soon()?0xfff5a623:0xff20c982;TextView value=text(item.status(),13,color,true);value.setMaxLines(2);result.addView(value);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(item.known()?Math.round(item.progress*100):0);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(color));result.addView(bar,new LinearLayout.LayoutParams(-1,d(8)));line.addView(result,new LinearLayout.LayoutParams(0,-2,1));gap(line,5);line.addView(text("›",19,MUTED,false));line.setOnClickListener(v->serviceDialog(index));list.addView(line,new LinearLayout.LayoutParams(-1,d(62)));View divider=new View(this);divider.setBackgroundColor(BORDER);list.addView(divider,new LinearLayout.LayoutParams(-1,d(1)));}
        gap(cards,6);TextView add=button("+ Dodaj przypomnienie serwisowe",this::addCustomService);add.setTextColor(RED);add.setBackground(outline(tint(),6,RED));cards.addView(add,new LinearLayout.LayoutParams(-1,d(36)));

        return shell;
    }
    private LinearLayout profileLine(String label,String value,Runnable action){LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);line.addView(text(label,12,MUTED,false),new LinearLayout.LayoutParams(0,-1,1));line.addView(text(value,13,WHITE,true));if(action!=null)line.setOnClickListener(v->action.run());return line;}
    private java.time.LocalDate readDate(String key){try{return java.time.LocalDate.parse(prefs.getString(key,""));}catch(Exception ex){return null;}}
    private int serviceCount(){return ServiceSchedule.NAMES.length+prefs.getInt("customServiceCount",0);}
    private String serviceName(int i){return i<ServiceSchedule.NAMES.length?ServiceSchedule.NAMES[i]:prefs.getString("customServiceName"+i,"Serwis");}
    private int intervalKm(int i){return prefs.getInt("serviceIntervalKm"+i,0); }
    private int intervalMonths(int i){return prefs.getInt("serviceIntervalMonths"+i,0); }
    private EditText numeric(String hint,int value){EditText e=new EditText(this);e.setHint(hint);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);e.setSingleLine();if(value>=0)e.setText(String.valueOf(value));return e;}
    private int number(EditText e,int fallback){try{return Integer.parseInt(e.getText().toString().trim());}catch(Exception ex){return fallback;}}
    private void editOdometer(){EditText e=numeric("Przebieg z licznika (km)",prefs.getInt("odometer",-1));new android.app.AlertDialog.Builder(this).setTitle("Przebieg pojazdu").setView(e).setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(a,b)->{int km=number(e,-1);if(km>=0){prefs.edit().putInt("odometer",km).apply();show("Garaż");}}).show();}
    private void serviceDialog(int i){
        LinearLayout form=col();form.setPadding(d(16),0,d(16),0);form.addView(text("Ostatnia wymiana — wpisz tylko znane dane",13,Color.WHITE,false));EditText km=numeric("Przebieg przy wymianie (km)",prefs.getInt("serviceDoneKm"+i,-1));form.addView(km);
        EditText date=new EditText(this);date.setHint("Data RRRR-MM-DD");date.setSingleLine();date.setText(prefs.getString("serviceDoneDate"+i,""));form.addView(date);
        EditText gapKm=numeric("Interwał w km (0 = nie dotyczy)",intervalKm(i));form.addView(gapKm);EditText gapMonths=numeric("Interwał w miesiącach (0 = nie dotyczy)",intervalMonths(i));form.addView(gapMonths);
        new android.app.AlertDialog.Builder(this).setTitle(serviceName(i)).setView(form).setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(a,b)->{
            String dt=date.getText().toString().trim();int last=number(km,-1),current=prefs.getInt("odometer",-1),ik=number(gapKm,0),im=number(gapMonths,0);try{if(!dt.isEmpty()&&java.time.LocalDate.parse(dt).isAfter(java.time.LocalDate.now()))throw new IllegalArgumentException();if(current>=0&&last>current||ik<0||im<0||im>240||ik>1000000||(ik==0&&im==0))throw new IllegalArgumentException();}catch(Exception ex){Toast.makeText(this,"Sprawdź datę, przebieg i interwał",Toast.LENGTH_SHORT).show();return;}
            SharedPreferences.Editor e=prefs.edit().putInt("serviceDoneKm"+i,last).putString("serviceDoneDate"+i,dt).putInt("serviceIntervalKm"+i,ik).putInt("serviceIntervalMonths"+i,im);
            if(last>=0||!dt.isEmpty())e.putString("serviceHistory",serviceName(i)+" · "+(dt.isEmpty()?"data nieznana":dt)+(last>=0?" · "+last+" km":"")+"\n"+prefs.getString("serviceHistory",""));e.apply();show("Garaż");
        }).show();
    }
    private void addCustomService(){LinearLayout f=col();f.setPadding(d(16),0,d(16),0);EditText name=new EditText(this);name.setHint("Nazwa przypomnienia");f.addView(name);EditText km=numeric("Interwał km",0),months=numeric("Interwał miesięcy",0);f.addView(km);f.addView(months);new android.app.AlertDialog.Builder(this).setTitle("Nowe przypomnienie").setView(f).setNegativeButton("Anuluj",null).setPositiveButton("Dodaj",(a,b)->{String n=name.getText().toString().trim();int k=number(km,0),m=number(months,0);if(n.isEmpty()||k<0||m<0||k>1000000||m>240||k+m==0)return;int i=serviceCount();prefs.edit().putString("customServiceName"+i,n).putInt("serviceIntervalKm"+i,k).putInt("serviceIntervalMonths"+i,m).putInt("customServiceCount",i-ServiceSchedule.NAMES.length+1).apply();show("Garaż");}).show();}
    private void serviceHistory(){new android.app.AlertDialog.Builder(this).setTitle("Historia serwisowa").setMessage(prefs.getString("serviceHistory","Brak zapisanej historii serwisu.")).setPositiveButton("Zamknij",null).show();}
    private void serviceInfo(){new android.app.AlertDialog.Builder(this).setTitle("Harmonogram Octavia III").setMessage("Interwały zależą od kodu silnika, numeru VIN i warunków eksploatacji. Uzupełnij je według książki serwisowej lub ASO; zapisane wcześniej wartości pozostają bez zmian. Brak danych nie oznacza, że serwis jest aktualny.").setPositiveButton("OK",null).show();}
    private void pickExpiry(String key,String title){Calendar now=Calendar.getInstance();new DatePickerDialog(this,(v,y,m,day)->{prefs.edit().putString(key,java.time.LocalDate.of(y,m+1,day).toString()).apply();show("Garaż");},now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH)).show();}
    private LinearLayout garageTile(String tag,String heading,String subtitle,Runnable action){
        LinearLayout tile=col();tile.setPadding(d(12),d(10),d(10),d(10));tile.setGravity(Gravity.CENTER_VERTICAL);tile.setBackground(outline(CARD,6,BORDER));tile.setOnClickListener(v->action.run());tile.setFocusable(true);
        tile.addView(text(tag,11,RED,true));TextView h=text(heading,17,WHITE,true);h.setMaxLines(2);tile.addView(h);TextView sub=text(subtitle,12,MUTED,false);sub.setMaxLines(3);tile.addView(sub);return tile;
    }
    private void editCar(){
        LinearLayout form=col();form.setPadding(d(20),0,d(20),0);EditText name=new EditText(this);name.setText(prefs.getString("car","Škoda Octavia III Combi"));form.addView(name);EditText details=new EditText(this);details.setText(prefs.getString("carDetails","2014 · 1.6 TDI · 81 kW"));form.addView(details);EditText plate=new EditText(this);plate.setSingleLine(true);plate.setHint("Numer rejestracyjny");plate.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);plate.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(12),new android.text.InputFilter.AllCaps()});plate.setText(prefs.getString("registration",""));form.addView(plate);
        new android.app.AlertDialog.Builder(this).setTitle("Profil pojazdu").setView(form).setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(a,b)->{String reg=plate.getText().toString().trim().toUpperCase(Locale.ROOT);if(!reg.matches("[A-Z0-9 -]{0,12}")){Toast.makeText(this,"Sprawdź numer rejestracyjny",Toast.LENGTH_SHORT).show();return;}prefs.edit().putString("car",name.getText().toString().trim()).putString("carDetails",details.getText().toString().trim()).putString("registration",reg).apply();show("Garaż");}).show();
    }
    private void reminderDialog(){
        new android.app.AlertDialog.Builder(this).setTitle("Przypomnienie serwisowe").setItems(new String[]{"Wymiana oleju","Rozrząd","Przegląd APK","Inny serwis"},(a,i)->{
            String[] kinds={"Wymiana oleju","Rozrząd","Przegląd APK","Inny serwis"};Calendar now=Calendar.getInstance();new DatePickerDialog(this,(view,y,m,day)->{String value=kinds[i]+" · "+String.format(Locale.ROOT,"%02d.%02d.%04d",day,m+1,y);prefs.edit().putString("serviceReminder",value).apply();show("Garaż");},now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH)).show();
        }).setNegativeButton("Anuluj",null).show();
    }
    private void setReminder(int i){Calendar now=Calendar.getInstance();new DatePickerDialog(this,(v,y,m,day)->{prefs.edit().putString("serviceDate"+i,String.format(Locale.ROOT,"%02d.%02d.%04d",day,m+1,y)).apply();show("Garaż");},now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH)).show();}
    private void updateTripStats(){
        if(tripDistance==null||tripTime==null||tripAverage==null)return;
        boolean has=tripActive||prefs.contains("lastTripMetres");float metres=tripActive?tripMetres:prefs.getFloat("lastTripMetres",0);long millis=tripActive?SystemClock.elapsedRealtime()-tripStart:prefs.getLong("lastTripMillis",0);
        tripDistance.setText(has?String.format(Locale.getDefault(),"%.1f km",metres/1000):"—");tripTime.setText(has?String.format(Locale.ROOT,"%d min",millis/60000):"—");tripAverage.setText(has&&millis>0?String.format(Locale.getDefault(),"%.1f km/h",metres*3600/millis):"—");
    }
    private String tripText(){return tripActive?String.format(Locale.getDefault(),"Pomiar · %.1f km",tripMetres/1000f):prefs.getString("lastTrip","Brak zapisanej podróży");}
    private void tripDialog(){
        if(tripActive){new android.app.AlertDialog.Builder(this).setTitle("Pomiar podróży").setMessage(tripText()).setNegativeButton("Kontynuuj",null).setPositiveButton("Zakończ",(a,b)->finishTrip()).show();return;}
        new android.app.AlertDialog.Builder(this).setTitle("Ostatnia podróż").setMessage(tripText()+"\n\nPomiar GPS działa, gdy H3LM jest widoczny, i zapisuje tylko dystans oraz czas.").setNegativeButton("Zamknij",null).setPositiveButton("Rozpocznij",(a,b)->{if(!freshLocation()){Toast.makeText(this,"Poczekaj na sygnał GPS",Toast.LENGTH_SHORT).show();requestGps();return;}tripActive=true;tripStart=SystemClock.elapsedRealtime();tripMetres=0;tripPoint=null;show("Garaż");}).show();
    }
    private void finishTrip(){if(!tripActive)return;long millis=Math.max(0,SystemClock.elapsedRealtime()-tripStart);prefs.edit().putFloat("lastTripMetres",tripMetres).putLong("lastTripMillis",millis).putString("lastTrip",String.format(Locale.getDefault(),"%.1f km · %d min",tripMetres/1000f,millis/60000)).apply();tripActive=false;tripPoint=null;if(page.equals("Garaż"))show("Garaż");}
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
    private void configureGoogle(){EditText key=new EditText(this);key.setSingleLine();key.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);key.setHint("Klucz API Google Navigation");new android.app.AlertDialog.Builder(this).setTitle("Google Maps / Navigation SDK").setMessage("Podaj klucz z włączonym Navigation SDK, ograniczony do com.h3lm.car i certyfikatu APK. Klucz zapisuje się lokalnie; korzystanie może naliczać opłaty w Twoim projekcie.").setView(key).setNegativeButton("Anuluj",null).setNeutralButton("Mapa awaryjna",(d,i)->{getSharedPreferences("h3lm_google",MODE_PRIVATE).edit().remove("key").apply();recreate();}).setPositiveButton("Zapisz",(d,i)->{String value=key.getText().toString().trim();if(!value.isEmpty()){getSharedPreferences("h3lm_google",MODE_PRIVATE).edit().putString("key",value).apply();recreate();}}).show();}
    private void applyStyle(){if(google!=null)google.night(!prefs.getBoolean("light",dayMode));if(mapReady)map.setStyle("https://tiles.openfreemap.org/styles/"+(prefs.getBoolean("light",dayMode)?"liberty":"dark"));}
    private void zoom(int delta){if(google!=null&&google.ready()){google.zoom(delta);return;}if(map!=null)map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.zoomBy(delta),250);}
    private void center(){if(!freshLocation())return;if(google!=null&&google.ready()){google.center(lastLocation);return;}if(map!=null){LatLng p=new LatLng(lastLocation.getLatitude(),lastLocation.getLongitude());if(gpsMarker==null)gpsMarker=map.addMarker(new MarkerOptions().position(p).title("Moja pozycja").icon(locationIcon()));else gpsMarker.setPosition(p);if(map.getCameraPosition().zoom<5)map.moveCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(p,16));else map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLng(p),350);}}
    private LinearLayout searchOverlay,searchResults;
    private EditText placeQuery;
    private PlaceLookup placeLookup;
    private int placeRequest;
    private String shortcutToSave="";
    private Runnable placeDebounce;
    private boolean searching(){return searchOverlay!=null;}
    private void closeSearch(){placeRequest++;if(placeDebounce!=null)handler.removeCallbacks(placeDebounce);if(searchOverlay!=null){if(placeQuery!=null)((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(placeQuery.getWindowToken(),0);screen.removeView(searchOverlay);}searchOverlay=null;placeQuery=null;searchResults=null;placeLookup=null;shortcutToSave="";getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_UNSPECIFIED);}
    private void search(){
        if(searching())return;getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);String key=getSharedPreferences("h3lm_google",MODE_PRIVATE).getString("key","");placeLookup=null;
        if(!key.isEmpty()&&google!=null&&google.ready())try{placeLookup=new PlaceLookup(this,key);}catch(Exception|LinkageError ignored){}
        searchOverlay=col();searchOverlay.setPadding(d(15),d(8),d(15),d(8));searchOverlay.setBackgroundColor(BG);searchOverlay.setFocusableInTouchMode(true);
        LinearLayout bar=row();bar.setGravity(Gravity.CENTER_VERTICAL);bar.setBackground(outline(CARD,20,BORDER));TextView back=button("‹",this::closeSearch);back.setBackground(bg(Color.TRANSPARENT,0));back.setTextSize(25*uiScale());bar.addView(back,new LinearLayout.LayoutParams(d(44),d(45)));
        placeQuery=new EditText(this);placeQuery.setSingleLine(true);placeQuery.setTextColor(WHITE);placeQuery.setHintTextColor(MUTED);placeQuery.setHint("Szukaj adresu lub miejsca");placeQuery.setTextSize(18*uiScale());placeQuery.setBackgroundColor(Color.TRANSPARENT);placeQuery.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);placeQuery.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);bar.addView(placeQuery,new LinearLayout.LayoutParams(0,d(45),1));
        TextView mic=button("◉",this::voiceSearch);mic.setContentDescription("Wyszukiwanie głosowe");mic.setBackground(bg(Color.TRANSPARENT,0));bar.addView(mic,new LinearLayout.LayoutParams(d(43),d(45)));TextView clear=button("×",()->{placeQuery.setText("");});clear.setContentDescription("Wyczyść wyszukiwanie");clear.setBackground(bg(Color.TRANSPARENT,0));bar.addView(clear,new LinearLayout.LayoutParams(d(43),d(45)));searchOverlay.addView(bar);gap(searchOverlay,8);
        LinearLayout shortcuts=row();for(String slot:new String[]{"home","work"}){String label=slot.equals("home")?"⌂  Dom":"▣  Praca";String saved=prefs.getString("search_"+slot,"");TextView tile=button(label+"  ·  "+(saved.isEmpty()?"Ustaw":saved),()->{shortcutToSave=saved.isEmpty()?slot:"";placeQuery.setText(saved);placeQuery.requestFocus();if(saved.isEmpty())placeQuery.setHint("Wpisz adres: "+(slot.equals("home")?"Dom":"Praca"));else placeQuery.setSelection(placeQuery.length());});tile.setBackground(outline(CARD,12,BORDER));tile.setOnLongClickListener(v->{shortcutToSave=slot;placeQuery.setText("");placeQuery.setHint("Zmień adres: "+label);placeQuery.requestFocus();return true;});shortcuts.addView(tile,new LinearLayout.LayoutParams(0,d(42),1));if(slot.equals("home"))gap(shortcuts,8);}searchOverlay.addView(shortcuts);gap(searchOverlay,8);
        ScrollView scroll=new ScrollView(this);searchResults=col();scroll.addView(searchResults);searchOverlay.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));screen.addView(searchOverlay,new FrameLayout.LayoutParams(-1,-1));renderRecentPlaces();
        placeQuery.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void afterTextChanged(android.text.Editable e){}public void onTextChanged(CharSequence s,int start,int before,int count){schedulePlaceSearch(s.toString().trim(),false);}});
        placeQuery.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){schedulePlaceSearch(placeQuery.getText().toString().trim(),true);return true;}return false;});
        placeQuery.requestFocus();placeQuery.postDelayed(()->{if(searching())((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(placeQuery,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);},180);
    }
    private void voiceSearch(){try{Intent i=new Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT,"Dokąd jedziemy?");startActivityForResult(i,72);}catch(ActivityNotFoundException e){Toast.makeText(this,"Brak aplikacji rozpoznawania mowy",Toast.LENGTH_SHORT).show();}}
    private void renderRecentPlaces(){if(!searching())return;searchResults.removeAllViews();LinearLayout heading=row();heading.addView(text("Ostatnie wyszukiwania",15,WHITE,true),new LinearLayout.LayoutParams(0,d(34),1));TextView clear=button("Wyczyść",()->{prefs.edit().remove("recentSearchQueries").apply();renderRecentPlaces();});clear.setBackground(bg(Color.TRANSPARENT,0));heading.addView(clear,new LinearLayout.LayoutParams(d(85),d(34)));searchResults.addView(heading);try{org.json.JSONArray a=new org.json.JSONArray(prefs.getString("recentSearchQueries","[]"));for(int i=0;i<a.length();i++){String query=a.optString(i);if(!query.isEmpty())addPlaceRow("◷",query,"Ostatnie wyszukiwanie",()->{placeQuery.setText(query);placeQuery.setSelection(placeQuery.length());});}if(a.length()==0)searchResults.addView(text("Wpisz adres, nazwę firmy lub miejscowość.",14,MUTED,false));}catch(Exception ignored){}}
    private void rememberQuery(String query){if(query.isEmpty())return;try{org.json.JSONArray old=new org.json.JSONArray(prefs.getString("recentSearchQueries","[]")),next=new org.json.JSONArray().put(query);for(int i=0;i<old.length()&&next.length()<12;i++)if(!query.equalsIgnoreCase(old.optString(i)))next.put(old.optString(i));prefs.edit().putString("recentSearchQueries",next.toString()).apply();if(!shortcutToSave.isEmpty())prefs.edit().putString("search_"+shortcutToSave,query).apply();}catch(Exception ignored){}}
    private void addPlaceRow(String glyph,String name,String detail,Runnable click){LinearLayout line=row();line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(d(4),d(4),d(4),d(4));TextView icon=text(glyph,20,RED,true);icon.setGravity(Gravity.CENTER);icon.setBackground(bg(tint(),24));line.addView(icon,new LinearLayout.LayoutParams(d(39),d(39)));gap(line,10);LinearLayout info=col();info.setGravity(Gravity.CENTER_VERTICAL);TextView title=text(name,16,WHITE,true);title.setMaxLines(1);title.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(title);if(!detail.isEmpty()){TextView sub=text(detail,12,MUTED,false);sub.setMaxLines(1);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(sub);}line.addView(info,new LinearLayout.LayoutParams(0,-1,1));line.addView(text("›",20,MUTED,false));line.setOnClickListener(v->click.run());searchResults.addView(line,new LinearLayout.LayoutParams(-1,d(57)));View divider=new View(this);divider.setBackgroundColor(BORDER);searchResults.addView(divider,new LinearLayout.LayoutParams(-1,d(1)));}
    private void schedulePlaceSearch(String query,boolean immediate){if(!searching())return;int token=++placeRequest;if(placeDebounce!=null)handler.removeCallbacks(placeDebounce);if(query.length()<3){renderRecentPlaces();return;}searchResults.removeAllViews();searchResults.addView(text("Wyszukiwanie…",14,MUTED,false));placeDebounce=()->findPlaces(query,token);handler.postDelayed(placeDebounce,immediate?0:450);}
    private boolean currentPlaceRequest(int token){return searching()&&!isDestroyed()&&token==placeRequest;}
    private void findPlaces(String query,int token){if(!currentPlaceRequest(token))return;PlaceLookup lookup=placeLookup;if(lookup==null){findAddresses(query,token);return;}lookup.search(query,results->{if(!currentPlaceRequest(token))return;searchResults.removeAllViews();if(results.isEmpty())searchResults.addView(text("Nie znaleziono miejsca. Spróbuj innego adresu.",14,MUTED,false));else for(PlaceLookup.Result result:results)addPlaceRow("⌖",result.name,result.address,()->{if(!currentPlaceRequest(token))return;searchResults.removeAllViews();searchResults.addView(text("Pobieranie miejsca…",14,MUTED,false));lookup.resolve(result,coords->{if(currentPlaceRequest(token))acceptPlace(query,result.name+(result.address.isEmpty()?"":" · "+result.address),coords[0],coords[1]);},()->{if(currentPlaceRequest(token)){searchResults.removeAllViews();searchResults.addView(text("Nie udało się pobrać miejsca. Sprawdź Places API (New).",14,MUTED,false));}});});TextView attribution=text("Google Maps",12,MUTED,true);attribution.setGravity(Gravity.RIGHT);searchResults.addView(attribution);},()->{if(currentPlaceRequest(token))findAddresses(query,token);});}
    private void findAddresses(String query,int token){if(!Geocoder.isPresent()){if(currentPlaceRequest(token)){searchResults.removeAllViews();searchResults.addView(text("Wyszukiwanie adresów niedostępne. Włącz Places API (New) w Google Cloud.",14,MUTED,false));}return;}network.execute(()->{try{List<Address> results=new Geocoder(this).getFromLocationName(query,6);runOnUiThread(()->{if(!currentPlaceRequest(token))return;searchResults.removeAllViews();if(results==null||results.isEmpty()){searchResults.addView(text("Nie znaleziono adresu.",14,MUTED,false));return;}for(Address a:results){String label=a.getAddressLine(0);if(label==null)label=query;final String value=label;addPlaceRow("⌖",value,"Wynik wyszukiwania adresu",()->acceptPlace(query,value,a.getLatitude(),a.getLongitude()));}});}catch(Exception e){runOnUiThread(()->{if(currentPlaceRequest(token)){searchResults.removeAllViews();searchResults.addView(text("Nie udało się wyszukać adresu. Sprawdź internet.",14,MUTED,false));}});}});}
    private void acceptPlace(String query,String label,double lat,double lon){rememberQuery(query);closeSearch();selectDestination(new LatLng(lat,lon),label);}
    private void externalQuery(String q){if(q.trim().isEmpty())return;try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+Uri.encode(q.trim()))));}catch(ActivityNotFoundException ex){Toast.makeText(this,"Brak aplikacji nawigacyjnej",Toast.LENGTH_SHORT).show();}}
    private LinearLayout buildNavigationPanel(){
        LinearLayout panel=col();panel.setPadding(d(12),d(10),d(12),d(10));panel.setBackground(outline(CARD,14,RED));
        panel.addView(text("NASTĘPNY MANEWR",13,RED,true));gap(panel,5);
        LinearLayout turn=row();maneuverCard=turn;turn.setGravity(Gravity.CENTER_VERTICAL);turn.setPadding(d(8),d(6),d(8),d(6));turn.setBackground(bg(0xff08634e,12));maneuverIcon=new ImageView(this);maneuverIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);maneuverIcon.setColorFilter(Color.WHITE);turn.addView(maneuverIcon,new LinearLayout.LayoutParams(d(58),d(58)));
        maneuverGlyph=text("",46,Color.WHITE,true);maneuverGlyph.setGravity(Gravity.CENTER);turn.addView(maneuverGlyph,new LinearLayout.LayoutParams(d(58),d(65)));maneuverGlyph.setVisibility(View.GONE);gap(turn,7);
        LinearLayout detail=col();maneuverDistance=text("—",28,Color.WHITE,true);maneuverDistance.setMaxLines(1);detail.addView(maneuverDistance);maneuverRoad=text("Oczekiwanie na trasę",16,Color.WHITE,true);maneuverRoad.setMaxLines(2);detail.addView(maneuverRoad);turn.addView(detail,new LinearLayout.LayoutParams(0,-2,1));panel.addView(turn,new LinearLayout.LayoutParams(-1,0,3));gap(panel,7);
        View divider=new View(this);divider.setBackgroundColor(BORDER);panel.addView(divider,new LinearLayout.LayoutParams(-1,d(1)));gap(panel,7);
        panel.addView(text("CEL PODRÓŻY",12,RED,true));navDestination=text("",19,WHITE,true);navDestination.setMaxLines(2);navDestination.setEllipsize(android.text.TextUtils.TruncateAt.END);panel.addView(navDestination);
        LinearLayout metrics=row();metrics.setGravity(Gravity.CENTER_VERTICAL);LinearLayout summary=col();navTime=text("—",20,WHITE,true);navTime.setMaxLines(2);summary.addView(navTime);navArrival=text("",13,MUTED,false);summary.addView(navArrival);metrics.addView(summary,new LinearLayout.LayoutParams(0,-2,1));navLimit=text("",19,Color.BLACK,true);navLimit.setGravity(Gravity.CENTER);GradientDrawable sign=bg(Color.WHITE,40);sign.setShape(GradientDrawable.OVAL);sign.setStroke(d(5),0xffe60024);navLimit.setBackground(sign);navLimit.setVisibility(View.GONE);metrics.addView(navLimit,new LinearLayout.LayoutParams(d(55),d(55)));panel.addView(metrics,new LinearLayout.LayoutParams(-1,0,2));
        TextView stop=button("✕  Zakończ podróż",this::clearRoute);stop.setBackground(outline(0xff261318,12,RED));stop.setTextColor(Color.WHITE);panel.addView(stop,new LinearLayout.LayoutParams(-1,d(45)));return panel;
    }
    private String navigationDistance(Integer metres){return metres==null||metres<0?"—":metres<1000?metres+" m":String.format(Locale.getDefault(),"%.1f km",metres/1000.0);}
    private String maneuverSymbol(int type){
        switch(type){
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.TURN_LEFT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.ON_RAMP_LEFT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.OFF_RAMP_LEFT:return "↰";
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.TURN_RIGHT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.ON_RAMP_RIGHT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.OFF_RAMP_RIGHT:return "↱";
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.TURN_SLIGHT_LEFT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.TURN_KEEP_LEFT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.FORK_LEFT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.MERGE_LEFT:return "↖";
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.TURN_SLIGHT_RIGHT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.TURN_KEEP_RIGHT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.FORK_RIGHT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.MERGE_RIGHT:return "↗";
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.STRAIGHT:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.DEPART:
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.NAME_CHANGE:return "↑";
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.TURN_U_TURN_CLOCKWISE:return "↷";
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.TURN_U_TURN_COUNTERCLOCKWISE:return "↶";
            case com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver.DESTINATION:return "⚑";
            default:return ""; // native Google header remains for maneuvers not represented accurately
        }
    }
    private void updateRouteControls(){
        if(mapSearch==null||activeRouteControls==null)return;
        boolean running=google!=null&&google.guiding(),split=running&&page.equals("Mapa")&&navigationPanel!=null;
        mapSearch.setVisibility(running?View.GONE:View.VISIBLE);activeRouteControls.setVisibility(running&&!split?View.VISIBLE:View.GONE);
        if(navigationPanel!=null){navigationPanel.setVisibility(split?View.VISIBLE:View.GONE);navigationGap.setVisibility(split?View.VISIBLE:View.GONE);}
        if(running){routeBar.setVisibility(View.GONE);routeEta.setVisibility(View.GONE);}
        if(mapZoom!=null){FrameLayout.LayoutParams zp=(FrameLayout.LayoutParams)mapZoom.getLayoutParams();if(zp.bottomMargin!=d(8)){zp.bottomMargin=d(8);mapZoom.setLayoutParams(zp);}}
        if(activeRouteControls.getLayoutParams() instanceof FrameLayout.LayoutParams){FrameLayout.LayoutParams ap=(FrameLayout.LayoutParams)activeRouteControls.getLayoutParams();if(ap.gravity!=(Gravity.BOTTOM|Gravity.LEFT)){ap.gravity=Gravity.BOTTOM|Gravity.LEFT;ap.leftMargin=d(8);ap.bottomMargin=d(48);activeRouteControls.setLayoutParams(ap);}}
        if(google==null)return;
        com.google.android.libraries.mapsplatform.turnbyturn.model.NavInfo info=split?google.navInfo():null;
        com.google.android.libraries.mapsplatform.turnbyturn.model.StepInfo step=info==null?null:info.getCurrentStep();
        android.graphics.Bitmap bitmap=step==null?null:step.getManeuverBitmap();
        String glyph=step==null?"":maneuverSymbol(step.getManeuver());
        Integer metres=info==null?null:info.getDistanceToCurrentStepMeters();
        boolean hasManeuver=step!=null&&(bitmap!=null||!glyph.isEmpty())&&metres!=null&&metres>=0;
        google.panel(split,split&&hasManeuver); // hide duplicate ETA independently; preserve native instructions if incomplete
        if(!split)return;
        if(bitmap!=lastManeuverBitmap||maneuverIcon.getDrawable()==null){maneuverIcon.setImageBitmap(bitmap);lastManeuverBitmap=bitmap;}
        maneuverIcon.setVisibility(bitmap==null?View.GONE:View.VISIBLE);maneuverGlyph.setVisibility(bitmap==null&&!glyph.isEmpty()?View.VISIBLE:View.GONE);maneuverGlyph.setText(glyph);
        maneuverDistance.setText(metres!=null&&metres>=0?navigationDistance(metres):google.activeGuidance()?"—":"Obliczanie…");
        String road=step==null?"":step.getFullRoadName();String instructions=step==null?"":step.getFullInstructionText();
        maneuverRoad.setText(road!=null&&!road.isEmpty()?road:instructions!=null&&!instructions.isEmpty()?instructions:"Oczekiwanie na manewr");
        maneuverCard.setVisibility(View.VISIBLE);if(!hasManeuver&&google.activeGuidance()){maneuverIcon.setVisibility(View.GONE);maneuverGlyph.setVisibility(View.GONE);maneuverDistance.setText("Na mapie");maneuverDistance.setTextSize(20*uiScale());maneuverRoad.setText("Wskazówka Google");}else maneuverDistance.setTextSize(28*uiScale());
        navDestination.setText(destinationLabel.isEmpty()?"Wybrany cel":destinationLabel);
        String[] eta=google.eta().split(" · ");navTime.setText(eta.length>=2?eta[0]+" · "+eta[1]:"—");navArrival.setText(eta.length>=3?"Przyjazd "+eta[2]:"");
        int limit=prefs.getBoolean("speedLimitEnabled",false)&&freshLocation()?currentRoadLimit:-1;
        navLimit.setVisibility(limit>0?View.VISIBLE:View.GONE);if(limit>0){navLimit.setText(Integer.toString(limit));navLimit.setContentDescription("Orientacyjne ograniczenie OSM: "+limit+" km/h");}
    }
    private void openNavigation(LatLng p){if(google!=null&&google.ready()){routeBar.setVisibility(View.GONE);follow=true;followPausedAt=0;updateFollowControl();google.destination(p.getLatitude(),p.getLongitude());return;}Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("google.navigation:q="+p.getLatitude()+","+p.getLongitude()));try{startActivity(i);}catch(ActivityNotFoundException ex){externalQuery(p.getLatitude()+","+p.getLongitude());}}
    private void selectDestination(LatLng p,String label){
        clearRoute();destination=p;destinationLabel=label;pauseFollowing();routeInfo.setText(label);routeBar.setVisibility(View.VISIBLE);show("Mapa");
        if(map!=null){destinationMarker=map.addMarker(new MarkerOptions().position(p).title(label));map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(p,14),350);}
        if(google!=null&&google.ready())return;if(!freshLocation())return;
        new android.app.AlertDialog.Builder(this).setTitle("Podgląd trasy").setMessage("Obliczenie podglądu wysyła pozycję i cel do publicznego serwera OSRM. To podgląd testowy, nie nawigacja na żywo.").setNegativeButton("Nie teraz",null).setPositiveButton("Oblicz",(a,b)->previewRoute()).show();
    }
    private boolean freshLocation(){if(lastLocation==null||!hasLocationPermission()||!locationEnabled())return false;long age=SystemClock.elapsedRealtimeNanos()-lastLocation.getElapsedRealtimeNanos();return age>=0&&age<10_000_000_000L;}
    private void previewRoute(){if(!freshLocation()||destination==null)return;Location start=new Location(lastLocation);LatLng end=destination;int token=++routeRequest;routeInfo.setText("Obliczanie trasy…");
        network.execute(()->{try{OnlineData.Route r=OnlineData.preview(start,end.getLatitude(),end.getLongitude());runOnUiThread(()->{if(isDestroyed()||token!=routeRequest)return;lastRoute=r;if(map!=null)routeLine=map.addPolyline(new PolylineOptions().addAll(r.points).color(RED).width(5));routeInfo.setText(String.format(Locale.getDefault(),"%.1f km · ok. %d min · %s",r.metres/1000,Math.round(r.seconds/60),destinationLabel));});}
        catch(Exception ex){runOnUiThread(()->{if(!isDestroyed()&&token==routeRequest)routeInfo.setText("Podgląd niedostępny · użyj Jedź");});}});
    }
    private void clearRoute(){follow=true;followPausedAt=0;updateFollowControl();if(google!=null)google.clear();routeRequest++;destination=null;lastRoute=null;if(map!=null){if(routeLine!=null)map.removePolyline(routeLine);if(destinationMarker!=null)map.removeMarker(destinationMarker);}routeLine=null;destinationMarker=null;routeInfo.setText("");routeBar.setVisibility(View.GONE);if(mapWanted()&&freshLocation())center();}
    private void refreshWeather(){if(!prefs.getBoolean("weather",false)||!freshLocation())return;lastWeather=SystemClock.elapsedRealtime();Location l=new Location(lastLocation);weather.setText("Pogoda · aktualizacja…");
        network.execute(()->{try{String result=OnlineData.weather(l);runOnUiThread(()->{if(!isDestroyed()&&prefs.getBoolean("weather",false))weather.setText(result);});}catch(Exception ex){runOnUiThread(()->{if(!isDestroyed()&&prefs.getBoolean("weather",false))weather.setText("Pogoda · offline");});}});
    }
    private void setTextChanged(TextView v,CharSequence value){if(v!=null&&!android.text.TextUtils.equals(v.getText(),value))v.setText(value);}
    private void syncMiniPlayer(){if(miniPlayer==null||miniPlayer.getVisibility()!=View.VISIBLE)return;setTextChanged(miniTitle,title.getText());setTextChanged(miniArtist,artist.getText());setTextChanged(miniPlay,play.getText());}
    private void refreshMedia(){try{
        MediaSessionManager mgr=(MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);
        List<MediaController> sessions=mgr.getActiveSessions(new ComponentName(this,MediaAccess.class));media=null;
        for(MediaController c:sessions){if(c.getPlaybackState()!=null&&c.getPlaybackState().getState()==PlaybackState.STATE_PLAYING){media=c;if(c.getPackageName().equals(preferredMedia))break;}}
        if(media==null)for(MediaController c:sessions){if(c.getPackageName().equals(preferredMedia)){media=c;break;}}
        if(media==null&&!sessions.isEmpty())media=sessions.get(0);
        if(media==null){title.setText("Brak odtwarzania");artist.setText("Uruchom swoją muzykę");play.setText("▶");resetProgress();sourceLabel.setText("MULTIMEDIA");sourcePicker.setText("Źródło ▾");updateArtwork(null,"");highlightSource(selectedSource);syncMiniPlayer();renderQueue();return;}
        MediaMetadata m=media.getMetadata();String t=m==null?null:m.getString(MediaMetadata.METADATA_KEY_TITLE),a=m==null?null:m.getString(MediaMetadata.METADATA_KEY_ARTIST);
        setTextChanged(title,t==null?"Odtwarzacz":t);setTextChanged(artist,a==null?media.getPackageName():a);setTextChanged(play,media.getPlaybackState()!=null&&media.getPlaybackState().getState()==PlaybackState.STATE_PLAYING?"Ⅱ":"▶");
        String favorite=currentTrackKey();favoriteButton.setText(favorite!=null&&prefs.getStringSet("favoriteTracks",Collections.emptySet()).contains(favorite)?"♥":"♡");
        selectedSource=sourceIndex(media.getPackageName());highlightSource(selectedSource);sourceLabel.setText(selectedSource<0?"MULTIMEDIA":SOURCE_NAMES[selectedSource].toUpperCase(Locale.ROOT));sourcePicker.setText((selectedSource<0?"Źródło":SOURCE_NAMES[selectedSource])+" ▾");
        if(selectedSource>=2&&prefs.getString(sourceKey(selectedSource),"").isEmpty())prefs.edit().putString(sourceKey(selectedSource),media.getPackageName()).apply();
        PlaybackState state=media.getPlaybackState();long total=m==null?0:m.getLong(MediaMetadata.METADATA_KEY_DURATION);
        if(state!=null&&total>0&&state.getPosition()>=0){long pos=state.getPosition();if(state.getState()==PlaybackState.STATE_PLAYING)pos+=(long)((SystemClock.elapsedRealtime()-state.getLastPositionUpdateTime())*state.getPlaybackSpeed());pos=Math.max(0,Math.min(total,pos));if(!seeking)progress.setProgress((int)(pos*1000/total));progress.setEnabled((state.getActions()&PlaybackState.ACTION_SEEK_TO)!=0);setTextChanged(elapsed,time(pos));setTextChanged(duration,time(total));}else resetProgress();
        Bitmap art=m==null?null:m.getBitmap(MediaMetadata.METADATA_KEY_ART);if(art==null&&m!=null)art=m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);updateArtwork(art,media.getPackageName()+"|"+t+"|"+a+"|"+(m==null?"":m.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)));
        shuffle.setEnabled(findCustomAction("shuffle")!=null);repeat.setEnabled(findCustomAction("repeat")!=null);shuffle.setAlpha(shuffle.isEnabled()?1f:.42f);repeat.setAlpha(repeat.isEnabled()?1f:.42f);syncMiniPlayer();renderQueue();
    }catch(SecurityException ex){title.setText("Podłącz multimedia");artist.setText("Dotknij ▶, aby nadać dostęp");media=null;resetProgress();updateArtwork(null,"");renderQueue();}}
    private String sourceKey(int index){return index==3?"radioPackage":"mediaSource"+index;}
    private String assignedSource(int index){
        if(index==0)return "com.spotify.music";if(index==1)return "com.google.android.apps.youtube.music";
        String saved=prefs.getString(sourceKey(index),"");if(!saved.isEmpty()&&getPackageManager().getLaunchIntentForPackage(saved)!=null)return saved;
        List<ResolveInfo> matches=new ArrayList<>();for(ResolveInfo item:getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){String pkg=item.activityInfo.packageName;if(sourceKind(pkg,item.loadLabel(getPackageManager()).toString())==index&&getPackageManager().getLaunchIntentForPackage(pkg)!=null)matches.add(item);}
        Set<String> unique=new HashSet<>();for(ResolveInfo item:matches)unique.add(item.activityInfo.packageName);
        if(unique.size()==1){String pkg=unique.iterator().next();prefs.edit().putString(sourceKey(index),pkg).apply();return pkg;}return "";
    }
    private int sourceKind(String pkg,String label){String p=pkg.toLowerCase(Locale.ROOT),n=label.toLowerCase(Locale.ROOT).trim();
        if(p.equals("com.spotify.music"))return 0;if(p.equals("com.google.android.apps.youtube.music"))return 1;
        if(p.endsWith(".btmusic")||p.endsWith(".bluetoothmusic")||n.equals("bt music")||n.equals("bluetooth music")||n.equals("muzyka bluetooth"))return 2;
        if(p.endsWith(".radio")||p.endsWith(".fmradio")||n.equals("radio")||n.equals("fm radio"))return 3;
        if(p.endsWith(".localmusic")||p.equals("org.videolan.vlc")||n.equals("local music")||n.equals("muzyka lokalna")||n.equals("odtwarzacz muzyki"))return 4;return -1;
    }
    private int sourceIndex(String pkg){for(int i=0;i<5;i++){String known=i<2?(i==0?"com.spotify.music":"com.google.android.apps.youtube.music"):prefs.getString(sourceKey(i),"");if(!known.isEmpty()&&known.equals(pkg))return i;}String label="";try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception ignored){}return sourceKind(pkg,label);}
    private android.graphics.drawable.Drawable sourceIcon(int i){String pkg=assignedSource(i);try{if(!pkg.isEmpty())return getPackageManager().getApplicationIcon(pkg);}catch(Exception ignored){}return getDrawable(new int[]{android.R.drawable.ic_media_play,android.R.drawable.ic_media_play,android.R.drawable.ic_menu_share,android.R.drawable.ic_menu_manage,android.R.drawable.ic_menu_agenda}[i]);}
    private int[] albumColors;
    private void applyAlbumAmbient(boolean animate){
        if(mediaCard==null)return;
        if(fullMedia){mediaCard.setBackgroundColor(Color.TRANSPARENT);android.graphics.drawable.Drawable next=musicTab==0&&albumColors!=null?new AlbumAmbient(albumColors,BG,false,dayMode):bg(BG,0);android.graphics.drawable.Drawable old=body.getBackground();if(animate&&!prefs.getBoolean("lowPowerUi",true)&&musicTab==0&&old!=null){android.graphics.drawable.TransitionDrawable t=new android.graphics.drawable.TransitionDrawable(new android.graphics.drawable.Drawable[]{old,next});t.setCrossFadeEnabled(true);body.setBackground(t);t.startTransition(320);}else body.setBackground(next);return;}
        android.graphics.drawable.Drawable old=mediaCard.getBackground(),next=albumColors==null?premium(BORDER,false):new AlbumAmbient(albumColors,CARD,true,dayMode);albumBackdrop=next;
        if(animate&&!prefs.getBoolean("lowPowerUi",true)&&old!=null){android.graphics.drawable.TransitionDrawable transition=new android.graphics.drawable.TransitionDrawable(new android.graphics.drawable.Drawable[]{old,next});transition.setCrossFadeEnabled(true);mediaCard.setBackground(transition);transition.startTransition(320);}else mediaCard.setBackground(next);
    }
    private void updateArtwork(Bitmap art,String key){
        String token=art==null?"empty":key+"|"+art.getWidth()+"x"+art.getHeight();if(token.equals(artworkKey))return;artworkKey=token;lastCover=art;
        if(art==null){cover.setImageResource(R.drawable.brand);if(miniCover!=null)miniCover.setImageResource(R.drawable.brand);albumColors=null;applyAlbumAmbient(true);return;}
        cover.setImageBitmap(art);if(miniCover!=null)miniCover.setImageBitmap(art);
        try{Bitmap software=art.getConfig()==Bitmap.Config.HARDWARE?art.copy(Bitmap.Config.ARGB_8888,false):art;albumColors=AlbumAmbient.colors(software);if(software!=art)software.recycle();}catch(Exception e){albumColors=null;}
        applyAlbumAmbient(true);
    }
    private void highlightSource(int index){String signature=String.valueOf(index);if(signature.equals(sourceSignature))return;sourceSignature=signature;for(int i=0;i<sourceTiles.length;i++){LinearLayout tile=sourceTiles[i];if(tile!=null)tile.setBackground(outline(i==index?tint():Color.TRANSPARENT,7,i==index?RED:BORDER));}}
    private void chooseSourceApp(int index){
        List<ResolveInfo> apps=getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);apps.removeIf(a->a.activityInfo.packageName.equals(getPackageName()));apps.sort(Comparator.comparing(a->a.loadLabel(getPackageManager()).toString()));String[] names=new String[apps.size()];for(int i=0;i<names.length;i++)names[i]=apps.get(i).loadLabel(getPackageManager()).toString();
        new android.app.AlertDialog.Builder(this).setTitle("Przypisz: "+SOURCE_NAMES[index]).setItems(names,(d,i)->{prefs.edit().putString(sourceKey(index),apps.get(i).activityInfo.packageName).apply();Toast.makeText(this,"Zapisano przypisanie",Toast.LENGTH_SHORT).show();}).setNegativeButton("Anuluj",null).show();
    }
    private void showSourceMenu(){ android.widget.PopupMenu menu=new android.widget.PopupMenu(this,sourcePicker);for(int i=0;i<SOURCE_NAMES.length;i++)menu.getMenu().add(0,i,i,SOURCE_NAMES[i]);menu.setOnMenuItemClickListener(item->{selectSource(item.getItemId());return true;});menu.show();}
    private void backup(boolean export){Intent intent=new Intent(export?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");if(export)intent.putExtra(Intent.EXTRA_TITLE,"H3LM-backup.json");startActivityForResult(intent,export?30:31);}
    private boolean backupKey(String key){return key.matches("dashboardMusicFocus|theme|customColor|appearance|brightness|light|weather|preset|ratio|customLayout|widgetOrder|mapWidget|mediaWidget|speedWidget|weatherWidget|clockWidget|carWidget|tripWidget|appsWidget|favorites|favoriteTracks|hiddenApps|car|carDetails|registration|odometer|transmission|fuel|customServiceCount|serviceHistory|customServiceName[0-9]+|serviceDoneDate[0-9]+|serviceDoneKm[0-9]+|serviceIntervalKm[0-9]+|serviceIntervalMonths[0-9]+|speedLimitEnabled|speedLimitWarning|speedLimitTolerance|gaugeStyle|pageAnimation");}
    private void backupResult(int request,Uri uri){
        if(request==30){try(java.io.OutputStream out=getContentResolver().openOutputStream(uri)){org.json.JSONObject data=new org.json.JSONObject();for(Map.Entry<String,?> entry:prefs.getAll().entrySet())if(backupKey(entry.getKey())){Object value=entry.getValue();data.put(entry.getKey(),value instanceof Set?new org.json.JSONArray((Set<?>)value):value);}org.json.JSONObject root=new org.json.JSONObject();root.put("format",1);root.put("settings",data);out.write(root.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));Toast.makeText(this,"Kopia zapisana",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Nie udało się zapisać kopii",Toast.LENGTH_SHORT).show();}return;}
        try(java.io.InputStream in=getContentResolver().openInputStream(uri);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>2_000_000)throw new java.io.IOException();}org.json.JSONObject root=new org.json.JSONObject(out.toString("UTF-8"));if(root.getInt("format")!=1)throw new java.io.IOException();org.json.JSONObject data=root.getJSONObject("settings");
            new android.app.AlertDialog.Builder(this).setTitle("Import ustawień").setMessage("Czy zastąpić zapisane ustawienia danymi z kopii?").setNegativeButton("Anuluj",null).setPositiveButton("Importuj",(dialog,which)->{try{SharedPreferences.Editor ed=prefs.edit();Iterator<String> keys=data.keys();while(keys.hasNext()){String k=keys.next();if(!backupKey(k))continue;Object v=data.get(k);if(k.equals("favorites")||k.equals("favoriteTracks")||k.equals("hiddenApps")){if(!(v instanceof org.json.JSONArray))throw new IllegalArgumentException();Set<String> set=new HashSet<>();org.json.JSONArray array=(org.json.JSONArray)v;for(int i=0;i<array.length();i++)set.add(array.getString(i));ed.putStringSet(k,set);}else if(k.matches("theme|customColor|brightness|ratio|odometer|customServiceCount|serviceDoneKm[0-9]+|serviceIntervalKm[0-9]+|serviceIntervalMonths[0-9]+|speedLimitTolerance|gaugeStyle|pageAnimation")){if(!(v instanceof Integer))throw new IllegalArgumentException();int value=(Integer)v;if(k.equals("customServiceCount")&&(value<0||value>100)||k.equals("ratio")&&(value<20||value>80))throw new IllegalArgumentException();ed.putInt(k,value);}else if(k.matches("dashboardMusicFocus|light|weather|customLayout|.*Widget|speedLimitEnabled|speedLimitWarning")){if(!(v instanceof Boolean))throw new IllegalArgumentException();ed.putBoolean(k,(Boolean)v);}else{if(!(v instanceof String))throw new IllegalArgumentException();ed.putString(k,(String)v);}}ed.apply();recreate();}catch(Exception e){Toast.makeText(this,"Nieprawidłowa kopia",Toast.LENGTH_SHORT).show();}}).show();
        }catch(Exception e){Toast.makeText(this,"Nieprawidłowa kopia",Toast.LENGTH_SHORT).show();}
    }
    private void selectSource(int i){
        selectedSource=i;highlightSource(i);String pkg=assignedSource(i);if(!pkg.isEmpty()&&getPackageManager().getLaunchIntentForPackage(pkg)!=null){preferredMedia=pkg;launchPackage(pkg);return;}
        preferredMedia="";if(i==2){startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));return;}
        if(i==4){try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"),20);}catch(ActivityNotFoundException ex){Toast.makeText(this,"Brak dostępu do plików",Toast.LENGTH_SHORT).show();}return;}
        Toast.makeText(this,i<2?"Aplikacja nie jest zainstalowana":"Przypisz aplikację w System → Multimedia",Toast.LENGTH_SHORT).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==72&&result==RESULT_OK&&data!=null&&searching()){ArrayList<String> words=data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);if(words!=null&&!words.isEmpty()){placeQuery.setText(words.get(0));placeQuery.setSelection(placeQuery.length());schedulePlaceSearch(words.get(0),true);}return;}if((request==30||request==31)&&result==RESULT_OK&&data!=null&&data.getData()!=null){backupResult(request,data.getData());return;}if(request==20&&result==RESULT_OK&&data!=null&&data.getData()!=null){try{Intent playFile=new Intent(Intent.ACTION_VIEW).setDataAndType(data.getData(),"audio/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(playFile);}catch(ActivityNotFoundException ex){Toast.makeText(this,"Brak odtwarzacza plików audio",Toast.LENGTH_SHORT).show();}}}
    private PlaybackState.CustomAction findCustomAction(String keyword){if(media==null||media.getPlaybackState()==null||media.getPlaybackState().getCustomActions()==null)return null;for(PlaybackState.CustomAction action:media.getPlaybackState().getCustomActions()){String name=(action.getName()+" "+action.getAction()).toLowerCase(Locale.ROOT);if(name.contains(keyword))return action;}return null;}
    private void customMediaAction(String keyword){PlaybackState.CustomAction action=findCustomAction(keyword);if(action==null){Toast.makeText(this,"Źródło nie udostępnia tej funkcji",Toast.LENGTH_SHORT).show();return;}try{media.getTransportControls().sendCustomAction(action.getAction(),action.getExtras());}catch(Exception ignored){}}
    private void renderQueue(){
        if(queuePanel==null||!page.equals("Muzyka")||!queueOpen)return;List<android.media.session.MediaSession.QueueItem> items=media==null?null:media.getQueue();long current=media==null||media.getPlaybackState()==null?-1:media.getPlaybackState().getActiveQueueItemId();
        StringBuilder signature=new StringBuilder().append(current);if(items!=null)for(android.media.session.MediaSession.QueueItem item:items)signature.append(item.getQueueId()).append(item.getDescription().getTitle());
        if(queueSignature.equals(signature.toString()))return;queueSignature=signature.toString();queuePanel.removeAllViews();
        LinearLayout header=row();header.addView(text("Kolejka",18,WHITE,true),new LinearLayout.LayoutParams(0,d(40),1));TextView close=button("×",()->{queueOpen=false;show("Muzyka");});close.setTextSize(23);close.setBackground(bg(Color.TRANSPARENT,0));header.addView(close,new LinearLayout.LayoutParams(d(40),d(36)));queuePanel.addView(header);gap(queuePanel,7);
        if(items==null||items.isEmpty()){queuePanel.addView(text("Odtwarzacz nie udostępnia kolejki.",12,MUTED,false));return;}
        ScrollView scroll=new ScrollView(this);LinearLayout list=col();scroll.addView(list);queuePanel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        for(android.media.session.MediaSession.QueueItem item:items){android.media.MediaDescription desc=item.getDescription();LinearLayout line=row();line.setPadding(d(6),d(5),d(6),d(5));line.setGravity(Gravity.CENTER_VERTICAL);line.setBackground(item.getQueueId()==current?outline(tint(),7,RED):bg(Color.TRANSPARENT,0));ImageView icon=new ImageView(this);icon.setBackground(bg(CARD,7));icon.setClipToOutline(true);if(desc.getIconBitmap()!=null)icon.setImageBitmap(desc.getIconBitmap());else if(item.getQueueId()==current&&lastCover!=null)icon.setImageBitmap(lastCover);else {icon.setImageResource(android.R.drawable.ic_media_play);icon.setColorFilter(MUTED);if(desc.getIconUri()!=null&&"content".equals(desc.getIconUri().getScheme()))loadQueueArt(icon,desc.getIconUri());}icon.setScaleType(ImageView.ScaleType.CENTER_CROP);line.addView(icon,new LinearLayout.LayoutParams(d(43),d(43)));gap(line,8);LinearLayout info=col();TextView name=text(String.valueOf(desc.getTitle()),13,WHITE,true);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(name);if(desc.getSubtitle()!=null){TextView sub=text(desc.getSubtitle().toString(),11,MUTED,false);sub.setSingleLine();sub.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(sub);}line.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            line.setOnClickListener(v->{if(media!=null&&media.getPlaybackState()!=null&&(media.getPlaybackState().getActions()&PlaybackState.ACTION_SKIP_TO_QUEUE_ITEM)!=0)media.getTransportControls().skipToQueueItem(item.getQueueId());else Toast.makeText(this,"Źródło nie pozwala zmienić kolejki",Toast.LENGTH_SHORT).show();});list.addView(line,new LinearLayout.LayoutParams(-1,d(56)));View sep=new View(this);sep.setBackgroundColor(BORDER);list.addView(sep,new LinearLayout.LayoutParams(-1,d(1)));gap(list,3);}
    }
    private void loadQueueArt(ImageView target,Uri uri){
        network.execute(()->{try(java.io.InputStream in=getContentResolver().openInputStream(uri)){if(in==null)return;android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();options.inSampleSize=4;Bitmap bitmap=android.graphics.BitmapFactory.decodeStream(in,null,options);if(bitmap!=null)runOnUiThread(()->{if(!isDestroyed()){target.clearColorFilter();target.setImageBitmap(bitmap);}});}catch(Exception ignored){}});
    }
    private String time(long ms){long s=ms/1000;return String.format(Locale.ROOT,"%d:%02d",s/60,s%60);}
    private void resetProgress(){if(!seeking)progress.setProgress(0);progress.setEnabled(false);elapsed.setText("—");duration.setText("—");}
    private void transport(int action){if(media==null){if(action==1)startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));else show("Aplikacje");return;}MediaController.TransportControls c=media.getTransportControls();if(action==0)c.skipToPrevious();else if(action==2)c.skipToNext();else if(media.getPlaybackState()!=null&&media.getPlaybackState().getState()==PlaybackState.STATE_PLAYING)c.pause();else c.play();}
    private void speedSettings(LinearLayout l){l.addView(text("Speed Limit Assist · OSM",16,WHITE,true));Switch enabled=new Switch(this);enabled.setText("Znaki ograniczeń (OSM · wysyła pozycję do Overpass)");enabled.setChecked(prefs.getBoolean("speedLimitEnabled",false));enabled.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("speedLimitEnabled",on).apply();if(!on){limitRoads=null;currentRoadLimit=-1;limitStatus="Wyłączony";gauge.setLimit(-1,false,false,0);}else if(lastLocation!=null)updateSpeedLimit(lastLocation);});l.addView(enabled);l.addView(text("Prędkość: GPS, a gdy radio nie przekazuje prędkości — ostrożne oszacowanie oznaczone ~.",12,MUTED,false));l.addView(button("Diagnostyka GPS i znaków",this::requestGps));Switch warning=new Switch(this);warning.setText("Podświetl przekroczenie limitu");warning.setChecked(prefs.getBoolean("speedLimitWarning",false));warning.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("speedLimitWarning",on).apply());l.addView(warning);l.addView(button("Tolerancja ostrzeżenia: "+prefs.getInt("speedLimitTolerance",0)+" km/h",()->new android.app.AlertDialog.Builder(this).setTitle("Tolerancja").setItems(new String[]{"0 km/h","5 km/h","10 km/h"},(d,i)->{prefs.edit().putInt("speedLimitTolerance",i*5).apply();show("System");}).show()));l.addView(button("Styl prędkościomierza",()->new android.app.AlertDialog.Builder(this).setTitle("Styl").setItems(new String[]{"Segmentowy","Cyfrowy","Pasek"},(d,i)->{prefs.edit().putInt("gaugeStyle",i).apply();gauge.setGaugeStyle(i);}).show()));l.addView(text("Limit orientacyjny. Brak pewnych danych oznacza kreskę. Zawsze obowiązują znaki drogowe.",12,MUTED,false));}
    private void updateSpeedLimit(Location p){
        boolean on=prefs.getBoolean("speedLimitEnabled",false);if(!on||!hasPreciseLocation()||!freshLocation()||p==null||!p.hasAccuracy()||p.getAccuracy()>25){currentRoadLimit=-1;limitStatus=!on?"Wyłączony":"Brak dostatecznie dokładnej pozycji";gauge.setLimit(-1,on,false,0);return;}
        long now=SystemClock.elapsedRealtime();boolean fresh=limitRoads!=null&&limitOrigin!=null&&limitOrigin.distanceTo(p)<300&&now-limitFetched<900000;
        currentRoadLimit=fresh?SpeedLimit.match(limitRoads,p):-1;
        if(fresh)limitStatus=currentRoadLimit>0?"Dane OSM · "+currentRoadLimit+" km/h":"Brak jednoznacznego limitu dla drogi";
        else if(limitLoading)limitStatus="Pobieranie danych drogi";else if(now-limitAttempt>=30000)limitStatus="Oczekiwanie na dane drogi";
        gauge.setLimit(currentRoadLimit,true,prefs.getBoolean("speedLimitWarning",false),prefs.getInt("speedLimitTolerance",0));
        if(fresh||limitLoading||(limitAttempt>0&&now-limitAttempt<30000))return;limitLoading=true;limitAttempt=now;limitStatus="Pobieranie danych drogi";Location copy=new Location(p);
        network.execute(()->{org.json.JSONObject result=null;try{result=SpeedLimit.fetch(copy);}catch(Exception ignored){}org.json.JSONObject finalResult=result;runOnUiThread(()->{limitLoading=false;if(isDestroyed()||!prefs.getBoolean("speedLimitEnabled",false))return;if(finalResult!=null){limitRoads=finalResult;limitOrigin=copy;limitFetched=SystemClock.elapsedRealtime();}else limitStatus="OSM niedostępne · sprawdź internet";if(freshLocation())updateSpeedLimit(lastLocation);});});
    }
    private void updateVehicleSpeed(Location p){
        if(!hasPreciseLocation()||p.getAccuracy()>50){speedAnchors.clear();lastDirectAt=0;estimatedKmh=-1;speedSource="Brak dokładnego GPS";gauge.setSpeed(-1,false);return;}
        if(p.hasSpeed()&&Float.isFinite(p.getSpeed())&&p.getSpeed()>=0&&p.getSpeed()<=100&&(!p.hasSpeedAccuracy()||p.getSpeedAccuracyMetersPerSecond()<=3)){speedAnchors.put(String.valueOf(p.getProvider()),new Location(p));lastDirectAt=SystemClock.elapsedRealtime();estimatedKmh=-1;speedSource="Bezpośredni odczyt GPS";gauge.setSpeed(Math.round(p.getSpeed()*3.6f),false);return;}
        if(lastDirectAt>0&&SystemClock.elapsedRealtime()-lastDirectAt<=2500)return;
        if(p.getAccuracy()>10){speedAnchors.clear();lastDirectAt=0;estimatedKmh=-1;speedSource="Brak prędkości w sygnale i dokładnej pozycji";gauge.setSpeed(-1,false);return;}
        String provider=String.valueOf(p.getProvider());Location anchor=speedAnchors.get(provider);if(anchor==null||anchor.getAccuracy()>10){anchor=new Location(p);speedAnchors.put(provider,anchor);}
        double seconds=(p.getElapsedRealtimeNanos()-anchor.getElapsedRealtimeNanos())/1e9;
        if(seconds>10||seconds<0){speedAnchors.put(provider,new Location(p));if(provider.equals(estimateProvider))estimatedKmh=-1;}
        else if(seconds>=4){double distance=anchor.distanceTo(p),uncertainty=Math.hypot(anchor.getAccuracy(),p.getAccuracy());double mps=distance/seconds;int estimate=distance>Math.max(12,2*uncertainty)&&mps<=80&&uncertainty/seconds<=2.5?Math.round((float)mps*3.6f):-1;if(estimate>=0||provider.equals(estimateProvider)){estimatedKmh=estimate;estimateProvider=provider;estimatedAt=SystemClock.elapsedRealtime();}speedAnchors.put(provider,new Location(p));}
        boolean available=estimatedKmh>=0&&SystemClock.elapsedRealtime()-estimatedAt<=5000;speedSource=available?"Szacunkowa z kolejnych pozycji GPS (~)":"Radio nie zwraca prędkości · oczekiwanie na dokładny ruch";gauge.setSpeed(available?estimatedKmh:-1,available);
    }
    private boolean hasPreciseLocation(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    private boolean hasLocationPermission(){return hasPreciseLocation()||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    private boolean locationEnabled(){if(locations==null)return false;try{if(Build.VERSION.SDK_INT>=28)return locations.isLocationEnabled();return locations.isProviderEnabled(LocationManager.GPS_PROVIDER)||locations.isProviderEnabled(LocationManager.NETWORK_PROVIDER);}catch(Exception e){return false;}}
    private void appPermissionSettings(){openSystem(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
    private void showVehicleConnection(){Intent factory=VehicleConnectionProbe.carInfo(this);android.app.AlertDialog.Builder dialog=new android.app.AlertDialog.Builder(this).setTitle("CANBUS · Dane pojazdu").setMessage(VehicleConnectionProbe.diagnosis(this)+"\n\nH3LM nie wysyła poleceń do sterowników samochodu. Prędkościomierz nadal korzysta z GPS. Sprawdź fabryczną aplikację CarInfo na postoju.").setPositiveButton("OK",null);if(factory!=null)dialog.setNeutralButton("Otwórz CarInfo",(a,b)->openSystem(factory));dialog.show();}
    private void openSystem(Intent intent){try{startActivity(intent);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Ustawienie niedostępne na tym urządzeniu.",Toast.LENGTH_LONG).show();}}
    private void askLocationPermission(){prefs.edit().putBoolean("asked",true).apply();requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);}
    private void requestGps(){
        if(!hasPreciseLocation()){if(!prefs.getBoolean("asked",false)||shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)){askLocationPermission();return;}new android.app.AlertDialog.Builder(this).setTitle("Dostęp do GPS").setMessage("W ustawieniach aplikacji H3LM włącz Lokalizacja → Zezwalaj podczas używania → Dokładna lokalizacja.").setPositiveButton("Uprawnienia aplikacji",(a,b)->appPermissionSettings()).setNegativeButton("Anuluj",null).show();return;}
        if(!locationEnabled()){openSystem(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));return;}
        startGps();new android.app.AlertDialog.Builder(this).setTitle("Diagnostyka GPS").setMessage(locationDiagnostic()).setPositiveButton("OK",null).setNeutralButton("Ustawienia GPS",(a,b)->openSystem(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))).show();
    }
    private void stopGps(){locationRunning=false;if(locations!=null)try{locations.removeUpdates(this);}catch(Exception ignored){}if(fusedLocation!=null&&fusedCallback!=null)try{fusedLocation.removeLocationUpdates(fusedCallback);}catch(Exception ignored){}fusedCallback=null;locationProviders.clear();}
    @android.annotation.SuppressLint("MissingPermission") private void startGps(){
        stopGps();lastGpsAttempt=SystemClock.elapsedRealtime();if(!active||!hasLocationPermission()||locations==null||!locationEnabled())return;locationRunning=true;
        for(String provider:new String[]{LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER,"fused",LocationManager.PASSIVE_PROVIDER}){
            try{if(!locations.getAllProviders().contains(provider)||!locations.isProviderEnabled(provider))continue;locations.requestLocationUpdates(provider,1000,0,this,Looper.getMainLooper());locationProviders.add(provider);Location saved=locations.getLastKnownLocation(provider);if(saved!=null)onLocationChanged(saved);}catch(SecurityException|IllegalArgumentException|IllegalStateException ignored){}
        }
        fusedState="Usługi Google niedostępne";try{
            if(com.google.android.gms.common.GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this)!=com.google.android.gms.common.ConnectionResult.SUCCESS)return;
            fusedLocation=com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this);
            com.google.android.gms.location.LocationRequest request=new com.google.android.gms.location.LocationRequest.Builder(hasPreciseLocation()?com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY:com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY,1000).setMinUpdateIntervalMillis(1000).build();
            com.google.android.gms.location.LocationCallback cb=new com.google.android.gms.location.LocationCallback(){@Override public void onLocationResult(com.google.android.gms.location.LocationResult result){if(locationRunning&&fusedCallback==this)for(Location l:result.getLocations())onLocationChanged(l);}};
            fusedCallback=cb;fusedState="Łączenie";fusedLocation.requestLocationUpdates(request,cb,Looper.getMainLooper()).addOnSuccessListener(v->{if(fusedCallback==cb)fusedState="Aktywne";}).addOnFailureListener(e->{if(fusedCallback==cb)fusedState="Niedostępne: "+e.getClass().getSimpleName();});
        }catch(RuntimeException|LinkageError e){fusedState="Niedostępne";}
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==10){if(hasLocationPermission())startGps();if(!hasPreciseLocation())Toast.makeText(this,"Prędkość GPS wymaga dokładnej lokalizacji. Sprawdź uprawnienia H3LM.",Toast.LENGTH_LONG).show();}refreshDiagnostics();}
    @Override public void onLocationChanged(Location l){
        if(!locationRunning||!hasLocationPermission()||l==null||!l.hasAccuracy()||!Float.isFinite(l.getAccuracy()))return;long monotonic=SystemClock.elapsedRealtimeNanos();long age=monotonic-l.getElapsedRealtimeNanos();if(l.getElapsedRealtimeNanos()<=0||age<0){long wallAge=System.currentTimeMillis()-l.getTime();if(wallAge<0||wallAge>10000)return;l=new Location(l);l.setElapsedRealtimeNanos(monotonic-wallAge*1000000L);age=wallAge*1000000L;}if(age>10_000_000_000L)return;
        if(freshLocation()&&(l.getElapsedRealtimeNanos()<=lastLocation.getElapsedRealtimeNanos()||l.getAccuracy()>lastLocation.getAccuracy()*2+15&&age<10_000_000_000L&&SystemClock.elapsedRealtimeNanos()-lastLocation.getElapsedRealtimeNanos()<5_000_000_000L))return;
        lastLocation=new Location(l);locationSource=l.getProvider()==null?"Android":l.getProvider();gps.setText("GPS · dokładność "+Math.round(l.getAccuracy())+" m");statusGps.setText(hasPreciseLocation()&&l.getAccuracy()<=50?"GPS ●":"GPS ~");statusGps.setTextColor(hasPreciseLocation()&&l.getAccuracy()<=50?0xff65c879:0xffe0aa40);
        updateVehicleSpeed(l);updateSpeedLimit(l);
        if(mapWanted()&&map!=null&&(google==null||!google.ready())){LatLng p=new LatLng(l.getLatitude(),l.getLongitude());if(gpsMarker==null)gpsMarker=map.addMarker(new MarkerOptions().position(p).title("Moja pozycja").icon(locationIcon()));else gpsMarker.setPosition(p);}if(google!=null)google.rememberLocation(lastLocation);if(follow&&mapWanted()&&SystemClock.elapsedRealtime()-lastMapFollowRefresh>=(prefs.getBoolean("lowPowerUi",true)?1500:700)){lastMapFollowRefresh=SystemClock.elapsedRealtime();center();}
        if(prefs.getBoolean("weather",false)&&lastWeather==0)refreshWeather();if(tripActive&&l.getAccuracy()<=25){if(tripPoint!=null){float distance=tripPoint.distanceTo(l);double seconds=(l.getElapsedRealtimeNanos()-tripPoint.getElapsedRealtimeNanos())/1e9;if(seconds>0&&seconds<=15&&distance>=3&&distance/seconds<=80)tripMetres+=distance;}tripPoint=new Location(l);if(tripStatus!=null&&page.equals("Garaż"))tripStatus.setText(tripText());}
    }
    private Icon locationIcon(){int size=d(28);Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);android.graphics.Canvas c=new android.graphics.Canvas(b);android.graphics.Paint p=new android.graphics.Paint(3);android.graphics.Path arrow=new android.graphics.Path();arrow.moveTo(size*.5f,size*.06f);arrow.lineTo(size*.91f,size*.9f);arrow.lineTo(size*.5f,size*.70f);arrow.lineTo(size*.09f,size*.9f);arrow.close();p.setColor(RED);c.drawPath(arrow,p);p.setColor(WHITE);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(d(1.5f));c.drawPath(arrow,p);return IconFactory.getInstance(this).fromBitmap(b);}
    @Override public void onProviderEnabled(String p){if(active&&!locationRunning)startGps();refreshDiagnostics();}
    @Override public void onProviderDisabled(String p){if(!locationEnabled()){lastLocation=null;speedAnchors.clear();lastDirectAt=0;estimatedKmh=-1;currentRoadLimit=-1;gauge.setSpeed(-1,false);gauge.setLimit(-1,prefs.getBoolean("speedLimitEnabled",false),false,0);statusGps.setText("GPS —");statusGps.setTextColor(MUTED);}refreshDiagnostics();}
    @Override public void onStatusChanged(String p,int s,Bundle e){}
    @Override public void onStart(){super.onStart();started=true;if(google!=null)google.start();syncMapRendering();}
    @Override public void onResume(){super.onResume();active=true;setBrightness();if(google!=null)google.resume();syncMapRendering();handler.post(tick);reconnectSpotify();if(hasLocationPermission())startGps();else if(!prefs.getBoolean("asked",false))askLocationPermission();}
    @Override public void onPause(){active=false;handler.removeCallbacks(tick);if(tripActive)finishTrip();stopGps();if(google!=null)google.pause();syncMapRendering();super.onPause();}
    @Override public void onStop(){started=false;if(google!=null)google.stop();syncMapRendering();super.onStop();}
    @Override public void onDestroy(){stopGps();releaseBluetoothProfiles();spotifyRemote.close();network.shutdownNow();artworkExecutor.shutdownNow();artworkCache.evictAll();if(google!=null)google.destroy();mapView.onDestroy();super.onDestroy();}
    @Override public void onLowMemory(){super.onLowMemory();artworkCache.evictAll();mapView.onLowMemory();}
    @Override public void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("page",page);b.putString("settingsCategory",settingsCategory);mapView.onSaveInstanceState(b);}
    @Override public void onBackPressed(){if(searching()){closeSearch();return;}if(page.equals("System")&&!settingsCategory.isEmpty()){settingsCategory="";show("System");}else if(!page.equals("Start"))show("Start");}
}

