package com.titoodev.nexuscapsule.domain.repository

import com.titoodev.nexuscapsule.domain.model.CapsulePreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val preferences: Flow<CapsulePreferences>

    suspend fun updatePreferences(transform: (CapsulePreferences) -> CapsulePreferences)

    suspend fun setCapsuleEnabled(enabled: Boolean)

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun resetToDefaults()
}
