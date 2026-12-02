package com.example.domain.util

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
import com.example.data.model.*
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

object LocaleFormatter {

    fun AppLanguage.toLocale(): Locale = when (this) {
        AppLanguage.ENGLISH -> Locale.forLanguageTag("en-IN")
        AppLanguage.TAMIL -> Locale.forLanguageTag("ta-IN")
        AppLanguage.HINDI -> Locale.forLanguageTag("hi-IN")
    }

    fun formatCurrencyInr(amount: Number, language: AppLanguage): String {
        val locale = language.toLocale()
        val nf = NumberFormat.getCurrencyInstance(locale)
        val raw = nf.format(amount)
        return raw.replace(".00", "")
    }

    fun formatNumber(value: Number, language: AppLanguage): String {
        return NumberFormat.getNumberInstance(language.toLocale()).format(value)
    }

    fun formatDecimal(value: Double, decimals: Int = 2, language: AppLanguage): String {
        val nf = NumberFormat.getNumberInstance(language.toLocale()).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return nf.format(value)
    }

    fun formatDateTime(millis: Long, language: AppLanguage): String {
        val df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, language.toLocale())
        return df.format(Date(millis))
    }

    fun formatShortDateTime(millis: Long, language: AppLanguage): String {
        val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, language.toLocale())
        return df.format(Date(millis))
    }

    @StringRes
    fun UserRole.labelRes(): Int = when (this) {
        UserRole.CITIZEN -> R.string.role_citizen
        UserRole.PANCHAYAT_ADMIN -> R.string.role_panchayat_admin
        UserRole.PANCHAYAT_OFFICIAL -> R.string.role_panchayat_official
        UserRole.RESOLVER_DEPT -> R.string.role_resolver_dept
        UserRole.NGO_CSR -> R.string.role_ngo_csr
        UserRole.PUBLIC_VIEWER -> R.string.role_public_viewer
        UserRole.SUPER_ADMIN -> R.string.role_super_admin
    }

    @StringRes
    fun AppRoleMode.labelRes(): Int = when (this) {
        AppRoleMode.PANCHAYAT -> R.string.mode_panchayat
        AppRoleMode.CITIZEN -> R.string.mode_citizen
        AppRoleMode.PUBLIC_TRANSPARENCY -> R.string.mode_transparency
    }

    @StringRes
    fun VerificationStatus.labelRes(): Int = when (this) {
        VerificationStatus.PENDING -> R.string.verification_pending
        VerificationStatus.VERIFIED -> R.string.verification_verified
        VerificationStatus.SUSPENDED -> R.string.verification_suspended
    }

    @StringRes
    fun AccountStatus.labelRes(): Int = when (this) {
        AccountStatus.ACTIVE -> R.string.account_active
        AccountStatus.PENDING_VERIFICATION -> R.string.account_pending
        AccountStatus.DEACTIVATED -> R.string.account_deactivated
    }

    @StringRes
    fun SyncStatus.labelRes(): Int = when (this) {
        SyncStatus.ONLINE -> R.string.sync_online
        SyncStatus.OFFLINE -> R.string.sync_offline
        SyncStatus.SYNCING -> R.string.sync_syncing
    }

    @StringRes
    fun DataProvenance.badgeRes(): Int = when (this) {
        DataProvenance.OFFICIAL_PUBLIC -> R.string.label_official_data
        DataProvenance.CIVICNEXUS_AI -> R.string.label_ai_analysis
        DataProvenance.SYNTHETIC_PROTOTYPE -> R.string.label_synthetic_data
        DataProvenance.SIMULATED_ESTIMATE -> R.string.label_simulated_estimate
        DataProvenance.MODELLED_SCENARIO -> R.string.label_modelled_scenario
    }

    @StringRes
    fun IssueCategory.labelRes(): Int = when (this) {
        IssueCategory.DRAINAGE -> R.string.cat_drainage
        IssueCategory.WATER -> R.string.cat_water
        IssueCategory.ROADS -> R.string.cat_roads
        IssueCategory.SANITATION -> R.string.cat_sanitation
        IssueCategory.WASTE -> R.string.cat_waste
        IssueCategory.STREET_LIGHTING -> R.string.cat_street_lighting
        IssueCategory.HEALTH -> R.string.cat_health
        IssueCategory.EDUCATION -> R.string.cat_education
        IssueCategory.WELFARE -> R.string.cat_welfare
        IssueCategory.INFRASTRUCTURE -> R.string.cat_infrastructure
        IssueCategory.SAFETY -> R.string.cat_safety
        IssueCategory.LIVELIHOOD -> R.string.cat_livelihood
    }

    @StringRes
    fun IssueStatus.labelRes(): Int = when (this) {
        IssueStatus.SUBMITTED -> R.string.issue_status_submitted
        IssueStatus.AI_ANALYSED -> R.string.issue_status_ai_analysed
        IssueStatus.PRIORITISED -> R.string.issue_status_prioritised
        IssueStatus.ASSIGNED -> R.string.issue_status_assigned
        IssueStatus.IN_PROGRESS -> R.string.issue_status_in_progress
        IssueStatus.VERIFICATION -> R.string.issue_status_verification
        IssueStatus.RESOLVED -> R.string.issue_status_resolved
    }

    @StringRes
    fun InterventionType.titleRes(): Int = when (this) {
        InterventionType.DRAIN_CLEANING -> R.string.int_desilting
        InterventionType.DRAIN_RECONSTRUCTION -> R.string.int_reconstruction
        InterventionType.ADDITIONAL_CHANNEL -> R.string.int_additional_channel
        InterventionType.WASTE_REMOVAL_CAMPAIGN -> R.string.int_waste_campaign
        InterventionType.STREETLIGHT_REPLACEMENT -> R.string.int_streetlight
        InterventionType.WATER_SUPPLY_IMPROVEMENT -> R.string.int_water_supply
    }

    @StringRes
    fun GisLayer.labelRes(): Int = when (this) {
        GisLayer.PANCHAYAT_BOUNDARY -> R.string.gis_layer_panchayat
        GisLayer.WARD_BOUNDARY -> R.string.gis_layer_ward
        GisLayer.GOVERNMENT_WORKS -> R.string.gis_layer_works
        GisLayer.ISSUES -> R.string.gis_layer_issues
        GisLayer.RECURRING_PROBLEMS -> R.string.gis_layer_recurring
        GisLayer.RISK_HOTSPOTS -> R.string.gis_layer_hotspots
    }

    fun localizedIssueStatus(context: Context, rawStatus: String): String {
        val match = IssueStatus.entries.firstOrNull { it.displayName.equals(rawStatus, ignoreCase = true) }
        return if (match != null) context.getString(match.labelRes()) else rawStatus
    }

    fun localizedIssueCategory(context: Context, rawCategory: String): String {
        val match = IssueCategory.entries.firstOrNull { it.displayName.equals(rawCategory, ignoreCase = true) }
        return if (match != null) context.getString(match.labelRes()) else rawCategory
    }

    fun localizedRiskLevel(context: Context, rawLevel: String): String {
        return when (rawLevel.uppercase(Locale.ROOT)) {
            "HIGH" -> context.getString(R.string.risk_high)
            "MEDIUM" -> context.getString(R.string.risk_medium)
            "LOW" -> context.getString(R.string.risk_low)
            else -> rawLevel
        }
    }

    fun localizedApprovalStatus(context: Context, rawStatus: String): String {
        return when (rawStatus.uppercase(Locale.ROOT)) {
            "APPROVED" -> context.getString(R.string.approval_approved)
            "MODIFIED" -> context.getString(R.string.approval_modified)
            "REJECTED" -> context.getString(R.string.approval_rejected)
            "AI_SUGGESTED" -> context.getString(R.string.approval_ai_suggested)
            else -> rawStatus
        }
    }

    fun localizedInterventionName(context: Context, interventionId: String, fallbackName: String): String {
        val match = InterventionType.entries.firstOrNull { it.id == interventionId }
        return if (match != null) context.getString(match.titleRes()) else fallbackName
    }

    fun localizedUserRole(context: Context, rawRole: String): String {
        val match = UserRole.entries.firstOrNull {
            it.name.equals(rawRole, ignoreCase = true) || it.label.equals(rawRole, ignoreCase = true)
        }
        return if (match != null) context.getString(match.labelRes()) else rawRole
    }

    fun resolveNotificationTitle(context: Context, record: AppNotificationRecord): String {
        val key = record.titleKey ?: return record.title
        val args = record.messageArgsCsv.split("|").filter { it.isNotEmpty() }.toTypedArray()
        return when (key) {
            "notif_verif_req_title" -> context.getString(R.string.notif_verif_req_title)
            "notif_complaint_logged_title" -> context.getString(R.string.notif_complaint_logged_title, args.getOrElse(0) { "" })
            "notif_resolver_assigned_title" -> context.getString(R.string.notif_resolver_assigned_title, args.getOrElse(0) { "" })
            "notif_account_status_title" -> context.getString(R.string.notif_account_status_title)
            "notif_seed_mvk1_title" -> context.getString(R.string.notif_seed_mvk1_title)
            "notif_seed_mvk2_title" -> context.getString(R.string.notif_seed_mvk2_title)
            "notif_seed_slm1_title" -> context.getString(R.string.notif_seed_slm1_title)
            else -> record.title
        }
    }

    fun resolveNotificationMessage(context: Context, record: AppNotificationRecord): String {
        val key = record.messageKey ?: return record.message
        val args = record.messageArgsCsv.split("|")
        return when (key) {
            "notif_verif_req_msg" -> context.getString(
                R.string.notif_verif_req_msg,
                args.getOrElse(0) { "" },
                localizedUserRole(context, args.getOrElse(1) { "" })
            )
            "notif_complaint_logged_msg" -> context.getString(
                R.string.notif_complaint_logged_msg,
                localizedIssueCategory(context, args.getOrElse(1) { "" }),
                args.getOrElse(2) { "" },
                args.getOrElse(3) { "" }
            )
            "notif_resolver_assigned_msg" -> context.getString(
                R.string.notif_resolver_assigned_msg,
                args.getOrElse(1) { "" },
                args.getOrElse(2) { "" }
            )
            "notif_account_status_msg" -> context.getString(
                R.string.notif_account_status_msg,
                localizedUserRole(context, args.getOrElse(0) { "" }),
                args.getOrElse(1) { "" }
            )
            "notif_seed_mvk1_msg" -> context.getString(R.string.notif_seed_mvk1_msg)
            "notif_seed_mvk2_msg" -> context.getString(R.string.notif_seed_mvk2_msg)
            "notif_seed_slm1_msg" -> context.getString(R.string.notif_seed_slm1_msg)
            else -> record.message
        }
    }
}

