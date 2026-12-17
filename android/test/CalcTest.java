import me.mdeangelis.zucchettiuscita.Calc;
import me.mdeangelis.zucchettiuscita.Stats;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.util.Collections;

public class CalcTest {
    static int checks = 0;
    static void eq(String name, int got, int want) {
        checks++;
        if (got != want) throw new AssertionError(name + ": atteso " + want + ", ottenuto " + got);
        System.out.println("OK " + name + " = " + got);
    }
    static void eqS(String name, String got, String want) {
        checks++;
        if (!want.equals(got)) throw new AssertionError(name + ": atteso " + want + ", ottenuto " + got);
        System.out.println("OK " + name + " = " + got);
    }

    public static void main(String[] args) {
        // Caso obbligatorio: 09:03, 13:59, 14:59 -> chiuse 4h56, uscita 18:03
        Calc.Result r = Calc.compute(Arrays.asList(543, 839, 899), 480, 899);
        eq("caso Michele chiuse", r.closedMinutes, 296);
        eq("caso Michele uscita minuti", r.exitMinute, 1083);
        eqS("caso Michele uscita", Calc.fmtTime(r.exitMinute), "18:03");
        eq("caso Michele mancanti", r.remainingMinutes, 184);

        // Pause multiple: 08:00-10:00, 10:15-13:00, rientro 13:30
        r = Calc.compute(Arrays.asList(480, 600, 615, 780, 810), 480, 810);
        eq("pause multiple chiuse", r.closedMinutes, 285);
        eqS("pause multiple uscita", Calc.fmtTime(r.exitMinute), "16:45");

        // Obiettivo diverso 7h30 sul caso Michele
        r = Calc.compute(Arrays.asList(543, 839, 899), 450, 899);
        eqS("obiettivo 7h30 uscita", Calc.fmtTime(r.exitMinute), "17:33");

        // Giornata chiusa sotto obiettivo: 09:00-13:00, 14:00-17:00 = 7h
        r = Calc.compute(Arrays.asList(540, 780, 840, 1020), 480, 1020);
        eq("chiusa sotto totale", r.closedMinutes, 420);
        eq("chiusa sotto diff", r.diffMinutes, -60);

        // Giornata chiusa sopra obiettivo: 09:00-18:00 = 9h
        r = Calc.compute(Arrays.asList(540, 1080), 480, 1080);
        eq("chiusa sopra totale", r.closedMinutes, 540);
        eq("chiusa sopra diff", r.diffMinutes, 60);

        // Solo entrata 09:00 -> uscita 17:00
        r = Calc.compute(Collections.singletonList(540), 480, 540);
        eqS("solo entrata uscita", Calc.fmtTime(r.exitMinute), "17:00");

        // Vuota
        r = Calc.compute(Collections.<Integer>emptyList(), 480, 540);
        eq("vuota chiuse", r.closedMinutes, 0);

        // Notturno: entrata 22:00, uscita pausa 02:00, rientro 02:30 -> chiuse 4h, uscita 06:30 (+1g)
        r = Calc.compute(Arrays.asList(1320, 120, 150), 480, 150);
        eq("notturno chiuse", r.closedMinutes, 240);
        eqS("notturno uscita", Calc.fmtTime(r.exitMinute), "06:30 (+1g)");

        // Lavorate finora in corso: caso Michele alle 16:59 -> 4h56 + 2h = 6h56, mancano 64
        r = Calc.compute(Arrays.asList(543, 839, 899), 480, 1019);
        eq("in corso lavorate", r.workedMinutes, 416);
        eq("in corso mancanti", r.remainingMinutes, 64);

        // Statistiche: riferimento martedi 2026-12-15, settimana lun 14 - dom 20
        Map<String, List<Integer>> days = new HashMap<>();
        days.put("2026-12-13", Arrays.asList(540, 1020));            // domenica prec.: 8h, solo mese
        days.put("2026-12-14", Arrays.asList(543, 839, 899, 1083));  // caso Michele chiuso: 8h
        days.put("2026-12-15", Arrays.asList(540));                  // oggi incompleta
        days.put("2026-12-16", Arrays.asList(540, 960));             // 7h
        days.put("2026-11-30", Arrays.asList(540, 1020));            // mese precedente: fuori
        Stats.Result st = Stats.compute(days, 480, "2026-12-15");
        eq("stats settimana registrate", st.week.registeredDays, 3);
        eq("stats settimana chiuse", st.week.closedDays, 2);
        eq("stats settimana totale", st.week.totalMinutes, 900);
        eq("stats settimana media", st.week.avgMinutes, 450);
        eq("stats settimana diff", st.week.diffMinutes, -60);
        eq("stats mese registrate", st.month.registeredDays, 4);
        eq("stats mese chiuse", st.month.closedDays, 3);
        eq("stats mese totale", st.month.totalMinutes, 1380);
        eq("stats mese media", st.month.avgMinutes, 460);
        eq("stats mese diff", st.month.diffMinutes, -60);
        st = Stats.compute(new HashMap<String, List<Integer>>(), 480, "2026-12-15");
        eq("stats vuote settimana chiuse", st.week.closedDays, 0);
        eq("stats vuote mese totale", st.month.totalMinutes, 0);

        System.out.println("TUTTI I TEST PASSATI (" + checks + " verifiche)");
    }
}
