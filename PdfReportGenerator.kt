package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.TransactionEntity
import java.io.File
import java.io.FileOutputStream
import java.util.*

data class ReportFilterCriteria(
    val fromTimestamp: Long,
    val toTimestamp: Long,
    val selectedUserId: Long? = null,
    val selectedUsername: String = "كافة الصناديق والمستخدمين",
    val selectedSources: List<String> = emptyList(), // empty = all
    val includeDeposits: Boolean = true,
    val includeCharity: Boolean = true,
    val includeExpenseVouchers: Boolean = true,
    val includePostedOnly: Boolean = false,
    val includeArchivedWithoutData: Boolean = true
)

data class ReportSummaryData(
    val totalDepositsYer: Double,
    val totalExpenseVouchersYer: Double,
    val totalCharityYer: Double,
    val netBalanceYer: Double,
    val sourceBreakdown: Map<String, Double>,
    val filteredTransactions: List<TransactionEntity>
)

object PdfReportGenerator {

    fun calculateSummary(
        transactions: List<TransactionEntity>,
        criteria: ReportFilterCriteria
    ): ReportSummaryData {
        val filtered = transactions.filter { tx ->
            val inTime = tx.timestamp in criteria.fromTimestamp..criteria.toTimestamp
            val inUser = criteria.selectedUserId == null || tx.createdByUserId == criteria.selectedUserId
            val inSource = criteria.selectedSources.isEmpty() || criteria.selectedSources.contains(tx.sourceName)
            val inPosted = !criteria.includePostedOnly || tx.isPosted
            val inData = criteria.includeArchivedWithoutData || tx.hasData

            val inType = when (tx.type) {
                "DEPOSIT" -> criteria.includeDeposits
                "EXPENSE_VOUCHER" -> criteria.includeExpenseVouchers
                "CHARITY" -> criteria.includeCharity
                else -> true
            }

            inTime && inUser && inSource && inPosted && inData && inType
        }

        var totalDeposits = 0.0
        var totalExpense = 0.0
        var totalCharity = 0.0
        val breakdown = mutableMapOf<String, Double>()

        for (tx in filtered) {
            when (tx.type) {
                "DEPOSIT" -> {
                    totalDeposits += tx.amountYer
                    breakdown[tx.sourceName] = (breakdown[tx.sourceName] ?: 0.0) + tx.amountYer
                    if (tx.expenseVoucherAmountYer > 0) {
                        totalExpense += tx.expenseVoucherAmountYer
                    }
                }
                "EXPENSE_VOUCHER" -> {
                    totalExpense += Math.abs(tx.amountYer)
                }
                "CHARITY" -> {
                    totalCharity += Math.abs(tx.amountYer)
                }
            }
        }

        val net = totalDeposits - totalExpense - totalCharity

        return ReportSummaryData(
            totalDepositsYer = totalDeposits,
            totalExpenseVouchersYer = totalExpense,
            totalCharityYer = totalCharity,
            netBalanceYer = net,
            sourceBreakdown = breakdown,
            filteredTransactions = filtered
        )
    }

