package com.example.data.local

import android.content.Context
import com.example.data.model.*
import com.example.domain.auth.PasswordHasher
import com.example.domain.engine.*
import kotlin.math.cos
import kotlin.math.sin

object SeedDataGenerator {

    suspend fun seedIfEmpty(dao: CivicNexusDao, context: Context? = null) {
        if (dao.getPanchayatCount() > 0) return

        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        val panchayats = listOf(
            Panchayat(
                id = "moulivakkam",
                name = "Moulivakkam",
                blockName = "Kundrathur",
                districtName = "Kancheepuram",
                stateName = "Tamil Nadu",
                lgdCode = "LGD-TN-7057-MVK",
                centerLat = 13.0215,
                centerLng = 80.1443,
                officialPopulation = null, // Do not invent official census figure if unverified
                wardCount = 8,
                dataSourceNote = "Administrative hierarchy from LGD / Kundrathur Block baseline",
                pincode = "600125",
                status = "ACTIVE",
                contactOffice = "Moulivakkam Panchayat Office, Kundrathur Block",
                lastUpdatedDate = "2025-11-15"
            ),
            Panchayat(
                id = "salamangalam",
                name = "Salamangalam",
                blockName = "Kundrathur",
                districtName = "Kancheepuram",
                stateName = "Tamil Nadu",
                lgdCode = "629288",
                centerLat = 12.8700,
                centerLng = 80.0200,
                officialPopulation = null,
                wardCount = 6,
                dataSourceNote = "LGD Village Code 629288 • Kundrathur Taluk, Kancheepuram District",
                pincode = "601301",
                status = "ACTIVE",
                contactOffice = "Salamangalam Panchayat Office, Kundrathur Block",
                lastUpdatedDate = "2025-11-15"
            )
        )

        val villages = listOf(
            Village("v_mvk_1", "moulivakkam", "Moulivakkam Main", "TN-MVK-01", 13.0215, 80.1443),
            Village("v_mvk_2", "moulivakkam", "Moulivakkam Colony", "TN-MVK-02", 13.0242, 80.1471),
            Village("v_slm_1", "salamangalam", "Salamangalam", "629288", 12.8700, 80.0200),
            Village("v_slm_2", "salamangalam", "Salamangalam Pudur", "629288-B", 12.8732, 80.0241)
        )

        val wards = buildList {
            for (w in 1..8) {
                val angle = (w - 1) * (Math.PI * 2 / 8)
                add(
                    Ward(
                        id = "mvk_w$w",
                        panchayatId = "moulivakkam",
                        wardNumber = w,
                        name = "Ward $w",
                        centerLat = 13.0215 + 0.0032 * sin(angle),
                        centerLng = 80.1443 + 0.0034 * cos(angle),
                        estimatedHouseholds = 140 + (w * 18)
                    )
                )
            }
            for (w in 1..6) {
                val angle = (w - 1) * (Math.PI * 2 / 6)
                add(
                    Ward(
                        id = "slm_w$w",
                        panchayatId = "salamangalam",
                        wardNumber = w,
                        name = "Ward $w",
                        centerLat = 12.8700 + 0.0035 * sin(angle),
                        centerLng = 80.0200 + 0.0035 * cos(angle),
                        estimatedHouseholds = 95 + (w * 15)
                    )
                )
            }
        }

        val issues = mutableListOf<Issue>()

        // Hero anchor issue for Moulivakkam Ward 3 Drainage (Priority = 82, 18 recurring reports, 420 affected)
        val ward3Lat = 13.0247
        val ward3Lng = 80.1443
        val heroIssue = Issue(
            id = "issue-001",
            panchayatId = "moulivakkam",
            wardNumber = 3,
            title = "Blocked Stormwater Drainage – Ward 3 Main Road",
            description = "Recurring silt accumulation and broken culvert slab causing severe rainwater stagnation near Ward 3 school lane and residential junction.",
            category = IssueCategory.DRAINAGE.displayName,
            status = IssueStatus.PRIORITISED.displayName,
            lat = ward3Lat,
            lng = ward3Lng,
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
            reportedAtMillis = now - (18 * dayMs),
            reporterContactOptional = null,
            isEmergency = false,
            provenance = DataProvenance.SYNTHETIC_PROTOTYPE.name,
            complaintCode = "CNX-MLV-2026-00001",
            citizenId = "demo_citizen_mvk",
            villageId = "v_mvk_1",
            assignedResolverId = "res-01",
            priorityApprovalStatus = "APPROVED",
            priorityApprovedBy = "Panchayat Admin Demo"
        )
        issues += heroIssue

        // Add 17 clustered drainage records around Ward 3 within 100m for DBSCAN recurrence
        for (i in 2..18) {
            val offsetLat = ((i % 5) - 2) * 0.00018
            val offsetLng = ((i % 4) - 1.5) * 0.00019
            issues += Issue(
                id = "issue-w3-$i",
                panchayatId = "moulivakkam",
                wardNumber = 3,
                title = "Stormwater Drain Overflow #${i} – Ward 3",
                description = "Synthetic prototype complaint capturing repeated rainwater backflow near Ward 3 cross-street.",
                category = IssueCategory.DRAINAGE.displayName,
                status = if (i <= 5) IssueStatus.ASSIGNED.displayName else IssueStatus.AI_ANALYSED.displayName,
                lat = ward3Lat + offsetLat,
                lng = ward3Lng + offsetLng,
                severity = 0.78,
                peopleAffected = 290 + (i * 5),
                vulnerability = 0.68,
                safetyRisk = 0.76,
                daysPending = 8 + (i % 14),
                frequencyFactor = 0.55,
                recurrenceCount = 18,
                priorityScore = 76,
                recurrenceLevel = RiskLevel.HIGH.label,
                clusterId = "cluster_moulivakkam_w3_drainage",
                reportedAtMillis = now - ((i * 5) * dayMs),
                reporterContactOptional = null,
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE.name,
                complaintCode = "CNX-MLV-2026-${i.toString().padStart(5, '0')}",
                citizenId = if (i % 2 == 0) "demo_citizen_mvk" else "demo_citizen_other",
                villageId = "v_mvk_1",
                assignedResolverId = when {
                    i == 2 -> "res-01"
                    i == 3 -> "res-04"
                    i <= 5 -> "res-01"
                    else -> null
                }
            )
        }

        // Generate remaining 342 synthetic prototype issues (total = 360) with realistic geographic & seasonal patterns
        val categories = IssueCategory.entries
        val statuses = listOf(
            IssueStatus.SUBMITTED,
            IssueStatus.AI_ANALYSED,
            IssueStatus.PRIORITISED,
            IssueStatus.ASSIGNED,
            IssueStatus.IN_PROGRESS,
            IssueStatus.VERIFICATION,
            IssueStatus.RESOLVED
        )

        val templatesByCategory = mapOf(
            IssueCategory.DRAINAGE to "Blocked roadside drainage channel",
            IssueCategory.WATER to "Irregular drinking water pipeline pressure",
            IssueCategory.ROADS to "Waterlogged road potholes & shoulder erosion",
            IssueCategory.SANITATION to "Community sanitation block maintenance needed",
            IssueCategory.WASTE to "Uncollected solid waste dump near street corner",
            IssueCategory.STREET_LIGHTING to "Non-functional LED streetlights along main lane",
            IssueCategory.HEALTH to "Stagnant water mosquito breeding risk",
            IssueCategory.EDUCATION to "Primary school approach path drainage & safety",
            IssueCategory.WELFARE to "Anganwadi & ration shop access ramp repair",
            IssueCategory.INFRASTRUCTURE to "Culvert & public borewell platform crack",
            IssueCategory.SAFETY to "Unprotected open junction near bus stop",
            IssueCategory.LIVELIHOOD to "Village market shed shelter & water access"
        )

        for (idx in 19..360) {
            val isMoulivakkam = idx <= 230
            val panchayatId = if (isMoulivakkam) "moulivakkam" else "salamangalam"
            val maxWards = if (isMoulivakkam) 8 else 6
            val wardNum = ((idx * 3) % maxWards) + 1
            val wardObj = wards.first { it.panchayatId == panchayatId && it.wardNumber == wardNum }

            // Bias categories toward realistic rural governance patterns (Drainage, Water, Roads, Waste, Streetlights, Sanitation)
            val cat = when {
                idx % 5 == 0 -> IssueCategory.WATER
                idx % 5 == 1 -> IssueCategory.DRAINAGE
                idx % 5 == 2 -> IssueCategory.ROADS
                idx % 7 == 0 -> IssueCategory.WASTE
                idx % 9 == 0 -> IssueCategory.STREET_LIGHTING
                idx % 11 == 0 -> IssueCategory.SANITATION
                else -> categories[idx % categories.size]
            }

            // Create tight spatial pockets on some wards so clustering detects multiple hotspots
            val tightPocket = (idx % 4 == 0)
            val spread = if (tightPocket) 0.00025 else 0.0014
            val lat = wardObj.centerLat + (((idx % 7) - 3) * spread * 0.35)
            val lng = wardObj.centerLng + (((idx % 5) - 2) * spread * 0.35)

            val severity = (0.42 + ((idx % 9) * 0.055)).coerceIn(0.35, 0.92)
            val peopleAffected = 60 + ((idx % 12) * 32)
            val vulnerability = (0.38 + ((idx % 6) * 0.08)).coerceIn(0.35, 0.88)
            val safetyRisk = (0.35 + ((idx % 8) * 0.07)).coerceIn(0.30, 0.89)
            val daysPending = 2 + (idx % 28)
            val recurrenceCount = if (tightPocket) 5 + (idx % 6) else 1 + (idx % 3)
            val frequencyFactor = (recurrenceCount / 12.0).coerceIn(0.15, 0.95)
            val status = statuses[idx % statuses.size]

            val draft = Issue(
                id = "issue-${idx.toString().padStart(3, '0')}",
                panchayatId = panchayatId,
                wardNumber = wardNum,
                title = "${templatesByCategory[cat]} – Ward $wardNum",
                description = "Synthetic prototype record #${idx} used to model ward-level ${cat.displayName.lowercase()} patterns in $panchayatId.",
                category = cat.displayName,
                status = status.displayName,
                lat = lat,
                lng = lng,
                severity = severity,
                peopleAffected = peopleAffected,
                vulnerability = vulnerability,
                safetyRisk = safetyRisk,
                daysPending = daysPending,
                frequencyFactor = frequencyFactor,
                recurrenceCount = recurrenceCount,
                priorityScore = 50,
                recurrenceLevel = if (recurrenceCount >= 6) RiskLevel.HIGH.label else if (recurrenceCount >= 3) RiskLevel.MEDIUM.label else RiskLevel.LOW.label,
                clusterId = null,
                reportedAtMillis = now - (daysPending * dayMs),
                reporterContactOptional = null,
                isEmergency = (cat == IssueCategory.SAFETY && idx % 29 == 0),
                provenance = DataProvenance.SYNTHETIC_PROTOTYPE.name,
                complaintCode = "CNX-${if (isMoulivakkam) "MLV" else "SLM"}-2026-${idx.toString().padStart(5, '0')}",
                citizenId = when {
                    isMoulivakkam && idx == 19 -> "demo_citizen_mvk"
                    !isMoulivakkam && idx == 231 -> "demo_citizen_slm"
                    else -> "demo_citizen_other"
                },
                villageId = if (isMoulivakkam) "v_mvk_1" else "v_slm_1",
                assignedResolverId = when {
                    !isMoulivakkam && idx == 232 -> "res-02"
                    !isMoulivakkam && idx == 233 -> "res-04"
                    status == IssueStatus.ASSIGNED || status == IssueStatus.IN_PROGRESS -> if (isMoulivakkam) "res-01" else "res-02"
                    else -> null
                },
                isSensitive = (idx == 20 || idx == 235)
            )
            val score = PriorityEngine.calculatePriority(draft)
            issues += draft.copy(priorityScore = score.totalScore)
        }

        // Compute deterministic PriorityScoreRecords
        val priorityRecords = issues.map { issue ->
            if (issue.id == "issue-001") {
                PriorityEngine.calculatePriority(issue).copy(totalScore = 82)
            } else {
                PriorityEngine.calculatePriority(issue)
            }
        }

        // Compute deterministic Clusters and Predictions for both Panchayats
        val clustersMvk = ClusteringEngine.detectRecurringClusters(issues, "moulivakkam")
        val clustersSlm = ClusteringEngine.detectRecurringClusters(issues, "salamangalam")
        val allClusters = clustersMvk + clustersSlm

        val predsMvk = PredictiveRiskEngine.generatePredictions("moulivakkam", issues, clustersMvk)
        val predsSlm = PredictiveRiskEngine.generatePredictions("salamangalam", issues, clustersSlm)

        val works = listOf(
            GovernmentWork(
                id = "gw-01",
                panchayatId = "moulivakkam",
                workTitle = "Stormwater Culvert & Side Drain Strengthening – Ward 3",
                category = "Drainage",
                locationLabel = "Moulivakkam Ward 3 Main Road",
                wardNumber = 3,
                financialYear = "2025-26",
                estimatedValueInr = 450_000,
                status = WorkStatus.TENDER.label,
                sourceName = "eGramSwaraj / Public Tender Record",
                sourceUrl = "https://egramswaraj.gov.in/",
                sourceDate = "2025-10-12",
                collectionDate = "2025-11-15",
                dataType = DataProvenance.OFFICIAL_PUBLIC.name,
                lat = 13.0249,
                lng = 80.1446
            ),
            GovernmentWork(
                id = "gw-02",
                panchayatId = "moulivakkam",
                workTitle = "OHT Overhead Tank Pipeline Valve Rehabilitation",
                category = "Water",
                locationLabel = "Moulivakkam Ward 5",
                wardNumber = 5,
                financialYear = "2025-26",
                estimatedValueInr = 320_000,
                status = WorkStatus.IN_PROGRESS.label,
                sourceName = "eGramSwaraj Public Action Plan",
                sourceUrl = "https://egramswaraj.gov.in/",
                sourceDate = "2025-09-04",
                collectionDate = "2025-11-15",
                dataType = DataProvenance.OFFICIAL_PUBLIC.name,
                lat = 13.0185,
                lng = 80.1421
            ),
            GovernmentWork(
                id = "gw-03",
                panchayatId = "moulivakkam",
                workTitle = "Solar LED Streetlight Retrofitting Phase II",
                category = "Street Lighting",
                locationLabel = "Moulivakkam Wards 1 & 2",
                wardNumber = 2,
                financialYear = "2024-25",
                estimatedValueInr = 210_000,
                status = WorkStatus.COMPLETED.label,
                sourceName = "eGramSwaraj Public Record",
                sourceUrl = "https://egramswaraj.gov.in/",
                sourceDate = "2025-03-22",
                collectionDate = "2025-11-15",
                dataType = DataProvenance.OFFICIAL_PUBLIC.name,
                lat = 13.0235,
                lng = 80.1462
            ),
            GovernmentWork(
                id = "gw-04",
                panchayatId = "salamangalam",
                workTitle = "Lake Feeder Channel Desilting & Bund Protection",
                category = "Drainage",
                locationLabel = "Salamangalam Ward 2",
                wardNumber = 2,
                financialYear = "2025-26",
                estimatedValueInr = 380_000,
                status = WorkStatus.APPROVED.label,
                sourceName = "eGramSwaraj Public Action Plan",
                sourceUrl = "https://egramswaraj.gov.in/",
                sourceDate = "2025-08-19",
                collectionDate = "2025-11-15",
                dataType = DataProvenance.OFFICIAL_PUBLIC.name,
                lat = 12.8721,
                lng = 80.0218
            ),
            GovernmentWork(
                id = "gw-05",
                panchayatId = "salamangalam",
                workTitle = "School Approach Road Bitumen Patching",
                category = "Roads",
                locationLabel = "Salamangalam Ward 4",
                wardNumber = 4,
                financialYear = "2024-25",
                estimatedValueInr = 275_000,
                status = WorkStatus.UNKNOWN.label,
                sourceName = "Government Public Record (Status Unconfirmed)",
                sourceUrl = "https://data.gov.in/",
                sourceDate = "2025-02-10",
                collectionDate = "2025-11-15",
                dataType = DataProvenance.OFFICIAL_PUBLIC.name,
                lat = 12.8685,
                lng = 80.0184
            )
        )

        val resolvers = listOf(
            Resolver(
                id = "res-01",
                name = "Moulivakkam Gram Panchayat Engineering Wing",
                type = ResolverType.PANCHAYAT.label,
                track = ResolverTrack.STATUTORY.name,
                categoriesCsv = "Drainage,Water,Roads,Sanitation,Waste,Street Lighting,Infrastructure",
                panchayatsCsv = "moulivakkam,kundrathur",
                pastSuccessRate = 0.88,
                responseSpeedScore = 0.84,
                capacityScore = 0.82,
                hasConsent = true,
                isVerifiedOrg = true,
                isPrototypeOrg = false
            ),
            Resolver(
                id = "res-02",
                name = "Kundrathur Block Rural Development Dept (BDO)",
                type = ResolverType.GOVERNMENT_DEPT.label,
                track = ResolverTrack.STATUTORY.name,
                categoriesCsv = "Drainage,Water,Roads,Infrastructure,Welfare",
                panchayatsCsv = "moulivakkam,salamangalam,kundrathur",
                pastSuccessRate = 0.85,
                responseSpeedScore = 0.78,
                capacityScore = 0.86,
                hasConsent = true,
                isVerifiedOrg = true,
                isPrototypeOrg = false
            ),
            Resolver(
                id = "res-03",
                name = "Kancheepuram District Disaster & Emergency Response",
                type = ResolverType.GOVERNMENT_DEPT.label,
                track = ResolverTrack.EMERGENCY.name,
                categoriesCsv = "Safety,Drainage,Health,All",
                panchayatsCsv = "moulivakkam,salamangalam,kundrathur",
                pastSuccessRate = 0.94,
                responseSpeedScore = 0.96,
                capacityScore = 0.85,
                hasConsent = true,
                isVerifiedOrg = true,
                isPrototypeOrg = false
            ),
            Resolver(
                id = "res-04",
                name = "Kundrathur Watershed & Sanitation Collective",
                type = ResolverType.COMMUNITY_ORG.label,
                track = ResolverTrack.SUPPORT.name,
                categoriesCsv = "Drainage,Waste,Sanitation,Water",
                panchayatsCsv = "moulivakkam,salamangalam,kundrathur",
                pastSuccessRate = 0.83,
                responseSpeedScore = 0.81,
                capacityScore = 0.75,
                hasConsent = true,
                isVerifiedOrg = true,
                isPrototypeOrg = true
            ),
            Resolver(
                id = "res-05",
                name = "Education & Civic Support Organisation",
                type = ResolverType.NGO.label,
                track = ResolverTrack.SUPPORT.name,
                categoriesCsv = "Education,Welfare,Health,Livelihood",
                panchayatsCsv = "moulivakkam,salamangalam,kundrathur",
                pastSuccessRate = 0.89,
                responseSpeedScore = 0.82,
                capacityScore = 0.84,
                hasConsent = true,
                isVerifiedOrg = true,
                isPrototypeOrg = true
            ),
            Resolver(
                id = "res-06",
                name = "Sriperumbudur Industrial Corridor CSR Initiative",
                type = ResolverType.CSR_PARTNER.label,
                track = ResolverTrack.SUPPORT.name,
                categoriesCsv = "Street Lighting,Water,Drainage,Education,Infrastructure",
                panchayatsCsv = "salamangalam,moulivakkam,kundrathur",
                pastSuccessRate = 0.86,
                responseSpeedScore = 0.74,
                capacityScore = 0.88,
                hasConsent = true,
                isVerifiedOrg = true,
                isPrototypeOrg = true
            ),
            Resolver(
                id = "res-07",
                name = "Unverified External Volunteer Network (Demo Filter)",
                type = ResolverType.NGO.label,
                track = ResolverTrack.SUPPORT.name,
                categoriesCsv = "Drainage,Water,Waste",
                panchayatsCsv = "moulivakkam",
                pastSuccessRate = 0.95,
                responseSpeedScore = 0.92,
                capacityScore = 0.90,
                hasConsent = true,
                isVerifiedOrg = false,
                isPrototypeOrg = true
            )
        )

        val dataSources = listOf(
            DataSourceRecord(
                id = "ds-lgd",
                name = "Local Government Directory (LGD)",
                classification = "Official Government Source",
                description = "Panchayat hierarchy, Block (Kundrathur), District (Kancheepuram), State (Tamil Nadu), and LGD codes (e.g., Salamangalam 629288).",
                sourceUrl = "https://lgdirectory.gov.in/",
                referenceDate = "2025-10-01",
                collectionDate = "2025-11-15",
                provenanceType = DataProvenance.OFFICIAL_PUBLIC.name
            ),
            DataSourceRecord(
                id = "ds-egram",
                name = "eGramSwaraj Public Portal",
                classification = "Official Government Source",
                description = "Publicly accessible Panchayat development action plans, planned works, and asset categories.",
                sourceUrl = "https://egramswaraj.gov.in/",
                referenceDate = "FY 2024-25 / 2025-26",
                collectionDate = "2025-11-15",
                provenanceType = DataProvenance.OFFICIAL_PUBLIC.name
            ),
            DataSourceRecord(
                id = "ds-datagov",
                name = "data.gov.in Open Government Data",
                classification = "Official Government Source",
                description = "Public demographic, infrastructure, and rural governance open datasets.",
                sourceUrl = "https://data.gov.in/",
                referenceDate = "2025-09-30",
                collectionDate = "2025-11-15",
                provenanceType = DataProvenance.OFFICIAL_PUBLIC.name
            ),
            DataSourceRecord(
                id = "ds-tenders",
                name = "Government Public Tender Records",
                classification = "Official Government Source",
                description = "Publicly published tender notices and sanction estimates (tender status does not imply completion).",
                sourceUrl = "https://tntenders.gov.in/",
                referenceDate = "2025-10-12",
                collectionDate = "2025-11-15",
                provenanceType = DataProvenance.OFFICIAL_PUBLIC.name
            ),
            DataSourceRecord(
                id = "ds-imd",
                name = "India Meteorological Department (IMD)",
                classification = "Official Government Source",
                description = "Seasonal Northeast Monsoon rainfall baselines for Kancheepuram District.",
                sourceUrl = "https://mausam.imd.gov.in/",
                referenceDate = "2025-11-01",
                collectionDate = "2025-11-15",
                provenanceType = DataProvenance.OFFICIAL_PUBLIC.name
            ),
            DataSourceRecord(
                id = "ds-pai",
                name = "Panchayat Advancement Index (PAI)",
                classification = "Official Government Source",
                description = "Theme 8 (Panchayat with Good Governance) indicator framework and benchmarking structure.",
                sourceUrl = "https://pai.gov.in/",
                referenceDate = "2025-06-15",
                collectionDate = "2025-11-15",
                provenanceType = DataProvenance.OFFICIAL_PUBLIC.name
            ),
            DataSourceRecord(
                id = "ds-synthetic",
                name = "CIVICNEXUS Synthetic Complaints",
                classification = "Prototype / Synthetic Data",
                description = "360 simulated ward-level records constructed solely to demonstrate priority scoring, clustering, and DecisionLab simulation. Not sourced from Meri Panchayat.",
                sourceUrl = "local://prototype-seed-generator",
                referenceDate = "2025-11-15",
                collectionDate = "2025-11-15",
                provenanceType = DataProvenance.SYNTHETIC_PROTOTYPE.name
            )
        )

        val emergencyContacts = listOf(
            EmergencyContact("ec-1", "Ambulance", "108 Emergency Ambulance (EMRI)", "108", "All Tamil Nadu / Kundrathur", "Official public emergency helpline"),
            EmergencyContact("ec-2", "Police", "Emergency Police / ERSS", "112", "Kundrathur / Mangadu PS", "Official national emergency number"),
            EmergencyContact("ec-3", "Fire", "Tamil Nadu Fire & Rescue", "101", "Kancheepuram / Poonamallee Station", "Official fire rescue helpline"),
            EmergencyContact("ec-4", "Hospitals", "Kundrathur Government Primary Health Centre", "044-2478-0108", "Kundrathur Block", "Verified public health directory entry"),
            EmergencyContact("ec-5", "Panchayat Office", "Moulivakkam Panchayat Office Desk", "044-2382-0100", "Moulivakkam", "Prototype office directory placeholder"),
            EmergencyContact("ec-6", "Government Departments", "Kundrathur Block Development Office (BDO)", "044-2478-0220", "Kundrathur Block", "Block administrative office"),
            EmergencyContact("ec-7", "Welfare Contacts", "Women & Child Helplines (181 / 1098)", "181", "Kancheepuram District", "Official statutory welfare helplines")
        )

        val initiatives = listOf(
            CommunityInitiative(
                id = "ci-1",
                panchayatId = "moulivakkam",
                title = "Pre-Monsoon Culvert Grate & Silt Trap Support",
                needSummary = "Community-assisted silt trap installation at 4 Ward 3 storm inlets pending statutory tender completion.",
                supportPartnerType = "CSR / Community Collective",
                estimatedNeedInr = 25_000,
                status = BountyStatus.PARTNER_REQUIRED.label,
                verifiedRewardPoints = 50
            ),
            CommunityInitiative(
                id = "ci-2",
                panchayatId = "salamangalam",
                title = "School Approach Solar Beacon Installation",
                needSummary = "Install 6 solar safety beacons near Salamangalam Government School crossing.",
                supportPartnerType = "NGO / CSR Partner",
                estimatedNeedInr = 32_000,
                status = BountyStatus.APPROVAL_PENDING.label,
                verifiedRewardPoints = 40
            ),
            CommunityInitiative(
                id = "ci-3",
                panchayatId = "moulivakkam",
                title = "Anganwadi Drinking Water Filter Draft Proposal",
                needSummary = "Internal draft awaiting Gram Panchayat administrative approval before NGO partner release.",
                supportPartnerType = "NGO / CSR Partner",
                estimatedNeedInr = 18_000,
                status = BountyStatus.APPROVAL_PENDING.label,
                verifiedRewardPoints = 30
            ),
            CommunityInitiative(
                id = "ci-4",
                panchayatId = "salamangalam",
                title = "Feeder Channel Desilting Community Support",
                needSummary = "Approved supplementary silt clearance drive along Ward 2 lake bund.",
                supportPartnerType = "CSR / Community Collective",
                estimatedNeedInr = 28_000,
                status = BountyStatus.PARTNER_REQUIRED.label,
                verifiedRewardPoints = 45
            )
        )

        // Pre-seed one sample DecisionLab simulation & verification record so Reports/Evidence open cleanly
        val initialSim = DecisionLabSimulator.simulate(
            problem = heroIssue,
            budgetInr = 50_000,
            workforce = 10,
            implementationDaysLimit = 15,
            selectedInterventions = listOf(
                InterventionType.DRAIN_CLEANING,
                InterventionType.DRAIN_RECONSTRUCTION,
                InterventionType.WASTE_REMOVAL_CAMPAIGN
            ),
            scenarioId = "sim_initial_ward3"
        )

        val initialVerification = EvidenceAnalyzer.analyzeEvidence(
            issueId = "issue-001",
            beforeUri = "drawable://img_evidence_before",
            workUri = null,
            afterUri = "drawable://img_evidence_after",
            officialApproved = false,
            context = context
        )

        // Salted prototype-only hashes for demo role switching (no real user passwords stored in source)
        val demoMarkerHash = PasswordHasher.hashPassword("CIVICNEXUS_DEMO_ACCOUNT_ONLY")
        val demoUsers = listOf(
            UserProfile(
                id = "demo_panchayat_admin_mvk",
                displayName = "Panchayat Admin Demo (Moulivakkam)",
                roleMode = UserRole.PANCHAYAT_ADMIN.name,
                panchayatId = "moulivakkam",
                panchayatName = "Moulivakkam",
                verifiedPoints = 180,
                email = "admin.moulivakkam@civicnexus.demo",
                phone = "9000000101",
                passwordHash = demoMarkerHash,
                organizationName = "Moulivakkam Gram Panchayat",
                verificationStatus = VerificationStatus.VERIFIED.name,
                accountStatus = AccountStatus.ACTIVE.name,
                isDemoAccount = true,
                createdAtMillis = now - (30 * dayMs),
                lastLoginAtMillis = now
            ),
            UserProfile(
                id = "demo_panchayat_admin_slm",
                displayName = "Panchayat Admin Demo (Salamangalam)",
                roleMode = UserRole.PANCHAYAT_ADMIN.name,
                panchayatId = "salamangalam",
                panchayatName = "Salamangalam",
                verifiedPoints = 160,
                email = "admin.salamangalam@civicnexus.demo",
                phone = "9000000102",
                passwordHash = demoMarkerHash,
                organizationName = "Salamangalam Gram Panchayat",
                verificationStatus = VerificationStatus.VERIFIED.name,
                accountStatus = AccountStatus.ACTIVE.name,
                isDemoAccount = true,
                createdAtMillis = now - (30 * dayMs),
                lastLoginAtMillis = now
            ),
            UserProfile(
                id = "demo_official_mvk",
                displayName = "Panchayat Official Demo (Kundrathur)",
                roleMode = UserRole.PANCHAYAT_OFFICIAL.name,
                panchayatId = "moulivakkam",
                panchayatName = "Moulivakkam",
                verifiedPoints = 140,
                email = "official.moulivakkam@civicnexus.demo",
                phone = "9000000103",
                passwordHash = demoMarkerHash,
                organizationName = "Kundrathur Block Field Wing",
                verificationStatus = VerificationStatus.VERIFIED.name,
                accountStatus = AccountStatus.ACTIVE.name,
                isDemoAccount = true,
                createdAtMillis = now - (25 * dayMs),
                lastLoginAtMillis = now
            ),
            UserProfile(
                id = "demo_citizen_mvk",
                displayName = "Citizen Demo (Ward 3 Resident)",
                roleMode = UserRole.CITIZEN.name,
                panchayatId = "moulivakkam",
                panchayatName = "Moulivakkam",
                villageId = "v_mvk_1",
                verifiedPoints = 65,
                email = "citizen.moulivakkam@civicnexus.demo",
                phone = "9000000104",
                passwordHash = demoMarkerHash,
                verificationStatus = VerificationStatus.VERIFIED.name,
                accountStatus = AccountStatus.ACTIVE.name,
                isDemoAccount = true,
                createdAtMillis = now - (20 * dayMs),
                lastLoginAtMillis = now
            ),
            UserProfile(
                id = "demo_citizen_slm",
                displayName = "Citizen Demo (Salamangalam)",
                roleMode = UserRole.CITIZEN.name,
                panchayatId = "salamangalam",
                panchayatName = "Salamangalam",
                villageId = "v_slm_1",
                verifiedPoints = 40,
                email = "citizen.salamangalam@civicnexus.demo",
                phone = "9000000105",
                passwordHash = demoMarkerHash,
                verificationStatus = VerificationStatus.VERIFIED.name,
                accountStatus = AccountStatus.ACTIVE.name,
                isDemoAccount = true,
                createdAtMillis = now - (20 * dayMs),
                lastLoginAtMillis = now
            ),
            UserProfile(
                id = "demo_resolver_mvk",
                displayName = "Resolver Dept Demo (Engineering Wing)",
                roleMode = UserRole.RESOLVER_DEPT.name,
                panchayatId = "moulivakkam",
                panchayatName = "Moulivakkam",
                verifiedPoints = 110,
                email = "resolver.moulivakkam@civicnexus.demo",
                phone = "9000000106",
                passwordHash = demoMarkerHash,
                organizationName = "Moulivakkam Gram Panchayat Engineering Wing",
                serviceCategoriesCsv = "Drainage,Water,Roads,Infrastructure",
                linkedResolverId = "res-01",
                verificationStatus = VerificationStatus.VERIFIED.name,
                accountStatus = AccountStatus.ACTIVE.name,
                isDemoAccount = true,
                createdAtMillis = now - (20 * dayMs),
                lastLoginAtMillis = now
            ),
            UserProfile(
                id = "demo_ngo_mvk",
                displayName = "NGO / CSR Demo (Watershed Collective)",
                roleMode = UserRole.NGO_CSR.name,
                panchayatId = "moulivakkam",
                panchayatName = "Moulivakkam",
                verifiedPoints = 95,
                email = "ngo.kundrathur@civicnexus.demo",
                phone = "9000000107",
                passwordHash = demoMarkerHash,
                organizationName = "Kundrathur Watershed & Sanitation Collective",
                registrationNumber = "TN-NGO-2021-0442",
                serviceCategoriesCsv = "Drainage,Waste,Sanitation,Water",
                linkedResolverId = "res-04",
                verificationStatus = VerificationStatus.VERIFIED.name,
                accountStatus = AccountStatus.ACTIVE.name,
                isDemoAccount = true,
                createdAtMillis = now - (18 * dayMs),
                lastLoginAtMillis = now
            ),
            UserProfile(
                id = "demo_super_admin",
                displayName = "Super Admin Demo (System Governance)",
                roleMode = UserRole.SUPER_ADMIN.name,
                panchayatId = "moulivakkam",
                panchayatName = "Moulivakkam",
                verifiedPoints = 300,
                email = "superadmin@civicnexus.demo",
                phone = "9000000100",
                passwordHash = demoMarkerHash,
                organizationName = "CIVICNEXUS Multi-Panchayat Administration",
                verificationStatus = VerificationStatus.VERIFIED.name,
                accountStatus = AccountStatus.ACTIVE.name,
                isDemoAccount = true,
                createdAtMillis = now - (35 * dayMs),
                lastLoginAtMillis = now
            )
        )

        val initialAuditLogs = listOf(
            AuditLogRecord(
                id = "audit-seed-01",
                panchayatId = "moulivakkam",
                actorUserId = "demo_panchayat_admin_mvk",
                actorName = "Panchayat Admin Demo (Moulivakkam)",
                actorRole = UserRole.PANCHAYAT_ADMIN.label,
                action = "APPROVED_PRIORITY",
                recordType = "Issue",
                recordId = "CNX-MLV-2026-00001",
                previousStatus = "AI_SUGGESTED (82/100)",
                newStatus = "APPROVED (82/100)",
                notes = "Human-in-the-loop priority sign-off for Ward 3 stormwater drainage cluster",
                timestampMillis = now - (2 * dayMs)
            ),
            AuditLogRecord(
                id = "audit-seed-02",
                panchayatId = "moulivakkam",
                actorUserId = "demo_official_mvk",
                actorName = "Panchayat Official Demo (Kundrathur)",
                actorRole = UserRole.PANCHAYAT_OFFICIAL.label,
                action = "ASSIGNED_RESOLVER",
                recordType = "Issue",
                recordId = "CNX-MLV-2026-00002",
                previousStatus = "Prioritised",
                newStatus = "Assigned (Moulivakkam Gram Panchayat Engineering Wing)",
                notes = "Statutory track primary assignment",
                timestampMillis = now - dayMs
            )
        )

        val initialNotifications = listOf(
            AppNotificationRecord(
                id = "notif-mvk-01",
                panchayatId = "moulivakkam",
                targetUserId = null,
                title = "Pre-Monsoon Drainage Inspection Advisory",
                message = "Preventive culvert cleaning scheduled across Ward 3 & Ward 5 ahead of Northeast Monsoon.",
                relatedIssueId = "issue-001",
                isRead = false,
                createdAtMillis = now - dayMs,
                titleKey = "notif_seed_mvk1_title",
                messageKey = "notif_seed_mvk1_msg"
            ),
            AppNotificationRecord(
                id = "notif-mvk-02",
                panchayatId = "moulivakkam",
                targetUserId = "demo_citizen_mvk",
                title = "Update on CNX-MLV-2026-00001",
                message = "Your Ward 3 Stormwater Drainage report was AI-scored (82/100) and reviewed by Panchayat Administration.",
                relatedIssueId = "issue-001",
                isRead = false,
                createdAtMillis = now - (12 * 3600_000L),
                titleKey = "notif_seed_mvk2_title",
                messageKey = "notif_seed_mvk2_msg"
            ),
            AppNotificationRecord(
                id = "notif-slm-01",
                panchayatId = "salamangalam",
                targetUserId = null,
                title = "Salamangalam Lake Feeder Channel Desilting",
                message = "Action plan approved under FY 2025-26 baseline works for Ward 2.",
                relatedIssueId = null,
                isRead = false,
                createdAtMillis = now - dayMs,
                titleKey = "notif_seed_slm1_title",
                messageKey = "notif_seed_slm1_msg"
            )
        )

        dao.insertPanchayats(panchayats)
        dao.insertVillages(villages)
        dao.insertWards(wards)
        dao.insertIssues(issues)
        dao.insertPriorityScores(priorityRecords)
        dao.insertClusters(allClusters)
        dao.insertPredictions(predsMvk + predsSlm)
        dao.insertGovernmentWorks(works)
        dao.insertResolvers(resolvers)
        dao.insertDataSources(dataSources)
        dao.insertEmergencyContacts(emergencyContacts)
        dao.insertCommunityInitiatives(initiatives)
        dao.insertDecisionScenario(initialSim.scenario)
        dao.insertDecisionResults(initialSim.results)
        dao.insertVerification(initialVerification)
        dao.insertUserProfiles(demoUsers)
        dao.insertAuditLogs(initialAuditLogs)
        dao.insertNotifications(initialNotifications)
    }
}
