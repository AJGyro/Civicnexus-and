package com.example.domain.auth

import com.example.data.model.*
import com.example.ui.viewmodel.Routes
import java.security.MessageDigest
import java.security.SecureRandom

data class AuthSession(
    val userId: String,
    val role: UserRole,
    val panchayatId: String,
    val panchayatName: String,
    val displayName: String,
    val email: String,
    val phone: String,
    val verificationStatus: VerificationStatus,
    val accountStatus: AccountStatus,
    val isDemoAccount: Boolean,
    val linkedResolverId: String? = null,
    val organizationName: String? = null,
    val permissions: Set<Permission> = AccessPolicy.permissionsFor(role, verificationStatus),
    val loginTimestampMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long = System.currentTimeMillis() + DEFAULT_SESSION_TTL_MS
) {
    val isExpired: Boolean
        get() = System.currentTimeMillis() > expiresAtMillis

    val isActiveVerified: Boolean
        get() = accountStatus == AccountStatus.ACTIVE && verificationStatus == VerificationStatus.VERIFIED

    companion object {
        const val DEFAULT_SESSION_TTL_MS: Long = 7L * 24L * 60L * 60L * 1000L
    }
}

object PasswordHasher {

    private val random = SecureRandom()

    fun hashPassword(rawPassword: String): String {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val digest = sha256("$saltHex:$rawPassword")
        return "$saltHex:$digest"
    }

