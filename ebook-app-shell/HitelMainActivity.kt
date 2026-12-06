package org.readium.r2.testapp

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.squareup.picasso.Picasso
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Native storefront + persistent bookshelf shell for the test APK.
 * Reader rendering, selection, annotations, TTS and media playback remain inside
 * the original Readium ReaderActivity and its original format-specific fragments.
 */
class HitelMainActivity : AppCompatActivity() {
    private val app: Application get() = application as Application
    private lateinit var page: LinearLayout
    private lateinit var toolbar: LinearLayout
    private lateinit var body: FrameLayout
    private lateinit var bottom: LinearLayout
    private var books: List<org.readium.r2.testapp.data.model.Book> = emptyList()
    private var screen = "home"
    private var selected: org.readium.r2.testapp.data.model.Book? = null
    private var searchQuery = ""
    private var shelfFilter = "전체"
    private var searchField: EditText? = null
    private var seeding = false

    private val filePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            app.bookshelf.importPublicationFromStorage(uri)
            toast("파일을 서재에 추가하고 있습니다.")
            showShelf()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(247, 248, 252)
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        buildShell()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    selected != null -> { selected = null; screen = "shelf"; render() }
                    screen != "home" -> { screen = "home"; render() }
                    else -> finish()
                }
            }
        })
        render()
        lifecycleScope.launch {
            app.bookRepository.books().collect { list ->
                books = list
                render()
            }
        }
        lifecycleScope.launch { seedSamplesIfNeeded() }
        lifecycleScope.launch {
            for (event in app.bookshelf.channel) {
                when (event) {
                    is org.readium.r2.testapp.domain.Bookshelf.Event.ImportPublicationSuccess ->
                        toast("도서가 내 서재에 추가되었습니다.")
                    is org.readium.r2.testapp.domain.Bookshelf.Event.ImportPublicationError ->
                        toast("파일을 추가하지 못했습니다: " + event.error.toString())
                }
            }
        }
    }

    private fun buildShell() {
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(247, 248, 252))
        }
        toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(12), dp(16), dp(12))
            setBackgroundColor(Color.WHITE)
        }
        body = FrameLayout(this)
        bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.WHITE)
            elevation = dp(8).toFloat()
        }
        page.addView(toolbar, LinearLayout.LayoutParams(-1, dp(58)))
        page.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        page.addView(bottom, LinearLayout.LayoutParams(-1, dp(62)))
        setContentView(page)
    }

    private fun render() {
        toolbar.removeAllViews()
        val title = when {
            selected != null -> "도서 상세"
            screen == "home" -> "전자책"
            screen == "search" -> "도서 검색"
            screen == "shelf" -> "내 서재"
            else -> "MY"
        }
        if (selected != null) {
            toolbar.addView(label("‹", 30, NAVY, true).apply {
                gravity = Gravity.CENTER
                setOnClickListener { selected = null; screen = "shelf"; render() }
                contentDescription = "뒤로"
            }, LinearLayout.LayoutParams(dp(42), -1))
        }
        toolbar.addView(label(title, 21, INK, true), LinearLayout.LayoutParams(0, -1, 1f))
        toolbar.addView(label("⌕", 29, NAVY, true).apply {
            gravity = Gravity.CENTER
            contentDescription = "검색"
            setOnClickListener { selected = null; showSearch() }
        }, LinearLayout.LayoutParams(dp(42), -1))
        toolbar.addView(label("⋮", 25, INK, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener { showMy() }
        }, LinearLayout.LayoutParams(dp(30), -1))

        body.removeAllViews()
        val view = when {
            selected != null -> detailContent(selected!!)
            screen == "home" -> homeContent()
            screen == "search" -> searchContent()
            screen == "shelf" -> shelfContent()
            else -> myContent()
        }
        body.addView(view, FrameLayout.LayoutParams(-1, -1))
        bottom.visibility = if (selected == null) View.VISIBLE else View.GONE
        renderBottom()
    }

    private fun renderBottom() {
        bottom.removeAllViews()
        val tabs = listOf("home" to "홈", "search" to "검색", "shelf" to "내 서재", "my" to "MY")
        tabs.forEach { (key, title) ->
            val active = screen == key && selected == null
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(2), dp(4), dp(2))
                setOnClickListener {
                    selected = null
                    screen = key
                    render()
                }
                contentDescription = title
            }
            item.addView(label(
                when (key) { "home" -> "⌂"; "search" -> "⌕"; "shelf" -> "▤"; else -> "●" },
                21, if (active) BLUE else MUTED, true
            ))
            item.addView(label(title, 11, if (active) BLUE else MUTED, active))
            bottom.addView(item, LinearLayout.LayoutParams(0, -1, 1f))
        }
    }

    private fun homeContent(): View {
        val col = column()
        add(col, panel().apply {
            setBackground(rounded(BLUE, 20))
            addView(label("안녕하세요!", 15, Color.WHITE, false))
            addView(label("오늘은 어떤 책을 읽을까요?", 22, Color.WHITE, true))
            addView(label("내 서재의 책을 이어 읽거나 새 파일을 추가하세요.", 12, 0xFFE6EDFF.toInt()))
            addView(actionButton("책 검색하기", false) { showSearch() })
        }, 16, 12)
        add(col, sectionTitle("카테고리"))
        val chips = row()
        listOf("EPUB", "PDF", "만화", "오디오북").forEach { type ->
            chips.addView(chip(type) {
                shelfFilter = type
                showShelf()
            }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        add(col, chips, 16, 12)
        add(col, sectionTitle("테스트 샘플 도서"))
        add(col, label("실제 리더를 직접 열어볼 수 있도록 포함한 로컬 테스트 파일입니다.", 12, MUTED), 18, 8)
        if (books.isEmpty()) {
            add(col, loadingCard(), 16, 16)
        } else {
            books.forEach { add(col, bookRow(it) { selected = it; render() }, 16, 8) }
        }
        add(col, sectionTitle("최근 읽은 책"))
        val recent = books.filter { !it.progression.isNullOrBlank() && it.progression != "{}" }
        if (recent.isEmpty()) add(col, label("아직 읽기 기록이 없습니다. 책을 열면 마지막 위치가 저장됩니다.", 12, MUTED), 18, 8)
        else recent.take(3).forEach { add(col, bookRow(it) { selected = it; render() }, 16, 8) }
        add(col, actionButton("＋ 내 파일 가져오기", true) { filePicker.launch(arrayOf("*/*")) }, 16, 24)
        return scroll(col)
    }

    private fun searchContent(): View {
        val col = column()
        val field = EditText(this).apply {
            hint = "책 제목 또는 저자 검색"
            textSize = 15f
            setSingleLine(true)
            setText(searchQuery)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = rounded(Color.WHITE, 14, 0xFFDCE2EE.toInt())
            contentDescription = "도서 검색 입력"
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString().orEmpty()
                    renderSearchResults(resultsContainer)
                }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        searchField = field
        add(col, field, 16, 12)
        add(col, sectionTitle("검색 결과"))
        val results = column()
        resultsContainer = results
        renderSearchResults(results)
        add(col, results, 16, 12)
        return scroll(col)
    }

    private lateinit var resultsContainer: LinearLayout

    private fun renderSearchResults(target: LinearLayout) {
        target.removeAllViews()
        val found = books.filter {
            searchQuery.isBlank() ||
                displayTitle(it).contains(searchQuery, true) ||
                (it.author ?: "").contains(searchQuery, true) ||
                formatName(it).contains(searchQuery, true)
        }
        if (found.isEmpty()) add(target, label("검색 결과가 없습니다.", 14, MUTED), 4, 8)
        found.forEach { add(target, bookRow(it) { selected = it; render() }, 0, 8) }
    }

    private fun shelfContent(): View {
        val col = column()
        val filters = row()
        listOf("전체", "다운로드", "최근 읽은 책").forEach { f ->
            filters.addView(chip(f, shelfFilter == f) {
                shelfFilter = f
                render()
            }, LinearLayout.LayoutParams(0, dp(40), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        add(col, filters, 16, 12)
        add(col, label("총 " + filteredBooks().size + "권", 13, MUTED, true), 18, 8)
        val list = filteredBooks()
        if (list.isEmpty()) {
            add(col, loadingCard(), 16, 16)
            add(col, actionButton("파일 가져오기", true) { filePicker.launch(arrayOf("*/*")) }, 16, 12)
        } else list.forEach { add(col, bookRow(it) { selected = it; render() }, 16, 8) }
        add(col, actionButton("＋ 파일 가져오기", true) { filePicker.launch(arrayOf("*/*")) }, 16, 24)
        return scroll(col)
    }

    private fun detailContent(book: org.readium.r2.testapp.data.model.Book): View {
        val col = column()
        val hero = panel().apply {
            gravity = Gravity.CENTER
            addView(cover(book, 132))
            addView(label(displayTitle(book), 21, INK, true).apply { gravity = Gravity.CENTER })
            addView(label((book.author ?: "저자 정보 없음") + " · " + formatName(book), 13, MUTED).apply { gravity = Gravity.CENTER })
        }
        add(col, hero, 16, 12)
        add(col, sectionTitle("도서 정보"))
        add(col, panel().apply {
            addView(infoLine("파일 형식", formatName(book)))
            addView(infoLine("저자", book.author ?: "정보 없음"))
            addView(infoLine("출판사", "테스트 샘플"))
            addView(infoLine("읽기 진행", if (book.progression.isNullOrBlank() || book.progression == "{}") "읽기 전" else "저장된 위치 있음"))
            addView(infoLine("보관 상태", "기기에 저장됨"))
        }, 16, 12)
        add(col, sectionTitle("책 소개"))
        add(col, panel().apply {
            addView(label("HITEL 전자책 테스트용 샘플 콘텐츠입니다. 실제 " + formatName(book) + " 리더와 연결되어 열립니다.", 14, INK))
        }, 16, 16)
        add(col, actionButton("읽기 시작", true) { openBook(book) }, 16, 8)
        add(col, actionButton("다운로드 완료 · 기기에 저장됨", false) {
            toast("이 도서는 이미 기기에 저장되어 있습니다.")
        }, 16, 8)
        add(col, actionButton("내 서재에서 삭제", false) {
            lifecycleScope.launch {
                app.readerHub.delete(book)
                selected = null
                screen = "shelf"
                render()
                toast("서재에서 삭제했습니다.")
            }
        }, 16, 24)
        return scroll(col)
    }

    private fun myContent(): View {
        val col = column()
        add(col, panel().apply {
            addView(label("MY", 22, INK, true))
            addView(label("테스트 앱 · 로컬 도서 보관", 13, MUTED))
            addView(infoLine("내 서재", books.size.toString() + "권"))
            addView(infoLine("지원 형식", "EPUB · PDF · CBZ · 오디오북"))
        }, 16, 14)
        add(col, actionButton("파일 가져오기", true) { filePicker.launch(arrayOf("*/*")) }, 16, 8)
        add(col, actionButton("샘플 도서 다시 준비", false) { lifecycleScope.launch { seedSamples(force = true) } }, 16, 8)
        add(col, actionButton("내 서재 보기", false) { showShelf() }, 16, 8)
        add(col, label("서점 카탈로그와 결제는 아직 연결하지 않은 테스트 빌드입니다.", 12, MUTED), 18, 18)
        return scroll(col)
    }

    private fun bookRow(book: org.readium.r2.testapp.data.model.Book, click: () -> Unit): View {
        val card = row().apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(Color.WHITE, 16, 0xFFE4E8F0.toInt())
            elevation = dp(1).toFloat()
            setOnClickListener { click() }
            contentDescription = "도서 " + displayTitle(book)
        }
        card.addView(cover(book, 66), LinearLayout.LayoutParams(dp(58), dp(74)))
        val details = column()
        add(details, label(displayTitle(book), 15, INK, true), 0, 3)
        add(details, label(book.author ?: "HITEL 샘플 콘텐츠", 12, MUTED), 0, 4)
        add(details, label(formatName(book) + " · " + if (book.progression.isNullOrBlank() || book.progression == "{}") "읽기 전" else "최근 읽은 위치 저장", 11, BLUE, true))
        card.addView(details, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(12), 0, 0, 0) })
        card.addView(label("›", 26, MUTED, true))
        return card
    }

    private fun cover(book: org.readium.r2.testapp.data.model.Book, size: Int): ImageView {
        val image = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(size), dp((size * 1.35f).toInt()))
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(0xFFE8ECF8.toInt(), 12)
            contentDescription = "표지 " + displayTitle(book)
        }
        val file = File(book.cover)
        if (file.exists()) Picasso.get().load(file).fit().centerCrop().into(image)
        else image.setImageResource(android.R.drawable.ic_menu_gallery)
        return image
    }

    private fun infoLine(key: String, value: String): View {
        val r = row().apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(8), 0, dp(8)) }
        r.addView(label(key, 13, MUTED), LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(label(value, 13, INK, true))
        return r
    }

    private fun loadingCard(): View = panel().apply {
        addView(label(if (books.isEmpty()) "샘플 도서를 준비하고 있습니다." else "도서가 없습니다.", 14, MUTED))
        addView(ProgressBar(this@HitelMainActivity).apply { isIndeterminate = true })
    }

    private fun filteredBooks(): List<org.readium.r2.testapp.data.model.Book> = when (shelfFilter) {
        "다운로드" -> books
        "최근 읽은 책" -> books.filter { !it.progression.isNullOrBlank() && it.progression != "{}" }
        "EPUB", "PDF", "만화", "오디오북" -> books.filter { formatName(it).contains(shelfFilter, true) }
        else -> books
    }

    private fun displayTitle(book: org.readium.r2.testapp.data.model.Book): String {
        val raw = (book.title ?: "").lowercase()
        return when {
            raw.contains("native epub") || raw.endsWith(".epub") -> "샘플 EPUB"
            raw == "sample.pdf" || raw.endsWith(".pdf") -> "샘플 PDF"
            raw == "sample.cbz" || raw.endsWith(".cbz") -> "샘플 만화"
            raw.contains("native audio") || raw.endsWith(".zab") -> "샘플 오디오북"
            book.rawMediaType.contains("pdf", true) -> "샘플 PDF"
            book.rawMediaType.contains("comic", true) || book.rawMediaType.contains("cbz", true) -> "샘플 만화"
            book.rawMediaType.contains("audiobook", true) -> "샘플 오디오북"
            book.rawMediaType.contains("epub", true) -> "샘플 EPUB"
            else -> book.title ?: "제목 없음"
        }
    }

    private fun formatName(book: org.readium.r2.testapp.data.model.Book): String {
        val type = book.rawMediaType.lowercase()
        return when {
            type.contains("epub") -> "EPUB"
            type.contains("pdf") -> "PDF"
            type.contains("comic") || type.contains("cbz") || type.contains("divina") -> "CBZ 만화"
            type.contains("audio") || type.contains("mp3") -> "오디오북"
            else -> type.substringAfterLast('/').uppercase()
        }
    }

    private fun openBook(book: org.readium.r2.testapp.data.model.Book) {
        val id = book.id ?: return
        lifecycleScope.launch {
            app.readerHub.open(id)
                .onSuccess {
                    startActivity(app.readerHub.readerIntent(this@HitelMainActivity, id))
                }
                .onFailure {
                    toast("도서를 열지 못했습니다: " + it.toString())
                }
        }
    }

    private fun showSearch() {
        selected = null
        screen = "search"
        render()
        searchField?.requestFocus()
    }

    private fun showMy() {
        selected = null
        screen = "my"
        render()
    }

    private fun showShelf() {
        selected = null
        screen = "shelf"
        render()
    }

    private suspend fun seedSamplesIfNeeded() {
        if (seeding) return
        seeding = true
        try {
            seedSamples(false)
        } finally {
            seeding = false
        }
    }

    private suspend fun seedSamples(force: Boolean) {
        val sampleDir = File(filesDir, "hitel-samples").apply { mkdirs() }
        val files = listOf("sample.epub", "sample.pdf", "sample.cbz", "sample.zab")
        for (name in files) {
            val expected = when {
                name.endsWith(".epub") -> "epub"
                name.endsWith(".pdf") -> "pdf"
                name.endsWith(".cbz") -> "comic"
                else -> "audio"
            }
            val existing = app.bookRepository.books().first()
            if (!force && existing.any { it.rawMediaType.contains(expected, true) || (expected == "comic" && it.rawMediaType.contains("comic", true)) }) continue
            try {
                val target = File(sampleDir, name)
                if (!target.exists() || force) {
                    assets.open("hitel-samples/" + name).use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                val before = app.bookRepository.books().first().size
                app.bookshelf.importPublicationFromStorage(Uri.fromFile(target))
                withTimeout(120_000) {
                    app.bookRepository.books().first { list -> list.size > before }
                }
            } catch (e: Exception) {
                toast("샘플 파일 준비 실패 (" + name + "): " + e.message)
            }
        }
    }

    private fun add(parent: LinearLayout, view: View, left: Int = 0, bottom: Int = 0) {
        parent.addView(view, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(left), dp(0), dp(left), dp(bottom))
        })
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    private fun scroll(child: View) = ScrollView(this).apply {
        clipToPadding = false
        setPadding(0, dp(6), 0, dp(18))
        addView(child, FrameLayout.LayoutParams(-1, -2))
    }
    private fun panel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(Color.WHITE, 16, 0xFFE4E8F0.toInt())
    }
    private fun sectionTitle(value: String) = label(value, 17, INK, true).apply {
        setPadding(dp(18), dp(12), dp(18), dp(4))
    }
    private fun label(value: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER_VERTICAL
    }
    private fun chip(value: String, active: Boolean = false, click: () -> Unit) = TextView(this).apply {
        text = value
        textSize = 12f
        gravity = Gravity.CENTER
        setTextColor(if (active) Color.WHITE else NAVY)
        background = rounded(if (active) BLUE else Color.WHITE, 22, if (active) BLUE else 0xFFDCE2EE.toInt())
        setOnClickListener { click() }
    }
    private fun actionButton(value: String, primary: Boolean, click: () -> Unit) = MaterialButton(this).apply {
        text = value
        isAllCaps = false
        textSize = 14f
        cornerRadius = dp(12)
        setTextColor(if (primary) Color.WHITE else NAVY)
        backgroundTintList = android.content.res.ColorStateList.valueOf(if (primary) BLUE else 0xFFE9EEF8.toInt())
        setOnClickListener { click() }
    }
    private fun rounded(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_SHORT).show()

    companion object {
        private const val BLUE = 0xFF2457C5.toInt()
        private const val NAVY = 0xFF172B4D.toInt()
        private const val INK = 0xFF172033.toInt()
        private const val MUTED = 0xFF758099.toInt()
    }
}
