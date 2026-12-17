package me.mdeangelis.zucchettiuscita;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;
import java.util.List;

/** Widget schermata Home: ora di uscita, stato e minuti mancanti.
 *  Si aggiorna a ogni cambio timbrature/obiettivo (via Alarms.reschedule e
 *  render dell'app) e periodicamente ogni 30 minuti (updatePeriodMillis). */
public class WidgetProvider extends AppWidgetProvider {

    @Override public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) mgr.updateAppWidget(id, build(c));
    }

    public static void updateAll(Context c) {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(c);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(c, WidgetProvider.class));
            if (ids.length == 0) return;
            RemoteViews v = build(c);
            for (int id : ids) mgr.updateAppWidget(id, v);
        } catch (Exception ignored) {}
    }

    static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_uscita);
        List<Integer> punches = Store.punches(c, Store.todayKey());
        int target = Store.target(c);
        int now = Alarms.nowMinute();
        Calc.Result r = Calc.compute(punches, target, now);
        String big, status, detail;
        if (r.empty) {
            big = "--:--";
            status = "Giornata non iniziata";
            detail = "Tocca per registrare l'entrata";
        } else if (r.inService) {
            big = Calc.fmtTime(r.exitMinute);
            status = "In servizio · esci alle";
            detail = r.remainingMinutes > 0
                    ? "Mancano " + Calc.fmtDur(r.remainingMinutes) + " · lavorate " + Calc.fmtDur(r.workedMinutes)
                    : "Obiettivo raggiunto · lavorate " + Calc.fmtDur(r.workedMinutes);
        } else if (punches.size() == 2) {
            int projected = now + r.remainingMinutes;
            big = Calc.fmtTime(projected);
            status = "In pausa · se rientri ora esci alle";
            detail = "Mancano " + Calc.fmtDur(r.remainingMinutes) + " · lavorate " + Calc.fmtDur(r.closedMinutes);
        } else {
            big = Calc.fmtDur(r.closedMinutes);
            status = "Giornata chiusa · totale";
            detail = r.diffMinutes >= 0
                    ? "+" + Calc.fmtDur(r.diffMinutes) + " oltre l'obiettivo " + Calc.fmtDur(target)
                    : Calc.fmtDur(-r.diffMinutes) + " sotto l'obiettivo " + Calc.fmtDur(target);
        }
        v.setTextViewText(R.id.widget_title, "USCITA " + Calc.fmtDur(target).toUpperCase(java.util.Locale.ITALIAN));
        v.setTextViewText(R.id.widget_exit, big);
        v.setTextViewText(R.id.widget_status, status);
        v.setTextViewText(R.id.widget_detail, detail);
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        v.setOnClickPendingIntent(R.id.widget_root,
                PendingIntent.getActivity(c, 400, i, flags));
        return v;
    }
}
