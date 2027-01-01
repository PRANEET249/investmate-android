package com.investmate.app.data.reports

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.domain.analytics.CategoryAllocation
import com.investmate.app.domain.analytics.PortfolioSummary
import com.investmate.app.domain.reports.CsvReportBuilder
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExportManager {

    private fun reportsDir(context: Context): File {
        return File(context.cacheDir, "reports").apply {
            if (!exists()) mkdirs()
        }
    }

    private fun safeName(workspaceName: String): String {
        return workspaceName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Workspace" }
    }

    fun generateCsvFile(
        context: Context,
        workspaceName: String,
        summary: PortfolioSummary,
        investments: List<InvestmentEntity>,
        liabilities: List<LiabilityEntity>,
        goals: List<GoalEntity>
    ): File {
        val csv = CsvReportBuilder.buildWorkspaceStatementCsv(
            workspaceName = workspaceName,
            summary = summary,
            investments = investments,
            liabilities = liabilities,
            goals = goals
        )
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(reportsDir(context), "InvestMate_${safeName(workspaceName)}_$stamp.csv")
        file.writeText(csv, Charsets.UTF_8)
        return file
    }

    fun generatePdfFile(
        context: Context,
        workspaceName: String,
        summary: PortfolioSummary,
        allocations: List<CategoryAllocation>,
        investments: List<InvestmentEntity>,
        liabilities: List<LiabilityEntity>,
        goals: List<GoalEntity>
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val headerBgPaint = Paint().apply { color = Color.rgb(15, 23, 42) }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10.5f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }

        // Executive Header Band
        canvas.drawRect(0f, 0f, 595f, 88f, headerBgPaint)
        canvas.drawText("InvestMate Financial Statement", 36f, 40f, titlePaint)
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        canvas.drawText("Workspace: $workspaceName   |   Generated: $dateStr", 36f, 64f, subtitlePaint)

        var y = 118f

        // Net Worth Summary Section
        canvas.drawText("1. Portfolio & Net Worth Summary", 36f, y, sectionPaint)
        y += 18f
        canvas.drawText("Net Worth: Rs. ${String.format(Locale.US, "%,.0f", summary.netWorth)}", 36f, y, bodyPaint)
        canvas.drawText("Total Assets: Rs. ${String.format(Locale.US, "%,.0f", summary.totalCurrentAssets)}", 295f, y, bodyPaint)
        y += 16f
        canvas.drawText("Total Invested: Rs. ${String.format(Locale.US, "%,.0f", summary.totalInvested)}", 36f, y, bodyPaint)
        canvas.drawText("Total Liabilities: Rs. ${String.format(Locale.US, "%,.0f", summary.totalLiabilities)}", 295f, y, bodyPaint)
        y += 16f
        canvas.drawText(
            "Unrealized Gain/Loss: Rs. ${String.format(Locale.US, "%+,.0f", summary.totalAbsoluteGain)} (${String.format(Locale.US, "%+.1f", summary.totalGainPercent)}%)",
            36f,
            y,
            bodyPaint
        )
        canvas.drawText(
            "Diversification Score: ${summary.diversificationScore}/100",
            295f,
            y,
            bodyPaint
        )
        y += 14f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 22f

        // Asset Allocation Section
        canvas.drawText("2. Asset Allocation Breakdown", 36f, y, sectionPaint)
        y += 18f
        if (allocations.isEmpty()) {
            canvas.drawText("No active investments recorded.", 36f, y, mutedPaint)
            y += 16f
        } else {
            allocations.take(8).forEach { alloc ->
                canvas.drawText(
                    "${alloc.category}: Rs. ${String.format(Locale.US, "%,.0f", alloc.currentValue)} (${String.format(Locale.US, "%.1f", alloc.allocationPercent)}%) | Gain: ${String.format(Locale.US, "%+.1f", alloc.gainPercent)}%",
                    36f,
                    y,
                    bodyPaint
                )
                y += 15f
            }
        }
        y += 6f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 22f

        // Investments List
        canvas.drawText("3. Holdings (${investments.size})", 36f, y, sectionPaint)
        y += 18f
        investments.take(10).forEach { inv ->
            if (y < 760f) {
                canvas.drawText(
                    "- ${inv.name} [${inv.category}]: Invested Rs. ${String.format(Locale.US, "%,.0f", inv.investedAmount)} -> Current Rs. ${String.format(Locale.US, "%,.0f", inv.currentValue)}",
                    36f,
                    y,
                    bodyPaint
                )
                y += 15f
            }
        }
        y += 8f

        // Liabilities List
        if (y < 720f) {
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 22f
            canvas.drawText("4. Loans & Liabilities (${liabilities.size})", 36f, y, sectionPaint)
            y += 18f
            if (liabilities.isEmpty()) {
                canvas.drawText("No active liabilities recorded.", 36f, y, mutedPaint)
                y += 15f
            } else {
                liabilities.take(6).forEach { loan ->
                    if (y < 760f) {
                        canvas.drawText(
                            "- ${loan.name} [${loan.category}]: Outstanding Rs. ${String.format(Locale.US, "%,.0f", loan.outstandingAmount)} | EMI Rs. ${String.format(Locale.US, "%,.0f", loan.monthlyEmi)}/mo",
                            36f,
                            y,
                            bodyPaint
                        )
                        y += 15f
                    }
                }
            }
        }

        // Goals Progress
        if (y < 720f) {
            y += 8f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 22f
            canvas.drawText("5. Financial Goals (${goals.size})", 36f, y, sectionPaint)
            y += 18f
            goals.take(6).forEach { goal ->
                if (y < 780f) {
                    val pct = if (goal.targetAmount > 0.0) (goal.currentAmount / goal.targetAmount) * 100.0 else 0.0
                    canvas.drawText(
                        "- ${goal.title}: Rs. ${String.format(Locale.US, "%,.0f", goal.currentAmount)} / Rs. ${String.format(Locale.US, "%,.0f", goal.targetAmount)} (${String.format(Locale.US, "%.0f", pct)}%)",
                        36f,
                        y,
                        bodyPaint
                    )
                    y += 15f
                }
            }
        }

        // Footer Disclaimer
        canvas.drawLine(36f, 804f, 559f, 804f, linePaint)
        canvas.drawText(
            "Generated offline by InvestMate. For personal financial tracking & informational review only.",
            36f,
            820f,
            mutedPaint
        )

        document.finishPage(page)

        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(reportsDir(context), "InvestMate_${safeName(workspaceName)}_$stamp.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}