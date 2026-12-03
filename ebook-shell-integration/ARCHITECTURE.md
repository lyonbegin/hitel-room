# Reader system boundaries and integration order
Pinned baseline: Readium Kotlin Toolkit 3.1.0, d84e4f8faca256f3027965b5ec6aa7867f0bee62. This is the open-source integration candidate, not extracted Kyobo or other commercial APK source.

## Preserve the complete existing systems
- Shared foundation: asset retrieval, publication opening, metadata/cover storage, Room BooksDao/BookRepository, preferences, locator/progression and ReaderRepository. Existing DRM authorization is preserved.
- EPUB: EpubNavigatorFactory + EpubReaderFragment + VisualReaderFragment + ReaderViewModel + original outline/search/selection and highlight/annotation storage, TTS navigator/controls. These are features of the reader, not stand-alone modules.
- PDF: PdfNavigatorFactory + PdfiumEngineProvider + PdfReaderFragment + shared visual reader lifecycle. Search/annotation support depends on the actual upstream engine; do not assert feature parity.
- CBZ/Divina: ImageReaderInitData + ImageReaderFragment + ImageNavigatorFragment + shared asset/reading-order pipeline.
- Audiobook: AudioNavigatorFactory + ExoPlayerEngineProvider + MediaReaderInitData + AudioReaderFragment + MediaServiceFacade and existing service.
- ReaderActivity dispatches by ReaderInitData. Do not recreate reader activities, fragment navigation, databases, codecs, selection UI or rendering engines.

## Shell boundary
Existing Bookshelf / ImportActivity / BookshelfViewModel / BookshelfFragment invoke one in-process ReaderHub for importing authorized local or remote publications, observing books, opening the repository, and producing the original ReaderActivityContract intent. The future storefront maps an authorized catalog record to a locally imported book ID. Catalog ranking and ISBN/category metadata must be separate from local book IDs and content rights, as required by the separate Kyobo catalog project. Do not expose unlicensed files or assume a match is a purchase.

## Delivery gates
1. One APK, one persistent library, import four synthetic publications and open all four original readers with engine-specific runtime evidence.
2. Build storefront and bookshelf navigation against the shared shell boundary using verified Kyobo UI reference/screens and permitted catalog data. Do not block this on a single internal feature.
3. Internal feature regressions are separate checks (EPUB selection/highlight/note, TTS, bookmarks, navigation; PDF and audio/comic regression). Record failures explicitly, preserve existing source, and fix actual defects before release. No independent highlight/annotation module.
4. Final release requires integration, UI comparison, persistence, stable repeatability and all required functionality. A successful smoke check alone is not release approval.

## Existing evidence
46531094703 integrated PDF, comic, audio success; 46762006888 EPUB success; 46762029811 search success; 46829769736 TOC/bookmark/comic success; 47055048656 TTS controls success. 47102856263 selection-driven highlight/note failed. New shell integration must not silently convert these failures to passes.
