package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CivicNexusDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.InterventionType
import com.example.data.model.IssueCategory
import com.example.data.remote.*
import com.example.data.repository.CivicNexusRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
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
class CivicNexusRepositoryTest {

    private lateinit var context: Context
    private lateinit var database: CivicNexusDatabase
    private lateinit var settings: SettingsDataStore

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CivicNexusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settings = SettingsDataStore(context)
    }

    @After
    fun teardown() {
        database.close()
    }

    private fun buildFailingApi(httpErrorCode: Int? = null): CivicNexusApi {
        return object : CivicNexusApi {
            private fun failOrError(): Nothing {
                throw IOException("Simulated FastAPI server unreachable")
            }

            override suspend fun healthCheck(): Response<HealthResponse> {
                if (httpErrorCode != null) {
                    return Response.error(
                        httpErrorCode,
                        """{"error":"server error"}""".toResponseBody("application/json".toMediaType())
                    )
                }
                failOrError()
            }

            override suspend fun getPanchayats(): Response<List<PanchayatDto>> = failOrError()
            override suspend fun getPanchayatById(id: String): Response<PanchayatDto> = failOrError()
            override suspend fun getIssues(panchayatId: String?): Response<List<IssueDto>> = failOrError()
            override suspend fun createIssue(body: CreateIssueRequest): Response<IssueDto> = failOrError()
            override suspend fun getPriorityQueue(panchayatId: String): Response<List<Map<String, Any>>> = failOrError()
            override suspend fun getRecurringProblems(panchayatId: String): Response<List<Map<String, Any>>> = failOrError()
            override suspend fun getHotspots(panchayatId: String): Response<List<Map<String, Any>>> = failOrError()
            override suspend fun getPredictions(panchayatId: String): Response<List<Map<String, Any>>> = failOrError()
            override suspend fun getGovernmentWorks(panchayatId: String): Response<List<Map<String, Any>>> = failOrError()
            override suspend fun matchResolvers(body: ResolverMatchRequest): Response<List<Map<String, Any>>> = failOrError()
            override suspend fun uploadEvidence(body: EvidenceAnalyseRequest): Response<Map<String, Any>> = failOrError()
            override suspend fun analyseEvidence(body: EvidenceAnalyseRequest): Response<Map<String, Any>> = failOrError()
            override suspend fun submitVerification(body: VerificationSubmitRequest): Response<Map<String, Any>> = failOrError()
            override suspend fun simulateDecisionLab(body: DecisionLabSimulateRequest): Response<DecisionLabSimulateResponse> = failOrError()
            override suspend fun getDecisionScenarios(): Response<List<Map<String, Any>>> = failOrError()
            override suspend fun getDecisionScenarioById(id: String): Response<Map<String, Any>> = failOrError()
            override suspend fun getVillagePriorityReport(panchayatId: String): Response<VillagePriorityReportDto> = failOrError()
            override suspend fun getDataSources(): Response<List<Map<String, Any>>> = failOrError()
            override suspend fun getEmergencyContacts(): Response<List<Map<String, Any>>> = failOrError()
        }
    }

    @Test
    fun `repository initializes offline seed data with full provenance and runs decisionlab when server fails`() = runBlocking {
        val repository = CivicNexusRepository(
            dao = database.dao(),
            settings = settings,
            api = buildFailingApi(),
            baseUrlInterceptor = DynamicBaseUrlInterceptor(SettingsDataStore.DEFAULT_SERVER_URL),
            appContext = context
        )

        repository.initialize()

        val issues = repository.allIssues.first()
        assertEquals(360, issues.size)

        val works = repository.governmentWorks("moulivakkam").first()
        assertTrue(works.isNotEmpty())
        assertTrue(works.all { it.sourceUrl.isNotBlank() && it.sourceDate.isNotBlank() && it.collectionDate.isNotBlank() })

        val sources = repository.dataSources.first()
        assertTrue(sources.all { it.sourceUrl.isNotBlank() && it.collectionDate.isNotBlank() })

        // Verify server connection failure sets honest offline status
        val status = repository.updateAndTestServerConnection("http://10.0.2.2:8000")
        assertFalse(status.isLive)
        assertTrue(status.message.contains("offline", ignoreCase = true))

        // DecisionLab must still calculate and save locally when backend is offline
        val ward3 = issues.first { it.id == "issue-001" }
        val savedBundle = repository.runAndSaveDecisionLabSimulation(
            problem = ward3,
            budgetInr = 75_000,
            workforce = 12,
            implementationDays = 14,
            interventions = listOf(
                InterventionType.DRAIN_CLEANING,
                InterventionType.DRAIN_RECONSTRUCTION
            ),
            saveToReports = true
        )
        val savedScenarios = repository.decisionScenarios.first()
        assertTrue(savedScenarios.any { it.id == savedBundle.scenario.id })

        // Citizen submission and evidence verification must continue working offline
        val submitted = repository.submitCitizenIssue(
            panchayatId = "moulivakkam",
            wardNumber = 4,
            title = "Offline Citizen Road Report",
            description = "Waterlogging near school",
            category = IssueCategory.ROADS,
            lat = 13.021,
            lng = 80.145,
            peopleAffected = 150,
            contactOptional = null,
            isEmergency = false
        )
        val updatedIssues = repository.issuesForPanchayat("moulivakkam").first()
        assertTrue(updatedIssues.any { it.id == submitted.id })
    }

    @Test
    fun `repository treats HTTP 500 health check honestly as offline fallback`() = runBlocking {
        val repository = CivicNexusRepository(
            dao = database.dao(),
            settings = settings,
            api = buildFailingApi(httpErrorCode = 500),
            baseUrlInterceptor = DynamicBaseUrlInterceptor(SettingsDataStore.DEFAULT_SERVER_URL),
            appContext = context
        )

        val status = repository.updateAndTestServerConnection("http://10.0.2.2:8000")
        assertFalse(status.isLive)
        assertTrue(status.message.contains("local engine", ignoreCase = true))
    }
}
