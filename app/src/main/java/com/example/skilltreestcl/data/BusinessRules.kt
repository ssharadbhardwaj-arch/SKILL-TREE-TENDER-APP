package com.example.skilltreestcl.data

import com.example.skilltreestcl.model.BudgetCategory
import com.example.skilltreestcl.model.DocumentRecord
import com.example.skilltreestcl.model.EmdRecord
import com.example.skilltreestcl.model.NavSection
import com.example.skilltreestcl.model.PbgRecord
import com.example.skilltreestcl.model.Project
import com.example.skilltreestcl.model.ProjectActivity
import com.example.skilltreestcl.model.Tender
import com.example.skilltreestcl.model.TenderBudgetLine
import com.example.skilltreestcl.model.Transaction
import com.example.skilltreestcl.model.UserRoles
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Currency
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class RuleCheckResult(val allowed: Boolean, val reason: String = "", val missingDocs: List<String> = emptyList())

data class ReminderEvaluation(
    val id: String,
    val entityType: String,
    val recordRef: String,
    val title: String,
    val dueDate: String,
    val daysRemaining: Long,
    val severity: String,
    val message: String,
)

data class MonthlyBudgetAlert(
    val category: String,
    val spent: Double,
    val limit: Double,
    val utilizationPct: Double,
    val level: String,
    val tip: String,
)

data class TenderFinancials(
    val estimatedCost: Double,
    val grossMargin: Double,
    val grossMarginPct: Double,
    val pbgExposure: Double,
    val workingCapitalReq: Double,
    val breakEvenPct: Double,
    val financialRiskScore: Int,
)

data class ActivityMetrics(
    val delayDays: Long,
    val costVariance: Double,
    val scheduleVariancePct: Int,
)

