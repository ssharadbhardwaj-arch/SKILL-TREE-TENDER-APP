package com.example.skilltreestcl.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.skilltreestcl.data.AiRepository
import com.example.skilltreestcl.data.BusinessRules
import com.example.skilltreestcl.data.Dashboard360Analytics
import com.example.skilltreestcl.data.DashboardInsights
import com.example.skilltreestcl.data.DashboardPeriod
import com.example.skilltreestcl.data.ExecutiveSynthesisResult
import com.example.skilltreestcl.data.ExpenseCategorizationResult
import com.example.skilltreestcl.data.RuleCheckResult
import com.example.skilltreestcl.data.SeedData
import com.example.skilltreestcl.data.WorkspaceRepository
import com.example.skilltreestcl.model.ActionItem
import com.example.skilltreestcl.model.AppState
import com.example.skilltreestcl.model.ApprovalHistoryEntry
import com.example.skilltreestcl.model.AuditLogEntry
import com.example.skilltreestcl.model.BudgetCategory
import com.example.skilltreestcl.model.DocumentRecord
import com.example.skilltreestcl.model.EmdRecord
import com.example.skilltreestcl.model.IssueItem
import com.example.skilltreestcl.model.NavSection
import com.example.skilltreestcl.model.PbgRecord
import com.example.skilltreestcl.model.Project
import com.example.skilltreestcl.model.ProjectActivity
import com.example.skilltreestcl.model.QuarterlyGoal
import com.example.skilltreestcl.model.RfpPrepPlan
import com.example.skilltreestcl.model.RiskItem
import com.example.skilltreestcl.model.SystemSettings
import com.example.skilltreestcl.model.Tender
import com.example.skilltreestcl.model.Transaction
import com.example.skilltreestcl.model.UserAccount
import com.example.skilltreestcl.model.UserRoles
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val label: String) : SyncStatus
    data class Offline(val message: String) : SyncStatus
}

data class ToastMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isError: Boolean = false,
)

data class StclUiState(
    val appState: AppState = SeedData.createInitialState(),
    val activeSection: NavSection = NavSection.DASHBOARD,
    val activeRole: String = UserRoles.SUPER_ADMIN,
    val globalSearch: String = "",
    val dashboardPeriod: DashboardPeriod = DashboardPeriod.MONTHLY,
    val dashboardSector: String = "All",
    val aiBusy: Boolean = false,
    val aiStatusLabel: String = "",
    val lastAiTip: String = "",
    val executiveSynthesis: ExecutiveSynthesisResult? = null,
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val toast: ToastMessage? = null,
    val biometricLocked: Boolean = false,
    val showQuickAdd: Boolean = false,
    val showEnterprise360: Boolean = false,
    val isLoadingInitial: Boolean = true,
) {
    val visibleSections: List<NavSection>
        get() = BusinessRules.getVisibleSectionsForRole(activeRole)

    val analytics: Dashboard360Analytics
        get() = DashboardInsights.compute(
            state = appState,
            sector = dashboardSector,
            period = dashboardPeriod,
            search = globalSearch,
        )
}

