package com.lilyly.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.setContent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.app.ActivityOptionsCompat
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class CanvasExportJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun confirmationExportsTheActuallyDrawnPageAndPhotoAsPng() {
        val context = rule.activity
        val photo = File(context.cacheDir, "canvas-photo-fixture.png")
        val output = File(context.cacheDir, "canvas-output-fixture.png")
        if (output.exists()) output.delete()
        val green = Color.rgb(35, 172, 60)
        val fixture = Bitmap.createBitmap(120, 100, Bitmap.Config.ARGB_8888).apply { eraseColor(green) }
        photo.outputStream().use { fixture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        fixture.recycle()
        var suggestedName = ""
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>,
                    input: I, options: ActivityOptionsCompat?) {
                    suggestedName = input.toString()
                    dispatchResult(requestCode, Uri.fromFile(output))
                }
            }
        }
        try {
            rule.runOnUiThread {
                val page = JournalEntry(title = "Preview title", paper = "Botanical",
                    canvasJson = piecesJson(listOf(PagePiece(id="canvas-photo", kind="photo",
                        content=Uri.fromFile(photo).toString(), x=.22f, y=.32f, width=.5f, rotation=15f))))
                rule.activity.setContent {
                    CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                        LilylyTheme(true) {
                            Column(Modifier.verticalScroll(rememberScrollState()).testTag("canvas-test-scroll")) {
                                ScrapbookCanvas(page, {}, {}, "")
                            }
                        }
                    }
                }
            }
            val export = rule.onNodeWithText("Export canvas image")
            export.performScrollTo()
            rule.waitUntil(8_000) { rule.onAllNodes(hasText("Export canvas image") and isEnabled()).fetchSemanticsNodes().size == 1 }
            export.assertIsEnabled().performClick()
            rule.onNodeWithText("This image is not encrypted", substring = true).assertExists()
            assertFalse(output.exists())
            rule.onNodeWithText("Choose PNG destination").performClick()
            rule.waitUntil(10_000) { rule.onAllNodesWithText("Canvas image saved.").fetchSemanticsNodes().size == 1 }
            assertTrue(output.isFile)
            assertEquals("Lilyly-canvas.png", suggestedName)
            val rendered = checkNotNull(BitmapFactory.decodeFile(output.absolutePath))
            try {
                assertTrue(rendered.width > 200 && rendered.height > 400)
                assertTrue(rendered.height > rendered.width / 2)
                var greenPixels = 0
                for (y in 0 until rendered.height step 4) for (x in 0 until rendered.width step 4) {
                    val pixel = rendered.getPixel(x, y)
                    if (Color.green(pixel) > 140 && Color.red(pixel) < 70 && Color.blue(pixel) < 100) greenPixels++
                }
                assertTrue("The rendered local image must appear in the exported canvas", greenPixels > 100)
            } finally { rendered.recycle() }
        } finally { photo.delete(); output.delete() }
    }
}
