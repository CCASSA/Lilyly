package com.lilyly.app

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.app.ActivityOptionsCompat
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.UUID

class VisualScrapbookJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()

    @Test fun selectedVisualPagesHaveOriginalArtworkAndKeepTheirOrder() {
        val root=File(rule.activity.cacheDir,UUID.randomUUID().toString()).apply {mkdirs()}
        try {
            val output=File(root,"booklet.pdf")
            val photo=File(root,"local-image.png")
            val green=Color.rgb(38,175,67)
            val fixture=Bitmap.createBitmap(140,100,Bitmap.Config.ARGB_8888).apply {eraseColor(green)}
            try {photo.outputStream().use {fixture.compress(Bitmap.CompressFormat.PNG,100,it)}} finally {fixture.recycle()}
            val pages=listOf(
                JournalEntry(id="night-page",title="Night page",paper="Midnight",canvasJson=piecesJson(listOf(
                    PagePiece(id="fern-photo",kind="photo",content=Uri.fromFile(photo).toString(),x=.22f,y=.40f,width=.56f,rotation=17f)))),
                JournalEntry(id="leave-me",title="Omitted page",paper="Parchment",body="This page is not selected"),
                JournalEntry(id="garden-page",title="Garden page",paper="Botanical")
            )
            var filename=""
            val owner=object : ActivityResultRegistryOwner {
                override val activityResultRegistry=object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(requestCode: Int,contract: ActivityResultContract<I,O>, input: I, options: ActivityOptionsCompat?) {
                        assertEquals(android.os.Looper.getMainLooper(),android.os.Looper.myLooper())
                        filename=input.toString()
                        dispatchResult(requestCode,Uri.fromFile(output))
                    }
                }
            }
            rule.runOnUiThread {
                rule.activity.setContent {
                    CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                        LilylyTheme(true) {Column {VisualScrapbookExport(pages)}}
                    }
                }
            }
            rule.onNodeWithText("Export visual scrapbook").performClick()
            val choices=rule.onNodeWithTag("visual-scrapbook-selection")
            choices.performScrollToNode(hasTestTag("visual-page-night-page"))
            rule.onNodeWithTag("visual-page-night-page").performClick()
            choices.performScrollToNode(hasTestTag("visual-page-garden-page"))
            rule.onNodeWithTag("visual-page-garden-page").performClick()
            assertFalse(output.exists())
            rule.onNodeWithText("Prepare visual PDF").performClick()
            try {
                rule.waitUntil(20000) {rule.onAllNodesWithTag("visual-scrapbook-status").fetchSemanticsNodes().isNotEmpty()}
            } catch(error: ComposeTimeoutException) {
                rule.onRoot().printToLog("LilylyVisualBooklet")
                throw error
            }
            rule.onNodeWithText("Visual scrapbook PDF saved.").assertExists()
            assertEquals("Lilyly-visual-scrapbook.pdf",filename)
            PdfRenderer(ParcelFileDescriptor.open(output,ParcelFileDescriptor.MODE_READ_ONLY)).use {pdf ->
                assertEquals(2,pdf.pageCount)
                repeat(pdf.pageCount) {pageNumber ->
                    pdf.openPage(pageNumber).use {sheet ->
                        val rendered=Bitmap.createBitmap(sheet.width,sheet.height,Bitmap.Config.ARGB_8888)
                        try {
                            sheet.render(rendered,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            var dark=0;var botanical=0;var greens=0
                            for(y in 28 until rendered.height-28 step 4)for(x in 28 until rendered.width-28 step 4) {
                                val pixel=rendered.getPixel(x,y)
                                if(Color.red(pixel)<45 && Color.green(pixel)<45 && Color.blue(pixel) in 40..65)dark++
                                if(Color.red(pixel) in 220..232 && Color.green(pixel) in 224..234 && Color.blue(pixel) in 202..218)botanical++
                                if(Color.green(pixel)>140 && Color.red(pixel)<70 && Color.blue(pixel)<100)greens++
                            }
                            if(pageNumber==0) {
                                assertTrue("Night paper is visible on the first sheet",dark>100)
                                assertTrue("The user's local photo is rendered",greens>25)
                            } else assertTrue("Botanical paper is visible on the second sheet",botanical>100)
                        } finally {rendered.recycle()}
                    }
                }
            }
        } finally {root.deleteRecursively()}
    }
}
