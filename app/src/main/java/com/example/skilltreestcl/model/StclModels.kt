package com.example.skilltreestcl.model

import kotlinx.serialization.Serializable

enum class NavSection(val route: String, val label: String, val isCore: Boolean) {
    DASHBOARD("dashboard", "Home Dashboard", true),
    RFP_PLANNER("rfp-planner", "Pre-Bid RFP & SOP", true),
    TENDERS("tenders", "Tenders", true),
    EMD("emd", "EMD Control", true),
    PBG("pbg", "PBG Lifecycle", true),
    PROJECTS("projects", "Projects & WBS", true),
    FINANCE("finance", "Financial Analysis", true),
    DOCUMENTS("documents", "Documents", true),
    REPORTS("reports", "Reports", true),
    GOALS("goals", "Quarterly Goals", false),
    NOTIFICATIONS("notifications", "Notifications", false),
    APPROVALS("approvals", "Approvals", false),
    USERS("users", "Users & Roles", false),
    INTEGRATIONS("integrations", "Integrations", false),
    AUDIT("audit", "Audit Logs", false),
    SETTINGS("settings", "Settings", false),
}

object UserRoles {
    const val SUPER_ADMIN = "Super Administrator"
    const val TENDER_ADMIN = "Tender Administrator"
    const val TENDER_MANAGER = "Tender Manager"
    const val PROJECT_MANAGER = "Project Manager"
    const val FINANCE_MANAGER = "Finance Manager"
    const val FINANCIAL_ANALYST = "Financial Analyst"
    const val OPERATIONS_USER = "Operations User"
    const val MANAGEMENT_VIEWER = "Management Viewer"
    const val AUDITOR = "Auditor"
    const val EXTERNAL_STAKEHOLDER = "External Stakeholder"

    val ALL = listOf(
        SUPER_ADMIN,
        TENDER_ADMIN,
        TENDER_MANAGER,
        PROJECT_MANAGER,
        FINANCE_MANAGER,
        FINANCIAL_ANALYST,
        OPERATIONS_USER,
        MANAGEMENT_VIEWER,
        AUDITOR,
        EXTERNAL_STAKEHOLDER,
    )
}

object TenderStatuses {
    val ALL = listOf(
        "Identified",
        "Under Review",
        "Go/No-Go Pending",
        "Approved for Participation",
        "Bid Preparation in Progress",
        "Query Submitted",
        "Pre-Bid Completed",
        "Technical Submission Ready",
        "Financial Submission Ready",
        "Submitted",
        "Technical Evaluation",
        "Financial Evaluation",
        "Negotiation",
        "Awarded",
        "Lost",
        "Cancelled",
        "Withdrawn",
        "Converted to Project",
        "Closed",
    )
}

@Serializable
data class RfpCredentialItem(
    val id: String = "",
    val category: String = "Statutory & Corporate",
    val documentName: String = "",
    val mandatory: Boolean = true,
    val sourceClause: String = "",
    val responsibleOwner: String = "",
    val status: String = "Pending",
    val remarks: String = "",
)

@Serializable
data class RfpSopStep(
    val stepNo: Int = 1,
    val stage: String = "",
    val actionTitle: String = "",
    val detailedInstruction: String = "",
    val owner: String = "",
    val slaTarget: String = "",
    val verificationArtifact: String = "",
)

@Serializable
data class RfpProjectPhasePlan(
    val phase: String = "",
    val keyActivities: String = "",
    val deliverable: String = "",
    val durationWeeks: Int = 2,
    val leadRole: String = "",
    val riskAndMitigation: String = "",
)

