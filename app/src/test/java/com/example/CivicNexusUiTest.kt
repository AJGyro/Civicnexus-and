package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.*
import com.example.domain.engine.DecisionLabSimulator
import com.example.domain.engine.EvidenceAnalyzer
import com.example.ui.screens.DecisionLabScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.ResolversScreen
import com.example.ui.theme.CivicNexusTheme
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.DecisionLabUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CivicNexusUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleWard3Issue() = Issue(
        id = "issue-001",
        panchayatId = "moulivakkam",
        wardNumber = 3,
        title = "Blocked Stormwater Drainage – Ward 3 Main Road",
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

    @Test
    fun `decisionlab displays recommendation sensitivity analysis assumptions and no action scenario`() {
        val ward3 = sampleWard3Issue()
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
            decisionLab = simState.copy(simulationBundle = bundle)
        )

        composeRule.setContent {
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

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("decisionlab_screen")
            .performScrollToNode(hasTestTag("decisionlab_simulate_button"))
        composeRule.onNodeWithTag("decisionlab_simulate_button").assertExists()

        composeRule.onNodeWithTag("decisionlab_screen")
            .performScrollToNode(hasTestTag("decisionlab_recommendation_card"))
        composeRule.onNodeWithTag("decisionlab_recommendation_card").assertExists()

        composeRule.onNodeWithTag("decisionlab_screen")
            .performScrollToNode(hasTestTag("decisionlab_no_action_card"))
        composeRule.onNodeWithTag("decisionlab_no_action_card").assertExists()

        composeRule.onNodeWithTag("decisionlab_screen")
            .performScrollToNode(hasTestTag("decisionlab_sensitivity_card"))
        composeRule.onNodeWithTag("decisionlab_sensitivity_card").assertExists()

        composeRule.onNodeWithTag("decisionlab_screen")
            .performScrollToNode(hasTestTag("decisionlab_assumptions_card"))
        composeRule.onNodeWithTag("decisionlab_assumptions_card").assertExists()
    }

    @Test
    fun `resolvers screen filters unverified orgs before ranking and displays excluded section`() {
        val ward3 = sampleWard3Issue()
        val verified = Resolver(
            id = "res-01",
            name = "Moulivakkam Gram Panchayat Engineering Wing",
            type = ResolverType.PANCHAYAT.label,
            track = ResolverTrack.STATUTORY.name,
            categoriesCsv = "Drainage,Water",
            panchayatsCsv = "moulivakkam",
            pastSuccessRate = 0.88,
            responseSpeedScore = 0.84,
            capacityScore = 0.82,
            hasConsent = true,
            isVerifiedOrg = true,
            isPrototypeOrg = false
        )
        val unverified = Resolver(
            id = "res-07",
            name = "Unverified External Volunteer Network (Demo Filter)",
            type = ResolverType.NGO.label,
            track = ResolverTrack.SUPPORT.name,
            categoriesCsv = "Drainage",
            panchayatsCsv = "moulivakkam",
            pastSuccessRate = 0.99,
            responseSpeedScore = 0.99,
            capacityScore = 0.99,
            hasConsent = true,
            isVerifiedOrg = false,
            isPrototypeOrg = true
        )

        composeRule.setContent {
            CivicNexusTheme {
                ResolversScreen(
                    uiState = CivicNexusUiState(
                        issues = listOf(ward3),
                        resolvers = listOf(unverified, verified)
                    ),
                    onApproveResolver = { _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("resolvers_screen")
            .performScrollToNode(hasTestTag("resolvers_ineligible_section"))
        composeRule.onNodeWithTag("resolvers_ineligible_section").assertExists()
        composeRule.onNodeWithText("Unverified External Volunteer Network (Demo Filter)").assertExists()
    }

    @Test
    fun `evidence analyzer computes image-content dHash on Android drawables and catches duplicates`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val sameDrawableCheck = EvidenceAnalyzer.analyzeEvidence(
            issueId = "issue-001",
            beforeUri = "drawable://img_evidence_before",
            workUri = null,
            afterUri = "drawable://img_evidence_before",
            officialApproved = false,
            context = context
        )
        assertTrue(sameDrawableCheck.duplicateDetected)
        assertEquals(100, sameDrawableCheck.similarityPercent)

        val distinctDrawablesCheck = EvidenceAnalyzer.analyzeEvidence(
            issueId = "issue-001",
            beforeUri = "drawable://img_evidence_before",
            workUri = null,
            afterUri = "drawable://img_evidence_after",
            officialApproved = false,
            context = context
        )
        assertFalse(distinctDrawablesCheck.duplicateDetected)
        assertTrue(distinctDrawablesCheck.notes.contains("Hamming", ignoreCase = true))
        assertTrue(distinctDrawablesCheck.notes.contains("NEVER proves", ignoreCase = true))
    }

    @Test
    fun `map screen defaults to Offline GIS Mode when MAPS_API_KEY is unconfigured`() {
        composeRule.setContent {
            CivicNexusTheme {
                MapScreen(
                    uiState = CivicNexusUiState(),
                    onToggleLayer = {},
                    onSelectHotspot = {},
                    onOpenHotspotInDecisionLab = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gis_mode_label").assertTextEquals("Offline GIS Mode")
    }
}
