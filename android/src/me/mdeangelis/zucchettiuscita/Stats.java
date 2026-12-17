package me.mdeangelis.zucchettiuscita;

import java.util.List;
import java.util.Map;

/** Statistiche locali pure (niente Android): settimana lun-dom e mese correnti.
 *  Contano solo i giorni registrati in app; totali e media solo sulle giornate
 *  chiuse (numero pari di timbrature, almeno 2). Nessun numero inventato. */
public final class Stats {
    private Stats() {}

    public static final class Period {
        public int registeredDays; // giorni con almeno una timbratura nel periodo
        public int closedDays;     // giornate chiuse (entrata+uscita complete)
        public int totalMinutes;   // somma delle giornate chiuse
        public int avgMinutes;     // media sulle giornate chiuse (0 se nessuna)
        public int diffMinutes;    // totale - obiettivo * giornate chiuse
    }

    public static final class Result {
        public final Period week = new Period();
        public final Period month = new Period();
    }

    public static Result compute(Map<String, List<Integer>> days, int targetMinutes, String refKey) {
        Result r = new Result();
        int refDay = epochDay(refKey);
        int monday = refDay - weekdayMon0(refDay);
        String monthPrefix = refKey.substring(0, 7);
        for (Map.Entry<String, List<Integer>> e : days.entrySet()) {
            List<Integer> p = e.getValue();
            if (p == null || p.isEmpty()) continue;
            int d = epochDay(e.getKey());
            boolean inWeek = d >= monday && d <= monday + 6;
            boolean inMonth = e.getKey().startsWith(monthPrefix);
            if (!inWeek && !inMonth) continue;
            boolean closed = p.size() >= 2 && p.size() % 2 == 0;
            int total = closed ? Calc.compute(p, targetMinutes, p.get(p.size() - 1)).closedMinutes : 0;
            if (inWeek) add(r.week, closed, total);
            if (inMonth) add(r.month, closed, total);
        }
        finish(r.week, targetMinutes);
        finish(r.month, targetMinutes);
        return r;
    }

    private static void add(Period per, boolean closed, int total) {
        per.registeredDays++;
        if (closed) { per.closedDays++; per.totalMinutes += total; }
    }

    private static void finish(Period per, int targetMinutes) {
        per.avgMinutes = per.closedDays == 0 ? 0
                : (int) Math.round((double) per.totalMinutes / per.closedDays);
        per.diffMinutes = per.totalMinutes - targetMinutes * per.closedDays;
    }

    /** Giorni da 1970-01-01 per una chiave yyyy-MM-dd (algoritmo days-from-civil). */
    static int epochDay(String key) {
        int y = Integer.parseInt(key.substring(0, 4));
        int m = Integer.parseInt(key.substring(5, 7));
        int d = Integer.parseInt(key.substring(8, 10));
        y -= m <= 2 ? 1 : 0;
        int era = (y >= 0 ? y : y - 399) / 400;
        int yoe = y - era * 400;
        int doy = (153 * (m + (m > 2 ? -3 : 9)) + 2) / 5 + d - 1;
        int doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097 + doe - 719468;
    }

    /** 0 = lunedì ... 6 = domenica. 1970-01-01 era giovedì (=3). */
    static int weekdayMon0(int epochDay) {
        int w = (epochDay + 3) % 7;
        return w < 0 ? w + 7 : w;
    }
}
