package me.mdeangelis.zucchettiuscita;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Dati solo locali: SharedPreferences, niente rete, niente account. */
public final class Store {
    private static final String PREF = "uscita8h";
    private Store() {}

    static SharedPreferences p(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    public static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ITALIAN).format(new Date());
    }

    static JSONObject days(Context c) {
        try { return new JSONObject(p(c).getString("days", "{}")); }
        catch (Exception e) { return new JSONObject(); }
    }

    public static List<Integer> punches(Context c, String day) {
        List<Integer> out = new ArrayList<>();
        JSONArray a = days(c).optJSONArray(day);
        if (a != null) for (int i = 0; i < a.length(); i++) out.add(a.optInt(i));
        return out;
    }

    public static void savePunches(Context c, String day, List<Integer> punches) {
        try {
            JSONObject d = days(c);
            JSONArray a = new JSONArray();
            for (int v : punches) a.put(v);
            if (a.length() == 0) d.remove(day); else d.put(day, a);
            p(c).edit().putString("days", d.toString()).apply();
        } catch (Exception ignored) {}
    }

    public static List<String> dayKeys(Context c) {
        List<String> out = new ArrayList<>();
        java.util.Iterator<String> it = days(c).keys();
        while (it.hasNext()) out.add(it.next());
        java.util.Collections.sort(out, java.util.Collections.reverseOrder());
        return out;
    }

    public static java.util.Map<String, List<Integer>> allDays(Context c) {
        java.util.Map<String, List<Integer>> out = new java.util.HashMap<>();
        for (String k : dayKeys(c)) out.put(k, punches(c, k));
        return out;
    }

    public static int target(Context c) { return p(c).getInt("target", 480); }
    public static void setTarget(Context c, int minutes) { p(c).edit().putInt("target", minutes).apply(); }
    public static boolean alerts(Context c) { return p(c).getBoolean("alerts", true); }
    public static void setAlerts(Context c, boolean on) { p(c).edit().putBoolean("alerts", on).apply(); }
    public static String saas(Context c) {
        return p(c).getString("saas", "https://saas.hrzucchetti.it/tuaazienda");
    }
    public static void setSaas(Context c, String url) { p(c).edit().putString("saas", url).apply(); }
    /** Entro quest'ora va fatto il secondo ingresso (rientro pausa). Default 15:00. */
    public static int secondEntryBy(Context c) { return p(c).getInt("secondEntryBy", 15 * 60); }
    public static void setSecondEntryBy(Context c, int minute) { p(c).edit().putInt("secondEntryBy", minute).apply(); }
    /** Finestra primo ingresso e uscita massima. Default 08:30–09:30, uscita entro 19:30. */
    public static int firstEntryFrom(Context c) { return p(c).getInt("firstEntryFrom", 8 * 60 + 30); }
    public static void setFirstEntryFrom(Context c, int m) { p(c).edit().putInt("firstEntryFrom", m).apply(); }
    public static int firstEntryBy(Context c) { return p(c).getInt("firstEntryBy", 9 * 60 + 30); }
    public static void setFirstEntryBy(Context c, int m) { p(c).edit().putInt("firstEntryBy", m).apply(); }
    public static int exitBy(Context c) { return p(c).getInt("exitBy", 19 * 60 + 30); }
    public static void setExitBy(Context c, int m) { p(c).edit().putInt("exitBy", m).apply(); }
    /** Ora di uscita desiderata per il simulatore pausa. Default 18:00. */
    public static int desiredExit(Context c) { return p(c).getInt("desiredExit", 18 * 60); }
    public static void setDesiredExit(Context c, int m) { p(c).edit().putInt("desiredExit", m).apply(); }
}
