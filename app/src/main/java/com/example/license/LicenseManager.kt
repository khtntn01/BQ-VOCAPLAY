package com.example.license

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil

data class LicenseState(
    val status: String = LicenseManager.STATUS_TRIAL,
    val licenseKey: String = "",
    val customerName: String = "",
    val contact: String = "",
    val days: Int = 0,
    val expiresAt: String = "",
    val expiresAtMs: Long = 0L,
    val activatedAt: String = "",
    val lastCheckedAt: String = "",
    val hwid: String = "",
    val lastMessage: String = "",
    val trialStartedAt: String = "",
    val trialStartedAtMs: Long = 0L,
    val trialExpiresAt: String = "",
    val trialExpiresAtMs: Long = 0L,
    val maxSeenNowMs: Long = 0L,
    val trialSyncedWithServer: Boolean = false
) {
    private val effectiveNowMs: Long
        get() = maxOf(System.currentTimeMillis(), maxSeenNowMs)

    val effectiveStatus: String
        get() = when (status) {
            LicenseManager.STATUS_ACTIVE -> {
                if (expiresAtMs > 0L && effectiveNowMs > expiresAtMs) {
                    LicenseManager.STATUS_EXPIRED
                } else {
                    LicenseManager.STATUS_ACTIVE
                }
            }
            LicenseManager.STATUS_BLOCKED,
            LicenseManager.STATUS_EXPIRED,
            LicenseManager.STATUS_WRONG_DEVICE -> status
            LicenseManager.STATUS_TRIAL_EXPIRED -> LicenseManager.STATUS_TRIAL_EXPIRED
            else -> {
                if (trialExpiresAtMs > 0L && effectiveNowMs > trialExpiresAtMs) {
                    LicenseManager.STATUS_TRIAL_EXPIRED
                } else {
                    LicenseManager.STATUS_TRIAL
                }
            }
        }

    val isActiveLicense: Boolean
        get() = effectiveStatus == LicenseManager.STATUS_ACTIVE

    val hasFullAccess: Boolean
        get() = effectiveStatus == LicenseManager.STATUS_ACTIVE || effectiveStatus == LicenseManager.STATUS_TRIAL

    val trialDaysRemaining: Int
        get() {
            if (effectiveStatus != LicenseManager.STATUS_TRIAL || trialExpiresAtMs <= 0L) return 0
            val diff = trialExpiresAtMs - effectiveNowMs
            return if (diff > 0L) ceil(diff / 86_400_000.0).toInt().coerceIn(0, LicenseManager.TRIAL_DAYS) else 0
        }
}

object LicenseManager {
    const val DEFAULT_LICENSE_API_URL = "https://script.google.com/macros/s/AKfycbzPX3uPot3vls2nwJV0ap5cL2o1oTz87SA_K_YnBda92A4w9rYDv2DZBq4YS3Pc7bpc/exec"
    const val TRIAL_DAYS = 30
    val ALLOWED_EXPIRED_TABS = setOf("grammar", "ai", "settings")

    const val STATUS_UNACTIVATED = "unactivated"
    const val STATUS_TRIAL = "trial"
    const val STATUS_TRIAL_EXPIRED = "trial_expired"
    const val STATUS_ACTIVE = "active"
    const val STATUS_EXPIRED = "expired"
    const val STATUS_BLOCKED = "blocked"
    const val STATUS_WRONG_DEVICE = "wrong_device"

    const val PAYMENT_OWNER = "BUI HOANG THUAN"
    const val PAYMENT_ACCOUNT = "8856390841"
    const val PAYMENT_BANK = "BIDV - PGD Sông Công"

    private const val PREFS = "bq_license_prefs"
    private const val K_STATUS = "status"
    private const val K_KEY = "license_key"
    private const val K_NAME = "customer_name"
    private const val K_CONTACT = "contact"
    private const val K_DAYS = "days"
    private const val K_EXPIRES = "expires_at"
    private const val K_EXPIRES_MS = "expires_at_ms"
    private const val K_ACTIVATED = "activated_at"
    private const val K_CHECKED = "last_checked_at"
    private const val K_MSG = "last_message"
    private const val K_TRIAL_START = "trial_started_at"
    private const val K_TRIAL_START_MS = "trial_started_at_ms"
    private const val K_TRIAL_EXP = "trial_expires_at"
    private const val K_TRIAL_EXP_MS = "trial_expires_at_ms"
    private const val K_MAX_SEEN_MS = "max_seen_now_ms"
    private const val K_TRIAL_SYNCED = "trial_synced_with_server"
    private const val K_LAST_ONLINE_SYNC_MS = "last_online_sync_ms"
    private const val K_FALLBACK_UUID = "fallback_device_uuid"

