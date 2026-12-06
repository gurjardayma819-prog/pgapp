package com.example.utils

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.model.FeeRecord
import com.example.ui.components.formatInr
import java.io.OutputStreamWriter

object PdfReportHelper {

    fun writeFeeReceiptPdf(context: Context, uri: Uri, record: FeeRecord): Result<Unit> {
        return runCatching {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.parseColor("#7E57C2")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 595f, 110f, headerPaint)

            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint().apply {
                color = Color.parseColor("#FCE4EC")
                textSize = 13f
            }
            canvas.drawText("Divyanshi Girls PG", 40f, 52f, titlePaint)
            canvas.drawText("Your Home Away From Home • Official Fee Receipt", 40f, 78f, subPaint)

            val labelPaint = Paint().apply {
                color = Color.parseColor("#6B5A78")
                textSize = 13f
            }
            val valuePaint = Paint().apply {
                color = Color.parseColor("#23182B")
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            var y = 160f
            fun drawLine(label: String, value: String) {
                canvas.drawText(label, 40f, y, labelPaint)
                canvas.drawText(value, 240f, y, valuePaint)
                y += 34f
            }

            drawLine("Receipt ID", record.id.ifBlank { "DIVY-${record.billingMonth}" })
            drawLine("Student Name", record.studentName)
            drawLine("Room Number", record.roomNumber)
            drawLine("Fee Category", record.parsedFeeType().label)
            drawLine("Billing Month", record.billingMonth)
            drawLine("Total Fee Due", formatInr(record.amountDue))
            drawLine("Amount Paid", formatInr(record.amountPaid))
            drawLine("Balance Remaining", formatInr(record.balanceRemaining))
            drawLine("Payment Status", record.parsedPaymentStatus().label)
            drawLine("Payment Mode", record.parsedPaymentMethod().label)
            if (record.transactionRef.isNotBlank()) {
                drawLine("Transaction / UTR Ref", record.transactionRef)
            }
            if (record.notes.isNotBlank()) {
                drawLine("Remarks", record.notes)
            }

            y += 20f
            val footerPaint = Paint().apply {
                color = Color.parseColor("#F06292")
                textSize = 12f
            }
            canvas.drawText("Generated electronically by Divyanshi Girls PG Management App", 40f, y, footerPaint)

            pdf.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                pdf.writeTo(out)
            } ?: error("Unable to open output stream")
            pdf.close()
        }
    }

    fun writeAdminSummaryPdf(
        context: Context,
        uri: Uri,
        records: List<FeeRecord>,
        monthFilter: String
    ): Result<Unit> {
        return runCatching {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.parseColor("#F06292")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 595f, 96f, headerPaint)

            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Divyanshi Girls PG - Fee Report ($monthFilter)", 32f, 52f, titlePaint)

            val rowPaint = Paint().apply {
                color = Color.parseColor("#23182B")
                textSize = 11f
            }
            val boldPaint = Paint().apply {
                color = Color.parseColor("#4527A0")
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val totalPaid = records.sumOf { it.amountPaid }
            val totalDue = records.sumOf { it.balanceRemaining }
            canvas.drawText("Total Collected: ${formatInr(totalPaid)}   |   Pending Dues: ${formatInr(totalDue)}", 32f, 128f, boldPaint)

            var y = 162f
            canvas.drawText("Student | Room | Type | Month | Paid | Due | Status", 32f, y, boldPaint)
            y += 22f

            records.take(30).forEach { r ->
                val line = "${r.studentName.take(16)} | ${r.roomNumber} | ${r.parsedFeeType().label.take(10)} | ${r.billingMonth} | ${formatInr(r.amountPaid)} | ${formatInr(r.balanceRemaining)} | ${r.paymentStatus}"
                canvas.drawText(line, 32f, y, rowPaint)
                y += 20f
            }

            pdf.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                pdf.writeTo(out)
            } ?: error("Unable to open output stream")
            pdf.close()
        }
    }

    fun writeAdminCsvReport(context: Context, uri: Uri, records: List<FeeRecord>): Result<Unit> {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                    writer.append("Student Name,Email,Room,Fee Type,Month,Amount Due,Amount Paid,Balance,Status,Method,Transaction Ref,Notes\n")
                    records.forEach { r ->
                        val row = listOf(
                            r.studentName,
                            r.studentEmail,
                            r.roomNumber,
                            r.feeType,
                            r.billingMonth,
                            r.amountDue.toString(),
                            r.amountPaid.toString(),
                            r.balanceRemaining.toString(),
                            r.paymentStatus,
                            r.paymentMethod,
                            r.transactionRef,
                            r.notes
                        ).joinToString(",") { cell ->
                            "\"${cell.replace("\"", "\"\"")}\""
                        }
                        writer.append(row).append("\n")
                    }
                }
            } ?: error("Unable to open CSV output stream")
        }
    }
}
