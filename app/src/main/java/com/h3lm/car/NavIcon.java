package com.h3lm.car;
import android.content.Context;
import android.graphics.*;
import android.view.View;

final class NavIcon extends View{
    final String name;boolean selected;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    int accent=0xffe50932, foreground=0xffe9ebee;
    void palette(int a,int f){accent=a;foreground=f;invalidate();}
    NavIcon(Context c,String n){super(c);name=n;setContentDescription(n);setFocusable(true);}
    void select(boolean s){selected=s;invalidate();}
    private void line(Canvas c,float... a){Path path=new Path();path.moveTo(a[0],a[1]);for(int i=2;i<a.length;i+=2)path.lineTo(a[i],a[i+1]);c.drawPath(path,p);}
    @Override protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight();if(selected){RectF tile=new RectF(w*.10f,h*.10f,w*.90f,h*.90f);p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(tile.left,tile.top,tile.right,tile.bottom,new int[]{(accent&0xffffff)|0x50000000,(accent&0xffffff)|0x15000000},null,Shader.TileMode.CLAMP));c.drawRoundRect(tile,w*.15f,w*.15f,p);p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setColor((accent&0xffffff)|0xb0000000);c.drawRoundRect(tile,w*.15f,w*.15f,p);}
        float s=Math.min(w*.53f,h*.56f)/24f;c.save();c.translate(w/2-12*s,h/2-12*s);c.scale(s,s);
        p.setColor(foreground);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.65f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
        switch(name){
            case "Start":line(c,2,11,12,3,22,11);line(c,5,10,5,21,10,21,10,15,14,15,14,21,19,21,19,10);break;
            case "Mapa":line(c,12,3,21,21,12,16,3,21,12,3);break;
            case "Muzyka":line(c,9,18,9,6,21,3,21,15);line(c,9,10,21,7);c.drawOval(3,16,9,21,p);c.drawOval(15,13,21,18,p);break;
            case "Aplikacje":for(int x=3;x<=14;x+=11)for(int y=3;y<=14;y+=11)c.drawRoundRect(x,y,x+7,y+7,1,1,p);break;
            case "Garaż":line(c,3,12,6,6,18,6,21,12,21,19,18,19,18,16,6,16,6,19,3,19,3,12,21,12);line(c,6,14,8,14);line(c,16,14,18,14);break;
            case "Wygląd":c.drawRoundRect(3,4,21,20,2,2,p);c.drawCircle(8,9,1.8f,p);line(c,4,18,10,12,14,16,18,11,21,15);break;
            case "Dashboard":c.drawArc(3,3,21,21,155,230,false,p);line(c,12,12,17,7);c.drawCircle(12,12,1,p);line(c,4,19,20,19);break;
            case "Warstwy":line(c,12,3,22,8,12,13,2,8,12,3);line(c,2,12,12,17,22,12);line(c,2,16,12,21,22,16);break;
            default:c.drawCircle(12,12,4,p);for(int i=0;i<8;i++){c.save();c.rotate(i*45,12,12);line(c,10,3,10,1,14,1,14,3);line(c,10,3,7,4);c.restore();}c.drawCircle(12,12,9,p);break;
        }c.restore();
    }
}
