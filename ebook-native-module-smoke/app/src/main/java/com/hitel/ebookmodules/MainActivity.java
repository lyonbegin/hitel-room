package com.hitel.ebookmodules;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;

public final class MainActivity extends Activity {
    private static final String TAG = "EBOOK_MODULE_SMOKE";
    private PdfModule pdf;
    private boolean firstRender, loaded, passed;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        pdf = new PdfModule(this);
        setContentView(pdf.view());
        pdf.openAsset("fixture.pdf", new PdfModule.Events() {
            @Override public void loaded(int pages) {
                loaded = pages == 2;
                Log.i(TAG, "PDF_LOAD pages=" + pages);
            }
            @Override public void rendered(int pages) {
                if (!firstRender && loaded && pages == 2) {
                    firstRender = true;
                    Log.i(TAG, "PDF_RENDER pages=" + pages);
                    pdf.goToPage(1);
                }
            }
            @Override public void pageChanged(int page, int count) {
                Log.i(TAG, "PDF_PAGE page=" + page + " count=" + count);
                if (firstRender && loaded && page == 1 && count == 2 && !passed) {
                    passed = true;
                    Log.i(TAG, "PDF_MODULE_SMOKE_PASS");
                }
            }
            @Override public void failed(Throwable error) {
                Log.e(TAG, "PDF_MODULE_SMOKE_FAIL", error);
            }
        });
    }
    @Override public void onDestroy() {
        if (pdf != null) pdf.close();
        super.onDestroy();
    }
}
