"""Add a shared bookshelf/reader entry boundary, without changing any reader internals."""
from pathlib import Path
import shutil, subprocess, sys
root=Path(sys.argv[1]).resolve()
subprocess.run([sys.executable,str(Path(__file__).resolve().parent.parent/"ebook-reader-hub/install_hub.py"),str(root)],check=True)
src=root/"test-app/src/main/java/org/readium/r2/testapp"
def replace(path,old,new):
    s=path.read_text()
    assert s.count(old)==1,(str(path),old,s.count(old))
    path.write_text(s.replace(old,new))

shell_source=Path(__file__).resolve().parent.parent/"ebook-app-shell/HitelMainActivity.kt"
assert shell_source.is_file(), shell_source
shutil.copyfile(shell_source, src/"HitelMainActivity.kt")
manifest=root/"test-app/src/main/AndroidManifest.xml"
replace(manifest, 'android:label="Readium"', 'android:label="HITEL 전자책 테스트"')
replace(manifest, """        <activity android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />

                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>""", """        <activity android:name=".MainActivity" android:exported="false" />
        <activity android:name=".HitelMainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>""")
hub=src/"hitel/ReaderHub.kt"
replace(hub,"import android.net.Uri","import android.net.Uri\nimport android.content.Context\nimport android.content.Intent\nimport org.readium.r2.testapp.reader.ReaderActivityContract")
replace(hub,"    fun addRemote(url: AbsoluteUrl) = app.bookshelf.addPublicationFromWeb(url)","""    fun addRemote(url: AbsoluteUrl) = app.bookshelf.addPublicationFromWeb(url)
    fun importHttp(url: AbsoluteUrl) = app.bookshelf.importPublicationFromHttp(url)
    suspend fun book(bookId: Long) = app.bookRepository.get(bookId)
    fun readerIntent(context: Context, bookId: Long): Intent {
        checkNotNull(app.readerRepository[bookId]) { "Open publication before launching reader" }
        return ReaderActivityContract().createIntent(context, ReaderActivityContract.Arguments(bookId))
    }""")
replace(src/"utils/ImportActivity.kt","app.bookshelf.importPublicationFromStorage(uri)","app.readerHub.importLocal(uri)")
replace(src/"utils/ImportActivity.kt","app.bookshelf.importPublicationFromHttp(url)","app.readerHub.importHttp(url)")
replace(src/"bookshelf/BookshelfFragment.kt","""val intent = ReaderActivityContract().createIntent(
                    requireContext(),
                    event.arguments
                )""","""val intent = app.readerHub.readerIntent(
                    requireContext(),
                    event.arguments.bookId
                )""")
replace(src/"bookshelf/BookshelfFragment.kt","import org.readium.r2.testapp.reader.ReaderActivityContract\n","")
# Verify that no original reader engine or rendering source was modified.
allowed={
    "test-app/src/main/AndroidManifest.xml",
    "test-app/src/main/java/org/readium/r2/testapp/Application.kt",
    "test-app/src/main/java/org/readium/r2/testapp/HitelMainActivity.kt",
    "test-app/src/main/java/org/readium/r2/testapp/bookshelf/BookshelfViewModel.kt",
    "test-app/src/main/java/org/readium/r2/testapp/bookshelf/BookshelfFragment.kt",
    "test-app/src/main/java/org/readium/r2/testapp/utils/ImportActivity.kt",
    "test-app/src/main/java/org/readium/r2/testapp/hitel/",
    "test-app/src/main/assets/hitel-samples/",
}
status=subprocess.check_output(["git","-C",str(root),"status","--short"],text=True).splitlines()
changed={line[3:] for line in status}
assert changed == allowed, (changed, allowed)
print("READER_ENGINE_SOURCE_UNCHANGED",flush=True)