    fun generatePdfReport(
        context: Context,
        criteria: ReportFilterCriteria,
        summary: ReportSummaryData
    ): File? {
        val pdfDoc = PdfDocument()
        val pageWidth = 595 // A4 standard width (points)
        val pageHeight = 842 // A4 standard height (points)
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDoc.startPage(pageInfo)
        val canvas = page.canvas

        val emeraldPaint = Paint().apply {
            color = Color.rgb(13, 105, 70) // #0D6946
            isAntiAlias = true
        }

        val goldPaint = Paint().apply {
            color = Color.rgb(212, 175, 55) // #D4AF37
            strokeWidth = 3f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        val textPaint = Paint().apply {
            color = Color.rgb(25, 28, 26)
            textSize = 11f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }

        val headerTitlePaint = Paint().apply {
            color = Color.rgb(13, 105, 70)
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }

        val subtitlePaint = Paint().apply {
            color = Color.rgb(112, 121, 115)
            textSize = 10f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }

        val boldPaint = Paint().apply {
            color = Color.rgb(13, 105, 70)
            textSize = 11f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }

        // Draw Luxury Border
        canvas.drawRect(15f, 15f, (pageWidth - 15).toFloat(), (pageHeight - 15).toFloat(), goldPaint)

        // Draw Header Banner
        val bannerRect = RectF(20f, 20f, (pageWidth - 20).toFloat(), 85f)
        val bgPaint = Paint().apply {
            color = Color.rgb(240, 248, 243)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(bannerRect, 8f, 8f, bgPaint)

        canvas.drawText("التقرير المالي للإيداعات وسندات الصرف والصدقات", (pageWidth / 2).toFloat(), 50f, headerTitlePaint)
        canvas.drawText("نظام إدارة الإشعارات والمصارفة الآلية بالريال اليمني", (pageWidth / 2).toFloat(), 70f, subtitlePaint)

        // Filter details
        var currentY = 105f
        canvas.drawText("الفترة: من ${SmsParser.formatDateTime(criteria.fromTimestamp)} إلى ${SmsParser.formatDateTime(criteria.toTimestamp)}", (pageWidth - 30).toFloat(), currentY, textPaint)
        currentY += 16f
        canvas.drawText("الصندوق / المستخدم: ${criteria.selectedUsername}", (pageWidth - 30).toFloat(), currentY, textPaint)
        currentY += 16f
        canvas.drawText("تاريخ التوليد: ${SmsParser.formatDateTime(System.currentTimeMillis())}", (pageWidth - 30).toFloat(), currentY, textPaint)

        // Financial Summary Box
        currentY += 20f
        val summaryBox = RectF(30f, currentY, (pageWidth - 30).toFloat(), currentY + 75f)
        val summaryBg = Paint().apply {
            color = Color.rgb(245, 245, 240)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(summaryBox, 6f, 6f, summaryBg)

        val colWidth = (pageWidth - 60) / 4f
        val startX = (pageWidth - 30).toFloat()

        // 4 Columns: إجمالي الإيداعات | سندات الصرف | الصدقات | صافي الصندوق
        canvas.drawText("إجمالي الإيداعات", startX - (colWidth * 0.1f), currentY + 22f, boldPaint)
        canvas.drawText("${SmsParser.formatNumber(summary.totalDepositsYer)} ر.ي", startX - (colWidth * 0.1f), currentY + 45f, textPaint)

        canvas.drawText("سندات الصرف", startX - (colWidth * 1.1f), currentY + 22f, boldPaint)
        canvas.drawText("${SmsParser.formatNumber(summary.totalExpenseVouchersYer)} ر.ي", startX - (colWidth * 1.1f), currentY + 45f, textPaint)

        canvas.drawText("الصدقات المباركة", startX - (colWidth * 2.1f), currentY + 22f, boldPaint)
        canvas.drawText("${SmsParser.formatNumber(summary.totalCharityYer)} ر.ي", startX - (colWidth * 2.1f), currentY + 45f, textPaint)

        val netPaint = Paint().apply {
            color = Color.rgb(13, 105, 70)
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("صافي الصندوق", startX - (colWidth * 3.1f), currentY + 22f, netPaint)
        canvas.drawText("${SmsParser.formatNumber(summary.netBalanceYer)} ر.ي", startX - (colWidth * 3.1f), currentY + 45f, netPaint)

        currentY += 95f

        // Monitored Entity Breakdown
        if (summary.sourceBreakdown.isNotEmpty()) {
            canvas.drawText("تفصيل إجمالي الإيداعات حسب جهة الاتصال / البنك:", (pageWidth - 30).toFloat(), currentY, boldPaint)
            currentY += 15f
            for ((source, amt) in summary.sourceBreakdown) {
                canvas.drawText("• $source: ${SmsParser.formatNumber(amt)} ر.ي", (pageWidth - 45).toFloat(), currentY, textPaint)
                currentY += 14f
            }
            currentY += 10f
        }

        // Table Header
        val tableHeaderRect = RectF(30f, currentY, (pageWidth - 30).toFloat(), currentY + 24f)
        canvas.drawRect(tableHeaderRect, emeraldPaint)

        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }

        canvas.drawText("الجهة / المصدر", (pageWidth - 40).toFloat(), currentY + 16f, headerTextPaint)
        canvas.drawText("المبلغ والعملة", (pageWidth - 140).toFloat(), currentY + 16f, headerTextPaint)
        canvas.drawText("الصافي (ر.ي)", (pageWidth - 230).toFloat(), currentY + 16f, headerTextPaint)
        canvas.drawText("رقم الفاتورة", (pageWidth - 320).toFloat(), currentY + 16f, headerTextPaint)
        canvas.drawText("المستخدم", (pageWidth - 400).toFloat(), currentY + 16f, headerTextPaint)
        canvas.drawText("الوقت", (pageWidth - 480).toFloat(), currentY + 16f, headerTextPaint)

        currentY += 28f

        val rowPaint = Paint().apply {
            color = Color.rgb(30, 30, 30)
            textSize = 8.5f
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }

        val rowBgAlt = Paint().apply {
            color = Color.rgb(248, 250, 248)
            style = Paint.Style.FILL
        }

        // Render up to 18 rows on single page or compact
        for ((index, tx) in summary.filteredTransactions.take(18).withIndex()) {
            if (currentY > pageHeight - 85f) break

            if (index % 2 == 1) {
                canvas.drawRect(RectF(30f, currentY - 10f, (pageWidth - 30).toFloat(), currentY + 8f), rowBgAlt)
            }

            val sourceText = tx.sourceName.take(15)
            val origText = "${SmsParser.formatNumber(tx.originalAmount)} ${tx.originalCurrency}"
            val yerText = "${SmsParser.formatNumber(tx.amountYer)} ر.ي"
            val invText = if (tx.invoiceNumbers.isNotBlank()) tx.invoiceNumbers.take(14) else "بدون بيانات"
            val userText = tx.createdByUsername.take(12)
            val timeText = SmsParser.formatTimeOnly(tx.timestamp)

            canvas.drawText(sourceText, (pageWidth - 40).toFloat(), currentY, rowPaint)
            canvas.drawText(origText, (pageWidth - 140).toFloat(), currentY, rowPaint)
            canvas.drawText(yerText, (pageWidth - 230).toFloat(), currentY, rowPaint)
            canvas.drawText(invText, (pageWidth - 320).toFloat(), currentY, rowPaint)
            canvas.drawText(userText, (pageWidth - 400).toFloat(), currentY, rowPaint)
            canvas.drawText(timeText, (pageWidth - 480).toFloat(), currentY, rowPaint)

            currentY += 18f
        }

        // Pinned Developer Signature in Footer
        val footerY = (pageHeight - 35).toFloat()
        val signaturePaint = Paint().apply {
            color = Color.rgb(13, 105, 70)
            textSize = 11f
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        val linePaint = Paint().apply {
            color = Color.rgb(212, 175, 55)
            strokeWidth = 1f
        }
        canvas.drawLine(40f, footerY - 15f, (pageWidth - 40).toFloat(), footerY - 15f, linePaint)
        canvas.drawText("✍️ هذا البرنامج إعداد وتطوير د كهلان مجمل", (pageWidth / 2).toFloat(), footerY, signaturePaint)

        pdfDoc.finishPage(page)

        return try {
            val file = File(context.cacheDir, "Financial_Report_${System.currentTimeMillis()}.pdf")
            val outputStream = FileOutputStream(file)
            pdfDoc.writeTo(outputStream)
            outputStream.flush()
            outputStream.close()
            pdfDoc.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDoc.close()
            null
        }
    }

    fun shareOrOpenPdf(context: Context, pdfFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "تقرير الإيداعات والعمليات المالية - د كهلان مجمل")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "مشاركة أو فتح تقرير PDF")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
