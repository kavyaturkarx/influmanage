package com.example.data.repositories

import com.example.data.models.BrainMessage
import com.example.data.models.BrandDeal
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorProfile
import com.example.data.models.CreatorScript
import com.example.data.models.CreatorTask
import com.example.data.models.FinanceEntry
import com.example.data.models.GrowthSnapshot
import com.example.data.models.PlannerItem
import kotlinx.coroutines.flow.Flow

interface CreatorProfileDataSource {
    fun observeProfile(userId: String): Flow<CreatorProfile?>
    suspend fun createProfile(profile: CreatorProfile): Result<Unit>
    suspend fun updateProfile(profile: CreatorProfile): Result<Unit>
    suspend fun updateGoals(
        monthlyContentGoal: Long,
        monthlyFollowerGoal: Long,
        primaryObjective: String
    ): Result<Unit>
    suspend fun updateCurrency(currencyCode: String): Result<Unit>
    suspend fun deleteProfile(): Result<Unit>
}

interface IdeaDataSource {
    fun observeIdeas(userId: String): Flow<List<ContentIdea>>
    suspend fun saveIdea(idea: ContentIdea): Result<String>
    suspend fun updateIdea(ideaId: String, idea: ContentIdea): Result<Unit>
    suspend fun toggleFavorite(ideaId: String, favorite: Boolean): Result<Unit>
    suspend fun setQueuedForPlanner(ideaId: String, queued: Boolean, plannerNote: String): Result<Unit>
    suspend fun deleteIdea(ideaId: String): Result<Unit>
}

interface ScriptDataSource {
    fun observeScripts(userId: String): Flow<List<CreatorScript>>
    suspend fun createScript(script: CreatorScript): Result<String>
    suspend fun updateScript(scriptId: String, script: CreatorScript): Result<Unit>
    suspend fun toggleFavorite(scriptId: String, favorite: Boolean): Result<Unit>
    suspend fun duplicateScript(script: CreatorScript): Result<String>
    suspend fun deleteScript(scriptId: String): Result<Unit>
}

interface ConversationDataSource {
    fun observeMessages(userId: String): Flow<List<BrainMessage>>
    suspend fun addMessage(role: String, text: String): Result<String>
    suspend fun toggleSaved(messageId: String, saved: Boolean): Result<Unit>
    suspend fun deleteMessage(messageId: String): Result<Unit>
    suspend fun clearConversation(): Result<Unit>
}

interface PlannerDataSource {
    fun observePlannerItems(userId: String): Flow<List<PlannerItem>>
    suspend fun createItem(item: PlannerItem): Result<String>
    suspend fun updateItem(itemId: String, item: PlannerItem): Result<Unit>
    suspend fun updateStatus(itemId: String, status: String, disableReminder: Boolean = false): Result<Unit>
    suspend fun deleteItem(itemId: String): Result<Unit>
}

interface TaskDataSource {
    fun observeTasks(userId: String): Flow<List<CreatorTask>>
    suspend fun createTask(task: CreatorTask): Result<String>
    suspend fun toggleCompleted(taskId: String, completed: Boolean): Result<Unit>
    suspend fun deleteTask(taskId: String): Result<Unit>
}

interface GrowthDataSource {
    fun observeSnapshots(userId: String): Flow<List<GrowthSnapshot>>
    suspend fun saveSnapshot(snapshot: GrowthSnapshot): Result<String>
    suspend fun updateSnapshot(snapshotId: String, snapshot: GrowthSnapshot): Result<Unit>
    suspend fun deleteSnapshot(snapshotId: String): Result<Unit>
}

interface BrandDealDataSource {
    fun observeDeals(userId: String): Flow<List<BrandDeal>>
    suspend fun createDeal(deal: BrandDeal): Result<String>
    suspend fun updateDeal(dealId: String, deal: BrandDeal): Result<Unit>
    suspend fun updateStage(dealId: String, stage: String): Result<Unit>
    suspend fun recordPayment(dealId: String, newTotalReceived: Double, markPaid: Boolean): Result<Unit>
    suspend fun deleteDeal(dealId: String): Result<Unit>
}

interface FinanceDataSource {
    fun observeEntries(userId: String): Flow<List<FinanceEntry>>
    suspend fun createEntry(entry: FinanceEntry): Result<String>
    suspend fun updateEntry(entryId: String, entry: FinanceEntry): Result<Unit>
    suspend fun deleteEntry(entryId: String): Result<Unit>
}
