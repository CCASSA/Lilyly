package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScrapbookLayersJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()

    @Test fun chooseCoveredLayerReorderMoveAndUndoWithoutDragging() {
        val behind=PagePiece(id="behind",kind="text",content="Covered words",x=.12f,y=.3f,width=.45f)
        val front=PagePiece(id="front",kind="sticker",content="Moon",x=.12f,y=.3f,width=.45f)
        val page=mutableStateOf(JournalEntry(title="Layer fixture",canvasJson=piecesJson(listOf(behind,front))))
        rule.runOnUiThread {
            rule.activity.setContent {
                LilylyTheme(true) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        ScrapbookCanvas(page.value,{page.value=it},{},"")
                    }
                }
            }
        }
        rule.onNodeWithText("Manage layers").performScrollTo().performClick()
        val panel=rule.onNodeWithTag("scrapbook-layers")
        panel.performScrollToNode(hasTestTag("layer-behind"))
        rule.onNodeWithTag("layer-behind").performClick()
        panel.performScrollToIndex(0)
        rule.onNodeWithText("One layer forward").performScrollTo().performClick()
        rule.onNodeWithText("Move right").performScrollTo().performClick()
        rule.onNodeWithText("Back to canvas").performClick()
        rule.runOnUiThread {
            val pieces=pagePieces(page.value.canvasJson)
            assertEquals(listOf("front","behind"),pieces.map {it.id})
            assertEquals(.16f,pieces.last().x,.0001f)
            assertEquals("Covered words",pieces.last().content)
        }
        rule.onNodeWithText("Undo").performScrollTo().performClick()
        rule.runOnUiThread {
            val pieces=pagePieces(JournalEntry.fromJson(page.value.toJson()).canvasJson)
            assertEquals(listOf("front","behind"),pieces.map {it.id})
            assertEquals(behind.x,pieces.last().x,.0001f)
            assertEquals(front.y,pieces.first().y,.0001f)
        }
    }
}
