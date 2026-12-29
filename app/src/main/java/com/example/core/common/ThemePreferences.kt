package com.example.core.common

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.design.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.influmanageDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "influmanage_preferences"
)

enum class AppSessionMode {
    UNAUTHENTICATED,
    GUEST,
    AUTHENTICATED
}

data class AppPreferencesState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currencyCode: String = "INR",
    val goalRemindersEnabled: Boolean = true,
    val contentRemindersEnabled: Boolean = true,
    val dealRemindersEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean = true,
    val isGuestSession: Boolean = false,
    val guestOnboardingCompleted: Boolean = false,
    val guestAiUsageCount: Int = 0,
    val guestAiUsageLimit: Int = DEFAULT_GUEST_AI_LIMIT,
    val pendingGuestMigration: Boolean = false
)

const val DEFAULT_GUEST_AI_LIMIT = 10
const val GUEST_LOCAL_USER_ID = "local_guest_user"

class AppPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val GOAL_REMINDERS = booleanPreferencesKey("goal_reminders_enabled")
        val CONTENT_REMINDERS = booleanPreferencesKey("content_reminders_enabled")
        val DEAL_REMINDERS = booleanPreferencesKey("deal_reminders_enabled")
        val WEEKLY_SUMMARY = booleanPreferencesKey("weekly_summary_enabled")
        val IS_GUEST_SESSION = booleanPreferencesKey("is_guest_session")
        val GUEST_ONBOARDING_COMPLETED = booleanPreferencesKey("guest_onboarding_completed")
        val GUEST_AI_USAGE_COUNT = androidx.datastore.preferences.core.intPreferencesKey("guest_ai_usage_count")
        val GUEST_AI_USAGE_LIMIT = androidx.datastore.preferences.core.intPreferencesKey("guest_ai_usage_limit")
        val PENDING_GUEST_MIGRATION = booleanPreferencesKey("pending_guest_migration")
    }

    val preferences: Flow<AppPreferencesState> = context.influmanageDataStore.data.map { prefs ->
        AppPreferencesState(
            themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE]),
            currencyCode = prefs[Keys.CURRENCY_CODE]?.takeIf { it in SUPPORTED_CURRENCIES } ?: "INR",
            goalRemindersEnabled = prefs[Keys.GOAL_REMINDERS] ?: true,
            contentRemindersEnabled = prefs[Keys.CONTENT_REMINDERS] ?: true,
            dealRemindersEnabled = prefs[Keys.DEAL_REMINDERS] ?: true,
            weeklySummaryEnabled = prefs[Keys.WEEKLY_SUMMARY] ?: true,
            isGuestSession = prefs[Keys.IS_GUEST_SESSION] ?: false,
            guestOnboardingCompleted = prefs[Keys.GUEST_ONBOARDING_COMPLETED] ?: false,
            guestAiUsageCount = (prefs[Keys.GUEST_AI_USAGE_COUNT] ?: 0).coerceAtLeast(0),
            guestAiUsageLimit = (prefs[Keys.GUEST_AI_USAGE_LIMIT] ?: DEFAULT_GUEST_AI_LIMIT).coerceAtLeast(1),
            pendingGuestMigration = prefs[Keys.PENDING_GUEST_MIGRATION] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.influmanageDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setCurrencyCode(code: String) {
        val normalized = if (code in SUPPORTED_CURRENCIES) code else "INR"
        context.influmanageDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = normalized
        }
    }

    suspend fun setNotificationPreference(
        goalReminders: Boolean? = null,
        contentReminders: Boolean? = null,
        dealReminders: Boolean? = null,
        weeklySummary: Boolean? = null
    ) {
        context.influmanageDataStore.edit { prefs ->
            goalReminders?.let { prefs[Keys.GOAL_REMINDERS] = it }
            contentReminders?.let { prefs[Keys.CONTENT_REMINDERS] = it }
            dealReminders?.let { prefs[Keys.DEAL_REMINDERS] = it }
            weeklySummary?.let { prefs[Keys.WEEKLY_SUMMARY] = it }
        }
    }

    suspend fun startGuestSession() {
        context.influmanageDataStore.edit { prefs ->
            prefs[Keys.IS_GUEST_SESSION] = true
            prefs[Keys.PENDING_GUEST_MIGRATION] = false
        }
    }

    suspend fun setGuestOnboardingCompleted(completed: Boolean) {
        context.influmanageDataStore.edit { prefs ->
            prefs[Keys.GUEST_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun exitGuestSession(preserveData: Boolean = true) {
        context.influmanageDataStore.edit { prefs ->
            prefs[Keys.IS_GUEST_SESSION] = false
            prefs[Keys.PENDING_GUEST_MIGRATION] = false
            if (!preserveData) {
                prefs[Keys.GUEST_ONBOARDING_COMPLETED] = false
                prefs[Keys.GUEST_AI_USAGE_COUNT] = 0
            }
        }
    }

    suspend fun setPendingGuestMigration(pending: Boolean) {
        context.influmanageDataStore.edit { prefs ->
            prefs[Keys.PENDING_GUEST_MIGRATION] = pending
        }
    }

    suspend fun incrementGuestAiUsage() {
        context.influmanageDataStore.edit { prefs ->
            val current = (prefs[Keys.GUEST_AI_USAGE_COUNT] ?: 0).coerceAtLeast(0)
            prefs[Keys.GUEST_AI_USAGE_COUNT] = current + 1
        }
    }

    suspend fun resetGuestPreferencesAfterClearOrMigration() {
        context.influmanageDataStore.edit { prefs ->
            prefs[Keys.IS_GUEST_SESSION] = false
            prefs[Keys.GUEST_ONBOARDING_COMPLETED] = false
            prefs[Keys.GUEST_AI_USAGE_COUNT] = 0
            prefs[Keys.PENDING_GUEST_MIGRATION] = false
        }
    }

    companion object {
        val SUPPORTED_CURRENCIES = listOf("INR", "USD", "EUR", "GBP")
        fun currencySymbol(code: String): String = when (code) {
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            else -> "₹"
        }
    }
}
