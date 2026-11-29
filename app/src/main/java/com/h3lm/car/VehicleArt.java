package com.h3lm.car;

import android.content.Context;
import android.graphics.*;
import androidx.appcompat.widget.AppCompatImageView;

/** The registration is drawn at runtime, not embedded in the shared asset. */
final class VehicleArt extends AppCompatImageView {
    private final Paint platePaint=new Paint(Paint.ANTI_ALIAS_FLAG);private final String plate;
    VehicleArt(Context context,String plate){super(context);this.plate=plate;setImageResource(R.drawable.octavia_light);setScaleType(ScaleType.FIT_CENTER);setContentDescription("Wizualizacja niebieskiej Škody Octavii");platePaint.setColor(0xff141414);platePaint.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));platePaint.setTextAlign(Paint.Align.CENTER);}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(plate==null||plate.isEmpty())return;float s=Math.min(getWidth()/1774f,getHeight()/887f);float left=(getWidth()-1774*s)/2,top=(getHeight()-887*s)/2;float cx=left+312*s,cy=top+611*s;canvas.save();canvas.translate(cx,cy);canvas.rotate(2.2f);platePaint.setTextSize(40*s);float available=195*s;float measured=platePaint.measureText(plate);if(measured>available)platePaint.setTextSize(40*s*available/measured);Paint.FontMetrics fm=platePaint.getFontMetrics();canvas.drawText(plate,0,-(fm.ascent+fm.descent)/2,platePaint);canvas.restore();}
}
