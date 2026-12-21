package com.example.skilltreestcl.data

import com.example.skilltreestcl.model.AppState
import com.example.skilltreestcl.model.EmdRecord
import com.example.skilltreestcl.model.NavSection
import com.example.skilltreestcl.model.PbgRecord
import com.example.skilltreestcl.model.Project
import com.example.skilltreestcl.model.ProjectActivity
import com.example.skilltreestcl.model.RiskItem
import com.example.skilltreestcl.model.Tender
import com.example.skilltreestcl.model.Transaction
import java.util.Locale
import kotlin.math.roundToInt

enum class DashboardPeriod(val label: String) {
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    ANNUAL("FY YTD"),
}

data class CashflowPoint(val label: String, val incomeLakhs: Float, val expenseLakhs: Float, val netLakhs: Float)
data class CategorySlice(val name: String, val lakhs: Float, val rawAmount: Double, val sharePct: Int)
data class PipelineStage(val stage: String, val count: Int, val valueCr: Float)
data class ExposureBucket(val bucket: String, val lakhs: Float)

data class ExecutiveInsight(
    val id: String,
    val category: String,
    val title: String,
    val detail: String,
    val metric: String,
    val tone: String, // positive, warning, critical, neutral
)

data class StrategicRecommendation(
    val id: String,
    val priority: String,
    val title: String,
    val action: String,
    val impact: String,
    val owner: String,
    val targetSection: NavSection,
)

data class AssessmentDimension(
    val id: String,
    val label: String,
    val score: Int,
    val status: String,
    val rationale: String,
)

data class Dashboard360Analytics(
    val referenceMonth: String,
    val periodLabel: String,
    val fyAttainmentPct: Int,
    val totalPipelineValue: Double,
    val awardedValue: Double,
    val weightedPipelineValue: Double,
    val winRatePct: Int,
    val periodIncome: Double,
    val periodExpense: Double,
    val periodNet: Double,
    val savingsRatePct: Int,
    val activeEmdExposure: Double,
    val activePbgExposure: Double,
    val totalGuaranteeExposure: Double,
    val recoverableExposure: Double,
    val projectPortfolioValue: Double,
    val projectBudgetedCost: Double,
    val projectActualCost: Double,
    val projectBurnPct: Int,
    val avgProjectHealth: Int,
    val delayedActivitiesCount: Int,
    val onTimeMilestonePct: Int,
    val pendingApprovalsCount: Int,
    val openRisksCount: Int,
    val openIssuesCount: Int,
    val overdueActionsCount: Int,
    val filteredTenders: List<Tender>,
    val filteredProjects: List<Project>,
    val filteredActivities: List<ProjectActivity>,
    val filteredEmds: List<EmdRecord>,
    val filteredPbgs: List<PbgRecord>,
    val filteredRisks: List<RiskItem>,
    val periodTransactions: List<Transaction>,
    val budgetAlerts: List<MonthlyBudgetAlert>,
    val reminders: List<ReminderEvaluation>,
    val cashflowSeries: List<CashflowPoint>,
    val categoryBreakdown: List<CategorySlice>,
    val tenderPipelineData: List<PipelineStage>,
    val exposureData: List<ExposureBucket>,
    val executiveInsights: List<ExecutiveInsight>,
    val strategicRecommendations: List<StrategicRecommendation>,
    val assessmentDimensions: List<AssessmentDimension>,
    val compositeReadinessScore: Int,
    val riskPosture: String,
)

object DashboardInsights {
    private val MONTH_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    private fun formatMonthLabel(ym: String): String {
        val parts = ym.split("-")
        if (parts.size != 2) return ym
        val idx = parts[1].toIntOrNull()?.minus(1) ?: return ym
        return "${MONTH_NAMES.getOrElse(idx) { parts[1] }} ${parts[0]}"
    }

    fun resolveReferenceMonth(transactions: List<Transaction>): String {
        val months = transactions.map { it.date.take(7) }
            .filter { it.matches(Regex("\\d{4}-\\d{2}")) }
            .distinct().sorted()
        return when {
            months.isEmpty() -> "2026-11"
            "2026-11" in months -> "2026-11"
            else -> months.last()
        }
    }

