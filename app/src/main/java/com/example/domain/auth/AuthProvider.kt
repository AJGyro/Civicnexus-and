package com.example.domain.auth

import com.example.data.local.CivicNexusDao
import com.example.data.model.*

sealed class AuthResult {
    data class Success(val session: AuthSession, val message: String? = null) : AuthResult()
    data class OtpRequired(
        val userId: String,
        val destinationHint: String,
        val simulatedPrototypeOtp: String
    ) : AuthResult()
    data class Failure(val message: String) : AuthResult()
}

data class CitizenRegistrationRequest(
    val fullName: String,
    val email: String,
    val phone: String,
    val password: String,
    val confirmPassword: String,
    val panchayatId: String,
    val villageId: String? = null,
    val consentAccepted: Boolean
)

data class PartnerRegistrationRequest(
    val fullName: String,
    val email: String,
    val phone: String,
    val password: String,
    val confirmPassword: String,
    val role: UserRole, // PANCHAYAT_OFFICIAL, RESOLVER_DEPT, or NGO_CSR (PANCHAYAT_ADMIN requires Super Admin provisioning)
    val panchayatId: String,
    val organizationName: String,
    val registrationNumber: String,
    val serviceCategories: String,
    val consentAccepted: Boolean
)

/**
 * Clean authentication abstraction so CIVICNEXUS can later connect a remote backend/Firebase
 * provider without rewriting ViewModels or Jetpack Compose UI screens.
 */
interface AuthProvider {
    suspend fun login(identifier: String, password: String): AuthResult
    suspend fun registerCitizen(request: CitizenRegistrationRequest): AuthResult
    suspend fun registerPartnerOrOfficial(request: PartnerRegistrationRequest): AuthResult
    suspend fun verifySimulatedOtp(userId: String, otpCode: String): AuthResult
    suspend fun resendSimulatedOtp(userId: String): AuthResult
    suspend fun requestPasswordResetOtp(identifier: String): AuthResult
    suspend fun resetPasswordWithOtp(identifier: String, otpCode: String, newPassword: String): AuthResult
    suspend fun loginWithDemoRole(role: UserRole, panchayatId: String): AuthResult
    suspend fun continueAsPublicViewer(panchayatId: String): AuthResult
}