@Serializable
data class RfpPrepPlan(
    val id: String = "",
    val createdAt: String = "",
    val rfpFileName: String = "",
    val tenderTitle: String = "",
    val client: String = "",
    val referenceNo: String = "",
    val estimatedValue: Double = 0.0,
    val emdAmount: Double = 0.0,
    val submissionDeadline: String = "",
    val readinessScore: Int = 0,
    val eligibilitySummary: List<String> = emptyList(),
    val credentialsChecklist: List<RfpCredentialItem> = emptyList(),
    val filingSop: List<RfpSopStep> = emptyList(),
    val projectPlan: List<RfpProjectPhasePlan> = emptyList(),
    val shareCode: String = "",
    val draftStatus: String = "Draft – Pending Human Review",
    val isDemo: Boolean = false,
)

@Serializable
data class AiExtractedField(
    val label: String = "",
    val value: String = "",
    val sourceClause: String = "",
    val reviewStatus: String = "Draft – Pending Human Review",
)

@Serializable
data class ScopeOfWorkSection(
    val id: String = "",
    val index: Int = 1,
    val title: String = "",
    val content: String = "",
    val sourceClause: String = "",
    val status: String = "Draft – Pending Human Review",
    val comments: String = "",
)

@Serializable
data class TenderBudgetLine(
    val id: String = "",
    val component: String = "",
    val category: String = "Direct",
    val estimatedCost: Double = 0.0,
    val sourceRef: String = "",
    val validated: Boolean = false,
)

@Serializable
data class FinancialScenario(
    val id: String = "",
    val name: String = "Base case",
    val costMultiplier: Double = 1.0,
    val quotedAmount: Double = 0.0,
    val paymentDelayDays: Int = 45,
    val retentionPct: Double = 5.0,
    val notes: String = "",
)

@Serializable
data class Tender(
    val id: String = "",
    val tenderCode: String = "",
    val referenceNo: String = "",
    val title: String = "",
    val department: String = "",
    val client: String = "",
    val portal: String = "",
    val category: String = "",
    val sector: String = "Skill Development",
    val state: String = "",
    val district: String = "",
    val location: String = "",
    val tenderType: String = "QCBS",
    val participationType: String = "Prime Bidder",
    val consortiumType: String = "Individual",
    val publicationDate: String = "",
    val preBidDate: String = "",
    val queryDeadline: String = "",
    val submissionDeadline: String = "",
    val techOpeningDate: String = "",
    val finOpeningDate: String = "",
    val bidValidityDays: Int = 180,
    val contractDurationMonths: Int = 12,
    val owner: String = "Sharad Bhardwaj",
    val assignedTeam: List<String> = emptyList(),
    val priority: String = "High",
    val status: String = "Under Review",
    val winProbability: Int = 50,
    val goNoGoDecision: String = "Pending",
    val goNoGoApprover: String = "Managing Director",
    val participationReason: String = "",
    val rejectionReason: String = "",
    val estimatedValue: Double = 0.0,
    val quotedAmount: Double = 0.0,
    val tenderFee: Double = 0.0,
    val emdAmount: Double = 0.0,
    val pbgPercentage: Double = 5.0,
    val aiReviewState: String = "Not Run",
    val aiExtractedFields: List<AiExtractedField> = emptyList(),
    val scopeOfWork: List<ScopeOfWorkSection> = emptyList(),
    val budgetLines: List<TenderBudgetLine> = emptyList(),
    val scenarios: List<FinancialScenario> = emptyList(),
    val financeApproved: Boolean = false,
    val convertedProjectId: String = "",
    val isDemo: Boolean = false,
    val isDeleted: Boolean = false,
)

@Serializable
data class EmdRecord(
    val id: String = "",
    val tenderId: String = "",
    val tenderCode: String = "",
    val tenderTitle: String = "",
    val emdRequired: Boolean = true,
    val amount: Double = 0.0,
    val emdType: String = "Bank guarantee",
    val msmeExemption: Boolean = false,
    val msmeDetails: String = "",
    val paymentRef: String = "",
    val bankName: String = "",
    val instrumentNo: String = "",
    val issueDate: String = "",
    val submissionDate: String = "",
    val validityDate: String = "",
    val expiryDate: String = "",
    val extensionRequired: Boolean = false,
    val extensionStatus: String = "None",
    val refundEligibilityDate: String = "",
    val refundRequestDate: String = "",
    val refundReceivedDate: String = "",
    val refundAmount: Double = 0.0,
    val status: String = "Pending",
    val supportingDocRef: String = "",
    val responsiblePerson: String = "",
    val remarks: String = "",
    val isDemo: Boolean = false,
)

