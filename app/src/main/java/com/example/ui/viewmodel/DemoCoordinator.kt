package com.example.ui.viewmodel

data class DemoStep(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val targetRoute: String,
    val actionHint: String
)

object DemoScript {
    val steps: List<DemoStep> = listOf(
        DemoStep(
            1,
            "Step 1/14: Ward 3 Drainage Problem",
            "Inspecting Moulivakkam Ward 3 blocked stormwater drainage (420 residents affected, Synthetic Prototype Data).",
            Routes.PROBLEMS,
            "All Issues • Ward 3"
        ),
        DemoStep(
            2,
            "Step 2/14: AI Classification",
            "CIVICNEXUS classifies the report as Drainage infrastructure with elevated safety and monsoon vulnerability.",
            Routes.PROBLEMS,
            "AI Priority Breakdown"
        ),
        DemoStep(
            3,
            "Step 3/14: Priority Score 82/100",
            "7-factor weighted formula assigns Priority 82/100 (Severity 90%, Safety 90%, Recurrence 100%, Pending 60%).",
            Routes.PROBLEMS,
            "Priority Queue"
        ),
        DemoStep(
            4,
            "Step 4/14: Recurring Problem Detected",
            "DBSCAN spatial clustering detects 18 related drainage reports within 100m over a 4-month window (HIGH recurrence).",
            Routes.PROBLEMS,
            "Recurring Tab"
        ),
        DemoStep(
            5,
            "Step 5/14: GIS Hotspot Mapped",
            "Ward 3 drainage cluster appears as a HIGH-risk geospatial hotspot on the interactive GIS map.",
            Routes.MAP,
            "Hotspot Sheet"
        ),
        DemoStep(
            6,
            "Step 6/14: Predictive Risk = HIGH",
            "Moving average + Northeast Monsoon rainfall correlation forecasts HIGH 30-day risk.",
            Routes.PREDICTIONS,
            "Predictive Engine"
        ),
        DemoStep(
            7,
            "Step 7/14: Open DecisionLab",
            "Launching CIVICNEXUS DecisionLab for Drainage – Ward 3 with ₹50,000 budget, 10 workers, and 15-day window.",
            Routes.DECISIONLAB,
            "Configure Scenario"
        ),
        DemoStep(
            8,
            "Step 8/14: Compare Interventions",
            "Simulating Desilting vs. Drain Reconstruction vs. Waste Removal Campaign deterministically.",
            Routes.DECISIONLAB,
            "Simulation Table"
        ),
        DemoStep(
            9,
            "Step 9/14: Impact per ₹1,000",
            "Comparing short-term cost efficiency (Desilting) vs. durable long-term risk reduction (Reconstruction).",
            Routes.DECISIONLAB,
            "Impact / ₹1,000 Chart"
        ),
        DemoStep(
            10,
            "Step 10/14: No Action Escalation",
            "Modelled Scenario shows doing nothing escalates Ward 3 risk from 82 → 91 and recurrence 18 → 23.",
            Routes.DECISIONLAB,
            "No Action Baseline"
        ),
        DemoStep(
            11,
            "Step 11/14: Recommended Intervention",
            "DecisionLab recommends Drain Reconstruction (91/100) with transparent Why / Data Used / Limitations.",
            Routes.DECISIONLAB,
            "Recommendation"
        ),
        DemoStep(
            12,
            "Step 12/14: Resolver Matching",
            "Statutory Track ranks Moulivakkam Panchayat Engineering Wing & Kundrathur BDO; human official approves.",
            Routes.RESOLVERS,
            "Statutory + Support"
        ),
        DemoStep(
            13,
            "Step 13/14: Evidence Verification",
            "Before/After photo comparison generates AI-assisted evidence confidence for official verification.",
            Routes.EVIDENCE,
            "Before / After Check"
        ),
        DemoStep(
            14,
            "Step 14/14: Updated Priority Report",
            "Saved DecisionLab report and verified resolution update the Village Priority Report.",
            Routes.REPORTS,
            "Final Report"
        )
    )
}
