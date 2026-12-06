package com.hitel.education.ui;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public final class MainActivity extends Activity {
    private WebView view;
    @Override public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        view = new WebView(this);
        view.setBackgroundColor(0xfff7f8fa);
        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        view.setWebChromeClient(new WebChromeClient());
        view.setWebViewClient(new WebViewClient());
        setContentView(view);
        view.loadUrl("file:///android_asset/index.html");
    }
    @Override public void onBackPressed() {
        view.evaluateJavascript("window.routeBack && window.routeBack()", null);
    }
    @Override public void onDestroy() {
        view.destroy();
        super.onDestroy();
    }
}
