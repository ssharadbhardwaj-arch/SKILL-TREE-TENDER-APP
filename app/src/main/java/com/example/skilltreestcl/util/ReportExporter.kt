package com.example.skilltreestcl.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.skilltreestcl.data.BusinessRules
import com.example.skilltreestcl.data.Dashboard360Analytics
import com.example.skilltreestcl.model.AppState
import com.example.skilltreestcl.model.RfpPrepPlan
import java.io.File
import java.io.FileOutputStream
import java.time.Instant

object ReportExporter {

    private fun reportsDir(context: Context): File {
        return File(context.cacheDir, "reports").apply { mkdirs() }
    }

    fun exportExecutivePdf(
        context: Context,
        state: AppState,
        analytics: Dashboard360Analytics,
        generatedBy: String,
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#047857") }
        val whiteTitle = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val whiteSub = Paint().apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 10f
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#065F46")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        canvas.drawRect(0f, 0f, 595f, 82f, headerBg)
        canvas.drawText("Skill Tree Consulting Limited — Executive Report", 32f, 38f, whiteTitle)
        canvas.drawText(
            "Period: ${analytics.periodLabel} (${analytics.referenceMonth})  |  Generated: ${BusinessRules.formatISTDateTime(Instant.now().toString())}  |  By: $generatedBy",
            32f, 60f, whiteSub
        )

        var y = 114f
        canvas.drawText("1. Executive Scorecard", 32f, y, sectionPaint)
        y += 8f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 20f

        val metrics = listOf(
            "Total Tender Pipeline" to BusinessRules.formatCompactINR(analytics.totalPipelineValue),
            "Weighted Pipeline / Win Rate" to "${BusinessRules.formatCompactINR(analytics.weightedPipelineValue)} (${analytics.winRatePct}%)",
            "Period Income / Expense" to "${BusinessRules.formatCompactINR(analytics.periodIncome)} / ${BusinessRules.formatCompactINR(analytics.periodExpense)}",
            "Net Cashflow (Savings Rate)" to "${BusinessRules.formatCompactINR(analytics.periodNet)} (${analytics.savingsRatePct}%)",
            "EMD / PBG Exposure" to "${BusinessRules.formatCompactINR(analytics.activeEmdExposure)} / ${BusinessRules.formatCompactINR(analytics.activePbgExposure)}",
            "Project Portfolio & Health" to "${BusinessRules.formatCompactINR(analytics.projectPortfolioValue)} (${analytics.avgProjectHealth}/100)",
            "Composite Readiness & Posture" to "${analytics.compositeReadinessScore}/100 — ${analytics.riskPosture}",
            "Delayed Activities / Open Risks" to "${analytics.delayedActivitiesCount} delayed  |  ${analytics.openRisksCount} open risks",
        )
        metrics.forEach { (k, v) ->
            canvas.drawText(k, 36f, y, mutedPaint)
            canvas.drawText(v, 250f, y, bodyPaint)
            y += 18f
        }

        y += 16f
        canvas.drawText("2. Active Tenders (${state.tenders.count { !it.isDeleted }})", 32f, y, sectionPaint)
        y += 8f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 18f
        state.tenders.filter { !it.isDeleted }.take(8).forEach { t ->
            canvas.drawText("${t.tenderCode} · ${t.title.take(42)}", 36f, y, bodyPaint)
            canvas.drawText("${t.status} · ${BusinessRules.formatCompactINR(t.estimatedValue)}", 370f, y, mutedPaint)
            y += 16f
        }

        y += 16f
        canvas.drawText("3. Key Executive Insights", 32f, y, sectionPaint)
        y += 8f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 18f
        analytics.executiveInsights.take(5).forEach { ins ->
            canvas.drawText("• ${ins.title} [${ins.metric}]", 36f, y, bodyPaint)
            y += 14f
            canvas.drawText("  ${ins.detail.take(88)}", 42f, y, mutedPaint)
            y += 18f
        }

        y += 12f
        canvas.drawText("4. Strategic Recommendations", 32f, y, sectionPaint)
        y += 8f
        canvas.drawLine(32f, y, 563f, y, linePaint)
        y += 18f
        analytics.strategicRecommendations.take(4).forEach { rec ->
            canvas.drawText("[${rec.priority}] ${rec.title} — Owner: ${rec.owner}", 36f, y, bodyPaint)
            y += 14f
            canvas.drawText("  ${rec.action.take(88)}", 42f, y, mutedPaint)
            y += 18f
        }

        canvas.drawText("CONFIDENTIAL — Skill Tree Consulting Limited Internal Governance Document", 32f, 814f, mutedPaint)
        doc.finishPage(page)

        val file = File(reportsDir(context), "STCL_Executive_Report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun exportTendersAndFinanceCsv(context: Context, state: AppState): File {
        val sb = StringBuilder()
        sb.appendLine("SECTION,CODE,TITLE/DESC,CLIENT/CATEGORY,STATUS/TYPE,VALUE_INR,DATE")
        state.tenders.filter { !it.isDeleted }.forEach { t ->
            sb.appendLine("TENDER,\"${t.tenderCode}\",\"${t.title.replace("\"", "'")}\",\"${t.client.replace("\"", "'")}\",\"${t.status}\",${t.estimatedValue.toLong()},\"${t.submissionDeadline}\"")
        }
        state.emds.forEach { e ->
            sb.appendLine("EMD,\"${e.tenderCode}\",\"${e.instrumentNo}\",\"${e.bankName}\",\"${e.status}\",${e.amount.toLong()},\"${e.expiryDate}\"")
        }
        state.pbgs.forEach { p ->
            sb.appendLine("PBG,\"${p.pbgNo}\",\"${p.projectCode}\",\"${p.client}\",\"${p.status}\",${p.amount.toLong()},\"${p.extendedExpiryDate.ifBlank { p.originalExpiryDate }}\"")
        }
        state.transactions.forEach { tx ->
            sb.appendLine("FINANCE,\"${tx.relatedRef}\",\"${tx.description.replace("\"", "'")}\",\"${tx.category}\",\"${tx.type}\",${tx.amount.toLong()},\"${tx.date}\"")
        }
        val file = File(reportsDir(context), "STCL_Portfolio_Export_${System.currentTimeMillis()}.csv")
        file.writeText(sb.toString())
        return file
    }

    fun exportRfpSopText(context: Context, plan: RfpPrepPlan): File {
        val sb = StringBuilder()
        sb.appendLine("SKILL TREE CONSULTING LIMITED — PRE-BID RFP SOP & CHECKLIST")
        sb.appendLine("Tender: ${plan.tenderTitle} (${plan.referenceNo})")
        sb.appendLine("Client: ${plan.client}")
        sb.appendLine("Est. Value: ${BusinessRules.formatCompactINR(plan.estimatedValue)} | EMD: ${BusinessRules.formatCompactINR(plan.emdAmount)} | Deadline: ${plan.submissionDeadline}")
        sb.appendLine("Readiness Score: ${plan.readinessScore}%")
        sb.appendLine()
        sb.appendLine("CREDENTIALS CHECKLIST")
        plan.credentialsChecklist.forEach { c ->
            sb.appendLine("[${c.status}] ${c.category} — ${c.documentName} (${c.sourceClause}) Owner: ${c.responsibleOwner}")
        }
        sb.appendLine()
        sb.appendLine("FILING SOP")
        plan.filingSop.forEach { s ->
            sb.appendLine("${s.stepNo}. ${s.stage}: ${s.actionTitle} [${s.slaTarget}] — ${s.detailedInstruction}")
        }
        sb.appendLine()
        sb.appendLine("PRE-BID PROJECT PLAN")
        plan.projectPlan.forEach { p ->
            sb.appendLine("- ${p.phase} (${p.durationWeeks}w, Lead: ${p.leadRole}): ${p.deliverable}")
        }
        val file = File(reportsDir(context), "STCL_RFP_SOP_${plan.referenceNo.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.txt")
        file.writeText(sb.toString())
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }

    fun sharePlainText(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }
}
