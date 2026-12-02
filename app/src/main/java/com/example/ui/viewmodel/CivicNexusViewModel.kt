package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsDataStore
import com.example.data.model.*
import com.example.data.repository.CivicNexusRepository
import com.example.data.repository.ConnectionStatus
import com.example.domain.engine.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ProblemsFilterState(
    val wardFilter: Int? = null,
    val categoryFilter: String? = null,
    val statusFilter: String? = null,
    val minPriority: Int = 0,
    val subTab: Int = 0 // 0 = All Issues, 1 = AI Priority, 2 = Recurring
)

data class DecisionLabUiState(
    val selectedProblemId: String = "issue-001",
    val budgetInr: Int = 50_000,
    val workforce: Int = 10,
    val implementationDays: Int = 15,
    val selectedInterventions: Set<InterventionType> = setOf(
        InterventionType.DRAIN_CLEANING,
        InterventionType.DRAIN_RECONSTRUCTION,
        InterventionType.WASTE_REMOVAL_CAMPAIGN
    ),
    val simulationBundle: SimulationBundle? = null,
    val savedConfirmationMessage: String? = null
)

data class DemoState(
    val isActive: Boolean = false,
    val currentStepIndex: Int = 0
) {
    val currentStep: DemoStep?
        get() = if (isActive) DemoScript.steps.getOrNull(currentStepIndex) else null
}

data class CivicNexusUiState(
    val activePanchayatId: String = "moulivakkam",
    val panchayats: List<Panchayat> = emptyList(),
    val wards: List<Ward> = emptyList(),
    val issues: List<Issue> = emptyList(),
    val priorityScores: Map<String, PriorityScoreRecord> = emptyMap(),
    val clusters: List<IssueCluster> = emptyList(),
    val predictions: List<PredictionRecord> = emptyList(),
    val works: List<GovernmentWork> = emptyList(),
    val resolvers: List<Resolver> = emptyList(),
    val assignments: List<ResolverAssignment> = emptyList(),
    val savedScenarios: List<DecisionScenario> = emptyList(),
    val savedResults: List<DecisionResult> = emptyList(),
    val verifications: List<VerificationRecord> = emptyList(),
    val dataSources: List<DataSourceRecord> = emptyList(),
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val communityInitiatives: List<CommunityInitiative> = emptyList(),
    val roleMode: AppRoleMode = AppRoleMode.PANCHAYAT,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val serverUrl: String = SettingsDataStore.DEFAULT_SERVER_URL,
    val connectionStatus: ConnectionStatus = ConnectionStatus(),
    val filterState: ProblemsFilterState = ProblemsFilterState(),
    val selectedIssueForDetail: Issue? = null,
    val decisionLab: DecisionLabUiState = DecisionLabUiState(),
    val demoState: DemoState = DemoState(),
    val enabledGisLayers: Set<GisLayer> = GisLayer.entries.toSet(),
    val selectedClusterHotspot: IssueCluster? = null,
    val snackbarMessage: String? = null
) {
    val activePanchayat: Panchayat?
        get() = panchayats.firstOrNull { it.id == activePanchayatId } ?: panchayats.firstOrNull()

    val openIssuesCount: Int
        get() = issues.count { it.status != IssueStatus.RESOLVED.displayName }

    val resolvedIssuesCount: Int
        get() = issues.count { it.status == IssueStatus.RESOLVED.displayName }

    val highPriorityCount: Int
        get() = issues.count { it.priorityScore >= 70 && it.status != IssueStatus.RESOLVED.displayName }

    val totalPopulationAffected: Int
        get() = issues.filter { it.status != IssueStatus.RESOLVED.displayName }.sumOf { it.peopleAffected }
}

