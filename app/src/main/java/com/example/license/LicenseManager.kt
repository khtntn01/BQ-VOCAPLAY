package com.example.license

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID

data class LicenseState(
    val status: String = LicenseManager.STATUS_UNACTIVATED,
    val licenseKey: String = "",
    val customerName: String = "",
    val contact: String = "",
    val days: Int = 0,
    val expiresAt: String = "",
    val expiresAtMs: Long = 0L,
    val activatedAt: String = "",
    val lastCheckedAt: String = "",
    val hwid: String = "",
    val serverUrl: String = "",
    val lastMessage: String = ""
) {
    val isActiveNow: Boolean
        get() {
            if (status != LicenseManager.STATUS_ACTIVE) return false
            if (expiresAtMs > 0L && System.currentTimeMillis() > expiresAtMs) return false
            return true
        }

    val effectiveStatus: String
        get() {
            if (status == LicenseManager.STATUS_ACTIVE && expiresAtMs > 0L && System.currentTimeMillis() > expiresAtMs) {
                return LicenseManager.STATUS_EXPIRED
            }
            return status
        }
}

object LicenseManager {
    /**
     * Sau khi triển khai Google Apps Script Web App (/exec) từ google-apps-script/Code.gs,
     * có thể dán URL mặc định vào đây (hoặc nhập trực tiếp trong Cài đặt -> Bản quyền).
     */
    const val DEFAULT_LICENSE_API_URL = "https://script.google.com/macros/s/AKfycbwTL9ukHIYXQ313hpHxwJLFqLw8E5nIHdZF0Ql2mUEAegxr1DnfimwneZHUD1shsH4s/exec"

    const val STATUS_UNACTIVATED = "unactivated"
    const val STATUS_ACTIVE = "active"
    const val STATUS_EXPIRED = "expired"
    const val STATUS_BLOCKED = "blocked"
    const val STATUS_WRONG_DEVICE = "wrong_device"

    const val PAYMENT_OWNER = "BUI HOANG THUAN"
    const val PAYMENT_ACCOUNT = "8856390841"
    const val PAYMENT_BANK = "BIDV - PGD Sông Công"
    const val SHEET_NAME = "QUẢN LÝ BẢN QUYỀN BQ VOCAPLAY"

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
    private const val K_URL = "server_url"
    private const val K_MSG = "last_message"
    private const val K_FALLBACK_UUID = "fallback_device_uuid"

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

    fun getServerUrl(context: Context): String {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(K_URL, "")
            .orEmpty()
            .trim()
        return saved.ifBlank { DEFAULT_LICENSE_API_URL.trim() }
    }

    fun saveServerUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(K_URL, url.trim())
            .apply()
    }

    fun loadState(context: Context): LicenseState {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return LicenseState(
            status = p.getString(K_STATUS, STATUS_UNACTIVATED) ?: STATUS_UNACTIVATED,
            licenseKey = p.getString(K_KEY, "") ?: "",
            customerName = p.getString(K_NAME, "") ?: "",
            contact = p.getString(K_CONTACT, "") ?: "",
            days = p.getInt(K_DAYS, 0),
            expiresAt = p.getString(K_EXPIRES, "") ?: "",
            expiresAtMs = p.getLong(K_EXPIRES_MS, 0L),
            activatedAt = p.getString(K_ACTIVATED, "") ?: "",
            lastCheckedAt = p.getString(K_CHECKED, "") ?: "",
            hwid = getDeviceHwid(context),
            serverUrl = getServerUrl(context),
            lastMessage = p.getString(K_MSG, "") ?: ""
        )
    }

    private fun saveFromJson(context: Context, json: JSONObject, fallbackKey: String) {
        val ok = json.optBoolean("ok", false)
        val status = json.optString("status", if (ok) STATUS_ACTIVE else STATUS_UNACTIVATED)
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        p.putString(K_STATUS, status)
        p.putString(K_KEY, json.optString("key", fallbackKey).trim().uppercase())
        if (json.has("customerName")) p.putString(K_NAME, json.optString("customerName"))
        if (json.has("contact")) p.putString(K_CONTACT, json.optString("contact"))
        if (json.has("days")) p.putInt(K_DAYS, json.optInt("days", 0))
        if (json.has("expiresAt")) p.putString(K_EXPIRES, json.optString("expiresAt"))
        if (json.has("expiresAtMs")) p.putLong(K_EXPIRES_MS, json.optLong("expiresAtMs", 0L))
        if (json.has("activatedAt")) p.putString(K_ACTIVATED, json.optString("activatedAt"))
        if (json.has("checkedAt")) p.putString(K_CHECKED, json.optString("checkedAt"))
        p.putString(K_MSG, json.optString("message", ""))
        p.apply()
    }

    fun deactivateLocal(context: Context) {
        val savedUrl = getServerUrl(context)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .putString(K_URL, savedUrl)
            .apply()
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
        throw IllegalStateException("Quá nhiều lần chuyển hướng từ máy chủ Google Apps Script.")
    }

    private fun parseResponseJson(raw: String): JSONObject {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) {
            throw IllegalStateException("Phản hồi không phải JSON. Kiểm tra lại quyền Web App (chọn 'Bất kỳ ai') và URL phải kết thúc bằng '/exec'.")
        }
        return JSONObject(trimmed)
    }

    suspend fun pingServer(context: Context): Result<String> = withContext(Dispatchers.IO) {
        try {
            val base = getServerUrl(context)
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Chưa cấu hình URL Google Apps Script (bắt đầu bằng https://...)."))
            }
            val raw = httpGetFollowRedirects(buildUrl(base, mapOf("action" to "ping")))
            val json = parseResponseJson(raw)
            if (json.optBoolean("ok", false)) {
                val sheet = json.optString("sheetName", "")
                val msg = json.optString("message", "Kết nối thành công!")
                Result.success(if (sheet.isNotBlank()) "$msg (Trang tính: $sheet)" else msg)
            } else {
                Result.failure(IllegalStateException(json.optString("message", "Không thể kết nối máy chủ bản quyền.")))
            }
        } catch (e: Exception) {
            Result.failure(e)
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
                return@withContext Result.failure(
                    IllegalArgumentException("Chưa cấu hình URL Google Apps Script. Hãy mở mục 'Cấu hình máy chủ Google Sheet' và dán link Web App (/exec).")
                )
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
            val raw = httpGetFollowRedirects(url)
            val json = parseResponseJson(raw)
            val ok = json.optBoolean("ok", false)
            if (ok) {
                saveFromJson(context, json, key)
                Result.success(loadState(context))
            } else {
                val status = json.optString("status", "")
                if (status == STATUS_BLOCKED || status == STATUS_EXPIRED || status == STATUS_WRONG_DEVICE) {
                    saveFromJson(context, json, key)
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
                return@withContext Result.failure(IllegalArgumentException("Chưa có mã key nào được kích hoạt trên thiết bị này."))
            }
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Chưa cấu hình URL Google Apps Script (/exec)."))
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
            val raw = httpGetFollowRedirects(url)
            val json = parseResponseJson(raw)
            saveFromJson(context, json, cur.licenseKey)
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
