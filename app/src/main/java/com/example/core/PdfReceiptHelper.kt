package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.PaymentRecord
import java.io.File
import java.io.FileOutputStream

object PdfReceiptHelper {

    fun generateAndShareReceipt(
        context: Context,
        gymName: String,
        gymCity: String,
        gymPhone: String,
        payment: PaymentRecord,
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val safeReceipt = payment.receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "CrazyClub_${safeReceipt}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.parseColor("#101010") }
        val cardPaint = Paint().apply { color = Color.parseColor("#1A1917") }
        val goldPaint = Paint().apply { color = Color.parseColor("#D7AD4B"); isAntiAlias = true }
        val goldStroke = Paint().apply {
            color = Color.parseColor("#D7AD4B")
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        val ivoryPaint = Paint().apply {
            color = Color.parseColor("#F5F1E8")
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#A59D8D")
            isAntiAlias = true
        }

        // Matte Black canvas
        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        // Outer gold border frame
        canvas.drawRoundRect(RectF(28f, 28f, 567f, 814f), 18f, 18f, goldStroke)

        // Header brand bar
        goldPaint.textSize = 26f
        goldPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("CRAZY CLUB", 56f, 86f, goldPaint)

        ivoryPaint.textSize = 18f
        ivoryPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(gymName, 56f, 114f, ivoryPaint)

        mutedPaint.textSize = 12f
        canvas.drawText("$gymCity  •  $gymPhone", 56f, 134f, mutedPaint)

        // Receipt pill badge
        val badgeRect = RectF(405f, 62f, 539f, 94f)
        canvas.drawRoundRect(badgeRect, 14f, 14f, goldPaint)
        val darkText = Paint().apply {
            color = Color.parseColor("#141108")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("OFFICIAL RECEIPT", badgeRect.centerX(), badgeRect.centerY() + 4f, darkText)

        // Divider
        canvas.drawLine(56f, 158f, 539f, 158f, goldStroke)

        // Details Card
        canvas.drawRoundRect(RectF(56f, 186f, 539f, 446f), 14f, 14f, cardPaint)

        fun drawRow(label: String, value: String, y: Float, highlight: Boolean = false) {
            mutedPaint.textSize = 13f
            canvas.drawText(label, 80f, y, mutedPaint)
            val valPaint = if (highlight) goldPaint else ivoryPaint
            valPaint.textSize = if (highlight) 20f else 14f
            valPaint.typeface = Typeface.create(
                Typeface.DEFAULT,
                if (highlight) Typeface.BOLD else Typeface.NORMAL
            )
            valPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(value, 515f, y, valPaint)
            valPaint.textAlign = Paint.Align.LEFT
        }

        drawRow("Receipt Number", payment.receiptNo, 226f)
        drawRow("Payment Date", FormatUtils.formatDate(payment.paidEpochMs), 262f)
        drawRow("Member Name", payment.memberName, 298f)
        drawRow("Membership Plan", payment.planName, 334f)
        drawRow("Payment Method", payment.paymentMethod, 370f)
        drawRow("Status", payment.status, 406f)

        // Amount Highlight Box
        canvas.drawRoundRect(RectF(56f, 468f, 539f, 542f), 14f, 14f, cardPaint)
        canvas.drawRoundRect(RectF(56f, 468f, 539f, 542f), 14f, 14f, goldStroke)
        mutedPaint.textSize = 13f
        canvas.drawText("TOTAL PAID (INR)", 80f, 510f, mutedPaint)
        goldPaint.textSize = 28f
        goldPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(FormatUtils.formatInr(payment.amountInr), 515f, 514f, goldPaint)
        goldPaint.textAlign = Paint.Align.LEFT

        // Verification QR Code
        val qrContent = "CC|${payment.receiptNo}|${payment.memberName}|${payment.amountInr}|${payment.status}"
        val matrix = QrCodeGenerator.encode(qrContent)
        val qrSize = 136f
        val qrLeft = 56f
        val qrTop = 582f
        val whiteBg = Paint().apply { color = Color.WHITE }
        val blackMod = Paint().apply { color = Color.parseColor("#101010") }
        canvas.drawRoundRect(RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), 10f, 10f, whiteBg)
        val pad = 10f
        val cell = (qrSize - pad * 2) / matrix.size
        for (r in matrix.indices) {
            for (c in matrix[r].indices) {
                if (matrix[r][c]) {
                    canvas.drawRect(
                        qrLeft + pad + c * cell,
                        qrTop + pad + r * cell,
                        qrLeft + pad + (c + 1) * cell,
                        qrTop + pad + (r + 1) * cell,
                        blackMod
                    )
                }
            }
        }

        // Reference notes beside QR
        ivoryPaint.textSize = 13f
        ivoryPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Verified Digital Receipt", 214f, 616f, ivoryPaint)
        mutedPaint.textSize = 12f
        canvas.drawText("Ref ID: ${payment.transactionRef.ifBlank { payment.receiptNo }}", 214f, 642f, mutedPaint)
        canvas.drawText("Scan QR to verify authenticity at reception.", 214f, 664f, mutedPaint)
        canvas.drawText("Thank you for training with $gymName!", 214f, 694f, goldPaint.apply { textSize = 13f })

        // Footer
        mutedPaint.textSize = 10f
        mutedPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(
            "Generated by Crazy Club Multi-Gym SaaS  •  This is a computer-generated receipt.",
            297.5f,
            786f,
            mutedPaint
        )

        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Receipt ${payment.receiptNo} - $gymName")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share PDF Receipt").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }
}
