package com.h3lm.car;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Editable baseline for Octavia III 1.6 TDI. Unknown service records remain unknown. */
final class ServiceSchedule {
    static final String[] NAMES={"Olej silnikowy + filtr","Rozrząd","Filtr powietrza","Filtr paliwa","Filtr kabinowy","Płyn hamulcowy"};
    static final int[] KM={15000,210000,90000,90000,60000,0};
    static final int[] MONTHS={12,0,72,0,24,24};
    final long kmLeft,daysLeft;
    final boolean kmKnown,dateKnown;
    final float progress;
    ServiceSchedule(int current,int last,int intervalKm,LocalDate date,int months,LocalDate today){
        kmKnown=current>=0&&last>=0&&current>=last&&intervalKm>0;
        kmLeft=kmKnown?(long)last+intervalKm-current:0;
        dateKnown=date!=null&&months>0&&!date.isAfter(today);
        daysLeft=dateKnown?ChronoUnit.DAYS.between(today,date.plusMonths(months)):0;
        float kmProgress=kmKnown?(float)(current-last)/intervalKm:0;
        long total=dateKnown?ChronoUnit.DAYS.between(date,date.plusMonths(months)):0;
        float timeProgress=total>0?(float)ChronoUnit.DAYS.between(date,today)/total:0;
        progress=Math.max(0,Math.min(1,Math.max(kmProgress,timeProgress)));
    }
    boolean known(){return kmKnown||dateKnown;}
    boolean overdue(){return kmKnown&&kmLeft<=0||dateKnown&&daysLeft<=0;}
    boolean soon(){return overdue()||kmKnown&&kmLeft<=1500||dateKnown&&daysLeft<=30;}
    String status(){
        if(!known())return "Uzupełnij ostatni serwis";
        if(overdue())return "Termin przypada / minął";
        String s=kmKnown?String.format(Locale.ROOT,"Za %,d km",kmLeft):"";
        if(dateKnown)s+=(kmKnown?" lub ":"Za ")+daysLeft+" dni";
        return s;
    }
}
