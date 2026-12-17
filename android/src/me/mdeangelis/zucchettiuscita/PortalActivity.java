package me.mdeangelis.zucchettiuscita;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Apre il portale Zucchetti configurato in una WebView (login dell'utente,
 * cookie persistenti) e legge in sola lettura le timbrature di oggi dal DOM,
 * inclusi gli iframe same-origin. Non timbra e non modifica nulla.
 */
public class PortalActivity extends Activity {
    WebView web;
    TextView banner;
    final Handler handler = new Handler();
    boolean done = false;
    int tries = 0;

    static final String SCRAPE_JS =
        "(function(){try{var t=document.body?document.body.innerText:'';"
        + "var f=document.querySelectorAll('iframe,frame');"
        + "for(var i=0;i<f.length;i++){try{if(f[i].contentDocument&&f[i].contentDocument.body)"
        + "t+='\\n'+f[i].contentDocument.body.innerText;}catch(e){}}"
        + "Android.onText(t);}catch(e){Android.onText('');}})()";

    final Runnable scrapeLoop = new Runnable() {
        @Override public void run() {
            if (done) return;
            if (web != null) web.evaluateJavascript(SCRAPE_JS, null);
            if (++tries < 60) handler.postDelayed(this, 2000);
            else banner.setText("Timbrature non trovate: accedi e scorri fino a «Visualizzazione timbrature», poi tocca Aggiorna.");
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        banner = new TextView(this);
        banner.setText("Accedi a Zucchetti se richiesto: leggo le timbrature di oggi in sola lettura…");
        banner.setTextSize(16);
        banner.setPadding(36, 28, 36, 28);
        banner.setBackgroundColor(MainActivity.NAVY);
        banner.setTextColor(MainActivity.CREAM);
        root.addView(banner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        web = new WebView(this);
        root.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                String url = req.getUrl().toString();
                if (url.startsWith("http://") || url.startsWith("https://")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Exception ignored) {}
                return true;
            }
            @Override public void onPageFinished(WebView v, String url) {
                CookieManager.getInstance().flush();
                handler.postDelayed(scrapeLoop, 1200);
            }
        });

        String base = Store.saas(this).replaceAll("/+$", "");
        web.loadUrl(base + "/jsp/home.jsp");
    }

    class Bridge {
        @JavascriptInterface public void onText(String text) {
            runOnUiThread(() -> handleText(text == null ? "" : text));
        }
    }

    void handleText(String text) {
        if (done || text.isEmpty()) return;
        List<Integer> punches = parsePunches(text);
        if (punches.isEmpty()) return;
        done = true;
        handler.removeCallbacks(scrapeLoop);
        Store.savePunches(this, Store.todayKey(), punches);
        Alarms.reschedule(this);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < punches.size(); i++) {
            if (i > 0) sb.append(" · ");
            sb.append(Calc.fmtTime(punches.get(i)));
        }
        Toast.makeText(this, "Timbrature lette da Zucchetti: " + sb, Toast.LENGTH_LONG).show();
        finish();
    }

    static List<Integer> parsePunches(String text) {
        Pattern re = Pattern.compile("(?i)(entrata|uscita)\\b[^\\d]{0,40}?(\\d{1,2})[:.](\\d{2})");
        Matcher m = re.matcher(text.replace('\u00a0', ' '));
        List<Integer> out = new ArrayList<>();
        boolean expectEntry = true;
        int last = -1;
        while (m.find() && out.size() < 4) {
            boolean entry = m.group(1).equalsIgnoreCase("entrata");
            int minute = Integer.parseInt(m.group(2)) * 60 + Integer.parseInt(m.group(3));
            if (entry == expectEntry && minute > last) {
                out.add(minute);
                last = minute;
                expectEntry = !expectEntry;
            }
        }
        return out;
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(scrapeLoop);
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
