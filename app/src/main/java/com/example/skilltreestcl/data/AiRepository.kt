package com.example.skilltreestcl.data

import com.example.skilltreestcl.model.AiExtractedField
import com.example.skilltreestcl.model.ActionItem
import com.example.skilltreestcl.model.Project
import com.example.skilltreestcl.model.ProjectActivity
import com.example.skilltreestcl.model.RfpCredentialItem
import com.example.skilltreestcl.model.RfpPrepPlan
import com.example.skilltreestcl.model.RfpProjectPhasePlan
import com.example.skilltreestcl.model.RfpSopStep
import com.example.skilltreestcl.model.RiskItem
import com.example.skilltreestcl.model.ScopeOfWorkSection
import com.example.skilltreestcl.model.Tender
import com.example.skilltreestcl.model.TenderBudgetLine
import com.example.skilltreestcl.model.Transaction
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class TenderAnalysisResult(
    val extractedFields: List<AiExtractedField>,
    val sowHighlights: List<ScopeOfWorkSection>,
    val budgetLines: List<TenderBudgetLine>,
)

data class ProjectPlanAiResult(
    val activities: List<ProjectActivity>,
    val risks: List<RiskItem>,
    val actions: List<ActionItem>,
)

data class ExpenseCategorizationResult(
    val category: String,
    val type: String,
    val confidence: Double,
    val savingsTip: String,
)

@Serializable
data class ExecutiveSynthesisResult(
    val headline: String = "",
    val summary: String = "",
    val highlights: List<String> = emptyList(),
    val topRisks: List<String> = emptyList(),
    val priorityActions: List<String> = emptyList(),
)

class AiRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private suspend fun generateJsonWithFailover(
        systemInstruction: String,
        prompt: String,
        outputSchema: Schema,
        maxOutputTokens: Int = 4096,
        primaryTimeoutMs: Long = 25_000L,
        fallbackTimeoutMs: Long = 35_000L,
    ): String {
        val primaryModel by lazy {
            Firebase.ai.generativeModel(
                modelName = "gemini-4-hydrogen",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = outputSchema
                    this.maxOutputTokens = maxOutputTokens
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.LOW
                    }
                },
                systemInstruction = content { text(systemInstruction) },
            )
        }

        val fallbackModel by lazy {
            Firebase.ai.generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = outputSchema
                    this.maxOutputTokens = maxOutputTokens
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.MINIMAL
                    }
                },
                systemInstruction = content { text(systemInstruction) },
            )
        }

        return try {
            withTimeout(primaryTimeoutMs) {
                val sb = StringBuilder()
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                val text = sb.toString().trim()
                if (text.isBlank()) throw IllegalStateException("Empty AI response")
                text
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("400") || msg.contains("403") || msg.contains("API key", ignoreCase = true) || msg.contains("App Check", ignoreCase = true)) {
                throw e
            }
            withTimeout(fallbackTimeoutMs) {
                val sb = StringBuilder()
                fallbackModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                val text = sb.toString().trim()
                if (text.isBlank()) throw IllegalStateException("Empty fallback AI response")
                text
            }
        }
    }

    suspend fun generateTenderDraft(sourceText: String, existingCount: Int): Result<Tender> {
        return runCatching {
            val schema = Schema.obj(
                mapOf(
                    "referenceNo" to Schema.string(),
                    "title" to Schema.string(),
                    "department" to Schema.string(),
                    "client" to Schema.string(),
                    "portal" to Schema.string(),
                    "category" to Schema.string(),
                    "sector" to Schema.string(),
                    "state" to Schema.string(),
                    "district" to Schema.string(),
                    "location" to Schema.string(),
                    "tenderType" to Schema.string(),
                    "submissionDeadline" to Schema.string(),
                    "preBidDate" to Schema.string(),
                    "bidValidityDays" to Schema.integer(),
                    "contractDurationMonths" to Schema.integer(),
                    "estimatedValue" to Schema.double(),
                    "tenderFee" to Schema.double(),
                    "emdAmount" to Schema.double(),
                    "pbgPercentage" to Schema.double(),
                    "priority" to Schema.string(),
                    "participationReason" to Schema.string(),
                    "extractedClauses" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "label" to Schema.string(),
                                "value" to Schema.string(),
                                "sourceClause" to Schema.string(),
                            )
                        )
                    ),
                )
            )
            val raw = generateJsonWithFailover(
                systemInstruction = "You are a senior tender management specialist for Skill Tree Consulting Limited (India). Return strictly structured JSON with INR monetary values and YYYY-MM-DD dates.",
                prompt = "Extract complete structured tender details for Skill Tree Consulting Limited from this brief. If a date or value is not explicitly stated, provide a realistic estimate marked in sourceClause as \"Inferred from context\".\n\nBRIEF:\n${sourceText.take(12000)}",
                outputSchema = schema,
                maxOutputTokens = 4096,
            )
            val obj = parseObject(raw)
            val est = obj.str("estimatedValue").toDoubleOrNull() ?: obj.dbl("estimatedValue", 15_000_000.0)
            val clauses = obj["extractedClauses"]?.jsonArray?.mapNotNull { el ->
                val c = el as? JsonObject ?: return@mapNotNull null
                AiExtractedField(
                    label = c.str("label"),
                    value = c.str("value"),
                    sourceClause = c.str("sourceClause", "Inferred from brief"),
                )
            } ?: emptyList()

            Tender(
                id = "tnd-${UUID.randomUUID().toString().take(8)}",
                tenderCode = "STCL-TND-2026-${String.format("%03d", existingCount + 1)}",
                referenceNo = obj.str("referenceNo", "NIT/STCL/${LocalDate.now().year}/NEW"),
                title = obj.str("title", "Extracted Tender Opportunity"),
                department = obj.str("department", "Client Department"),
                client = obj.str("client", "Client Authority"),
                portal = obj.str("portal", "GeM / eProcure"),
                category = obj.str("category", "Consulting & Turnkey"),
                sector = obj.str("sector", "Skill Development"),
                state = obj.str("state", "Delhi"),
                district = obj.str("district", "New Delhi"),
                location = obj.str("location", "India"),
                tenderType = obj.str("tenderType", "QCBS"),
                publicationDate = LocalDate.now().toString(),
                preBidDate = obj.str("preBidDate", LocalDate.now().plusDays(10).toString()),
                submissionDeadline = obj.str("submissionDeadline", LocalDate.now().plusDays(25).toString()),
                bidValidityDays = obj.int("bidValidityDays", 180),
                contractDurationMonths = obj.int("contractDurationMonths", 12),
                estimatedValue = est,
                quotedAmount = est * 0.96,
                tenderFee = obj.dbl("tenderFee", 10_000.0),
                emdAmount = obj.dbl("emdAmount", est * 0.02),
                pbgPercentage = obj.dbl("pbgPercentage", 5.0),
                priority = obj.str("priority", "High"),
                participationReason = obj.str("participationReason"),
                aiReviewState = "Draft – Pending Human Review",
                aiExtractedFields = clauses,
                status = "Under Review",
            )
        }
    }

    suspend fun analyzeTenderDocument(
        tenderTitle: String,
        client: String,
        estimatedValue: Double,
        documentText: String,
    ): Result<TenderAnalysisResult> {
        return runCatching {
            val schema = Schema.obj(
                mapOf(
                    "extractedFields" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "label" to Schema.string(),
                                "value" to Schema.string(),
                                "sourceClause" to Schema.string(),
                            )
                        )
                    ),
                    "sowHighlights" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "title" to Schema.string(),
                                "content" to Schema.string(),
                                "sourceClause" to Schema.string(),
                            )
                        )
                    ),
                    "budgetLines" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "component" to Schema.string(),
                                "category" to Schema.string(),
                                "estimatedCost" to Schema.double(),
                                "sourceRef" to Schema.string(),
                            )
                        )
                    ),
                )
            )
            val raw = generateJsonWithFailover(
                systemInstruction = "You are a Tender Specialist & Financial Analyst at Skill Tree Consulting Limited. Every extracted item must include a sourceClause citation and will be marked Draft – Pending Human Review.",
                prompt = "Analyze this tender for \"$tenderTitle\" ($client, Est. Value INR ${estimatedValue.toLong()}).\n1) Extract 6-10 key contractual clauses (Eligibility, Payment Terms, SLAs, Penalties/LD, Warranty, Deliverables, Risks).\n2) Generate 8-12 concise Scope of Work sections.\n3) Generate an itemized Tender Budget in INR summing to ~76%-84% of estimated value across Direct, Indirect, Guarantee, and Tax & Contingency.\n\nDOCUMENT TEXT:\n${documentText.take(14000)}",
                outputSchema = schema,
                maxOutputTokens = 6144,
            )
            val obj = parseObject(raw)
            val fields = obj["extractedFields"]?.jsonArray?.mapNotNull { el ->
                val f = el as? JsonObject ?: return@mapNotNull null
                AiExtractedField(
                    label = f.str("label"),
                    value = f.str("value"),
                    sourceClause = f.str("sourceClause", "Clause Ref TBD"),
                )
            } ?: emptyList()

            val sows = obj["sowHighlights"]?.jsonArray?.mapIndexedNotNull { idx, el ->
                val s = el as? JsonObject ?: return@mapIndexedNotNull null
                ScopeOfWorkSection(
                    id = "sow-${UUID.randomUUID().toString().take(6)}",
                    index = idx + 1,
                    title = s.str("title"),
                    content = s.str("content"),
                    sourceClause = s.str("sourceClause", "RFP Sec ${idx + 1}"),
                )
            } ?: emptyList()

            val budgets = obj["budgetLines"]?.jsonArray?.mapNotNull { el ->
                val b = el as? JsonObject ?: return@mapNotNull null
                TenderBudgetLine(
                    id = "bl-${UUID.randomUUID().toString().take(6)}",
                    component = b.str("component"),
                    category = b.str("category", "Direct"),
                    estimatedCost = b.dbl("estimatedCost", 0.0),
                    sourceRef = b.str("sourceRef", "BOQ Est."),
                )
            } ?: emptyList()

            TenderAnalysisResult(fields, sows, budgets)
        }
    }

    suspend fun generateRfpPrepSop(sourceText: String): Result<RfpPrepPlan> {
        return runCatching {
            val schema = Schema.obj(
                mapOf(
                    "tenderTitle" to Schema.string(),
                    "client" to Schema.string(),
                    "referenceNo" to Schema.string(),
                    "estimatedValue" to Schema.double(),
                    "emdAmount" to Schema.double(),
                    "submissionDeadline" to Schema.string(),
                    "readinessScore" to Schema.integer(),
                    "eligibilitySummary" to Schema.array(Schema.string()),
                    "credentialsChecklist" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "category" to Schema.string(),
                                "documentName" to Schema.string(),
                                "mandatory" to Schema.boolean(),
                                "sourceClause" to Schema.string(),
                                "responsibleOwner" to Schema.string(),
                                "status" to Schema.string(),
                                "remarks" to Schema.string(),
                            )
                        )
                    ),
                    "filingSop" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "stepNo" to Schema.integer(),
                                "stage" to Schema.string(),
                                "actionTitle" to Schema.string(),
                                "detailedInstruction" to Schema.string(),
                                "owner" to Schema.string(),
                                "slaTarget" to Schema.string(),
                                "verificationArtifact" to Schema.string(),
                            )
                        )
                    ),
                    "projectPlan" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "phase" to Schema.string(),
                                "keyActivities" to Schema.string(),
                                "deliverable" to Schema.string(),
                                "durationWeeks" to Schema.integer(),
                                "leadRole" to Schema.string(),
                                "riskAndMitigation" to Schema.string(),
                            )
                        )
                    ),
                )
            )
            val raw = generateJsonWithFailover(
                systemInstruction = "You are a Chief Bid Manager & PMO Director for Skill Tree Consulting Limited (India). Produce practical, audit-ready Indian tender submission checklists, filing SOPs, and project execution plans in strict JSON.",
                prompt = "Analyze this RFP brief and generate:\n1) Metadata (tenderTitle, client, referenceNo, estimatedValue INR, emdAmount INR, submissionDeadline YYYY-MM-DD, readinessScore 0-100) and eligibilitySummary.\n2) credentialsChecklist (8-12 items across Statutory & Corporate, Financial & Turnover, Technical & Experience, Portal & Signing, Commercial & Annexure) with status Ready, Pending, or In Progress.\n3) filingSop (6-8 ordered stages from NIT review to DSC portal upload).\n4) projectPlan (4-6 execution phases).\n\nRFP TEXT:\n${sourceText.take(14000)}",
                outputSchema = schema,
                maxOutputTokens = 8192,
                primaryTimeoutMs = 30_000L,
                fallbackTimeoutMs = 40_000L,
            )
            val obj = parseObject(raw)
            val checklist = obj["credentialsChecklist"]?.jsonArray?.mapIndexedNotNull { idx, el ->
                val c = el as? JsonObject ?: return@mapIndexedNotNull null
                RfpCredentialItem(
                    id = "cred-${UUID.randomUUID().toString().take(6)}-$idx",
                    category = c.str("category", "Statutory & Corporate"),
                    documentName = c.str("documentName"),
                    mandatory = c.bool("mandatory", true),
                    sourceClause = c.str("sourceClause", "RFP Clause"),
                    responsibleOwner = c.str("responsibleOwner", "Tender Manager"),
                    status = c.str("status", "Pending"),
                    remarks = c.str("remarks"),
                )
            } ?: emptyList()

            val sop = obj["filingSop"]?.jsonArray?.mapIndexedNotNull { idx, el ->
                val s = el as? JsonObject ?: return@mapIndexedNotNull null
                RfpSopStep(
                    stepNo = s.int("stepNo", idx + 1),
                    stage = s.str("stage", "Stage ${idx + 1}"),
                    actionTitle = s.str("actionTitle"),
                    detailedInstruction = s.str("detailedInstruction"),
                    owner = s.str("owner", "Bid Manager"),
                    slaTarget = s.str("slaTarget", "T-5 Days"),
                    verificationArtifact = s.str("verificationArtifact"),
                )
            } ?: emptyList()

            val plan = obj["projectPlan"]?.jsonArray?.mapNotNull { el ->
                val p = el as? JsonObject ?: return@mapNotNull null
                RfpProjectPhasePlan(
                    phase = p.str("phase"),
                    keyActivities = p.str("keyActivities"),
                    deliverable = p.str("deliverable"),
                    durationWeeks = p.int("durationWeeks", 4),
                    leadRole = p.str("leadRole", "Project Manager"),
                    riskAndMitigation = p.str("riskAndMitigation"),
                )
            } ?: emptyList()

            val eligibility = obj["eligibilitySummary"]?.jsonArray?.map {
                it.jsonPrimitive.content
            } ?: emptyList()

            RfpPrepPlan(
                id = "rfp-${UUID.randomUUID().toString().take(8)}",
                createdAt = Instant.now().toString(),
                rfpFileName = "AI_Brief_Analysis.txt",
                tenderTitle = obj.str("tenderTitle", "Pre-Bid RFP Plan"),
                client = obj.str("client", "Client Authority"),
                referenceNo = obj.str("referenceNo", "REF-${LocalDate.now().year}"),
                estimatedValue = obj.dbl("estimatedValue", 0.0),
                emdAmount = obj.dbl("emdAmount", 0.0),
                submissionDeadline = obj.str("submissionDeadline", LocalDate.now().plusDays(21).toString()),
                readinessScore = obj.int("readinessScore", 65).coerceIn(0, 100),
                eligibilitySummary = eligibility,
                credentialsChecklist = checklist,
                filingSop = sop,
                projectPlan = plan,
                shareCode = "STCL-SOP-${UUID.randomUUID().toString().take(6).uppercase()}",
                draftStatus = "Draft – Pending Human Review",
                isDemo = false,
            )
        }
    }

    suspend fun generateProjectPlan(project: Project, scopeNotes: String): Result<ProjectPlanAiResult> {
        return runCatching {
            val schema = Schema.obj(
                mapOf(
                    "activities" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "wbsId" to Schema.string(),
                                "parentTask" to Schema.string(),
                                "name" to Schema.string(),
                                "description" to Schema.string(),
                                "phase" to Schema.string(),
                                "deliverable" to Schema.string(),
                                "plannedStart" to Schema.string(),
                                "plannedEnd" to Schema.string(),
                                "durationDays" to Schema.integer(),
                                "predecessor" to Schema.string(),
                                "dependencyType" to Schema.string(),
                                "owner" to Schema.string(),
                                "priority" to Schema.string(),
                                "plannedPct" to Schema.integer(),
                                "actualPct" to Schema.integer(),
                                "status" to Schema.string(),
                                "isMilestone" to Schema.boolean(),
                                "isCritical" to Schema.boolean(),
                                "budgetedCost" to Schema.double(),
                                "actualCost" to Schema.double(),
                            )
                        )
                    ),
                    "risks" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "title" to Schema.string(),
                                "probability" to Schema.string(),
                                "impact" to Schema.string(),
                                "owner" to Schema.string(),
                                "mitigation" to Schema.string(),
                                "status" to Schema.string(),
                            )
                        )
                    ),
                    "actions" to Schema.array(
                        Schema.obj(
                            mapOf(
                                "title" to Schema.string(),
                                "owner" to Schema.string(),
                                "dueDate" to Schema.string(),
                                "priority" to Schema.string(),
                                "status" to Schema.string(),
                            )
                        )
                    ),
                )
            )
            val start = project.startDate.ifBlank { LocalDate.now().toString() }
            val end = project.contractCompletionDate.ifBlank { LocalDate.now().plusMonths(12).toString() }
            val budget = if (project.budgetedCost > 0) project.budgetedCost else project.contractValue * 0.8
            val raw = generateJsonWithFailover(
                systemInstruction = "You are a PMP-certified Program Director for Skill Tree Consulting Limited (India). Return strictly structured JSON with realistic WBS IDs (1.1, 1.2...), YYYY-MM-DD dates, and INR cost estimates.",
                prompt = "Generate an execution-ready Project Plan & WBS for:\nProject: ${project.name} (${project.projectCode})\nClient: ${project.client}\nPM: ${project.projectManager}\nDates: $start to $end\nBudget Target: INR ${budget.toLong()}\nNotes: ${scopeNotes.take(6000)}\nGenerate 10-12 sequenced WBS activities summing close to INR ${budget.toLong()}, 4 risks, and 3 key action items.",
                outputSchema = schema,
                maxOutputTokens = 8192,
                primaryTimeoutMs = 30_000L,
                fallbackTimeoutMs = 40_000L,
            )
            val obj = parseObject(raw)
            val activities = obj["activities"]?.jsonArray?.mapNotNull { el ->
                val a = el as? JsonObject ?: return@mapNotNull null
                ProjectActivity(
                    id = "act-${UUID.randomUUID().toString().take(8)}",
                    projectId = project.id,
                    wbsId = a.str("wbsId", "1.1"),
                    parentTask = a.str("parentTask"),
                    name = a.str("name"),
                    description = a.str("description"),
                    phase = a.str("phase", "Execution"),
                    deliverable = a.str("deliverable"),
                    plannedStart = a.str("plannedStart", start),
                    plannedEnd = a.str("plannedEnd", end),
                    durationDays = a.int("durationDays", 15),
                    predecessor = a.str("predecessor"),
                    dependencyType = a.str("dependencyType", "FS"),
                    owner = a.str("owner", project.projectManager),
                    priority = a.str("priority", "High"),
                    plannedPct = a.int("plannedPct", 0),
                    actualPct = a.int("actualPct", 0),
                    status = a.str("status", "Not Started"),
                    isMilestone = a.bool("isMilestone", false),
                    isCritical = a.bool("isCritical", false),
                    budgetedCost = a.dbl("budgetedCost", 0.0),
                    actualCost = a.dbl("actualCost", 0.0),
                )
            } ?: emptyList()

            val risks = obj["risks"]?.jsonArray?.mapNotNull { el ->
                val r = el as? JsonObject ?: return@mapNotNull null
                RiskItem(
                    id = "rsk-${UUID.randomUUID().toString().take(8)}",
                    projectId = project.id,
                    title = r.str("title"),
                    probability = r.str("probability", "Medium"),
                    impact = r.str("impact", "Medium"),
                    owner = r.str("owner", project.projectManager),
                    mitigation = r.str("mitigation"),
                    status = r.str("status", "Open"),
                )
            } ?: emptyList()

            val actions = obj["actions"]?.jsonArray?.mapNotNull { el ->
                val ac = el as? JsonObject ?: return@mapNotNull null
                ActionItem(
                    id = "ai-${UUID.randomUUID().toString().take(8)}",
                    projectId = project.id,
                    title = ac.str("title"),
                    owner = ac.str("owner", project.projectManager),
                    dueDate = ac.str("dueDate", LocalDate.now().plusDays(14).toString()),
                    priority = ac.str("priority", "High"),
                    status = ac.str("status", "Open"),
                )
            } ?: emptyList()

            ProjectPlanAiResult(activities, risks, actions)
        }
    }

    suspend fun categorizeExpense(
        description: String,
        amount: Double,
        allowedCategories: List<String>,
        recentHistory: List<Transaction>,
    ): Result<ExpenseCategorizationResult> {
        return runCatching {
            val schema = Schema.obj(
                mapOf(
                    "category" to Schema.string(),
                    "type" to Schema.string(),
                    "confidence" to Schema.double(),
                    "savingsTip" to Schema.string(),
                )
            )
            val historySnippet = recentHistory.take(10).joinToString("; ") {
                "${it.description} (${it.category}, ${it.type}, INR ${it.amount.toLong()})"
            }
            val raw = generateJsonWithFailover(
                systemInstruction = "Return JSON with exact category from the allowed list, type (\"income\" or \"expense\"), confidence (0 to 1), and a short 1-sentence financial savings or budget control tip.",
                prompt = "Categorize this STCL transaction.\nDescription: \"$description\", Amount: INR ${amount.toLong()}\nAllowed Categories: ${allowedCategories.joinToString(", ")}\nRecent History: $historySnippet",
                outputSchema = schema,
                maxOutputTokens = 1024,
            )
            val obj = parseObject(raw)
            val cat = obj.str("category", allowedCategories.firstOrNull() ?: "Office & Overheads")
            val validCat = allowedCategories.firstOrNull { it.equals(cat, ignoreCase = true) } ?: cat
            ExpenseCategorizationResult(
                category = validCat,
                type = if (obj.str("type").equals("income", ignoreCase = true)) "income" else "expense",
                confidence = obj.dbl("confidence", 0.85).coerceIn(0.0, 1.0),
                savingsTip = obj.str("savingsTip", "Track against monthly category cap for better margin control."),
            )
        }
    }

    suspend fun generateExecutiveSynthesis(analytics: Dashboard360Analytics): Result<ExecutiveSynthesisResult> {
        return runCatching {
            val schema = Schema.obj(
                mapOf(
                    "headline" to Schema.string(),
                    "summary" to Schema.string(),
                    "highlights" to Schema.array(Schema.string()),
                    "topRisks" to Schema.array(Schema.string()),
                    "priorityActions" to Schema.array(Schema.string()),
                )
            )
            val snapshot = """
                Period: ${analytics.periodLabel} (${analytics.referenceMonth})
                Pipeline: ${BusinessRules.formatCompactINR(analytics.totalPipelineValue)} across ${analytics.filteredTenders.size} tenders, Win Rate: ${analytics.winRatePct}%
                Cashflow: Income ${BusinessRules.formatCompactINR(analytics.periodIncome)}, Expense ${BusinessRules.formatCompactINR(analytics.periodExpense)}, Net ${BusinessRules.formatCompactINR(analytics.periodNet)}, Savings Rate: ${analytics.savingsRatePct}%
                Guarantees: EMD ${BusinessRules.formatCompactINR(analytics.activeEmdExposure)}, PBG ${BusinessRules.formatCompactINR(analytics.activePbgExposure)}, Recoverable ${BusinessRules.formatCompactINR(analytics.recoverableExposure)}
                Projects: Portfolio ${BusinessRules.formatCompactINR(analytics.projectPortfolioValue)}, Avg Health ${analytics.avgProjectHealth}/100, Delayed Activities: ${analytics.delayedActivitiesCount}
                Governance: Pending Approvals ${analytics.pendingApprovalsCount}, Open Risks ${analytics.openRisksCount}, Budget Alerts ${analytics.budgetAlerts.size}
                Composite Readiness: ${analytics.compositeReadinessScore}/100 (${analytics.riskPosture})
            """.trimIndent()
            val raw = generateJsonWithFailover(
                systemInstruction = "You are the Chief Strategy Advisor for Skill Tree Consulting Limited (India). Deliver concise, board-ready executive synthesis grounded strictly in the provided metrics.",
                prompt = "Generate an executive briefing JSON for STCL leadership based on this live snapshot:\n$snapshot",
                outputSchema = schema,
                maxOutputTokens = 2048,
            )
            json.decodeFromString(ExecutiveSynthesisResult.serializer(), cleanJson(raw))
        }
    }

    private fun cleanJson(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("```json") -> trimmed.removePrefix("```json").removeSuffix("```").trim()
            trimmed.startsWith("```") -> trimmed.removePrefix("```").removeSuffix("```").trim()
            else -> trimmed
        }
    }

    private fun parseObject(raw: String): JsonObject {
        val cleaned = cleanJson(raw)
        val el = json.parseToJsonElement(cleaned)
        return el.jsonObject
    }

    private fun JsonObject.str(key: String, default: String = ""): String =
        this[key]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() && it != "null" } ?: default

    private fun JsonObject.dbl(key: String, default: Double = 0.0): Double =
        this[key]?.jsonPrimitive?.doubleOrNull ?: default

    private fun JsonObject.int(key: String, default: Int = 0): Int =
        this[key]?.jsonPrimitive?.intOrNull ?: default

    private fun JsonObject.bool(key: String, default: Boolean = false): Boolean =
        this[key]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: default
}
