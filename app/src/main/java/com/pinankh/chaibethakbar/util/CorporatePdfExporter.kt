package com.pinankh.chaibethakbar.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.pinankh.chaibethakbar.model.CorporateCustomer
import java.io.File
import java.io.FileOutputStream

object CorporatePdfExporter {

    fun generateAccountStatementPdf(
        context: Context,
        customer: CorporateCustomer,
        statement: StatementPeriodResult
    ): File? {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size in points
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint().apply {
            textSize = 12f
            color = android.graphics.Color.BLACK
        }

        val titlePaint = Paint().apply {
            textSize = 18f
            isFakeBoldText = true
            color = android.graphics.Color.rgb(180, 80, 0) // Amber / Brown theme
        }

        val boldPaint = Paint().apply {
            textSize = 12f
            isFakeBoldText = true
            color = android.graphics.Color.BLACK
        }

        var yPos = 40f
        canvas.drawText("CHAI BETHAK BAR - CORPORATE STATEMENT", 40f, yPos, titlePaint)
        yPos += 25f

        paint.textSize = 10f
        canvas.drawText("Company: ${customer.companyName}", 40f, yPos, boldPaint)
        yPos += 15f
        canvas.drawText("Address: ${customer.billingAddress.ifBlank { customer.deliveryAddress }}", 40f, yPos, paint)
        yPos += 15f
        if (customer.gstin.isNotBlank()) {
            canvas.drawText("GSTIN: ${customer.gstin}", 40f, yPos, paint)
            yPos += 15f
        }
        canvas.drawText("Statement Period: ${statement.startDate} to ${statement.endDate}", 40f, yPos, paint)
        yPos += 25f

        // Summary Box
        canvas.drawText("Opening Balance: ${statement.openingBalancePaise.toRupees()}", 40f, yPos, paint)
        yPos += 15f
        canvas.drawText("Total Debits (Deliveries): ${statement.totalDebitPaise.toRupees()}", 40f, yPos, paint)
        yPos += 15f
        canvas.drawText("Total Credits (Payments): ${statement.totalCreditPaise.toRupees()}", 40f, yPos, paint)
        yPos += 15f
        canvas.drawText("Closing Balance: ${statement.closingBalancePaise.toRupees()}", 40f, yPos, boldPaint)
        yPos += 30f

        // Table Header
        canvas.drawText("Date", 40f, yPos, boldPaint)
        canvas.drawText("Description", 130f, yPos, boldPaint)
        canvas.drawText("Debit", 370f, yPos, boldPaint)
        canvas.drawText("Credit", 445f, yPos, boldPaint)
        canvas.drawText("Balance", 510f, yPos, boldPaint)
        yPos += 8f
        canvas.drawLine(40f, yPos, 555f, yPos, paint)
        yPos += 15f

        // Table Rows
        paint.textSize = 9f
        for (item in statement.periodEntries) {
            if (yPos > 780f) {
                break
            }
            val entry = item.entry
            canvas.drawText(entry.entryDate, 40f, yPos, paint)
            val desc = "${entry.entryType}: ${entry.notes}".take(35)
            canvas.drawText(desc, 130f, yPos, paint)
            val debitStr = if (entry.debitPaise > 0) entry.debitPaise.toRupees() else "-"
            val creditStr = if (entry.creditPaise > 0) entry.creditPaise.toRupees() else "-"
            canvas.drawText(debitStr, 370f, yPos, paint)
            canvas.drawText(creditStr, 445f, yPos, paint)
            canvas.drawText(item.runningBalancePaise.toRupees(), 510f, yPos, paint)
            yPos += 18f
        }

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Statement_${customer.companyName.take(5)}_${statement.endDate}.pdf")
        try {
            pdfDocument.writeTo(FileOutputStream(file))
            pdfDocument.close()
            return file
        } catch (_: Exception) {
            pdfDocument.close()
            return null
        }
    }

    fun sharePdf(context: Context, pdfFile: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Account Statement PDF"))
    }
}