class LocalPrototypeAuthProvider(
    private val dao: CivicNexusDao
) : AuthProvider {

    private data class PendingOtpEntry(
        val code: String,
        val expiresAtMillis: Long,
        val attemptsLeft: Int = MAX_OTP_ATTEMPTS
    )

    private val pendingOtps = mutableMapOf<String, PendingOtpEntry>()
    private val pendingResetOtps = mutableMapOf<String, PendingOtpEntry>()

    companion object {
        private const val OTP_TTL_MS = 10L * 60L * 1000L
        private const val MAX_OTP_ATTEMPTS = 5
    }

    override suspend fun login(identifier: String, password: String): AuthResult {
        val cleanId = identifier.trim()
        if (cleanId.isBlank() || password.isBlank()) {
            return AuthResult.Failure("Invalid email or password")
        }

        val user = dao.findUserByEmailOrPhone(cleanId)
            ?: return AuthResult.Failure("Invalid email or password")

        if (user.accountStatus == AccountStatus.DEACTIVATED.name) {
            return AuthResult.Failure("Account is inactive")
        }

        if (user.passwordHash.isBlank() || !PasswordHasher.verifyPassword(password, user.passwordHash)) {
            return AuthResult.Failure("Invalid email or password")
        }

        val now = System.currentTimeMillis()
        dao.updateLastLogin(user.id, now)
        val panchayat = dao.getPanchayatById(user.panchayatId)
        val session = user.toAuthSession(
            panchayatName = panchayat?.name ?: user.panchayatName.ifBlank { "Moulivakkam" },
            loginTime = now
        )
        return AuthResult.Success(session)
    }

    override suspend fun registerCitizen(request: CitizenRegistrationRequest): AuthResult {
        if (request.fullName.trim().length < 2) {
            return AuthResult.Failure("Please enter your full name")
        }
        val cleanEmail = request.email.trim().lowercase()
        val cleanPhone = request.phone.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return AuthResult.Failure("Please enter a valid email address")
        }
        if (cleanPhone.filter { it.isDigit() }.length < 10) {
            return AuthResult.Failure("Please enter a valid 10-digit mobile number")
        }
        if (request.password.length < 6) {
            return AuthResult.Failure("Password must be at least 6 characters")
        }
        if (request.password != request.confirmPassword) {
            return AuthResult.Failure("Passwords do not match")
        }
        if (!request.consentAccepted) {
            return AuthResult.Failure("Please accept consent to continue")
        }
        if (dao.findUserByEmailOrPhone(cleanEmail) != null || dao.findUserByEmailOrPhone(cleanPhone) != null) {
            return AuthResult.Failure("An account with this email or mobile number already exists")
        }

        val panchayat = dao.getPanchayatById(request.panchayatId)
            ?: return AuthResult.Failure("Selected Panchayat was not found")

        val now = System.currentTimeMillis()
        val userId = "usr_cit_${now.toString().takeLast(6)}"
        val newUser = UserProfile(
            id = userId,
            displayName = request.fullName.trim(),
            roleMode = UserRole.CITIZEN.name,
            panchayatId = panchayat.id,
            panchayatName = panchayat.name,
            villageId = request.villageId,
            email = cleanEmail,
            phone = cleanPhone,
            passwordHash = PasswordHasher.hashPassword(request.password),
            verificationStatus = VerificationStatus.PENDING.name,
            accountStatus = AccountStatus.PENDING_VERIFICATION.name,
            isDemoAccount = false,
            createdAtMillis = now,
            lastLoginAtMillis = now
        )
        dao.insertUserProfile(newUser)

        val otp = generateSimulatedOtp(userId)
        pendingOtps[userId] = PendingOtpEntry(code = otp, expiresAtMillis = now + OTP_TTL_MS)
        return AuthResult.OtpRequired(
            userId = userId,
            destinationHint = cleanEmail,
            simulatedPrototypeOtp = otp
        )
    }

    override suspend fun registerPartnerOrOfficial(request: PartnerRegistrationRequest): AuthResult {
        if (request.role == UserRole.PANCHAYAT_ADMIN || request.role == UserRole.SUPER_ADMIN) {
            return AuthResult.Failure("Panchayat Administrator accounts cannot be self-created and must be provisioned by a Super Admin.")
        }
        if (request.fullName.trim().length < 2 || request.organizationName.trim().length < 2) {
            return AuthResult.Failure("Please provide your name and organisation details")
        }
        val cleanEmail = request.email.trim().lowercase()
        val cleanPhone = request.phone.trim()
        if (!cleanEmail.contains("@") || cleanPhone.filter { it.isDigit() }.length < 10) {
            return AuthResult.Failure("Please provide a valid email and 10-digit mobile number")
        }
        if (request.password.length < 6 || request.password != request.confirmPassword) {
            return AuthResult.Failure("Password must be at least 6 characters and match confirmation")
        }
        if (!request.consentAccepted) {
            return AuthResult.Failure("Please accept governance terms to register")
        }
        if (dao.findUserByEmailOrPhone(cleanEmail) != null) {
            return AuthResult.Failure("An account with this email already exists")
        }

        val panchayat = dao.getPanchayatById(request.panchayatId)
            ?: return AuthResult.Failure("Selected Panchayat was not found")

        val now = System.currentTimeMillis()
        val userId = "usr_org_${now.toString().takeLast(6)}"
        val newUser = UserProfile(
            id = userId,
            displayName = request.fullName.trim(),
            roleMode = request.role.name,
            panchayatId = panchayat.id,
            panchayatName = panchayat.name,
            email = cleanEmail,
            phone = cleanPhone,
            passwordHash = PasswordHasher.hashPassword(request.password),
            organizationName = request.organizationName.trim(),
            registrationNumber = request.registrationNumber.trim(),
            serviceCategoriesCsv = request.serviceCategories.trim(),
            verificationStatus = VerificationStatus.PENDING.name,
            accountStatus = AccountStatus.ACTIVE.name, // Can sign in with read-only access until Admin verifies
            isDemoAccount = false,
            createdAtMillis = now,
            lastLoginAtMillis = now
        )
        dao.insertUserProfile(newUser)

        val session = newUser.toAuthSession(panchayatName = panchayat.name, loginTime = now)
        return AuthResult.Success(
            session = session,
            message = "Registered with PENDING verification. Restricted administrative/assignment actions remain disabled until verified."
        )
    }

    override suspend fun verifySimulatedOtp(userId: String, otpCode: String): AuthResult {
        val entry = pendingOtps[userId]
            ?: return AuthResult.Failure("No active OTP request found. Please resend OTP.")
        val now = System.currentTimeMillis()
        if (now > entry.expiresAtMillis) {
            pendingOtps.remove(userId)
            return AuthResult.Failure("OTP expired. Please resend a new simulated OTP.")
        }
        val cleanOtp = otpCode.trim()
        if (cleanOtp.isEmpty() || cleanOtp != entry.code) {
            val remaining = entry.attemptsLeft - 1
            if (remaining <= 0) {
                pendingOtps.remove(userId)
                return AuthResult.Failure("Maximum OTP attempts exceeded. Please resend a new OTP.")
            }
            pendingOtps[userId] = entry.copy(attemptsLeft = remaining)
            return AuthResult.Failure("Invalid OTP code. $remaining attempts remaining.")
        }
        val user = dao.getUserById(userId) ?: return AuthResult.Failure("Account not found")
        val updated = user.copy(
            verificationStatus = VerificationStatus.VERIFIED.name,
            accountStatus = AccountStatus.ACTIVE.name,
            lastLoginAtMillis = now
        )
        dao.insertUserProfile(updated)
        pendingOtps.remove(userId)

        val panchayat = dao.getPanchayatById(updated.panchayatId)
        return AuthResult.Success(
            session = updated.toAuthSession(panchayat?.name ?: updated.panchayatName, now),
            message = "Verification complete (Simulated Prototype OTP)."
        )
    }

    override suspend fun resendSimulatedOtp(userId: String): AuthResult {
        val user = dao.getUserById(userId)
            ?: return AuthResult.Failure("Account not found for OTP resend.")
        val now = System.currentTimeMillis()
        val otp = generateSimulatedOtp(userId + (now % 1000).toString())
        pendingOtps[userId] = PendingOtpEntry(code = otp, expiresAtMillis = now + OTP_TTL_MS)
        return AuthResult.OtpRequired(
            userId = userId,
            destinationHint = user.email.ifBlank { user.phone },
            simulatedPrototypeOtp = otp
        )
    }

    override suspend fun requestPasswordResetOtp(identifier: String): AuthResult {
        val user = dao.findUserByEmailOrPhone(identifier.trim())
            ?: return AuthResult.Failure("No matching account found")
        if (user.accountStatus == AccountStatus.DEACTIVATED.name) {
            return AuthResult.Failure("Account is inactive")
        }
        val now = System.currentTimeMillis()
        val otp = generateSimulatedOtp("${user.id}_${now % 997}")
        pendingResetOtps[user.id] = PendingOtpEntry(code = otp, expiresAtMillis = now + OTP_TTL_MS)
        return AuthResult.OtpRequired(
            userId = user.id,
            destinationHint = user.email.ifBlank { user.phone },
            simulatedPrototypeOtp = otp
        )
    }

    override suspend fun resetPasswordWithOtp(
        identifier: String,
        otpCode: String,
        newPassword: String
    ): AuthResult {
        val user = dao.findUserByEmailOrPhone(identifier.trim())
            ?: return AuthResult.Failure("No matching account found")
        val entry = pendingResetOtps[user.id]
            ?: return AuthResult.Failure("Please request a simulated reset OTP first.")
        val now = System.currentTimeMillis()
        if (now > entry.expiresAtMillis) {
            pendingResetOtps.remove(user.id)
            return AuthResult.Failure("Reset OTP expired. Please request a new OTP.")
        }
        val cleanOtp = otpCode.trim()
        if (cleanOtp.isEmpty() || cleanOtp != entry.code) {
            val remaining = entry.attemptsLeft - 1
            if (remaining <= 0) {
                pendingResetOtps.remove(user.id)
                return AuthResult.Failure("Too many incorrect OTP attempts. Request a new reset OTP.")
            }
            pendingResetOtps[user.id] = entry.copy(attemptsLeft = remaining)
            return AuthResult.Failure("Invalid simulated OTP code. $remaining attempts remaining.")
        }
        if (newPassword.length < 6) {
            return AuthResult.Failure("New password must be at least 6 characters")
        }
        val updated = user.copy(
            passwordHash = PasswordHasher.hashPassword(newPassword),
            lastLoginAtMillis = now
        )
        dao.insertUserProfile(updated)
        pendingResetOtps.remove(user.id)
        val panchayat = dao.getPanchayatById(updated.panchayatId)
        return AuthResult.Success(
            session = updated.toAuthSession(panchayat?.name ?: updated.panchayatName, now),
            message = "Password updated successfully."
        )
    }

    override suspend fun loginWithDemoRole(role: UserRole, panchayatId: String): AuthResult {
        if (role == UserRole.PUBLIC_VIEWER) {
            return continueAsPublicViewer(panchayatId)
        }
        val demoUser = dao.findDemoUserByRoleAndPanchayat(role.name, panchayatId)
            ?: dao.findFirstDemoUserByRole(role.name)
            ?: return AuthResult.Failure("Demo profile unavailable for ${role.label}")

        val now = System.currentTimeMillis()
        dao.updateLastLogin(demoUser.id, now)
        val effectivePanchayatId = if (role == UserRole.SUPER_ADMIN) panchayatId else demoUser.panchayatId
        val panchayat = dao.getPanchayatById(effectivePanchayatId)
        return AuthResult.Success(
            session = demoUser.copy(panchayatId = effectivePanchayatId).toAuthSession(
                panchayatName = panchayat?.name ?: demoUser.panchayatName,
                loginTime = now
            ),
            message = "Signed in as DEMO ACCOUNT (${role.label})"
        )
    }

    override suspend fun continueAsPublicViewer(panchayatId: String): AuthResult {
        val panchayat = dao.getPanchayatById(panchayatId)
        val now = System.currentTimeMillis()
        return AuthResult.Success(
            session = AuthSession(
                userId = "guest_public",
                role = UserRole.PUBLIC_VIEWER,
                panchayatId = panchayat?.id ?: panchayatId,
                panchayatName = panchayat?.name ?: "Moulivakkam",
                displayName = "Public Transparency Viewer",
                email = "",
                phone = "",
                verificationStatus = VerificationStatus.VERIFIED,
                accountStatus = AccountStatus.ACTIVE,
                isDemoAccount = false,
                loginTimestampMillis = now
            )
        )
    }

    private fun generateSimulatedOtp(seed: String): String {
        val tail = seed.filter { it.isDigit() }.takeLast(4).padStart(4, '2')
        return "48$tail"
    }
}

fun UserProfile.toAuthSession(panchayatName: String, loginTime: Long = lastLoginAtMillis): AuthSession {
    val parsedRole = runCatching { UserRole.valueOf(roleMode) }.getOrElse {
        when (roleMode) {
            AppRoleMode.CITIZEN.name -> UserRole.CITIZEN
            AppRoleMode.PUBLIC_TRANSPARENCY.name -> UserRole.PUBLIC_VIEWER
            else -> UserRole.PANCHAYAT_ADMIN
        }
    }
    val verStatus = runCatching { VerificationStatus.valueOf(verificationStatus) }
        .getOrDefault(VerificationStatus.VERIFIED)
    val acctStatus = runCatching { AccountStatus.valueOf(accountStatus) }
        .getOrDefault(AccountStatus.ACTIVE)

    return AuthSession(
        userId = id,
        role = parsedRole,
        panchayatId = panchayatId,
        panchayatName = panchayatName.ifBlank { this.panchayatName },
        displayName = displayName,
        email = email,
        phone = phone,
        verificationStatus = verStatus,
        accountStatus = acctStatus,
        isDemoAccount = isDemoAccount,
        linkedResolverId = linkedResolverId,
        organizationName = organizationName,
        loginTimestampMillis = loginTime
    )
}
