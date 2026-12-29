package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction

@Database(
    entities = [
        GuestProfileEntity::class,
        GuestIdeaEntity::class,
        GuestScriptEntity::class,
        GuestConversationEntity::class,
        GuestPlannerItemEntity::class,
        GuestTaskEntity::class,
        GuestGrowthSnapshotEntity::class,
        GuestBrandDealEntity::class,
        GuestFinanceEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class InflumanageDatabase : RoomDatabase() {
    abstract fun guestProfileDao(): GuestProfileDao
    abstract fun guestIdeaDao(): GuestIdeaDao
    abstract fun guestScriptDao(): GuestScriptDao
    abstract fun guestConversationDao(): GuestConversationDao
    abstract fun guestPlannerItemDao(): GuestPlannerItemDao
    abstract fun guestTaskDao(): GuestTaskDao
    abstract fun guestGrowthSnapshotDao(): GuestGrowthSnapshotDao
    abstract fun guestBrandDealDao(): GuestBrandDealDao
    abstract fun guestFinanceEntryDao(): GuestFinanceEntryDao

    suspend fun clearAllGuestData() {
        withTransaction {
            guestIdeaDao().clearAll()
            guestScriptDao().clearAll()
            guestConversationDao().clearAll()
            guestPlannerItemDao().clearAll()
            guestTaskDao().clearAll()
            guestGrowthSnapshotDao().clearAll()
            guestBrandDealDao().clearAll()
            guestFinanceEntryDao().clearAll()
            guestProfileDao().clearAll()
        }
    }

    suspend fun countGuestRecords(): Int = withTransaction {
        guestIdeaDao().getAllOnce().size +
            guestScriptDao().getAllOnce().size +
            guestConversationDao().getAllOnce().size +
            guestPlannerItemDao().getAllOnce().size +
            guestTaskDao().getAllOnce().size +
            guestGrowthSnapshotDao().getAllOnce().size +
            guestBrandDealDao().getAllOnce().size +
            guestFinanceEntryDao().getAllOnce().size
    }

    suspend fun hasAnyGuestData(): Boolean {
        return withTransaction {
            guestProfileDao().getProfileOnce() != null ||
                guestIdeaDao().getAllOnce().isNotEmpty() ||
                guestScriptDao().getAllOnce().isNotEmpty() ||
                guestConversationDao().getAllOnce().isNotEmpty() ||
                guestPlannerItemDao().getAllOnce().isNotEmpty() ||
                guestTaskDao().getAllOnce().isNotEmpty() ||
                guestGrowthSnapshotDao().getAllOnce().isNotEmpty() ||
                guestBrandDealDao().getAllOnce().isNotEmpty() ||
                guestFinanceEntryDao().getAllOnce().isNotEmpty()
        }
    }

    companion object {
        private const val DATABASE_NAME = "influmanage_guest.db"

        @Volatile
        private var INSTANCE: InflumanageDatabase? = null

        fun getInstance(context: Context): InflumanageDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    InflumanageDatabase::class.java,
                    DATABASE_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}
