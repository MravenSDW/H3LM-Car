package com.h3lm.car;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

/** Passive capability detection. No CAN writes, private permissions, root or simulated vehicle readings. */
final class VehicleConnectionProbe {
    private static final String HCN="com.hcn.autocan";
    private static final String FYT="com.syu.ms";

    static boolean installed(Context c,String name){
        try { c.getPackageManager().getApplicationInfo(name,0); return true; }
        catch(PackageManager.NameNotFoundException|SecurityException ex){ return false; }
    }

    static String platform(Context c){
        if(installed(c,HCN))return "HCN / CarInfo";
        if(installed(c,FYT))return "FYT / SYU";
        if(c.getPackageManager().hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE))return "Android Automotive";
        return "Nie rozpoznano platformy CAN";
    }

    static String diagnosis(Context c){
        String family=platform(c);
        String detail=installed(c,HCN)?"CarInfo zainstalowane · "+(carInfo(c)!=null?"można otworzyć":"brak dostępnego ekranu"):"CarInfo niewykryte";return family+" · "+Build.MODEL+" · Android API "+Build.VERSION.SDK_INT+"\n"+detail+"\nOdczyt CAN: brak potwierdzonego publicznego interfejsu danych pojazdu";
    }

    static Intent carInfo(Context c){return installed(c,HCN)?c.getPackageManager().getLaunchIntentForPackage(HCN):null;}
}
