package fr.calorietracker.app;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONArray;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private WebView webView;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(android.graphics.Color.rgb(16, 21, 16));
        getWindow().setNavigationBarColor(android.graphics.Color.rgb(16, 21, 16));
        webView = new WebView(this);
        webView.setBackgroundColor(android.graphics.Color.rgb(16, 21, 16));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setDefaultTextEncodingName("UTF-8");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new WidgetBridge(this), "AndroidBridge");
        setContentView(webView);
        if (state == null) webView.loadUrl("file:///android_asset/index.html");
        else webView.restoreState(state);
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (webView != null) webView.saveState(out);
    }
    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
    public static class WidgetBridge {
        private final Context context;
        WidgetBridge(Context c) { context = c.getApplicationContext(); }
        @JavascriptInterface public void updateToday(String entriesJson, int goal) {
            try {
                JSONArray entries = new JSONArray(entriesJson);
                String date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                SharedPreferences prefs = context.getSharedPreferences("calorie_tracker_native", Context.MODE_PRIVATE);
                prefs.edit().putString("day_" + date, entries.toString())
                    .putInt("goal", Math.max(500, Math.min(15000, goal))).apply();
                AppWidgetManager manager = AppWidgetManager.getInstance(context);
                int[] ids = manager.getAppWidgetIds(new ComponentName(context, CaloriesWidgetProvider.class));
                CaloriesWidgetProvider.updateAll(context, manager, ids);
            } catch (Exception ignored) { }
        }
    }
}