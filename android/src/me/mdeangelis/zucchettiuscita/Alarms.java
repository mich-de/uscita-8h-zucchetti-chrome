package me.mdeangelis.zucchettiuscita;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;
import java.util.List;

/** Notifiche locali: 15 minuti prima dell'uscita calcolata e all'ora di uscita. */
public final class Alarms {
    static final String CH = "uscita";
    private Alarms() {}

    static PendingIntent pending(Context c, int kind, int exitMinute, int extraFlags) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("kind", kind);
        i.putExtra("exit", exitMinute);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | extraFlags;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, 100 + kind, i, flags);
    }

    public static void cancel(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (int k = 0; k < 6; k++) {
            PendingIntent pi = pending(c, k, 0, PendingIntent.FLAG_NO_CREATE);
            if (pi != null) { am.cancel(pi); pi.cancel(); }
        }
    }

    /** Riprogramma dagli orari di oggi; chiamata a ogni cambio e dopo il riavvio. */
    public static void reschedule(Context c) {
        WidgetProvider.updateAll(c);
        cancel(c);
        if (!Store.alerts(c)) return;
        List<Integer> punches = Store.punches(c, Store.todayKey());
        Calc.Result r = Calc.compute(punches, Store.target(c), nowMinute());
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0); start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0); start.set(Calendar.MILLISECOND, 0);
        long dayStart = start.getTimeInMillis();
        long now = System.currentTimeMillis();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        // Primo ingresso mancante entro la finestra (default 08:30–09:30)
        if (punches.isEmpty()) {
            long deadline = dayStart + Store.firstEntryBy(c) * 60000L;
            long[] missWhen = {deadline - 15 * 60000L, deadline};
            for (int k = 4; k < 6; k++) {
                if (missWhen[k - 4] <= now) continue;
                PendingIntent pi = pending(c, k, Store.firstEntryBy(c), 0);
                try {
                    if (Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms())
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, missWhen[k - 4], pi);
                    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, missWhen[k - 4], pi);
                } catch (Exception ignored) {}
            }
        }
        // Timbratura mancante: secondo ingresso entro l'ora configurata (default 15:00)
        if (punches.size() == 2) {
            long deadline = dayStart + Store.secondEntryBy(c) * 60000L;
            long[] missWhen = {deadline - 15 * 60000L, deadline};
            for (int k = 2; k < 4; k++) {
                if (missWhen[k - 2] <= now) continue;
                PendingIntent pi = pending(c, k, Store.secondEntryBy(c), 0);
                try {
                    if (Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms())
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, missWhen[k - 2], pi);
                    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, missWhen[k - 2], pi);
                } catch (Exception ignored) {}
            }
        }
        if (!r.inService || r.exitMinute < 0) return;
        long exitAt = dayStart + r.exitMinute * 60000L;
        long[] when = {exitAt - 15 * 60000L, exitAt};
        for (int k = 0; k < 2; k++) {
            if (when[k] <= now) continue;
            PendingIntent pi = pending(c, k, r.exitMinute, 0);
            try {
                if (Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms())
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when[k], pi);
                else
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when[k], pi);
            } catch (Exception e) {
                try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when[k], pi); }
                catch (Exception ignored) {}
            }
        }
    }

    static int nowMinute() {
        Calendar n = Calendar.getInstance();
        return n.get(Calendar.HOUR_OF_DAY) * 60 + n.get(Calendar.MINUTE);
    }

    public static void notify(Context c, int kind, int exitMinute) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel(CH, "Avvisi uscita", NotificationManager.IMPORTANCE_HIGH));
        String title, text;
        if (kind == 2) {
            title = "Secondo ingresso entro le " + Calc.fmtTime(exitMinute);
            text = "Manca il rientro dalla pausa: entro le " + Calc.fmtTime(exitMinute)
                    + " devi fare il secondo ingresso per totalizzare le 8 ore.";
        } else if (kind == 4) {
            title = "Primo ingresso entro le " + Calc.fmtTime(exitMinute);
            text = "Non risulta ancora l'entrata: la finestra del primo ingresso chiude alle "
                    + Calc.fmtTime(exitMinute) + ".";
        } else if (kind == 5) {
            title = "Entrata mancante";
            text = "Nessun primo ingresso entro le " + Calc.fmtTime(exitMinute)
                    + ": timbra l'entrata o inseriscila a mano nell'app.";
        } else if (kind == 3) {
            title = "Rientro mancante";
            text = "Non risulta il secondo ingresso entro le " + Calc.fmtTime(exitMinute)
                    + ": timbra il rientro o inseriscilo a mano nell'app.";
        } else {
            title = kind == 0 ? "Tra 15 minuti: obiettivo raggiunto" : "Ora di uscire: obiettivo raggiunto";
            text = "Uscita calcolata alle " + Calc.fmtTime(exitMinute)
                    + ". Ricorda di timbrare l'uscita su Zucchetti: questa app non timbra.";
        }
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, 200 + kind, i, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CH) : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi).setAutoCancel(true);
        nm.notify(300 + kind, b.build());
    }
}
