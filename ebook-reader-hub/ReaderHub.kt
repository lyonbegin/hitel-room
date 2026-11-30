package org.readium.r2.testapp.hitel

import android.net.Uri
import android.util.Log
import org.readium.r2.shared.util.AbsoluteUrl
import org.readium.r2.testapp.Application
import org.readium.r2.testapp.data.model.Book
import org.readium.r2.testapp.reader.OpeningError
import org.readium.r2.shared.util.Try

/** In-process adapter; all rendering, storage and media lifecycle remain upstream. */
class ReaderHub(private val app: Application) {
    fun books() = app.bookRepository.books()
    fun importLocal(uri: Uri) = app.bookshelf.importPublicationFromStorage(uri)
    fun addLocal(url: AbsoluteUrl) = app.bookshelf.addPublicationFromStorage(url)
    fun addRemote(url: AbsoluteUrl) = app.bookshelf.addPublicationFromWeb(url)
    suspend fun delete(book: Book) = app.bookshelf.deleteBook(book)
    suspend fun open(bookId: Long): Try<Unit, OpeningError> {
        return app.readerRepository.open(bookId)
            .onSuccess {
                val engine = checkNotNull(app.readerRepository[bookId])
                Log.i("HITEL_READER_HUB", "OPEN_OK id=$bookId engine=${engine.javaClass.simpleName}")
            }
            .onFailure { Log.e("HITEL_READER_HUB", "OPEN_FAILED id=$bookId error=$it") }
    }
    fun close(bookId: Long) = app.readerRepository.close(bookId)
}
