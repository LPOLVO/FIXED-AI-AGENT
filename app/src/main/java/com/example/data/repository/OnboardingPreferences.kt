package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.onboardingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "noor_onboarding_prefs"
)

class OnboardingPreferences(private val context: Context) {

    companion object {
        val KEY_HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    }

    val hasCompletedOnboardingFlow: Flow<Boolean> = context.onboardingDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            prefs[KEY_HAS_COMPLETED_ONBOARDING] ?: false
        }

    suspend fun hasCompletedOnboarding(): Boolean {
        return hasCompletedOnboardingFlow.first()
    }

    suspend fun setHasCompletedOnboarding(completed: Boolean) {
        context.onboardingDataStore.edit { prefs ->
            prefs[KEY_HAS_COMPLETED_ONBOARDING] = completed
        }
    }
}
