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

    @Query("UPDATE issues SET status = :newStatus WHERE id = :issueId")
    suspend fun updateIssueStatus(issueId: String, newStatus: String)
}
