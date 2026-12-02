package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CivicNexusDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.*
import com.example.data.remote.*
import com.example.data.repository.CivicNexusRepository
import com.example.data.repository.GovernanceMutationResult
import com.example.domain.auth.*
import com.example.domain.engine.ResolverMatcher
import com.example.ui.viewmodel.Routes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CivicNexusAuthTest {

    private lateinit var context: Context
    private lateinit var database: CivicNexusDatabase
    private lateinit var settings: SettingsDataStore
    private lateinit var repository: CivicNexusRepository

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CivicNexusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settings = SettingsDataStore(context)
        repository = CivicNexusRepository(
            dao = database.dao(),
            settings = settings,
            api = offlineApi(),
            baseUrlInterceptor = DynamicBaseUrlInterceptor(SettingsDataStore.DEFAULT_SERVER_URL),
            appContext = context
        )
        repository.initialize()
    }

    @After
    fun teardown() {
        database.close()
    }

    private fun offlineApi(): CivicNexusApi = object : CivicNexusApi {
        private fun fail(): Nothing = throw IOException("Offline")
        override suspend fun healthCheck(): Response<HealthResponse> = fail()
        override suspend fun getPanchayats(): Response<List<PanchayatDto>> = fail()
        override suspend fun getPanchayatById(id: String): Response<PanchayatDto> = fail()
        override suspend fun getIssues(panchayatId: String?): Response<List<IssueDto>> = fail()
        override suspend fun createIssue(body: CreateIssueRequest): Response<IssueDto> = fail()
        override suspend fun getPriorityQueue(panchayatId: String): Response<List<Map<String, Any>>> = fail()
        override suspend fun getRecurringProblems(panchayatId: String): Response<List<Map<String, Any>>> = fail()
        override suspend fun getHotspots(panchayatId: String): Response<List<Map<String, Any>>> = fail()
        override suspend fun getPredictions(panchayatId: String): Response<List<Map<String, Any>>> = fail()
        override suspend fun getGovernmentWorks(panchayatId: String): Response<List<Map<String, Any>>> = fail()
        override suspend fun matchResolvers(body: ResolverMatchRequest): Response<List<Map<String, Any>>> = fail()
        override suspend fun uploadEvidence(body: EvidenceAnalyseRequest): Response<Map<String, Any>> = fail()
        override suspend fun analyseEvidence(body: EvidenceAnalyseRequest): Response<Map<String, Any>> = fail()
        override suspend fun submitVerification(body: VerificationSubmitRequest): Response<Map<String, Any>> = fail()
        override suspend fun simulateDecisionLab(body: DecisionLabSimulateRequest): Response<DecisionLabSimulateResponse> = fail()
        override suspend fun getDecisionScenarios(): Response<List<Map<String, Any>>> = fail()
        override suspend fun getDecisionScenarioById(id: String): Response<Map<String, Any>> = fail()
        override suspend fun getVillagePriorityReport(panchayatId: String): Response<VillagePriorityReportDto> = fail()
        override suspend fun getDataSources(): Response<List<Map<String, Any>>> = fail()
        override suspend fun getEmergencyContacts(): Response<List<Map<String, Any>>> = fail()
    }

    @Test
    fun `invalid login is rejected and valid demo or registered login succeeds`() = runBlocking {
        val badLogin = repository.login("nonexistent@civicnexus.local", "wrongpass")
        assertTrue(badLogin is AuthResult.Failure)

        val demoLogin = repository.loginWithDemoRole(UserRole.PANCHAYAT_ADMIN, "moulivakkam")
        assertTrue(demoLogin is AuthResult.Success)
        val session = (demoLogin as AuthResult.Success).session
        assertEquals(UserRole.PANCHAYAT_ADMIN, session.role)
        assertEquals("moulivakkam", session.panchayatId)
        assertTrue(session.isDemoAccount)

        val wrongPassword = repository.login("citizen.moulivakkam@civicnexus.demo", "incorrect-password")
        assertTrue(wrongPassword is AuthResult.Failure)

        // Register new citizen, verify simulated OTP, sign out, and sign back in with credentials
        val regResult = repository.registerCitizen(
            CitizenRegistrationRequest(
                fullName = "Karthik Kumar",
                email = "karthik@example.org",
                phone = "9876543210",
                password = "StrongPass!9",
                confirmPassword = "StrongPass!9",
                panchayatId = "moulivakkam",
                consentAccepted = true
            )
        )
        assertTrue(regResult is AuthResult.OtpRequired)
        val otpReq = regResult as AuthResult.OtpRequired

        val otpVerified = repository.verifySimulatedOtp(otpReq.userId, otpReq.simulatedPrototypeOtp)
        assertTrue(otpVerified is AuthResult.Success)

        repository.logout((otpVerified as AuthResult.Success).session)
        val validCitizenLogin = repository.login("karthik@example.org", "StrongPass!9")
        assertTrue(validCitizenLogin is AuthResult.Success)
    }

    @Test
    fun `citizen cannot access admin or decisionlab features and cannot see other citizens private data`() = runBlocking {
        val citizenLogin = repository.loginWithDemoRole(UserRole.CITIZEN, "moulivakkam") as AuthResult.Success
        val citizenSession = citizenLogin.session

        assertFalse(AccessPolicy.canAccessRoute(citizenSession, Routes.DECISIONLAB))
        assertFalse(AccessPolicy.canAccessRoute(citizenSession, Routes.USER_MANAGEMENT))
        assertFalse(AccessPolicy.canAccessRoute(citizenSession, Routes.AUDIT_LOGS))
        assertFalse(AccessPolicy.canSwitchPanchayat(citizenSession))

        val ward3 = repository.issuesForPanchayat("moulivakkam").first().first { it.id == "issue-001" }

        val dlAttempt = repository.runDecisionLabWithSession(
            session = citizenSession,
            problem = ward3,
            budgetInr = 50_000,
            workforce = 10,
            implementationDays = 15,
            interventions = listOf(InterventionType.DRAIN_CLEANING),
            saveToReports = true
        )
        assertTrue(dlAttempt is GovernanceMutationResult.Denied)

        val priorityAttempt = repository.approveOrModifyIssuePriority(citizenSession, ward3, 95, "APPROVED")
        assertTrue(priorityAttempt is GovernanceMutationResult.Denied)

        // Another citizen's sensitive complaint & contact must be hidden/redacted
        val otherSensitive = ward3.copy(
            id = "issue-private-other",
            citizenId = "someone_else",
            isSensitive = true,
            reporterContactOptional = "9999900000"
        )
        val otherNonSensitive = ward3.copy(
            id = "issue-public-other",
            citizenId = "someone_else",
            isSensitive = false,
            reporterContactOptional = "9999900000"
        )
        val visible = repository.filterIssuesForSession(listOf(otherSensitive, otherNonSensitive), citizenSession)
        assertEquals(1, visible.size)
        assertNull(visible.first().reporterContactOptional)
        assertNull(visible.first().citizenId)
    }

    @Test
    fun `panchayat admin is tenant isolated to own panchayat and cannot modify other panchayat records`() = runBlocking {
        val mvkAdmin = (repository.loginWithDemoRole(UserRole.PANCHAYAT_ADMIN, "moulivakkam") as AuthResult.Success).session
        assertFalse(AccessPolicy.canSwitchPanchayat(mvkAdmin))

        val slmIssues = repository.issuesForPanchayat("salamangalam").first()
        assertTrue(slmIssues.isNotEmpty())
        val slmIssue = slmIssues.first()

        // Cross-panchayat read filtering returns empty
        val crossVisible = repository.filterIssuesForSession(slmIssues, mvkAdmin)
        assertTrue(crossVisible.isEmpty())

        // Cross-panchayat priority modification & DecisionLab must be denied
        val crossPriority = repository.approveOrModifyIssuePriority(mvkAdmin, slmIssue, 90, "APPROVED")
        assertTrue(crossPriority is GovernanceMutationResult.Denied)

        val crossDl = repository.runDecisionLabWithSession(
            session = mvkAdmin,
            problem = slmIssue,
            budgetInr = 60_000,
            workforce = 10,
            implementationDays = 15,
            interventions = listOf(InterventionType.DRAIN_CLEANING),
            saveToReports = true
        )
        assertTrue(crossDl is GovernanceMutationResult.Denied)
    }

    @Test
    fun `resolver sees only assigned cases without citizen personal contacts and cannot give final official approval`() = runBlocking {
        val resolverSession = (repository.loginWithDemoRole(UserRole.RESOLVER_DEPT, "moulivakkam") as AuthResult.Success).session
        val mvkIssues = repository.issuesForPanchayat("moulivakkam").first()
        val scoped = repository.filterIssuesForSession(mvkIssues, resolverSession)

        assertTrue(scoped.isNotEmpty())
        assertTrue(scoped.all { it.assignedResolverId == resolverSession.linkedResolverId })
        assertTrue(scoped.all { it.reporterContactOptional == null && it.citizenId == null })

        val assignedIssue = scoped.first()
        val finalSignOff = repository.verifyAndResolveEvidenceForSession(
            session = resolverSession,
            issue = assignedIssue,
            beforeUri = "drawable://img_evidence_before",
            workUri = null,
            afterUri = "drawable://img_evidence_after",
            approveResolution = true
        )
        assertTrue(finalSignOff is GovernanceMutationResult.Denied)
    }

    @Test
    fun `public viewer sees redacted non sensitive issues only and cannot submit or mutate`() = runBlocking {
        val guestSession = (repository.continueAsPublicViewer("moulivakkam") as AuthResult.Success).session
        val mvkIssues = repository.issuesForPanchayat("moulivakkam").first()
        val sensitiveCount = mvkIssues.count { it.isSensitive }
        assertTrue(sensitiveCount > 0)

        val visible = repository.filterIssuesForSession(mvkIssues, guestSession)
        assertEquals(mvkIssues.size - sensitiveCount, visible.size)
        assertTrue(visible.none { it.isSensitive })
        assertTrue(visible.all { it.reporterContactOptional == null && it.citizenId == null })
        assertFalse(AccessPolicy.canAccessRoute(guestSession, Routes.CITIZEN_REPORT))
        assertFalse(AccessPolicy.canAccessRoute(guestSession, Routes.DECISIONLAB))
    }

    @Test
    fun `unverified official or ngo cannot perform restricted actions and admin self registration is blocked`() = runBlocking {
        val blockedAdminReg = repository.registerPartnerOrOfficial(
            PartnerRegistrationRequest(
                fullName = "Self Admin",
                email = "selfadmin@example.com",
                phone = "9876500001",
                password = "Password123",
                confirmPassword = "Password123",
                role = UserRole.PANCHAYAT_ADMIN,
                panchayatId = "moulivakkam",
                organizationName = "Test",
                registrationNumber = "REG01",
                serviceCategories = "Drainage",
                consentAccepted = true
            )
        )
        assertTrue(blockedAdminReg is AuthResult.Failure)

        val pendingOfficialReg = repository.registerPartnerOrOfficial(
            PartnerRegistrationRequest(
                fullName = "Pending Official",
                email = "pending.off@example.com",
                phone = "9876500002",
                password = "Password123",
                confirmPassword = "Password123",
                role = UserRole.PANCHAYAT_OFFICIAL,
                panchayatId = "moulivakkam",
                organizationName = "Moulivakkam Panchayat",
                registrationNumber = "TN-OFF-99",
                serviceCategories = "Drainage, Roads",
                consentAccepted = true
            )
        )
        assertTrue(pendingOfficialReg is AuthResult.Success)
        val pendingSession = (pendingOfficialReg as AuthResult.Success).session
        assertEquals(VerificationStatus.PENDING, pendingSession.verificationStatus)

        val ward3 = repository.issuesForPanchayat("moulivakkam").first().first { it.id == "issue-001" }
        val resolvers = repository.allResolvers.first()
        val match = ResolverMatcher.evaluateAndRank(ward3, resolvers).eligibleMatches.first()

        val assignAttempt = repository.approveResolverAssignmentForSession(pendingSession, ward3, match)
        assertTrue(assignAttempt is GovernanceMutationResult.Denied)
    }

    @Test
    fun `authorized decisionlab priority approval audit trail and logout clear session cleanly`() = runBlocking {
        val adminSession = (repository.loginWithDemoRole(UserRole.PANCHAYAT_ADMIN, "moulivakkam") as AuthResult.Success).session
        val ward3 = repository.issuesForPanchayat("moulivakkam").first().first { it.id == "issue-001" }

        val dlResult = repository.runDecisionLabWithSession(
            session = adminSession,
            problem = ward3,
            budgetInr = 75_000,
            workforce = 10,
            implementationDays = 15,
            interventions = listOf(InterventionType.DRAIN_CLEANING, InterventionType.DRAIN_RECONSTRUCTION),
            saveToReports = true
        )
        assertTrue(dlResult is GovernanceMutationResult.Success)

        val approved = repository.approveOrModifyIssuePriority(adminSession, ward3, 88, "MODIFIED")
        assertTrue(approved is GovernanceMutationResult.Success)
        assertEquals(88, (approved as GovernanceMutationResult.Success).data.priorityScore)

        val auditLogs = repository.auditLogsForSession(adminSession).first()
        assertTrue(auditLogs.any { it.action == "DECISIONLAB_REPORT_SAVED" })
        assertTrue(auditLogs.any { it.action == "PRIORITY_MODIFIED" })

        // Super Admin creates a new Panchayat dynamically
        val superSession = (repository.loginWithDemoRole(UserRole.SUPER_ADMIN, "moulivakkam") as AuthResult.Success).session
        val createdPanchayat = repository.createPanchayat(
            session = superSession,
            name = "Somangalam",
            blockName = "Kundrathur",
            districtName = "Kancheepuram",
            stateName = "Tamil Nadu",
            lgdCode = "225501",
            pincode = "600069",
            wardCount = 6,
            centerLat = 12.96,
            centerLng = 80.06,
            contactOffice = "Somangalam GP Office"
        )
        assertTrue(createdPanchayat is GovernanceMutationResult.Success)
        assertTrue(repository.panchayats.first().any { it.name == "Somangalam" })

        // Logout clears persisted session completely
        repository.logout(superSession)
        assertNull(repository.persistedSessionFlow.first())
    }
}
