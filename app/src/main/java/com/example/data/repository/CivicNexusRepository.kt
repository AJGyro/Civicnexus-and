package com.example.data.repository

import com.example.data.local.CivicNexusDao
import com.example.data.local.SeedDataGenerator
import com.example.data.local.SettingsDataStore
import com.example.data.model.*
import com.example.data.remote.*
import com.example.domain.engine.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlin.system.measureTimeMillis

data class ConnectionStatus(
    val isLive: Boolean = false,
    val serverUrl: String = SettingsDataStore.DEFAULT_SERVER_URL,
    val message: String = "Using local deterministic prototype engine",
    val latencyMs: Long? = null,
    val isChecking: Boolean = false
)

class CivicNexusRepository(
    private val dao: CivicNexusDao,
    private val settings: SettingsDataStore,
    private val api: CivicNexusApi,
    private val baseUrlInterceptor: DynamicBaseUrlInterceptor
) {

    private val _connectionStatus = MutableStateFlow(ConnectionStatus())
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    val serverUrlFlow: Flow<String> = settings.serverUrlFlow
    val languageFlow: Flow<AppLanguage> = settings.languageFlow
    val roleModeFlow: Flow<AppRoleMode> = settings.roleModeFlow
    val activePanchayatIdFlow: Flow<String> = settings.activePanchayatIdFlow

    val panchayats: Flow<List<Panchayat>> = dao.getPanchayats()
    val allIssues: Flow<List<Issue>> = dao.getAllIssues()
    val allPriorityScores: Flow<List<PriorityScoreRecord>> = dao.getAllPriorityScores()
    val allResolvers: Flow<List<Resolver>> = dao.getAllResolvers()
    val resolverAssignments: Flow<List<ResolverAssignment>> = dao.getResolverAssignments()
    val decisionScenarios: Flow<List<DecisionScenario>> = dao.getDecisionScenarios()
    val allDecisionResults: Flow<List<DecisionResult>> = dao.getAllDecisionResults()
    val verifications: Flow<List<VerificationRecord>> = dao.getVerifications()
    val dataSources: Flow<List<DataSourceRecord>> = dao.getDataSources()
    val emergencyContacts: Flow<List<EmergencyContact>> = dao.getEmergencyContacts()

    fun wardsForPanchayat(panchayatId: String): Flow<List<Ward>> = dao.getWardsForPanchayat(panchayatId)
    fun issuesForPanchayat(panchayatId: String): Flow<List<Issue>> = dao.getIssuesForPanchayat(panchayatId)
    fun clustersForPanchayat(panchayatId: String): Flow<List<IssueCluster>> = dao.getClustersForPanchayat(panchayatId)
    fun predictionsForPanchayat(panchayatId: String): Flow<List<PredictionRecord>> = dao.getPredictionsForPanchayat(panchayatId)
    fun governmentWorks(panchayatId: String): Flow<List<GovernmentWork>> = dao.getGovernmentWorks(panchayatId)
    fun communityInitiatives(panchayatId: String): Flow<List<CommunityInitiative>> = dao.getCommunityInitiatives(panchayatId)

    suspend fun initialize() {
        SeedDataGenerator.seedIfEmpty(dao)
        val savedUrl = settings.serverUrlFlow.first()
        baseUrlInterceptor.setBaseUrl(savedUrl)
        _connectionStatus.value = _connectionStatus.value.copy(serverUrl = savedUrl)
    }

    suspend fun setRoleMode(mode: AppRoleMode) = settings.saveRoleMode(mode)
    suspend fun setLanguage(language: AppLanguage) = settings.saveLanguage(language)
    suspend fun setActivePanchayat(panchayatId: String) = settings.saveActivePanchayatId(panchayatId)

    suspend fun updateAndTestServerConnection(url: String): ConnectionStatus {
        val cleaned = url.trim().trimEnd('/')
        settings.saveServerUrl(cleaned)
        baseUrlInterceptor.setBaseUrl(cleaned)
        _connectionStatus.value = _connectionStatus.value.copy(
            serverUrl = cleaned,
            isChecking = true,
            message = "Testing $cleaned/health..."
        )
        var status: ConnectionStatus
        try {
            var responseOk = false
            var serviceLabel = ""
            val elapsed = measureTimeMillis {
                val res = api.healthCheck()
                responseOk = res.isSuccessful && res.body()?.status.equals("ok", ignoreCase = true)
                serviceLabel = res.body()?.service ?: "CIVICNEXUS API"
            }
            status = if (responseOk) {
                ConnectionStatus(
                    isLive = true,
                    serverUrl = cleaned,
                    message = "Connected to $serviceLabel",
                    latencyMs = elapsed,
                    isChecking = false
                )
            } else {
                ConnectionStatus(
                    isLive = false,
                    serverUrl = cleaned,
                    message = "Backend reachable but returned unexpected health status; using local engine",
                    latencyMs = elapsed,
                    isChecking = false
                )
            }
        } catch (e: Exception) {
            status = ConnectionStatus(
                isLive = false,
                serverUrl = cleaned,
                message = "Backend offline (${e.javaClass.simpleName}). Running local deterministic DEMO / OFFLINE engine.",
                latencyMs = null,
                isChecking = false
            )
        }
        _connectionStatus.value = status
        return status
    }

    suspend fun submitCitizenIssue(
        panchayatId: String,
        wardNumber: Int,
        title: String,
        description: String,
        category: IssueCategory,
        lat: Double,
        lng: Double,
        peopleAffected: Int,
        contactOptional: String?,
        isEmergency: Boolean
    ): Issue {
        val id = "issue-cit-${System.currentTimeMillis().toString().takeLast(5)}"
        val draft = Issue(
            id = id,
            panchayatId = panchayatId,
            wardNumber = wardNumber,
            title = title.trim(),
            description = description.trim(),
            category = category.displayName,
            status = IssueStatus.AI_ANALYSED.displayName,
            lat = lat,
            lng = lng,
            severity = if (isEmergency) 0.94 else 0.72,
            peopleAffected = peopleAffected.coerceAtLeast(10),
            vulnerability = 0.65,
            safetyRisk = if (isEmergency) 0.95 else 0.68,
            daysPending = 0,
            frequencyFactor = 0.45,
            recurrenceCount = 1,
            priorityScore = 50,
            recurrenceLevel = RiskLevel.MEDIUM.label,
            clusterId = null,
            reportedAtMillis = System.currentTimeMillis(),
            reporterContactOptional = contactOptional?.takeIf { it.isNotBlank() },
            isEmergency = isEmergency,
            provenance = DataProvenance.SYNTHETIC_PROTOTYPE.name
        )
        val priority = PriorityEngine.calculatePriority(draft)
        val finalized = draft.copy(
            priorityScore = priority.totalScore,
            status = IssueStatus.PRIORITISED.displayName
        )

        dao.insertIssue(finalized)
        dao.insertPriorityScore(priority)
        recomputeAnalytics(panchayatId)

        if (_connectionStatus.value.isLive) {
            runCatching {
                api.createIssue(
                    CreateIssueRequest(
                        panchayatId = panchayatId,
                        wardNumber = wardNumber,
                        title = finalized.title,
                        description = finalized.description,
                        category = finalized.category,
                        lat = lat,
                        lng = lng,
                        peopleAffected = peopleAffected
                    )
                )
            }
        }
        return finalized
    }

    suspend fun recomputeAnalytics(panchayatId: String) {
        val issues = dao.getIssuesForPanchayat(panchayatId).first()
        val clusters = ClusteringEngine.detectRecurringClusters(issues, panchayatId)
        val predictions = PredictiveRiskEngine.generatePredictions(panchayatId, issues, clusters)
        dao.clearClustersForPanchayat(panchayatId)
        dao.insertClusters(clusters)
        dao.clearPredictionsForPanchayat(panchayatId)
        dao.insertPredictions(predictions)
    }

    suspend fun runAndSaveDecisionLabSimulation(
        problem: Issue,
        budgetInr: Int,
        workforce: Int,
        implementationDays: Int,
        interventions: List<InterventionType>,
        saveToReports: Boolean
    ): SimulationBundle {
        val bundle = DecisionLabSimulator.simulate(
            problem = problem,
            budgetInr = budgetInr,
            workforce = workforce,
            implementationDaysLimit = implementationDays,
            selectedInterventions = interventions
        )
        if (_connectionStatus.value.isLive) {
            runCatching {
                api.simulateDecisionLab(
                    DecisionLabSimulateRequest(
                        problemId = problem.id,
                        budget = budgetInr,
                        workforce = workforce,
                        implementationDays = implementationDays,
                        interventions = interventions.map { it.id } + "no_action"
                    )
                )
            }
        }
        if (saveToReports) {
            dao.insertDecisionScenario(bundle.scenario)
            dao.insertDecisionResults(bundle.results)
        }
        return bundle
    }

    suspend fun approveResolverAssignment(
        issue: Issue,
        match: ResolverMatchResult
    ) {
        val assignment = ResolverAssignment(
            id = "assign_${issue.id}_${match.resolver.id}",
            issueId = issue.id,
            resolverId = match.resolver.id,
            resolverName = match.resolver.name,
            track = match.recommendedTrack.label,
            matchScorePercent = match.matchScorePercent,
            approvedByOfficial = true,
            assignedAtMillis = System.currentTimeMillis()
        )
        dao.insertResolverAssignment(assignment)
        dao.updateIssueStatus(issue.id, IssueStatus.ASSIGNED.displayName)
    }

    suspend fun verifyAndResolveEvidence(
        issueId: String,
        beforeUri: String,
        workUri: String?,
        afterUri: String,
        approveResolution: Boolean
    ): VerificationRecord {
        val record = EvidenceAnalyzer.analyzeEvidence(
            issueId = issueId,
            beforeUri = beforeUri,
            workUri = workUri,
            afterUri = afterUri,
            officialApproved = approveResolution
        )
        dao.insertVerification(record)
        if (approveResolution && !record.duplicateDetected) {
            dao.updateIssueStatus(issueId, IssueStatus.RESOLVED.displayName)
        } else {
            dao.updateIssueStatus(issueId, IssueStatus.VERIFICATION.displayName)
        }
        if (_connectionStatus.value.isLive) {
            runCatching {
                api.submitVerification(
                    VerificationSubmitRequest(
                        issueId = issueId,
                        approved = approveResolution,
                        notes = record.notes
                    )
                )
            }
        }
        return record
    }

    suspend fun updateIssueStatus(issueId: String, status: IssueStatus) {
        dao.updateIssueStatus(issueId, status.displayName)
    }
}
