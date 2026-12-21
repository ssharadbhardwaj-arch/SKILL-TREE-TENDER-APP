package com.example.skilltreestcl.data

import com.example.skilltreestcl.model.ActionItem
import com.example.skilltreestcl.model.AiExtractedField
import com.example.skilltreestcl.model.AppState
import com.example.skilltreestcl.model.ApprovalHistoryEntry
import com.example.skilltreestcl.model.ApprovalItem
import com.example.skilltreestcl.model.AuditLogEntry
import com.example.skilltreestcl.model.BudgetCategory
import com.example.skilltreestcl.model.DocumentRecord
import com.example.skilltreestcl.model.EmdRecord
import com.example.skilltreestcl.model.FinancialScenario
import com.example.skilltreestcl.model.IntegrationConfig
import com.example.skilltreestcl.model.IssueItem
import com.example.skilltreestcl.model.NotificationItem
import com.example.skilltreestcl.model.NotificationRule
import com.example.skilltreestcl.model.PbgRecord
import com.example.skilltreestcl.model.Project
import com.example.skilltreestcl.model.ProjectActivity
import com.example.skilltreestcl.model.ProjectStakeholder
import com.example.skilltreestcl.model.QuarterlyGoal
import com.example.skilltreestcl.model.RfpCredentialItem
import com.example.skilltreestcl.model.RfpPrepPlan
import com.example.skilltreestcl.model.RfpProjectPhasePlan
import com.example.skilltreestcl.model.RfpSopStep
import com.example.skilltreestcl.model.RiskItem
import com.example.skilltreestcl.model.ScopeOfWorkSection
import com.example.skilltreestcl.model.SystemSettings
import com.example.skilltreestcl.model.Tender
import com.example.skilltreestcl.model.TenderBudgetLine
import com.example.skilltreestcl.model.Transaction
import com.example.skilltreestcl.model.UserAccount
import com.example.skilltreestcl.model.UserRoles
import com.example.skilltreestcl.model.WeeklyDeliveryLog
import com.example.skilltreestcl.model.WeeklyHighlight
import com.example.skilltreestcl.model.WeeklyRecipient
import com.example.skilltreestcl.model.WeeklyReportRecord
import java.time.Instant

object SeedData {
    val STANDARD_30_SOW_TITLES = listOf(
        "Background", "Business objective", "Project objective", "Project scope",
        "In-scope activities", "Out-of-scope activities", "Major deliverables",
        "Technical requirements", "Functional requirements", "Site or location coverage",
        "Implementation methodology", "Resource requirements", "Project governance structure",
        "Milestones", "Acceptance criteria", "Quality requirements", "Reporting requirements",
        "Documentation requirements", "Training requirements", "Support and maintenance",
        "Warranty obligations", "SLA requirements", "Compliance requirements", "Dependencies",
        "Assumptions", "Constraints", "Client responsibilities", "Vendor responsibilities",
        "Risks", "Completion and closure requirements"
    )

    fun buildDefaultSowSections(tenderTitle: String, client: String): List<ScopeOfWorkSection> =
        STANDARD_30_SOW_TITLES.mapIndexed { idx, title ->
            ScopeOfWorkSection(
                id = "sow-${idx + 1}",
                index = idx + 1,
                title = title,
                content = "$title for $tenderTitle ($client): Prepared from RFP clauses for Skill Tree Consulting Limited review.",
                sourceClause = "RFP Section ${(idx / 3) + 2}.${(idx % 3) + 1}, Page ${idx + 6}",
                status = if (idx < 6) "Approved" else "Draft – Pending Human Review",
            )
        }

