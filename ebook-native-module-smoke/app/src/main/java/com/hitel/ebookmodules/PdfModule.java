package com.hitel.ebookmodules;

import android.content.Context;
import android.view.View;
import com.github.barteksc.pdfviewer.PDFView;

public final class PdfModule {
    public interface Events {
        void loaded(int pages);
        void rendered(int pages);
        void pageChanged(int zeroBasedPage, int pageCount);
        void failed(Throwable error);
    }
    private final PDFView viewer;
    public PdfModule(Context context) {
        viewer = new PDFView(context, null);
    }
    public View view() { return viewer; }
    public void openAsset(String asset, Events events) {
        viewer.fromAsset(asset)
            .enableSwipe(true)
            .enableDoubletap(true)
            .enableAnnotationRendering(true)
            .onLoad(events::loaded)
            .onRender(events::rendered)
            .onPageChange(events::pageChanged)
            .onError(events::failed)
            .onPageError((page, error) -> events.failed(error))
            .load();
    }
    public void goToPage(int page) { viewer.jumpTo(page, false); }
    public int currentPage() { return viewer.getCurrentPage(); }
    public void close() { viewer.recycle(); }
}
