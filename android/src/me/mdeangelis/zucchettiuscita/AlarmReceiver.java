package me.mdeangelis.zucchettiuscita;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Alarms.notify(c, i.getIntExtra("kind", 1), i.getIntExtra("exit", 0));
    }
}
