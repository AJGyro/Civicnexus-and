package com.example.data.model

enum class AppRoleMode(val label: String) {
    PANCHAYAT("Panchayat"),
    CITIZEN("Citizen"),
    PUBLIC_TRANSPARENCY("Public")
}

enum class UserRole(val label: String, val badgeShort: String) {
    CITIZEN("Citizen", "CITIZEN"),
    PANCHAYAT_ADMIN("Panchayat Admin", "ADMIN"),
    PANCHAYAT_OFFICIAL("Panchayat Official", "OFFICIAL"),
    RESOLVER_DEPT("Resolver / Department", "RESOLVER"),
    NGO_CSR("NGO / CSR Partner", "NGO / CSR"),
    PUBLIC_VIEWER("Public Viewer", "PUBLIC"),
    SUPER_ADMIN("Super Admin", "SUPER ADMIN");

    fun toLegacyMode(): AppRoleMode = when (this) {
        CITIZEN -> AppRoleMode.CITIZEN
        PUBLIC_VIEWER -> AppRoleMode.PUBLIC_TRANSPARENCY
        else -> AppRoleMode.PANCHAYAT
    }
}

enum class VerificationStatus(val label: String) {
    PENDING("Pending Verification"),
    VERIFIED("Verified"),
    SUSPENDED("Suspended")
}

enum class AccountStatus(val label: String) {
    ACTIVE("Active"),
    PENDING_VERIFICATION("Pending Verification"),
    DEACTIVATED("Deactivated")
}

enum class SyncStatus(val label: String) {
    ONLINE("ONLINE"),
    OFFLINE("OFFLINE"),
    SYNCING("SYNCING")
}

enum class Permission {
    VIEW_DASHBOARD,
    VIEW_PROBLEMS,
    SUBMIT_PROBLEM,
    VIEW_PRIORITY_QUEUE,
    APPROVE_PRIORITY,
    VIEW_RECURRING_CLUSTERS,
    VIEW_PREDICTIVE_RISK,
    RUN_DECISIONLAB,
    VIEW_MAP,
    ASSIGN_RESOLVER,
    UPDATE_CASE_STATUS,
    REVIEW_EVIDENCE,
    UPLOAD_COMPLETION_EVIDENCE,
    VIEW_GOV_WORKS,
    VIEW_REPORTS,
    VIEW_AUDIT_LOG,
    MANAGE_PANCHAYATS,
    MANAGE_USERS,
    VIEW_SENSITIVE_CASES,
    VIEW_CITIZEN_CONTACTS,
    VIEW_SYSTEM_CONFIG
}

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    TAMIL("ta", "தமிழ்"),
    HINDI("hi", "हिन्दी")
}

enum class IssueCategory(val displayName: String) {
    DRAINAGE("Drainage"),
    WATER("Water"),
    ROADS("Roads"),
    SANITATION("Sanitation"),
    WASTE("Waste"),
    STREET_LIGHTING("Street Lighting"),
    HEALTH("Health"),
    EDUCATION("Education"),
    WELFARE("Welfare"),
    INFRASTRUCTURE("Infrastructure"),
    SAFETY("Safety"),
    LIVELIHOOD("Livelihood")
}

enum class IssueStatus(val displayName: String, val stepIndex: Int) {
    SUBMITTED("Submitted", 0),
    AI_ANALYSED("AI Analysed", 1),
    PRIORITISED("Prioritised", 2),
    ASSIGNED("Assigned", 3),
    IN_PROGRESS("In Progress", 4),
    VERIFICATION("Verification", 5),
    RESOLVED("Resolved", 6)
}

enum class RiskLevel(val label: String) {
    HIGH("HIGH"),
    MEDIUM("MEDIUM"),
    LOW("LOW")
}

enum class DataProvenance(val badgeText: String) {
    OFFICIAL_PUBLIC("OFFICIAL PUBLIC DATA"),
    CIVICNEXUS_AI("CIVICNEXUS AI ANALYSIS"),
    SYNTHETIC_PROTOTYPE("SYNTHETIC PROTOTYPE DATA"),
    SIMULATED_ESTIMATE("SIMULATED ESTIMATE"),
    MODELLED_SCENARIO("MODELLED SCENARIO")
}

