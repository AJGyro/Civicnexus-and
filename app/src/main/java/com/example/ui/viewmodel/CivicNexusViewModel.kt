package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsDataStore
import com.example.data.model.*
import com.example.data.repository.CivicNexusRepository
import com.example.data.repository.ConnectionStatus
import com.example.data.repository.GovernanceMutationResult
import com.example.domain.auth.*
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

data class AuthUiState(
    val isCheckingSession: Boolean = true,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val pendingOtpUserId: String? = null,
    val pendingOtpHint: String? = null,
    val simulatedOtpCode: String? = null
)

data class CivicNexusUiState(
    val authSession: AuthSession? = null,
    val authUiState: AuthUiState = AuthUiState(),
    val activePanchayatId: String = "moulivakkam",
    val panchayats: List<Panchayat> = emptyList(),
    val villages: List<Village> = emptyList(),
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
    val auditLogs: List<AuditLogRecord> = emptyList(),
    val notifications: List<AppNotificationRecord> = emptyList(),
    val managedUsers: List<UserProfile> = emptyList(),
    val syncStatus: SyncStatus = SyncStatus.OFFLINE,
    val pendingSyncCount: Int = 0,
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

    val unreadNotificationsCount: Int
        get() = notifications.count { !it.isRead }

    val myCitizenIssues: List<Issue>
        get() {
            val uid = authSession?.userId ?: return emptyList()
            return issues.filter { it.citizenId == uid }
        }

    val assignedCases: List<Issue>
        get() {
            val session = authSession ?: return emptyList()
            val resolverId = session.linkedResolverId
            return if (session.role in setOf(UserRole.RESOLVER_DEPT, UserRole.NGO_CSR)) {
                if (resolverId == null) emptyList()
                else issues.filter { it.assignedResolverId == resolverId }
            } else if (resolverId != null) {
                issues.filter { it.assignedResolverId == resolverId }
            } else {
                issues.filter {
                    it.status in listOf(
                        IssueStatus.ASSIGNED.displayName,
                        IssueStatus.IN_PROGRESS.displayName,
                        IssueStatus.VERIFICATION.displayName
                    )
                }
            }
        }

    val canSwitchPanchayat: Boolean
        get() = AccessPolicy.canSwitchPanchayat(authSession)
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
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
    private val authUiState = MutableStateFlow(AuthUiState(isCheckingSession = true))

    private val persistedSession = repository.persistedSessionFlow
        .onEach {
            if (authUiState.value.isCheckingSession) {
                authUiState.update { state -> state.copy(isCheckingSession = false) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            repository.revalidatePersistedSession()
        }
    }

    private val activePanchayatId = combine(
        repository.activePanchayatIdFlow,
        persistedSession
    ) { savedId, session ->
        if (session != null && !AccessPolicy.canSwitchPanchayat(session)) {
            session.panchayatId
        } else {
            savedId
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "moulivakkam")

    private val scopedIssues = combine(
        activePanchayatId.flatMapLatest { id -> repository.issuesForPanchayat(id) },
        persistedSession
    ) { issues, session ->
        repository.filterIssuesForSession(issues, session)
    }

    private val scopedWards = activePanchayatId.flatMapLatest { id ->
        repository.wardsForPanchayat(id)
    }
    private val scopedVillages = activePanchayatId.flatMapLatest { id ->
        repository.villagesForPanchayat(id)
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
    private val scopedInitiatives = combine(
        activePanchayatId.flatMapLatest { id -> repository.communityInitiatives(id) },
        persistedSession
    ) { list, session ->
        repository.filterInitiativesForSession(list, session)
    }
    private val scopedAuditLogs = persistedSession.flatMapLatest { session ->
        repository.auditLogsForSession(session)
    }
    private val scopedNotifications = combine(activePanchayatId, persistedSession) { pId, session ->
        pId to (session?.userId ?: "")
    }.flatMapLatest { (pId, uid) ->
        if (uid.isBlank()) flowOf(emptyList()) else repository.notificationsForUser(pId, uid)
    }
    private val scopedManagedUsers = combine(activePanchayatId, persistedSession) { pId, session ->
        pId to session
    }.flatMapLatest { (pId, session) ->
        when {
            session == null || Permission.MANAGE_USERS !in session.permissions -> flowOf(emptyList())
            session.role == UserRole.SUPER_ADMIN -> repository.allUsers
            else -> repository.usersForPanchayat(pId)
        }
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

    private val authExtrasFlow = combine(
        persistedSession,
        authUiState,
        scopedVillages,
        scopedAuditLogs,
        combine(
            scopedNotifications,
            scopedManagedUsers,
            repository.syncStatus,
            repository.pendingSyncCountFlow
        ) { notifs, users, sync, pending ->
            AuthSubExtras(notifs, users, sync, pending)
        }
    ) { session, aState, villages, audits, sub ->
        AuthExtrasBundle(session, aState, villages, audits, sub.notifs, sub.users, sub.sync, sub.pending)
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
        combine(authExtrasFlow, uiControlsFlow) { a, u -> a to u }
    ) { base, analytics, gov, settings, authAndUi ->
        val auth = authAndUi.first
        val ui = authAndUi.second
        val updatedDl = ensureDefaultSimulation(ui.decisionLab, base.issues)
        CivicNexusUiState(
            authSession = auth.session,
            authUiState = auth.authUiState,
            activePanchayatId = base.panchayatId,
            panchayats = base.panchayats,
            villages = auth.villages,
            wards = base.wards,
            issues = base.issues,
            priorityScores = base.priorityMap,
            clusters = analytics.clusters,
            predictions = analytics.predictions,
            works = analytics.works.filter {
                auth.session?.role == UserRole.SUPER_ADMIN ||
                    auth.session?.role == UserRole.PUBLIC_VIEWER ||
                    auth.session == null ||
                    it.panchayatId == base.panchayatId
            },
            resolvers = analytics.resolvers,
            assignments = analytics.assignments,
            savedScenarios = gov.scenarios.filter {
                auth.session == null ||
                    auth.session.role == UserRole.SUPER_ADMIN ||
                    it.panchayatId == base.panchayatId
            },
            savedResults = gov.results,
            verifications = gov.verifications,
            dataSources = gov.sources,
            emergencyContacts = gov.contacts,
            communityInitiatives = settings.initiatives,
            auditLogs = auth.auditLogs,
            notifications = auth.notifications,
            managedUsers = auth.managedUsers,
            syncStatus = auth.syncStatus,
            pendingSyncCount = auth.pendingSyncCount,
            roleMode = auth.session?.role?.toLegacyMode() ?: settings.role,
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

    // --- Auth Actions ---

    fun clearAuthMessages() {
        authUiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch {
            authUiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val res = repository.login(identifier, password)) {
                is AuthResult.Success -> {
                    authUiState.update {
                        AuthUiState(isCheckingSession = false, infoMessage = res.message)
                    }
                    resetSensitiveTransientUiState()
                }
                is AuthResult.OtpRequired -> {
                    authUiState.update {
                        it.copy(
                            isLoading = false,
                            pendingOtpUserId = res.userId,
                            pendingOtpHint = res.destinationHint,
                            simulatedOtpCode = res.simulatedPrototypeOtp
                        )
                    }
                }
                is AuthResult.Failure -> {
                    authUiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun registerCitizen(request: CitizenRegistrationRequest) {
        viewModelScope.launch {
            authUiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val res = repository.registerCitizen(request)) {
                is AuthResult.Success -> {
                    authUiState.update { AuthUiState(isCheckingSession = false, infoMessage = res.message) }
                    resetSensitiveTransientUiState()
                }
                is AuthResult.OtpRequired -> {
                    authUiState.update {
                        it.copy(
                            isLoading = false,
                            pendingOtpUserId = res.userId,
                            pendingOtpHint = res.destinationHint,
                            simulatedOtpCode = res.simulatedPrototypeOtp,
                            infoMessage = "Simulated Prototype OTP generated: ${res.simulatedPrototypeOtp}"
                        )
                    }
                }
                is AuthResult.Failure -> {
                    authUiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun registerPartnerOrOfficial(request: PartnerRegistrationRequest) {
        viewModelScope.launch {
            authUiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val res = repository.registerPartnerOrOfficial(request)) {
                is AuthResult.Success -> {
                    authUiState.update { AuthUiState(isCheckingSession = false, infoMessage = res.message) }
                    resetSensitiveTransientUiState()
                    snackbarMessage.value = res.message
                }
                is AuthResult.OtpRequired -> Unit
                is AuthResult.Failure -> {
                    authUiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun verifyOtp(otpCode: String) {
        val userId = authUiState.value.pendingOtpUserId ?: return
        viewModelScope.launch {
            authUiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.verifySimulatedOtp(userId, otpCode)) {
                is AuthResult.Success -> {
                    authUiState.update { AuthUiState(isCheckingSession = false, infoMessage = res.message) }
                    resetSensitiveTransientUiState()
                    snackbarMessage.value = res.message
                }
                is AuthResult.OtpRequired -> Unit
                is AuthResult.Failure -> {
                    authUiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun resendOtp() {
        val userId = authUiState.value.pendingOtpUserId ?: return
        viewModelScope.launch {
            authUiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.resendSimulatedOtp(userId)) {
                is AuthResult.OtpRequired -> {
                    authUiState.update {
                        it.copy(
                            isLoading = false,
                            pendingOtpUserId = res.userId,
                            pendingOtpHint = res.destinationHint,
                            simulatedOtpCode = res.simulatedPrototypeOtp,
                            infoMessage = "New simulated OTP generated: ${res.simulatedPrototypeOtp}"
                        )
                    }
                }
                is AuthResult.Failure -> {
                    authUiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
                is AuthResult.Success -> Unit
            }
        }
    }

    fun requestPasswordResetOtp(identifier: String) {
        viewModelScope.launch {
            authUiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val res = repository.requestPasswordResetOtp(identifier)) {
                is AuthResult.OtpRequired -> {
                    authUiState.update {
                        it.copy(
                            isLoading = false,
                            simulatedOtpCode = res.simulatedPrototypeOtp,
                            infoMessage = "Simulated reset OTP for ${res.destinationHint}: ${res.simulatedPrototypeOtp}"
                        )
                    }
                }
                is AuthResult.Failure -> {
                    authUiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
                is AuthResult.Success -> Unit
            }
        }
    }

    fun cancelOtpFlow() {
        authUiState.update {
            it.copy(pendingOtpUserId = null, pendingOtpHint = null, simulatedOtpCode = null, errorMessage = null)
        }
    }

    fun resetPasswordWithOtp(identifier: String, otpCode: String, newPassword: String, onDone: () -> Unit) {
        viewModelScope.launch {
            authUiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.resetPasswordWithOtp(identifier, otpCode, newPassword)) {
                is AuthResult.Success -> {
                    authUiState.update { AuthUiState(isCheckingSession = false, infoMessage = res.message) }
                    snackbarMessage.value = res.message
                    onDone()
                }
                is AuthResult.OtpRequired -> Unit
                is AuthResult.Failure -> {
                    authUiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun loginWithDemoRole(role: UserRole, panchayatId: String = "moulivakkam") {
        viewModelScope.launch {
            authUiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.loginWithDemoRole(role, panchayatId)) {
                is AuthResult.Success -> {
                    authUiState.update { AuthUiState(isCheckingSession = false, infoMessage = res.message) }
                    resetSensitiveTransientUiState()
                    snackbarMessage.value = res.message
                }
                is AuthResult.OtpRequired -> Unit
                is AuthResult.Failure -> {
                    authUiState.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun continueAsPublicViewer(panchayatId: String = "moulivakkam") {
        viewModelScope.launch {
            authUiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repository.continueAsPublicViewer(panchayatId)) {
                is AuthResult.Success -> {
                    authUiState.update { AuthUiState(isCheckingSession = false) }
                    resetSensitiveTransientUiState()
                }
                else -> authUiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val current = persistedSession.value
            repository.logout(current)
            demoState.value = DemoState()
            resetSensitiveTransientUiState()
            authUiState.value = AuthUiState(isCheckingSession = false)
        }
    }

    fun updateUserProfile(displayName: String, phone: String) {
        val session = persistedSession.value ?: return
        viewModelScope.launch {
            when (val res = repository.updateUserProfile(session, displayName, phone)) {
                is GovernanceMutationResult.Success -> snackbarMessage.value = res.message
                is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
            }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, onSuccess: () -> Unit) {
        val session = persistedSession.value ?: return
        viewModelScope.launch {
            when (val res = repository.changeUserPassword(session, currentPassword, newPassword)) {
                is GovernanceMutationResult.Success -> {
                    snackbarMessage.value = res.message
                    onSuccess()
                }
                is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
            }
        }
    }

    fun deactivateAccount() {
        val session = persistedSession.value ?: return
        viewModelScope.launch {
            when (val res = repository.deactivateUserAccount(session)) {
                is GovernanceMutationResult.Success -> {
                    demoState.value = DemoState()
                    resetSensitiveTransientUiState()
                    snackbarMessage.value = res.message
                }
                is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
            }
        }
    }

    private fun resetSensitiveTransientUiState() {
        selectedIssueForDetail.value = null
        selectedHotspot.value = null
        filterState.value = ProblemsFilterState()
        decisionLabState.value = DecisionLabUiState()
    }

    // --- Tenant / Settings Actions ---

    fun selectPanchayat(panchayatId: String) {
        val session = persistedSession.value
        if (session != null && !AccessPolicy.canSwitchPanchayat(session)) {
            snackbarMessage.value = "Account locked to ${session.panchayatName} Panchayat."
            return
        }
        viewModelScope.launch {
            repository.setActivePanchayat(panchayatId)
            selectedHotspot.value = null
            selectedIssueForDetail.value = null
            filterState.value = ProblemsFilterState()
        }
    }

    fun switchRoleMode(mode: AppRoleMode) {
        val session = persistedSession.value
        if (session != null && !session.isDemoAccount && session.role != UserRole.SUPER_ADMIN) {
            snackbarMessage.value = "Use Profile → Switch Account to change authenticated role."
            return
        }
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

    // --- DecisionLab Controls ---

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
            val session = persistedSession.value
            if (session != null) {
                when (val res = repository.runDecisionLabWithSession(
                    session = session,
                    problem = problem,
                    budgetInr = dl.budgetInr,
                    workforce = dl.workforce,
                    implementationDays = dl.implementationDays,
                    interventions = dl.selectedInterventions.toList(),
                    saveToReports = save
                )) {
                    is GovernanceMutationResult.Success -> {
                        val bundle = res.data
                        decisionLabState.update {
                            it.copy(
                                selectedProblemId = problem.id,
                                simulationBundle = bundle,
                                savedConfirmationMessage = if (save) "Decision Report saved for ${bundle.scenario.problemLabel}" else null
                            )
                        }
                        if (save) snackbarMessage.value = "DecisionLab report saved to Reports"
                    }
                    is GovernanceMutationResult.Denied -> {
                        snackbarMessage.value = res.reason
                    }
                }
            } else {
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
                if (save) snackbarMessage.value = "DecisionLab report saved to Reports"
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

    // --- Governance Mutations (Human-in-the-Loop, Resolvers, Evidence, Citizen, Super Admin) ---

    fun approveOrModifyPriority(issue: Issue, newScore: Int, decision: String) {
        viewModelScope.launch {
            when (val res = repository.approveOrModifyIssuePriority(persistedSession.value, issue, newScore, decision)) {
                is GovernanceMutationResult.Success -> {
                    selectedIssueForDetail.value = res.data
                    snackbarMessage.value = res.message
                }
                is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
            }
        }
    }

    fun approveResolver(issue: Issue, match: ResolverMatchResult) {
        viewModelScope.launch {
            val session = persistedSession.value
            if (session != null) {
                when (val res = repository.approveResolverAssignmentForSession(session, issue, match)) {
                    is GovernanceMutationResult.Success -> snackbarMessage.value = res.message
                    is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
                }
            } else {
                repository.approveResolverAssignment(issue, match)
                snackbarMessage.value = "Approved ${match.resolver.name} for Ward ${issue.wardNumber}"
            }
        }
    }

    fun updateCaseStatus(issue: Issue, status: IssueStatus, note: String = "") {
        viewModelScope.launch {
            when (val res = repository.updateCaseStatusBySession(persistedSession.value, issue, status, note)) {
                is GovernanceMutationResult.Success -> snackbarMessage.value = res.message
                is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
            }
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
            val session = persistedSession.value
            val issue = uiState.value.issues.firstOrNull { it.id == issueId }
            if (session != null && issue != null) {
                when (val res = repository.verifyAndResolveEvidenceForSession(
                    session = session,
                    issue = issue,
                    beforeUri = beforeUri,
                    workUri = workUri,
                    afterUri = afterUri,
                    approveResolution = approveResolution
                )) {
                    is GovernanceMutationResult.Success -> {
                        val record = res.data
                        snackbarMessage.value = if (approveResolution && !record.duplicateDetected) {
                            "Verified (${record.aiAssistedConfidencePercent}% AI screening) & Marked Resolved"
                        } else {
                            "Evidence checked (${record.aiAssistedConfidencePercent}% screening)"
                        }
                    }
                    is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
                }
            } else {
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
    }

    fun submitCitizenReport(
        wardNumber: Int,
        category: IssueCategory,
        title: String,
        description: String,
        peopleAffected: Int,
        contactOptional: String?,
        isEmergency: Boolean,
        customLat: Double? = null,
        customLng: Double? = null,
        villageId: String? = null,
        isSensitive: Boolean = false
    ) {
        viewModelScope.launch {
            val active = uiState.value.activePanchayat
            val lat = customLat ?: ((active?.centerLat ?: 13.0215) + (wardNumber * 0.0004))
            val lng = customLng ?: ((active?.centerLng ?: 80.1443) + (wardNumber * 0.0003))
            val session = persistedSession.value
            val resolvedVillageName = uiState.value.villages.firstOrNull { it.id == villageId }?.name
            try {
                val created = repository.submitCitizenIssue(
                    panchayatId = uiState.value.activePanchayatId,
                    wardNumber = wardNumber,
                    title = title,
                    description = description,
                    category = category,
                    lat = lat,
                    lng = lng,
                    peopleAffected = peopleAffected,
                    contactOptional = contactOptional,
                    isEmergency = isEmergency,
                    citizenId = session?.userId,
                    villageId = villageId,
                    isSensitive = isSensitive,
                    session = session,
                    villageName = resolvedVillageName
                )
                snackbarMessage.value = "Submitted ${created.complaintCode} (${created.priorityScore}/100 AI Priority)"
            } catch (e: SecurityException) {
                snackbarMessage.value = e.message ?: "Not authorized to submit problem"
            }
        }
    }

    fun submitCitizenFeedback(issue: Issue, rating: Int, feedback: String) {
        viewModelScope.launch {
            when (val res = repository.submitCitizenFeedback(persistedSession.value, issue, rating, feedback)) {
                is GovernanceMutationResult.Success -> snackbarMessage.value = res.message
                is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
            }
        }
    }

    fun createPanchayat(
        name: String,
        blockName: String,
        districtName: String,
        stateName: String,
        lgdCode: String,
        pincode: String,
        wardCount: Int,
        centerLat: Double,
        centerLng: Double,
        contactOffice: String
    ) {
        viewModelScope.launch {
            when (val res = repository.createPanchayat(
                session = persistedSession.value,
                name = name,
                blockName = blockName,
                districtName = districtName,
                stateName = stateName,
                lgdCode = lgdCode,
                pincode = pincode,
                wardCount = wardCount,
                centerLat = centerLat,
                centerLng = centerLng,
                contactOffice = contactOffice
            )) {
                is GovernanceMutationResult.Success -> snackbarMessage.value = res.message
                is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
            }
        }
    }

    fun togglePanchayatStatus(panchayat: Panchayat) {
        viewModelScope.launch {
            when (val res = repository.togglePanchayatStatus(persistedSession.value, panchayat)) {
                is GovernanceMutationResult.Success -> snackbarMessage.value = res.message
                is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
            }
        }
    }

    fun verifyUserAccount(user: UserProfile, verificationStatus: VerificationStatus, accountStatus: AccountStatus) {
        viewModelScope.launch {
            when (val res = repository.verifyUserAccount(persistedSession.value, user, verificationStatus, accountStatus)) {
                is GovernanceMutationResult.Success -> snackbarMessage.value = res.message
                is GovernanceMutationResult.Denied -> snackbarMessage.value = res.reason
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { repository.markNotificationRead(notificationId) }
    }

    // --- 14-Step Evaluation Demo Controls ---

    fun startDemo(onNavigate: (String) -> Unit) {
        viewModelScope.launch {
            val session = persistedSession.value
            if (session == null || Permission.RUN_DECISIONLAB !in session.permissions) {
                repository.loginWithDemoRole(UserRole.PANCHAYAT_ADMIN, "moulivakkam")
            }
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

    private data class AuthSubExtras(
        val notifs: List<AppNotificationRecord>,
        val users: List<UserProfile>,
        val sync: SyncStatus,
        val pending: Int
    )

    private data class AuthExtrasBundle(
        val session: AuthSession?,
        val authUiState: AuthUiState,
        val villages: List<Village>,
        val auditLogs: List<AuditLogRecord>,
        val notifications: List<AppNotificationRecord>,
        val managedUsers: List<UserProfile>,
        val syncStatus: SyncStatus,
        val pendingSyncCount: Int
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
