package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.CancelCorner
import com.example.domain.model.DiceFaceFont
import com.example.domain.model.DiceSkin
import com.example.domain.model.TabletopTheme
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rollcraft_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SKIN = stringPreferencesKey("selected_skin")
        val FACE_FONT = stringPreferencesKey("selected_face_font")
        val THEME = stringPreferencesKey("selected_theme")
        val PHYSICS_ENABLED = booleanPreferencesKey("physics_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val NARRATOR_ENABLED = booleanPreferencesKey("narrator_enabled")
        val CANCEL_CORNER = stringPreferencesKey("cancel_corner")
        val STACK_MODE = booleanPreferencesKey("stack_mode")
        val ACTIVE_SESSION_ID = longPreferencesKey("active_session_id")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            selectedSkin = DiceSkin.fromName(prefs[Keys.SKIN] ?: DiceSkin.OBSIDIAN_BRASS.name),
            selectedFaceFont = DiceFaceFont.fromName(prefs[Keys.FACE_FONT] ?: DiceFaceFont.CINZEL.name),
            selectedTheme = TabletopTheme.fromName(prefs[Keys.THEME] ?: TabletopTheme.SLATE_FELT.name),
            physicsEnabled = prefs[Keys.PHYSICS_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            narratorEnabled = prefs[Keys.NARRATOR_ENABLED] ?: true,
            cancelCorner = CancelCorner.fromName(prefs[Keys.CANCEL_CORNER] ?: CancelCorner.TOP_RIGHT.name),
            isStackMode = prefs[Keys.STACK_MODE] ?: false
        )
    }

    val activeSessionIdFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_SESSION_ID] ?: 1L
    }

    suspend fun setSkin(skin: DiceSkin) {
        context.dataStore.edit { it[Keys.SKIN] = skin.name }
    }

    suspend fun setFaceFont(font: DiceFaceFont) {
        context.dataStore.edit { it[Keys.FACE_FONT] = font.name }
    }

    suspend fun setTheme(theme: TabletopTheme) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setPhysicsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PHYSICS_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setNarratorEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NARRATOR_ENABLED] = enabled }
    }

    suspend fun setCancelCorner(corner: CancelCorner) {
        context.dataStore.edit { it[Keys.CANCEL_CORNER] = corner.name }
    }

    suspend fun setStackMode(stackMode: Boolean) {
        context.dataStore.edit { it[Keys.STACK_MODE] = stackMode }
    }

    suspend fun startNewSession(): Long {
        val nextId = System.currentTimeMillis()
        context.dataStore.edit { it[Keys.ACTIVE_SESSION_ID] = nextId }
        return nextId
    }
}
