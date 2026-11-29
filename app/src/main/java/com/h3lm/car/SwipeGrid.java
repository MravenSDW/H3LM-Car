package com.h3lm.car;
import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
final class SwipeGrid extends LinearLayout {
    private float x,y;private boolean swiping;private final int slop;private final java.util.function.IntConsumer page;
    SwipeGrid(Context c,java.util.function.IntConsumer page){super(c);setOrientation(VERTICAL);this.page=page;slop=ViewConfiguration.get(c).getScaledTouchSlop();}
    @Override public boolean onInterceptTouchEvent(MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN){x=e.getX();y=e.getY();swiping=false;}else if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&Math.abs(e.getX()-x)>slop*2&&Math.abs(e.getX()-x)>Math.abs(e.getY()-y)*1.4f){swiping=true;return true;}return false;}
    @Override public boolean onTouchEvent(MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN){x=e.getX();y=e.getY();return true;}if(e.getActionMasked()==MotionEvent.ACTION_UP){float dx=e.getX()-x;if(Math.abs(dx)>slop*4&&Math.abs(dx)>Math.abs(e.getY()-y))page.accept(dx<0?1:-1);else performClick();swiping=false;return true;}return true;}
    @Override public boolean performClick(){super.performClick();return true;}
}
