package com.example.data.repository

import android.content.Context
import com.example.data.local.CivicNexusDao
import com.example.data.local.SeedDataGenerator
import com.example.data.local.SettingsDataStore
import com.example.data.model.*
import com.example.data.remote.*
import com.example.domain.auth.*
import com.example.domain.engine.*
import com.example.domain.util.MultilingualCivicHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Locale
import kotlin.system.measureTimeMillis

data class ConnectionStatus(
    val isLive: Boolean = false,
    val serverUrl: String = SettingsDataStore.DEFAULT_SERVER_URL,
    val message: String = "Using local deterministic prototype engine",
    val latencyMs: Long? = null,
    val isChecking: Boolean = false
)

sealed class GovernanceMutationResult<out T> {
    data class Success<T>(val data: T, val message: String? = null) : GovernanceMutationResult<T>()
    data class Denied(val reason: String) : GovernanceMutationResult<Nothing>()
}

class CivicNexusRepository(
    private val dao: CivicNexusDao,
    private val settings: SettingsDataStore,
    private val api: CivicNexusApi,
    private val baseUrlInterceptor: DynamicBaseUrlInterceptor,
    private val appContext: Context? = null,
    private val authProvider: AuthProvider = LocalPrototypeAuthProvider(dao)
) {

    private val _connectionStatus = MutableStateFlow(ConnectionStatus())
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _syncStatus = MutableStateFlow(SyncStatus.OFFLINE)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    val serverUrlFlow: Flow<String> = settings.serverUrlFlow
    val languageFlow: Flow<AppLanguage> = settings.languageFlow
    val roleModeFlow: Flow<AppRoleMode> = settings.roleModeFlow
    val activePanchayatIdFlow: Flow<String> = settings.activePanchayatIdFlow
    val persistedSessionFlow: Flow<AuthSession?> = settings.persistedSessionFlow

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
    val allUsers: Flow<List<UserProfile>> = dao.getAllUsers()

    val pendingSyncCountFlow: Flow<Int> = dao.getAllIssues().map { list ->
        list.count { it.syncStatus == "QUEUED_OFFLINE" }
    }

    fun wardsForPanchayat(panchayatId: String): Flow<List<Ward>> = dao.getWardsForPanchayat(panchayatId)
    fun villagesForPanchayat(panchayatId: String): Flow<List<Village>> = dao.getVillagesForPanchayat(panchayatId)
    fun issuesForPanchayat(panchayatId: String): Flow<List<Issue>> = dao.getIssuesForPanchayat(panchayatId)
    fun clustersForPanchayat(panchayatId: String): Flow<List<IssueCluster>> = dao.getClustersForPanchayat(panchayatId)
    fun predictionsForPanchayat(panchayatId: String): Flow<List<PredictionRecord>> = dao.getPredictionsForPanchayat(panchayatId)
    fun governmentWorks(panchayatId: String): Flow<List<GovernmentWork>> = dao.getGovernmentWorks(panchayatId)
    fun communityInitiatives(panchayatId: String): Flow<List<CommunityInitiative>> = dao.getCommunityInitiatives(panchayatId)
    fun usersForPanchayat(panchayatId: String): Flow<List<UserProfile>> = dao.getUsersForPanchayat(panchayatId)
    fun notificationsForUser(panchayatId: String, userId: String): Flow<List<AppNotificationRecord>> =
        dao.getNotificationsForUser(panchayatId, userId)

    fun auditLogsForSession(session: AuthSession?): Flow<List<AuditLogRecord>> {
        if (session == null || Permission.VIEW_AUDIT_LOG !in session.permissions) {
            return MutableStateFlow(emptyList())
        }
        return if (session.role == UserRole.SUPER_ADMIN) {
            dao.getAllAuditLogs()
        } else {
            dao.getAuditLogsForPanchayat(session.panchayatId)
        }
    }

    fun filterIssuesForSession(issues: List<Issue>, session: AuthSession?): List<Issue> {
        if (session == null) return emptyList()
        return issues
            .filter { AccessPolicy.canViewIssue(session, it) }
            .map { AccessPolicy.redactIssueForRole(session, it) }
    }

    fun filterInitiativesForSession(
        initiatives: List<CommunityInitiative>,
        session: AuthSession?
    ): List<CommunityInitiative> {
        if (session == null) return emptyList()
        return initiatives.filter { AccessPolicy.canViewInitiative(session, it) }
    }

    suspend fun initialize() {
        SeedDataGenerator.seedIfEmpty(dao, appContext)
        val savedUrl = settings.serverUrlFlow.first()
        baseUrlInterceptor.setBaseUrl(savedUrl)
        _connectionStatus.value = _connectionStatus.value.copy(serverUrl = savedUrl)
        revalidatePersistedSession()
    }

    suspend fun revalidatePersistedSession() {
        val session = settings.persistedSessionFlow.first()
        if (session == null || session.isExpired) {
            baseUrlInterceptor.setGovernanceContext(null, null, null)
            if (session != null) settings.clearAuthSession()
            return
        }
        if (session.role == UserRole.PUBLIC_VIEWER) {
            baseUrlInterceptor.setGovernanceContext(session.panchayatId, session.role.name, session.userId)
            return
        }
        val dbUser = dao.getUserById(session.userId)
        if (dbUser == null || dbUser.accountStatus == AccountStatus.DEACTIVATED.name) {
            baseUrlInterceptor.setGovernanceContext(null, null, null)
            settings.clearAuthSession()
            return
        }
        val dbVerif = runCatching { VerificationStatus.valueOf(dbUser.verificationStatus) }
            .getOrDefault(session.verificationStatus)
        val dbAcct = runCatching { AccountStatus.valueOf(dbUser.accountStatus) }
            .getOrDefault(session.accountStatus)
        val effective = if (
            dbVerif != session.verificationStatus ||
            dbAcct != session.accountStatus ||
            dbUser.linkedResolverId != session.linkedResolverId
        ) {
            session.copy(
                verificationStatus = dbVerif,
                accountStatus = dbAcct,
                linkedResolverId = dbUser.linkedResolverId,
                permissions = AccessPolicy.permissionsFor(session.role, dbVerif)
            ).also { settings.saveAuthSession(it) }
        } else {
            session
        }
        baseUrlInterceptor.setGovernanceContext(effective.panchayatId, effective.role.name, effective.userId)
    }

    suspend fun setRoleMode(mode: AppRoleMode) = settings.saveRoleMode(mode)
    suspend fun setLanguage(language: AppLanguage) = settings.saveLanguage(language)
    suspend fun setActivePanchayat(panchayatId: String) = settings.saveActivePanchayatId(panchayatId)

    // --- Authentication & Session Lifecycle ---

    suspend fun login(identifier: String, password: String): AuthResult {
        val result = authProvider.login(identifier, password)
        if (result is AuthResult.Success) {
            onSessionEstablished(result.session, "USER_LOGIN")
        }
        return result
    }

    suspend fun registerCitizen(request: CitizenRegistrationRequest): AuthResult {
        val result = authProvider.registerCitizen(request)
        if (result is AuthResult.Success) {
            onSessionEstablished(result.session, "CITIZEN_REGISTER")
        }
        return result
    }

    suspend fun registerPartnerOrOfficial(request: PartnerRegistrationRequest): AuthResult {
        val result = authProvider.registerPartnerOrOfficial(request)
        if (result is AuthResult.Success) {
            onSessionEstablished(result.session, "PARTNER_REGISTER")
            dao.insertNotification(
                AppNotificationRecord(
                    id = "notif_${System.currentTimeMillis()}",
                    panchayatId = result.session.panchayatId,
                    targetUserId = null,
                    title = "Verification Requested",
                    message = "${result.session.displayName} (${result.session.role.label}) registered with PENDING verification.",
                    createdAtMillis = System.currentTimeMillis(),
                    titleKey = "notif_verif_req_title",
                    messageKey = "notif_verif_req_msg",
                    messageArgsCsv = "${result.session.displayName}|${result.session.role.name}"
                )
            )
        }
        return result
    }

    suspend fun verifySimulatedOtp(userId: String, otpCode: String): AuthResult {
        val result = authProvider.verifySimulatedOtp(userId, otpCode)
        if (result is AuthResult.Success) {
            onSessionEstablished(result.session, "OTP_VERIFIED")
        }
        return result
    }

    suspend fun resendSimulatedOtp(userId: String): AuthResult {
        return authProvider.resendSimulatedOtp(userId)
    }

    suspend fun requestPasswordResetOtp(identifier: String): AuthResult {
        return authProvider.requestPasswordResetOtp(identifier)
    }

    suspend fun resetPasswordWithOtp(
        identifier: String,
        otpCode: String,
        newPassword: String
    ): AuthResult {
        val result = authProvider.resetPasswordWithOtp(identifier, otpCode, newPassword)
        if (result is AuthResult.Success) {
            onSessionEstablished(result.session, "PASSWORD_RESET")
        }
        return result
    }

    suspend fun loginWithDemoRole(role: UserRole, panchayatId: String): AuthResult {
        val result = authProvider.loginWithDemoRole(role, panchayatId)
        if (result is AuthResult.Success) {
            onSessionEstablished(result.session, "DEMO_LOGIN")
        }
        return result
    }

    suspend fun continueAsPublicViewer(panchayatId: String): AuthResult {
        val result = authProvider.continueAsPublicViewer(panchayatId)
        if (result is AuthResult.Success) {
            onSessionEstablished(result.session, "PUBLIC_VIEWER_ENTRY")
        }
        return result
    }

    suspend fun logout(currentSession: AuthSession?) {
        if (currentSession != null && currentSession.role != UserRole.PUBLIC_VIEWER) {
            recordAuditLog(
                session = currentSession,
                action = "USER_LOGOUT",
                recordType = "AuthSession",
                recordId = currentSession.userId,
                previousStatus = "ACTIVE",
                newStatus = "SIGNED_OUT",
                notes = "Session terminated cleanly on device"
            )
        }
        settings.clearAuthSession()
        baseUrlInterceptor.setGovernanceContext(null, null, null)
    }

    suspend fun updateUserProfile(
        session: AuthSession,
        displayName: String,
        phone: String
    ): GovernanceMutationResult<AuthSession> {
        if (session.role == UserRole.PUBLIC_VIEWER) {
            return GovernanceMutationResult.Denied("Public Viewer accounts have no editable profile.")
        }
        val cleanName = displayName.trim()
        val cleanPhone = phone.trim()
        if (cleanName.length < 2) {
            return GovernanceMutationResult.Denied("Display name must be at least 2 characters.")
        }
        val existing = dao.getUserById(session.userId)
            ?: return GovernanceMutationResult.Denied("User record not found.")
        val updated = existing.copy(displayName = cleanName, phone = cleanPhone)
        dao.insertUserProfile(updated)
        val newSession = session.copy(displayName = cleanName, phone = cleanPhone)
        settings.saveAuthSession(newSession)
        recordAuditLog(
            session = newSession,
            action = "PROFILE_UPDATED",
            recordType = "UserProfile",
            recordId = updated.id,
            previousStatus = existing.displayName,
            newStatus = cleanName
        )
        return GovernanceMutationResult.Success(newSession, "Profile updated.")
    }

    suspend fun changeUserPassword(
        session: AuthSession,
        currentPassword: String,
        newPassword: String
    ): GovernanceMutationResult<Unit> {
        if (session.role == UserRole.PUBLIC_VIEWER) {
            return GovernanceMutationResult.Denied("Guest sessions do not have passwords.")
        }
        val user = dao.getUserById(session.userId)
            ?: return GovernanceMutationResult.Denied("Account not found.")
        if (!PasswordHasher.verifyPassword(currentPassword, user.passwordHash)) {
            return GovernanceMutationResult.Denied("Current password is incorrect.")
        }
        if (newPassword.length < 6) {
            return GovernanceMutationResult.Denied("New password must be at least 6 characters.")
        }
        dao.insertUserProfile(user.copy(passwordHash = PasswordHasher.hashPassword(newPassword)))
        recordAuditLog(
            session = session,
            action = "PASSWORD_CHANGED",
            recordType = "UserProfile",
            recordId = user.id,
            previousStatus = "UPDATED",
            newStatus = "PASSWORD_CHANGED"
        )
        return GovernanceMutationResult.Success(Unit, "Password updated successfully.")
    }

    suspend fun deactivateUserAccount(session: AuthSession): GovernanceMutationResult<Unit> {
        if (session.role == UserRole.PUBLIC_VIEWER) {
            return GovernanceMutationResult.Denied("Public guest session cannot be deactivated.")
        }
        val user = dao.getUserById(session.userId)
            ?: return GovernanceMutationResult.Denied("Account not found.")
        dao.updateUserVerificationAndStatus(
            userId = user.id,
            verificationStatus = user.verificationStatus,
            accountStatus = AccountStatus.DEACTIVATED.name
        )
        recordAuditLog(
            session = session,
            action = "ACCOUNT_DEACTIVATED",
            recordType = "UserProfile",
            recordId = user.id,
            previousStatus = user.accountStatus,
            newStatus = AccountStatus.DEACTIVATED.name
        )
        settings.clearAuthSession()
        baseUrlInterceptor.setGovernanceContext(null, null, null)
        return GovernanceMutationResult.Success(Unit, "Account deactivated and signed out.")
    }

    private suspend fun onSessionEstablished(session: AuthSession, action: String) {
        settings.saveAuthSession(session)
        settings.saveActivePanchayatId(session.panchayatId)
        settings.saveRoleMode(session.role.toLegacyMode())
        baseUrlInterceptor.setGovernanceContext(session.panchayatId, session.role.name, session.userId)
        if (session.role != UserRole.PUBLIC_VIEWER) {
            recordAuditLog(
                session = session,
                action = action,
                recordType = "AuthSession",
                recordId = session.userId,
                previousStatus = "SIGNED_OUT",
                newStatus = "ACTIVE (${session.role.name})",
                notes = if (session.isDemoAccount) "DEMO ACCOUNT session" else "Standard session"
            )
        }
    }

    // --- Backend Connectivity & Sync ---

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
                _syncStatus.value = SyncStatus.SYNCING
                syncQueuedOfflineIssues()
                _syncStatus.value = SyncStatus.ONLINE
                ConnectionStatus(
                    isLive = true,
                    serverUrl = cleaned,
                    message = "Connected to $serviceLabel",
                    latencyMs = elapsed,
                    isChecking = false
                )
            } else {
                _syncStatus.value = SyncStatus.OFFLINE
                ConnectionStatus(
                    isLive = false,
                    serverUrl = cleaned,
                    message = "Backend reachable but returned unexpected health status; using local engine",
                    latencyMs = elapsed,
                    isChecking = false
                )
            }
        } catch (e: Exception) {
            _syncStatus.value = SyncStatus.OFFLINE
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

    suspend fun syncQueuedOfflineIssues(): Int {
        val queued = dao.getQueuedOfflineIssues()
        if (queued.isEmpty()) return 0
        var syncedCount = 0
        queued.forEach { issue ->
            val result = runCatching {
                api.createIssue(
                    CreateIssueRequest(
                        panchayatId = issue.panchayatId,
                        wardNumber = issue.wardNumber,
                        title = issue.title,
                        description = issue.description,
                        category = issue.category,
                        lat = issue.lat,
                        lng = issue.lng,
                        peopleAffected = issue.peopleAffected,
                        originalLanguage = issue.originalLanguage
                    )
                )
            }
            if (result.isSuccess && result.getOrNull()?.isSuccessful == true) {
                dao.updateIssueSyncStatus(issue.id, "SYNCED")
                syncedCount++
            }
        }
        return syncedCount
    }

    // --- Issue Submission (Backward-Compatible + Auth/Complaint Code/Sync/Audit) ---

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
        isEmergency: Boolean,
        citizenId: String? = null,
        villageId: String? = null,
        isSensitive: Boolean = false,
        session: AuthSession? = null,
        villageName: String? = null
    ): Issue {
        if (session != null) {
            val access = AccessPolicy.checkAccess(session, Permission.SUBMIT_PROBLEM, panchayatId)
            if (!access.allowed) {
                throw SecurityException(access.reason ?: "Not authorized to submit problem")
            }
        }
        val now = System.currentTimeMillis()
        val id = "issue-cit-${now.toString().takeLast(6)}"
        val seq = (dao.getIssueCountForPanchayat(panchayatId) + 1).coerceAtLeast(1)
        val pCode = when (panchayatId.lowercase(Locale.ROOT)) {
            "moulivakkam" -> "MLV"
            "salamangalam" -> "SLM"
            else -> panchayatId.take(3).uppercase(Locale.ROOT).padEnd(3, 'X')
        }
        val complaintCode = String.format(Locale.US, "CNX-%s-2026-%05d", pCode, seq)

        val fallbackLang = settings.languageFlow.first()
        val detectedLang = MultilingualCivicHelper.detectInputLanguage(title, description, fallbackLang)
        val (translatedTitle, translatedDesc) = MultilingualCivicHelper.generatePrototypeEnglishTranslation(
            title = title.trim(),
            description = description.trim(),
            sourceLangCode = detectedLang,
            category = category,
            wardNumber = wardNumber
        )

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
            reportedAtMillis = now,
            reporterContactOptional = contactOptional?.takeIf { it.isNotBlank() },
            isEmergency = isEmergency,
            provenance = DataProvenance.SYNTHETIC_PROTOTYPE.name,
            complaintCode = complaintCode,
            citizenId = citizenId ?: session?.userId,
            villageId = villageId,
            isSensitive = isSensitive,
            priorityApprovalStatus = "AI_SUGGESTED",
            syncStatus = if (_connectionStatus.value.isLive) "SYNCED" else "QUEUED_OFFLINE",
            originalLanguage = detectedLang,
            translatedTitleEn = translatedTitle,
            translatedDescriptionEn = translatedDesc,
            villageName = villageName
        )
        val priority = PriorityEngine.calculatePriority(draft)
        var finalized = draft.copy(
            priorityScore = priority.totalScore,
            status = IssueStatus.PRIORITISED.displayName
        )

        dao.insertIssue(finalized)
        dao.insertPriorityScore(priority)
        recomputeAnalytics(panchayatId)

        if (_connectionStatus.value.isLive) {
            val remoteOk = runCatching {
                api.createIssue(
                    CreateIssueRequest(
                        panchayatId = panchayatId,
                        wardNumber = wardNumber,
                        title = finalized.title,
                        description = finalized.description,
                        category = finalized.category,
                        lat = lat,
                        lng = lng,
                        peopleAffected = peopleAffected,
                        originalLanguage = detectedLang
                    )
                ).isSuccessful
            }.getOrDefault(false)
            if (!remoteOk) {
                dao.updateIssueSyncStatus(finalized.id, "QUEUED_OFFLINE")
                finalized = finalized.copy(syncStatus = "QUEUED_OFFLINE")
            }
        }

        if (session != null) {
            recordAuditLog(
                session = session,
                action = "COMPLAINT_SUBMITTED",
                recordType = "Issue",
                recordId = finalized.id,
                previousStatus = "NEW",
                newStatus = finalized.status,
                notes = "Complaint ID $complaintCode [$detectedLang] (${finalized.syncStatus})"
            )
            dao.insertNotification(
                AppNotificationRecord(
                    id = "notif_${now}_cit",
                    panchayatId = panchayatId,
                    targetUserId = session.userId,
                    title = "Complaint Logged: $complaintCode",
                    message = "Your ${category.displayName} report in Ward $wardNumber received AI priority ${finalized.priorityScore}/100.",
                    relatedIssueId = finalized.id,
                    createdAtMillis = now,
                    titleKey = "notif_complaint_logged_title",
                    messageKey = "notif_complaint_logged_msg",
                    messageArgsCsv = "$complaintCode|${category.displayName}|$wardNumber|${finalized.priorityScore}"
                )
            )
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

    // --- DecisionLab (Backward-Compatible + Session Authorization & Audit) ---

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

    suspend fun runDecisionLabWithSession(
        session: AuthSession?,
        problem: Issue,
        budgetInr: Int,
        workforce: Int,
        implementationDays: Int,
        interventions: List<InterventionType>,
        saveToReports: Boolean
    ): GovernanceMutationResult<SimulationBundle> {
        val access = AccessPolicy.checkAccess(session, Permission.RUN_DECISIONLAB, problem.panchayatId)
        if (!access.allowed || session == null) {
            return GovernanceMutationResult.Denied(access.reason ?: "DecisionLab access denied.")
        }
        val bundle = runAndSaveDecisionLabSimulation(
            problem = problem,
            budgetInr = budgetInr,
            workforce = workforce,
            implementationDays = implementationDays,
            interventions = interventions,
            saveToReports = saveToReports
        )
        if (saveToReports) {
            recordAuditLog(
                session = session,
                action = "DECISIONLAB_REPORT_SAVED",
                recordType = "DecisionScenario",
                recordId = bundle.scenario.id,
                previousStatus = "SIMULATED",
                newStatus = "SAVED (${bundle.scenario.recommendedInterventionName})"
            )
        }
        return GovernanceMutationResult.Success(bundle)
    }

    // --- Priority Human-in-the-Loop Approval ---

    suspend fun approveOrModifyIssuePriority(
        session: AuthSession?,
        issue: Issue,
        newPriorityScore: Int,
        approvalDecision: String // APPROVED / MODIFIED / REJECTED
    ): GovernanceMutationResult<Issue> {
        val access = AccessPolicy.checkAccess(session, Permission.APPROVE_PRIORITY, issue.panchayatId)
        if (!access.allowed || session == null) {
            return GovernanceMutationResult.Denied(access.reason ?: "Only verified Panchayat Admin can approve priority.")
        }
        val clamped = newPriorityScore.coerceIn(0, 100)
        dao.updateIssuePriorityApproval(
            issueId = issue.id,
            priorityScore = clamped,
            approvalStatus = approvalDecision,
            approvedBy = "${session.displayName} (${session.role.label})"
        )
        recordAuditLog(
            session = session,
            action = "PRIORITY_$approvalDecision",
            recordType = "Issue",
            recordId = issue.id,
            previousStatus = "Score ${issue.priorityScore} (${issue.priorityApprovalStatus})",
            newStatus = "Score $clamped ($approvalDecision)"
        )
        val updated = dao.getIssueById(issue.id) ?: issue.copy(
            priorityScore = clamped,
            priorityApprovalStatus = approvalDecision,
            priorityApprovedBy = session.displayName
        )
        return GovernanceMutationResult.Success(updated, "Priority $approvalDecision ($clamped/100).")
    }

    // --- Resolver Assignment & Execution ---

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
        dao.updateIssueAssignment(issue.id, match.resolver.id, IssueStatus.ASSIGNED.displayName)
    }

    suspend fun approveResolverAssignmentForSession(
        session: AuthSession?,
        issue: Issue,
        match: ResolverMatchResult
    ): GovernanceMutationResult<Unit> {
        val access = AccessPolicy.checkAccess(session, Permission.ASSIGN_RESOLVER, issue.panchayatId)
        if (!access.allowed || session == null) {
            return GovernanceMutationResult.Denied(access.reason ?: "Resolver assignment access denied.")
        }
        approveResolverAssignment(issue, match)
        recordAuditLog(
            session = session,
            action = "RESOLVER_ASSIGNED",
            recordType = "Issue",
            recordId = issue.id,
            previousStatus = issue.status,
            newStatus = "${IssueStatus.ASSIGNED.displayName} (${match.resolver.name})"
        )
        val issueCode = issue.complaintCode.ifBlank { issue.id }
        dao.insertNotification(
            AppNotificationRecord(
                id = "notif_${System.currentTimeMillis()}_asgn",
                panchayatId = issue.panchayatId,
                targetUserId = issue.citizenId,
                title = "Resolver Assigned ($issueCode)",
                message = "${match.resolver.name} assigned under ${match.recommendedTrack.label}.",
                relatedIssueId = issue.id,
                createdAtMillis = System.currentTimeMillis(),
                titleKey = "notif_resolver_assigned_title",
                messageKey = "notif_resolver_assigned_msg",
                messageArgsCsv = "$issueCode|${match.resolver.name}|${match.recommendedTrack.label}"
            )
        )
        return GovernanceMutationResult.Success(Unit, "Assigned ${match.resolver.name}")
    }

    suspend fun updateCaseStatusBySession(
        session: AuthSession?,
        issue: Issue,
        newStatus: IssueStatus,
        note: String = ""
    ): GovernanceMutationResult<Unit> {
        val access = AccessPolicy.checkAccess(session, Permission.UPDATE_CASE_STATUS, issue.panchayatId)
        if (!access.allowed || session == null) {
            return GovernanceMutationResult.Denied(access.reason ?: "Status update denied.")
        }
        // Resolvers/NGOs can only mutate cases explicitly assigned to their linked organisation
        if (session.role in setOf(UserRole.RESOLVER_DEPT, UserRole.NGO_CSR) &&
            (session.linkedResolverId == null || issue.assignedResolverId != session.linkedResolverId)
        ) {
            return GovernanceMutationResult.Denied("Case is not assigned to your resolver/NGO organisation.")
        }
        dao.updateIssueStatus(issue.id, newStatus.displayName)
        recordAuditLog(
            session = session,
            action = "ISSUE_STATUS_UPDATED",
            recordType = "Issue",
            recordId = issue.id,
            previousStatus = issue.status,
            newStatus = newStatus.displayName,
            notes = note
        )
        return GovernanceMutationResult.Success(Unit, "Status updated to ${newStatus.displayName}.")
    }

    // --- Evidence Analysis & Verification ---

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
            officialApproved = approveResolution,
            context = appContext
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

    suspend fun verifyAndResolveEvidenceForSession(
        session: AuthSession?,
        issue: Issue,
        beforeUri: String,
        workUri: String?,
        afterUri: String,
        approveResolution: Boolean
    ): GovernanceMutationResult<VerificationRecord> {
        val perm = if (approveResolution) Permission.REVIEW_EVIDENCE else Permission.UPLOAD_COMPLETION_EVIDENCE
        val access = AccessPolicy.checkAccess(session, perm, issue.panchayatId)
        if (!access.allowed || session == null) {
            return GovernanceMutationResult.Denied(access.reason ?: "Evidence action denied.")
        }
        // Only Panchayat officials/admin/super_admin can mark final official sign-off
        val canSignOff = session.role in setOf(
            UserRole.PANCHAYAT_ADMIN,
            UserRole.PANCHAYAT_OFFICIAL,
            UserRole.SUPER_ADMIN
        )
        if (approveResolution && !canSignOff) {
            return GovernanceMutationResult.Denied("Only authorised Panchayat Officials can give final resolution approval.")
        }
        val record = verifyAndResolveEvidence(
            issueId = issue.id,
            beforeUri = beforeUri,
            workUri = workUri,
            afterUri = afterUri,
            approveResolution = approveResolution
        )
        recordAuditLog(
            session = session,
            action = if (approveResolution) "EVIDENCE_OFFICIALLY_APPROVED" else "COMPLETION_EVIDENCE_UPLOADED",
            recordType = "VerificationRecord",
            recordId = record.id,
            previousStatus = issue.status,
            newStatus = if (approveResolution && !record.duplicateDetected) IssueStatus.RESOLVED.displayName else IssueStatus.VERIFICATION.displayName,
            notes = "AI screening ${record.aiAssistedConfidencePercent}% (duplicate=${record.duplicateDetected})"
        )
        return GovernanceMutationResult.Success(record)
    }

    suspend fun updateIssueStatus(issueId: String, status: IssueStatus) {
        dao.updateIssueStatus(issueId, status.displayName)
    }

    // --- Citizen Feedback ---

    suspend fun submitCitizenFeedback(
        session: AuthSession?,
        issue: Issue,
        rating: Int,
        feedback: String
    ): GovernanceMutationResult<Unit> {
        if (session == null || session.role != UserRole.CITIZEN || issue.citizenId != session.userId) {
            return GovernanceMutationResult.Denied("Only the reporting citizen can rate resolution of this complaint.")
        }
        dao.updateIssueFeedback(issue.id, feedback.trim(), rating.coerceIn(1, 5))
        recordAuditLog(
            session = session,
            action = "CITIZEN_FEEDBACK_SUBMITTED",
            recordType = "Issue",
            recordId = issue.id,
            previousStatus = issue.status,
            newStatus = "Rated ${rating.coerceIn(1, 5)}/5"
        )
        return GovernanceMutationResult.Success(Unit, "Thank you for rating this resolution.")
    }

    // --- Super Admin / Admin Management ---

    suspend fun createPanchayat(
        session: AuthSession?,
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
    ): GovernanceMutationResult<Panchayat> {
        val access = AccessPolicy.checkAccess(session, Permission.MANAGE_PANCHAYATS, null)
        if (!access.allowed || session == null) {
            return GovernanceMutationResult.Denied(access.reason ?: "Only Super Admin can create Panchayats.")
        }
        val cleanName = name.trim()
        if (cleanName.length < 3 || lgdCode.trim().isEmpty()) {
            return GovernanceMutationResult.Denied("Enter valid Panchayat name and LGD code.")
        }
        val slug = cleanName.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val pId = "${slug}_${System.currentTimeMillis().toString().takeLast(4)}"
        val wards = wardCount.coerceIn(3, 18)
        val newPanchayat = Panchayat(
            id = pId,
            name = cleanName,
            blockName = blockName.trim().ifBlank { "Kundrathur" },
            districtName = districtName.trim().ifBlank { "Kancheepuram" },
            stateName = stateName.trim().ifBlank { "Tamil Nadu" },
            lgdCode = lgdCode.trim(),
            centerLat = centerLat,
            centerLng = centerLng,
            officialPopulation = null,
            wardCount = wards,
            dataSourceNote = "Admin-created Panchayat boundary • Official Census figure not yet imported",
            pincode = pincode.trim().ifBlank { "600116" },
            status = "ACTIVE",
            contactOffice = contactOffice.trim().ifBlank { "$cleanName Gram Panchayat Office" }
        )
        dao.insertPanchayat(newPanchayat)
        val generatedWards = (1..wards).map { w ->
            Ward(
                id = "${pId}_w$w",
                panchayatId = pId,
                wardNumber = w,
                name = "$cleanName Ward $w",
                centerLat = centerLat + (w - wards / 2.0) * 0.0012,
                centerLng = centerLng + ((w % 3) - 1) * 0.0014,
                estimatedHouseholds = 180 + w * 25
            )
        }
        dao.insertWards(generatedWards)
        dao.insertVillages(
            listOf(
                Village(
                    id = "${pId}_v1",
                    panchayatId = pId,
                    name = cleanName,
                    lgdVillageCode = lgdCode.trim(),
                    lat = centerLat,
                    lng = centerLng
                )
            )
        )
        recordAuditLog(
            session = session,
            action = "PANCHAYAT_CREATED",
            recordType = "Panchayat",
            recordId = pId,
            previousStatus = "NONE",
            newStatus = "ACTIVE ($cleanName)"
        )
        return GovernanceMutationResult.Success(newPanchayat, "Panchayat $cleanName created.")
    }

    suspend fun togglePanchayatStatus(
        session: AuthSession?,
        panchayat: Panchayat
    ): GovernanceMutationResult<Unit> {
        val access = AccessPolicy.checkAccess(session, Permission.MANAGE_PANCHAYATS, null)
        if (!access.allowed || session == null) {
            return GovernanceMutationResult.Denied(access.reason ?: "Only Super Admin can update Panchayat status.")
        }
        val next = if (panchayat.status == "ACTIVE") "INACTIVE" else "ACTIVE"
        dao.updatePanchayatStatus(panchayat.id, next)
        recordAuditLog(
            session = session,
            action = "PANCHAYAT_STATUS_CHANGED",
            recordType = "Panchayat",
            recordId = panchayat.id,
            previousStatus = panchayat.status,
            newStatus = next
        )
        return GovernanceMutationResult.Success(Unit, "${panchayat.name} marked $next.")
    }

    suspend fun verifyUserAccount(
        session: AuthSession?,
        targetUser: UserProfile,
        newVerificationStatus: VerificationStatus,
        newAccountStatus: AccountStatus
    ): GovernanceMutationResult<Unit> {
        val access = AccessPolicy.checkAccess(session, Permission.MANAGE_USERS, targetUser.panchayatId)
        if (!access.allowed || session == null) {
            return GovernanceMutationResult.Denied(access.reason ?: "User verification denied.")
        }
        dao.updateUserVerificationAndStatus(
            userId = targetUser.id,
            verificationStatus = newVerificationStatus.name,
            accountStatus = newAccountStatus.name
        )
        recordAuditLog(
            session = session,
            action = "USER_VERIFICATION_UPDATED",
            recordType = "UserProfile",
            recordId = targetUser.id,
            previousStatus = "${targetUser.verificationStatus}/${targetUser.accountStatus}",
            newStatus = "${newVerificationStatus.name}/${newAccountStatus.name}"
        )
        dao.insertNotification(
            AppNotificationRecord(
                id = "notif_${System.currentTimeMillis()}_usr",
                panchayatId = targetUser.panchayatId,
                targetUserId = targetUser.id,
                title = "Account Status Updated",
                message = "Your ${targetUser.roleMode} account verification is now ${newVerificationStatus.label}.",
                createdAtMillis = System.currentTimeMillis(),
                titleKey = "notif_account_status_title",
                messageKey = "notif_account_status_msg",
                messageArgsCsv = "${targetUser.roleMode}|${newVerificationStatus.label}"
            )
        )
        return GovernanceMutationResult.Success(Unit, "${targetUser.displayName}: ${newVerificationStatus.label}")
    }

    suspend fun markNotificationRead(notificationId: String) {
        dao.markNotificationRead(notificationId)
    }

    suspend fun recordAuditLog(
        session: AuthSession,
        action: String,
        recordType: String,
        recordId: String,
        previousStatus: String,
        newStatus: String,
        notes: String = ""
    ) {
        val log = AuditLogRecord(
            id = "aud_${System.currentTimeMillis()}_${(100..999).random()}",
            panchayatId = session.panchayatId,
            actorUserId = session.userId,
            actorName = session.displayName,
            actorRole = session.role.name,
            action = action,
            recordType = recordType,
            recordId = recordId,
            previousStatus = previousStatus,
            newStatus = newStatus,
            notes = notes,
            timestampMillis = System.currentTimeMillis()
        )
        dao.insertAuditLog(log)
    }
}