@Serializable
data class PbgRecord(
    val id: String = "",
    val tenderId: String = "",
    val tenderCode: String = "",
    val projectId: String = "",
    val projectCode: String = "",
    val workOrderNo: String = "",
    val client: String = "",
    val pbgRequired: Boolean = true,
    val amount: Double = 0.0,
    val percentage: Double = 5.0,
    val pbgType: String = "Bank guarantee",
    val issuingBank: String = "",
    val bankBranch: String = "",
    val pbgNo: String = "",
    val issueDate: String = "",
    val submissionDate: String = "",
    val effectiveDate: String = "",
    val originalExpiryDate: String = "",
    val claimExpiryDate: String = "",
    val extendedExpiryDate: String = "",
    val contractCompletionDate: String = "",
    val defectLiabilityMonths: Int = 6,
    val warrantyCompletionDate: String = "",
    val releaseEligibilityDate: String = "",
    val releaseRequestDate: String = "",
    val clientAckDate: String = "",
    val releaseDate: String = "",
    val status: String = "Active",
    val pbgDocRef: String = "",
    val extensionDocRef: String = "",
    val releaseLetterDraft: String = "",
    val signedReleaseLetterRef: String = "",
    val releaseProofRef: String = "",
    val clientResponse: String = "",
    val responsibleOwner: String = "",
    val remarks: String = "",
    val isDemo: Boolean = false,
)

@Serializable
data class ProjectStakeholder(
    val name: String = "",
    val role: String = "",
    val organization: String = "",
)

@Serializable
data class ProjectActivity(
    val id: String = "",
    val projectId: String = "",
    val wbsId: String = "",
    val parentTask: String = "",
    val name: String = "",
    val description: String = "",
    val phase: String = "Planning",
    val deliverable: String = "",
    val plannedStart: String = "",
    val plannedEnd: String = "",
    val actualStart: String = "",
    val actualEnd: String = "",
    val durationDays: Int = 10,
    val predecessor: String = "",
    val dependencyType: String = "FS",
    val owner: String = "",
    val supportingTeam: String = "",
    val priority: String = "High",
    val plannedPct: Int = 0,
    val actualPct: Int = 0,
    val status: String = "Not Started",
    val isMilestone: Boolean = false,
    val isCritical: Boolean = false,
    val budgetedCost: Double = 0.0,
    val actualCost: Double = 0.0,
    val delayReason: String = "",
    val correctiveAction: String = "",
    val evidenceLink: String = "",
    val remarks: String = "",
)

@Serializable
data class RiskItem(
    val id: String = "",
    val projectId: String = "",
    val title: String = "",
    val probability: String = "Medium",
    val impact: String = "Medium",
    val owner: String = "",
    val mitigation: String = "",
    val status: String = "Open",
    val isDemo: Boolean = false,
)

@Serializable
data class IssueItem(
    val id: String = "",
    val projectId: String = "",
    val title: String = "",
    val severity: String = "Medium",
    val owner: String = "",
    val dueDate: String = "",
    val resolution: String = "",
    val status: String = "Open",
    val isDemo: Boolean = false,
)

@Serializable
data class ActionItem(
    val id: String = "",
    val projectId: String = "",
    val title: String = "",
    val owner: String = "",
    val dueDate: String = "",
    val priority: String = "High",
    val status: String = "Open",
    val escalated: Boolean = false,
    val isDemo: Boolean = false,
)