class StclViewModel(
    private val workspaceRepo: WorkspaceRepository,
    private val aiRepo: AiRepository,
    private val firebaseUser: FirebaseUser,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        StclUiState(
            activeRole = if (BusinessRules.isSuperAdminEmail(firebaseUser.email) && firebaseUser.isEmailVerified) {
                UserRoles.SUPER_ADMIN
            } else {
                UserRoles.OPERATIONS_USER
            }
        )
    )
    val uiState: StateFlow<StclUiState> = _uiState.asStateFlow()

    val actorName: String
        get() = firebaseUser.displayName?.takeIf { it.isNotBlank() }
            ?: firebaseUser.email?.substringBefore('@')
            ?: "Sharad Bhardwaj"

    val actorEmail: String
        get() = firebaseUser.email.orEmpty()

    private var saveJob: Job? = null
    private var hasReceivedServerData = false

    init {
        viewModelScope.launch {
            val cached = workspaceRepo.loadLocalCache()
            if (cached != null) {
                _uiState.value = _uiState.value.copy(
                    appState = cached,
                    biometricLocked = cached.settings.biometricLockEnabled,
                    isLoadingInitial = false,
                )
            }
            workspaceRepo.ensureUserProfile(
                user = firebaseUser,
                darkMode = _uiState.value.appState.settings.darkMode,
                biometricEnabled = _uiState.value.appState.settings.biometricLockEnabled,
            )
            workspaceRepo.observeWorkspace().collect { snapshot ->
                if (snapshot != null) {
                    hasReceivedServerData = true
                    _uiState.value = _uiState.value.copy(
                        appState = snapshot.state,
                        isLoadingInitial = false,
                        syncStatus = if (snapshot.fromCache) {
                            SyncStatus.Offline("Cached locally")
                        } else {
                            SyncStatus.Synced("Cloud synced")
                        },
                    )
                    workspaceRepo.saveLocalCache(snapshot.state)
                } else if (!hasReceivedServerData) {
                    val seed = cached ?: SeedData.createInitialState()
                    _uiState.value = _uiState.value.copy(
                        appState = seed,
                        isLoadingInitial = false,
                    )
                    // Seed initial cloud workspace for first-time user
                    persistNow(seed)
                }
            }
        }
    }

    fun showToast(text: String, isError: Boolean = false) {
        _uiState.value = _uiState.value.copy(toast = ToastMessage(text = text, isError = isError))
    }

    fun dismissToast() {
        _uiState.value = _uiState.value.copy(toast = null)
    }

    fun navigateTo(section: NavSection) {
        val visible = _uiState.value.visibleSections
        val target = if (section in visible) section else NavSection.DASHBOARD
        _uiState.value = _uiState.value.copy(activeSection = target)
    }

    fun setActiveRole(role: String) {
        val visible = BusinessRules.getVisibleSectionsForRole(role)
        val nextSection = if (_uiState.value.activeSection in visible) _uiState.value.activeSection else NavSection.DASHBOARD
        _uiState.value = _uiState.value.copy(activeRole = role, activeSection = nextSection)
        showToast("Switched view perspective to $role")
    }

    fun setGlobalSearch(query: String) {
        _uiState.value = _uiState.value.copy(globalSearch = query)
    }

    fun setDashboardPeriod(period: DashboardPeriod) {
        _uiState.value = _uiState.value.copy(dashboardPeriod = period)
    }

    fun setDashboardSector(sector: String) {
        _uiState.value = _uiState.value.copy(dashboardSector = sector)
    }

    fun setShowQuickAdd(show: Boolean) {
        _uiState.value = _uiState.value.copy(showQuickAdd = show)
    }

    fun setShowEnterprise360(show: Boolean) {
        _uiState.value = _uiState.value.copy(showEnterprise360 = show)
    }

    fun setBiometricLocked(locked: Boolean) {
        _uiState.value = _uiState.value.copy(biometricLocked = locked)
    }

    private fun withAudit(
        state: AppState,
        recordType: String,
        recordId: String,
        action: String,
        prev: String = "",
        updated: String = "",
        reason: String = "",
    ): AppState {
        val entry = AuditLogEntry(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            timestamp = Instant.now().toString(),
            user = actorName,
            role = _uiState.value.activeRole,
            device = "Mobile · Android",
            recordType = recordType,
            recordId = recordId,
            action = action,
            previousValue = prev,
            updatedValue = updated,
            reason = reason,
        )
        return state.copy(auditLogs = listOf(entry) + state.auditLogs.take(99))
    }

    private fun mutateState(transform: (AppState) -> AppState) {
        val next = transform(_uiState.value.appState).copy(
            lastSyncedAt = Instant.now().toString()
        )
        _uiState.value = _uiState.value.copy(appState = next, syncStatus = SyncStatus.Syncing)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            workspaceRepo.saveLocalCache(next)
            delay(450L)
            persistNow(next)
        }
    }

    private suspend fun persistNow(state: AppState) {
        _uiState.value = _uiState.value.copy(syncStatus = SyncStatus.Syncing)
        val result = workspaceRepo.saveWorkspace(state)
        _uiState.value = _uiState.value.copy(
            syncStatus = if (result.isSuccess) {
                SyncStatus.Synced("Cloud synced")
            } else {
                SyncStatus.Offline("Saved offline")
            }
        )
    }

    fun forceCloudSync() {
        viewModelScope.launch {
            persistNow(_uiState.value.appState)
            showToast("Workspace synced with Firebase Cloud")
        }
    }

    fun resetDemoData() {
        val seed = SeedData.createInitialState().copy(
            settings = _uiState.value.appState.settings.copy(
                darkMode = _uiState.value.appState.settings.darkMode,
            )
        )
        mutateState { withAudit(seed, "System", "workspace", "Reset demo seed data") }
        showToast("Demo dataset restored")
    }

    fun updateSettings(transform: (SystemSettings) -> SystemSettings) {
        mutateState { st ->
            val updated = transform(st.settings)
            st.copy(settings = updated)
        }
        viewModelScope.launch {
            workspaceRepo.ensureUserProfile(
                firebaseUser,
                _uiState.value.appState.settings.darkMode,
                _uiState.value.appState.settings.biometricLockEnabled,
            )
        }
    }

    fun toggleDarkMode() {
        updateSettings { it.copy(darkMode = !it.darkMode) }
    }

    // --- Tenders ---
    fun addTender(tender: Tender) {
        mutateState { st ->
            withAudit(
                st.copy(tenders = listOf(tender) + st.tenders),
                "Tender", tender.tenderCode, "Created Tender", "", tender.title
            )
        }
        showToast("Tender ${tender.tenderCode} added")
    }

    fun updateTenderStatus(tenderId: String, newStatus: String, reason: String = ""): RuleCheckResult {
        val st = _uiState.value.appState
        val target = st.tenders.find { it.id == tenderId }
            ?: return RuleCheckResult(false, "Tender not found")
        if (newStatus == "Submitted") {
            val check = BusinessRules.canSubmitTender(target, st.documents)
            if (!check.allowed) {
                showToast(check.reason, isError = true)
                return check
            }
        }
        mutateState { cur ->
            val updated = cur.tenders.map {
                if (it.id == tenderId) it.copy(status = newStatus) else it
            }
            withAudit(cur.copy(tenders = updated), "Tender", target.tenderCode, "Status Change", target.status, newStatus, reason)
        }
        showToast("Updated ${target.tenderCode} → $newStatus")
        return RuleCheckResult(true)
    }

    fun updateTenderDeadline(tenderId: String, newDeadline: String, reason: String) {
        val target = _uiState.value.appState.tenders.find { it.id == tenderId } ?: return
        mutateState { cur ->
            val updated = cur.tenders.map {
                if (it.id == tenderId) it.copy(submissionDeadline = newDeadline) else it
            }
            withAudit(cur.copy(tenders = updated), "Tender", target.tenderCode, "Deadline Revised", target.submissionDeadline, newDeadline, reason)
        }
        showToast("Deadline revised for ${target.tenderCode}")
    }

    fun softDeleteTender(tenderId: String, restore: Boolean = false) {
        val target = _uiState.value.appState.tenders.find { it.id == tenderId } ?: return
        mutateState { cur ->
            val updated = cur.tenders.map {
                if (it.id == tenderId) it.copy(isDeleted = !restore) else it
            }
            withAudit(cur.copy(tenders = updated), "Tender", target.tenderCode, if (restore) "Restored" else "Soft Deleted")
        }
        showToast(if (restore) "${target.tenderCode} restored" else "${target.tenderCode} moved to archive")
    }

    fun convertTenderToProject(tenderId: String): RuleCheckResult {
        val st = _uiState.value.appState
        val tender = st.tenders.find { it.id == tenderId }
            ?: return RuleCheckResult(false, "Tender not found")
        val check = BusinessRules.canConvertTenderToProject(tender, _uiState.value.activeRole)
        if (!check.allowed) {
            showToast(check.reason, isError = true)
            return check
        }
        val newProjId = "prj-${UUID.randomUUID().toString().take(8)}"
        val newProjCode = "STCL-PRJ-2026-${String.format("%03d", st.projects.size + 1)}"
        val proj = Project(
            id = newProjId,
            projectCode = newProjCode,
            tenderId = tender.id,
            tenderCode = tender.tenderCode,
            name = tender.title,
            client = tender.client,
            sector = tender.sector,
            projectManager = tender.owner,
            team = tender.assignedTeam.ifEmpty { listOf(actorName) },
            contractValue = tender.quotedAmount.takeIf { it > 0 } ?: tender.estimatedValue,
            budgetedCost = (tender.quotedAmount.takeIf { it > 0 } ?: tender.estimatedValue) * 0.82,
            actualCost = 0.0,
            startDate = LocalDate.now().toString(),
            contractCompletionDate = LocalDate.now().plusMonths(tender.contractDurationMonths.toLong().coerceAtLeast(3)).toString(),
            warrantyCompletionDate = LocalDate.now().plusMonths(tender.contractDurationMonths.toLong().coerceAtLeast(3) + 6).toString(),
            status = "On Track",
            healthScore = 85,
            workOrderNo = "WO-PENDING-${tender.tenderCode.takeLast(3)}",
            isDemo = false,
        )
        mutateState { cur ->
            val updatedTenders = cur.tenders.map {
                if (it.id == tenderId) it.copy(status = "Converted to Project", convertedProjectId = newProjCode) else it
            }
            withAudit(
                cur.copy(tenders = updatedTenders, projects = listOf(proj) + cur.projects),
                "Project", newProjCode, "Converted from Awarded Tender", tender.tenderCode, newProjCode
            )
        }
        showToast("Created project $newProjCode")
        return RuleCheckResult(true)
    }

    fun toggleBudgetLineValidated(tenderId: String, lineId: String) {
        mutateState { cur ->
            val updated = cur.tenders.map { t ->
                if (t.id == tenderId) {
                    t.copy(budgetLines = t.budgetLines.map { l ->
                        if (l.id == lineId) l.copy(validated = !l.validated) else l
                    })
                } else t
            }
            cur.copy(tenders = updated)
        }
    }

    fun approveTenderFinance(tenderId: String) {
        mutateState { cur ->
            val updated = cur.tenders.map {
                if (it.id == tenderId) it.copy(financeApproved = true) else it
            }
            withAudit(cur.copy(tenders = updated), "Tender", tenderId, "Finance Approved")
        }
        showToast("Tender financials approved")
    }

    // --- RFP Plans ---
    fun toggleRfpCredentialStatus(planId: String, credId: String) {
        mutateState { cur ->
            val plans = cur.rfpPlans.map { plan ->
                if (plan.id == planId) {
                    val updatedList = plan.credentialsChecklist.map { item ->
                        if (item.id == credId) {
                            val next = when (item.status) {
                                "Pending" -> "In Progress"
                                "In Progress" -> "Ready"
                                else -> "Pending"
                            }
                            item.copy(status = next)
                        } else item
                    }
                    val readyCount = updatedList.count { it.status == "Ready" }
                    val score = if (updatedList.isNotEmpty()) ((readyCount.toDouble() / updatedList.size) * 100).toInt() else 0
                    plan.copy(credentialsChecklist = updatedList, readinessScore = score)
                } else plan
            }
            cur.copy(rfpPlans = plans)
        }
    }

    // --- EMD / PBG ---
    fun closeEmd(emdId: String, closureNote: String): RuleCheckResult {
        val target = _uiState.value.appState.emds.find { it.id == emdId }
            ?: return RuleCheckResult(false, "EMD not found")
        val check = BusinessRules.canCloseEmd(target, closureNote)
        if (!check.allowed) {
            showToast(check.reason, isError = true)
            return check
        }
        mutateState { cur ->
            val updated = cur.emds.map {
                if (it.id == emdId) it.copy(status = "Closed", remarks = closureNote.ifBlank { it.remarks }) else it
            }
            withAudit(cur.copy(emds = updated), "EMD", target.tenderCode, "Closed EMD", target.status, "Closed", closureNote)
        }
        showToast("EMD ${target.instrumentNo} closed")
        return RuleCheckResult(true)
    }

    fun markEmdRefundRequested(emdId: String) {
        mutateState { cur ->
            val updated = cur.emds.map {
                if (it.id == emdId) it.copy(status = "Refund Requested", refundRequestDate = LocalDate.now().toString()) else it
            }
            withAudit(cur.copy(emds = updated), "EMD", emdId, "Refund Requested")
        }
        showToast("Refund request recorded")
    }

    fun closePbg(pbgId: String, releaseProofRef: String): RuleCheckResult {
        val target = _uiState.value.appState.pbgs.find { it.id == pbgId }
            ?: return RuleCheckResult(false, "PBG not found")
        val check = BusinessRules.canClosePbg(target, releaseProofRef)
        if (!check.allowed) {
            showToast(check.reason, isError = true)
            return check
        }
        mutateState { cur ->
            val updated = cur.pbgs.map {
                if (it.id == pbgId) it.copy(
                    status = "Released",
                    releaseProofRef = releaseProofRef.trim(),
                    releaseDate = LocalDate.now().toString(),
                ) else it
            }
            withAudit(cur.copy(pbgs = updated), "PBG", target.pbgNo, "Released & Closed", target.status, "Released", releaseProofRef)
        }
        showToast("PBG ${target.pbgNo} released & closed")
        return RuleCheckResult(true)
    }

    fun savePbgReleaseLetter(pbgId: String, letter: String) {
        mutateState { cur ->
            val updated = cur.pbgs.map {
                if (it.id == pbgId) it.copy(
                    releaseLetterDraft = letter,
                    releaseRequestDate = it.releaseRequestDate.ifBlank { LocalDate.now().toString() },
                    status = if (it.status == "Active" || it.status == "Due for Release") "Release Requested" else it.status,
                ) else it
            }
            withAudit(cur.copy(pbgs = updated), "PBG", pbgId, "Release Letter Generated")
        }
        showToast("PBG Release Request Letter saved")
    }

    // --- Projects & WBS ---
    fun updateActivityProgress(activityId: String, actualPct: Int) {
        mutateState { cur ->
            val updated = cur.activities.map { a ->
                if (a.id == activityId) {
                    val status = when {
                        actualPct >= 100 -> "Completed"
                        actualPct > 0 && actualPct < a.plannedPct - 10 -> "Delayed"
                        actualPct > 0 -> "In Progress"
                        else -> "Not Started"
                    }
                    a.copy(actualPct = actualPct.coerceIn(0, 100), status = status)
                } else a
            }
            cur.copy(activities = updated)
        }
    }

    fun attemptProjectClosure(projectId: String): RuleCheckResult {
        val st = _uiState.value.appState
        val blocking = BusinessRules.getActivePbgsBlockingClosure(projectId, st.pbgs)
        if (blocking.isNotEmpty()) {
            val msg = "Business Rule #14: ${blocking.size} active PBG(s) (${blocking.joinToString { it.pbgNo }}) block full financial closure."
            showToast(msg, isError = true)
            return RuleCheckResult(false, msg)
        }
        mutateState { cur ->
            val updated = cur.projects.map {
                if (it.id == projectId) it.copy(status = "Closed") else it
            }
            withAudit(cur.copy(projects = updated), "Project", projectId, "Project Closed")
        }
        showToast("Project closed successfully")
        return RuleCheckResult(true)
    }

    fun addRisk(risk: RiskItem) {
        mutateState { st -> st.copy(risks = listOf(risk) + st.risks) }
        showToast("Risk logged")
    }

    fun toggleActionStatus(actionId: String) {
        mutateState { st ->
            st.copy(actions = st.actions.map {
                if (it.id == actionId) it.copy(status = if (it.status == "Closed") "Open" else "Closed") else it
            })
        }
    }

    fun addIssue(issue: IssueItem) {
        mutateState { st -> st.copy(issues = listOf(issue) + st.issues) }
        showToast("Issue logged")
    }

    // --- Finance ---
    fun addTransaction(tx: Transaction) {
        mutateState { st ->
            withAudit(st.copy(transactions = listOf(tx) + st.transactions), "Transaction", tx.id, "Added ${tx.type}", "", "${tx.category} ${BusinessRules.formatCompactINR(tx.amount)}")
        }
        showToast("${tx.type.replaceFirstChar { it.uppercase() }} recorded")
    }

    fun updateBudgetLimit(budgetId: String, newLimit: Double) {
        mutateState { st ->
            st.copy(budgets = st.budgets.map {
                if (it.id == budgetId) it.copy(monthlyLimit = newLimit.coerceAtLeast(0.0)) else it
            })
        }
        showToast("Budget cap updated")
    }

    fun addBudgetCategory(category: BudgetCategory) {
        mutateState { st -> st.copy(budgets = st.budgets + category) }
        showToast("Budget category added")
    }

    // --- Governance ---
    fun addDocument(doc: DocumentRecord) {
        mutateState { st ->
            withAudit(st.copy(documents = listOf(doc) + st.documents), "Document", doc.name, "Uploaded", "", doc.category)
        }
        showToast("Document added to vault")
    }

    fun updateGoalActual(goalId: String, newValue: Double) {
        mutateState { st ->
            st.copy(goals = st.goals.map { g ->
                if (g.id == goalId) {
                    val pct = if (g.targetValue > 0) (newValue / g.targetValue) * 100 else 0.0
                    val status = when {
                        pct >= 100 -> "Achieved"
                        pct >= 70 -> "On Track"
                        else -> "At Risk"
                    }
                    g.copy(actualValue = newValue, status = status)
                } else g
            })
        }
    }

    fun addGoal(goal: QuarterlyGoal) {
        mutateState { st -> st.copy(goals = listOf(goal) + st.goals) }
        showToast("Quarterly goal added")
    }

    fun decideApproval(approvalId: String, approve: Boolean, comment: String) {
        val status = if (approve) "Approved" else "Rejected"
        mutateState { cur ->
            val updated = cur.approvals.map { item ->
                if (item.id == approvalId) {
                    val entry = ApprovalHistoryEntry(
                        actor = actorName,
                        action = status,
                        timestamp = Instant.now().toString(),
                        note = comment.ifBlank { if (approve) "Approved via STCL Mobile" else "Rejected via STCL Mobile" },
                    )
                    item.copy(
                        status = status,
                        decidedAt = Instant.now().toString(),
                        comments = if (approve) comment else item.comments,
                        rejectionReason = if (!approve) comment else "",
                        history = item.history + entry,
                    )
                } else item
            }
            withAudit(cur.copy(approvals = updated), "Approval", approvalId, status, "Pending", status, comment)
        }
        showToast("Approval $status")
    }

    fun markNotificationRead(id: String) {
        mutateState { st ->
            st.copy(notifications = st.notifications.map { if (it.id == id) it.copy(read = true) else it })
        }
    }

    fun markAllNotificationsRead() {
        mutateState { st ->
            st.copy(notifications = st.notifications.map { it.copy(read = true) })
        }
        showToast("All notifications marked read")
    }

    fun toggleNotificationRule(id: String) {
        mutateState { st ->
            st.copy(notificationRules = st.notificationRules.map { if (it.id == id) it.copy(active = !it.active) else it })
        }
    }

    fun updateUserRole(userId: String, newRole: String) {
        mutateState { st ->
            val updated = st.users.map { if (it.id == userId) it.copy(role = newRole) else it }
            withAudit(st.copy(users = updated), "User", userId, "Role Updated", "", newRole)
        }
        showToast("User role updated to $newRole")
    }

    fun addUser(user: UserAccount) {
        mutateState { st ->
            withAudit(st.copy(users = st.users + user), "User", user.email, "Invited User", "", user.role)
        }
        showToast("Added ${user.name}")
    }

    // --- AI Actions (Firebase AI Logic + App Check) ---
    fun runAiGenerateTender(sourceText: String, onSuccess: (Tender) -> Unit = {}) {
        if (sourceText.trim().length < 15) {
            showToast("Provide at least 15 characters of RFP/NIT text.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiBusy = true, aiStatusLabel = "Extracting tender fields with Gemini…")
            val result = aiRepo.generateTenderDraft(sourceText, _uiState.value.appState.tenders.size)
            _uiState.value = _uiState.value.copy(aiBusy = false, aiStatusLabel = "")
            result.onSuccess { draft ->
                addTender(draft)
                onSuccess(draft)
                showToast("AI draft created: ${draft.tenderCode}")
            }.onFailure { err ->
                showToast("AI extraction failed: ${err.message}", isError = true)
            }
        }
    }

    fun runAiAnalyzeTender(tender: Tender, documentText: String) {
        if (documentText.trim().length < 20) {
            showToast("Paste at least 20 characters of RFP/NIT text to analyze.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiBusy = true, aiStatusLabel = "Analyzing clauses, SOW & budget…")
            val result = aiRepo.analyzeTenderDocument(
                tenderTitle = tender.title,
                client = tender.client,
                estimatedValue = tender.estimatedValue,
                documentText = documentText,
            )
            _uiState.value = _uiState.value.copy(aiBusy = false, aiStatusLabel = "")
            result.onSuccess { res ->
                mutateState { cur ->
                    val updated = cur.tenders.map { t ->
                        if (t.id == tender.id) {
                            t.copy(
                                aiReviewState = "Draft – Pending Human Review",
                                aiExtractedFields = res.extractedFields,
                                scopeOfWork = res.sowHighlights.ifEmpty { t.scopeOfWork },
                                budgetLines = res.budgetLines.ifEmpty { t.budgetLines },
                            )
                        } else t
                    }
                    withAudit(cur.copy(tenders = updated), "Tender", tender.tenderCode, "AI Analysis Generated")
                }
                showToast("Extracted ${res.extractedFields.size} clauses & ${res.budgetLines.size} budget lines")
            }.onFailure { err ->
                showToast("AI analysis failed: ${err.message}", isError = true)
            }
        }
    }

    fun runAiRfpPrepSop(sourceText: String, onCreated: (RfpPrepPlan) -> Unit = {}) {
        if (sourceText.trim().length < 20) {
            showToast("Paste at least 20 characters of RFP details.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiBusy = true, aiStatusLabel = "Generating Pre-Bid Checklist, SOP & Plan…")
            val result = aiRepo.generateRfpPrepSop(sourceText)
            _uiState.value = _uiState.value.copy(aiBusy = false, aiStatusLabel = "")
            result.onSuccess { plan ->
                mutateState { cur ->
                    withAudit(cur.copy(rfpPlans = listOf(plan) + cur.rfpPlans), "RFP Plan", plan.referenceNo, "AI Pre-Bid SOP Created")
                }
                onCreated(plan)
                showToast("Generated SOP with ${plan.credentialsChecklist.size} credentials")
            }.onFailure { err ->
                showToast("AI SOP generation failed: ${err.message}", isError = true)
            }
        }
    }

    fun runAiGenerateProjectPlan(project: Project, scopeNotes: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiBusy = true, aiStatusLabel = "Building WBS activities, risks & actions…")
            val result = aiRepo.generateProjectPlan(project, scopeNotes)
            _uiState.value = _uiState.value.copy(aiBusy = false, aiStatusLabel = "")
            result.onSuccess { res ->
                mutateState { cur ->
                    val otherActivities = cur.activities.filter { it.projectId != project.id }
                    withAudit(
                        cur.copy(
                            activities = otherActivities + res.activities,
                            risks = res.risks + cur.risks,
                            actions = res.actions + cur.actions,
                        ),
                        "Project", project.projectCode, "AI WBS Plan Generated"
                    )
                }
                showToast("Generated ${res.activities.size} WBS tasks & ${res.risks.size} risks")
            }.onFailure { err ->
                showToast("AI project plan failed: ${err.message}", isError = true)
            }
        }
    }

    fun runAiCategorizeExpense(
        description: String,
        amount: Double,
        onResult: (ExpenseCategorizationResult) -> Unit,
    ) {
        if (description.trim().length < 2) {
            showToast("Enter a transaction description first.", isError = true)
            return
        }
        val categories = _uiState.value.appState.budgets.map { it.category }
            .plus(listOf("Contract Revenue", "Advisory Income", "EMD & PBG Bank Charges", "Bid Operations"))
            .distinct()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiBusy = true, aiStatusLabel = "Categorizing expense…")
            val result = aiRepo.categorizeExpense(description, amount, categories, _uiState.value.appState.transactions)
            _uiState.value = _uiState.value.copy(aiBusy = false, aiStatusLabel = "")
            result.onSuccess { res ->
                _uiState.value = _uiState.value.copy(lastAiTip = res.savingsTip)
                onResult(res)
                showToast("AI categorized as ${res.category} (${(res.confidence * 100).toInt()}%)")
            }.onFailure { err ->
                showToast("Categorization failed: ${err.message}", isError = true)
            }
        }
    }

    fun runAiExecutiveSynthesis() {
        val analytics = _uiState.value.analytics
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiBusy = true, aiStatusLabel = "Synthesizing board executive report…")
            val result = aiRepo.generateExecutiveSynthesis(analytics)
            _uiState.value = _uiState.value.copy(aiBusy = false, aiStatusLabel = "")
            result.onSuccess { synthesis ->
                _uiState.value = _uiState.value.copy(executiveSynthesis = synthesis)
                showToast("AI Executive Synthesis ready")
            }.onFailure { err ->
                showToast("Executive synthesis failed: ${err.message}", isError = true)
            }
        }
    }

    companion object {
        fun factory(context: Context, user: FirebaseUser): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StclViewModel(
                        workspaceRepo = WorkspaceRepository(appContext, user.uid),
                        aiRepo = AiRepository(),
                        firebaseUser = user,
                    ) as T
                }
            }
        }
    }
}
