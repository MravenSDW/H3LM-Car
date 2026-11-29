package com.h3lm.car;

import android.location.Location;
import org.json.*;
import java.net.URLEncoder;
import java.util.Locale;

/** Advisory OSM limits: only explicit numeric speed limits, never infer a legal limit. */
final class SpeedLimit {
    private static final double R=111320;
    static JSONObject fetch(Location p) throws Exception {
        String q=String.format(Locale.US,"[out:json][timeout:15];way(around:250,%.5f,%.5f)[highway];out tags geom;",p.getLatitude(),p.getLongitude());
        return OnlineData.get("https://overpass-api.de/api/interpreter?data="+URLEncoder.encode(q,"UTF-8"));
    }
    static int match(JSONObject data,Location p){
        if(data==null||!p.hasAccuracy()||p.getAccuracy()>18||!p.hasBearing()||!p.hasSpeed()||p.getSpeed()<2)return -1;
        JSONArray ways=data.optJSONArray("elements");if(ways==null)return -1;
        double scale=R*Math.cos(Math.toRadians(p.getLatitude())),best=Double.MAX_VALUE,second=Double.MAX_VALUE;int limit=-1,other=-1;long bestWay=-1;
        for(int i=0;i<ways.length();i++){
            JSONObject w=ways.optJSONObject(i);if(w==null)continue;JSONObject tags=w.optJSONObject("tags");JSONArray g=w.optJSONArray("geometry");if(tags==null||g==null)continue;
            String type=tags.optString("highway");if(type.matches("footway|cycleway|path|steps|pedestrian|bridleway|construction|proposed"))continue;
            double score=Double.MAX_VALUE;int candidate=-1;
            for(int j=1;j<g.length();j++){
                JSONObject a=g.optJSONObject(j-1),b=g.optJSONObject(j);if(a==null||b==null)continue;
                double ax=(a.optDouble("lon")-p.getLongitude())*scale,ay=(a.optDouble("lat")-p.getLatitude())*R,bx=(b.optDouble("lon")-p.getLongitude())*scale,by=(b.optDouble("lat")-p.getLatitude())*R;
                double dx=bx-ax,dy=by-ay,len=dx*dx+dy*dy;if(len<1)continue;double t=Math.max(0,Math.min(1,-(ax*dx+ay*dy)/len));double dist=Math.hypot(ax+t*dx,ay+t*dy);if(dist>Math.min(22,p.getAccuracy()+8))continue;
                double bearing=(Math.toDegrees(Math.atan2(dx,dy))+360)%360,angle=Math.abs((bearing-p.getBearing()+540)%360-180);boolean forward=angle<=90;double diff=forward?angle:180-angle;if(diff>35)continue;
                String one=tags.optString("oneway");if((one.equals("yes")||one.equals("1"))&&!forward||one.equals("-1")&&forward)continue;
                String directional=forward?"maxspeed:forward":"maxspeed:backward";int v=-1;if(!tags.has("maxspeed:conditional")&&!tags.has(directional+":conditional"))v=parse(tags.optString(directional,tags.optString("maxspeed")));
                double s=dist+diff*.2;if(s<score){score=s;candidate=v;}
            }
            if(score==Double.MAX_VALUE)continue;
            long id=w.optLong("id");if(score<best){second=best;other=limit;best=score;limit=candidate;bestWay=id;}else if(id!=bestWay&&score<second){second=score;other=candidate;}
        }
        return limit>0&&(other==limit||second-best>Math.max(10,p.getAccuracy()))?limit:-1;
    }
    static int parse(String value){try{String s=value.trim().toLowerCase(Locale.ROOT);boolean mph=s.endsWith(" mph");if(mph)s=s.substring(0,s.length()-4).trim();if(!s.matches("[0-9]{1,3}"))return -1;int n=Integer.parseInt(s);if(mph)n=(int)Math.round(n*1.609344);return n>=5&&n<=160?n:-1;}catch(Exception e){return -1;}}
}
