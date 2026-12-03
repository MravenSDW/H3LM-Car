package com.h3lm.car;

import android.location.Location;
import org.json.*;
import java.net.URLEncoder;
import java.util.Locale;

/** Advisory OSM limits: only explicit numeric speed limits, never infer a legal limit. */
final class SpeedLimit {
    private static final double R=111320;
    static JSONObject fetch(Location p) throws Exception {
        String q=String.format(Locale.US,"[out:json][timeout:20];way(around:350,%.5f,%.5f)[highway];out tags geom;",p.getLatitude(),p.getLongitude());
        JSONObject result=OnlineData.postForm("https://overpass-api.de/api/interpreter","data="+URLEncoder.encode(q,"UTF-8"));if(result.has("remark")||result.optJSONArray("elements")==null)throw new java.io.IOException("niepełna odpowiedź Overpass");return result;
    }
    static int match(JSONObject data,Location p){
        if(data==null||!p.hasAccuracy()||p.getAccuracy()>25)return -1;
        JSONArray ways=data.optJSONArray("elements");if(ways==null)return -1;
        boolean heading=p.hasBearing()&&p.hasSpeed()&&p.getSpeed()>=2&&(!p.hasBearingAccuracy()||p.getBearingAccuracyDegrees()<=35);double scale=R*Math.cos(Math.toRadians(p.getLatitude())),best=Double.MAX_VALUE;int limit=-1;java.util.ArrayList<double[]> candidates=new java.util.ArrayList<>();
        for(int i=0;i<ways.length();i++){
            JSONObject w=ways.optJSONObject(i);if(w==null)continue;JSONObject tags=w.optJSONObject("tags");JSONArray g=w.optJSONArray("geometry");if(tags==null||g==null)continue;
            String type=tags.optString("highway");if(type.matches("footway|cycleway|path|steps|pedestrian|bridleway|construction|proposed"))continue;
            double score=Double.MAX_VALUE;int candidate=-1;
            for(int j=1;j<g.length();j++){
                JSONObject a=g.optJSONObject(j-1),b=g.optJSONObject(j);if(a==null||b==null)continue;
                double ax=(a.optDouble("lon")-p.getLongitude())*scale,ay=(a.optDouble("lat")-p.getLatitude())*R,bx=(b.optDouble("lon")-p.getLongitude())*scale,by=(b.optDouble("lat")-p.getLatitude())*R;
                double dx=bx-ax,dy=by-ay,len=dx*dx+dy*dy;if(len<1)continue;double t=Math.max(0,Math.min(1,-(ax*dx+ay*dy)/len));double dist=Math.hypot(ax+t*dx,ay+t*dy);if(dist>Math.min(24,p.getAccuracy()+6))continue;
                double bearing=(Math.toDegrees(Math.atan2(dx,dy))+360)%360,angle=heading?Math.abs((bearing-p.getBearing()+540)%360-180):0;boolean forward=angle<=90;double diff=heading?(forward?angle:180-angle):0;if(heading&&diff>35)continue;
                String one=tags.optString("oneway");if(heading&&((one.equals("yes")||one.equals("1"))&&!forward||one.equals("-1")&&forward))continue;
                String directional=forward?"maxspeed:forward":"maxspeed:backward";int v=-1;if(!tags.has("maxspeed:conditional")&&!tags.has("maxspeed:forward:conditional")&&!tags.has("maxspeed:backward:conditional")&&!tags.has("maxspeed:variable")&&!tags.has("maxspeed:lanes")&&!tags.has("maxspeed:lanes:forward")&&!tags.has("maxspeed:lanes:backward")){if(heading)v=parse(tags.optString(directional,tags.optString("maxspeed")));else{int f=parse(tags.optString("maxspeed:forward",tags.optString("maxspeed"))),bLimit=parse(tags.optString("maxspeed:backward",tags.optString("maxspeed")));if(f>0&&f==bLimit)v=f;}}
                double s=dist+diff*.2;if(s<score){score=s;candidate=v;}
            }
            if(score==Double.MAX_VALUE)continue;
            candidates.add(new double[]{score,candidate});if(score<best){best=score;limit=candidate;}
        }
        if(limit<=0)return -1;for(double[] c:candidates)if((int)c[1]!=limit&&c[0]-best<=Math.max(10,p.getAccuracy()))return -1;return limit;
    }
    static int parse(String value){try{String s=value.trim().toLowerCase(Locale.ROOT);boolean mph=s.endsWith(" mph");if(mph)s=s.substring(0,s.length()-4).trim();if(!s.matches("[0-9]{1,3}"))return -1;int n=Integer.parseInt(s);if(mph)n=(int)Math.round(n*1.609344);return n>=5&&n<=160?n:-1;}catch(Exception e){return -1;}}
}
