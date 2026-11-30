from pathlib import Path
import shutil, sys
root=Path(sys.argv[1])
src=root/"test-app/src/main/java/org/readium/r2/testapp"
def change(path, pairs):
    text=path.read_text()
    for old,new in pairs:
        assert text.count(old)==1, (path,old,text.count(old))
        text=text.replace(old,new)
    path.write_text(text)
target=src/"hitel/ReaderHub.kt"
target.parent.mkdir(exist_ok=True)
shutil.copyfile(Path(__file__).with_name("ReaderHub.kt"),target)
change(src/"Application.kt",[
    ("class Application : android.app.Application() {","class Application : android.app.Application() {\n\n    val readerHub by lazy { org.readium.r2.testapp.hitel.ReaderHub(this) }")
])
change(src/"bookshelf/BookshelfViewModel.kt",[
    ("app.bookRepository.books()","app.readerHub.books()"),
    ("app.bookshelf.deleteBook(book)","app.readerHub.delete(book)"),
    ("app.bookshelf.importPublicationFromStorage(uri)","app.readerHub.importLocal(uri)"),
    ("app.bookshelf.addPublicationFromStorage(uri.toUrl()!! as AbsoluteUrl)","app.readerHub.addLocal(uri.toUrl()!! as AbsoluteUrl)"),
    ("app.bookshelf.addPublicationFromWeb(url)","app.readerHub.addRemote(url)"),
    ("app.readerRepository\n                .open(bookId)","app.readerHub\n                .open(bookId)")
])
# No original reader implementation, reader UI or service changes.