    fun compute(
        state: AppState,
        sector: String = "All",
        period: DashboardPeriod = DashboardPeriod.MONTHLY,
        search: String = "",
        referenceDate: String = "2026-11-24"
    ): Dashboard360Analytics {
        val q = search.trim().lowercase(Locale.ROOT)
        val nonDeletedTenders = state.tenders.filter { !it.isDeleted }
        val sectorTenders = if (sector == "All") nonDeletedTenders else nonDeletedTenders.filter { it.sector == sector }
        val sectorProjects = if (sector == "All") state.projects else state.projects.filter { it.sector == sector }
        val sectorTenderIds = sectorTenders.map { it.id }.toSet()
        val sectorProjectIds = sectorProjects.map { it.id }.toSet()

        val sectorActivities = if (sector == "All") state.activities else state.activities.filter { it.projectId in sectorProjectIds }
        val sectorEmds = if (sector == "All") state.emds else state.emds.filter { it.tenderId in sectorTenderIds }
        val sectorPbgs = if (sector == "All") state.pbgs else state.pbgs.filter { it.projectId in sectorProjectIds || it.tenderId in sectorTenderIds }
        val sectorRisks = if (sector == "All") state.risks else state.risks.filter { it.projectId in sectorProjectIds }

        fun match(vararg fields: String): Boolean = q.isEmpty() || fields.any { it.lowercase(Locale.ROOT).contains(q) }

        val filteredTenders = if (q.isEmpty()) sectorTenders else sectorTenders.filter { match(it.tenderCode, it.referenceNo, it.title, it.client, it.sector, it.state, it.status) }
        val filteredProjects = if (q.isEmpty()) sectorProjects else sectorProjects.filter { match(it.projectCode, it.tenderCode, it.name, it.client, it.sector, it.status) }
        val filteredEmds = if (q.isEmpty()) sectorEmds else sectorEmds.filter { match(it.tenderCode, it.tenderTitle, it.bankName, it.instrumentNo, it.status) }
        val filteredPbgs = if (q.isEmpty()) sectorPbgs else sectorPbgs.filter { match(it.pbgNo, it.projectCode, it.tenderCode, it.client, it.issuingBank, it.status) }
        val filteredActivities = sectorActivities
        val filteredRisks = sectorRisks

        val refMonth = resolveReferenceMonth(state.transactions)
        val distinctMonths = state.transactions.map { it.date.take(7) }
            .filter { it.matches(Regex("\\d{4}-\\d{2}")) }.distinct().sorted()
        val chartMonths = if (distinctMonths.isNotEmpty()) distinctMonths.takeLast(6) else listOf("2026-08", "2026-09", "2026-10", "2026-11")
        val qMonths = chartMonths.takeLast(3)

        val periodTx = state.transactions.filter { tx ->
            val ym = tx.date.take(7)
            when (period) {
                DashboardPeriod.MONTHLY -> ym == refMonth
                DashboardPeriod.QUARTERLY -> ym in qMonths
                DashboardPeriod.ANNUAL -> true
            }
        }
        val periodLabel = when (period) {
            DashboardPeriod.MONTHLY -> formatMonthLabel(refMonth)
            DashboardPeriod.QUARTERLY -> "FY27 Q3 (3M)"
            DashboardPeriod.ANNUAL -> "FY 2026-27 YTD"
        }

        val periodIncome = periodTx.filter { it.type == "income" }.sumOf { it.amount }
        val periodExpense = periodTx.filter { it.type == "expense" }.sumOf { it.amount }
        val periodNet = periodIncome - periodExpense
        val savingsRate = if (periodIncome > 0) ((periodNet / periodIncome) * 100.0).roundToInt() else 0

        val cashflowSeries = chartMonths.map { ym ->
            val inc = (state.transactions.filter { it.type == "income" && it.date.startsWith(ym) }.sumOf { it.amount } / 1e5).toFloat()
            val exp = (state.transactions.filter { it.type == "expense" && it.date.startsWith(ym) }.sumOf { it.amount } / 1e5).toFloat()
            CashflowPoint(formatMonthLabel(ym).take(3), inc, exp, inc - exp)
        }

        val catMap = mutableMapOf<String, Double>()
        periodTx.filter { it.type == "expense" }.forEach {
            catMap[it.category] = (catMap[it.category] ?: 0.0) + it.amount
        }
        val totalCatExp = catMap.values.sum()
        val categoryBreakdown = catMap.entries.map { (name, raw) ->
            CategorySlice(
                name = name,
                lakhs = (raw / 1e5).toFloat(),
                rawAmount = raw,
                sharePct = if (totalCatExp > 0) ((raw / totalCatExp) * 100.0).roundToInt() else 0
            )
        }.sortedByDescending { it.rawAmount }

        val totalPipeline = filteredTenders.sumOf { it.estimatedValue }
        val awardedTenders = filteredTenders.filter { it.status == "Awarded" || it.status == "Converted to Project" }
        val awardedValue = awardedTenders.sumOf { it.estimatedValue }
        val weightedPipeline = filteredTenders.sumOf { it.estimatedValue * it.winProbability.coerceIn(0, 100) / 100.0 }
        val winRate = if (filteredTenders.isNotEmpty()) ((awardedTenders.size.toDouble() / filteredTenders.size) * 100.0).roundToInt() else 0
        val revenueGoal = state.goals.find { it.category.equals("Revenue", true) || it.name.contains("Awarded", true) }
        val fyAttainment = if (revenueGoal != null && revenueGoal.targetValue > 0) {
            ((revenueGoal.actualValue / revenueGoal.targetValue) * 100.0).roundToInt().coerceIn(0, 100)
        } else if (totalPipeline > 0) ((awardedValue / totalPipeline) * 100.0).roundToInt().coerceIn(0, 100) else 0

        val stageLabels = mapOf(
            "Converted to Project" to "Converted",
            "Bid Preparation in Progress" to "Bid Prep",
            "Go/No-Go Pending" to "Go/No-Go",
            "Under Review" to "Review",
        )
        val stageMap = linkedMapOf<String, Pair<Int, Double>>()
        filteredTenders.forEach { t ->
            val lbl = stageLabels[t.status] ?: t.status
            val cur = stageMap[lbl] ?: (0 to 0.0)
            stageMap[lbl] = (cur.first + 1) to (cur.second + t.estimatedValue / 1e7)
        }
        val pipelineData = stageMap.map { (stage, pair) -> PipelineStage(stage, pair.first, pair.second.toFloat()) }

        val activeEmd = filteredEmds.filter { it.status !in setOf("Closed", "Refunded") }.sumOf { it.amount }
        val emdRefund = filteredEmds.filter { it.status in setOf("Refund Due", "Refund Requested") }.sumOf { it.amount }
        val activePbg = filteredPbgs.filter { it.status !in setOf("Closed", "Released") }.sumOf { it.amount }
        val pbgRelease = filteredPbgs.filter { it.status in setOf("Expiring Soon", "Release Due", "Release Requested") }.sumOf { it.amount }
        val totalGuarantee = activeEmd + activePbg
        val recoverable = emdRefund + pbgRelease

        val exposureData = listOf(
            ExposureBucket("Active EMD", (activeEmd / 1e5).toFloat()),
            ExposureBucket("EMD Refund", (emdRefund / 1e5).toFloat()),
            ExposureBucket("Active PBG", (activePbg / 1e5).toFloat()),
            ExposureBucket("PBG Release", (pbgRelease / 1e5).toFloat()),
        )

        val projValue = filteredProjects.sumOf { it.contractValue }
        val projBudget = filteredProjects.sumOf { it.budgetedCost }
        val projActual = filteredProjects.sumOf { it.actualCost }
        val projBurn = if (projBudget > 0) ((projActual / projBudget) * 100.0).roundToInt() else 0
        val avgHealth = if (filteredProjects.isNotEmpty()) filteredProjects.map { it.healthScore }.average().roundToInt() else 0
        val delayedCount = filteredActivities.count { it.status == "Delayed" || it.status == "Blocked" }
        val onTimePct = if (filteredActivities.isNotEmpty()) (((filteredActivities.size - delayedCount).toDouble() / filteredActivities.size) * 100.0).roundToInt() else 100

        val budgetAlerts = BusinessRules.evaluateMonthlyBudgetAlerts(state.transactions, state.budgets, refMonth)
        val reminders = BusinessRules.evaluateDeadlineReminders(
            filteredTenders, filteredEmds, filteredPbgs,
            state.settings.emdReminderDays, state.settings.pbgReminderDays, referenceDate
        )

        val exceeded = budgetAlerts.filter { it.level == "exceeded" }
        val warnings = budgetAlerts.filter { it.level == "warning" }
        val overdue = reminders.filter { it.daysRemaining < 0 }
        val pendingApprovals = state.approvals.count { it.status == "Pending" }
        val openRisks = filteredRisks.count { it.status != "Closed" }
        val openIssues = state.issues.count { it.status != "Resolved" }
        val overdueActions = state.actions.count { it.status == "Overdue" }
        val unapprovedAwarded = filteredTenders.filter { it.status == "Awarded" && !it.financeApproved }

        val insights = listOf(
            ExecutiveInsight(
                "ins-pipe", "Commercial",
                "Pipeline Conversion at $winRate% (${BusinessRules.formatCompactINR(awardedValue)} Won)",
                "${awardedTenders.size} of ${filteredTenders.size} tracked tenders are Awarded or Converted. Risk-weighted forecast: ${BusinessRules.formatCompactINR(weightedPipeline)}.",
                "$fyAttainment% FY27",
                if (winRate >= 35) "positive" else "warning"
            ),
            ExecutiveInsight(
                "ins-trsy", "Treasury",
                "${BusinessRules.formatCompactINR(recoverable)} Working Capital Eligible for Release",
                "${BusinessRules.formatCompactINR(totalGuarantee)} locked across EMD (${BusinessRules.formatCompactINR(activeEmd)}) & PBG (${BusinessRules.formatCompactINR(activePbg)}).",
                "${overdue.size} Overdue",
                if (overdue.isNotEmpty()) "critical" else if (recoverable > 0) "warning" else "positive"
            ),
            ExecutiveInsight(
                "ins-fin", "Finance",
                "$periodLabel Surplus ${BusinessRules.formatCompactINR(periodNet)} ($savingsRate% Margin)",
                "${exceeded.size} expense cap(s) exceeded and ${warnings.size} nearing threshold in ${formatMonthLabel(refMonth)}.",
                "${exceeded.size} Cap Breach",
                if (exceeded.isNotEmpty()) "warning" else if (periodNet >= 0) "positive" else "critical"
            ),
            ExecutiveInsight(
                "ins-del", "Delivery",
                "Portfolio Health $avgHealth/100 Across ${filteredProjects.size} Active Contracts",
                "$onTimePct% WBS activities on schedule ($delayedCount delayed/blocked) with $projBurn% budgeted cost burn.",
                "$onTimePct% On-Time",
                if (delayedCount > 0) "warning" else "positive"
            )
        )

        val recommendations = listOf(
            StrategicRecommendation(
                "rec-1", if (overdue.isNotEmpty()) "Immediate" else "High",
                "Accelerate Overdue PBG & EMD Releases",
                if (overdue.isNotEmpty()) "Escalate ${overdue.size} overdue guarantee release(s) (${overdue.first().recordRef}) to client committees."
                else "Submit release dossiers 15 days ahead of DLP/expiry dates.",
                "Unlocks up to ${BusinessRules.formatCompactINR(recoverable)}",
                "Finance & Treasury Lead", NavSection.PBG
            ),
            StrategicRecommendation(
                "rec-2", if (unapprovedAwarded.isNotEmpty()) "Immediate" else "High",
                "Clear Finance Budget Lock & Approvals",
                if (unapprovedAwarded.isNotEmpty()) "Complete Business Rule #3 Finance sign-off for ${unapprovedAwarded.joinToString { it.tenderCode }}."
                else "Clear $pendingApprovals pending Go/No-Go and bid approval(s).",
                "Protects baseline margin",
                "Finance Manager & COO", NavSection.APPROVALS
            ),
            StrategicRecommendation(
                "rec-3", if (exceeded.isNotEmpty()) "High" else "Medium",
                "Rebalance Exceeded Operating Cost Caps",
                if (exceeded.isNotEmpty()) "Enforce pre-approval on ${exceeded.joinToString { it.category }} and review pending bills."
                else "Keep monthly spend below 85% across operating heads.",
                "Lifts margin above ${maxOf(25, savingsRate + 3)}%",
                "Financial Analyst", NavSection.FINANCE
            ),
            StrategicRecommendation(
                "rec-4", if (delayedCount > 0) "High" else "Medium",
                "Unblock Delayed WBS Milestones",
                "Run weekly executive steering reviews for $delayedCount delayed task(s) and $openRisks open risk(s).",
                "Targets 95% on-time delivery",
                "Program Manager", NavSection.PROJECTS
            )
        )

        val commScore = (55 + winRate * 0.45 + if (fyAttainment >= 75) 12 else 4).roundToInt().coerceIn(40, 99)
        val finScore = (92 - exceeded.size * 10 - warnings.size * 4 + if (periodNet >= 0) 4 else -15).coerceIn(35, 99)
        val delScore = if (filteredProjects.isNotEmpty()) (avgHealth * 0.7 + onTimePct * 0.3).roundToInt().coerceIn(35, 99) else 80
        val trsScore = (90 - overdue.size * 12 - if (recoverable > 2_000_000) 8 else 3).coerceIn(35, 99)
        fun statusOf(s: Int) = if (s >= 80) "Strong" else if (s >= 68) "Watch" else "Action Required"

        val dimensions = listOf(
            AssessmentDimension("d1", "Commercial & Bid Readiness", commScore, statusOf(commScore), "$winRate% win rate · $fyAttainment% FY27 target."),
            AssessmentDimension("d2", "Financial & Budget Discipline", finScore, statusOf(finScore), "$savingsRate% margin · ${exceeded.size} breached caps."),
            AssessmentDimension("d3", "Project Delivery & WBS Health", delScore, statusOf(delScore), "$avgHealth/100 health · $delayedCount delayed tasks."),
            AssessmentDimension("d4", "Treasury & Guarantee Control", trsScore, statusOf(trsScore), "${BusinessRules.formatCompactINR(totalGuarantee)} locked · ${overdue.size} overdue."),
        )
        val composite = dimensions.map { it.score }.average().roundToInt()
        val riskPosture = when {
            composite >= 82 && overdue.isEmpty() -> "Low"
            composite >= 70 -> "Moderate"
            else -> "Elevated"
        }

        return Dashboard360Analytics(
            referenceMonth = refMonth,
            periodLabel = periodLabel,
            fyAttainmentPct = fyAttainment,
            totalPipelineValue = totalPipeline,
            awardedValue = awardedValue,
            weightedPipelineValue = weightedPipeline,
            winRatePct = winRate,
            periodIncome = periodIncome,
            periodExpense = periodExpense,
            periodNet = periodNet,
            savingsRatePct = savingsRate,
            activeEmdExposure = activeEmd,
            activePbgExposure = activePbg,
            totalGuaranteeExposure = totalGuarantee,
            recoverableExposure = recoverable,
            projectPortfolioValue = projValue,
            projectBudgetedCost = projBudget,
            projectActualCost = projActual,
            projectBurnPct = projBurn,
            avgProjectHealth = avgHealth,
            delayedActivitiesCount = delayedCount,
            onTimeMilestonePct = onTimePct,
            pendingApprovalsCount = pendingApprovals,
            openRisksCount = openRisks,
            openIssuesCount = openIssues,
            overdueActionsCount = overdueActions,
            filteredTenders = filteredTenders,
            filteredProjects = filteredProjects,
            filteredActivities = filteredActivities,
            filteredEmds = filteredEmds,
            filteredPbgs = filteredPbgs,
            filteredRisks = filteredRisks,
            periodTransactions = periodTx,
            budgetAlerts = budgetAlerts,
            reminders = reminders,
            cashflowSeries = cashflowSeries,
            categoryBreakdown = categoryBreakdown,
            tenderPipelineData = pipelineData,
            exposureData = exposureData,
            executiveInsights = insights,
            strategicRecommendations = recommendations,
            assessmentDimensions = dimensions,
            compositeReadinessScore = composite,
            riskPosture = riskPosture,
        )
    }
}
