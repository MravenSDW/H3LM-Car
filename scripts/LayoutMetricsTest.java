package com.h3lm.car;

/** Executable geometry checks, not screenshots or device UI instrumentation. */
public final class LayoutMetricsTest {
    public static void main(String[] args){
        int[][] sizes={{800,480},{1024,600},{1280,720},{1280,480},{1920,720},{1920,1080},{1920,480}};
        for(int[] size:sizes)for(float density:new float[]{1f,1.5f,2f}){
            int w=size[0],h=size[1];float scale=LayoutMetrics.scale(w,h,density);
            if(!(scale>0&&scale<=1))throw new AssertionError("invalid scale");
            int header=LayoutMetrics.pixels(38,density,scale),margin=LayoutMetrics.pixels(12,density,scale);
            int rail=Math.max(LayoutMetrics.pixels(48,density,scale),Math.min(LayoutMetrics.pixels(92,density,scale),Math.round(w*.075f)));
            int col=(w-rail-4*margin)/6,row=(h-header-LayoutMetrics.pixels(120,density,scale))/2;
            int caption=LayoutMetrics.pixels(51,density,scale),icon=LayoutMetrics.iconSize(col,row,caption,LayoutMetrics.pixels(140,density,scale));
            if(col<=0||row<=0||icon<1||icon>col||icon+caption>row)throw new AssertionError(w+"x"+h+" density "+density);
            System.out.printf("%dx%d density %.1f: scale %.2f, icon %dpx, row %dpx%n",w,h,density,scale,icon,row);
        }
    }
}
