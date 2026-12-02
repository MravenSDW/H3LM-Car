package com.h3lm.car;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Live, soft color wash; original album artwork remains untouched. */
final class AlbumAmbient extends Drawable {
    private final RadialGradient[] gradients;private final Path clip=new Path();private final RectF area=new RectF();private final int[] colors;private final int base;private final boolean compact,day;private int opacity=255;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
    AlbumAmbient(int[] colors,int base,boolean compact,boolean day){this.colors=colors.clone();this.base=base;this.compact=compact;this.day=day;this.gradients=new RadialGradient[colors.length];float[] xs={.32f,.50f,.68f};for(int i=0;i<colors.length;i++){float[] hsv=new float[3];Color.colorToHSV(colors[i],hsv);hsv[1]=Math.min(.90f,hsv[1]*1.08f);hsv[2]=Math.max(.35f,hsv[2]);int color=Color.HSVToColor(day?38:compact?85:63,hsv);gradients[i]=new RadialGradient(xs[i],i==1?.52f:.48f,.32f,new int[]{color,(color&0xffffff)|0x14000000,Color.TRANSPARENT},new float[]{0,.52f,1},Shader.TileMode.CLAMP);}}
    static int[] colors(Bitmap b){Bitmap sample=Bitmap.createScaledBitmap(b,24,24,true);float[] hsv=new float[3];int[] best={0xff606060,0xff505050,0xff303030};float[] score={-1,-1,-1};for(int y=0;y<24;y++)for(int x=0;x<24;x++){int c=sample.getPixel(x,y);Color.colorToHSV(c,hsv);int slot=Math.min(2,x/8);float s=hsv[1]*.75f+hsv[2]*.25f;if(s>score[slot]){score[slot]=s;best[slot]=c;}}if(sample!=b)sample.recycle();return best;}
    @Override public void draw(Canvas c){Rect bounds=getBounds();float w=bounds.width(),h=bounds.height();if(w<=0||h<=0)return;int save=c.save();c.translate(bounds.left,bounds.top);area.set(0,0,w,h);if(compact){clip.reset();float radius=Math.min(w,h)*.045f;clip.addRoundRect(area,radius,radius,Path.Direction.CW);c.clipPath(clip);}paint.setShader(null);paint.setColor(base);paint.setAlpha(opacity);c.drawRect(area,paint);c.scale(w,h);for(RadialGradient gradient:gradients){paint.setAlpha(opacity);paint.setShader(gradient);c.drawRect(0,0,1,1,paint);}paint.setShader(null);c.restoreToCount(save);}
    @Override public void setAlpha(int alpha){opacity=alpha;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
