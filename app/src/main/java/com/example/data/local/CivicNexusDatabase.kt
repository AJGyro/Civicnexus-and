package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.*

@Database(
    entities = [
        Panchayat::class,
        Village::class,
        Ward::class,
        Issue::class,
        IssueEvidence::class,
        IssueCluster::class,
        PriorityScoreRecord::class,
        PredictionRecord::class,
        GovernmentWork::class,
        Resolver::class,
        ResolverAssignment::class,
        DecisionScenario::class,
        DecisionResult::class,
        VerificationRecord::class,
        DataSourceRecord::class,
        EmergencyContact::class,
        CommunityInitiative::class,
        UserProfile::class,
        AuditLogRecord::class,
        AppNotificationRecord::class
    ],
    version = 4,
    exportSchema = false
)
abstract class CivicNexusDatabase : RoomDatabase() {
    abstract fun dao(): CivicNexusDao

    companion object {
        @Volatile
        private var INSTANCE: CivicNexusDatabase? = null

        fun getInstance(context: Context): CivicNexusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CivicNexusDatabase::class.java,
                    "civicnexus_governance.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
