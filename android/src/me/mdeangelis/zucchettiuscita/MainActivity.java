package me.mdeangelis.zucchettiuscita;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    static final int NAVY = Color.parseColor("#14213D");
    static final int TEAL = Color.parseColor("#0E7C7B");
    static final int CREAM = Color.parseColor("#FFF3DC");
    static final int AMBER = Color.parseColor("#F2C230");
    static final int INK = Color.parseColor("#1B2340");
    static final int MUTED = Color.parseColor("#5A6274");

    LinearLayout root;
    final Handler handler = new Handler();
    final Runnable ticker = new Runnable() {
        @Override public void run() { render(); handler.postDelayed(this, 30000); }
    };

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.parseColor("#F4F1EA"));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(24), dp(22), dp(36));
        sv.addView(root);
        setContentView(sv);
        if (Store.alerts(this)) requestNotifPermission();
        Alarms.reschedule(this);
        render();
    }

    @Override protected void onResume() { super.onResume(); handler.postDelayed(ticker, 30000); render(); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(ticker); }

    void requestNotifPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7);
    }

    TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    GradientDrawable bg(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radiusDp));
        return g;
    }

    LinearLayout.LayoutParams lp(int topMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(topMargin);
        return p;
    }

    Button bigButton(String label, int color, int textColor) {
        Button b = new Button(this);
        b.setText(label); b.setTextSize(20); b.setTextColor(textColor);
        b.setMinHeight(dp(56));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(bg(color, 14));
        b.setPadding(dp(18), dp(18), dp(18), dp(18));
        b.setAllCaps(false);
        return b;
    }

    String punchLabel(int index, int total) {
        if (index == 0) return "Entrata";
        if (index % 2 == 1) return index == total - 1 && total > 2 ? "Uscita" : "Uscita pausa";
        return "Rientro";
    }

    void render() {
        root.removeAllViews();
        String today = Store.todayKey();
        List<Integer> punches = Store.punches(this, today);
        int target = Store.target(this);
        int now = Alarms.nowMinute();
        Calc.Result r = Calc.compute(punches, target, now);

        TextView title = text("Uscita " + Calc.fmtDur(target), 36, NAVY, true);
        root.addView(title);
        String dayName = new SimpleDateFormat("EEEE d MMMM", Locale.ITALIAN).format(new Date());
        root.addView(text(dayName + " · calcolo personale sulle tue timbrature Zucchetti", 17, MUTED, false), lp(4));

        // Scheda principale
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(bg(NAVY, 24));
        card.setPadding(dp(24), dp(24), dp(24), dp(24));
        String cardLabel, big, sub;
        if (r.empty) {
            cardLabel = "USCITA PER " + Calc.fmtDur(target).toUpperCase(Locale.ITALIAN);
            big = "--:--";
            sub = "Registra l'entrata per iniziare il calcolo.";
        } else if (r.inService) {
            cardLabel = "ESCI ALLE · PER " + Calc.fmtDur(target).toUpperCase(Locale.ITALIAN);
            big = Calc.fmtTime(r.exitMinute);
            int left = r.exitMinute - now;
            while (left < -720) left += 1440;
            String countdown = left > 0 ? "tra " + Calc.fmtDur(left) : "obiettivo già raggiunto da " + Calc.fmtDur(-left);
            sub = countdown + " · lavorate finora " + Calc.fmtDur(r.workedMinutes)
                    + " · mancano " + r.remainingMinutes + " minuti";
        } else {
            cardLabel = "GIORNATA CHIUSA · TOTALE";
            big = Calc.fmtDur(r.closedMinutes);
            sub = r.diffMinutes >= 0
                    ? "+" + Calc.fmtDur(r.diffMinutes) + " oltre l'obiettivo di " + Calc.fmtDur(target)
                    : Calc.fmtDur(-r.diffMinutes) + " sotto l'obiettivo di " + Calc.fmtDur(target);
        }
        card.addView(text(cardLabel, 15, AMBER, true));
        TextView bigT = text(big, 80, CREAM, true);
        card.addView(bigT, lp(2));
        card.addView(text(sub, 18, CREAM, false), lp(4));
        root.addView(card, lp(20));

        // Pulsante principale contestuale
        String action;
        int n = punches.size();
        if (n == 0) action = "Registra entrata";
        else if (n % 2 == 1) action = n == 1 ? "Registra uscita pausa" : "Registra uscita";
        else action = "Registra rientro";
        String nowStr = new SimpleDateFormat("HH:mm", Locale.ITALIAN).format(new Date());
        Button main = bigButton(action + " · " + nowStr, TEAL, Color.WHITE);
        main.setMinHeight(dp(76));
        main.setTextSize(21);
        main.setOnClickListener(v -> {
            List<Integer> p = Store.punches(this, Store.todayKey());
            p.add(Alarms.nowMinute());
            Store.savePunches(this, Store.todayKey(), p);
            Alarms.reschedule(this);
            render();
        });
        root.addView(main, lp(20));
        TextView note = text("Registra solo in questa app: NON timbra su Zucchetti. La timbratura vera va fatta sul portale o al terminale.", 15, MUTED, false);
        note.setGravity(Gravity.CENTER);
        root.addView(note, lp(10));

        Button sync = bigButton("⟳ Aggiorna da Zucchetti", Color.parseColor("#2563EB"), Color.WHITE);
        sync.setTextSize(20);
        sync.setMinHeight(dp(64));
        sync.setOnClickListener(v -> startActivity(new Intent(this, PortalActivity.class)));
        root.addView(sync, lp(16));
        TextView syncNote = text("Apre il portale configurato sotto, legge entrata/pausa/rientro di oggi in sola lettura e compila da solo. Login e Authenticator restano tuoi.", 15, MUTED, false);
        syncNote.setGravity(Gravity.CENTER);
        root.addView(syncNote, lp(8));

        // Timbratura mancante / secondo ingresso entro l'ora configurata
        int deadline = Store.secondEntryBy(this);
        String warn = null;
        if (punches.isEmpty() && now >= 9 * 60 + 30) {
            warn = "⚠ Entrata mancante: nessuna timbratura letta oggi. Aggiorna da Zucchetti o inserisci l'entrata a mano.";
        } else if (punches.size() == 1 && now >= deadline - 90) {
            warn = "⚠ Manca uscita pausa e rientro: il secondo ingresso va fatto entro le "
                    + Calc.fmtTime(deadline) + " per totalizzare le " + Calc.fmtDur(target) + ".";
        } else if (punches.size() == 2) {
            int closedSoFar = punches.get(1) - punches.get(0);
            int exitIfDeadline = deadline + Math.max(0, target - closedSoFar);
            int exitIfNow = now + Math.max(0, target - closedSoFar);
            if (now < deadline - 15) {
                warn = "Sei in pausa. Secondo ingresso entro le " + Calc.fmtTime(deadline)
                        + ": rientrando a quell'ora esci alle " + Calc.fmtTime(exitIfDeadline) + ".";
            } else if (now < deadline) {
                warn = "⏰ Secondo ingresso entro le " + Calc.fmtTime(deadline)
                        + " (tra " + (deadline - now) + " minuti): rientrando ora esci alle "
                        + Calc.fmtTime(exitIfNow) + ".";
            } else {
                warn = "⚠ Rientro mancante: il secondo ingresso andava fatto entro le "
                        + Calc.fmtTime(deadline) + ". Se rientri ora (" + Calc.fmtTime(now)
                        + ") esci alle " + Calc.fmtTime(exitIfNow)
                        + " per totalizzare le " + Calc.fmtDur(target)
                        + ". Timbra il rientro o inseriscilo a mano qui sotto.";
            }
        } else if (punches.size() >= 3 && punches.get(2) > deadline) {
            warn = "Secondo ingresso alle " + Calc.fmtTime(punches.get(2))
                    + ", oltre le " + Calc.fmtTime(deadline) + ": l'uscita slitta a "
                    + Calc.fmtTime(r.exitMinute) + " per totalizzare le " + Calc.fmtDur(target) + ".";
        }
        int firstFrom = Store.firstEntryFrom(this), firstBy = Store.firstEntryBy(this), exitBy = Store.exitBy(this);
        String extra = "";
        if (!punches.isEmpty() && punches.get(0) < firstFrom)
            extra += "Primo ingresso alle " + Calc.fmtTime(punches.get(0)) + ", prima della finestra "
                    + Calc.fmtTime(firstFrom) + "–" + Calc.fmtTime(firstBy) + ". ";
        if (!punches.isEmpty() && punches.get(0) > firstBy)
            extra += "⚠ Primo ingresso alle " + Calc.fmtTime(punches.get(0)) + ", oltre le "
                    + Calc.fmtTime(firstBy) + " (finestra " + Calc.fmtTime(firstFrom) + "–"
                    + Calc.fmtTime(firstBy) + "). ";
        if (punches.isEmpty() && now >= firstFrom && now < firstBy)
            extra += "Finestra primo ingresso aperta: entra entro le " + Calc.fmtTime(firstBy) + ". ";
        if (punches.size() >= 2 && punches.get(1) < 12 * 60 + 30)
            extra += "Uscita pausa alle " + Calc.fmtTime(punches.get(1)) + ", prima delle 12:30. ";
        if (punches.size() >= 3 && punches.get(2) - punches.get(1) < 30)
            extra += "⚠ Pausa di " + (punches.get(2) - punches.get(1))
                    + " minuti: minimo 30 minuti. ";
        if (punches.size() == 2 && now - punches.get(1) < 30)
            extra += "Pausa minima 30 minuti: rientro non prima delle "
                    + Calc.fmtTime(punches.get(1) + 30) + ". ";
        if (r.inService && r.exitMinute > exitBy) {
            int shortfall = r.exitMinute - exitBy;
            extra += "⚠ Uscita calcolata " + Calc.fmtTime(r.exitMinute) + ", oltre il massimo delle "
                    + Calc.fmtTime(exitBy) + ": uscendo alle " + Calc.fmtTime(exitBy)
                    + " ti mancano " + shortfall + " minuti alle " + Calc.fmtDur(target) + ". ";
        }
        if (!extra.isEmpty()) warn = (warn == null ? "" : warn + "\n") + extra.trim();
        if (warn != null) {
            LinearLayout warnCard = new LinearLayout(this);
            warnCard.setOrientation(LinearLayout.VERTICAL);
            warnCard.setBackground(bg(Color.parseColor("#FEF3C7"), 16));
            warnCard.setPadding(dp(18), dp(16), dp(18), dp(16));
            warnCard.addView(text(warn, 17, Color.parseColor("#92400E"), true));
            root.addView(warnCard, lp(16));
        }

        // Simulatore: uscita desiderata -> come fare pausa e rientro per le 8 ore
        if (!punches.isEmpty()) {
            int entry = punches.get(0);
            int desired = Store.desiredExit(this);
            int pauseNeeded = desired - entry - target;
            LinearLayout sim = new LinearLayout(this);
            sim.setOrientation(LinearLayout.VERTICAL);
            sim.setBackground(bg(Color.WHITE, 16));
            sim.setPadding(dp(18), dp(16), dp(18), dp(16));
            sim.addView(text("Simulatore pausa", 20, INK, true));
            sim.addView(text("Entrata " + Calc.fmtTime(entry) + " · vuoi uscire alle "
                    + Calc.fmtTime(desired), 16, MUTED, false));
            String simText;
            if (pauseNeeded < 30) {
                simText = "Troppo presto: con pausa minima di 30 minuti l'uscita più vicina è le "
                        + Calc.fmtTime(entry + target + 30) + ".";
            } else if (desired > Store.exitBy(this)) {
                simText = "Oltre l'uscita massima delle " + Calc.fmtTime(Store.exitBy(this))
                        + ": scegli un orario entro quell'ora.";
            } else {
                int latestReturn = Math.min(Store.secondEntryBy(this), desired - 1);
                int latestBreakOut = latestReturn - pauseNeeded;
                int earliestBreakOut = Math.max(12 * 60 + 30, latestBreakOut);
                if (latestBreakOut < 12 * 60 + 30) {
                    simText = "Non torna: pausa di " + pauseNeeded + " minuti con rientro entro le "
                            + Calc.fmtTime(Store.secondEntryBy(this))
                            + " richiederebbe uscita pausa prima delle 12:30.";
                } else {
                    simText = "Pausa necessaria: " + pauseNeeded + " minuti.\n"
                            + "Uscita pausa tra le " + Calc.fmtTime(earliestBreakOut)
                            + " e le " + Calc.fmtTime(latestBreakOut)
                            + ", rientro " + pauseNeeded + " minuti dopo (entro le "
                            + Calc.fmtTime(latestReturn) + ").\n"
                            + "Esempio: esci alle " + Calc.fmtTime(latestBreakOut)
                            + ", rientri alle " + Calc.fmtTime(latestReturn)
                            + " · oppure esci alle " + Calc.fmtTime(earliestBreakOut)
                            + ", rientri alle " + Calc.fmtTime(earliestBreakOut + pauseNeeded) + ".";
                }
            }
            TextView simTv = text(simText, 16, INK, false);
            simTv.setPadding(0, dp(8), 0, dp(4));
            sim.addView(simTv);
            Button simBtn = new Button(this);
            simBtn.setText("Cambia ora di uscita desiderata"); simBtn.setAllCaps(false);
            simBtn.setTextColor(TEAL); simBtn.setTextSize(16); simBtn.setMinHeight(dp(56));
            simBtn.setBackgroundColor(Color.TRANSPARENT);
            simBtn.setOnClickListener(v -> pickTime(Store.desiredExit(this), m -> {
                Store.setDesiredExit(this, m); render();
            }));
            sim.addView(simBtn);
            root.addView(sim, lp(16));
        }

        // Timbrature di oggi
        root.addView(text("Timbrature di oggi", 23, INK, true), lp(26));
        if (punches.isEmpty()) {
            root.addView(text("Nessuna timbratura registrata oggi.", 17, MUTED, false), lp(8));
        }
        for (int i = 0; i < punches.size(); i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(bg(Color.WHITE, 12));
            row.setPadding(dp(18), dp(14), dp(6), dp(14));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(text(punchLabel(i, punches.size()), 15, MUTED, false));
            texts.addView(text(Calc.fmtTime(punches.get(i)), 30, INK, true));
            row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button edit = new Button(this);
            edit.setText("Modifica"); edit.setAllCaps(false); edit.setTextColor(TEAL);
            edit.setTextSize(16); edit.setMinHeight(dp(56));
            edit.setBackgroundColor(Color.TRANSPARENT);
            edit.setOnClickListener(v -> pickTime(punches.get(idx), minute -> {
                List<Integer> p = Store.punches(this, Store.todayKey());
                if (idx < p.size()) { p.set(idx, minute); Store.savePunches(this, Store.todayKey(), p); }
                Alarms.reschedule(this); render();
            }));
            row.addView(edit);
            Button del = new Button(this);
            del.setText("Elimina"); del.setAllCaps(false); del.setTextColor(Color.parseColor("#B3261E"));
            del.setTextSize(16); del.setMinHeight(dp(56));
            del.setBackgroundColor(Color.TRANSPARENT);
            del.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Eliminare questa timbratura?")
                    .setMessage(punchLabel(idx, punches.size()) + " " + Calc.fmtTime(punches.get(idx)))
                    .setPositiveButton("Elimina", (d, w) -> {
                        List<Integer> p = Store.punches(this, Store.todayKey());
                        if (idx < p.size()) p.remove(idx);
                        Store.savePunches(this, Store.todayKey(), p);
                        Alarms.reschedule(this); render();
                    })
                    .setNegativeButton("Annulla", null).show());
            row.addView(del);
            root.addView(row, lp(10));
        }

        LinearLayout rowBtns = new LinearLayout(this);
        rowBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button add = bigButton("+ Orario a mano", Color.WHITE, TEAL);
        add.setTextSize(17);
        add.setOnClickListener(v -> pickTime(now, minute -> {
            List<Integer> p = Store.punches(this, Store.todayKey());
            p.add(minute);
            Store.savePunches(this, Store.todayKey(), p);
            Alarms.reschedule(this); render();
        }));
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        half.rightMargin = dp(8);
        rowBtns.addView(add, half);
        Button clear = bigButton("Azzera giornata", Color.WHITE, Color.parseColor("#B3261E"));
        clear.setTextSize(17);
        clear.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Azzerare la giornata?")
                .setMessage("Elimino le timbrature di oggi registrate in questa app. Su Zucchetti non cambia nulla.")
                .setPositiveButton("Azzera", (d, w) -> {
                    Store.savePunches(this, Store.todayKey(), new ArrayList<>());
                    Alarms.reschedule(this); render();
                })
                .setNegativeButton("Annulla", null).show());
        rowBtns.addView(clear, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(rowBtns, lp(14));

        // Obiettivo
        LinearLayout objRow = new LinearLayout(this);
        objRow.setOrientation(LinearLayout.HORIZONTAL);
        objRow.setGravity(Gravity.CENTER_VERTICAL);
        objRow.setBackground(bg(Color.WHITE, 12));
        objRow.setPadding(dp(18), dp(16), dp(6), dp(16));
        LinearLayout objTexts = new LinearLayout(this);
        objTexts.setOrientation(LinearLayout.VERTICAL);
        objTexts.addView(text("Obiettivo giornaliero", 15, MUTED, false));
        objTexts.addView(text(Calc.fmtDur(target), 28, INK, true));
        objRow.addView(objTexts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button objBtn = new Button(this);
        objBtn.setText("Cambia"); objBtn.setAllCaps(false); objBtn.setTextColor(TEAL);
        objBtn.setTextSize(16); objBtn.setMinHeight(dp(56));
        objBtn.setBackgroundColor(Color.TRANSPARENT);
        objBtn.setOnClickListener(v -> new TimePickerDialog(this, (view, h, m) -> {
            int t = h * 60 + m;
            if (t < 30 || t > 16 * 60) {
                Toast.makeText(this, "Obiettivo tra 0h30 e 16h00", Toast.LENGTH_SHORT).show();
                return;
            }
            Store.setTarget(this, t);
            Alarms.reschedule(this); render();
        }, target / 60, target % 60, true).show());
        objRow.addView(objBtn);
        root.addView(objRow, lp(18));

        // Avvisi
        LinearLayout swRow = new LinearLayout(this);
        swRow.setOrientation(LinearLayout.HORIZONTAL);
        swRow.setGravity(Gravity.CENTER_VERTICAL);
        swRow.setBackground(bg(Color.WHITE, 12));
        swRow.setPadding(dp(18), dp(16), dp(18), dp(16));
        TextView swText = text("Avvisi 15 minuti prima e all'ora di uscita", 17, INK, false);
        swRow.addView(swText, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(Store.alerts(this));
        sw.setOnCheckedChangeListener((v, on) -> {
            Store.setAlerts(this, on);
            if (on) requestNotifPermission();
            Alarms.reschedule(this);
        });
        swRow.addView(sw);
        root.addView(swRow, lp(10));

        root.addView(text("Portale Zucchetti della tua azienda", 17, INK, true), lp(24));
        EditText saas = new EditText(this);
        saas.setText(Store.saas(this));
        saas.setHint("https://saas.hrzucchetti.it/tuaazienda");
        saas.setTextSize(16);
        saas.setSingleLine(true);
        saas.setBackground(bg(Color.WHITE, 12));
        saas.setPadding(dp(16), dp(16), dp(16), dp(16));
        root.addView(saas, lp(8));
        Button saveSaas = bigButton("Salva portale", Color.WHITE, TEAL);
        saveSaas.setTextSize(17);
        saveSaas.setOnClickListener(v -> {
            String u = saas.getText().toString().trim().replaceAll("/+$", "");
            if (!u.isEmpty() && !u.startsWith("http")) u = "https://" + u;
            if (u.isEmpty()) u = "https://saas.hrzucchetti.it/tuaazienda";
            Store.setSaas(this, u);
            Toast.makeText(this, "Portale salvato: " + u, Toast.LENGTH_SHORT).show();
            render();
        });
        root.addView(saveSaas, lp(10));

        LinearLayout dlRow = new LinearLayout(this);
        dlRow.setOrientation(LinearLayout.HORIZONTAL);
        dlRow.setGravity(Gravity.CENTER_VERTICAL);
        dlRow.setBackground(bg(Color.WHITE, 12));
        dlRow.setPadding(dp(18), dp(16), dp(6), dp(16));
        LinearLayout dlTexts = new LinearLayout(this);
        dlTexts.setOrientation(LinearLayout.VERTICAL);
        dlTexts.addView(text("Secondo ingresso entro le", 15, MUTED, false));
        dlTexts.addView(text(Calc.fmtTime(Store.secondEntryBy(this)), 28, INK, true));
        dlRow.addView(dlTexts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button dlBtn = new Button(this);
        dlBtn.setText("Cambia"); dlBtn.setAllCaps(false); dlBtn.setTextColor(TEAL);
        dlBtn.setTextSize(16); dlBtn.setMinHeight(dp(56));
        dlBtn.setBackgroundColor(Color.TRANSPARENT);
        dlBtn.setOnClickListener(v -> pickTime(Store.secondEntryBy(this), minute -> {
            Store.setSecondEntryBy(this, minute);
            Alarms.reschedule(this); render();
        }));
        dlRow.addView(dlBtn);
        root.addView(dlRow, lp(14));
        root.addView(timeRow("Primo ingresso dalle", Store.firstEntryFrom(this),
                m -> { Store.setFirstEntryFrom(this, m); Alarms.reschedule(this); render(); }), lp(10));
        root.addView(timeRow("Primo ingresso entro le", Store.firstEntryBy(this),
                m -> { Store.setFirstEntryBy(this, m); Alarms.reschedule(this); render(); }), lp(10));
        root.addView(timeRow("Uscita massima entro le", Store.exitBy(this),
                m -> { Store.setExitBy(this, m); Alarms.reschedule(this); render(); }), lp(10));

        Button upd = bigButton("Controlla aggiornamenti · v" + Updates.CURRENT, Color.WHITE, NAVY);
        upd.setTextSize(17);
        upd.setOnClickListener(v -> {
            upd.setText("Controllo aggiornamenti…");
            Updates.check((msg, url, has) -> {
                upd.setText("Controlla aggiornamenti · v" + Updates.CURRENT);
                new AlertDialog.Builder(this)
                        .setTitle(has ? "Aggiornamento disponibile" : "Aggiornamenti")
                        .setMessage(msg)
                        .setPositiveButton(has ? "Scarica" : "OK", (d, w) -> {
                            if (has) {
                                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                                catch (Exception ignored) {}
                            }
                        })
                        .setNegativeButton(has ? "Dopo" : null, null)
                        .show();
            });
        });
        root.addView(upd, lp(14));


        // Statistiche locali: settimana e mese dai giorni registrati in app
        root.addView(text("Statistiche", 23, INK, true), lp(28));
        Stats.Result stats = Stats.compute(Store.allDays(this), target, today);
        root.addView(statCard("Questa settimana", stats.week, target), lp(10));
        root.addView(statCard("Questo mese", stats.month, target), lp(10));
        TextView widgetHint = text("Widget sulla schermata Home: tieni premuto sulla Home, "
                + "tocca Widget e scegli «Uscita 8h Zucchetti»: vedrai ora di uscita e minuti mancanti senza aprire l'app.",
                15, MUTED, false);
        root.addView(widgetHint, lp(14));

        // Storico
        List<String> keys = Store.dayKeys(this);
        List<String> past = new ArrayList<>();
        for (String k : keys) if (!k.equals(today)) past.add(k);
        if (!past.isEmpty()) {
            root.addView(text("Giornate precedenti", 23, INK, true), lp(28));
            int shown = 0;
            for (String k : past) {
                if (shown++ >= 30) break;
                List<Integer> p = Store.punches(this, k);
                Calc.Result hr = Calc.compute(p, target, p.isEmpty() ? 0 : p.get(p.size() - 1));
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < p.size(); i++) {
                    if (i > 0) sb.append(" → ");
                    sb.append(Calc.fmtTime(p.get(i)));
                }
                String total = p.size() % 2 == 0
                        ? "Totale " + Calc.fmtDur(hr.closedMinutes)
                          + " (" + (hr.diffMinutes >= 0 ? "+" : "") + Calc.fmtDur(hr.diffMinutes) + ")"
                        : "Giornata incompleta";
                LinearLayout hrow = new LinearLayout(this);
                hrow.setOrientation(LinearLayout.VERTICAL);
                hrow.setBackground(bg(Color.WHITE, 12));
                hrow.setPadding(dp(18), dp(14), dp(18), dp(14));
                hrow.addView(text(prettyDay(k) + " · " + total, 17, INK, true));
                hrow.addView(text(sb.toString(), 16, MUTED, false), lp(3));
                root.addView(hrow, lp(10));
            }
        }

        TextView disc = text("Calcolo locale sul telefono. La lettura automatica avviene solo nel portale Zucchetti che configuri tu, con il tuo login. Non applica arrotondamenti, "
                + "flessibilità o pausa trattenuta in automatico dall'azienda: fa fede il cartellino Zucchetti.", 15, MUTED, false);
        root.addView(disc, lp(28));
        WidgetProvider.updateAll(this);
    }

    LinearLayout timeRow(String label, int minute, MinuteCallback cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(bg(Color.WHITE, 12));
        row.setPadding(dp(18), dp(16), dp(6), dp(16));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(label, 15, MUTED, false));
        texts.addView(text(Calc.fmtTime(minute), 28, INK, true));
        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button b = new Button(this);
        b.setText("Cambia"); b.setAllCaps(false); b.setTextColor(TEAL);
        b.setTextSize(16); b.setMinHeight(dp(56));
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setOnClickListener(v -> pickTime(minute, cb));
        row.addView(b);
        return row;
    }

    LinearLayout statCard(String label, Stats.Period per, int target) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(bg(Color.WHITE, 16));
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.addView(text(label.toUpperCase(Locale.ITALIAN), 14, TEAL, true));
        if (per.closedDays == 0) {
            card.addView(text(per.registeredDays == 0
                    ? "Nessuna giornata registrata in questo periodo."
                    : "Nessuna giornata chiusa ancora: le statistiche arrivano a giornata completa.",
                    17, MUTED, false), lp(6));
            return card;
        }
        card.addView(text(Calc.fmtDur(per.totalMinutes) + " in " + per.closedDays
                + (per.closedDays == 1 ? " giornata chiusa" : " giornate chiuse"), 24, INK, true), lp(4));
        String diff = per.diffMinutes >= 0
                ? "+" + Calc.fmtDur(per.diffMinutes) + " oltre l'obiettivo"
                : Calc.fmtDur(-per.diffMinutes) + " sotto l'obiettivo";
        card.addView(text("Media " + Calc.fmtDur(per.avgMinutes) + " al giorno · " + diff
                + " (" + Calc.fmtDur(target) + "/giorno)", 16, MUTED, false), lp(3));
        return card;
    }

    String prettyDay(String key) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.ITALIAN).parse(key);
            return new SimpleDateFormat("EEE d MMM yyyy", Locale.ITALIAN).format(d);
        } catch (Exception e) { return key; }
    }

    interface MinuteCallback { void onMinute(int minute); }

    void pickTime(int initial, MinuteCallback cb) {
        new TimePickerDialog(this, (view, h, m) -> cb.onMinute(h * 60 + m),
                initial / 60, initial % 60, true).show();
    }
}
