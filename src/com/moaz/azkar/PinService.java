package com.moaz.azkar;

import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.RemoteViews;
import java.util.*;

public class PinService extends Service {
    static final String CH="pinned"; static final int ID=300;
    Handler h=new Handler(Looper.getMainLooper()); long target=0;
    static final String[] HM={"محرم","صفر","ربيع الأول","ربيع الآخر","جمادى الأولى","جمادى الآخرة","رجب","شعبان","رمضان","شوال","ذو القعدة","ذو الحجة"};

    public static void sync(Context c){
        try{
            if(Notifier.prefs(c).getBoolean("pinOn",true)){
                Intent i=new Intent(c,PinService.class);
                if(Build.VERSION.SDK_INT>=26) c.startForegroundService(i); else c.startService(i);
            } else c.stopService(new Intent(c,PinService.class));
        }catch(Exception e){}
    }

    static String hijri(Context c){
        try{
            android.icu.util.IslamicCalendar ic=new android.icu.util.IslamicCalendar(android.icu.util.ULocale.ENGLISH);
            ic.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
            ic.setTimeInMillis(System.currentTimeMillis()+Notifier.prefs(c).getInt("hijriAdj",0)*86400000L);
            return Prayer.ar(ic.get(Calendar.DAY_OF_MONTH)+" "+HM[ic.get(Calendar.MONTH)]+" "+ic.get(Calendar.YEAR)+" هـ");
        }catch(Throwable t){return "";}
    }

    Notification build(){
        Context c=this;
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel ch=new NotificationChannel(CH,"الإشعار الثابت (العد التنازلي للصلاة)",NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
        long[] n=Prayer.next(System.currentTimeMillis(),Notifier.city(c));
        target=n[1];
        String name=Prayer.NAMES[(int)n[0]];
        String title=name+"  "+Prayer.fmt(target);
        String hj=hijri(c);
        RemoteViews rv=new RemoteViews(getPackageName(),R.layout.notif_pinned);
        rv.setTextViewText(R.id.n_title,"الصلاة القادمة: "+title);
        rv.setTextViewText(R.id.n_hijri,hj);
        long base=SystemClock.elapsedRealtime()+(target-System.currentTimeMillis());
        rv.setChronometerCountDown(R.id.n_count,true);
        rv.setChronometer(R.id.n_count,base,null,true);
        PendingIntent pi=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CH):new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat).setContentTitle("الصلاة القادمة: "+title).setContentText(hj)
         .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setContentIntent(pi)
         .setStyle(new Notification.DecoratedCustomViewStyle()).setCustomContentView(rv).setCustomBigContentView(rv);
        if(Build.VERSION.SDK_INT<26) b.setPriority(Notification.PRIORITY_LOW);
        return b.build();
    }

    Runnable tick=new Runnable(){public void run(){
        if(System.currentTimeMillis()>=target){ ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(ID,build()); }
        else if(System.currentTimeMillis()%3600000<60000) ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(ID,build());
        h.postDelayed(this,20000);
    }};

    @Override public int onStartCommand(Intent i,int f,int id){
        startForeground(ID,build());
        h.removeCallbacks(tick); h.postDelayed(tick,20000);
        return START_STICKY;
    }
    @Override public void onDestroy(){h.removeCallbacksAndMessages(null);super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
