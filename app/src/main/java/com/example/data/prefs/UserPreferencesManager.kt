package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.util.SecurityCryptoUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bardashtyar_prefs")

enum class UserRole(val persianTitle: String, val canViewPrivateOwners: Boolean, val canDeleteRecords: Boolean) {
    SURVEYOR("برداشتکار", canViewPrivateOwners = false, canDeleteRecords = true),
    SUPERVISOR("ناظر پروژه", canViewPrivateOwners = true, canDeleteRecords = false),
    SITE_MANAGER("سرپرست کارگاه", canViewPrivateOwners = true, canDeleteRecords = true),
    ADMIN("مدیر سامانه", canViewPrivateOwners = true, canDeleteRecords = true)
}

data class UserSettingsState(
    val surveyorName: String = "برداشتکار میدانی",
    val companyName: String = "شرکت مهندسی شبکه گاز",
    val userRole: UserRole = UserRole.ADMIN,
    val activeProjectId: Long = 0L,
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false,
    val ownerPrivacyMode: Boolean = true,
    val persianDigitsInExcel: Boolean = true,
    val autoSaveSketch: Boolean = true
)

class UserPreferencesManager(private val context: Context) {

    private object Keys {
        val SURVEYOR_NAME = stringPreferencesKey("surveyor_name")
        val COMPANY_NAME = stringPreferencesKey("company_name")
        val USER_ROLE = stringPreferencesKey("user_role")
        val ACTIVE_PROJECT_ID = longPreferencesKey("active_project_id")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val OWNER_PRIVACY_MODE = booleanPreferencesKey("owner_privacy_mode")
        val PERSIAN_DIGITS_EXCEL = booleanPreferencesKey("persian_digits_excel")
        val AUTO_SAVE_SKETCH = booleanPreferencesKey("auto_save_sketch")
    }

    val settingsFlow: Flow<UserSettingsState> = context.dataStore.data.map { prefs ->
        val roleName = prefs[Keys.USER_ROLE] ?: UserRole.ADMIN.name
        val role = runCatching { UserRole.valueOf(roleName) }.getOrDefault(UserRole.ADMIN)
        UserSettingsState(
            surveyorName = prefs[Keys.SURVEYOR_NAME] ?: "برداشتکار میدانی",
            companyName = prefs[Keys.COMPANY_NAME] ?: "شرکت مهندسی شبکه گاز",
            userRole = role,
            activeProjectId = prefs[Keys.ACTIVE_PROJECT_ID] ?: 0L,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            ownerPrivacyMode = prefs[Keys.OWNER_PRIVACY_MODE] ?: true,
            persianDigitsInExcel = prefs[Keys.PERSIAN_DIGITS_EXCEL] ?: true,
            autoSaveSketch = prefs[Keys.AUTO_SAVE_SKETCH] ?: true
        )
    }

    suspend fun updateSurveyorProfile(name: String, company: String, role: UserRole) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SURVEYOR_NAME] = name.trim().ifEmpty { "برداشتکار میدانی" }
            prefs[Keys.COMPANY_NAME] = company.trim().ifEmpty { "شرکت مهندسی شبکه گاز" }
            prefs[Keys.USER_ROLE] = role.name
        }
    }

    suspend fun setActiveProjectId(projectId: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PROJECT_ID] = projectId
        }
    }

    suspend fun setPinLock(enabled: Boolean, rawPin: String?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LOCK_ENABLED] = enabled
            if (!rawPin.isNullOrBlank()) {
                val salt = SecurityCryptoUtils.generateSaltBase64()
                prefs[Keys.PIN_SALT] = salt
                prefs[Keys.PIN_HASH] = SecurityCryptoUtils.hashPin(rawPin, salt)
            } else if (!enabled) {
                prefs[Keys.PIN_HASH] = ""
                prefs[Keys.PIN_SALT] = ""
                prefs[Keys.BIOMETRIC_ENABLED] = false
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setOwnerPrivacyMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OWNER_PRIVACY_MODE] = enabled
        }
    }

    suspend fun setPersianDigitsInExcel(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PERSIAN_DIGITS_EXCEL] = enabled
        }
    }

    suspend fun setAutoSaveSketch(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_SAVE_SKETCH] = enabled
        }
    }
}
