package com.moaz.azkar;

import java.util.*;

public class Prayer {
    public static final String[] NAMES = {"الفجر","الشروق","الظهر","العصر","المغرب","العشاء"};

    static double dsin(double d){return Math.sin(Math.toRadians(d));}
    static double dcos(double d){return Math.cos(Math.toRadians(d));}
    static double dtan(double d){return Math.tan(Math.toRadians(d));}
    static double arccos(double x){return Math.toDegrees(Math.acos(Math.max(-1,Math.min(1,x))));}
    static double fixAngle(double a){a=a-360*Math.floor(a/360);return a;}
    static double fixHour(double a){a=a-24*Math.floor(a/24);return a;}

    static double julian(int y,int m,int d){
        if(m<=2){y-=1;m+=12;}
        double A=Math.floor(y/100.0), B=2-A+Math.floor(A/4);
        return Math.floor(365.25*(y+4716))+Math.floor(30.6001*(m+1))+d+B-1524.5;
    }
    static double[] sun(double jd){
        double D=jd-2451545.0;
        double g=fixAngle(357.529+0.98560028*D), q=fixAngle(280.459+0.98564736*D);
        double L=fixAngle(q+1.915*dsin(g)+0.020*dsin(2*g));
        double e=23.439-0.00000036*D;
        double RA=Math.toDegrees(Math.atan2(dcos(e)*dsin(L),dcos(L)))/15;
        double eqt=q/15-fixHour(RA);
        double decl=Math.toDegrees(Math.asin(dsin(e)*dsin(L)));
        return new double[]{decl,eqt};
    }

    /** returns hours (local) for [fajr,sunrise,dhuhr,asr,maghrib,isha] */
    public static double[] times(int y,int m,int d,double lat,double lng,double tz){
        double jd=julian(y,m,d)-lng/(15*24.0);
        double[] t={5,6,12,13,18,18};
        for(int it=0;it<3;it++){
            double[] n=new double[6];
            n[0]=angleTime(jd,lat,19.5,t[0]/24,true);
            n[1]=angleTime(jd,lat,0.833,t[1]/24,true);
            n[2]=fixHour(12-sun(jd+t[2]/24)[1]);
            n[3]=asr(jd,lat,t[3]/24);
            n[4]=angleTime(jd,lat,0.833,t[4]/24,false);
            n[5]=angleTime(jd,lat,17.5,t[5]/24,false);
            for(int i=0;i<6;i++) t[i]=n[i]+tz-lng/15;
        }
        t[2]+=1/60.0;
        return t;
    }
    static double angleTime(double jd,double lat,double angle,double time,boolean ccw){
        double[] s=sun(jd+time);
        double noon=fixHour(12-s[1]);
        double v=arccos((-dsin(angle)-dsin(s[0])*dsin(lat))/(dcos(s[0])*dcos(lat)))/15;
        return noon+(ccw?-v:v);
    }
    static double asr(double jd,double lat,double time){
        double decl=sun(jd+time)[0];
        double angle=-Math.toDegrees(Math.atan(1/(1+dtan(Math.abs(lat-decl)))));
        return angleTime(jd,lat,angle,time,false);
    }

    /** epoch millis of the 6 times for a given day */
    public static long[] dayMillis(Calendar day,Data.City c){
        Calendar mid=(Calendar)day.clone(); mid.set(Calendar.HOUR_OF_DAY,12);mid.set(Calendar.MINUTE,0);mid.set(Calendar.SECOND,0);mid.set(Calendar.MILLISECOND,0);
        double tz=TimeZone.getDefault().getOffset(mid.getTimeInMillis())/3600000.0;
        double[] h=times(day.get(Calendar.YEAR),day.get(Calendar.MONTH)+1,day.get(Calendar.DAY_OF_MONTH),c.lat,c.lng,tz);
        long[] out=new long[6];
        Calendar base=(Calendar)day.clone(); base.set(Calendar.HOUR_OF_DAY,0);base.set(Calendar.MINUTE,0);base.set(Calendar.SECOND,0);base.set(Calendar.MILLISECOND,0);
        for(int i=0;i<6;i++){
            long mins=Math.round(h[i]*60);
            Calendar x=(Calendar)base.clone(); x.add(Calendar.MINUTE,(int)mins);
            out[i]=x.getTimeInMillis();
        }
        return out;
    }

    /** next prayer index (0..5) and time (millis) after now */
    public static long[] next(long now,Data.City c){
        Calendar d=Calendar.getInstance(); d.setTimeInMillis(now);
        for(int k=0;k<3;k++){
            long[] t=dayMillis(d,c);
            for(int i=0;i<6;i++) if(t[i]>now) return new long[]{i,t[i]};
            d.add(Calendar.DAY_OF_MONTH,1);
        }
        return new long[]{0,now+3600000};
    }

    static final String AR="٠١٢٣٤٥٦٧٨٩";
    public static String ar(String s){
        StringBuilder b=new StringBuilder();
        for(char ch:s.toCharArray()) b.append(ch>='0'&&ch<='9'?AR.charAt(ch-'0'):ch);
        return b.toString();
    }
    public static String fmt(long ms){
        Calendar c=Calendar.getInstance(); c.setTimeInMillis(ms);
        int h=c.get(Calendar.HOUR_OF_DAY),m=c.get(Calendar.MINUTE);
        String ap=h>=12?"م":"ص"; int hh=h%12; if(hh==0)hh=12;
        return ar(hh+":"+(m<10?"0":"")+m)+" "+ap;
    }
}
