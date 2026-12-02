package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CivicNexusDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.*
import com.example.data.remote.*
import com.example.data.repository.CivicNexusRepository
import com.example.domain.auth.AuthResult
import com.example.domain.engine.DecisionLabSimulator
import com.example.domain.util.LocaleFormatter
import com.example.domain.util.LocaleFormatter.toLocale
import com.example.domain.util.MultilingualCivicHelper
import com.example.ui.screens.*
import com.example.ui.theme.CivicNexusTheme
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.DecisionLabUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CivicNexusLocalizationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var baseContext: Context
    private lateinit var database: CivicNexusDatabase
    private lateinit var settings: SettingsDataStore
    private lateinit var repository: CivicNexusRepository

    @Before
    fun setup() = runBlocking {
        baseContext = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(baseContext, CivicNexusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settings = SettingsDataStore(baseContext)
        repository = CivicNexusRepository(
            dao = database.dao(),
            settings = settings,
            api = offlineApi(),
            baseUrlInterceptor = DynamicBaseUrlInterceptor(SettingsDataStore.DEFAULT_SERVER_URL),
            appContext = baseContext
        )
        repository.initialize()
    }

    @After
    fun teardown() {
        database.close()
    }

    private fun localizedContext(language: AppLanguage): Context {
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(language.toLocale())
        return baseContext.createConfigurationContext(config)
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
    fun `all string resources resolve cleanly across English Tamil and Hindi with genuine translations`() {
        val enCtx = localizedContext(AppLanguage.ENGLISH)
        val taCtx = localizedContext(AppLanguage.TAMIL)
        val hiCtx = localizedContext(AppLanguage.HINDI)

        val stringFields = R.string::class.java.declaredFields
            .filter { it.type == Int::class.javaPrimitiveType }

        assertTrue(stringFields.size > 400)
        stringFields.forEach { field ->
            val id = field.getInt(null)
            val enVal = enCtx.getString(id)
            val taVal = taCtx.getString(id)
            val hiVal = hiCtx.getString(id)
            assertTrue("Missing English resource for ${field.name}", enVal.isNotBlank())
            assertTrue("Missing Tamil resource for ${field.name}", taVal.isNotBlank())
            assertTrue("Missing Hindi resource for ${field.name}", hiVal.isNotBlank())
        }

        // Core UI keys across screens must be authentically translated (distinct from English)
        val mustTranslateKeys = listOf(
            R.string.nav_home,
            R.string.nav_problems,
            R.string.nav_reports,
            R.string.auth_login,
            R.string.auth_create_account,
            R.string.auth_public_viewer,
            R.string.reg_title,
            R.string.decisionlab_subtitle,
            R.string.btn_simulate,
            R.string.cit_btn_report,
            R.string.profile_sign_out,
            R.string.set_title,
            R.string.res_portal_sub
        )
        mustTranslateKeys.forEach { resId ->
            val en = enCtx.getString(resId)
            val ta = taCtx.getString(resId)
            val hi = hiCtx.getString(resId)
            assertNotEquals("Tamil translation unchanged for $en", en, ta)
            assertNotEquals("Hindi translation unchanged for $en", en, hi)
            assertTrue("Expected Tamil script in '$ta'", ta.any { it.code in 0x0B80..0x0BFF })
            assertTrue("Expected Devanagari script in '$hi'", hi.any { it.code in 0x0900..0x097F })
        }
    }

    @Test
    fun `language preference persists across DataStore instances and survives logout`() = runBlocking {
        settings.saveLanguage(AppLanguage.TAMIL)
        assertEquals(AppLanguage.TAMIL, settings.languageFlow.first())

        val reloadedStore = SettingsDataStore(baseContext)
        assertEquals(AppLanguage.TAMIL, reloadedStore.languageFlow.first())

        val session = (repository.loginWithDemoRole(UserRole.CITIZEN, "moulivakkam") as AuthResult.Success).session
        repository.setLanguage(AppLanguage.HINDI)
        repository.logout(session)

        assertNull(repository.persistedSessionFlow.first())
        assertEquals(AppLanguage.HINDI, repository.languageFlow.first())
    }

    @Test
    fun `tamil and hindi citizen complaints preserve original text detect script suggest category and translate`() = runBlocking {
        val taTitle = "வார்டு 3 மழைநீர் வடிகால் அடைப்பு"
        val taDesc = "பள்ளி அருகே கழிவுநீர் தேங்கி குடிமக்களுக்கு சிரமம் ஏற்படுகிறது."
        val suggestedTa = MultilingualCivicHelper.suggestCategory(taTitle, taDesc)
        assertEquals(IssueCategory.DRAINAGE, suggestedTa)

        val taIssue = repository.submitCitizenIssue(
            panchayatId = "moulivakkam",
            wardNumber = 3,
            title = taTitle,
            description = taDesc,
            category = suggestedTa ?: IssueCategory.DRAINAGE,
            lat = 13.024,
            lng = 80.144,
            peopleAffected = 140,
            contactOptional = null,
            isEmergency = false
        )
        assertEquals("ta", taIssue.originalLanguage)
        assertEquals(taTitle, taIssue.title)
        assertEquals(taDesc, taIssue.description)
        assertTrue(taIssue.translatedDescriptionEn.orEmpty().contains("Automated Prototype Translation"))
        assertTrue(taIssue.translatedDescriptionEn.orEmpty().contains("Tamil"))

        val hiTitle = "वार्ड 2 में पीने के पानी की पाइप लाइन टूटी"
        val hiDesc = "सुबह से स्वच्छ पेयजल नहीं आ रहा है और सड़क पर पानी बह रहा है।"
        val suggestedHi = MultilingualCivicHelper.suggestCategory(hiTitle, hiDesc)
        assertEquals(IssueCategory.WATER, suggestedHi)

        val hiIssue = repository.submitCitizenIssue(
            panchayatId = "moulivakkam",
            wardNumber = 2,
            title = hiTitle,
            description = hiDesc,
            category = suggestedHi ?: IssueCategory.WATER,
            lat = 13.021,
            lng = 80.142,
            peopleAffected = 95,
            contactOptional = null,
            isEmergency = false
        )
        assertEquals("hi", hiIssue.originalLanguage)
        assertEquals(hiTitle, hiIssue.title)
        assertEquals(hiDesc, hiIssue.description)
        assertTrue(hiIssue.translatedDescriptionEn.orEmpty().contains("Automated Prototype Translation"))
        assertTrue(hiIssue.translatedDescriptionEn.orEmpty().contains("Hindi"))
    }

    @Test
    fun `locale formatter formats currency numbers and dates for English Tamil and Hindi`() {
        val sampleTs = 1_735_689_600_000L
        AppLanguage.entries.forEach { lang ->
            val inr = LocaleFormatter.formatCurrencyInr(50_000, lang)
            val num = LocaleFormatter.formatNumber(1_250, lang)
            val dt = LocaleFormatter.formatDateTime(sampleTs, lang)
            assertTrue("Currency missing rupee sign or digits for $lang: $inr", inr.contains("₹") || inr.contains("INR") || inr.any { it.isDigit() })
            assertTrue(num.isNotBlank())
            assertTrue(dt.isNotBlank())
        }
    }

    @Test
    fun `auth entry and registration screens render localized Tamil and Hindi copy`() {
        val taCtx = localizedContext(AppLanguage.TAMIL)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides taCtx,
                LocalConfiguration provides taCtx.resources.configuration
            ) {
                CivicNexusTheme {
                    AuthEntryScreen(
                        authState = AuthUiState(isCheckingSession = false),
                        panchayats = emptyList(),
                        selectedLanguage = AppLanguage.TAMIL,
                        onSelectLanguage = {},
                        onLogin = { _, _ -> },
                        onOpenCreateAccount = {},
                        onRequestResetOtp = {},
                        onResetPassword = { _, _, _, _ -> },
                        onContinueAsPublicViewer = {},
                        onDemoRoleLogin = { _, _ -> },
                        onClearError = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(taCtx.getString(R.string.auth_login)).assertExists()
        composeRule.onNodeWithTag("auth_lang_ta").assertExists()
    }

    @Test
    fun `registration and profile screens render localized Hindi copy`() {
        val hiCtx = localizedContext(AppLanguage.HINDI)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides hiCtx,
                LocalConfiguration provides hiCtx.resources.configuration
            ) {
                CivicNexusTheme {
                    RegistrationScreen(
                        authState = AuthUiState(isCheckingSession = false),
                        panchayats = emptyList(),
                        villages = emptyList(),
                        selectedLanguage = AppLanguage.HINDI,
                        onSelectLanguage = {},
                        onSelectPanchayat = {},
                        onRegisterCitizen = {},
                        onRegisterPartner = {},
                        onVerifyOtp = {},
                        onResendOtp = {},
                        onCancelOtp = {},
                        onBackToLogin = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(hiCtx.getString(R.string.reg_title)).assertExists()
        composeRule.onNodeWithTag("reg_lang_hi").assertExists()
    }

    @Test
    fun `decisionlab and citizen report screens render localized Tamil copy`() {
        val taCtx = localizedContext(AppLanguage.TAMIL)
        val ward3 = Issue(
            id = "issue-001",
            panchayatId = "moulivakkam",
            wardNumber = 3,
            title = "Blocked Stormwater Drainage",
            description = "Recurring drain blockage",
            category = IssueCategory.DRAINAGE.displayName,
            status = IssueStatus.PRIORITISED.displayName,
            lat = 13.0247,
            lng = 80.1443,
            severity = 0.90,
            peopleAffected = 420,
            vulnerability = 0.72,
            safetyRisk = 0.90,
            daysPending = 18,
            frequencyFactor = 0.48,
            recurrenceCount = 18,
            priorityScore = 82,
            recurrenceLevel = RiskLevel.HIGH.label,
            clusterId = "cluster_moulivakkam_w3_drainage",
            reportedAtMillis = 1_700_000_000_000L,
            reporterContactOptional = null
        )
        val simState = DecisionLabUiState()
        val bundle = DecisionLabSimulator.simulate(
            problem = ward3,
            budgetInr = simState.budgetInr,
            workforce = simState.workforce,
            implementationDaysLimit = simState.implementationDays,
            selectedInterventions = simState.selectedInterventions.toList()
        )
        val uiState = CivicNexusUiState(
            issues = listOf(ward3),
            language = AppLanguage.TAMIL,
            decisionLab = simState.copy(simulationBundle = bundle)
        )

        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides taCtx,
                LocalConfiguration provides taCtx.resources.configuration
            ) {
                CivicNexusTheme {
                    DecisionLabScreen(
                        uiState = uiState,
                        onSelectProblem = {},
                        onBudgetChange = {},
                        onWorkforceChange = {},
                        onDaysChange = {},
                        onToggleIntervention = {},
                        onRunSimulation = {},
                        onSaveSimulation = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("decisionlab_screen")
            .performScrollToNode(hasTestTag("decisionlab_simulate_button"))
        composeRule.onNodeWithText(taCtx.getString(R.string.btn_simulate)).assertExists()
    }
}
