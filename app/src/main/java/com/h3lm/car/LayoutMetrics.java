package com.h3lm.car;

/** Shared scale for landscape units, including ultra-wide 480 px displays. */
final class LayoutMetrics {
    private LayoutMetrics(){}
    static float scale(int widthPx,int heightPx,float density){
        float widthDp=widthPx/Math.max(.1f,density),heightDp=heightPx/Math.max(.1f,density);
        return Math.max(.45f,Math.min(1f,Math.min(widthDp/800f,heightDp/480f)));
    }
    static int pixels(float value,float density,float scale){return Math.max(1,Math.round(value*density*scale));}
    static int iconSize(int width,int height,int labelHeight,int cap){
        return Math.max(1,Math.min(cap,Math.min((int)(width*.77f),Math.max(1,height-labelHeight))));
    }
}