    fun verifyPassword(rawPassword: String, storedHash: String): Boolean {
        if (storedHash.isBlank() || !storedHash.contains(":")) return false
        val parts = storedHash.split(":", limit = 2)
        if (parts.size != 2) return false
        val saltB64 = parts[0]
        val expectedDigest = parts[1]
        val actualDigest = sha256(saltB64 + ":" + rawPassword)
        return MessageDigest.isEqual(
            expectedDigest.toByteArray(Charsets.UTF_8),
            actualDigest.toByteArray(Charsets.UTF_8)
        )
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

data class AccessCheckResult(
    val allowed: Boolean,
    val reason: String? = null
)

object AccessPolicy {

    fun permissionsFor(role: UserRole, verificationStatus: VerificationStatus): Set<Permission> {
        val base: Set<Permission> = when (role) {
            UserRole.SUPER_ADMIN -> Permission.entries.toSet()

            UserRole.PANCHAYAT_ADMIN -> setOf(
                Permission.VIEW_DASHBOARD,
                Permission.VIEW_PROBLEMS,
                Permission.VIEW_PRIORITY_QUEUE,
                Permission.APPROVE_PRIORITY,
                Permission.VIEW_RECURRING_CLUSTERS,
                Permission.VIEW_PREDICTIVE_RISK,
                Permission.RUN_DECISIONLAB,
                Permission.VIEW_MAP,
                Permission.ASSIGN_RESOLVER,
                Permission.UPDATE_CASE_STATUS,
                Permission.REVIEW_EVIDENCE,
                Permission.UPLOAD_COMPLETION_EVIDENCE,
                Permission.VIEW_GOV_WORKS,
                Permission.VIEW_REPORTS,
                Permission.VIEW_AUDIT_LOG,
                Permission.MANAGE_USERS,
                Permission.VIEW_SENSITIVE_CASES,
                Permission.VIEW_CITIZEN_CONTACTS
            )

            UserRole.PANCHAYAT_OFFICIAL -> setOf(
                Permission.VIEW_DASHBOARD,
                Permission.VIEW_PROBLEMS,
                Permission.VIEW_PRIORITY_QUEUE,
                Permission.VIEW_RECURRING_CLUSTERS,
                Permission.VIEW_PREDICTIVE_RISK,
                Permission.VIEW_MAP,
                Permission.ASSIGN_RESOLVER,
                Permission.UPDATE_CASE_STATUS,
                Permission.REVIEW_EVIDENCE,
                Permission.UPLOAD_COMPLETION_EVIDENCE,
                Permission.VIEW_GOV_WORKS,
                Permission.VIEW_REPORTS,
                Permission.VIEW_AUDIT_LOG
            )

            UserRole.RESOLVER_DEPT, UserRole.NGO_CSR -> setOf(
                Permission.VIEW_DASHBOARD,
                Permission.VIEW_PROBLEMS,
                Permission.VIEW_MAP,
                Permission.UPDATE_CASE_STATUS,
                Permission.UPLOAD_COMPLETION_EVIDENCE,
                Permission.REVIEW_EVIDENCE,
                Permission.VIEW_GOV_WORKS,
                Permission.VIEW_REPORTS
            )

            UserRole.CITIZEN -> setOf(
                Permission.VIEW_DASHBOARD,
                Permission.VIEW_PROBLEMS,
                Permission.SUBMIT_PROBLEM,
                Permission.VIEW_MAP,
                Permission.VIEW_GOV_WORKS,
                Permission.VIEW_REPORTS
            )

            UserRole.PUBLIC_VIEWER -> setOf(
                Permission.VIEW_DASHBOARD,
                Permission.VIEW_MAP,
                Permission.VIEW_GOV_WORKS,
                Permission.VIEW_REPORTS
            )
        }

        // Unverified Panchayat/Partner accounts cannot perform restricted administrative/mutation actions
        if (verificationStatus != VerificationStatus.VERIFIED &&
            role in setOf(
                UserRole.PANCHAYAT_ADMIN,
                UserRole.PANCHAYAT_OFFICIAL,
                UserRole.RESOLVER_DEPT,
                UserRole.NGO_CSR
            )
        ) {
            val restrictedActions = setOf(
                Permission.APPROVE_PRIORITY,
                Permission.ASSIGN_RESOLVER,
                Permission.UPDATE_CASE_STATUS,
                Permission.RUN_DECISIONLAB,
                Permission.MANAGE_USERS,
                Permission.UPLOAD_COMPLETION_EVIDENCE
            )
            return base - restrictedActions
        }

        return base
    }

    fun checkAccess(
        session: AuthSession?,
        permission: Permission,
        targetPanchayatId: String? = null
    ): AccessCheckResult {
        if (session == null || session.isExpired) {
            return AccessCheckResult(false, "Authentication required. Please log in again.")
        }
        if (session.accountStatus == AccountStatus.DEACTIVATED) {
            return AccessCheckResult(false, "Account is inactive.")
        }
        if (targetPanchayatId != null &&
            session.role != UserRole.SUPER_ADMIN &&
            session.role != UserRole.PUBLIC_VIEWER &&
            session.panchayatId != targetPanchayatId
        ) {
            return AccessCheckResult(false, "You are not authorized for this Panchayat.")
        }
        if (permission !in session.permissions) {
            val reason = if (session.verificationStatus != VerificationStatus.VERIFIED) {
                "Account verification pending. Restricted administrative actions require approval."
            } else {
                "Access denied for ${session.role.label}."
            }
            return AccessCheckResult(false, reason)
        }
        return AccessCheckResult(true)
    }

    fun canViewIssue(session: AuthSession?, issue: Issue): Boolean {
        if (session == null || session.isExpired || session.accountStatus == AccountStatus.DEACTIVATED) {
            return false
        }
        // Tenant boundary check (unless SUPER_ADMIN)
        if (session.role != UserRole.SUPER_ADMIN &&
            session.role != UserRole.PUBLIC_VIEWER &&
            issue.panchayatId != session.panchayatId
        ) {
            return false
        }
        return when (session.role) {
            UserRole.SUPER_ADMIN -> true
            UserRole.PANCHAYAT_ADMIN -> true
            UserRole.PANCHAYAT_OFFICIAL -> !issue.isSensitive || issue.assignedResolverId == session.linkedResolverId
            UserRole.RESOLVER_DEPT, UserRole.NGO_CSR -> {
                val resolverId = session.linkedResolverId
                resolverId != null && issue.assignedResolverId == resolverId
            }
            UserRole.CITIZEN -> {
                // Citizen sees all their own reports plus non-sensitive community issues (redacted)
                issue.citizenId == session.userId || !issue.isSensitive
            }
            UserRole.PUBLIC_VIEWER -> !issue.isSensitive
        }
    }

    fun canViewInitiative(session: AuthSession?, initiative: CommunityInitiative): Boolean {
        if (session == null || session.isExpired || session.accountStatus == AccountStatus.DEACTIVATED) {
            return false
        }
        if (session.role != UserRole.SUPER_ADMIN &&
            session.role != UserRole.PUBLIC_VIEWER &&
            initiative.panchayatId != session.panchayatId
        ) {
            return false
        }
        return when (session.role) {
            UserRole.SUPER_ADMIN, UserRole.PANCHAYAT_ADMIN, UserRole.PANCHAYAT_OFFICIAL -> true
            UserRole.NGO_CSR, UserRole.CITIZEN, UserRole.PUBLIC_VIEWER, UserRole.RESOLVER_DEPT -> {
                initiative.status !in setOf(
                    BountyStatus.PLANNED.label,
                    BountyStatus.APPROVAL_PENDING.label
                )
            }
        }
    }

    fun redactIssueForRole(session: AuthSession?, issue: Issue): Issue {
        if (session == null) return issue.copy(reporterContactOptional = null, citizenId = null)
        return when (session.role) {
            UserRole.SUPER_ADMIN, UserRole.PANCHAYAT_ADMIN -> issue
            UserRole.CITIZEN -> {
                if (issue.citizenId == session.userId) issue
                else issue.copy(reporterContactOptional = null, citizenId = null)
            }
            else -> issue.copy(reporterContactOptional = null, citizenId = null)
        }
    }

    fun canSwitchPanchayat(session: AuthSession?): Boolean {
        return session?.role == UserRole.SUPER_ADMIN || session?.role == UserRole.PUBLIC_VIEWER
    }

    fun canAccessRoute(session: AuthSession?, route: String): Boolean {
        if (session == null || session.isExpired) {
            return route in setOf(Routes.LOGIN, Routes.REGISTER, Routes.ABOUT, Routes.SETTINGS)
        }
        return when (route) {
            Routes.DECISIONLAB -> Permission.RUN_DECISIONLAB in session.permissions
            Routes.RESOLVERS -> Permission.ASSIGN_RESOLVER in session.permissions ||
                session.role == UserRole.PANCHAYAT_OFFICIAL
            Routes.PREDICTIONS -> Permission.VIEW_PREDICTIVE_RISK in session.permissions
            Routes.EVIDENCE -> Permission.REVIEW_EVIDENCE in session.permissions ||
                Permission.UPLOAD_COMPLETION_EVIDENCE in session.permissions
            Routes.CITIZEN_REPORT -> Permission.SUBMIT_PROBLEM in session.permissions
            Routes.AUDIT_LOGS -> Permission.VIEW_AUDIT_LOG in session.permissions
            Routes.USER_MANAGEMENT -> Permission.MANAGE_USERS in session.permissions ||
                Permission.MANAGE_PANCHAYATS in session.permissions
            Routes.SERVER -> session.role in setOf(UserRole.SUPER_ADMIN, UserRole.PANCHAYAT_ADMIN)
            Routes.COMMUNITY_BOUNTY -> Permission.VIEW_DASHBOARD in session.permissions
            else -> true
        }
    }
}
