package com.lilyly.app

import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
class TarotNookJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private var previousBooks:String?=null
    private var previousReaderSettings:String?=null
    @org.junit.After fun restoreBooks() {
        previousBooks?.let {books ->rule.runOnUiThread {SecurePreferences(rule.activity).writeBatch(mapOf("books" to books))}}
        previousReaderSettings?.let {settings ->rule.runOnUiThread {SecurePreferences(rule.activity).writeBatch(mapOf("settings" to settings))}}
    }

    @Test fun revealReadingAndLinkItToAPersistentGrimoirePage() {
        lateinit var store: AppStore
        var linked=""
        rule.runOnUiThread {
            store=AppStore(rule.activity)
            rule.activity.setContent { LilylyTheme(true) { TarotScreen(store,{}, {linked=it.id}) } }
        }
        rule.onNodeWithTag("tarot-screen").performScrollToNode(hasText("Shuffle & lay the cards"))
        rule.onNodeWithText("Shuffle & lay the cards").performClick()
        rule.onNodeWithTag("tarot-screen").performScrollToNode(hasContentDescription("Face-down card. Tap to reveal"))
        rule.onNodeWithContentDescription("Face-down card. Tap to reveal").performClick()
        screenshot("tarot.png")
        rule.onNodeWithTag("tarot-screen").performScrollToNode(hasText("Keep this reading"))
        rule.onNodeWithText("Keep this reading").performClick()
        rule.onNodeWithText("Make a grimoire page").performClick()
        rule.runOnUiThread {
            val reloaded=AppStore(rule.activity)
            val reading=reloaded.tarotReadings.first { it.journalId==linked }
            assertEquals(1,drawnCards(reading.drawsJson).size)
            val page=reloaded.journalEntries.first { it.id==linked }
            assertEquals("tarot",pagePieces(page.canvasJson).single().kind)
            assertEquals(linked,store.journalReading(reading).id)
        }
    }

    @Test fun importEpubAndPdfThenReadBookmarkAndKeepPassage() {
        val context=rule.activity
        val epub=File(context.cacheDir,"fixture.epub")
        ZipOutputStream(epub.outputStream()).use { z ->
            fun entry(name:String,value:String) {z.putNextEntry(ZipEntry(name));z.write(value.toByteArray());z.closeEntry()}
            entry("META-INF/container.xml","""<container xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="book.opf"/></rootfiles></container>""")
            entry("book.opf","""<package xmlns="http://www.idpf.org/2007/opf"><metadata xmlns:dc="http://purl.org/dc/elements/1.1/"><dc:title>The Moonlit Garden</dc:title><dc:creator>Lilyly test fixture</dc:creator></metadata><manifest><item id="a" href="one.xhtml" media-type="application/xhtml+xml"/><item id="b" href="two.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="a"/><itemref idref="b"/></spine></package>""")
            entry("one.xhtml","<html><head><title>The gate</title></head><body><p>The <em>garden</em> waited in the <strong>moonlight</strong>.</p></body></html>")
            entry("two.xhtml","<html><head><title>The path</title></head><body><p>She followed the silver leaves home.</p></body></html>")
        }
        val files=BookFiles(context)
        val imported=files.importBook(Uri.fromFile(epub))
        assertEquals(2,imported.units)
        val styled = files.text(imported.id)
        assertTrue(styled.first().spans.any { it.style == EpubStyle.ITALIC && styled.first().text.substring(it.start,it.end) == "garden" })
        assertTrue(styled.first().spans.any { it.style == EpubStyle.BOLD && styled.first().text.substring(it.start,it.end) == "moonlight" })
        val legacy = File(files.directory(imported.id), "text.json")
        legacy.writeText(org.json.JSONArray(styled.map { org.json.JSONObject().put("title",it.title).put("text",it.text) }).toString())
        assertEquals(styled, files.text(imported.id))
        val pdf=File(context.cacheDir,"fixture.pdf")
        val doc=PdfDocument()
        try {
            repeat(2) { i -> val page=doc.startPage(PdfDocument.PageInfo.Builder(400,600,i+1).create());page.canvas.drawText("A quiet page ${i+1}",30f,80f,android.graphics.Paint().apply {textSize=20f});doc.finishPage(page) }
            pdf.outputStream().use { doc.writeTo(it) }
        } finally {doc.close()}
        val importedPdf=files.importBook(Uri.fromFile(pdf))
        assertEquals(2,importedPdf.units)
        files.pdf(importedPdf.id,1,300).let { assertTrue(it.width>0);it.recycle() }
        rule.runOnUiThread {
            val secure=SecurePreferences(context)
            previousBooks=secure.get("books","[]")
            previousReaderSettings=secure.get("settings","{}")
            val settings=org.json.JSONObject(previousReaderSettings ?: "{}").put("readerAppearance",ReaderAppearance().toJson())
            secure.writeBatch(mapOf("books" to "[]", "settings" to settings.toString()))
            val store=AppStore(context);store.saveBook(imported);store.saveBook(importedPdf)
            rule.activity.setContent { LilylyTheme(true) { BookshelfScreen(store,{}, {}) } }
        }
        rule.onNodeWithTag("book-${imported.id}").assertIsDisplayed()
        rule.onNodeWithText("Room & keepsakes").performClick()
        rule.onNodeWithText("Celestial").performClick()
        rule.onNodeWithTag("nook-room").performScrollToNode(hasText("Settle into my room"))
        rule.onNodeWithText("Settle into my room").performClick()
        screenshot("bookshelf.png")
        rule.onNodeWithTag("bookshelf").performScrollToNode(hasTestTag("book-${imported.id}"))
        rule.onNodeWithTag("book-${imported.id}").assertIsDisplayed().performClick()
        rule.waitUntil(10000) { rule.onAllNodesWithText("The garden waited in the moonlight.",substring=true).fetchSemanticsNodes().isNotEmpty() }
        val rendered = rule.onNodeWithText("The garden waited in the moonlight.").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text]
        assertTrue(rendered.any { text -> text.spanStyles.any { it.item.fontStyle == androidx.compose.ui.text.font.FontStyle.Italic } })
        rule.onNodeWithText("Next").performClick()
        rule.waitUntil(10000) { rule.onAllNodesWithText("She followed the silver leaves home.",substring=true).fetchSemanticsNodes().isNotEmpty() }
        screenshot("reader.png")
        rule.onNodeWithContentDescription("Keep passage: She followed the silver leaves home.").performClick()
        rule.onNodeWithText("Your thoughts").performTextInput("A line to remember")
        rule.onNodeWithText("Keep passage").performClick()
        val source = "She followed the silver leaves home."
        val quote = "silver leaves"
        val offset = source.indexOf(quote)
        val label = "Highlight words: $source"
        rule.onNodeWithTag("book-reader").performScrollToNode(hasContentDescription(label))
        rule.onNodeWithContentDescription(label).performClick()
        val selector = rule.onNodeWithTag("epub-highlight-selection")
        selector.performClick()
        selector.performSemanticsAction(SemanticsActions.SetSelection) { it(offset,offset+quote.length,false) }
        rule.onNodeWithText("Keep highlight").assertIsEnabled().performClick()
        val highlighted = rule.onNodeWithText(source).fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text]
        assertTrue(highlighted.any { row -> row.spanStyles.any { it.start==offset && it.end==offset+quote.length && it.item.background.alpha>0f } })
        rule.onNodeWithText("Tools").performClick()
        rule.onNodeWithText("Bookmark").performClick()
        rule.onNodeWithText("Reading appearance").performScrollTo().performClick()
        rule.onNodeWithText("Larger text").performScrollTo().performClick()
        rule.onNodeWithText("Clear type").performScrollTo().performClick()
        rule.onNodeWithText("Roomy").performScrollTo().performClick()
        rule.onNodeWithText("Back to reading").performClick()
        rule.runOnUiThread {
            val reloaded=AppStore(context)
            val saved=reloaded.books.first { it.id==imported.id }
            assertEquals(1,saved.position);assertTrue(1 in saved.bookmarks)
            assertEquals("Celestial",reloaded.nookTheme)
            assertEquals(ReaderAppearance(21,ReaderType.CLEAR,ReaderSpacing.ROOMY),reloaded.readerAppearance)
            val highlight=reloaded.bookNotes.single { it.bookId==imported.id && it.highlightStart==offset }
            assertEquals(quote,highlight.quote);assertEquals(offset+quote.length,highlight.highlightEnd)
            val note=reloaded.bookNotes.first { it.bookId==imported.id && it.note=="A line to remember" }
            assertTrue(note.quote.contains("silver leaves"));assertEquals("A line to remember",note.note)
            val page=reloaded.journalBookNote(note)
            assertTrue(AppStore(context).journalEntries.any { it.id==page.id && it.body.contains("silver leaves") })
        }
        rule.onNodeWithContentDescription("Back to shelves").performClick()
        rule.onNodeWithTag("bookshelf").performScrollToNode(hasTestTag("book-${importedPdf.id}"))
        rule.onNodeWithTag("book-${importedPdf.id}").performClick()
        rule.waitUntil(10000) {rule.onAllNodesWithText("Zoom in").fetchSemanticsNodes().isNotEmpty()}
        rule.onNodeWithText("Zoom out").assertIsNotEnabled()
        rule.onNodeWithText("Zoom in").performClick()
        rule.onNodeWithText("Zoom out").assertIsEnabled()
        rule.onNodeWithText("Fit page").performClick()
        rule.onNodeWithText("Zoom out").assertIsNotEnabled()
    }
    @Test fun sleepDreamAndJournalShareAPersistentRecord() {
        lateinit var store: AppStore
        rule.runOnUiThread {
            store=AppStore(rule.activity)
            rule.activity.setContent { LilylyTheme(true) { SleepScreen(store,{}, {}, {}) } }
        }
        rule.onNodeWithText("Remember a night").performClick()
        rule.onNodeWithTag("sleep-editor").performScrollToNode(hasText("A dream, a fragment, a feeling…"))
        rule.onNodeWithText("A dream, a fragment, a feeling…").performTextInput("The moon shone through the garden")
        rule.onNodeWithTag("sleep-editor").performScrollToNode(hasText("Symbols & themes, separated by commas"))
        rule.onNodeWithText("Symbols & themes, separated by commas").performTextInput("moon, garden")
        rule.onNodeWithText("Keep this night").performClick()
        rule.onNodeWithTag("night-garden").performScrollToNode(hasText("Make a dream page"))
        rule.onNodeWithText("Make a dream page").performClick()
        screenshot("sleep.png")
        rule.runOnUiThread {
            val reloaded=AppStore(rule.activity)
            val night=reloaded.sleepRecords.first { it.dream.contains("moon shone") }
            assertTrue(night.symbols.contains("garden"))
            assertEquals(480L,night.durationMinutes)
            assertTrue(reloaded.journalEntries.any { it.id==night.journalId && it.section=="Dreams" })
            assertFalse(reloaded.includeMindInSleepPatterns)
        }
    }

    private fun screenshot(name:String) {
        rule.waitForIdle();InstrumentationRegistry.getInstrumentation().waitForIdleSync();Thread.sleep(350)
        val bitmap=checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        File(rule.activity.filesDir,name).outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
    }
}