object BusinessRules {
    const val SUPER_ADMIN_EMAIL = "ssharadbhardwaj@gmail.com"
    private val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    private val DATE_DISPLAY: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)
    private val DATETIME_DISPLAY: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH)

    val ROLE_VISIBLE_SECTIONS: Map<String, List<NavSection>> = mapOf(
        UserRoles.SUPER_ADMIN to NavSection.entries,
        UserRoles.TENDER_ADMIN to listOf(
            NavSection.DASHBOARD, NavSection.RFP_PLANNER, NavSection.TENDERS,
            NavSection.EMD, NavSection.PBG, NavSection.DOCUMENTS,
            NavSection.APPROVALS, NavSection.NOTIFICATIONS, NavSection.REPORTS
        ),
        UserRoles.TENDER_MANAGER to listOf(
            NavSection.DASHBOARD, NavSection.RFP_PLANNER, NavSection.TENDERS,
            NavSection.EMD, NavSection.DOCUMENTS, NavSection.NOTIFICATIONS
        ),
        UserRoles.PROJECT_MANAGER to listOf(
            NavSection.DASHBOARD, NavSection.PROJECTS, NavSection.PBG,
            NavSection.DOCUMENTS, NavSection.GOALS, NavSection.NOTIFICATIONS, NavSection.REPORTS
        ),
        UserRoles.FINANCE_MANAGER to listOf(
            NavSection.DASHBOARD, NavSection.FINANCE, NavSection.EMD,
            NavSection.PBG, NavSection.APPROVALS, NavSection.REPORTS, NavSection.NOTIFICATIONS
        ),
        UserRoles.FINANCIAL_ANALYST to listOf(NavSection.DASHBOARD, NavSection.FINANCE, NavSection.REPORTS),
        UserRoles.OPERATIONS_USER to listOf(
            NavSection.DASHBOARD, NavSection.RFP_PLANNER, NavSection.TENDERS,
            NavSection.PROJECTS, NavSection.DOCUMENTS, NavSection.NOTIFICATIONS
        ),
        UserRoles.MANAGEMENT_VIEWER to listOf(NavSection.DASHBOARD, NavSection.REPORTS, NavSection.GOALS),
        UserRoles.AUDITOR to listOf(NavSection.DASHBOARD, NavSection.REPORTS, NavSection.AUDIT, NavSection.DOCUMENTS),
        UserRoles.EXTERNAL_STAKEHOLDER to listOf(NavSection.DASHBOARD, NavSection.PROJECTS, NavSection.REPORTS),
    )

    val ROLE_PERMISSIONS: Map<String, Set<String>> = mapOf(
        UserRoles.SUPER_ADMIN to setOf("view", "create", "edit", "delete", "approve", "reject", "assign", "upload", "download", "export", "share", "close", "reopen", "configure", "financeApprove"),
        UserRoles.TENDER_ADMIN to setOf("view", "create", "edit", "approve", "reject", "assign", "upload", "download", "export", "close"),
        UserRoles.TENDER_MANAGER to setOf("view", "create", "edit", "upload", "download", "export"),
        UserRoles.PROJECT_MANAGER to setOf("view", "create", "edit", "assign", "upload", "download", "export", "close"),
        UserRoles.FINANCE_MANAGER to setOf("view", "create", "edit", "approve", "reject", "download", "export", "close", "financeApprove"),
        UserRoles.FINANCIAL_ANALYST to setOf("view", "create", "download", "export"),
        UserRoles.OPERATIONS_USER to setOf("view", "edit", "upload", "download"),
        UserRoles.MANAGEMENT_VIEWER to setOf("view", "download", "export"),
        UserRoles.AUDITOR to setOf("view", "download", "export"),
        UserRoles.EXTERNAL_STAKEHOLDER to setOf("view"),
    )

    fun hasPermission(role: String, action: String): Boolean {
        return ROLE_PERMISSIONS[role]?.contains(action) == true
    }

    fun getVisibleSectionsForRole(role: String): List<NavSection> {
        return ROLE_VISIBLE_SECTIONS[role] ?: listOf(NavSection.DASHBOARD)
    }

    fun isSuperAdminEmail(email: String?): Boolean {
        return email?.trim()?.lowercase(Locale.ROOT) == SUPER_ADMIN_EMAIL
    }

    fun formatCompactINR(amount: Double): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val sign = if (safe < 0) "-" else ""
        val absVal = abs(safe)
        return when {
            absVal >= 1e7 -> String.format(Locale.ENGLISH, "%s₹%.2f Cr", sign, absVal / 1e7)
            absVal >= 1e5 -> String.format(Locale.ENGLISH, "%s₹%.2f L", sign, absVal / 1e5)
            else -> {
                val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                    maximumFractionDigits = 0
                }
                "$sign₹${nf.format(absVal.roundToLong())}"
            }
        }
    }

    fun formatCurrency(amountInInr: Double, currencyCode: String = "INR", exchangeRate: Double = 1.0): String {
        val safe = if (amountInInr.isFinite()) amountInInr else 0.0
        val rate = if (currencyCode == "INR" || exchangeRate <= 0.0) 1.0 else exchangeRate
        val converted = safe / rate
        val locale = if (currencyCode == "INR") Locale("en", "IN") else Locale.US
        return try {
            NumberFormat.getCurrencyInstance(locale).apply {
                currency = Currency.getInstance(currencyCode)
                maximumFractionDigits = if (abs(converted) >= 100000) 0 else 2
            }.format(converted)
        } catch (_: Exception) {
            formatCompactINR(safe)
        }
    }

    fun formatISTDate(dateInput: String): String {
        if (dateInput.isBlank()) return "—"
        return try {
            val localDate = LocalDate.parse(dateInput.take(10))
            localDate.format(DATE_DISPLAY)
        } catch (_: Exception) {
            try {
                Instant.parse(dateInput).atZone(IST_ZONE).toLocalDate().format(DATE_DISPLAY)
            } catch (_: Exception) {
                dateInput
            }
        }
    }

    fun formatISTDateTime(isoInput: String): String {
        if (isoInput.isBlank()) return "—"
        return try {
            Instant.parse(isoInput).atZone(IST_ZONE).format(DATETIME_DISPLAY) + " IST"
        } catch (_: Exception) {
            isoInput
        }
    }

    fun daysBetween(fromIso: String, toIso: String): Long {
        return try {
            val a = LocalDate.parse(fromIso.take(10))
            val b = LocalDate.parse(toIso.take(10))
            ChronoUnit.DAYS.between(a, b)
        } catch (_: Exception) {
            0L
        }
    }

    fun calculatePbgReleaseEligibilityDate(contractCompletionDate: String, defectLiabilityMonths: Int): String {
        return try {
            LocalDate.parse(contractCompletionDate.take(10))
                .plusMonths(defectLiabilityMonths.toLong())
                .toString()
        } catch (_: Exception) {
            contractCompletionDate
        }
    }

    // Business Rule 1: Mandatory document validation before submission
    fun canSubmitTender(tender: Tender, documents: List<DocumentRecord>): RuleCheckResult {
        val related = documents.filter { it.relatedId == tender.id }
            .map { it.category.lowercase(Locale.ROOT) }.toSet()
        val mandatory = listOf("Notice Inviting Tender", "Technical proposal", "Financial proposal")
        val missing = mandatory.filter { it.lowercase(Locale.ROOT) !in related }
        return if (missing.isEmpty()) RuleCheckResult(true)
        else RuleCheckResult(
            allowed = false,
            reason = "Business Rule #1: Missing mandatory documents (${missing.joinToString(", ")}).",
            missingDocs = missing
        )
    }

    // Business Rule 2: Only Awarded tenders can be converted to projects
    fun canConvertTenderToProject(tender: Tender, role: String): RuleCheckResult {
        if (!hasPermission(role, "create") && !hasPermission(role, "approve")) {
            return RuleCheckResult(false, "Your current role ($role) cannot convert tenders.")
        }
        if (tender.status != "Awarded") {
            return RuleCheckResult(false, "Business Rule #2: Tender status must be \"Awarded\" before conversion (current: \"${tender.status}\").")
        }
        if (tender.convertedProjectId.isNotBlank()) {
            return RuleCheckResult(false, "This tender has already been converted into project ${tender.convertedProjectId}.")
        }
        return RuleCheckResult(true)
    }

    // Business Rule 5: PBG closure requires release proof
    fun canClosePbg(pbg: PbgRecord, proofRef: String? = null): RuleCheckResult {
        val eff = (proofRef ?: pbg.releaseProofRef).trim()
        return if (eff.length >= 3) RuleCheckResult(true)
        else RuleCheckResult(false, "Business Rule #5: PBG closure requires a release proof reference (bank cancellation / client advice).")
    }

    // Business Rule 6: EMD closure requires refund proof, MSME exemption, or authorized note
    fun canCloseEmd(emd: EmdRecord, closureNote: String? = null): RuleCheckResult {
        val hasRefund = emd.refundReceivedDate.isNotBlank() && emd.refundAmount > 0
        val hasExemption = emd.msmeExemption && emd.msmeDetails.trim().length > 2
        val hasReason = (closureNote ?: emd.remarks).trim().length >= 8
        return if (hasRefund || hasExemption || hasReason) RuleCheckResult(true)
        else RuleCheckResult(false, "Business Rule #6: EMD closure requires refund proof, MSME exemption proof, or an authorized reason (min 8 chars).")
    }

    // Business Rule 14: Active PBGs block full financial closure
    fun getActivePbgsBlockingClosure(projectId: String, pbgs: List<PbgRecord>): List<PbgRecord> {
        return pbgs.filter {
            it.projectId == projectId && it.status !in listOf("Released", "Closed", "Not Required")
        }
    }

    fun calculateTenderFinancials(
        budgetLines: List<TenderBudgetLine>,
        quotedAmount: Double,
        emdAmount: Double,
        pbgPercentage: Double,
        costMultiplier: Double = 1.0
    ): TenderFinancials {
        val estimatedCost = (budgetLines.sumOf { it.estimatedCost } * costMultiplier).roundToLong().toDouble()
        val grossMargin = quotedAmount - estimatedCost
        val grossMarginPct = if (quotedAmount > 0) ((grossMargin / quotedAmount) * 100.0) else 0.0
        val pbgExposure = ((quotedAmount * pbgPercentage) / 100.0).roundToLong().toDouble()
        val workingCapitalReq = (estimatedCost * 0.28 + emdAmount + pbgExposure * 0.15).roundToLong().toDouble()
        val breakEvenPct = if (quotedAmount > 0) (estimatedCost / quotedAmount) * 100.0 else 100.0
        val riskScore = when {
            grossMarginPct < 10.0 -> 82
            grossMarginPct < 18.0 -> 48
            else -> 22
        }
        return TenderFinancials(estimatedCost, grossMargin, grossMarginPct, pbgExposure, workingCapitalReq, breakEvenPct, riskScore)
    }

    fun calculateActivityMetrics(activity: ProjectActivity, referenceDateIso: String): ActivityMetrics {
        val compareEnd = when {
            activity.actualEnd.isNotBlank() -> activity.actualEnd
            activity.status == "Completed" -> activity.plannedEnd
            else -> referenceDateIso
        }
        val delayDays = maxOf(0L, daysBetween(activity.plannedEnd, compareEnd))
        return ActivityMetrics(
            delayDays = delayDays,
            costVariance = activity.budgetedCost - activity.actualCost,
            scheduleVariancePct = activity.actualPct - activity.plannedPct,
        )
    }

    fun evaluateDeadlineReminders(
        tenders: List<Tender>,
        emds: List<EmdRecord>,
        pbgs: List<PbgRecord>,
        emdIntervals: List<Int>,
        pbgIntervals: List<Int>,
        referenceDateIso: String = "2026-11-24"
    ): List<ReminderEvaluation> {
        val alerts = mutableListOf<ReminderEvaluation>()
        val closedTenderStatuses = setOf("Awarded", "Lost", "Cancelled", "Withdrawn", "Converted to Project", "Closed")

        tenders.filter { !it.isDeleted && it.status !in closedTenderStatuses }.forEach { t ->
            val diff = daysBetween(referenceDateIso, t.submissionDeadline)
            if (diff <= 30) {
                alerts.add(
                    ReminderEvaluation(
                        id = "rem-tnd-${t.id}",
                        entityType = "Tender",
                        recordRef = t.tenderCode,
                        title = t.title,
                        dueDate = t.submissionDeadline,
                        daysRemaining = diff,
                        severity = when {
                            diff <= 3 -> "Critical"
                            diff <= 7 -> "High"
                            else -> "Medium"
                        },
                        message = when {
                            diff < 0 -> "Submission overdue by ${abs(diff)} day(s)"
                            diff == 0L -> "Tender submission due today"
                            else -> "Submission due in $diff day(s)"
                        }
                    )
                )
            }
        }

        val maxEmd = maxOf(emdIntervals.maxOrNull() ?: 30, 30)
        emds.filter { it.status !in setOf("Refunded", "Closed", "Not Required", "Forfeited") }.forEach { e ->
            val diff = daysBetween(referenceDateIso, e.expiryDate)
            if (diff <= maxEmd) {
                alerts.add(
                    ReminderEvaluation(
                        id = "rem-emd-${e.id}",
                        entityType = "EMD",
                        recordRef = e.instrumentNo.ifBlank { e.tenderCode },
                        title = "EMD (${e.tenderCode}) — ${e.bankName}",
                        dueDate = e.expiryDate,
                        daysRemaining = diff,
                        severity = when {
                            diff <= 3 -> "Critical"
                            diff <= 15 -> "High"
                            else -> "Medium"
                        },
                        message = when {
                            diff < 0 -> "EMD expired ${abs(diff)} day(s) ago — daily escalation"
                            diff == 0L -> "EMD expiry / refund due today"
                            else -> "EMD expiry in $diff day(s)"
                        }
                    )
                )
            }
        }

        val maxPbg = maxOf(pbgIntervals.maxOrNull() ?: 30, 30)
        pbgs.filter { it.status !in setOf("Released", "Closed", "Not Required") }.forEach { p ->
            val diff = daysBetween(referenceDateIso, p.releaseEligibilityDate)
            if (diff <= maxPbg) {
                alerts.add(
                    ReminderEvaluation(
                        id = "rem-pbg-${p.id}",
                        entityType = "PBG",
                        recordRef = p.pbgNo,
                        title = "PBG Release (${p.projectCode.ifBlank { p.tenderCode }}) — ${p.client}",
                        dueDate = p.releaseEligibilityDate,
                        daysRemaining = diff,
                        severity = when {
                            diff <= 3 -> "Critical"
                            diff <= 15 -> "High"
                            else -> "Medium"
                        },
                        message = when {
                            diff < 0 -> "PBG release overdue by ${abs(diff)} day(s) — 7d escalation"
                            diff == 0L -> "Eligible for release today — submit request letter"
                            else -> "PBG release eligible in $diff day(s)"
                        }
                    )
                )
            }
        }
        return alerts.sortedBy { it.daysRemaining }
    }

    fun evaluateMonthlyBudgetAlerts(
        transactions: List<Transaction>,
        budgets: List<BudgetCategory>,
        monthPrefix: String
    ): List<MonthlyBudgetAlert> {
        val spentMap = mutableMapOf<String, Double>()
        transactions.filter { it.type == "expense" && (monthPrefix.isBlank() || it.date.startsWith(monthPrefix)) }
            .forEach { tx ->
                spentMap[tx.category] = (spentMap[tx.category] ?: 0.0) + tx.amount
            }
        return budgets.map { b ->
            val spent = spentMap[b.category] ?: 0.0
            val util = if (b.monthlyLimit > 0) (spent / b.monthlyLimit) * 100.0 else 0.0
            val level = when {
                util >= 100.0 -> "exceeded"
                util >= b.alertThresholdPct -> "warning"
                else -> "ok"
            }
            val tip = when (level) {
                "exceeded" -> "Exceeded ${b.category} budget by ${formatCompactINR(spent - b.monthlyLimit)}. Defer non-critical spend."
                "warning" -> "${b.category} reached ${String.format(Locale.ENGLISH, "%.1f", util)}% (${formatCompactINR(b.monthlyLimit - spent)} left)."
                else -> "Spending in ${b.category} is healthy at ${String.format(Locale.ENGLISH, "%.1f", util)}% of cap."
            }
            MonthlyBudgetAlert(b.category, spent, b.monthlyLimit, util, level, tip)
        }
    }

    fun generatePbgReleaseLetterDraft(pbg: PbgRecord, tender: Tender?, project: Project?): String {
        val todayStr = formatISTDate(LocalDate.now(IST_ZONE).toString())
        return """
Date: $todayStr

To,
The Authorized Signatory / Procurement Head,
${pbg.client}

Subject: Request for Release of Performance Bank Guarantee No. ${pbg.pbgNo} (Amount: ${formatCurrency(pbg.amount)})

Reference:
- Tender Reference: ${tender?.referenceNo ?: pbg.tenderCode}
- Work Order / PO No.: ${pbg.workOrderNo}
- Project Name: ${project?.name ?: tender?.title ?: pbg.projectCode}

Dear Sir / Madam,

With reference to the above-mentioned contract executed by Skill Tree Consulting Limited, we confirm that all contractual obligations, deliverables, and Defect Liability / Warranty Period requirements (completed on ${formatISTDate(pbg.warrantyCompletionDate)}) have been fulfilled in accordance with the Work Order.

Accordingly, the Performance Bank Guarantee issued on our behalf is eligible for release as of ${formatISTDate(pbg.releaseEligibilityDate)}:
- PBG Number: ${pbg.pbgNo}
- Issuing Bank & Branch: ${pbg.issuingBank}, ${pbg.bankBranch}
- PBG Amount: ${formatCurrency(pbg.amount)} (${pbg.percentage}% of contract value)
- Issue Date: ${formatISTDate(pbg.issueDate)}
- Expiry Date: ${formatISTDate(pbg.extendedExpiryDate.ifBlank { pbg.originalExpiryDate })}

We kindly request you to issue the formal PBG Release / No-Claim Certificate and return the original Bank Guarantee instrument directly to ${pbg.issuingBank} with a copy marked to Skill Tree Consulting Limited.

Thanking you for your continued partnership.

Yours faithfully,
For Skill Tree Consulting Limited

${pbg.responsibleOwner}
Operations & Commercial Team
Skill Tree Consulting Limited
        """.trimIndent()
    }
}
