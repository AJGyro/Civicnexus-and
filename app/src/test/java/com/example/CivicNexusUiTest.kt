package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.model.Issue
import com.example.data.model.IssueCategory
import com.example.data.model.IssueStatus
import com.example.data.model.RiskLevel
import com.example.domain.engine.DecisionLabSimulator
import com.example.ui.screens.DecisionLabScreen
import com.example.ui.theme.CivicNexusTheme
import com.example.ui.viewmodel.CivicNexusUiState
import com.example.ui.viewmodel.DecisionLabUiState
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

    @Test
    fun `decisionlab displays simulation recommendation and no action scenario`() {
        val ward3 = Issue(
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
    }

    @Test
    fun `map screen defaults to Offline GIS Mode when MAPS_API_KEY is unconfigured`() {
        composeRule.setContent {
            CivicNexusTheme {
                com.example.ui.screens.MapScreen(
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