    fun createInitialState(): AppState {
        val pbg1Elig = BusinessRules.calculatePbgReleaseEligibilityDate("2026-06-15", 6)
        val pbg2Elig = BusinessRules.calculatePbgReleaseEligibilityDate("2026-05-10", 6)
        val pbg3Elig = BusinessRules.calculatePbgReleaseEligibilityDate("2027-01-31", 12)

        val tenders = listOf(
            Tender(
                id = "tnd-1", tenderCode = "STCL-TND-2026-001", referenceNo = "NSDC/PMKVY4/2026/084",
                title = "National Digital Skilling & Assessment Center Modernization (Demo)",
                department = "Ministry of Skill Development & Entrepreneurship",
                client = "National Skill Development Corporation (NSDC)", portal = "CPPP eProcurement",
                category = "Turnkey Consulting & IT", sector = "Skill Development", state = "Delhi",
                district = "New Delhi", location = "New Delhi & 12 Regional Hubs",
                tenderType = "Two-Bid System (QCBS)", submissionDeadline = "2026-02-15",
                preBidDate = "2026-01-24", bidValidityDays = 180, contractDurationMonths = 18,
                owner = "Sharad Bhardwaj", assignedTeam = listOf("Sharad Bhardwaj", "Ananya Verma", "Rajesh Kulkarni"),
                priority = "Critical", status = "Converted to Project", winProbability = 100,
                goNoGoDecision = "Go", estimatedValue = 48_500_000.0, quotedAmount = 46_200_000.0,
                tenderFee = 15_000.0, emdAmount = 950_000.0, pbgPercentage = 5.0,
                aiReviewState = "Approved", financeApproved = true, convertedProjectId = "prj-1",
                scopeOfWork = buildDefaultSowSections("National Digital Skilling Modernization", "NSDC"),
                budgetLines = listOf(
                    TenderBudgetLine("bl-1", "Manpower & Faculty Deployment", "Direct", 19_200_000.0, "BOQ Sec 4.1", true),
                    TenderBudgetLine("bl-2", "Assessment LMS Software & Licensing", "Direct", 7_800_000.0, "BOQ Sec 4.3", true),
                    TenderBudgetLine("bl-3", "Hardware & Lab Infrastructure", "Direct", 6_500_000.0, "BOQ Sec 4.5", true),
                    TenderBudgetLine("bl-4", "Travel, Logistics & Regional Audits", "Indirect", 2_400_000.0, "RFP Clause 9.2", true),
                    TenderBudgetLine("bl-5", "PBG/EMD BG Charges & Insurance", "Guarantee", 620_000.0, "GCC Clause 14", true),
                    TenderBudgetLine("bl-6", "Contingency & Overheads (8%)", "Tax & Contingency", 2_100_000.0, "Finance Policy", true),
                ),
                scenarios = listOf(
                    FinancialScenario("sc-1", "Base case", 1.0, 46_200_000.0, 45, 5.0, "Approved board bid baseline"),
                    FinancialScenario("sc-2", "Best case", 0.93, 46_200_000.0, 30, 5.0, "Vendor volume discount"),
                    FinancialScenario("sc-3", "Worst case", 1.12, 46_200_000.0, 90, 10.0, "Delayed sign-off + inflation"),
                ),
                isDemo = true
            ),
            Tender(
                id = "tnd-2", tenderCode = "STCL-TND-2026-002", referenceNo = "UPSDM/RFP/2026/419",
                title = "State-Wide Vocational Curriculum & Industry Linkage PMU (Demo)",
                department = "Uttar Pradesh Skill Development Mission", client = "UPSDM Lucknow",
                portal = "eTender UP", category = "PMU Advisory", sector = "Public Sector Advisory",
                state = "Uttar Pradesh", district = "Lucknow", location = "Lucknow HQ + 18 Divisions",
                tenderType = "QCBS 70:30", consortiumType = "Consortium", submissionDeadline = "2026-04-08",
                preBidDate = "2026-03-19", bidValidityDays = 120, contractDurationMonths = 24,
                owner = "Sharad Bhardwaj", assignedTeam = listOf("Sharad Bhardwaj", "Vikram Nair"),
                priority = "High", status = "Converted to Project", winProbability = 100,
                goNoGoDecision = "Go", estimatedValue = 32_000_000.0, quotedAmount = 30_800_000.0,
                tenderFee = 11_800.0, emdAmount = 650_000.0, pbgPercentage = 5.0,
                aiReviewState = "Approved", financeApproved = true, convertedProjectId = "prj-2",
                scopeOfWork = buildDefaultSowSections("UPSDM Vocational Curriculum PMU", "UPSDM"),
                budgetLines = listOf(
                    TenderBudgetLine("bl-21", "PMU Senior Consultants", "Direct", 16_800_000.0, "RFP Annex II", true),
                    TenderBudgetLine("bl-22", "Monitoring Dashboard & Reporting", "Direct", 3_400_000.0, "RFP Annex III", true),
                    TenderBudgetLine("bl-23", "Division Field Travel & Workshops", "Indirect", 2_600_000.0, "RFP Sec 7.4", true),
                    TenderBudgetLine("bl-24", "Taxes, Insurance & Contingency", "Tax & Contingency", 1_950_000.0, "Finance Std", true),
                ),
                scenarios = listOf(
                    FinancialScenario("sc-21", "Base case", 1.0, 30_800_000.0, 60, 5.0, "Contracted milestone billing"),
                    FinancialScenario("sc-22", "Delayed-payment", 1.04, 30_800_000.0, 120, 5.0, "Treasury Q4 delay impact"),
                ),
                isDemo = true
            ),
            Tender(
                id = "tnd-3", tenderCode = "STCL-TND-2026-003", referenceNo = "MSME/TDC/2026/912",
                title = "Green Manufacturing Workforce Transformation Program (Demo)",
                department = "Ministry of MSME", client = "MSME Technology Development Centre",
                portal = "GeM Portal", category = "Training & Consulting", sector = "Industrial Skilling",
                state = "Maharashtra", district = "Pune", location = "Pune & Nashik Cluster",
                tenderType = "Open e-Tender", submissionDeadline = "2026-11-29", preBidDate = "2026-10-29",
                contractDurationMonths = 15, owner = "Ananya Verma",
                assignedTeam = listOf("Ananya Verma", "Sharad Bhardwaj", "Meera Joshi"),
                priority = "Critical", status = "Awarded", winProbability = 95,
                goNoGoDecision = "Go", estimatedValue = 27_500_000.0, quotedAmount = 26_400_000.0,
                tenderFee = 10_000.0, emdAmount = 550_000.0, pbgPercentage = 5.0,
                aiReviewState = "Draft – Pending Human Review", financeApproved = false,
                aiExtractedFields = listOf(
                    AiExtractedField("Payment Terms", "20% mobilization, 60% batch completion, 20% placement audit", "RFP Clause 12.4, p. 34"),
                    AiExtractedField("Liquidated Damages", "0.5% per week of delay capped at 10%", "GCC Clause 19.2, p. 51"),
                    AiExtractedField("SLA Requirement", "95% attendance & 70% placement within 90 days", "Schedule B, p. 22", "Approved"),
                    AiExtractedField("Warranty / Support", "6 months post-placement handholding & LMS hosting", "RFP Clause 16.1, p. 41"),
                ),
                scopeOfWork = buildDefaultSowSections("Green Manufacturing Workforce Program", "MSME TDC"),
                budgetLines = listOf(
                    TenderBudgetLine("bl-31", "Master Trainers & Curriculum", "Direct", 11_200_000.0, "BOQ Line 1", true),
                    TenderBudgetLine("bl-32", "Lab Kits & Industrial Simulators", "Direct", 4_800_000.0, "BOQ Line 2", false),
                    TenderBudgetLine("bl-33", "Cluster Logistics & Mobilization", "Indirect", 2_300_000.0, "RFP Clause 8", true),
                    TenderBudgetLine("bl-34", "Bank Guarantee & Contingency", "Guarantee", 1_450_000.0, "GCC 11", false),
                ),
                scenarios = listOf(
                    FinancialScenario("sc-31", "Base case", 1.0, 26_400_000.0, 45, 5.0, "Awarded LoA pricing"),
                    FinancialScenario("sc-32", "High-cost stress", 1.15, 26_400_000.0, 60, 5.0, "Import tariff stress test"),
                ),
                isDemo = true
            ),
            Tender(
                id = "tnd-4", tenderCode = "STCL-TND-2026-004", referenceNo = "KSDC/EOI/2026/221",
                title = "Karnataka AI & Cloud Employability Labs Deployment (Demo)",
                department = "Karnataka Skill Development Corporation", client = "KSDC Bengaluru",
                portal = "KPPP Portal", category = "EdTech Infrastructure", sector = "IT & Cloud Skilling",
                state = "Karnataka", district = "Bengaluru Urban", location = "Bengaluru & Mysuru",
                tenderType = "QCBS 80:20", submissionDeadline = "2026-11-29", preBidDate = "2026-11-14",
                contractDurationMonths = 18, owner = "Sharad Bhardwaj",
                assignedTeam = listOf("Sharad Bhardwaj", "Rohan Mehta"),
                priority = "Critical", status = "Bid Preparation in Progress", winProbability = 65,
                goNoGoDecision = "Go", estimatedValue = 38_000_000.0, quotedAmount = 36_500_000.0,
                tenderFee = 12_000.0, emdAmount = 760_000.0, pbgPercentage = 5.0,
                aiReviewState = "Draft – Pending Human Review", financeApproved = false,
                budgetLines = listOf(
                    TenderBudgetLine("bl-41", "Cloud Sandbox Credits & Licensing", "Direct", 12_400_000.0, "BOQ A1", false),
                    TenderBudgetLine("bl-42", "Technical Mentors & Delivery Ops", "Direct", 13_800_000.0, "BOQ A2", false),
                    TenderBudgetLine("bl-43", "Overheads & Taxes", "Tax & Contingency", 3_400_000.0, "Finance Std", false),
                ),
                isDemo = true
            ),
            Tender(
                id = "tnd-5", tenderCode = "STCL-TND-2026-005", referenceNo = "RSDC/RFP/2026/607",
                title = "Rajasthan Tourism & Hospitality Finishing Academy (Demo)",
                department = "Rajasthan Skill & Livelihoods Dev. Corp.", client = "RSLDC Jaipur",
                portal = "eProc Rajasthan", category = "Sector Academy", sector = "Hospitality",
                state = "Rajasthan", district = "Jaipur", location = "Jaipur & Udaipur",
                tenderType = "Open L1", consortiumType = "Consortium", submissionDeadline = "2026-12-12",
                preBidDate = "2026-11-26", contractDurationMonths = 12, owner = "Ananya Verma",
                assignedTeam = listOf("Ananya Verma", "Meera Joshi"), priority = "Medium",
                status = "Go/No-Go Pending", winProbability = 45, goNoGoDecision = "Pending",
                estimatedValue = 18_500_000.0, quotedAmount = 17_900_000.0,
                tenderFee = 5_900.0, emdAmount = 370_000.0, pbgPercentage = 3.0, isDemo = true
            ),
        )

        val projects = listOf(
            Project(
                id = "prj-1", projectCode = "STCL-PRJ-2026-001", tenderId = "tnd-1",
                tenderCode = "STCL-TND-2026-001", name = "National Digital Skilling & Assessment Modernization",
                client = "National Skill Development Corporation (NSDC)", sector = "Skill Development",
                projectManager = "Sharad Bhardwaj", team = listOf("Sharad Bhardwaj", "Ananya Verma", "Vikram Nair", "Rohan Mehta"),
                contractValue = 46_200_000.0, budgetedCost = 38_620_000.0, actualCost = 26_450_000.0,
                startDate = "2026-03-20", contractCompletionDate = "2027-06-15", warrantyCompletionDate = "2027-12-15",
                status = "On Track", healthScore = 88, workOrderNo = "WO/NSDC/2026/084",
                deliverables = listOf("12 Modernized Regional Hubs", "Cloud LMS Deployment", "2,400 Assessor Certifications", "Quarterly Audit Reports"),
                requirements = listOf("99.5% LMS Uptime SLA", "Aadhaar-Compliant Biometrics", "ISO 27001 Hosting in India"),
                stakeholders = listOf(
                    ProjectStakeholder("Dr. R. Subramanian", "Program Director", "NSDC"),
                    ProjectStakeholder("Sharad Bhardwaj", "Project & Ops Lead", "Skill Tree Consulting Limited"),
                ),
                isDemo = true
            ),
            Project(
                id = "prj-2", projectCode = "STCL-PRJ-2026-002", tenderId = "tnd-2",
                tenderCode = "STCL-TND-2026-002", name = "UPSDM Vocational Curriculum & Industry Linkage PMU",
                client = "UPSDM Lucknow", sector = "Public Sector Advisory",
                projectManager = "Vikram Nair", team = listOf("Vikram Nair", "Sharad Bhardwaj", "Meera Joshi"),
                contractValue = 30_800_000.0, budgetedCost = 24_750_000.0, actualCost = 19_200_000.0,
                startDate = "2026-05-05", contractCompletionDate = "2028-05-04", warrantyCompletionDate = "2028-11-04",
                status = "At Risk", healthScore = 69, workOrderNo = "WO/UPSDM/2026/419",
                deliverables = listOf("18 Division PMU Desks", "150+ Industry Placement MoUs", "Monthly State MIS"),
                requirements = listOf("Weekly District Collector Packs", "70% Placement Verification"),
                stakeholders = listOf(
                    ProjectStakeholder("A. K. Srivastava, IAS", "Mission Director", "UPSDM"),
                    ProjectStakeholder("Vikram Nair", "PMU Lead", "Skill Tree Consulting Limited"),
                ),
                isDemo = true
            ),
        )

        val rawPbgs = listOf(
            PbgRecord(
                id = "pbg-1", tenderId = "tnd-1", tenderCode = "STCL-TND-2026-001", projectId = "prj-1",
                projectCode = "STCL-PRJ-2026-001", workOrderNo = "WO/NSDC/2026/084",
                client = "National Skill Development Corporation (NSDC)", amount = 2_310_000.0, percentage = 5.0,
                issuingBank = "HDFC Bank Ltd.", bankBranch = "Connaught Place, New Delhi", pbgNo = "PBG-HDFC-2026-9901",
                issueDate = "2026-03-18", submissionDate = "2026-03-20", originalExpiryDate = "2027-01-15",
                claimExpiryDate = "2027-04-15", contractCompletionDate = "2026-06-15", defectLiabilityMonths = 6,
                warrantyCompletionDate = pbg1Elig, releaseEligibilityDate = pbg1Elig, status = "Expiring Soon",
                responsibleOwner = "Sharad Bhardwaj", clientResponse = "Pending formal release letter submission.",
                remarks = "DLP completes Dec 15, 2026; prepare release packet.", isDemo = true
            ),
            PbgRecord(
                id = "pbg-2", tenderId = "tnd-2", tenderCode = "STCL-TND-2026-002", projectId = "prj-2",
                projectCode = "STCL-PRJ-2026-002", workOrderNo = "WO/UPSDM/2026/419", client = "UPSDM Lucknow",
                amount = 1_540_000.0, percentage = 5.0, issuingBank = "ICICI Bank", bankBranch = "Gomti Nagar, Lucknow",
                pbgNo = "PBG-ICIC-2026-4412", issueDate = "2026-05-02", submissionDate = "2026-05-05",
                originalExpiryDate = "2026-12-30", claimExpiryDate = "2027-03-30", contractCompletionDate = "2026-05-10",
                defectLiabilityMonths = 6, warrantyCompletionDate = pbg2Elig, releaseEligibilityDate = pbg2Elig,
                releaseRequestDate = "2026-11-12", clientAckDate = "2026-11-18", status = "Release Requested",
                signedReleaseLetterRef = "STCL-UPSDM-REL-01.pdf", responsibleOwner = "Rajesh Kulkarni",
                clientResponse = "Finance committee sign-off scheduled this week.",
                remarks = "7-day follow-up escalation active.", isDemo = true
            ),
            PbgRecord(
                id = "pbg-3", tenderId = "tnd-3", tenderCode = "STCL-TND-2026-003", projectId = "",
                projectCode = "Pending Conversion", workOrderNo = "LOA/MSME/2026/912",
                client = "MSME Technology Development Centre", amount = 1_320_000.0, percentage = 5.0,
                issuingBank = "State Bank of India", bankBranch = "Nehru Place, New Delhi", pbgNo = "PBG-SBI-2026-7105",
                issueDate = "2026-11-20", submissionDate = "2026-11-22", originalExpiryDate = "2028-02-28",
                claimExpiryDate = "2028-05-28", contractCompletionDate = "2027-01-31", defectLiabilityMonths = 12,
                warrantyCompletionDate = pbg3Elig, releaseEligibilityDate = pbg3Elig, status = "Active",
                responsibleOwner = "Meera Joshi", clientResponse = "Accepted against LoA.",
                remarks = "Link to project upon tender conversion.", isDemo = true
            ),
        )
        val pbgs = rawPbgs.map { p ->
            p.copy(
                releaseLetterDraft = BusinessRules.generatePbgReleaseLetterDraft(
                    p, tenders.find { it.id == p.tenderId }, projects.find { it.id == p.projectId }
                )
            )
        }

        return AppState(
            tenders = tenders,
            emds = listOf(
                EmdRecord(
                    id = "emd-1", tenderId = "tnd-1", tenderCode = "STCL-TND-2026-001",
                    tenderTitle = "National Digital Skilling Modernization", amount = 950_000.0,
                    emdType = "Bank guarantee", bankName = "HDFC Bank Ltd.", instrumentNo = "BG-00419288",
                    paymentRef = "HDFC-BG-2026-1182", issueDate = "2026-02-05", submissionDate = "2026-02-12",
                    expiryDate = "2026-11-28", refundEligibilityDate = "2026-11-20", refundRequestDate = "2026-11-18",
                    status = "Refund Requested", responsiblePerson = "Rajesh Kulkarni",
                    remarks = "Converted to PBG; original BG cancellation awaited.", isDemo = true
                ),
                EmdRecord(
                    id = "emd-2", tenderId = "tnd-3", tenderCode = "STCL-TND-2026-003",
                    tenderTitle = "Green Manufacturing Workforce Program", amount = 550_000.0,
                    emdType = "Online payment", bankName = "ICICI Bank", instrumentNo = "EMD-ONL-3019",
                    paymentRef = "UTR-ICIC2630198812", issueDate = "2026-10-25", submissionDate = "2026-10-26",
                    expiryDate = "2026-12-06", refundEligibilityDate = "2026-12-06",
                    status = "Refund Due", responsiblePerson = "Meera Joshi",
                    remarks = "LoA received; initiate refund post PBG submission.", isDemo = true
                ),
                EmdRecord(
                    id = "emd-3", tenderId = "tnd-4", tenderCode = "STCL-TND-2026-004",
                    tenderTitle = "Karnataka AI & Cloud Employability Labs", amount = 760_000.0,
                    emdType = "Insurance surety bond", bankName = "State Bank of India", instrumentNo = "ISB-774102",
                    paymentRef = "SBI-SB-2026-7741", issueDate = "2026-11-18", submissionDate = "2026-11-22",
                    expiryDate = "2027-05-20", refundEligibilityDate = "2027-02-15",
                    status = "Submitted", responsiblePerson = "Sharad Bhardwaj",
                    remarks = "Submitted online on KPPP portal.", isDemo = true
                ),
            ),
            pbgs = pbgs,
            projects = projects,
            activities = listOf(
                ProjectActivity("act-1", "prj-1", "1.1", "Initiation", "Project Charter & Governance Sign-off", "Kickoff with NSDC committee", "Project initiation", "Approved Charter", "2026-03-20", "2026-03-30", "2026-03-20", "2026-03-29", 10, owner = "Sharad Bhardwaj", plannedPct = 100, actualPct = 100, status = "Completed", isMilestone = true, isCritical = true, budgetedCost = 450_000.0, actualCost = 420_000.0),
                ProjectActivity("act-2", "prj-1", "1.2", "Planning", "Master Baseline Plan & Mobilization", "WBS, RACI and staffing", "Planning", "Baseline Schedule", "2026-04-01", "2026-04-18", "2026-04-01", "2026-04-17", 18, "1.1", owner = "Sharad Bhardwaj", plannedPct = 100, actualPct = 100, status = "Completed", isCritical = true, budgetedCost = 900_000.0, actualCost = 880_000.0),
                ProjectActivity("act-3", "prj-1", "1.3", "Requirements", "LMS & Hardware Tech Specs Freeze", "Lock SRS specs", "Requirement finalization", "SRS v2.0", "2026-04-19", "2026-05-10", "2026-04-20", "2026-05-12", 22, "1.2", owner = "Ananya Verma", plannedPct = 100, actualPct = 100, status = "Completed", isMilestone = true, isCritical = true, budgetedCost = 1_400_000.0, actualCost = 1_460_000.0),
                ProjectActivity("act-4", "prj-1", "1.7", "Procurement", "Biometric & Workstation Procurement", "OEM POs & warranty", "Procurement", "OEM Dispatch", "2026-07-15", "2026-08-25", "2026-07-16", "2026-08-28", 41, "1.6", owner = "Meera Joshi", plannedPct = 100, actualPct = 100, status = "Completed", isCritical = true, budgetedCost = 6_500_000.0, actualCost = 6_720_000.0),
                ProjectActivity("act-5", "prj-1", "1.10", "Configuration", "LMS Cloud Configuration & Role Provisioning", "Tenant SSO & question bank", "Configuration", "Staging Env", "2026-10-15", "2026-11-18", "2026-10-16", "", 34, "1.5", owner = "Rohan Mehta", priority = "Critical", plannedPct = 100, actualPct = 86, status = "Delayed", isCritical = true, budgetedCost = 3_600_000.0, actualCost = 3_420_000.0, delayReason = "External Skill India API sandbox downtime"),
                ProjectActivity("act-6", "prj-1", "1.11", "Integration", "Skill India Digital API Integration", "Encrypted attendance sync", "Integration", "API Cert", "2026-11-10", "2026-12-10", "2026-11-14", "", 30, "1.10", owner = "Rohan Mehta", priority = "Critical", plannedPct = 55, actualPct = 45, status = "In Progress", isMilestone = true, isCritical = true, budgetedCost = 2_800_000.0, actualCost = 1_450_000.0),
                ProjectActivity("act-7", "prj-1", "1.12", "Testing", "Security VAPT & UAT Sign-off", "CERT-In audit & UAT", "Testing", "VAPT Report", "2026-12-11", "2027-01-12", "", "", 32, "1.11", owner = "Ananya Verma", priority = "Critical", plannedPct = 0, actualPct = 0, status = "Not Started", isMilestone = true, isCritical = true, budgetedCost = 2_100_000.0, actualCost = 0.0),
                ProjectActivity("act-8", "prj-1", "1.15", "Closure", "Contract Acceptance & PBG Release Handover", "Completion & NOC", "PBG release", "Release Cert", "2027-05-01", "2027-06-15", "", "", 45, "1.14", owner = "Rajesh Kulkarni", plannedPct = 0, actualPct = 0, status = "Not Started", isMilestone = true, isCritical = true, budgetedCost = 1_120_000.0, actualCost = 0.0),
                ProjectActivity("act-9", "prj-2", "2.1", "PMU Setup", "Lucknow HQ PMU Mobilization", "14 core consultants", "Project initiation", "Mobilization Report", "2026-05-05", "2026-06-05", "2026-05-05", "2026-06-03", 31, owner = "Vikram Nair", plannedPct = 100, actualPct = 100, status = "Completed", isMilestone = true, isCritical = true, budgetedCost = 3_400_000.0, actualCost = 3_320_000.0),
                ProjectActivity("act-10", "prj-2", "2.3", "Industry MoUs", "Employer Linkage Drive (150 MoUs)", "Industrial estate MoUs", "Integration", "150 Signed MoUs", "2026-08-21", "2026-11-15", "2026-08-22", "", 86, "2.2", owner = "Vikram Nair", priority = "Critical", plannedPct = 100, actualPct = 78, status = "Delayed", isMilestone = true, isCritical = true, budgetedCost = 6_200_000.0, actualCost = 5_980_000.0, delayReason = "Legal vetting backlog at 28 SMEs"),
                ProjectActivity("act-11", "prj-2", "2.5", "PBG Release", "Phase-1 Milestone Billing & PBG Follow-Up", "Invoice & PBG review", "PBG release", "Release Confirmation", "2026-11-10", "2026-12-30", "2026-11-12", "", 50, "2.3", owner = "Rajesh Kulkarni", plannedPct = 40, actualPct = 35, status = "In Progress", isMilestone = true, isCritical = true, budgetedCost = 1_950_000.0, actualCost = 1_700_000.0),
            ),
            risks = listOf(
                RiskItem("rsk-1", "prj-1", "Skill India Digital API latency impacting milestone 1.11", "High", "High", "Rohan Mehta", "Queue-based retry middleware + weekly tech sync", "Escalated", true),
                RiskItem("rsk-2", "prj-2", "State treasury Q4 payment cycle delay > 75 days", "Medium", "High", "Rajesh Kulkarni", "Maintain ₹40L credit line buffer", "Open", true),
                RiskItem("rsk-3", "prj-1", "Biometric firmware mismatch in 2 hubs", "Low", "Medium", "Vikram Nair", "OEM standby pool of 15 pre-flashed kits", "Mitigated", true),
                RiskItem("rsk-4", "prj-2", "SME legal turnaround slowing 150-MoU target", "High", "Medium", "Vikram Nair", "Adopt pre-vetted one-page standard MoU", "Open", true),
            ),
            issues = listOf(
                IssueItem("iss-1", "prj-1", "Staging API sandbox credentials expired", "Critical", "Rohan Mehta", "2026-11-26", "New OAuth ticket escalated with NSDC IT", "Escalated", true),
                IssueItem("iss-2", "prj-2", "33 pending employer MoU signatures", "High", "Vikram Nair", "2026-11-30", "Regional roundtables scheduled", "In Progress", true),
                IssueItem("iss-3", "prj-2", "UPSDM PBG release committee quorum postponed", "High", "Rajesh Kulkarni", "2026-11-29", "Follow-up letter delivered", "Open", true),
            ),
            actions = listOf(
                ActionItem("ac-1", "prj-1", "Submit NSDC PBG-9901 release eligibility dossier", "Sharad Bhardwaj", "2026-11-27", "Critical", "In Progress", false, true),
                ActionItem("ac-2", "prj-2", "Escalate overdue UPSDM PBG-4412 release confirmation", "Rajesh Kulkarni", "2026-11-22", "Critical", "Overdue", true, true),
                ActionItem("ac-3", "prj-1", "Upload signed MSME LoA & convert Tender 003", "Ananya Verma", "2026-11-28", "High", "Open", false, true),
                ActionItem("ac-4", "prj-1", "Finalize KSDC technical proposal compliance matrix", "Sharad Bhardwaj", "2026-11-27", "Critical", "In Progress", false, true),
            ),
            transactions = listOf(
                Transaction("tx-1", "2026-11-02", "NSDC Milestone 3 Invoice Receipt (#INV-114)", "Contract Revenue", "income", 4_250_000.0, "RTGS", "STCL-PRJ-2026-001", isDemo = true),
                Transaction("tx-2", "2026-11-04", "UPSDM Q2 PMU Retainer (#INV-109)", "Contract Revenue", "income", 2_680_000.0, "NEFT", "STCL-PRJ-2026-002", isDemo = true),
                Transaction("tx-3", "2026-11-05", "Operations & Faculty Monthly Payroll", "Manpower & Payroll", "expense", 2_150_000.0, "Bank Transfer", isDemo = true),
                Transaction("tx-4", "2026-11-07", "AWS India Cloud Hosting & LMS Cluster", "Cloud & IT Infrastructure", "expense", 485_000.0, "Corporate Card", aiCategorized = true, aiConfidence = 0.96, isDemo = true),
                Transaction("tx-5", "2026-11-09", "HDFC & SBI Bank Guarantee Commission", "EMD & PBG Bank Charges", "expense", 265_000.0, "Auto-Debit", "PBG-SBI-2026-7105", true, 0.98, isDemo = true),
                Transaction("tx-6", "2026-11-11", "Regional Hub Audits Flights & Hotels", "Travel & Site Visits", "expense", 342_000.0, "Corporate Card", aiCategorized = true, aiConfidence = 0.94, isDemo = true),
                Transaction("tx-7", "2026-11-14", "GeM & State e-Tender Fees + Printing", "Bid Operations", "expense", 168_000.0, "NetBanking", "STCL-TND-2026-004", isDemo = true),
                Transaction("tx-8", "2026-11-16", "Corporate Office Lease & Utilities", "Office & Overheads", "expense", 420_000.0, "NEFT", isDemo = true),
                Transaction("tx-9", "2026-11-18", "Biometric Kiosk Replacements", "Hardware & Delivery", "expense", 610_000.0, "RTGS", "STCL-PRJ-2026-001", isDemo = true),
                Transaction("tx-10", "2026-11-20", "Legal Counsel — JV Agreement", "Bid Operations", "expense", 95_000.0, "NEFT", "STCL-TND-2026-005", true, 0.91, isDemo = true),
                Transaction("tx-11", "2026-11-22", "MSME Green Mfg Advisory Retainer", "Advisory Income", "income", 850_000.0, "RTGS", "STCL-TND-2026-003", isDemo = true),
                Transaction("tx-12", "2026-10-12", "October NSDC Milestone 2 Receipt", "Contract Revenue", "income", 6_400_000.0, "RTGS", isDemo = true),
                Transaction("tx-13", "2026-10-18", "October Payroll & Operations Spend", "Manpower & Payroll", "expense", 3_920_000.0, "Bank Transfer", isDemo = true),
                Transaction("tx-14", "2026-09-15", "September Contract Billing & Advisory", "Contract Revenue", "income", 5_850_000.0, "RTGS", isDemo = true),
                Transaction("tx-15", "2026-09-22", "September Operating Expenses", "Manpower & Payroll", "expense", 4_180_000.0, "Bank Transfer", isDemo = true),
                Transaction("tx-16", "2026-08-14", "August Project Receipts", "Contract Revenue", "income", 5_120_000.0, "RTGS", isDemo = true),
                Transaction("tx-17", "2026-08-21", "August Procurement & Payroll", "Hardware & Delivery", "expense", 3_740_000.0, "RTGS", isDemo = true),
            ),
            budgets = listOf(
                BudgetCategory("bud-1", "Manpower & Payroll", 2_400_000.0, 85, true),
                BudgetCategory("bud-2", "Cloud & IT Infrastructure", 500_000.0, 80, true),
                BudgetCategory("bud-3", "EMD & PBG Bank Charges", 300_000.0, 80, true),
                BudgetCategory("bud-4", "Travel & Site Visits", 300_000.0, 80, true),
                BudgetCategory("bud-5", "Bid Operations", 250_000.0, 80, true),
                BudgetCategory("bud-6", "Office & Overheads", 450_000.0, 85, true),
                BudgetCategory("bud-7", "Hardware & Delivery", 700_000.0, 85, true),
            ),
            documents = listOf(
                DocumentRecord("doc-1", "NSDC_PMKVY4_RFP_Final.pdf", "Request for Proposal", "PDF", "2.1", "2026-01-14", "Sharad Bhardwaj", "Approved", confidentiality = "Internal", relatedType = "Tender", relatedId = "tnd-1", relatedCode = "STCL-TND-2026-001", checksum = "sha256:9f82c1a0", isDemo = true),
                DocumentRecord("doc-2", "NSDC_Work_Order_084.pdf", "Work Order", "PDF", "1.0", "2026-03-14", "Sharad Bhardwaj", "Approved", confidentiality = "Confidential", relatedType = "Project", relatedId = "prj-1", relatedCode = "STCL-PRJ-2026-001", checksum = "sha256:4a11e9d3", isDemo = true),
                DocumentRecord("doc-3", "PBG_HDFC_9901_Original.pdf", "PBG documents", "PDF", "1.0", "2026-03-20", "Rajesh Kulkarni", "Approved", "2027-01-15", "Restricted", "PBG", "pbg-1", "PBG-HDFC-2026-9901", "sha256:7c30b411", isDemo = true),
                DocumentRecord("doc-4", "KSDC_AI_Labs_NIT.pdf", "Notice Inviting Tender", "PDF", "1.0", "2026-11-05", "Sharad Bhardwaj", "Approved", confidentiality = "Internal", relatedType = "Tender", relatedId = "tnd-4", relatedCode = "STCL-TND-2026-004", checksum = "sha256:5e22f890", isDemo = true),
                DocumentRecord("doc-5", "KSDC_Technical_Proposal_Draft.docx", "Technical proposal", "DOCX", "1.4", "2026-11-22", "Ananya Verma", "Pending Review", confidentiality = "Confidential", relatedType = "Tender", relatedId = "tnd-4", relatedCode = "STCL-TND-2026-004", checksum = "sha256:1b44d012", isDemo = true),
                DocumentRecord("doc-6", "MSME_GreenMfg_LOA_912.pdf", "Letter of Award", "PDF", "1.0", "2026-11-19", "Ananya Verma", "Approved", confidentiality = "Confidential", relatedType = "Tender", relatedId = "tnd-3", relatedCode = "STCL-TND-2026-003", checksum = "sha256:8d91c773", isDemo = true),
                DocumentRecord("doc-7", "UPSDM_PBG_Release_Request_Signed.pdf", "PBG release correspondence", "PDF", "1.0", "2026-11-12", "Rajesh Kulkarni", "Approved", confidentiality = "Confidential", relatedType = "PBG", relatedId = "pbg-2", relatedCode = "PBG-ICIC-2026-4412", checksum = "sha256:2f71a662", isDemo = true),
            ),
            goals = listOf(
                QuarterlyGoal("g-1", category = "Pipeline", name = "Tender Value Identified", targetValue = 180.0, actualValue = 164.5, unit = "₹ Cr", owner = "Sharad Bhardwaj", targetDate = "2026-12-31", status = "On Track", isDemo = true),
                QuarterlyGoal("g-2", category = "Bidding", name = "Number of Bids Submitted", targetValue = 12.0, actualValue = 9.0, unit = "Bids", owner = "Ananya Verma", targetDate = "2026-12-31", status = "On Track", isDemo = true),
                QuarterlyGoal("g-3", category = "Performance", name = "Bid Win Rate", targetValue = 35.0, actualValue = 42.8, unit = "%", owner = "Sharad Bhardwaj", targetDate = "2026-12-31", status = "Achieved", isDemo = true),
                QuarterlyGoal("g-4", category = "Revenue", name = "Awarded Contract Value", targetValue = 110.0, actualValue = 103.4, unit = "₹ Cr", owner = "Managing Director", targetDate = "2026-12-31", status = "On Track", isDemo = true),
                QuarterlyGoal("g-5", category = "Finance", name = "Gross Margin Target", targetValue = 22.0, actualValue = 20.8, unit = "%", owner = "Rajesh Kulkarni", targetDate = "2026-12-31", status = "At Risk", isDemo = true),
                QuarterlyGoal("g-6", category = "Treasury", name = "EMD Refund Recovery", targetValue = 25.0, actualValue = 18.5, unit = "₹ L", owner = "Rajesh Kulkarni", targetDate = "2026-12-31", status = "At Risk", isDemo = true),
                QuarterlyGoal("g-7", category = "Treasury", name = "PBG Release Realization", targetValue = 40.0, actualValue = 24.0, unit = "₹ L", owner = "Sharad Bhardwaj", targetDate = "2026-12-31", status = "Behind", isDemo = true),
                QuarterlyGoal("g-8", category = "Delivery", name = "On-Time Milestones", targetValue = 90.0, actualValue = 84.0, unit = "%", owner = "Vikram Nair", targetDate = "2026-12-31", status = "At Risk", isDemo = true),
            ),
            approvals = listOf(
                ApprovalItem("apr-1", "Go/No-Go Decision", "tnd-5", "STCL-TND-2026-005", "Rajasthan Tourism & Hospitality Academy", "Ananya Verma", "Sharad Bhardwaj", level = 1, requestedAt = "2026-11-22T09:15:00Z", status = "Pending", comments = "Consortium JV term sheet attached; requesting Go approval.", history = listOf(ApprovalHistoryEntry("Ananya Verma", "Submitted", "2026-11-22T09:15:00Z", "Initial evaluation done")), isDemo = true),
                ApprovalItem("apr-2", "Tender Budget Approval", "tnd-3", "STCL-TND-2026-003", "Green Manufacturing Workforce Budget", "Ananya Verma", "Rajesh Kulkarni", level = 2, requestedAt = "2026-11-21T14:30:00Z", status = "Pending", comments = "Finance authorization required per Business Rule #3.", history = listOf(ApprovalHistoryEntry("Ananya Verma", "Submitted", "2026-11-21T14:30:00Z", "AI draft validated")), isDemo = true),
                ApprovalItem("apr-3", "PBG Release Request", "pbg-1", "PBG-HDFC-2026-9901", "NSDC PBG Release Dossier (₹23.10 L)", "Sharad Bhardwaj", "Rajesh Kulkarni", level = 1, requestedAt = "2026-11-23T06:40:00Z", status = "Pending", comments = "Pre-approving release request letter.", history = listOf(ApprovalHistoryEntry("Sharad Bhardwaj", "Submitted", "2026-11-23T06:40:00Z", "Draft letter generated")), isDemo = true),
                ApprovalItem("apr-4", "Final Bid Submission", "tnd-4", "STCL-TND-2026-004", "KSDC AI & Cloud Labs Pack", "Sharad Bhardwaj", "Managing Director", level = 2, requestedAt = "2026-11-23T11:00:00Z", status = "Pending", comments = "Pending financial proposal upload.", history = listOf(ApprovalHistoryEntry("Sharad Bhardwaj", "Submitted", "2026-11-23T11:00:00Z", "Tech pack ready")), isDemo = true),
            ),
            notifications = listOf(
                NotificationItem("ntf-1", "EMD Expiry & Refund Follow-Up", "BG-00419288", "NSDC EMD (₹9.50 L)", "Collect original BG cancellation from NSDC", "Rajesh Kulkarni", "2026-11-28", 4, "Critical", "Sharad Bhardwaj", false, "Email", "2026-11-24T02:30:00Z"),
                NotificationItem("ntf-2", "PBG Release Escalation", "PBG-ICIC-2026-4412", "UPSDM PBG Release (₹15.40 L)", "Escalate client committee approval", "Rajesh Kulkarni", "2026-11-10", -14, "Critical", "Managing Director", false, "In-App", "2026-11-24T02:30:00Z"),
                NotificationItem("ntf-3", "Monthly Budget Exceeded", "BUD-TRAVEL", "Travel & Site Visits (114%)", "Review ₹42,000 overrun in regional travel", "Meera Joshi", "2026-11-30", 6, "High", "Rajesh Kulkarni", false, "Push", "2026-11-24T03:00:00Z"),
                NotificationItem("ntf-4", "Tender Submission Deadline", "STCL-TND-2026-004", "KSDC AI & Cloud Labs", "Upload Financial Proposal on KPPP", "Sharad Bhardwaj", "2026-11-29", 5, "Critical", "COO", false, "Email", "2026-11-24T03:15:00Z"),
            ),
            notificationRules = listOf(
                NotificationRule("nr-1", "Tender Submission Deadline", UserRoles.TENDER_MANAGER, "Tender Owner", "Tender Admin", "30/15/7/3/0 days before", 2, "COO / Ops Lead", true),
                NotificationRule("nr-2", "EMD Expiry & Refund Due", UserRoles.FINANCE_MANAGER, "Responsible Person", "Finance Manager", "30/15/7/3/0 + Daily overdue", 2, "CFO / Super Admin", true),
                NotificationRule("nr-3", "PBG Release Eligibility", UserRoles.FINANCE_MANAGER, "PBG Owner", "Project Manager", "30/15/7/3/0 + 7d overdue", 3, "Managing Director", true),
                NotificationRule("nr-4", "Budget Threshold Breach", UserRoles.FINANCIAL_ANALYST, "Finance Team", "Sharad Bhardwaj", "Instant + Daily 9 AM IST", 1, "Finance Manager", true),
            ),
            weeklyReports = listOf(
                WeeklyReportRecord(
                    id = "wr-2026-w47", weekLabel = "Week 47 · 23 Nov 2026 (Demo)", generatedAt = "2026-11-23T02:30:00Z",
                    generatedBy = "Automated Scheduler (STCL PMO)",
                    deliveryLog = listOf(
                        WeeklyDeliveryLog("ssharadbhardwaj@gmail.com", UserRoles.SUPER_ADMIN, "2026-11-23T02:30:04Z", "Delivered"),
                        WeeklyDeliveryLog("finance.head@skilltreeconsulting.in", UserRoles.FINANCE_MANAGER, "2026-11-23T02:30:05Z", "Delivered"),
                    ),
                    summaryHighlights = listOf(
                        WeeklyHighlight("1. Executive Summary", "₹16.45 Cr Active Pipeline", "5 tracked tenders, 2 active projects, 42.8% win rate."),
                        WeeklyHighlight("2. EMD & PBG Exposure", "₹22.60 L EMD · ₹51.70 L PBG", "1 EMD refund requested, 1 PBG release overdue."),
                        WeeklyHighlight("3. Project Variance", "84% On-Time Milestones", "2 delayed activities with corrective actions."),
                        WeeklyHighlight("4. Cash Flow", "+₹33.20 L Nov Surplus", "Travel & Site Visits at 114% of monthly cap."),
                    ),
                    isDemo = true
                )
            ),
            users = listOf(
                UserAccount("usr-1", "Sharad Bhardwaj", "ssharadbhardwaj@gmail.com", department = "Internal Operations", designation = "Assistant Manager – Operations", role = UserRoles.SUPER_ADMIN, secondaryRole = "Tender & Project Ops Manager", lastLogin = "2026-11-24T08:40:00Z"),
                UserAccount("usr-2", "Ananya Verma", "ananya.verma@skilltreeconsulting.in", department = "Bid Desk", designation = "Senior Tender Manager", role = UserRoles.TENDER_MANAGER, biometricEnrolled = true, lastLogin = "2026-11-24T07:12:00Z"),
                UserAccount("usr-3", "Rajesh Kulkarni", "rajesh.k@skilltreeconsulting.in", department = "Finance & Treasury", designation = "Finance Manager", role = UserRoles.FINANCE_MANAGER, biometricEnrolled = true, lastLogin = "2026-11-24T06:55:00Z"),
                UserAccount("usr-4", "Vikram Nair", "vikram.nair@skilltreeconsulting.in", department = "Project Delivery", designation = "Program Manager", role = UserRoles.PROJECT_MANAGER, lastLogin = "2026-11-23T15:30:00Z"),
                UserAccount("usr-5", "Meera Joshi", "meera.joshi@skilltreeconsulting.in", department = "Finance Analytics", designation = "Financial Analyst", role = UserRoles.FINANCIAL_ANALYST, lastLogin = "2026-11-24T05:45:00Z"),
                UserAccount("usr-6", "Rohan Mehta", "rohan.mehta@skilltreeconsulting.in", department = "Internal Operations", designation = "Technical Operations Lead", role = UserRoles.OPERATIONS_USER, mfaEnabled = false, lastLogin = "2026-11-23T12:10:00Z"),
            ),
            integrations = listOf(
                IntegrationConfig("int-1", "Firebase Firestore Cloud Sync", "Cloud Database & Auth", "OAuth 2.0", "Connected", "firestore.googleapis.com", "Live", "Exponential backoff (3x)", true),
                IntegrationConfig("int-2", "Gemini AI via Firebase AI Logic", "AI Processing", "OAuth 2.0", "Connected", "firebase.ai", "Live", "Auto failover (hydrogen → flash-lite)", true),
                IntegrationConfig("int-3", "Android BiometricPrompt Security", "Device Security", "OAuth 2.0", "Connected", "Android Keystore", "Live", "Hardware enclave", true),
                IntegrationConfig("int-4", "Native PDF & CSV Report Exporter", "Reporting", "Webhook HMAC", "Connected", "FileProvider", "Ready", "On-device generation", true),
            ),
            auditLogs = listOf(
                AuditLogEntry("aud-1", "2026-11-24T08:40:00Z", "Sharad Bhardwaj", UserRoles.SUPER_ADMIN, "Mobile · Android", "Session", "USR-1", "Login & RBAC Verified", "—", "Active Session (IST)", "Google Sign-In verified"),
                AuditLogEntry("aud-2", "2026-11-23T11:05:00Z", "Ananya Verma", UserRoles.TENDER_MANAGER, "Desktop Web", "Tender", "STCL-TND-2026-003", "AI Document Analysis Run", "Not Run", "Draft – Pending Human Review", "RFP & BOQ parsed"),
                AuditLogEntry("aud-3", "2026-11-22T09:42:00Z", "Rajesh Kulkarni", UserRoles.FINANCE_MANAGER, "Tablet", "PBG", "PBG-ICIC-2026-4412", "Release Follow-up Escalated", "Release Requested", "Escalation Sent", "Overdue > 7 days"),
            ),
            rfpPlans = listOf(
                RfpPrepPlan(
                    id = "rfp-plan-1", createdAt = "2026-11-23T10:30:00Z",
                    rfpFileName = "KSDC_AI_Cloud_Employability_Labs_RFP_2026.pdf",
                    tenderTitle = "Karnataka AI & Cloud Employability Labs Deployment (Demo)",
                    client = "Karnataka Skill Development Corporation (KSDC)",
                    referenceNo = "KSDC/EOI/2026/221", estimatedValue = 38_000_000.0,
                    emdAmount = 760_000.0, submissionDeadline = "2026-11-29", readinessScore = 86,
                    eligibilitySummary = listOf(
                        "Minimum average annual turnover of ₹15 Cr in the last 3 audited FYs (CA UDIN required).",
                        "Minimum 3 completed government skilling or digital lab contracts >= ₹1.5 Cr each.",
                        "Active ISO 9001:2015 and ISO/IEC 27001:2022 certifications.",
                        "Non-blacklisting self-declaration on ₹100 non-judicial stamp paper.",
                    ),
                    credentialsChecklist = listOf(
                        RfpCredentialItem("c1", "Statutory & Corporate", "Incorporation, PAN, GSTIN & MSME Udyam", true, "Clause 4.1", "Sharad Bhardwaj", "Ready", "Verified active"),
                        RfpCredentialItem("c2", "Financial & Turnover", "3-Yr Audited Balance Sheets + CA UDIN Certificate", true, "Clause 4.2", "Rajesh Kulkarni", "Ready", "UDIN stamped"),
                        RfpCredentialItem("c3", "Technical & Experience", "3 Work Orders + Completion Certificates", true, "Clause 4.3", "Ananya Verma", "Ready", "NSDC & UPSDM packs ready"),
                        RfpCredentialItem("c4", "Commercial & Annexure", "EMD BG (₹7.60 L) & Tender Fee Receipt", true, "Clause 3.5", "Rajesh Kulkarni", "In Progress", "HDFC BG dispatch scheduled"),
                        RfpCredentialItem("c5", "Statutory & Corporate", "PoA Board Resolution + Non-Blacklisting Affidavit", true, "Annexure II", "Sharad Bhardwaj", "Pending", "Notarization pending"),
                        RfpCredentialItem("c6", "Portal & Signing", "Class-3 DSC mapped on KPPP Portal", true, "ITB 2.4", "Ananya Verma", "Ready", "Valid till Aug 2027"),
                    ),
                    filingSop = listOf(
                        RfpSopStep(1, "NIT & Corrigendum", "Download Complete RFP, BoQ & Corrigenda", "Freeze eligibility matrix and log pre-bid queries.", "Ananya Verma", "T-14 Days", "Corrigendum Checklist"),
                        RfpSopStep(2, "Go/No-Go & Budget", "Management Go & Finance Lock", "Validate base/best/worst scenarios and cash impact.", "Rajesh Kulkarni", "T-10 Days", "Approved Budget"),
                        RfpSopStep(3, "Credentials Dossier", "Compile & Paginate PQ Pack", "Assemble statutory, UDIN, ISO & work order PDFs.", "Sharad Bhardwaj", "T-5 Days", "PQ_Credentials.pdf"),
                        RfpSopStep(4, "Technical Proposal", "Finalize Approach & Compliance Matrix", "Map RFP criteria to page numbers + OEM MAFs.", "Rohan Mehta", "T-3 Days", "Tech_Proposal.pdf"),
                        RfpSopStep(5, "BoQ & DSC Upload", "Validate BoQ & Submit 24h Early", "Verify GST totals and upload via Class-3 DSC.", "Sharad Bhardwaj", "T-1 Day", "Portal Receipt PDF"),
                    ),
                    projectPlan = listOf(
                        RfpProjectPhasePlan("1. Initiation & Mobilization", "Contract signing, PBG (5%), PMU kickoff, site survey.", "Inception Report", 3, "Project Manager", "Power/LAN delays → Pre-dispatch checklist"),
                        RfpProjectPhasePlan("2. Procurement & Cloud Setup", "Workstations, biometric kits, cloud GPU & LMS setup.", "OEM Challans & UAT", 5, "Technical Lead", "Lead time → Dual-vendor buffer"),
                        RfpProjectPhasePlan("3. Commissioning & Training", "Lab install, faculty ToT, 3,600 trainee onboarding.", "Commissioning Certs", 8, "Operations Lead", "Trainer gaps → 20% reserve pool"),
                        RfpProjectPhasePlan("4. Assessment & PBG Release", "3rd-party assessments, warranty & PBG release NOC.", "Completion Cert & NOC", 10, "PM & Finance", "Slow billing → Weekly sign-offs"),
                    ),
                    shareCode = "STCL-RFP-2026-KSDC",
                    isDemo = true
                )
            ),
            settings = SystemSettings(
                weeklyRecipients = listOf(
                    WeeklyRecipient("wr-rec-1", "Sharad Bhardwaj", "ssharadbhardwaj@gmail.com", UserRoles.SUPER_ADMIN, true),
                    WeeklyRecipient("wr-rec-2", "Sharad Bhardwaj (Official)", "sharad.bhardwaj@skilltree.org.in", "Executive Management", true),
                )
            ),
            lastSyncedAt = Instant.now().toString()
        )
    }
}
