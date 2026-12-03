package com.h3lm.car;

import android.location.Location;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;
import org.maplibre.android.geometry.LatLng;

final class OnlineData {
    private OnlineData() {}
    static JSONObject get(String url) throws Exception {return request(url,null,12000);}
    static JSONObject postForm(String url,String form) throws Exception {return request(url,form,25000);}
    private static JSONObject request(String url,String form,int timeout) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(8000); c.setReadTimeout(timeout);
        c.setRequestProperty("User-Agent","H3LM-Car/0.2 (personal Android launcher)");
        try {
            if(form!=null){c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/x-www-form-urlencoded; charset=UTF-8");byte[] bytes=form.getBytes(java.nio.charset.StandardCharsets.UTF_8);c.setFixedLengthStreamingMode(bytes.length);try(OutputStream out=c.getOutputStream()){out.write(bytes);}}
            int status=c.getResponseCode();if(status!=200) throw new IOException("HTTP "+status);
            try(InputStream in=c.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[8192]; int n;
                while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>5_000_000)throw new IOException("Response too large");}
                return new JSONObject(out.toString("UTF-8"));
            }
        } finally {c.disconnect();}
    }
    static String weather(Location l) throws Exception {
        JSONObject current=get(String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code",l.getLatitude(),l.getLongitude())).getJSONObject("current");
        int code=current.getInt("weather_code");
        String description=code==0?"Bezchmurnie":code<=3?"Zachmurzenie":code<=48?"Mgła":code<=67?"Deszcz":code<=77?"Śnieg":code<=82?"Przelotny deszcz":code<=86?"Śnieg":"Burza";
        return Math.round(current.getDouble("temperature_2m"))+"°C · "+description;
    }
    static final class Route {
        final List<LatLng> points; final double metres, seconds;
        Route(List<LatLng> p,double m,double s){points=p;metres=m;seconds=s;}
    }
    static Route preview(Location start,double lat,double lon) throws Exception {
        String url=String.format(Locale.US,"https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=simplified&geometries=geojson&steps=false",start.getLongitude(),start.getLatitude(),lon,lat);
        JSONObject response=get(url);
        if(!"Ok".equals(response.optString("code")))throw new IOException("No route");
        JSONObject route=response.getJSONArray("routes").getJSONObject(0);
        JSONArray coordinates=route.getJSONObject("geometry").getJSONArray("coordinates");
        List<LatLng> pts=new ArrayList<>();
        for(int i=0;i<coordinates.length();i++){JSONArray xy=coordinates.getJSONArray(i);pts.add(new LatLng(xy.getDouble(1),xy.getDouble(0)));}
        if(pts.size()<2)throw new IOException("Missing geometry");
        return new Route(pts,route.getDouble("distance"),route.getDouble("duration"));
    }
}