    private val _stateFlow = MutableStateFlow(LicenseState())
    val stateFlow: StateFlow<LicenseState> = _stateFlow.asStateFlow()

    private fun fmtMs(ms: Long): String {
        return SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date(ms))
    }

    @SuppressLint("HardwareIds")
    fun getDeviceHwid(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val androidId = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        } catch (_: Exception) { "" }

        val rawSeed = if (androidId.isNotBlank() && androidId != "9774d56d682e549c") {
            "BQVP-ANDROID|$androidId|${context.packageName}"
        } else {
            val saved = prefs.getString(K_FALLBACK_UUID, null)
                ?: UUID.randomUUID().toString().also {
                    prefs.edit().putString(K_FALLBACK_UUID, it).apply()
                }
            "BQVP-ANDROID-UUID|$saved"
        }

        val hex = MessageDigest.getInstance("SHA-256")
            .digest(rawSeed.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02X".format(it) }
            .take(12)
        return "BQ-AND-${hex.substring(0, 4)}-${hex.substring(4, 8)}-${hex.substring(8, 12)}"
    }

    fun getServerUrl(context: Context): String = DEFAULT_LICENSE_API_URL.trim()

    fun ensureTrialInitialized(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val maxSeen = maxOf(p.getLong(K_MAX_SEEN_MS, 0L), now)
        val ed = p.edit().putLong(K_MAX_SEEN_MS, maxSeen)
        if (p.getLong(K_TRIAL_EXP_MS, 0L) <= 0L) {
            val exp = now + TRIAL_DAYS * 86_400_000L
            ed.putLong(K_TRIAL_START_MS, now)
            ed.putString(K_TRIAL_START, fmtMs(now))
            ed.putLong(K_TRIAL_EXP_MS, exp)
            ed.putString(K_TRIAL_EXP, fmtMs(exp))
            if (p.getString(K_STATUS, "").isNullOrBlank() || p.getString(K_STATUS, "") == STATUS_UNACTIVATED) {
                ed.putString(K_STATUS, STATUS_TRIAL)
            }
        }
        ed.apply()
    }

    fun loadState(context: Context): LicenseState {
        ensureTrialInitialized(context)
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val state = LicenseState(
            status = p.getString(K_STATUS, STATUS_TRIAL) ?: STATUS_TRIAL,
            licenseKey = p.getString(K_KEY, "") ?: "",
            customerName = p.getString(K_NAME, "") ?: "",
            contact = p.getString(K_CONTACT, "") ?: "",
            days = p.getInt(K_DAYS, 0),
            expiresAt = p.getString(K_EXPIRES, "") ?: "",
            expiresAtMs = p.getLong(K_EXPIRES_MS, 0L),
            activatedAt = p.getString(K_ACTIVATED, "") ?: "",
            lastCheckedAt = p.getString(K_CHECKED, "") ?: "",
            hwid = getDeviceHwid(context),
            lastMessage = p.getString(K_MSG, "") ?: "",
            trialStartedAt = p.getString(K_TRIAL_START, "") ?: "",
            trialStartedAtMs = p.getLong(K_TRIAL_START_MS, 0L),
            trialExpiresAt = p.getString(K_TRIAL_EXP, "") ?: "",
            trialExpiresAtMs = p.getLong(K_TRIAL_EXP_MS, 0L),
            maxSeenNowMs = p.getLong(K_MAX_SEEN_MS, 0L),
            trialSyncedWithServer = p.getBoolean(K_TRIAL_SYNCED, false)
        )
        _stateFlow.value = state
        return state
    }

    fun hasFullAccess(context: Context): Boolean = loadState(context).hasFullAccess

    fun isTabAllowed(context: Context, route: String): Boolean {
        return route in ALLOWED_EXPIRED_TABS || hasFullAccess(context)
    }

    private fun saveFromLicenseJson(context: Context, json: JSONObject, fallbackKey: String) {
        val ok = json.optBoolean("ok", false)
        val status = json.optString("status", if (ok) STATUS_ACTIVE else STATUS_TRIAL)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val p = prefs.edit()
        p.putString(K_STATUS, status)
        p.putString(K_KEY, json.optString("key", fallbackKey).trim().uppercase())
        if (json.has("customerName")) p.putString(K_NAME, json.optString("customerName"))
        if (json.has("contact")) p.putString(K_CONTACT, json.optString("contact"))
        if (json.has("days")) p.putInt(K_DAYS, json.optInt("days", 0))
        if (json.has("expiresAt")) p.putString(K_EXPIRES, json.optString("expiresAt"))
        if (json.has("expiresAtMs")) p.putLong(K_EXPIRES_MS, json.optLong("expiresAtMs", 0L))
        if (json.has("activatedAt")) p.putString(K_ACTIVATED, json.optString("activatedAt"))
        if (json.has("checkedAt")) p.putString(K_CHECKED, json.optString("checkedAt"))
        val serverNow = json.optLong("serverNowMs", 0L)
        if (serverNow > 0L) {
            p.putLong(K_MAX_SEEN_MS, maxOf(prefs.getLong(K_MAX_SEEN_MS, 0L), serverNow, System.currentTimeMillis()))
        }
        p.putString(K_MSG, json.optString("message", ""))
        p.apply()
        loadState(context)
    }

    private fun saveFromTrialJson(context: Context, json: JSONObject) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val curStatus = prefs.getString(K_STATUS, STATUS_TRIAL) ?: STATUS_TRIAL
        val p = prefs.edit()
        val serverNow = json.optLong("serverNowMs", System.currentTimeMillis())
        val startMs = json.optLong("trialStartedAtMs", prefs.getLong(K_TRIAL_START_MS, serverNow))
        val expMs = json.optLong("trialExpiresAtMs", prefs.getLong(K_TRIAL_EXP_MS, serverNow + TRIAL_DAYS * 86_400_000L))
        p.putLong(K_TRIAL_START_MS, startMs)
        p.putString(K_TRIAL_START, json.optString("trialStartedAt", fmtMs(startMs)))
        p.putLong(K_TRIAL_EXP_MS, expMs)
        p.putString(K_TRIAL_EXP, json.optString("trialExpiresAt", fmtMs(expMs)))
        p.putLong(K_MAX_SEEN_MS, maxOf(prefs.getLong(K_MAX_SEEN_MS, 0L), serverNow, System.currentTimeMillis()))
        p.putBoolean(K_TRIAL_SYNCED, true)
        p.putLong(K_LAST_ONLINE_SYNC_MS, System.currentTimeMillis())
        // Do not overwrite an active paid license
        if (curStatus != STATUS_ACTIVE) {
            val expired = json.optString("status") == STATUS_TRIAL_EXPIRED || serverNow > expMs
            p.putString(K_STATUS, if (expired) STATUS_TRIAL_EXPIRED else STATUS_TRIAL)
            p.putString(K_MSG, json.optString("message", ""))
        }
        p.apply()
        loadState(context)
    }

    fun deactivateLocal(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val startStr = prefs.getString(K_TRIAL_START, "").orEmpty()
        val startMs = prefs.getLong(K_TRIAL_START_MS, 0L)
        val expStr = prefs.getString(K_TRIAL_EXP, "").orEmpty()
        val expMs = prefs.getLong(K_TRIAL_EXP_MS, 0L)
        val maxSeen = maxOf(prefs.getLong(K_MAX_SEEN_MS, 0L), System.currentTimeMillis())
        val synced = prefs.getBoolean(K_TRIAL_SYNCED, false)
        prefs.edit()
            .clear()
            .putString(K_STATUS, if (expMs > 0L && maxSeen > expMs) STATUS_TRIAL_EXPIRED else STATUS_TRIAL)
            .putString(K_TRIAL_START, startStr)
            .putLong(K_TRIAL_START_MS, startMs)
            .putString(K_TRIAL_EXP, expStr)
            .putLong(K_TRIAL_EXP_MS, expMs)
            .putLong(K_MAX_SEEN_MS, maxSeen)
            .putBoolean(K_TRIAL_SYNCED, synced)
            .apply()
        loadState(context)
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun buildUrl(base: String, params: Map<String, String>): String {
        val sep = if (base.contains("?")) "&" else "?"
        val query = params.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
        return "$base$sep$query"
    }

    private fun httpGetFollowRedirects(initialUrl: String): String {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json, text/plain, */*")
                setRequestProperty("User-Agent", "BQ-VocaPlay-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in 301..308 && code != 304) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Máy chủ chuyển hướng nhưng thiếu địa chỉ đích.")
                currentUrl = URL(URL(currentUrl), loc).toString()
                redirects++
                continue
            }
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() } } ?: ""
            conn.disconnect()
            if (code !in 200..299) {
                throw IllegalStateException("Lỗi máy chủ HTTP $code")
            }
            return body
        }
        throw IllegalStateException("Quá nhiều lần chuyển hướng từ máy chủ.")
    }

    private fun parseResponseJson(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) {
            throw IllegalStateException("Máy chủ phản hồi dữ liệu không hợp lệ. Vui lòng thử lại sau!")
        }
        return JSONObject(trimmed)
    }

    /**
     * Synchronizes trial (anti-reinstall via permanent HWID in Google Sheet "Trials" tab)
     * or verifies an already-activated license key. Safe to call on app start & resume.
     */
    suspend fun syncAccessOnline(context: Context, force: Boolean = false) = withContext(Dispatchers.IO) {
        try {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val lastSync = prefs.getLong(K_LAST_ONLINE_SYNC_MS, 0L)
            if (!force && System.currentTimeMillis() - lastSync < 5 * 60_000L && prefs.getBoolean(K_TRIAL_SYNCED, false)) {
                loadState(context)
                return@withContext
            }

            val cur = loadState(context)
            if (cur.licenseKey.isNotBlank()) {
                checkOnline(context)
                prefs.edit().putLong(K_LAST_ONLINE_SYNC_MS, System.currentTimeMillis()).apply()
                return@withContext
            }

            val base = getServerUrl(context)
            if (!base.startsWith("https://")) return@withContext
            val url = buildUrl(
                base,
                mapOf(
                    "action" to "trial",
                    "hwid" to getDeviceHwid(context),
                    "platform" to "Android ${Build.MODEL}",
                    "version" to "v${BuildConfig.VERSION_NAME}"
                )
            )
            val json = parseResponseJson(httpGetFollowRedirects(url))
            val st = json.optString("status", "")
            // If remote Apps Script is older version without action=trial, keep local 30-day fallback safely
            if (st == STATUS_TRIAL || st == STATUS_TRIAL_EXPIRED) {
                saveFromTrialJson(context, json)
            }
        } catch (_: Exception) {
            // Keep cached/local trial state when offline
            loadState(context)
        }
    }

    suspend fun activateOnline(
        context: Context,
        rawKey: String,
        customerName: String = "",
        contact: String = ""
    ): Result<LicenseState> = withContext(Dispatchers.IO) {
        try {
            val base = getServerUrl(context)
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Không tìm thấy địa chỉ máy chủ bản quyền."))
            }
            val key = rawKey.trim().uppercase()
            if (key.length < 4) {
                return@withContext Result.failure(IllegalArgumentException("Vui lòng nhập mã key bản quyền hợp lệ."))
            }
            val hwid = getDeviceHwid(context)
            val url = buildUrl(
                base,
                mapOf(
                    "action" to "activate",
                    "key" to key,
                    "hwid" to hwid,
                    "customer" to customerName.trim(),
                    "contact" to contact.trim(),
                    "platform" to "Android ${Build.MODEL}",
                    "version" to "v${BuildConfig.VERSION_NAME}"
                )
            )
            val json = parseResponseJson(httpGetFollowRedirects(url))
            val ok = json.optBoolean("ok", false)
            if (ok) {
                saveFromLicenseJson(context, json, key)
                Result.success(loadState(context))
            } else {
                val status = json.optString("status", "")
                if (status == STATUS_BLOCKED || status == STATUS_EXPIRED || status == STATUS_WRONG_DEVICE) {
                    saveFromLicenseJson(context, json, key)
                }
                Result.failure(IllegalStateException(json.optString("message", "Kích hoạt thất bại.")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkOnline(context: Context): Result<LicenseState> = withContext(Dispatchers.IO) {
        try {
            val base = getServerUrl(context)
            val cur = loadState(context)
            if (cur.licenseKey.isBlank()) {
                syncAccessOnline(context, force = true)
                val refreshed = loadState(context)
                return@withContext if (refreshed.hasFullAccess) {
                    Result.success(refreshed)
                } else {
                    Result.failure(IllegalStateException("Đã hết 30 ngày dùng thử. Vui lòng nhập mã key để mở khóa!"))
                }
            }
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Không tìm thấy địa chỉ máy chủ bản quyền."))
            }
            val url = buildUrl(
                base,
                mapOf(
                    "action" to "check",
                    "key" to cur.licenseKey,
                    "hwid" to getDeviceHwid(context),
                    "platform" to "Android ${Build.MODEL}",
                    "version" to "v${BuildConfig.VERSION_NAME}"
                )
            )
            val json = parseResponseJson(httpGetFollowRedirects(url))
            saveFromLicenseJson(context, json, cur.licenseKey)
            val updated = loadState(context)
            if (json.optBoolean("ok", false)) {
                Result.success(updated)
            } else {
                Result.failure(IllegalStateException(json.optString("message", "Bản quyền không hợp lệ.")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
