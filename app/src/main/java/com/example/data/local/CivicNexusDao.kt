package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CivicNexusDao {

    @Query("SELECT * FROM panchayats ORDER BY name ASC")
    fun getPanchayats(): Flow<List<Panchayat>>

    @Query("SELECT * FROM wards WHERE panchayatId = :panchayatId ORDER BY wardNumber ASC")
    fun getWardsForPanchayat(panchayatId: String): Flow<List<Ward>>

    @Query("SELECT * FROM issues ORDER BY priorityScore DESC, reportedAtMillis DESC")
    fun getAllIssues(): Flow<List<Issue>>

    @Query("SELECT * FROM issues WHERE panchayatId = :panchayatId ORDER BY priorityScore DESC")
    fun getIssuesForPanchayat(panchayatId: String): Flow<List<Issue>>

    @Query("SELECT * FROM issues WHERE id = :issueId LIMIT 1")
    suspend fun getIssueById(issueId: String): Issue?

    @Query("SELECT * FROM priority_scores")
    fun getAllPriorityScores(): Flow<List<PriorityScoreRecord>>

    @Query("SELECT * FROM issue_clusters WHERE panchayatId = :panchayatId ORDER BY priorityScore DESC")
    fun getClustersForPanchayat(panchayatId: String): Flow<List<IssueCluster>>

    @Query("SELECT * FROM predictions WHERE panchayatId = :panchayatId ORDER BY confidencePercent DESC")
    fun getPredictionsForPanchayat(panchayatId: String): Flow<List<PredictionRecord>>

    @Query("SELECT * FROM government_works WHERE panchayatId = :panchayatId ORDER BY financialYear DESC")
    fun getGovernmentWorks(panchayatId: String): Flow<List<GovernmentWork>>

    @Query("SELECT * FROM resolvers")
    fun getAllResolvers(): Flow<List<Resolver>>

    @Query("SELECT * FROM resolver_assignments ORDER BY assignedAtMillis DESC")
    fun getResolverAssignments(): Flow<List<ResolverAssignment>>

    @Query("SELECT * FROM decision_scenarios ORDER BY createdAtMillis DESC")
    fun getDecisionScenarios(): Flow<List<DecisionScenario>>

    @Query("SELECT * FROM decision_results WHERE scenarioId = :scenarioId ORDER BY decisionScore DESC")
    fun getDecisionResultsForScenario(scenarioId: String): Flow<List<DecisionResult>>

    @Query("SELECT * FROM decision_results ORDER BY decisionScore DESC")
    fun getAllDecisionResults(): Flow<List<DecisionResult>>

    @Query("SELECT * FROM verifications ORDER BY verifiedAtMillis DESC")
    fun getVerifications(): Flow<List<VerificationRecord>>

    @Query("SELECT * FROM data_sources")
    fun getDataSources(): Flow<List<DataSourceRecord>>

    @Query("SELECT * FROM emergency_contacts")
    fun getEmergencyContacts(): Flow<List<EmergencyContact>>

    @Query("SELECT * FROM community_initiatives WHERE panchayatId = :panchayatId")
    fun getCommunityInitiatives(panchayatId: String): Flow<List<CommunityInitiative>>

    @Query("SELECT COUNT(*) FROM panchayats")
    suspend fun getPanchayatCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPanchayats(items: List<Panchayat>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVillages(items: List<Village>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWards(items: List<Ward>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssues(items: List<Issue>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssue(item: Issue)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriorityScores(items: List<PriorityScoreRecord>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriorityScore(item: PriorityScoreRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClusters(items: List<IssueCluster>)

    @Query("DELETE FROM issue_clusters WHERE panchayatId = :panchayatId")
    suspend fun clearClustersForPanchayat(panchayatId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPredictions(items: List<PredictionRecord>)

    @Query("DELETE FROM predictions WHERE panchayatId = :panchayatId")
    suspend fun clearPredictionsForPanchayat(panchayatId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGovernmentWorks(items: List<GovernmentWork>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResolvers(items: List<Resolver>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResolverAssignment(item: ResolverAssignment)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecisionScenario(item: DecisionScenario)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDecisionResults(items: List<DecisionResult>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerification(item: VerificationRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDataSources(items: List<DataSourceRecord>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmergencyContacts(items: List<EmergencyContact>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommunityInitiatives(items: List<CommunityInitiative>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfiles(items: List<UserProfile>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(item: UserProfile)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPanchayat(item: Panchayat)

    @Query("SELECT * FROM panchayats WHERE id = :panchayatId LIMIT 1")
    suspend fun getPanchayatById(panchayatId: String): Panchayat?

    @Query("UPDATE panchayats SET status = :status WHERE id = :panchayatId")
    suspend fun updatePanchayatStatus(panchayatId: String, status: String)

    @Query("SELECT * FROM villages WHERE panchayatId = :panchayatId ORDER BY name ASC")
    fun getVillagesForPanchayat(panchayatId: String): Flow<List<Village>>

    @Query("SELECT * FROM users ORDER BY createdAtMillis DESC")
    fun getAllUsers(): Flow<List<UserProfile>>

    @Query("SELECT * FROM users WHERE panchayatId = :panchayatId ORDER BY createdAtMillis DESC")
    fun getUsersForPanchayat(panchayatId: String): Flow<List<UserProfile>>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserProfile?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:identifier) OR phone = :identifier LIMIT 1")
    suspend fun findUserByEmailOrPhone(identifier: String): UserProfile?

    @Query("SELECT * FROM users WHERE isDemoAccount = 1 AND roleMode = :role AND panchayatId = :panchayatId LIMIT 1")
    suspend fun findDemoUserByRoleAndPanchayat(role: String, panchayatId: String): UserProfile?

    @Query("SELECT * FROM users WHERE isDemoAccount = 1 AND roleMode = :role LIMIT 1")
    suspend fun findFirstDemoUserByRole(role: String): UserProfile?

    @Query("UPDATE users SET lastLoginAtMillis = :timestamp WHERE id = :userId")
    suspend fun updateLastLogin(userId: String, timestamp: Long)

    @Query("UPDATE users SET verificationStatus = :verificationStatus, accountStatus = :accountStatus WHERE id = :userId")
    suspend fun updateUserVerificationAndStatus(userId: String, verificationStatus: String, accountStatus: String)

    @Query("SELECT COUNT(*) FROM issues WHERE panchayatId = :panchayatId")
    suspend fun getIssueCountForPanchayat(panchayatId: String): Int

    @Query("UPDATE issues SET status = :newStatus WHERE id = :issueId")
    suspend fun updateIssueStatus(issueId: String, newStatus: String)

    @Query("UPDATE issues SET assignedResolverId = :resolverId, status = :newStatus WHERE id = :issueId")
    suspend fun updateIssueAssignment(issueId: String, resolverId: String, newStatus: String)

    @Query("UPDATE issues SET priorityScore = :priorityScore, priorityApprovalStatus = :approvalStatus, priorityApprovedBy = :approvedBy WHERE id = :issueId")
    suspend fun updateIssuePriorityApproval(issueId: String, priorityScore: Int, approvalStatus: String, approvedBy: String)

    @Query("UPDATE issues SET citizenFeedback = :feedback, citizenRating = :rating WHERE id = :issueId")
    suspend fun updateIssueFeedback(issueId: String, feedback: String, rating: Int)

    @Query("UPDATE issues SET syncStatus = :syncStatus WHERE id = :issueId")
    suspend fun updateIssueSyncStatus(issueId: String, syncStatus: String)

    @Query("SELECT * FROM issues WHERE syncStatus = 'QUEUED_OFFLINE'")
    suspend fun getQueuedOfflineIssues(): List<Issue>

    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC")
    fun getAllAuditLogs(): Flow<List<AuditLogRecord>>

    @Query("SELECT * FROM audit_logs WHERE panchayatId = :panchayatId ORDER BY timestampMillis DESC")
    fun getAuditLogsForPanchayat(panchayatId: String): Flow<List<AuditLogRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(item: AuditLogRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(items: List<AuditLogRecord>)

    @Query("SELECT * FROM notifications WHERE panchayatId = :panchayatId AND (targetUserId IS NULL OR targetUserId = :userId) ORDER BY createdAtMillis DESC")
    fun getNotificationsForUser(panchayatId: String, userId: String): Flow<List<AppNotificationRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(item: AppNotificationRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(items: List<AppNotificationRecord>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId")
    suspend fun markNotificationRead(notificationId: String)
}
