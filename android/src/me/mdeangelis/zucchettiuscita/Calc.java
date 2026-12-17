package me.mdeangelis.zucchettiuscita;

import java.util.ArrayList;
import java.util.List;

/** Calcolo puro, senza Android: testabile da riga di comando.
 *  Le timbrature sono minuti da mezzanotte, alternate entrata/uscita.
 *  Un orario minore del precedente è inteso del giorno dopo (turno notturno). */
public final class Calc {
    private Calc() {}

    public static final class Result {
        public int closedMinutes;    // somma degli intervalli chiusi
        public int workedMinutes;    // chiusi + intervallo in corso fino a "now"
        public int remainingMinutes; // minuti mancanti all'obiettivo (mai negativo)
        public int exitMinute;       // uscita calcolata, minuti da mezzanotte (può superare 1440)
        public int diffMinutes;      // giornata chiusa: totale - obiettivo
        public boolean inService;    // ultima timbratura = entrata
        public boolean empty;
    }

    public static List<Integer> normalize(List<Integer> punches) {
        List<Integer> out = new ArrayList<>();
        int offset = 0, prev = -1;
        for (int p : punches) {
            int v = p + offset;
            while (v < prev) { offset += 1440; v = p + offset; }
            out.add(v);
            prev = v;
        }
        return out;
    }

    public static Result compute(List<Integer> punches, int targetMinutes, int nowMinute) {
        Result r = new Result();
        List<Integer> n = normalize(punches);
        r.empty = n.isEmpty();
        int closed = 0;
        for (int i = 0; i + 1 < n.size(); i += 2) closed += n.get(i + 1) - n.get(i);
        r.closedMinutes = closed;
        r.inService = n.size() % 2 == 1;
        if (r.inService) {
            int lastIn = n.get(n.size() - 1);
            int now = nowMinute;
            while (now < lastIn) now += 1440;
            r.workedMinutes = closed + Math.max(0, now - lastIn);
            r.remainingMinutes = Math.max(0, targetMinutes - closed - Math.max(0, now - lastIn));
            r.exitMinute = lastIn + Math.max(0, targetMinutes - closed);
            r.diffMinutes = r.workedMinutes - targetMinutes;
        } else {
            r.workedMinutes = closed;
            r.remainingMinutes = Math.max(0, targetMinutes - closed);
            r.exitMinute = n.isEmpty() ? -1 : n.get(n.size() - 1);
            r.diffMinutes = closed - targetMinutes;
        }
        return r;
    }

    public static String fmtTime(int minute) {
        int m = ((minute % 1440) + 1440) % 1440;
        String s = String.format(java.util.Locale.ITALIAN, "%02d:%02d", m / 60, m % 60);
        return minute >= 1440 ? s + " (+1g)" : s;
    }

    public static String fmtDur(int minutes) {
        int a = Math.abs(minutes);
        return (minutes < 0 ? "-" : "") + (a / 60) + "h" + String.format(java.util.Locale.ITALIAN, "%02d", a % 60);
    }
}
