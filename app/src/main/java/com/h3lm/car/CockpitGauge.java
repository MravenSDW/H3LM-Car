package com.h3lm.car;
import android.content.Context;
import android.graphics.*;
import android.view.View;

final class CockpitGauge extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int speed=-1;
    private int limit=-1,tolerance=0,style=0;
    private boolean showLimit,warning;
    private int accent=0xffe50932, foreground=0xfff4f4f5, muted=0xffa0a0aa, track=0xff30343a;
    CockpitGauge(Context c){super(c);setContentDescription("Prędkościomierz GPS");}
    void setSpeed(int value){speed=value;invalidate();setContentDescription(value<0?"Brak prędkości GPS":value+" kilometrów na godzinę");}
    void setLimit(int value,boolean show,boolean warn,int tolerance){this.limit=value;showLimit=show;warning=warn;this.tolerance=tolerance;invalidate();}
    void setGaugeStyle(int value){style=value;invalidate();}
    void palette(int a,int f,int m,int t){accent=a;foreground=f;muted=m;track=t;invalidate();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);float w=getWidth(),h=getHeight(),r=Math.min(w*.39f,h*.58f),cx=w/2,cy=h*.61f;
        if(r<=0)return;
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(2,r*.057f));p.setStrokeCap(Paint.Cap.BUTT);
        RectF arc=new RectF(cx-r,cy-r,cx+r,cy+r);
        if(style==0)for(int i=0;i<45;i++){p.setColor(speed>=0&&i<Math.round(Math.min(speed,180)/180f*45)?accent:track);c.drawArc(arc,155+i*5.55f,4.3f,false,p);}
        if(style==2){p.setColor(track);c.drawLine(cx-r,cy+r*.6f,cx+r,cy+r*.6f,p);p.setColor(accent);if(speed>=0)c.drawLine(cx-r,cy+r*.6f,cx-r+2*r*Math.min(speed,180)/180f,cy+r*.6f,p);}
        p.setStyle(Paint.Style.FILL);p.setColor(warning&&limit>0&&speed>limit+tolerance?0xffed0033:foreground);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextSize(r*.82f);c.drawText(speed<0?"—":String.valueOf(speed),cx,cy+r*.11f,p);
        p.setTypeface(Typeface.DEFAULT);p.setColor(muted);p.setTextSize(r*.22f);c.drawText("km/h",cx,cy+r*.39f,p);
        if(showLimit){float sr=Math.min(w*.1f,h*.22f),x=w-sr-5,y=sr+5;p.setColor(0xffed0033);c.drawCircle(x,y,sr,p);p.setColor(Color.WHITE);c.drawCircle(x,y,sr*.8f,p);p.setColor(Color.BLACK);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(sr*.75f);c.drawText(limit>0?String.valueOf(limit):"—",x,y+sr*.26f,p);}
    }
}
