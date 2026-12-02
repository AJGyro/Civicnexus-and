package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "panchayats")
data class Panchayat(
    @PrimaryKey val id: String,
    val name: String,
    val blockName: String,
    val districtName: String,
    val stateName: String,
    val lgdCode: String,
    val centerLat: Double,
    val centerLng: Double,
    val officialPopulation: Int?, // null if official figure unavailable
    val wardCount: Int,
    val dataSourceNote: String,
    val pincode: String = "600116",
    val status: String = "ACTIVE",
    val contactOffice: String = "Gram Panchayat Office",
    val lastUpdatedDate: String = "2025-11-15"
)

@Entity(tableName = "villages")
data class Village(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val name: String,
    val lgdVillageCode: String,
    val lat: Double,
    val lng: Double
)

@Entity(tableName = "wards")
data class Ward(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val wardNumber: Int,
    val name: String,
    val centerLat: Double,
    val centerLng: Double,
    val estimatedHouseholds: Int
)

@Entity(tableName = "issues")
data class Issue(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val wardNumber: Int,
    val title: String,
    val description: String,
    val category: String,
    val status: String,
    val lat: Double,
    val lng: Double,
    val severity: Double,          // 0.0 - 1.0
    val peopleAffected: Int,
    val vulnerability: Double,     // 0.0 - 1.0
    val safetyRisk: Double,        // 0.0 - 1.0
    val daysPending: Int,
    val frequencyFactor: Double,   // 0.0 - 1.0
    val recurrenceCount: Int,
    val priorityScore: Int,        // 0 - 100
    val recurrenceLevel: String,   // HIGH / MEDIUM / LOW
    val clusterId: String?,
    val reportedAtMillis: Long,
    val reporterContactOptional: String?,
    val isEmergency: Boolean = false,
    val provenance: String = DataProvenance.SYNTHETIC_PROTOTYPE.name,
    val complaintCode: String = "",
    val citizenId: String? = null,
    val villageId: String? = null,
    val assignedResolverId: String? = null,
    val isSensitive: Boolean = false,
    val priorityApprovedBy: String? = null,
    val priorityApprovalStatus: String = "AI_SUGGESTED", // AI_SUGGESTED / APPROVED / MODIFIED / REJECTED
    val citizenFeedback: String? = null,
    val citizenRating: Int? = null,
    val syncStatus: String = "SYNCED", // SYNCED / QUEUED_OFFLINE
    val originalLanguage: String = "en",
    val translatedTitleEn: String? = null,
    val translatedDescriptionEn: String? = null,
    val villageName: String? = null
)

@Entity(tableName = "issue_evidence")
data class IssueEvidence(
    @PrimaryKey val id: String,
    val issueId: String,
    val stage: String, // BEFORE / WORK / AFTER
    val uriOrDrawable: String,
    val timestampMillis: Long,
    val gpsLat: Double?,
    val gpsLng: Double?,
    val duplicateScore: Double,
    val similarityScore: Double,
    val confidencePercent: Int
)

@Entity(tableName = "issue_clusters")
data class IssueCluster(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val wardNumber: Int,
    val category: String,
    val label: String,
    val reportCount: Int,
    val radiusMeters: Int,
    val windowMonths: Int,
    val centerLat: Double,
    val centerLng: Double,
    val recurrenceLevel: String,
    val priorityScore: Int,
    val predictedRisk: String,
    val affectedPopulation: Int
)

@Entity(tableName = "priority_scores")
data class PriorityScoreRecord(
    @PrimaryKey val issueId: String,
    val totalScore: Int,
    val severityPct: Int,
    val peopleAffectedPct: Int,
    val vulnerabilityPct: Int,
    val safetyRiskPct: Int,
    val recurrencePct: Int,
    val pendingDurationPct: Int,
    val frequencyPct: Int,
    val explanation: String
)

@Entity(tableName = "predictions")
data class PredictionRecord(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val wardNumber: Int,
    val category: String,
    val horizonDays: Int,
    val riskLevel: String,
    val confidencePercent: Int,
    val trendSeriesCsv: String,
    val rainfallSeriesCsv: String,
    val reason: String,
    val dataUsed: String,
    val limitations: String
)

@Entity(tableName = "government_works")
data class GovernmentWork(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val workTitle: String,
    val category: String,
    val locationLabel: String,
    val wardNumber: Int,
    val financialYear: String,
    val estimatedValueInr: Long,
    val status: String, // TENDER / APPROVED / IN_PROGRESS / COMPLETED / UNKNOWN
    val sourceName: String,
    val sourceUrl: String = "https://egramswaraj.gov.in/",
    val sourceDate: String = "FY 2025-26",
    val collectionDate: String = "2025-11-15",
    val dataType: String = DataProvenance.OFFICIAL_PUBLIC.name,
    val lat: Double,
    val lng: Double
)