@Serializable
data class Project(
    val id: String = "",
    val projectCode: String = "",
    val tenderId: String = "",
    val tenderCode: String = "",
    val name: String = "",
    val client: String = "",
    val sector: String = "Skill Development",
    val projectManager: String = "Sharad Bhardwaj",
    val team: List<String> = emptyList(),
    val contractValue: Double = 0.0,
    val budgetedCost: Double = 0.0,
    val actualCost: Double = 0.0,
    val startDate: String = "",
    val contractCompletionDate: String = "",
    val warrantyCompletionDate: String = "",
    val status: String = "On Track",
    val healthScore: Int = 80,
    val workOrderNo: String = "",
    val deliverables: List<String> = emptyList(),
    val requirements: List<String> = emptyList(),
    val stakeholders: List<ProjectStakeholder> = emptyList(),
    val isDemo: Boolean = false,
)

@Serializable
data class Transaction(
    val id: String = "",
    val date: String = "",
    val description: String = "",
    val category: String = "Office & Overheads",
    val type: String = "expense",
    val amount: Double = 0.0,
    val paymentMethod: String = "RTGS",
    val relatedRef: String = "",
    val aiCategorized: Boolean = false,
    val aiConfidence: Double = 0.0,
    val notes: String = "",
    val isDemo: Boolean = false,
)

@Serializable
data class BudgetCategory(
    val id: String = "",
    val category: String = "",
    val monthlyLimit: Double = 0.0,
    val alertThresholdPct: Int = 80,
    val isDemo: Boolean = false,
)

@Serializable
data class DocumentRecord(
    val id: String = "",
    val name: String = "",
    val category: String = "Notice Inviting Tender",
    val fileType: String = "PDF",
    val version: String = "1.0",
    val uploadDate: String = "",
    val uploadedBy: String = "",
    val approvalStatus: String = "Pending Review",
    val expiryDate: String = "",
    val confidentiality: String = "Internal",
    val relatedType: String = "Tender",
    val relatedId: String = "",
    val relatedCode: String = "",
    val checksum: String = "",
    val remarks: String = "",
    val isDemo: Boolean = false,
)

@Serializable
data class QuarterlyGoal(
    val id: String = "",
    val financialYear: String = "FY 2026-27",
    val quarter: String = "Q3",
    val category: String = "Pipeline",
    val name: String = "",
    val targetValue: Double = 0.0,
    val actualValue: Double = 0.0,
    val unit: String = "₹ Cr",
    val owner: String = "",
    val targetDate: String = "",
    val status: String = "On Track",
    val correctiveAction: String = "",
    val remarks: String = "",
    val isDemo: Boolean = false,
)

@Serializable
data class ApprovalHistoryEntry(
    val actor: String = "",
    val action: String = "",
    val timestamp: String = "",
    val note: String = "",
)

@Serializable
data class ApprovalItem(
    val id: String = "",
    val workflowType: String = "",
    val recordId: String = "",
    val recordRef: String = "",
    val recordTitle: String = "",
    val requester: String = "",
    val approver: String = "",
    val delegatedApprover: String = "",
    val level: Int = 1,
    val requestedAt: String = "",
    val decidedAt: String = "",
    val status: String = "Pending",
    val comments: String = "",
    val rejectionReason: String = "",
    val history: List<ApprovalHistoryEntry> = emptyList(),
    val isDemo: Boolean = false,
)

@Serializable
data class NotificationItem(
    val id: String = "",
    val event: String = "",
    val recordRef: String = "",
    val recordName: String = "",
    val requiredAction: String = "",
    val owner: String = "",
    val dueDate: String = "",
    val daysDelta: Int = 0,
    val priority: String = "High",
    val escalationContact: String = "",
    val read: Boolean = false,
    val channel: String = "In-App",
    val createdAt: String = "",
)

