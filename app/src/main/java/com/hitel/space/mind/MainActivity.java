package com.hitel.space.mind;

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

/** Shows the village. The page comes from the Python program running inside this app (Village.kt). */
public final class MainActivity extends Activity implements Gemma.Out {
    private static Gemma gemma;
    private final Handler main = new Handler(Looper.getMainLooper());
    private WebView web;
    private boolean shown;

    /** One Gemma for the whole app, whether the screen or the village asks first. */
    static synchronized Gemma gemma(android.content.Context c) {
        if (gemma == null && c != null) gemma = new Gemma(c);
        return gemma;
    }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        gemma(this);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 2);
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
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return ours(r.getUrl()) ? null : none(); }
            @Override public void onPageFinished(WebView v, String url) { v.requestApplyInsets(); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                // The page was ended to free memory. The village itself runs on in the service, so the page simply opens again.
                Log.w("SpaceWeb", "page ended, crash=" + d.didCrash()); v.destroy(); open(); return true;
            }
        });
        web.setOnApplyWindowInsetsListener((v, insets) -> { inset(insets); return insets; });
        setContentView(web);
        shown = false; show();
    }
    private static boolean ours(android.net.Uri u) { return "127.0.0.1".equals(u.getHost()) && u.getPort() == Village.port || "data".equals(u.getScheme()) || "blob".equals(u.getScheme()); }
    /** Waits for the program to open its door, telling the owner what is going on. */
    private void show() {
        if (shown || isDestroyed()) return;
        if (Village.port > 0) {
            shown = true;
            String home = "http://127.0.0.1:" + Village.port + "/";
            android.webkit.CookieManager.getInstance().setCookie(home, "k=" + Village.token + "; path=/; HttpOnly; SameSite=Strict", ok -> web.loadUrl(home));
            return;
        }
        String said = Village.problem.isEmpty() ? "마을을 여는 중이에요. 처음에는 조금 걸려요" : "멈췄어요. 이 글을 보여 주세요.\n" + Village.problem;
        web.loadDataWithBaseURL(null, "<meta name=viewport content='width=device-width'><body style='margin:0;height:100vh;display:grid;place-content:center;text-align:center;background:#efc85a;color:#2b2350;font:300 16px sans-serif;padding:24px;box-sizing:border-box'><h1 style='font-weight:200;letter-spacing:.3em;font-size:27px'>이어지는 공간</h1><pre style='white-space:pre-wrap;font:inherit;overflow-wrap:anywhere'>" + android.text.Html.escapeHtml(said) + "</pre>", "text/html", "utf-8", null);
        if (Village.problem.isEmpty()) main.postDelayed(this::wait_, 300);
    }
    private void wait_() { if (Village.port > 0 || !Village.problem.isEmpty()) show(); else if (!isDestroyed()) main.postDelayed(this::wait_, 300); }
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
    /** What the page may ask of the app. Calls arrive on a background thread. */
    private final class Bridge {
        @JavascriptInterface public String state() { return gemma.state(); }
        @JavascriptInterface public void download() { main.post(gemma::download); }
        @JavascriptInterface public void stop() { main.post(gemma::stop); }
        @JavascriptInterface public void wake() { main.post(gemma::wake); }
        @JavascriptInterface public void gpu(boolean on) { main.post(() -> gemma.useGpu(on)); }
        /** Starts over with a new village; the old one stays in the app's files. */
        @JavascriptInterface public void fresh() {
            getSharedPreferences("village", MODE_PRIVATE).edit().putBoolean("fresh", true).commit();
            main.post(() -> {
                startActivity(Intent.makeRestartActivityTask(getPackageManager().getLaunchIntentForPackage(getPackageName()).getComponent()));
                android.os.Process.killProcess(android.os.Process.myPid());
            });
        }
        @JavascriptInterface public void pick() {
            main.post(() -> {
                try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 1); }
                catch (ActivityNotFoundException e) { Log.w("SpaceWeb", "no file picker", e); }
            });
        }
        /** Everything Gemma was asked and answered, as one file the owner sends wherever they like. */
        @JavascriptInterface public void share() {
            java.io.File runs = new java.io.File(getFilesDir(), "village/runs"), to = new java.io.File(getCacheDir(), "space-record.zip");
            try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(to))) {
                java.io.File[] all = runs.listFiles();
                java.io.File newest = null;
                if (all != null) for (java.io.File d : all) if (newest == null || d.getName().compareTo(newest.getName()) > 0) newest = d;
                java.io.File[] files = newest == null ? null : newest.listFiles();
                if (files != null) for (java.io.File f : files) if (f.isFile() && !f.getName().endsWith(".pkl")) {
                    z.putNextEntry(new java.util.zip.ZipEntry(f.getName())); java.nio.file.Files.copy(f.toPath(), z); z.closeEntry();
                }
            } catch (IOException e) { Log.w("SpaceWeb", "record", e); return; }
            Intent i = new Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse("content://com.hitel.space.mind.files/record")).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.setClipData(android.content.ClipData.newRawUri("", i.getParcelableExtra(Intent.EXTRA_STREAM)));
            main.post(() -> startActivity(Intent.createChooser(i, "기록 내보내기").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)));
        }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 1 && result == RESULT_OK && data != null && data.getData() != null) gemma.take(data.getData());
    }

    @Override public void state(String json) { web.evaluateJavascript("window.gemmaState&&gemmaState(" + json + ")", null); }

    private void back() { web.evaluateJavascript("!!(window.goBack&&goBack())", closed -> { if (!"true".equals(closed)) moveTaskToBack(true); }); }
    @SuppressLint("GestureBackNavigation") @SuppressWarnings("deprecation") @Override public void onBackPressed() { back(); }

    @Override protected void onStart() { super.onStart(); gemma.listen(this); Village.open(this); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }
    @Override protected void onPause() { web.onPause(); super.onPause(); }
    @Override protected void onDestroy() { gemma.listen(null); web.destroy(); super.onDestroy(); }
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        WindowInsetsController c = getWindow().getInsetsController();
        if (focus && c != null) { c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE); c.hide(WindowInsets.Type.systemBars()); }
    }
}