enum class WorkStatus(val label: String) {
    TENDER("Tender"),
    APPROVED("Approved"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    UNKNOWN("Unknown")
}

enum class ResolverTrack(val label: String) {
    EMERGENCY("Emergency Track"),
    STATUTORY("Statutory Track"),
    SUPPORT("Support Track")
}

enum class ResolverType(val label: String) {
    PANCHAYAT("Panchayat"),
    GOVERNMENT_DEPT("Government Department"),
    NGO("NGO"),
    CSR_PARTNER("CSR Partner"),
    CHARITY("Charity"),
    COMMUNITY_ORG("Community Organisation")
}

enum class InterventionType(
    val id: String,
    val title: String,
    val baseCostInr: Int,
    val baseDays: Int,
    val baseRiskReductionPct: Double,
    val baseRecurrenceDropRatio: Double,
    val populationCoverageRatio: Double,
    val durabilityWeight: Double
) {
    DRAIN_CLEANING(
        id = "desilting",
        title = "Drain Cleaning / Desilting",
        baseCostInr = 35_000,
        baseDays = 3,
        baseRiskReductionPct = 31.0,
        baseRecurrenceDropRatio = 0.61,
        populationCoverageRatio = 0.60,
        durabilityWeight = 0.55
    ),
    DRAIN_RECONSTRUCTION(
        id = "reconstruction",
        title = "Drain Reconstruction",
        baseCostInr = 180_000,
        baseDays = 30,
        baseRiskReductionPct = 67.0,
        baseRecurrenceDropRatio = 0.78,
        populationCoverageRatio = 0.93,
        durabilityWeight = 0.95
    ),
    ADDITIONAL_CHANNEL(
        id = "additional_channel",
        title = "Additional Drainage Channel",
        baseCostInr = 125_000,
        baseDays = 21,
        baseRiskReductionPct = 54.0,
        baseRecurrenceDropRatio = 0.70,
        populationCoverageRatio = 0.82,
        durabilityWeight = 0.85
    ),
    WASTE_REMOVAL_CAMPAIGN(
        id = "waste_campaign",
        title = "Waste Removal Campaign",
        baseCostInr = 18_000,
        baseDays = 2,
        baseRiskReductionPct = 22.0,
        baseRecurrenceDropRatio = 0.44,
        populationCoverageRatio = 0.52,
        durabilityWeight = 0.40
    ),
    STREETLIGHT_REPLACEMENT(
        id = "streetlight_replacement",
        title = "Streetlight Replacement",
        baseCostInr = 42_000,
        baseDays = 5,
        baseRiskReductionPct = 48.0,
        baseRecurrenceDropRatio = 0.72,
        populationCoverageRatio = 0.75,
        durabilityWeight = 0.80
    ),
    WATER_SUPPLY_IMPROVEMENT(
        id = "water_supply_improvement",
        title = "Water Supply Improvement",
        baseCostInr = 95_000,
        baseDays = 14,
        baseRiskReductionPct = 58.0,
        baseRecurrenceDropRatio = 0.74,
        populationCoverageRatio = 0.88,
        durabilityWeight = 0.86
    )
}

enum class GisLayer(val label: String) {
    PANCHAYAT_BOUNDARY("Panchayat Boundary"),
    WARD_BOUNDARY("Ward Boundary"),
    GOVERNMENT_WORKS("Government Works"),
    ISSUES("Issues"),
    RECURRING_PROBLEMS("Recurring Problems"),
    RISK_HOTSPOTS("Risk Hotspots")
}

enum class BountyStatus(val label: String) {
    PLANNED("Planned"),
    FUNDING_REQUIRED("Funding Required"),
    PARTNER_REQUIRED("Partner Required"),
    APPROVAL_PENDING("Approval Pending"),
    FUNDED("Funded"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    VERIFIED("Verified")
}
