package com.h3lm.car;
import android.content.Context;
import android.graphics.*;
import android.view.View;

final class CockpitGauge extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int speed=-1;
    CockpitGauge(Context c){super(c);setContentDescription("Prędkościomierz GPS");}
    void setSpeed(int value){speed=value;invalidate();setContentDescription(value<0?"Brak prędkości GPS":value+" kilometrów na godzinę");}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);float w=getWidth(),h=getHeight(),r=Math.min(w*.39f,h*.58f),cx=w/2,cy=h*.61f;
        if(r<=0)return;
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(2,r*.057f));p.setStrokeCap(Paint.Cap.BUTT);
        RectF arc=new RectF(cx-r,cy-r,cx+r,cy+r);
        for(int i=0;i<45;i++){p.setColor(speed>=0&&i<Math.round(Math.min(speed,180)/180f*45)?0xffe50932:0xff30343a);c.drawArc(arc,155+i*5.55f,4.3f,false,p);}
        p.setStyle(Paint.Style.FILL);p.setColor(0xfff4f4f5);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextSize(r*.82f);c.drawText(speed<0?"—":String.valueOf(speed),cx,cy+r*.11f,p);
        p.setTypeface(Typeface.DEFAULT);p.setColor(0xffa0a0aa);p.setTextSize(r*.22f);c.drawText("km/h",cx,cy+r*.39f,p);
    }
}
