package com.fahad.photojournal.data.settings

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** إعدادات التطبيق + التحقق من رمز الدخول. */
interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setReminder(enabled: Boolean)
    suspend fun setReminderTime(hour: Int, minute: Int)
    suspend fun setLockType(type: LockType)
    suspend fun setHideInRecents(hide: Boolean)

    /** يحفظ رمزاً جديداً (٤–٨ أرقام). الرمز لا يُخزَّن نصاً أبداً. */
    suspend fun setPin(pin: String)
    suspend fun hasPin(): Boolean
    suspend fun verifyPin(pin: String): Boolean
    suspend fun clearPin()
}

@Singleton
class DataStoreSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[KEY_THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            reminderEnabled = prefs[KEY_REMINDER_ENABLED] ?: false,
            reminderHour = prefs[KEY_REMINDER_HOUR] ?: 16,
            reminderMinute = prefs[KEY_REMINDER_MINUTE] ?: 0,
            lockType = prefs[KEY_LOCK_TYPE]?.let { runCatching { LockType.valueOf(it) }.getOrNull() }
                ?: LockType.NONE,
            hideInRecents = prefs[KEY_HIDE_RECENTS] ?: true,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME] = mode.name }
    }

    override suspend fun setReminder(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REMINDER_ENABLED] = enabled }
    }

    override suspend fun setReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[KEY_REMINDER_HOUR] = hour
            it[KEY_REMINDER_MINUTE] = minute
        }
    }

    override suspend fun setLockType(type: LockType) {
        context.dataStore.edit { it[KEY_LOCK_TYPE] = type.name }
    }

    override suspend fun setHideInRecents(hide: Boolean) {
        context.dataStore.edit { it[KEY_HIDE_RECENTS] = hide }
    }

    override suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        // ١٢٠ ألف دورة PBKDF2 تحبس الخيط الرئيسي ثوانٍ؛ تُنفَّذ على خيط حسابي
        val hash = withContext(Dispatchers.Default) { hash(pin, salt) }
        context.dataStore.edit {
            it[KEY_PIN_SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            it[KEY_PIN_HASH] = Base64.encodeToString(hash, Base64.NO_WRAP)
        }
    }

    override suspend fun hasPin(): Boolean {
        // قراءة لا كتابة: كان edit يُعيد كتابة الملف بأكمله لمجرد السؤال
        return context.dataStore.data.first()[KEY_PIN_HASH] != null
    }

    override suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[KEY_PIN_SALT]?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        val expected = prefs[KEY_PIN_HASH]?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        return withContext(Dispatchers.Default) { hash(pin, salt) }.contentEquals(expected)
    }

    override suspend fun clearPin() {
        context.dataStore.edit {
            it.remove(KEY_PIN_SALT)
            it.remove(KEY_PIN_HASH)
        }
    }

    /** PBKDF2-SHA256 بعدد دورات معقول لهاتف: تخزين آمن بلا مفاتيح خارجية. */
    private fun hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
    }

    private companion object {
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val KEY_REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val KEY_REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val KEY_LOCK_TYPE = stringPreferencesKey("lock_type")
        val KEY_HIDE_RECENTS = booleanPreferencesKey("hide_in_recents")
        val KEY_PIN_SALT = stringPreferencesKey("pin_salt")
        val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        const val ITERATIONS = 120_000
    }
}
