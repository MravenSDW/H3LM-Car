package com.h3lm.car;

import android.content.Context;
import android.graphics.*;
import androidx.appcompat.widget.AppCompatTextView;

/** Vector transport icons, independent of the device's emoji fonts. */
final class MediaGlyph extends AppCompatTextView {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String kind;
    private final int color;
    MediaGlyph(Context c,String k,int tint){super(c);kind=k;color=tint;setGravity(android.view.Gravity.CENTER);setContentDescription(k);}
    @Override protected void onDraw(Canvas canvas){
        float size=Math.min(getWidth(),getHeight())*.43f;
        if(size<=0)return;
        canvas.save();canvas.translate((getWidth()-size)/2,(getHeight()-size)/2);canvas.scale(size/24,size/24);
        p.setColor(color);p.setStyle(Paint.Style.FILL);p.setStrokeWidth(2);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
        if(kind.equals("play")){if(getText().toString().equals("Ⅱ")){canvas.drawRoundRect(5,3,10,21,1,1,p);canvas.drawRoundRect(14,3,19,21,1,1,p);}else triangle(canvas,6,3,20,12,6,21);}
        else if(kind.equals("prev")){canvas.drawRect(3,3,5.5f,21,p);triangle(canvas,21,3,6,12,21,21);}
        else if(kind.equals("next")){canvas.drawRect(18.5f,3,21,21,p);triangle(canvas,3,3,18,12,3,21);}
        else if(kind.equals("queue")){p.setStyle(Paint.Style.STROKE);for(int y=5;y<=19;y+=7)canvas.drawLine(4,y,20,y,p);}
        else if(kind.equals("shuffle")){p.setStyle(Paint.Style.STROKE);line(canvas,3,6,7,6,17,18,21,18);line(canvas,3,18,7,18,17,6,21,6);line(canvas,17,2,21,6,17,10);line(canvas,17,14,21,18,17,22);}
        else if(kind.equals("repeat")){p.setStyle(Paint.Style.STROKE);line(canvas,4,11,4,5,20,5,20,8);line(canvas,16,4,20,8,24,4);line(canvas,20,13,20,19,4,19,4,16);line(canvas,0,20,4,16,8,20);}
        canvas.restore();
    }
    private void triangle(Canvas c,float a,float b,float d,float e,float f,float g){Path path=new Path();path.moveTo(a,b);path.lineTo(d,e);path.lineTo(f,g);path.close();c.drawPath(path,p);}
    private void line(Canvas c,float... pts){Path path=new Path();path.moveTo(pts[0],pts[1]);for(int i=2;i<pts.length;i+=2)path.lineTo(pts[i],pts[i+1]);c.drawPath(path,p);}
}
