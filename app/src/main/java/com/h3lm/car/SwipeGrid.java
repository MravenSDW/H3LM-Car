package com.h3lm.car;
import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
final class SwipeGrid extends LinearLayout {
    private float x,y;private boolean swiping;private final int slop;private final java.util.function.IntConsumer page;
    SwipeGrid(Context c,java.util.function.IntConsumer page){super(c);setOrientation(VERTICAL);this.page=page;slop=ViewConfiguration.get(c).getScaledTouchSlop();}
    private void begin(MotionEvent e){animate().cancel();setTranslationX(0);setAlpha(1);setScaleX(1);setScaleY(1);setRotationY(0);x=e.getRawX();y=e.getRawY();swiping=false;}
    @Override public boolean onInterceptTouchEvent(MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN)begin(e);else if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&Math.abs(e.getRawX()-x)>slop*2&&Math.abs(e.getRawX()-x)>Math.abs(e.getRawY()-y)*1.4f){swiping=true;return true;}return false;}
    @Override public boolean onTouchEvent(MotionEvent e){switch(e.getActionMasked()){
        case MotionEvent.ACTION_DOWN:begin(e);return true;
        case MotionEvent.ACTION_MOVE:float dx=e.getRawX()-x;if(swiping||Math.abs(dx)>slop*2&&Math.abs(dx)>Math.abs(e.getRawY()-y)*1.4f){swiping=true;float max=getWidth()*.12f;setTranslationX(Math.max(-max,Math.min(max,dx*.32f)));}return true;
        case MotionEvent.ACTION_UP:float delta=e.getRawX()-x;boolean changed=swiping&&Math.abs(delta)>slop*4&&Math.abs(delta)>Math.abs(e.getRawY()-y);swiping=false;setTranslationX(0);if(changed)page.accept(delta<0?1:-1);else performClick();return true;
        case MotionEvent.ACTION_CANCEL:swiping=false;setTranslationX(0);return true;
        default:return true;
    }}
    @Override public boolean performClick(){super.performClick();return true;}
}
