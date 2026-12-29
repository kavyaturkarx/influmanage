package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GuestProfileDao {
    @Query("SELECT * FROM guest_profile WHERE id = :id LIMIT 1")
    fun observeProfile(id: String = GuestProfileEntity.GUEST_PROFILE_ID): Flow<GuestProfileEntity?>

    @Query("SELECT * FROM guest_profile WHERE id = :id LIMIT 1")
    suspend fun getProfileOnce(id: String = GuestProfileEntity.GUEST_PROFILE_ID): GuestProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: GuestProfileEntity)

    @Query("UPDATE guest_profile SET monthlyContentGoal = :contentGoal, monthlyFollowerGoal = :followerGoal, primaryObjective = :objective, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateGoals(
        contentGoal: Long,
        followerGoal: Long,
        objective: String,
        updatedAt: Long,
        id: String = GuestProfileEntity.GUEST_PROFILE_ID
    )

    @Query("UPDATE guest_profile SET currencyCode = :currencyCode, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateCurrency(
        currencyCode: String,
        updatedAt: Long,
        id: String = GuestProfileEntity.GUEST_PROFILE_ID
    )

    @Query("DELETE FROM guest_profile")
    suspend fun clearAll()
}

@Dao
interface GuestIdeaDao {
    @Query("SELECT * FROM guest_ideas ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<GuestIdeaEntity>>

    @Query("SELECT * FROM guest_ideas ORDER BY updatedAtMillis DESC")
    suspend fun getAllOnce(): List<GuestIdeaEntity>

    @Query("SELECT * FROM guest_ideas WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GuestIdeaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GuestIdeaEntity)

    @Query("UPDATE guest_ideas SET favorite = :favorite, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateFavorite(id: String, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE guest_ideas SET queuedForPlanner = :queued, plannerNote = :note, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateQueued(id: String, queued: Boolean, note: String, updatedAt: Long)

    @Query("DELETE FROM guest_ideas WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM guest_ideas")
    suspend fun clearAll()
}

@Dao
interface GuestScriptDao {
    @Query("SELECT * FROM guest_scripts ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<GuestScriptEntity>>

    @Query("SELECT * FROM guest_scripts ORDER BY updatedAtMillis DESC")
    suspend fun getAllOnce(): List<GuestScriptEntity>

    @Query("SELECT * FROM guest_scripts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GuestScriptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GuestScriptEntity)

    @Query("UPDATE guest_scripts SET favorite = :favorite, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateFavorite(id: String, favorite: Boolean, updatedAt: Long)

    @Query("DELETE FROM guest_scripts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM guest_scripts")
    suspend fun clearAll()
}

@Dao
interface GuestConversationDao {
    @Query("SELECT * FROM guest_conversations ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<GuestConversationEntity>>

    @Query("SELECT * FROM guest_conversations ORDER BY createdAtMillis ASC")
    suspend fun getAllOnce(): List<GuestConversationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GuestConversationEntity)

    @Query("UPDATE guest_conversations SET saved = :saved, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateSaved(id: String, saved: Boolean, updatedAt: Long)

    @Query("DELETE FROM guest_conversations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM guest_conversations")
    suspend fun clearAll()
}

@Dao
interface GuestPlannerItemDao {
    @Query("SELECT * FROM guest_planner_items ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<GuestPlannerItemEntity>>

    @Query("SELECT * FROM guest_planner_items ORDER BY updatedAtMillis DESC")
    suspend fun getAllOnce(): List<GuestPlannerItemEntity>

    @Query("SELECT * FROM guest_planner_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GuestPlannerItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GuestPlannerItemEntity)

    @Query("UPDATE guest_planner_items SET status = :status, reminderEnabled = CASE WHEN :disableReminder THEN 0 ELSE reminderEnabled END, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, disableReminder: Boolean, updatedAt: Long)

    @Query("DELETE FROM guest_planner_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM guest_planner_items")
    suspend fun clearAll()
}

@Dao
interface GuestTaskDao {
    @Query("SELECT * FROM guest_tasks ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<GuestTaskEntity>>

    @Query("SELECT * FROM guest_tasks ORDER BY updatedAtMillis DESC")
    suspend fun getAllOnce(): List<GuestTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GuestTaskEntity)

    @Query("UPDATE guest_tasks SET completed = :completed, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateCompleted(id: String, completed: Boolean, updatedAt: Long)

    @Query("DELETE FROM guest_tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM guest_tasks")
    suspend fun clearAll()
}

@Dao
interface GuestGrowthSnapshotDao {
    @Query("SELECT * FROM guest_growth_snapshots ORDER BY snapshotDate DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<GuestGrowthSnapshotEntity>>

    @Query("SELECT * FROM guest_growth_snapshots ORDER BY snapshotDate DESC, updatedAtMillis DESC")
    suspend fun getAllOnce(): List<GuestGrowthSnapshotEntity>

    @Query("SELECT * FROM guest_growth_snapshots WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GuestGrowthSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GuestGrowthSnapshotEntity)

    @Query("DELETE FROM guest_growth_snapshots WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM guest_growth_snapshots")
    suspend fun clearAll()
}

@Dao
interface GuestBrandDealDao {
    @Query("SELECT * FROM guest_brand_deals ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<GuestBrandDealEntity>>

    @Query("SELECT * FROM guest_brand_deals ORDER BY updatedAtMillis DESC")
    suspend fun getAllOnce(): List<GuestBrandDealEntity>

    @Query("SELECT * FROM guest_brand_deals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GuestBrandDealEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GuestBrandDealEntity)

    @Query("UPDATE guest_brand_deals SET stage = :stage, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateStage(id: String, stage: String, updatedAt: Long)

    @Query("UPDATE guest_brand_deals SET amountReceived = :amountReceived, stage = CASE WHEN :markPaid THEN 'Paid' ELSE stage END, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updatePayment(id: String, amountReceived: Double, markPaid: Boolean, updatedAt: Long)

    @Query("DELETE FROM guest_brand_deals WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM guest_brand_deals")
    suspend fun clearAll()
}

@Dao
interface GuestFinanceEntryDao {
    @Query("SELECT * FROM guest_finance_entries ORDER BY entryDate DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<GuestFinanceEntryEntity>>

    @Query("SELECT * FROM guest_finance_entries ORDER BY entryDate DESC, updatedAtMillis DESC")
    suspend fun getAllOnce(): List<GuestFinanceEntryEntity>

    @Query("SELECT * FROM guest_finance_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GuestFinanceEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GuestFinanceEntryEntity)

    @Query("DELETE FROM guest_finance_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM guest_finance_entries")
    suspend fun clearAll()
}
