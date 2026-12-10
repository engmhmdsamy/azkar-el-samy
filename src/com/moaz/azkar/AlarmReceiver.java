package com.moaz.azkar;
import android.content.*;
public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i){
        String a=i.getAction();
        if("REMINDER".equals(a)) Notifier.onReminder(c);
        else if("PRAYER".equals(a)) Notifier.onPrayer(c);
    }
}