object MultilingualCivicHelper {

    fun detectInputLanguage(title: String, description: String, fallback: AppLanguage): String {
        val combined = "$title $description"
        var tamilCount = 0
        var devanagariCount = 0
        var latinCount = 0
        combined.forEach { ch ->
            val code = ch.code
            when {
                code in 0x0B80..0x0BFF -> tamilCount++
                code in 0x0900..0x097F -> devanagariCount++
                ch.isLetter() && code < 0x0250 -> latinCount++
            }
        }
        return when {
            tamilCount > 0 && tamilCount >= devanagariCount -> AppLanguage.TAMIL.code
            devanagariCount > 0 -> AppLanguage.HINDI.code
            latinCount > 0 -> AppLanguage.ENGLISH.code
            else -> fallback.code
        }
    }

    fun languageDisplayName(code: String): String = when (code.lowercase(Locale.ROOT)) {
        "ta" -> "தமிழ் (Tamil)"
        "hi" -> "हिन्दी (Hindi)"
        else -> "English"
    }

    fun suggestCategory(title: String, description: String): IssueCategory? {
        val text = "$title $description".lowercase(Locale.ROOT)
        if (text.isBlank()) return null
        return when {
            listOf("drain", "culvert", "sewer", "stormwater", "flood", "stagnat",
                "வடிகால்", "கழிவுநீர்", "மழைநீர்", "साफ नाली", "नाली", "जलभराव", "गंदा पानी"
            ).any { text.contains(it) } -> IssueCategory.DRAINAGE

            listOf("water", "pipe", "borewell", "tank", "drinking", "tap",
                "குடிநீர்", "தண்ணீர்", "குழாய்", "पानी", "पेयजल", "पाइप", "नल"
            ).any { text.contains(it) } -> IssueCategory.WATER

            listOf("road", "pothole", "bridge", "street", "asphalt",
                "சாலை", "குழி", "रस्ता", "सड़क", "गड्ढा", "गड्ढे"
            ).any { text.contains(it) } -> IssueCategory.ROADS

            listOf("waste", "garbage", "trash", "dump", "plastic",
                "குப்பை", "कचरा", "कूड़ा"
            ).any { text.contains(it) } -> IssueCategory.WASTE

            listOf("light", "lamp", "led", "dark", "bulb",
                "தெருவிளக்கு", "விளக்கு", "स्ट्रीट लाइट", "बिजली", "रोशनी"
            ).any { text.contains(it) } -> IssueCategory.STREET_LIGHTING

            listOf("toilet", "sanitation", "latrine", "hygiene",
                "கழிப்பறை", "சுகாதாரம்", "शौचालय", "स्वच्छता"
            ).any { text.contains(it) } -> IssueCategory.SANITATION

            listOf("mosquito", "dengue", "clinic", "hospital", "health", "fever",
                "கொசு", "மருத்துவ", "சுகாதார", "मच्छर", "स्वास्थ्य", "अस्पताल"
            ).any { text.contains(it) } -> IssueCategory.HEALTH

            listOf("danger", "accident", "open pit", "shock", "wire", "safety",
                "ஆபத்து", "பாதுகாப்பு", "खतरा", "सुरक्षा"
            ).any { text.contains(it) } -> IssueCategory.SAFETY

            listOf("school", "anganwadi", "classroom",
                "பள்ளி", "स्कूल", "विद्यालय"
            ).any { text.contains(it) } -> IssueCategory.EDUCATION

            else -> null
        }
    }

