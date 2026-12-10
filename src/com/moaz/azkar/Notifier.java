package com.moaz.azkar;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.util.*;

public class Notifier {
    static final String CH_REM="reminders", CH_PRAYER="prayer";

    public static SharedPreferences prefs(Context c){return c.getSharedPreferences("azkar",Context.MODE_PRIVATE);}

    static void channels(Context c){
        if(Build.VERSION.SDK_INT<26) return;
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CH_REM,"تذكير بالأذكار والصلاة على النبي",NotificationManager.IMPORTANCE_DEFAULT));
        nm.createNotificationChannel(new NotificationChannel(CH_PRAYER,"مواقيت الصلاة",NotificationManager.IMPORTANCE_HIGH));
    }

    static void post(Context c,String channel,int id,String title,String text){
        channels(c);
        Intent open=new Intent(c,MainActivity.class);
        PendingIntent pi=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,channel):new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat).setContentTitle(title).setContentText(text)
         .setStyle(new Notification.BigTextStyle().bigText(text)).setContentIntent(pi).setAutoCancel(true);
        if(Build.VERSION.SDK_INT<26) b.setPriority(channel.equals(CH_PRAYER)?Notification.PRIORITY_HIGH:Notification.PRIORITY_DEFAULT).setDefaults(Notification.DEFAULT_ALL);
        ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id,b.build());
    }

    static PendingIntent pending(Context c,String action,int code){
        Intent i=new Intent(c,AlarmReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c,code,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void set(Context c,long at,PendingIntent pi,boolean exact){
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        try{
            if(exact && (Build.VERSION.SDK_INT<31 || am.canScheduleExactAlarms())) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
        }catch(SecurityException e){ am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi); }
    }

    public static Data.City city(Context c){
        int i=prefs(c).getInt("city",0); if(i<0||i>=Data.CITIES.length)i=0; return Data.CITIES[i];
    }

    public static void scheduleAll(Context c){
        SharedPreferences p=prefs(c);
        PinService.sync(c);
        AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        // reminders
        int every=p.getInt("every",30);
        if(every>0){
            long now=System.currentTimeMillis(), step=every*60000L;
            long at=((now/step)+1)*step; // aligned to clock
            set(c,at,pending(c,"REMINDER",1),false);
        } else am.cancel(pending(c,"REMINDER",1));
        // prayer
        if(p.getBoolean("prayerOn",true)){
            long[] n=Prayer.next(System.currentTimeMillis(),city(c));
            // skip sunrise only if user disabled
            set(c,n[1],pending(c,"PRAYER",2),true);
        } else am.cancel(pending(c,"PRAYER",2));
    }

    public static void onReminder(Context c){
        SharedPreferences p=prefs(c);
        boolean quiet=false;
        if(p.getBoolean("quiet",true)){
            int h=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            quiet = h<6;
        }
        if(!quiet){
            int idx=p.getInt("remIdx",0)%Data.REMINDERS.length;
            post(c,CH_REM,100,"ذكّرني ✨",Data.REMINDERS[idx]);
            p.edit().putInt("remIdx",idx+1).apply();
        }
        scheduleAll(c);
    }

    public static void onPrayer(Context c){
        SharedPreferences p=prefs(c);
        long now=System.currentTimeMillis();
        long[] t=Prayer.dayMillis(Calendar.getInstance(),city(c));
        int best=-1; long diff=Long.MAX_VALUE;
        for(int i=0;i<6;i++){ long d=Math.abs(t[i]-now); if(d<diff){diff=d;best=i;} }
        if(best>=0 && diff<10*60000L){
            if(best==1) post(c,CH_PRAYER,200,"الشروق ☀️","طلعت الشمس، وحان وقت صلاة الضحى بعد قليل");
            else post(c,CH_PRAYER,200,"حان الآن موعد صلاة "+Prayer.NAMES[best],"حيّ على الصلاة، حيّ على الفلاح 🕌");
        }
        scheduleAll(c);
    }
}