class CivicNexusViewModel(
    private val repository: CivicNexusRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(ProblemsFilterState())
    private val selectedIssueForDetail = MutableStateFlow<Issue?>(null)
    private val decisionLabState = MutableStateFlow(DecisionLabUiState())
    private val demoState = MutableStateFlow(DemoState())
    private val enabledLayers = MutableStateFlow(GisLayer.entries.toSet())
    private val selectedHotspot = MutableStateFlow<IssueCluster?>(null)
    private val snackbarMessage = MutableStateFlow<String?>(null)

    private val activePanchayatId = repository.activePanchayatIdFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "moulivakkam")

    private val scopedIssues = activePanchayatId.flatMapLatest { id ->
        repository.issuesForPanchayat(id)
    }
    private val scopedWards = activePanchayatId.flatMapLatest { id ->
        repository.wardsForPanchayat(id)
    }
    private val scopedClusters = activePanchayatId.flatMapLatest { id ->
        repository.clustersForPanchayat(id)
    }
    private val scopedPredictions = activePanchayatId.flatMapLatest { id ->
        repository.predictionsForPanchayat(id)
    }
    private val scopedWorks = activePanchayatId.flatMapLatest { id ->
        repository.governmentWorks(id)
    }
    private val scopedInitiatives = activePanchayatId.flatMapLatest { id ->
        repository.communityInitiatives(id)
    }

    private val baseDataFlow = combine(
        activePanchayatId,
        repository.panchayats,
        scopedWards,
        scopedIssues,
        repository.allPriorityScores
    ) { panchayatId, panchayats, wards, issues, scores ->
        QuadData(panchayatId, panchayats, wards, issues, scores.associateBy { it.issueId })
    }

    private val analyticsDataFlow = combine(
        scopedClusters,
        scopedPredictions,
        scopedWorks,
        repository.allResolvers,
        repository.resolverAssignments
    ) { clusters, predictions, works, resolvers, assignments ->
        AnalyticsBundle(clusters, predictions, works, resolvers, assignments)
    }

    private val governanceDataFlow = combine(
        repository.decisionScenarios,
        repository.allDecisionResults,
        repository.verifications,
        repository.dataSources,
        repository.emergencyContacts
    ) { scenarios, results, verifications, sources, contacts ->
        GovernanceBundle(scenarios, results, verifications, sources, contacts)
    }

    private val settingsDataFlow = combine(
        repository.roleModeFlow,
        repository.languageFlow,
        repository.serverUrlFlow,
        repository.connectionStatus,
        scopedInitiatives
    ) { role, lang, url, conn, initiatives ->
        SettingsBundle(role, lang, url, conn, initiatives)
    }

    private val uiControlsFlow = combine(
        filterState,
        selectedIssueForDetail,
        decisionLabState,
        demoState,
        combine(enabledLayers, selectedHotspot, snackbarMessage) { layers, hotspot, snack ->
            Triple(layers, hotspot, snack)
        }
    ) { filter, detail, dl, demo, extra ->
        UiControlsBundle(filter, detail, dl, demo, extra.first, extra.second, extra.third)
    }

    val uiState: StateFlow<CivicNexusUiState> = combine(
        baseDataFlow,
        analyticsDataFlow,
        governanceDataFlow,
        settingsDataFlow,
        uiControlsFlow
    ) { base, analytics, gov, settings, ui ->
        val updatedDl = ensureDefaultSimulation(ui.decisionLab, base.issues)
        CivicNexusUiState(
            activePanchayatId = base.panchayatId,
            panchayats = base.panchayats,
            wards = base.wards,
            issues = base.issues,
            priorityScores = base.priorityMap,
            clusters = analytics.clusters,
            predictions = analytics.predictions,
            works = analytics.works,
            resolvers = analytics.resolvers,
            assignments = analytics.assignments,
            savedScenarios = gov.scenarios,
            savedResults = gov.results,
            verifications = gov.verifications,
            dataSources = gov.sources,
            emergencyContacts = gov.contacts,
            communityInitiatives = settings.initiatives,
            roleMode = settings.role,
            language = settings.language,
            serverUrl = settings.serverUrl,
            connectionStatus = settings.connection,
            filterState = ui.filter,
            selectedIssueForDetail = ui.detail,
            decisionLab = updatedDl,
            demoState = ui.demo,
            enabledGisLayers = ui.layers,
            selectedClusterHotspot = ui.hotspot,
            snackbarMessage = ui.snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CivicNexusUiState()
    )

    private fun ensureDefaultSimulation(
        current: DecisionLabUiState,
        issues: List<Issue>
    ): DecisionLabUiState {
        if (issues.isEmpty()) return current
        val selectedIssue = issues.firstOrNull { it.id == current.selectedProblemId }
            ?: issues.first()
        if (current.simulationBundle != null && current.simulationBundle.scenario.problemId == selectedIssue.id) {
            return current.copy(selectedProblemId = selectedIssue.id)
        }
        val bundle = DecisionLabSimulator.simulate(
            problem = selectedIssue,
            budgetInr = current.budgetInr,
            workforce = current.workforce,
            implementationDaysLimit = current.implementationDays,
            selectedInterventions = current.selectedInterventions.toList()
        )
        return current.copy(
            selectedProblemId = selectedIssue.id,
            simulationBundle = bundle
        )
    }

    fun selectPanchayat(panchayatId: String) {
        viewModelScope.launch {
            repository.setActivePanchayat(panchayatId)
            selectedHotspot.value = null
            filterState.value = ProblemsFilterState()
        }
    }

    fun switchRoleMode(mode: AppRoleMode) {
        viewModelScope.launch { repository.setRoleMode(mode) }
    }

    fun switchLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun testServerConnection(url: String) {
        viewModelScope.launch {
            val res = repository.updateAndTestServerConnection(url)
            snackbarMessage.value = if (res.isLive) {
                "Connected to FastAPI (${res.latencyMs}ms)"
            } else {
                "Backend offline • Switched to DEMO / OFFLINE engine"
            }
        }
    }

    fun updateFilter(transform: (ProblemsFilterState) -> ProblemsFilterState) {
        filterState.update(transform)
    }

    fun openIssueDetail(issue: Issue?) {
        selectedIssueForDetail.value = issue
    }

    fun toggleGisLayer(layer: GisLayer) {
        enabledLayers.update { set ->
            if (layer in set) set - layer else set + layer
        }
    }

    fun selectHotspot(cluster: IssueCluster?) {
        selectedHotspot.value = cluster
    }

    // DecisionLab Controls
    fun selectDecisionLabProblem(problemId: String) {
        decisionLabState.update {
            it.copy(selectedProblemId = problemId, simulationBundle = null, savedConfirmationMessage = null)
        }
        runSimulation(save = false)
    }

    fun updateDecisionLabBudget(budget: Int) {
        decisionLabState.update { it.copy(budgetInr = budget.coerceIn(10_000, 500_000), savedConfirmationMessage = null) }
    }

    fun updateDecisionLabWorkforce(workforce: Int) {
        decisionLabState.update { it.copy(workforce = workforce.coerceIn(2, 50), savedConfirmationMessage = null) }
    }

    fun updateDecisionLabDays(days: Int) {
        decisionLabState.update { it.copy(implementationDays = days.coerceIn(2, 90), savedConfirmationMessage = null) }
    }

    fun toggleIntervention(intervention: InterventionType) {
        decisionLabState.update { state ->
            val updated = if (intervention in state.selectedInterventions) {
                if (state.selectedInterventions.size > 1) state.selectedInterventions - intervention
                else state.selectedInterventions
            } else {
                state.selectedInterventions + intervention
            }
            state.copy(selectedInterventions = updated, savedConfirmationMessage = null)
        }
    }

    fun runSimulation(save: Boolean = false) {
        viewModelScope.launch {
            val state = uiState.value
            val dl = decisionLabState.value
            val problem = state.issues.firstOrNull { it.id == dl.selectedProblemId }
                ?: state.issues.firstOrNull()
                ?: return@launch
            val bundle = repository.runAndSaveDecisionLabSimulation(
                problem = problem,
                budgetInr = dl.budgetInr,
                workforce = dl.workforce,
                implementationDays = dl.implementationDays,
                interventions = dl.selectedInterventions.toList(),
                saveToReports = save
            )
            decisionLabState.update {
                it.copy(
                    selectedProblemId = problem.id,
                    simulationBundle = bundle,
                    savedConfirmationMessage = if (save) "Decision Report saved for ${bundle.scenario.problemLabel}" else null
                )
            }
            if (save) {
                snackbarMessage.value = "DecisionLab report saved to Reports"
            }
        }
    }

    fun openProblemInDecisionLab(issue: Issue) {
        decisionLabState.update {
            it.copy(
                selectedProblemId = issue.id,
                simulationBundle = null,
                savedConfirmationMessage = null
            )
        }
        runSimulation(save = false)
    }

    fun approveResolver(issue: Issue, match: ResolverMatchResult) {
        viewModelScope.launch {
            repository.approveResolverAssignment(issue, match)
            snackbarMessage.value = "Approved ${match.resolver.name} for Ward ${issue.wardNumber}"
        }
    }

    fun verifyEvidence(
        issueId: String,
        beforeUri: String,
        workUri: String?,
        afterUri: String,
        approveResolution: Boolean
    ) {
        viewModelScope.launch {
            val record = repository.verifyAndResolveEvidence(
                issueId = issueId,
                beforeUri = beforeUri,
                workUri = workUri,
                afterUri = afterUri,
                approveResolution = approveResolution
            )
            snackbarMessage.value = if (approveResolution && !record.duplicateDetected) {
                "Verified (${record.aiAssistedConfidencePercent}% AI-assisted confidence) & Marked Resolved"
            } else {
                "Evidence checked (${record.aiAssistedConfidencePercent}% confidence)"
            }
        }
    }

    fun submitCitizenReport(
        wardNumber: Int,
        category: IssueCategory,
        title: String,
        description: String,
        peopleAffected: Int,
        contactOptional: String?,
        isEmergency: Boolean
    ) {
        viewModelScope.launch {
            val active = uiState.value.activePanchayat
            val lat = active?.centerLat ?: 13.0215
            val lng = active?.centerLng ?: 80.1443
            val created = repository.submitCitizenIssue(
                panchayatId = uiState.value.activePanchayatId,
                wardNumber = wardNumber,
                title = title,
                description = description,
                category = category,
                lat = lat + (wardNumber * 0.0004),
                lng = lng + (wardNumber * 0.0003),
                peopleAffected = peopleAffected,
                contactOptional = contactOptional,
                isEmergency = isEmergency
            )
            snackbarMessage.value = "Submitted (${created.priorityScore}/100 AI Priority)"
        }
    }

    // 14-Step Evaluation Demo Controls
    fun startDemo(onNavigate: (String) -> Unit) {
        viewModelScope.launch {
            repository.setActivePanchayat("moulivakkam")
            repository.setRoleMode(AppRoleMode.PANCHAYAT)
            demoState.value = DemoState(isActive = true, currentStepIndex = 0)
            applyDemoStepEffects(0, onNavigate)
        }
    }

    fun nextDemoStep(onNavigate: (String) -> Unit) {
        val current = demoState.value
        if (!current.isActive) return
        val next = current.currentStepIndex + 1
        if (next >= DemoScript.steps.size) {
            stopDemo()
        } else {
            demoState.value = current.copy(currentStepIndex = next)
            applyDemoStepEffects(next, onNavigate)
        }
    }

    fun previousDemoStep(onNavigate: (String) -> Unit) {
        val current = demoState.value
        if (!current.isActive) return
        val prev = (current.currentStepIndex - 1).coerceAtLeast(0)
        demoState.value = current.copy(currentStepIndex = prev)
        applyDemoStepEffects(prev, onNavigate)
    }

    fun stopDemo() {
        demoState.value = DemoState(isActive = false, currentStepIndex = 0)
    }

    private fun applyDemoStepEffects(stepIdx: Int, onNavigate: (String) -> Unit) {
        val step = DemoScript.steps[stepIdx]
        val state = uiState.value
        val ward3Issue = state.issues.firstOrNull { it.id == "issue-001" } ?: state.issues.firstOrNull()

        when (step.stepNumber) {
            1 -> {
                filterState.value = ProblemsFilterState(wardFilter = 3, subTab = 0)
                selectedIssueForDetail.value = null
            }
            2, 3 -> {
                filterState.value = ProblemsFilterState(wardFilter = 3, subTab = 1)
                selectedIssueForDetail.value = ward3Issue
            }
            4 -> {
                selectedIssueForDetail.value = null
                filterState.value = ProblemsFilterState(wardFilter = null, subTab = 2)
            }
            5 -> {
                selectedHotspot.value = state.clusters.firstOrNull { it.wardNumber == 3 } ?: state.clusters.firstOrNull()
            }
            7, 8, 9, 10, 11 -> {
                decisionLabState.update {
                    it.copy(
                        selectedProblemId = "issue-001",
                        budgetInr = 50_000,
                        workforce = 10,
                        implementationDays = 15,
                        selectedInterventions = setOf(
                            InterventionType.DRAIN_CLEANING,
                            InterventionType.DRAIN_RECONSTRUCTION,
                            InterventionType.WASTE_REMOVAL_CAMPAIGN
                        )
                    )
                }
                runSimulation(save = step.stepNumber == 11)
            }
            13 -> {
                if (ward3Issue != null) {
                    verifyEvidence(
                        issueId = ward3Issue.id,
                        beforeUri = "drawable://img_evidence_before",
                        workUri = null,
                        afterUri = "drawable://img_evidence_after",
                        approveResolution = false
                    )
                }
            }
            14 -> {
                runSimulation(save = true)
                if (ward3Issue != null) {
                    viewModelScope.launch {
                        repository.updateIssueStatus(ward3Issue.id, IssueStatus.RESOLVED)
                    }
                }
            }
        }
        onNavigate(step.targetRoute)
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }

    private data class QuadData(
        val panchayatId: String,
        val panchayats: List<Panchayat>,
        val wards: List<Ward>,
        val issues: List<Issue>,
        val priorityMap: Map<String, PriorityScoreRecord>
    )

    private data class AnalyticsBundle(
        val clusters: List<IssueCluster>,
        val predictions: List<PredictionRecord>,
        val works: List<GovernmentWork>,
        val resolvers: List<Resolver>,
        val assignments: List<ResolverAssignment>
    )

    private data class GovernanceBundle(
        val scenarios: List<DecisionScenario>,
        val results: List<DecisionResult>,
        val verifications: List<VerificationRecord>,
        val sources: List<DataSourceRecord>,
        val contacts: List<EmergencyContact>
    )

    private data class SettingsBundle(
        val role: AppRoleMode,
        val language: AppLanguage,
        val serverUrl: String,
        val connection: ConnectionStatus,
        val initiatives: List<CommunityInitiative>
    )

    private data class UiControlsBundle(
        val filter: ProblemsFilterState,
        val detail: Issue?,
        val decisionLab: DecisionLabUiState,
        val demo: DemoState,
        val layers: Set<GisLayer>,
        val hotspot: IssueCluster?,
        val snackbar: String?
    )

    class Factory(private val repository: CivicNexusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CivicNexusViewModel(repository) as T
        }
    }
}
