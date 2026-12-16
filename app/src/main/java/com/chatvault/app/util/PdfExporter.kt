package com.chatvault.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.chatvault.app.data.local.entity.ConversationEntity
import com.chatvault.app.data.local.entity.MessageDirection
import com.chatvault.app.data.local.entity.MessageEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    fun exportConversationToPdf(
        context: Context,
        conversation: ConversationEntity,
        messages: List<MessageEntity>
    ): File {
        val document = PdfDocument()
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 16f
            isFakeBoldText = true
        }
        val metaPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10f
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
        }
        val deletedPaint = Paint().apply {
            color = Color.RED
            textSize = 9.5f
            isFakeBoldText = true
        }

        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        canvas.drawText("ChatVault Evidence Export: ${conversation.chatTitle}", MARGIN, y, titlePaint)
        y += 18f
        canvas.drawText("Generated: ${dateFormat.format(Date())} | Total Messages: ${messages.size}", MARGIN, y, metaPaint)
        y += 24f

        for (msg in messages) {
            if (y > PAGE_HEIGHT - 60f) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN
            }

            val dirLabel = if (msg.direction == MessageDirection.OUTGOING) "Me" else msg.senderName
            val header = "[$dirLabel] • ${dateFormat.format(Date(msg.timestamp))}"
            canvas.drawText(header, MARGIN, y, metaPaint)
            y += 14f

            val lines = wrapText(msg.body, bodyPaint, PAGE_WIDTH - (MARGIN * 2))
            for (line in lines) {
                if (y > PAGE_HEIGHT - 40f) {
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = MARGIN
                }
                canvas.drawText(line, MARGIN, y, bodyPaint)
                y += 14f
            }

            if (msg.isDeletedRemotely) {
                canvas.drawText("⚠ Deleted on WhatsApp", MARGIN, y, deletedPaint)
                y += 14f
            }
            y += 8f
        }

        document.finishPage(page)

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = conversation.chatTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(exportDir, "ChatVault_${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()

        return outFile
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ChatVault PDF"))
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        for (word in words) {
            val test = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(test) <= maxWidth) {
                current = StringBuilder(test)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
