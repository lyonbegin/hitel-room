package com.hitel.space;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.window.OnBackInvokedDispatcher;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.json.JSONObject;

/** The game itself is a page inside the app. This class shows it, feeds it from the app's own files and hands its questions to Gemma. */
public final class MainActivity extends Activity implements Gemma.Out {
    // A reserved name that never leaves the phone. It must stay the same: saved villages belong to it.
    private static final String HOST = "appassets.androidplatform.net", HOME = "https://" + HOST + "/index.html";
    private static Gemma gemma;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable sleep = () -> gemma.sleep();
    private WebView web;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (gemma == null) gemma = new Gemma(this);
        if (debug()) WebView.setWebContentsDebuggingEnabled(true);
        open();
        if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void open() {
        web = new WebView(this);
        web.setBackgroundColor(Color.TRANSPARENT);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setSupportZoom(false); s.setTextZoom(100);
        web.addJavascriptInterface(new Bridge(), "App");
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage m) { Log.i("SpaceWeb", m.messageLevel() + " " + m.message() + " " + m.lineNumber()); return true; }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return HOST.equals(r.getUrl().getHost()) ? file(r.getUrl().getPath()) : none(); }
            @Override public void onPageFinished(WebView v, String url) { v.requestApplyInsets(); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                // The page was ended to free memory. The village is saved every second or two, so it simply opens again.
                Log.w("SpaceWeb", "page ended, crash=" + d.didCrash()); v.destroy(); open(); return true;
            }
        });
        web.setOnApplyWindowInsetsListener((v, insets) -> { inset(insets); return insets; });
        setContentView(web);
        web.loadUrl(debug() ? HOME + "#test" : HOME);
    }
    private boolean debug() { return (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0; }
    /** Test builds only: lets the emulator run drive the page. */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String js = intent.getStringExtra("js");
        if (debug() && js != null) web.evaluateJavascript(js, null);
    }
    private void inset(WindowInsets insets) {
        int top = Math.round(insets.getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout()).top / getResources().getDisplayMetrics().density);
        web.evaluateJavascript("document.documentElement&&document.documentElement.style.setProperty('--st','" + top + "px')", null);
    }
    private static WebResourceResponse none() { return new WebResourceResponse("text/plain", "utf-8", 404, "None", null, new ByteArrayInputStream(new byte[0])); }
    private WebResourceResponse file(String path) {
        String p = path == null || path.length() < 2 ? "index.html" : path.substring(1);
        String type = p.endsWith(".html") ? "text/html" : p.endsWith(".js") ? "text/javascript" : p.endsWith(".css") ? "text/css" : p.endsWith(".woff2") ? "font/woff2" : "text/plain";
        try { return new WebResourceResponse(type, p.endsWith(".woff2") ? null : "utf-8", getAssets().open(p)); }
        catch (IOException missing) { return none(); }
    }

    /** What the page may ask of the app. Calls arrive on a background thread. */
    private final class Bridge {
        @JavascriptInterface public String state() { return gemma.state(); }
        @JavascriptInterface public void download() { main.post(gemma::download); }
        @JavascriptInterface public void stop() { main.post(gemma::stop); }
        @JavascriptInterface public void wake() { main.post(gemma::wake); }
        @JavascriptInterface public void gpu(boolean on) { main.post(() -> gemma.useGpu(on)); }
        @JavascriptInterface public void ask(int id, String system, String question) { gemma.ask(id, system, question); }
        @JavascriptInterface public void pick() {
            main.post(() -> {
                try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 1); }
                catch (ActivityNotFoundException e) { Log.w("SpaceWeb", "no file picker", e); }
            });
        }
        @JavascriptInterface public void share(String text) {
            // An intent holds well under a megabyte; the newest lines are what matters.
            String t = text.length() > 90000 ? text.substring(0, 6000) + "\n…\n" + text.substring(text.length() - 84000) : text;
            main.post(() -> startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "기록 보내기")));
        }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 1 && result == RESULT_OK && data != null && data.getData() != null) gemma.take(data.getData());
    }

    @Override public void state(String json) { web.evaluateJavascript("window.gemmaState&&gemmaState(" + json + ")", null); }
    @Override public void answer(int id, String text, String error, long ms) {
        web.evaluateJavascript("window.gemma&&gemma(" + id + "," + JSONObject.quote(text) + "," + JSONObject.quote(error) + "," + ms + ")", null);
    }

    private void back() { web.evaluateJavascript("!!(window.goBack&&goBack())", closed -> { if (!"true".equals(closed)) moveTaskToBack(true); }); }
    @SuppressLint("GestureBackNavigation") @SuppressWarnings("deprecation") @Override public void onBackPressed() { back(); }

    @Override protected void onStart() { super.onStart(); main.removeCallbacks(sleep); gemma.listen(this); gemma.start(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }
    @Override protected void onPause() { web.onPause(); super.onPause(); }
    @Override protected void onStop() { super.onStop(); main.postDelayed(sleep, 60_000); }
    @Override protected void onDestroy() { gemma.listen(null); web.destroy(); super.onDestroy(); }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        WindowInsetsController c = getWindow().getInsetsController();
        if (focus && c != null) { c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE); c.hide(WindowInsets.Type.systemBars()); }
    }
}