    fun generatePrototypeEnglishTranslation(
        title: String,
        description: String,
        sourceLangCode: String,
        category: IssueCategory,
        wardNumber: Int
    ): Pair<String?, String?> {
        if (sourceLangCode.equals(AppLanguage.ENGLISH.code, ignoreCase = true)) {
            return null to null
        }
        val langTag = when (sourceLangCode.lowercase(Locale.ROOT)) {
            "ta" -> "Tamil"
            "hi" -> "Hindi"
            else -> sourceLangCode.uppercase(Locale.ROOT)
        }
        val translatedTitle = "[Automated Prototype Translation from $langTag] ${category.displayName} issue reported in Ward $wardNumber"
        val translatedDesc = buildString {
            append("Automated Prototype Translation ($langTag → English): ")
            append("Citizen reported a ${category.displayName.lowercase(Locale.ROOT)} problem in Ward $wardNumber. ")
            val extractedTerms = extractEnglishKeywords(title + " " + description)
            if (extractedTerms.isNotEmpty()) {
                append("Detected civic terms: ${extractedTerms.joinToString(", ")}. ")
            }
            append("Refer to Original Description above for exact citizen wording.")
        }
        return translatedTitle to translatedDesc
    }

    private fun extractEnglishKeywords(text: String): List<String> {
        val dictionary = listOf(
            "வடிகால்" to "drainage",
            "கழிவுநீர்" to "wastewater/sewage",
            "மழைநீர்" to "stormwater/rainwater",
            "குடிநீர்" to "drinking water",
            "தண்ணீர்" to "water supply",
            "சாலை" to "road",
            "குப்பை" to "solid waste",
            "தெருவிளக்கு" to "streetlight",
            "பள்ளி" to "school",
            "ஆபத்து" to "safety hazard",
            "नाली" to "drainage channel",
            "जलभराव" to "waterlogging",
            "पानी" to "water",
            "पेयजल" to "drinking water",
            "सड़क" to "road",
            "गड्ढा" to "pothole",
            "कचरा" to "garbage",
            "स्ट्रीट लाइट" to "streetlight",
            "स्कूल" to "school",
            "खतरा" to "safety hazard"
        )
        return dictionary.filter { text.contains(it.first) }.map { it.second }.distinct()
    }
}
