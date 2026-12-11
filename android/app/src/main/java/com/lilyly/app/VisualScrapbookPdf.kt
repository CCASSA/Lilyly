package com.lilyly.app

import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import java.io.File
import kotlin.math.min

internal const val maxVisualScrapbookPages=12

/** Paper-sized sheets for rendered artwork, not reflowed text. */
internal fun writeVisualScrapbookPdf(pages: List<File>, target: File) {
    require(pages.size in 1..maxVisualScrapbookPages)
    val document=PdfDocument()
    val retained=mutableListOf<android.graphics.Bitmap>()
    try {
        pages.forEachIndexed { index, file ->
            val options=BitmapFactory.Options().apply {inJustDecodeBounds=true}
            BitmapFactory.decodeFile(file.path,options)
            require(options.outWidth in 1..1000 && options.outHeight in 1..1200) {"This page is too large to print."}
            val bitmap=checkNotNull(BitmapFactory.decodeFile(file.path)) {"A prepared page could not be read."}
            retained.add(bitmap)
            val page=document.startPage(PdfDocument.PageInfo.Builder(595,842,index+1).create())
            try {
                page.canvas.drawColor(Color.WHITE)
                val scale=min(547f/bitmap.width,794f/bitmap.height)
                val width=bitmap.width*scale; val height=bitmap.height*scale
                val left=(595-width)/2f; val top=(842-height)/2f
                page.canvas.drawBitmap(bitmap,null,RectF(left,top,left+width,top+height),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            } finally {document.finishPage(page)}
        }
        target.outputStream().use(document::writeTo)
    } catch(error: Exception) {
        target.delete()
        throw error
    } finally {
        document.close()
        retained.forEach {it.recycle()}
    }
}
