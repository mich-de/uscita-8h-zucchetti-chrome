package me.mdeangelis.zucchettiuscita;

import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** Controllo aggiornamenti sulle release GitHub pubbliche del progetto. */
public final class Updates {
    static final String CURRENT = "2.2.0";
    static final String API =
        "https://api.github.com/repos/mich-de/uscita-8h-zucchetti-chrome/releases/latest";
    static final String RELEASES =
        "https://github.com/mich-de/uscita-8h-zucchetti-chrome/releases";

    public interface Callback { void onResult(String message, String url, boolean hasUpdate); }

    private Updates() {}

    static int[] parse(String v) {
        String[] parts = v.replaceAll("[^0-9.]", "").split("\\.");
        int[] out = new int[3];
        for (int i = 0; i < Math.min(3, parts.length); i++) {
            try { out[i] = Integer.parseInt(parts[i]); } catch (Exception ignored) {}
        }
        return out;
    }

    static boolean newer(String latest, String current) {
        int[] a = parse(latest), b = parse(current);
        for (int i = 0; i < 3; i++) if (a[i] != b[i]) return a[i] > b[i];
        return false;
    }

    public static void check(Callback cb) {
        new Thread(() -> {
            String msg; String url = RELEASES; boolean has = false;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(API).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "Uscita8h-Android");
                int code = conn.getResponseCode();
                if (code == 404) {
                    msg = "Nessuna release pubblicata ancora su GitHub (versione attuale " + CURRENT + ").";
                } else if (code != 200) {
                    msg = "Controllo aggiornamenti non riuscito (HTTP " + code + ").";
                } else {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder(); String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    JSONObject json = new JSONObject(sb.toString());
                    String tag = json.optString("tag_name", "");
                    url = json.optString("html_url", RELEASES);
                    has = newer(tag, CURRENT);
                    msg = has
                        ? "Aggiornamento disponibile: " + tag + " (hai la " + CURRENT + "). Tocca per scaricarlo."
                        : "App aggiornata: versione " + CURRENT + " (ultima release " + tag + ").";
                }
            } catch (Exception e) {
                msg = "Controllo aggiornamenti non riuscito: controlla la connessione.";
            }
            final String m = msg, u = url; final boolean h = has;
            new Handler(Looper.getMainLooper()).post(() -> cb.onResult(m, u, h));
        }).start();
    }
}