@Serializable
data class NotificationRule(
    val id: String = "",
    val event: String = "",
    val recipientRole: String = UserRoles.TENDER_MANAGER,
    val primaryRecipient: String = "",
    val ccRecipient: String = "",
    val frequency: String = "",
    val escalationLevel: Int = 1,
    val escalationRecipient: String = "",
    val active: Boolean = true,
)

@Serializable
data class WeeklyDeliveryLog(
    val recipient: String = "",
    val role: String = "",
    val sentAt: String = "",
    val status: String = "Delivered",
    val failureReason: String = "",
)

@Serializable
data class WeeklyHighlight(
    val section: String = "",
    val metric: String = "",
    val detail: String = "",
)

@Serializable
data class WeeklyReportRecord(
    val id: String = "",
    val weekLabel: String = "",
    val generatedAt: String = "",
    val scheduledTime: String = "Monday 08:00 AM",
    val timezone: String = "Asia/Kolkata",
    val generatedBy: String = "",
    val deliveryLog: List<WeeklyDeliveryLog> = emptyList(),
    val summaryHighlights: List<WeeklyHighlight> = emptyList(),
    val isDemo: Boolean = false,
)

@Serializable
data class UserAccount(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val company: String = "Skill Tree Consulting Limited",
    val department: String = "",
    val designation: String = "",
    val role: String = UserRoles.OPERATIONS_USER,
    val secondaryRole: String = "",
    val active: Boolean = true,
    val mfaEnabled: Boolean = true,
    val biometricEnrolled: Boolean = false,
    val policyAccepted: Boolean = true,
    val lastLogin: String = "",
)

@Serializable
data class WeeklyRecipient(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "",
    val active: Boolean = true,
)

@Serializable
data class IntegrationConfig(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val authMethod: String = "OAuth 2.0",
    val status: String = "Connected",
    val endpoint: String = "",
    val lastSync: String = "",
    val retryPolicy: String = "",
    val active: Boolean = true,
)

@Serializable
data class AuditLogEntry(
    val id: String = "",
    val timestamp: String = "",
    val user: String = "",
    val role: String = "",
    val device: String = "Mobile · Android",
    val recordType: String = "",
    val recordId: String = "",
    val action: String = "",
    val previousValue: String = "",
    val updatedValue: String = "",
    val reason: String = "",
)

@Serializable
data class SystemSettings(
    val currency: String = "INR",
    val exchangeRate: Double = 1.0,
    val conversionDate: String = "2026-11-24",
    val timezone: String = "Asia/Kolkata",
    val emdReminderDays: List<Int> = listOf(30, 15, 7, 3, 0),
    val pbgReminderDays: List<Int> = listOf(30, 15, 7, 3, 0),
    val weeklyReportDay: String = "Monday",
    val weeklyReportTime: String = "09:00",
    val pushNotificationsEnabled: Boolean = false,
    val dailyBudgetTipsEnabled: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val darkMode: Boolean = false,
    val weeklyRecipients: List<WeeklyRecipient> = emptyList(),
)

@Serializable
data class AppState(
    val tenders: List<Tender> = emptyList(),
    val rfpPlans: List<RfpPrepPlan> = emptyList(),
    val emds: List<EmdRecord> = emptyList(),
    val pbgs: List<PbgRecord> = emptyList(),
    val projects: List<Project> = emptyList(),
    val activities: List<ProjectActivity> = emptyList(),
    val risks: List<RiskItem> = emptyList(),
    val issues: List<IssueItem> = emptyList(),
    val actions: List<ActionItem> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<BudgetCategory> = emptyList(),
    val documents: List<DocumentRecord> = emptyList(),
    val goals: List<QuarterlyGoal> = emptyList(),
    val approvals: List<ApprovalItem> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val notificationRules: List<NotificationRule> = emptyList(),
    val weeklyReports: List<WeeklyReportRecord> = emptyList(),
    val users: List<UserAccount> = emptyList(),
    val integrations: List<IntegrationConfig> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val settings: SystemSettings = SystemSettings(),
    val lastSyncedAt: String = "",
)