@Entity(tableName = "resolvers")
data class Resolver(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,   // ResolverType
    val track: String,  // ResolverTrack
    val categoriesCsv: String,
    val panchayatsCsv: String,
    val pastSuccessRate: Double,
    val responseSpeedScore: Double,
    val capacityScore: Double,
    val hasConsent: Boolean,
    val isVerifiedOrg: Boolean = true,
    val isPrototypeOrg: Boolean = true
)

@Entity(tableName = "resolver_assignments")
data class ResolverAssignment(
    @PrimaryKey val id: String,
    val issueId: String,
    val resolverId: String,
    val resolverName: String,
    val track: String,
    val matchScorePercent: Int,
    val approvedByOfficial: Boolean,
    val assignedAtMillis: Long
)

@Entity(tableName = "decision_scenarios")
data class DecisionScenario(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val problemId: String,
    val problemLabel: String,
    val currentRisk: Int,
    val recurringReports: Int,
    val affectedPopulation: Int,
    val budgetInr: Int,
    val workforce: Int,
    val implementationDays: Int,
    val recommendedInterventionId: String,
    val recommendedInterventionName: String,
    val recommendedScore: Int,
    val bestShortTermId: String,
    val bestLongTermId: String,
    val explanationWhy: String,
    val dataUsed: String,
    val limitations: String,
    val createdAtMillis: Long
)

@Entity(tableName = "decision_results")
data class DecisionResult(
    @PrimaryKey val id: String,
    val scenarioId: String,
    val interventionId: String,
    val interventionName: String,
    val isNoAction: Boolean,
    val estimatedCostInr: Int,
    val riskBefore: Int,
    val riskAfter: Int,
    val riskReductionPercent: Int,
    val recurrenceBefore: Int,
    val recurrenceAfter: Int,
    val peopleBenefited: Int,
    val implementationDays: Int,
    val impactPerThousandRupees: Double,
    val decisionScore: Int,
    val feasibilityLabel: String,
    val prosSummary: String
)

@Entity(tableName = "verifications")
data class VerificationRecord(
    @PrimaryKey val id: String,
    val issueId: String,
    val beforeUri: String,
    val workUri: String?,
    val afterUri: String,
    val similarityPercent: Int,
    val duplicateDetected: Boolean,
    val metadataConsistent: Boolean,
    val aiAssistedConfidencePercent: Int,
    val officialApproved: Boolean,
    val verifiedByRole: String,
    val notes: String,
    val verifiedAtMillis: Long
)

@Entity(tableName = "data_sources")
data class DataSourceRecord(
    @PrimaryKey val id: String,
    val name: String,
    val classification: String, // Official Government Source / Prototype / Synthetic Data
    val description: String,
    val sourceUrl: String = "",
    val referenceDate: String,
    val collectionDate: String = "2025-11-15",
    val provenanceType: String
)

@Entity(tableName = "emergency_contacts")
data class EmergencyContact(
    @PrimaryKey val id: String,
    val category: String,
    val title: String,
    val phoneNumber: String,
    val jurisdiction: String,
    val verifiedNote: String
)

@Entity(tableName = "community_initiatives")
data class CommunityInitiative(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val title: String,
    val needSummary: String,
    val supportPartnerType: String,
    val estimatedNeedInr: Int,
    val status: String, // BountyStatus
    val verifiedRewardPoints: Int
)

@Entity(tableName = "users")
data class UserProfile(
    @PrimaryKey val id: String,
    val displayName: String,
    val roleMode: String, // UserRole.name (or legacy AppRoleMode.name)
    val panchayatId: String,
    val verifiedPoints: Int = 0,
    val panchayatName: String = "",
    val villageId: String? = null,
    val email: String = "",
    val phone: String = "",
    val passwordHash: String = "",
    val organizationName: String? = null,
    val registrationNumber: String? = null,
    val serviceCategoriesCsv: String = "",
    val linkedResolverId: String? = null,
    val verificationStatus: String = VerificationStatus.VERIFIED.name,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val isDemoAccount: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastLoginAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogRecord(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val actorUserId: String,
    val actorName: String,
    val actorRole: String,
    val action: String,
    val recordType: String,
    val recordId: String,
    val previousStatus: String,
    val newStatus: String,
    val notes: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class AppNotificationRecord(
    @PrimaryKey val id: String,
    val panchayatId: String,
    val targetUserId: String?, // null = Panchayat-wide announcement
    val title: String,
    val message: String,
    val relatedIssueId: String? = null,
    val isRead: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val titleKey: String? = null,
    val messageKey: String? = null,
    val messageArgsCsv: String = ""
)
