package com.lilyly.app

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupLibraryJourneyTest {
    private fun context(root: File) = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
        private val prefix = UUID.randomUUID().toString()
        override fun getApplicationContext(): Context = this
        override fun getFilesDir() = File(root, "files").apply { mkdirs() }
        override fun getCacheDir() = File(root, "cache").apply { mkdirs() }
        override fun getSharedPreferences(name: String, mode: Int) = super.getSharedPreferences(prefix + name, mode)
    }

    @Test fun recoverYearOfEntriesMultipleBooksAndSharedOriginalPhotos() {
        val root = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, UUID.randomUUID().toString()).apply { mkdirs() }
        val source = context(File(root, "source"))
        val target = context(File(root, "target"))
        val stalled = context(File(root, "stalled"))
        try {
            val random = Random(1087)
            val photos = List(12) { index ->
                val pixels = IntArray(640 * 640) { random.nextInt() or 0xff000000.toInt() }
                val bitmap = Bitmap.createBitmap(pixels, 640, 640, Bitmap.Config.ARGB_8888)
                File(source.filesDir, "photo-$index.png").also { photo ->
                    try { photo.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) } }
                    finally { bitmap.recycle() }
                }
            }
            val books = BookFiles(source)
            val pdf = File(root, "fixture.pdf")
            val document = PdfDocument()
            try {
                repeat(4) { index ->
                    val page = document.startPage(PdfDocument.PageInfo.Builder(200, 300, index + 1).create())
                    page.canvas.drawColor(Color.rgb(50 * index, 240, 210))
                    document.finishPage(page)
                }
                pdf.outputStream().use { document.writeTo(it) }
            } finally { document.close() }
            val epub = File(root, "fixture.epub")
            ZipOutputStream(epub.outputStream()).use { zip ->
                fun add(name: String, value: String) {
                    zip.putNextEntry(ZipEntry(name)); zip.write(value.toByteArray()); zip.closeEntry()
                }
                add("META-INF/container.xml", """<container xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="garden.opf"/></rootfiles></container>""")
                add("garden.opf", """<package xmlns="http://www.idpf.org/2007/opf"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>Recover the garden</dc:title></metadata><manifest><item id="a" href="a.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="a"/></spine></package>""")
                add("a.xhtml", "<html><body><p>Keep the silver leaves.</p></body></html>")
            }
            val library = List(3) { books.importBook(Uri.fromFile(pdf)).copy(position=2, bookmarks=setOf(2)) } +
                List(2) { books.importBook(Uri.fromFile(epub)).copy(bookmarks=setOf(0)) }
            val pages = List(400) { index ->
                val photo = Uri.fromFile(photos[index % photos.size]).toString()
                JournalEntry(id="page-$index", body="Synthetic page $index", imageUri=photo,
                    canvasJson=piecesJson(listOf(PagePiece(kind="photo", content=photo))))
            }
            val diary = List(365) { index -> CycleLog(id="day-$index", date=LocalDate.of(2025,1,1).plusDays(index.toLong()).toString()) }
            val note = BookNote(id="recovered-note",bookId=library.last().id,position=0,quote="silver leaves",note="Linked note",journalId=pages.last().id)
            val records = mapOf(
                "journal" to JSONArray(pages.map { it.toJson() }).toString(),
                "cycle" to JSONArray(diary.map { it.toJson() }).toString(),
                "books" to JSONArray(library.map { it.toJson() }).toString(),
                "bookNotes" to JSONArray(listOf(note.toJson())).toString()
            )
            val backup = File(root, "library.lilyly")
            val uri = Uri.fromFile(backup)
            fun password() = "Synthetic larger library".toCharArray()
            BackupFiles(source).export(records, uri, password())
            assertTrue("Fixtures exercise a multi-megabyte encrypted backup", backup.length() > 10L * 1024 * 1024)

            val targetStore = AppStore(target)
            targetStore.journalEntries.toList().forEach { targetStore.deleteJournal(it.id) }
            targetStore.upsertJournal(pages.first().copy(body="Preserve my local page", imageUri="",canvasJson="[]"))
            val pending = BackupFiles(stalled)
            val obstruction = File(stalled.filesDir, "restored-media").apply { writeText("Do not replace") }
            val kept = BookFiles(stalled).directory(library.first().id).apply { mkdirs() }.resolve("source").apply { writeText("Existing book") }
            val interrupted = pending.prepare(uri, password())
            try {
                try {
                    pending.installAssets(interrupted)
                    fail("Restore should fail when the destination is obstructed")
                } catch (_: IllegalStateException) {
                    assertEquals("Do not replace", obstruction.readText())
                    assertEquals("Existing book", kept.readText())
                    assertEquals(listOf(kept), File(stalled.filesDir,"books").walkTopDown().filter { it.isFile }.toList())
                }
            } finally { interrupted.discard() }

            val restoredFiles = BackupFiles(target)
            val prepared = restoredFiles.prepare(uri, password())
            try {
                assertEquals(771, prepared.count())
                restoredFiles.installAssets(prepared)
                runBlocking(Dispatchers.Main) { targetStore.restoreSnapshot(prepared.records) }
            } finally { prepared.discard() }

            val reopened = AppStore(target)
            assertEquals(400, reopened.journalEntries.size)
            assertEquals(365, reopened.cycleLogs.size)
            assertEquals("Preserve my local page", reopened.journalEntries.single { it.id == "page-0" }.body)
            assertEquals(12, File(target.filesDir,"restored-media").listFiles()!!.size)
            reopened.journalEntries.filter { it.id != "page-0" }.forEach { page ->
                assertEquals(page.imageUri, pagePieces(page.canvasJson).single().content)
            }
            val last = reopened.journalEntries.single { it.id == pages.last().id }
            assertArrayEquals(photos[399 % photos.size].readBytes(), File(Uri.parse(last.imageUri).path!!).readBytes())
            assertEquals(note, reopened.bookNotes.single())
            val newBooks = BookFiles(target)
            assertEquals(library.map { it.id }.toSet(), reopened.books.map { it.id }.toSet())
            reopened.books.forEach { book ->
                if (book.format == "PDF") {
                    assertEquals(setOf(2), book.bookmarks)
                    assertTrue(newBooks.cover(book.id).isFile)
                    newBooks.pdf(book.id, book.position, 240).let { bitmap -> assertEquals(240, bitmap.width); bitmap.recycle() }
                } else {
                    assertEquals(setOf(0), book.bookmarks)
                    assertTrue(newBooks.text(book.id).single().text.contains("silver leaves"))
                }
            }
        } finally { root.deleteRecursively() }
    }
}
