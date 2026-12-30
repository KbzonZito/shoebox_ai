package dev.martinvergara.shoebox.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.io.File
import java.security.KeyStore
import java.time.YearMonth
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class ThemeMode { System, Light, Dark }

/** Everything the app remembers, besides the key and the log. Money in millionths of a dollar. */
data class State(
    val hasKey: Boolean = false,
    val on: Set<Function> = emptySet(),
    val cap: Long = 1_000_000,
    val spent: Long = 0,
    /** Batch waiting for answers. */
    val batch: String? = null,
    val batchCount: Int = 0,
    val batchCost: Long = 0,
    val theme: ThemeMode = ThemeMode.System,
    val color: BoxColor = BoxColor.Yellow,
    val compact: Boolean = false,
)

@Serializable
data class LogEntry(val at: Long, val function: String, val sent: String, val images: Int = 0, val cost: Long = 0, val problem: String? = null, val count: Int = 1)

class Store private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("shoebox_ai", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val logFile = File(context.filesDir, "log.jsonl")
    private val _state = MutableStateFlow(read())
    val state: StateFlow<State> = _state
    /** Of requests under way, so that several at once can't go over the limit together. */
    private var reserved = 0L

    private fun month() = "spent_${YearMonth.now()}"

    private fun read() = State(
        hasKey = prefs.contains(KEY),
        on = prefs.getStringSet("on", null).orEmpty().mapNotNull { n -> Function.entries.firstOrNull { it.name == n } }.toSet(),
        cap = prefs.getLong("cap", 1_000_000),
        spent = prefs.getLong(month(), 0),
        batch = prefs.getString("batch", null),
        batchCount = prefs.getInt("batch_count", 0),
        batchCost = prefs.getLong("batch_cost", 0),
        theme = ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeMode.System,
        color = BoxColor.entries.firstOrNull { it.name == prefs.getString("color", null) } ?: BoxColor.Yellow,
        compact = prefs.getBoolean("compact", false),
    )

    fun refresh() {
        _state.value = read()
    }

    private fun edit(change: android.content.SharedPreferences.Editor.() -> Unit) {
        prefs.edit(commit = true) { change() }
        refresh()
    }

    fun turn(f: Function, on: Boolean) = edit { putStringSet("on", read().on.let { if (on) it + f else it - f }.map { it.name }.toSet()) }
    fun allOff() = edit { remove("on") }
    fun setCap(micros: Long) = edit { putLong("cap", micros) }
    fun setTheme(theme: ThemeMode) = edit { putString("theme", theme.name) }
    fun setColor(color: BoxColor) = edit { putString("color", color.name) }
    fun setCompact(on: Boolean) = edit { putBoolean("compact", on) }

    // --- The key: encrypted by one that never leaves the phone's security chip

    private fun secret(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build(),
            )
            generateKey()
        }
    }

    fun saveKey(key: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, secret()) }
        val out = cipher.iv + cipher.doFinal(key.toByteArray())
        edit { putString(KEY, Base64.encodeToString(out, Base64.NO_WRAP)) }
    }

    fun key(): String? = runCatching {
        val raw = Base64.decode(prefs.getString(KEY, null) ?: return null, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, raw, 0, 12)) }
        cipher.doFinal(raw, 12, raw.size - 12).decodeToString()
    }.getOrNull()

    fun deleteKey() {
        edit { remove(KEY) }
        runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS) }
    }

    // --- Money

    /** False when the most this could cost doesn't fit in what is left of the month. */
    @Synchronized
    fun reserve(most: Long): Boolean {
        val s = read()
        if (s.spent + s.batchCost + reserved + most > s.cap) return false
        reserved += most
        return true
    }

    @Synchronized
    fun settle(most: Long, real: Long) {
        reserved = (reserved - most).coerceAtLeast(0)
        if (real > 0) edit { putLong(month(), prefs.getLong(month(), 0) + real) } else refresh()
    }

    @Synchronized
    fun batchStarted(id: String, count: Int, cost: Long) = edit { putString("batch", id).putInt("batch_count", count).putLong("batch_cost", cost) }

    @Synchronized
    fun batchEnded(real: Long) = edit {
        remove("batch").remove("batch_count").remove("batch_cost")
        putLong(month(), prefs.getLong(month(), 0) + real)
    }

    // --- What was sent, word for word

    @Synchronized
    fun log(entry: LogEntry) {
        val lines = if (logFile.exists()) logFile.readLines().takeLast(LOG_MAX - 1) else emptyList()
        logFile.writeText((lines + json.encodeToString(entry)).joinToString("\n"))
    }

    @Synchronized
    fun entries(): List<LogEntry> =
        if (logFile.exists()) logFile.readLines().mapNotNull { runCatching { json.decodeFromString<LogEntry>(it) }.getOrNull() }.reversed() else emptyList()

    @Synchronized
    fun clearLog() {
        logFile.delete()
    }

    /** Test builds only: a server that stands in for Anthropic's. */
    var testServer: String?
        get() = if (BuildConfig.TESTABLE) prefs.getString("server", null) else null
        set(value) {
            if (BuildConfig.TESTABLE) edit { putString("server", value) }
        }

    companion object {
        private const val KEY = "key"
        private const val ALIAS = "claude_api_key"
        private const val LOG_MAX = 100

        @Volatile private var one: Store? = null
        fun get(context: Context): Store = one ?: synchronized(this) { one ?: Store(context.applicationContext).also { one = it } }
    }
}
