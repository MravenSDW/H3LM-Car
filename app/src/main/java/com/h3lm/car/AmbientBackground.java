package com.h3lm.car;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Lightweight, static automotive ambient line; no assets or per-frame allocations. */
final class AmbientBackground extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wave=new Path();private LinearGradient backgroundGradient;
    private final int base,accent;
    private final boolean day;
    AmbientBackground(int base,int accent,boolean day){this.base=base;this.accent=accent;this.day=day;}
    @Override protected void onBoundsChange(Rect b){
        float w=b.width(),h=b.height();backgroundGradient=h>0?new LinearGradient(0,0,0,h,new int[]{base,base,day?0xffd7dbe0:0xff121014},new float[]{0,.68f,1},Shader.TileMode.CLAMP):null;wave.reset();wave.moveTo(0,h*.93f);wave.cubicTo(w*.20f,h*.73f,w*.38f,h*1.02f,w*.58f,h*.94f);wave.cubicTo(w*.78f,h*.87f,w*.83f,h*.73f,w,h*.89f);
    }
    @Override public void draw(Canvas c){
        Rect b=getBounds();float w=b.width(),h=b.height();if(w<=0||h<=0)return;c.save();c.translate(b.left,b.top);
        paint.setStyle(Paint.Style.FILL);paint.setShader(backgroundGradient);c.drawRect(0,0,w,h,paint);paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);int rgb=accent&0xffffff;for(int i=7;i>=1;i--){paint.setStrokeWidth(Math.max(1,h*.003f)*i*3);paint.setColor((day?3:6)<<24|rgb);c.drawPath(wave,paint);}paint.setStrokeWidth(Math.max(1,h*.003f));paint.setColor((day?100:185)<<24|rgb);c.drawPath(wave,paint);c.restore();
    }
    @Override public void setAlpha(int a){}
    @Override public void setColorFilter(ColorFilter f){}
    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
