package com.titoodev.nexuscapsule.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.titoodev.nexuscapsule.domain.model.AnimationPreferences
import com.titoodev.nexuscapsule.domain.model.AppearancePreferences
import com.titoodev.nexuscapsule.domain.model.BehaviorPreferences
import com.titoodev.nexuscapsule.domain.model.CapsulePreferences
import com.titoodev.nexuscapsule.domain.model.ColorPreferences
import com.titoodev.nexuscapsule.domain.model.GestureAction
import com.titoodev.nexuscapsule.domain.model.GestureType
import com.titoodev.nexuscapsule.domain.model.NotificationFilterPreferences
import com.titoodev.nexuscapsule.domain.model.ShortcutItem
import com.titoodev.nexuscapsule.domain.model.WidgetConfig
import com.titoodev.nexuscapsule.domain.model.defaultGestureMappings
import com.titoodev.nexuscapsule.domain.model.defaultShortcuts
import com.titoodev.nexuscapsule.domain.model.defaultWidgets
import com.titoodev.nexuscapsule.domain.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.IOException

val android.content.Context.nexusCapsuleDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nexus_capsule_preferences"
)

class DataStorePreferencesRepository(
    private val dataStore: DataStore<Preferences>,
    private val json: Json = DefaultJson,
    private val repoScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : PreferencesRepository {

    private val inMemoryState = MutableStateFlow(CapsulePreferences())
    @Volatile
    private var isInitialized = false

    init {
        repoScope.launch {
            dataStore.data
                .catch { exception ->
                    if (exception is IOException) {
                        emit(emptyPreferences())
                    } else {
                        throw exception
                    }
                }
                .map { prefs -> mapFromPreferences(prefs) }
                .collectLatest { diskPrefs ->
                    if (!isInitialized) {
                        inMemoryState.value = diskPrefs
                        isInitialized = true
                    }
                }
        }
    }

    override val preferences: Flow<CapsulePreferences> = inMemoryState.asStateFlow()

    override suspend fun updatePreferences(transform: (CapsulePreferences) -> CapsulePreferences) {
        isInitialized = true
        val current = inMemoryState.value
        val updated = transform(current)
        inMemoryState.value = updated

        repoScope.launch {
            runCatching {
                dataStore.edit { mutablePrefs ->
                    writeToPreferences(mutablePrefs, updated)
                }
            }
        }
    }

    override suspend fun setCapsuleEnabled(enabled: Boolean) {
        updatePreferences { it.copy(capsuleEnabled = enabled) }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        updatePreferences { it.copy(onboardingCompleted = completed) }
    }

    override suspend fun resetToDefaults() {
        isInitialized = true
        val defaults = CapsulePreferences()
        inMemoryState.value = defaults
        repoScope.launch {
            runCatching {
                dataStore.edit { prefs ->
                    prefs.clear()
                    writeToPreferences(prefs, defaults)
                }
            }
        }
    }

    private fun mapFromPreferences(prefs: Preferences): CapsulePreferences {
        return CapsulePreferences(
            capsuleEnabled = prefs[Keys.CAPSULE_ENABLED] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            appearance = decodeOrDefault(prefs[Keys.APPEARANCE_JSON]) { AppearancePreferences() },
            colors = decodeOrDefault(prefs[Keys.COLORS_JSON]) { ColorPreferences() },
            animations = decodeOrDefault(prefs[Keys.ANIMATIONS_JSON]) { AnimationPreferences() },
            notifications = decodeOrDefault(prefs[Keys.NOTIFICATIONS_JSON]) { NotificationFilterPreferences() },
            behavior = decodeOrDefault(prefs[Keys.BEHAVIOR_JSON]) { BehaviorPreferences() },
            gestureMappings = decodeOrDefault(prefs[Keys.GESTURES_JSON]) { defaultGestureMappings() },
            shortcuts = decodeOrDefault(prefs[Keys.SHORTCUTS_JSON]) { defaultShortcuts() },
            widgets = decodeOrDefault(prefs[Keys.WIDGETS_JSON]) { defaultWidgets() }
        )
    }

    private fun writeToPreferences(
        mutablePrefs: MutablePreferences,
        value: CapsulePreferences
    ) {
        mutablePrefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
        mutablePrefs[Keys.CAPSULE_ENABLED] = value.capsuleEnabled
        mutablePrefs[Keys.ONBOARDING_COMPLETED] = value.onboardingCompleted
        mutablePrefs[Keys.APPEARANCE_JSON] = json.encodeToString(value.appearance)
        mutablePrefs[Keys.COLORS_JSON] = json.encodeToString(value.colors)
        mutablePrefs[Keys.ANIMATIONS_JSON] = json.encodeToString(value.animations)
        mutablePrefs[Keys.NOTIFICATIONS_JSON] = json.encodeToString(value.notifications)
        mutablePrefs[Keys.BEHAVIOR_JSON] = json.encodeToString(value.behavior)
        mutablePrefs[Keys.GESTURES_JSON] = json.encodeToString<Map<GestureType, GestureAction>>(value.gestureMappings)
        mutablePrefs[Keys.SHORTCUTS_JSON] = json.encodeToString<List<ShortcutItem>>(value.shortcuts)
        mutablePrefs[Keys.WIDGETS_JSON] = json.encodeToString<List<WidgetConfig>>(value.widgets)
    }

    private inline fun <reified T> decodeOrDefault(
        rawJson: String?,
        defaultProvider: () -> T
    ): T {
        if (rawJson.isNullOrBlank()) return defaultProvider()
        return runCatching { json.decodeFromString<T>(rawJson) }
            .getOrElse { defaultProvider() }
    }

    private object Keys {
        val SCHEMA_VERSION = intPreferencesKey("schema_version")
        val CAPSULE_ENABLED = booleanPreferencesKey("capsule_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val APPEARANCE_JSON = stringPreferencesKey("appearance_json")
        val COLORS_JSON = stringPreferencesKey("colors_json")
        val ANIMATIONS_JSON = stringPreferencesKey("animations_json")
        val NOTIFICATIONS_JSON = stringPreferencesKey("notifications_json")
        val BEHAVIOR_JSON = stringPreferencesKey("behavior_json")
        val GESTURES_JSON = stringPreferencesKey("gestures_json")
        val SHORTCUTS_JSON = stringPreferencesKey("shortcuts_json")
        val WIDGETS_JSON = stringPreferencesKey("widgets_json")
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1

        val DefaultJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
