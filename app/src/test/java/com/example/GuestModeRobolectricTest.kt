package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.AppPreferencesRepository
import com.example.core.common.GUEST_LOCAL_USER_ID
import com.example.data.local.InflumanageDatabase
import com.example.data.migration.MigrationDeduplicator
import com.example.data.models.BrandDeal
import com.example.data.models.ContentIdea
import com.example.data.models.CreatorProfile
import com.example.data.models.CreatorScript
import com.example.data.models.CreatorTask
import com.example.data.models.FinanceEntry
import com.example.data.models.GrowthSnapshot
import com.example.data.models.PlannerItem
import com.example.data.repositories.GuestBrandDealRepository
import com.example.data.repositories.GuestConversationRepository
import com.example.data.repositories.GuestCreatorProfileRepository
import com.example.data.repositories.GuestFinanceRepository
import com.example.data.repositories.GuestGrowthRepository
import com.example.data.repositories.GuestIdeaRepository
import com.example.data.repositories.GuestPlannerRepository
import com.example.data.repositories.GuestScriptRepository
import com.example.data.repositories.GuestTaskRepository
import com.example.feature.auth.EmailAuthHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuestModeRobolectricTest {

    private lateinit var context: Context
    private lateinit var dbName: String
    private lateinit var db: InflumanageDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbName = "test_guest_${UUID.randomUUID()}.db"
        db = Room.databaseBuilder(context, InflumanageDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        if (db.isOpen) {
            db.close()
        }
        context.deleteDatabase(dbName)
    }

    @Test
    fun `guest repositories persist all modules across database reopen`() = runTest {
        val profileRepo = GuestCreatorProfileRepository(db)
        val ideaRepo = GuestIdeaRepository(db)
        val scriptRepo = GuestScriptRepository(db)
        val conversationRepo = GuestConversationRepository(db)
        val plannerRepo = GuestPlannerRepository(db)
        val taskRepo = GuestTaskRepository(db)
        val growthRepo = GuestGrowthRepository(db)
        val dealRepo = GuestBrandDealRepository(db)
        val financeRepo = GuestFinanceRepository(db)

        assertTrue(
            profileRepo.createProfile(
                CreatorProfile(
                    fullName = "Aarav Mehta",
                    username = "@AaravCreates",
                    niche = "Tech",
                    preferredLanguage = "English",
                    mainPlatform = "YouTube",
                    otherPlatforms = listOf("Instagram", "LinkedIn", "YouTube"),
                    currencyCode = "USD"
                )
            ).isSuccess
        )

        val ideaId = ideaRepo.saveIdea(
            ContentIdea(
                title = "Camera Setup 2027",
                hook = "Stop overpaying for studio lighting",
                contentStructure = listOf("Hook, line & sinker", "Compare \"Budget\" vs Pro", "Final verdict"),
                favorite = true
            )
        ).getOrThrow()

        val scriptId = scriptRepo.createScript(
            CreatorScript(
                title = "Camera Setup Script",
                content = "One two three four five six",
                sourceIdeaId = ideaId
            )
        ).getOrThrow()

        val msgId = conversationRepo.addMessage("user", "Suggest 3 hooks for tech creators").getOrThrow()
        assertTrue(conversationRepo.toggleSaved(msgId, true).isSuccess)

        val plannerId = plannerRepo.createItem(
            PlannerItem(
                title = "Shoot Camera Video",
                scheduledDate = "2027-01-15",
                scheduledTime = "14:30",
                status = "Scripting",
                priority = "High",
                reminderEnabled = true,
                sourceIdeaId = ideaId,
                sourceScriptId = scriptId
            )
        ).getOrThrow()

        val taskId = taskRepo.createTask(
            CreatorTask(
                title = "Charge batteries",
                dueDate = "2027-01-14",
                linkedPlannerItemId = plannerId
            )
        ).getOrThrow()
        assertTrue(taskRepo.toggleCompleted(taskId, true).isSuccess)

        val growthId = growthRepo.saveSnapshot(
            GrowthSnapshot(
                platform = "YouTube",
                snapshotDate = "2027-01-01",
                followers = 12_500L,
                views = 450_000L,
                engagementRate = 6.4,
                postsCount = 18L
            )
        ).getOrThrow()

        val dealId = dealRepo.createDeal(
            BrandDeal(
                brandName = "LumaGear",
                dealAmount = 1500.0,
                amountReceived = 500.0,
                currencyCode = "USD",
                stage = "Contract"
            )
        ).getOrThrow()

        val financeId = financeRepo.createEntry(
            FinanceEntry(
                entryType = "Income",
                title = "LumaGear Deposit",
                amount = 500.0,
                currencyCode = "USD",
                entryDate = "2027-01-02",
                paymentStatus = "Received",
                linkedDealId = dealId
            )
        ).getOrThrow()

        assertTrue(db.hasAnyGuestData())
        assertEquals(8, db.countGuestRecords())

        // Simulate app restart by closing and reopening the same on-disk Room DB file.
        db.close()
        db = Room.databaseBuilder(context, InflumanageDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()

        val reloadedProfile = GuestCreatorProfileRepository(db).observeProfile(GUEST_LOCAL_USER_ID).first()
        assertNotNull(reloadedProfile)
        assertEquals("Aarav Mehta", reloadedProfile?.fullName)
        assertEquals("aaravcreates", reloadedProfile?.username)
        assertEquals(listOf("Instagram", "LinkedIn"), reloadedProfile?.otherPlatforms)
        assertEquals("USD", reloadedProfile?.currencyCode)

        val reloadedIdeas = GuestIdeaRepository(db).observeIdeas(GUEST_LOCAL_USER_ID).first()
        assertEquals(1, reloadedIdeas.size)
        assertEquals(ideaId, reloadedIdeas.first().id)
        assertEquals(
            listOf("Hook, line & sinker", "Compare \"Budget\" vs Pro", "Final verdict"),
            reloadedIdeas.first().contentStructure
        )
        assertTrue(reloadedIdeas.first().favorite)

        val reloadedScripts = GuestScriptRepository(db).observeScripts(GUEST_LOCAL_USER_ID).first()
        assertEquals(1, reloadedScripts.size)
        assertEquals(scriptId, reloadedScripts.first().id)
        assertEquals(6L, reloadedScripts.first().wordCount)

        val reloadedMsgs = GuestConversationRepository(db).observeMessages(GUEST_LOCAL_USER_ID).first()
        assertEquals(1, reloadedMsgs.size)
        assertTrue(reloadedMsgs.first().saved)

        val reloadedPlanner = GuestPlannerRepository(db).observePlannerItems(GUEST_LOCAL_USER_ID).first()
        assertEquals(1, reloadedPlanner.size)
        assertEquals(plannerId, reloadedPlanner.first().id)
        assertTrue(reloadedPlanner.first().reminderEnabled)

        val reloadedTasks = GuestTaskRepository(db).observeTasks(GUEST_LOCAL_USER_ID).first()
        assertEquals(1, reloadedTasks.size)
        assertTrue(reloadedTasks.first().completed)

        val reloadedGrowth = GuestGrowthRepository(db).observeSnapshots(GUEST_LOCAL_USER_ID).first()
        assertEquals(growthId, reloadedGrowth.first().id)
        assertEquals(12_500L, reloadedGrowth.first().followers)

        val reloadedDeals = GuestBrandDealRepository(db).observeDeals(GUEST_LOCAL_USER_ID).first()
        assertEquals(dealId, reloadedDeals.first().id)
        assertEquals(1000.0, reloadedDeals.first().pendingAmount, 0.001)

        val reloadedFinance = GuestFinanceRepository(db).observeEntries(GUEST_LOCAL_USER_ID).first()
        assertEquals(financeId, reloadedFinance.first().id)
        assertEquals(500.0, reloadedFinance.first().amount, 0.001)

        // Verify clearAllGuestData wipes every table.
        db.clearAllGuestData()
        assertFalse(db.hasAnyGuestData())
        assertEquals(0, db.countGuestRecords())
        assertNull(GuestCreatorProfileRepository(db).observeProfile(GUEST_LOCAL_USER_ID).first())
    }

    @Test
    fun `guest preferences track session onboarding ai usage and exit modes`() = runTest {
        val prefsRepo = AppPreferencesRepository(context)
        prefsRepo.resetGuestPreferencesAfterClearOrMigration()

        prefsRepo.startGuestSession()
        prefsRepo.setGuestOnboardingCompleted(true)
        prefsRepo.incrementGuestAiUsage()
        prefsRepo.incrementGuestAiUsage()
        prefsRepo.setPendingGuestMigration(true)

        val active = prefsRepo.preferences.first()
        assertTrue(active.isGuestSession)
        assertTrue(active.guestOnboardingCompleted)
        assertEquals(2, active.guestAiUsageCount)
        assertTrue(active.pendingGuestMigration)

        // Exit keeping local data preserves onboarding completion and AI counter.
        prefsRepo.exitGuestSession(preserveData = true)
        val exited = prefsRepo.preferences.first()
        assertFalse(exited.isGuestSession)
        assertFalse(exited.pendingGuestMigration)
        assertTrue(exited.guestOnboardingCompleted)
        assertEquals(2, exited.guestAiUsageCount)

        // Full reset after clear/migration clears all guest flags.
        prefsRepo.resetGuestPreferencesAfterClearOrMigration()
        val cleared = prefsRepo.preferences.first()
        assertFalse(cleared.isGuestSession)
        assertFalse(cleared.guestOnboardingCompleted)
        assertEquals(0, cleared.guestAiUsageCount)
    }

    @Test
    fun `migration deduplicator filters uploaded ids and validates firestore id format`() {
        val local = listOf("id-1", "id-2", "id-3")
        val existingRemote = setOf("id-1", "id-3")
        val missing = MigrationDeduplicator.filterMissing(local, existingRemote) { it }
        assertEquals(listOf("id-2"), missing)

        assertTrue(MigrationDeduplicator.isSafeFirestoreId(UUID.randomUUID().toString()))
        assertFalse(MigrationDeduplicator.isSafeFirestoreId(""))
        assertFalse(MigrationDeduplicator.isSafeFirestoreId("bad/id"))
        assertFalse(MigrationDeduplicator.isSafeFirestoreId("id with space"))
        assertFalse(MigrationDeduplicator.isSafeFirestoreId("a".repeat(129)))
    }

    @Test
    fun `email auth validator rejects invalid inputs and accepts valid credentials`() {
        assertNotNull(EmailAuthHelper.validateInputs("", "secret123", isSignUp = true))
        assertNotNull(EmailAuthHelper.validateInputs("not-an-email", "secret123", isSignUp = true))
        assertNotNull(EmailAuthHelper.validateInputs("creator@example.com", "", isSignUp = false))
        assertNotNull(EmailAuthHelper.validateInputs("creator@example.com", "12345", isSignUp = true))
        assertNull(EmailAuthHelper.validateInputs("creator@example.com", "12345", isSignUp = false))
        assertNull(EmailAuthHelper.validateInputs("  creator@example.com  ", "securePass1", isSignUp = true))
    }
}
