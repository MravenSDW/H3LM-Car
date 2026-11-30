package com.h3lm.car;
import android.content.Context;
import android.graphics.*;
import android.view.View;
final class CockpitGauge extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF arc=new RectF();
    private int speed=-1,limit=-1,tolerance=0,style=0;private float displayed=0;private android.animation.ValueAnimator animation;
    private boolean showLimit,warning,estimated;private int accent=0xffed0033,foreground=0xfff5f5f5,muted=0xffa0a0a5,track=0xff303238;
    CockpitGauge(Context c){super(c);setContentDescription("Prędkościomierz GPS");}
    void setSpeed(int value){setSpeed(value,false);}
    void setSpeed(int value,boolean estimate){if(speed==value&&estimated==estimate)return;estimated=estimate;speed=value;if(animation!=null)animation.cancel();if(value>=0){animation=android.animation.ValueAnimator.ofFloat(displayed,value);animation.setDuration(250);animation.addUpdateListener(a->{displayed=(Float)a.getAnimatedValue();invalidate();});animation.start();}else{displayed=0;invalidate();}setContentDescription(value<0?"Brak prędkości GPS":(estimated?"Szacunkowo ":"")+value+" kilometrów na godzinę");}
    void setLimit(int value,boolean show,boolean warn,int tolerance){if(limit==value&&showLimit==show&&warning==warn&&this.tolerance==tolerance)return;limit=value;showLimit=show;warning=warn;this.tolerance=tolerance;invalidate();}
    void setGaugeStyle(int value){style=value;invalidate();}
    void palette(int a,int f,int m,int t){accent=a;foreground=f;muted=m;track=t;invalidate();}
    @Override protected void onDetachedFromWindow(){if(animation!=null)animation.cancel();displayed=Math.max(0,speed);super.onDetachedFromWindow();}
    @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;float sign=showLimit?Math.min(w*.115f,h*.24f):0,usable=w-(showLimit?sign*2.3f:0),cx=usable*.5f,cy=h*.66f,r=Math.min(usable*.40f,h*.53f);if(r<=0)return;
        arc.set(cx-r,cy-r,cx+r,cy+r);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(2,r*.10f));p.setStrokeCap(Paint.Cap.ROUND);float fraction=speed<0?0:Math.min(1,displayed/180f);
        if(style==0){int segments=24;for(int i=0;i<segments;i++){p.setColor(i<fraction*segments?accent:track);c.drawArc(arc,190+i*6.65f,4.9f,false,p);}}
        else if(style==1){p.setColor(track);c.drawArc(arc,190,153,false,p);if(fraction>0){p.setColor(accent);c.drawArc(arc,190,153*fraction,false,p);}}
        else{p.setColor(track);c.drawLine(cx-r*.85f,h*.92f,cx+r*.85f,h*.92f,p);if(fraction>0){p.setColor(accent);c.drawLine(cx-r*.85f,h*.92f,cx-r*.85f+r*1.7f*fraction,h*.92f,p);}}
        p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));p.setColor(warning&&!estimated&&limit>0&&speed>limit+tolerance?0xffed0033:foreground);p.setTextSize(Math.min(r*.88f,h*.43f));c.drawText(speed<0?"—":String.valueOf(Math.round(displayed)),cx,h*.65f,p);
        p.setTypeface(Typeface.DEFAULT);p.setColor(muted);p.setTextSize(Math.min(r*.23f,h*.14f));c.drawText(estimated?"~ km/h":"km/h",cx,h*.82f,p);
        if(showLimit){float x=w-sign-4,y=h*.43f;p.setColor(0xffed0033);c.drawCircle(x,y,sign,p);p.setColor(Color.WHITE);c.drawCircle(x,y,sign*.79f,p);p.setColor(Color.BLACK);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(sign*.8f);c.drawText(limit>0?String.valueOf(limit):"—",x,y+sign*.28f,p);}
    }
}
