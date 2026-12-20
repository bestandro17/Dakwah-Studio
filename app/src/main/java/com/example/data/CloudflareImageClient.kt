package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Calls Cloudflare Workers AI FLUX.1 (`@cf/black-forest-labs/flux-1-schnell`) natively on Android
 * with zero CORS limits. Supports up to 10 accounts with automatic round-robin rotation:
 * - Direct REST API (recommended, bypasses `*.workers.dev` ISP blocks): `ACCOUNT_ID_32HEX|API_TOKEN`
 * - Optional custom Worker/proxy URL: `https://your-worker.domain.com|OPTIONAL_TOKEN`
 */
object CloudflareImageClient {

    private const val FLUX_MODEL = "@cf/black-forest-labs/flux-1-schnell"
    private val HEX_32 = Regex("^[a-fA-F0-9]{32}$")

    enum class EntryKind { DIRECT_API, WORKER_URL }

    data class WorkerEntry(
        val kind: EntryKind,
        val accountId: String = "",
        val url: String = "",
        val token: String = "",
        val rawLine: String = ""
    ) {
        val displayTitle: String
            get() = when (kind) {
                EntryKind.DIRECT_API -> "${accountId.take(6)}…${accountId.takeLast(4)} (API & Token)"
                EntryKind.WORKER_URL -> url.removePrefix("https://").removePrefix("http://").take(34)
            }
        val maskedToken: String
            get() = if (token.length >= 10) "${token.take(5)}…${token.takeLast(4)}" else if (token.isNotBlank()) "••••" else "tanpa token"
    }

    fun isValidAccountId(value: String): Boolean = HEX_32.matches(value.trim())

    fun formatAccountLine(accountId: String, apiToken: String, customWorkerUrl: String): Result<String> {
        val token = apiToken.trim()
        val acc = accountId.trim()
        val custom = customWorkerUrl.trim()
        return when {
            custom.isNotBlank() -> {
                if (!custom.startsWith("https://") && !custom.startsWith("http://")) {
                    Result.failure(IllegalArgumentException("URL Worker harus diawali https:// atau http://"))
                } else {
                    Result.success(if (token.isNotBlank()) "$custom|$token" else custom)
                }
            }
            acc.isNotBlank() -> {
                if (!isValidAccountId(acc)) {
                    Result.failure(IllegalArgumentException("Account ID harus 32 karakter hex (0-9, a-f)."))
                } else if (token.isBlank()) {
                    Result.failure(IllegalArgumentException("Cloudflare API Token wajib diisi untuk mode Account ID + Token."))
                } else {
                    Result.success("$acc|$token")
                }
            }
            else -> Result.failure(IllegalArgumentException("Isi Account ID + API Token, atau isi URL Worker Custom."))
        }
    }

    fun parseWorkerEntries(rawLines: List<String>): List<WorkerEntry> =
        rawLines.mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val parts = trimmed.split("|", limit = 2)
            val first = parts[0].trim()
            val second = parts.getOrNull(1)?.trim().orEmpty()
            when {
                isValidAccountId(first) && second.isNotBlank() -> WorkerEntry(
                    kind = EntryKind.DIRECT_API,
                    accountId = first,
                    url = "https://api.cloudflare.com/client/v4/accounts/$first/ai/run/$FLUX_MODEL",
                    token = second,
                    rawLine = trimmed
                )
                first.startsWith("https://") || first.startsWith("http://") -> WorkerEntry(
                    kind = EntryKind.WORKER_URL,
                    url = first,
                    token = second,
                    rawLine = trimmed
                )
                else -> null
            }
        }.take(10)

    fun dimensionsForRatio(aspectRatio: String): Pair<Int, Int> = when (aspectRatio) {
        "16:9" -> 1024 to 576
        "9:16" -> 576 to 1024
        "4:5" -> 768 to 960
        "4:3" -> 960 to 720
        else -> 1024 to 1024
    }

    fun validateWorkerText(rawText: String): String? {
        val t = rawText.trim()
        if (t.isEmpty()) return null
        if (Regex("export\\s+default|env\\.AI|async\\s+fetch|function\\s*\\(|=>").containsMatchIn(t)) {
            return "Terdeteksi KODE JavaScript Worker! Gunakan formulir Account ID + API Token di atas atau URL Worker Custom."
        }
        val valid = parseWorkerEntries(t.lines())
        if (valid.isEmpty()) {
            return "Format akun belum valid. Gunakan Account ID (32 hex)|API_TOKEN atau https://worker-url|token_opsional."
        }
        return null
    }

    suspend fun testSingleEntry(entry: WorkerEntry): String = withContext(Dispatchers.IO) {
        try {
            val bmp = executeSingle(entry, "minimalist lantern warm light", "", steps = 2)
            "✓ VALID — ${entry.displayTitle} terverifikasi & siap generate FLUX.1 (${bmp.width}×${bmp.height})!"
        } catch (e: Exception) {
            "❌ Gagal (${entry.displayTitle}): ${e.localizedMessage ?: "Periksa Account ID, Token, atau koneksi."}"
        }
    }

    suspend fun testWorkerPool(workerLines: List<String>): String = withContext(Dispatchers.IO) {
        val entries = parseWorkerEntries(workerLines)
        if (entries.isEmpty()) return@withContext "⚠️ Belum ada akun Cloudflare tersimpan."
        val statuses = entries.mapIndexed { idx, entry ->
            try {
                executeSingle(entry, "minimalist lantern warm light", "", steps = 2)
                "#${idx + 1} ✓"
            } catch (e: Exception) {
                "#${idx + 1} ❌ (${e.localizedMessage?.take(60) ?: "gagal"})"
            }
        }
        statuses.joinToString(" | ")
    }

    suspend fun generateImageWithPool(
        workerLines: List<String>,
        startIndex: Int,
        prompt: String,
        negativePrompt: String,
        aspectRatio: String
    ): Pair<Bitmap, Int> = withContext(Dispatchers.IO) {
        val entries = parseWorkerEntries(workerLines)
        if (entries.isEmpty()) {
            error("Belum ada akun Cloudflare Workers AI. Buka 'Mode & Update' untuk menambahkan Account ID + API Token.")
        }
        var lastError: Exception? = null
        for (offset in entries.indices) {
            val idx = (startIndex + offset) % entries.size
            val entry = entries[idx]
            try {
                val bmp = executeSingle(entry, prompt, negativePrompt, steps = 4)
                return@withContext bmp to ((idx + 1) % entries.size)
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Semua akun Cloudflare gagal merespons.")
    }

    private fun executeSingle(
        entry: WorkerEntry,
        prompt: String,
        negativePrompt: String,
        steps: Int
    ): Bitmap {
        val conn = (URL(entry.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (entry.token.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer ${entry.token}")
            }
        }
        try {
            val payload = JSONObject().apply {
                put("prompt", if (negativePrompt.isNotBlank()) "$prompt. Avoid: $negativePrompt" else prompt)
                put("steps", steps.coerceIn(1, 8))
            }.toString()

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            if (code !in 200..299) {
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val parsedMsg = try {
                    val errObj = JSONObject(body)
                    val errs = errObj.optJSONArray("errors")
                    if (errs != null && errs.length() > 0) {
                        errs.getJSONObject(0).optString("message").ifBlank { body.take(180) }
                    } else {
                        errObj.optString("error").ifBlank { body.take(180) }
                    }
                } catch (_: Exception) {
                    body.take(180)
                }
                error("HTTP $code: ${parsedMsg.ifBlank { "Periksa Account ID / API Token." }}")
            }

            val contentType = conn.contentType.orEmpty().lowercase()
            val bytes = stream?.readBytes() ?: error("Respons Cloudflare kosong.")
            val imageBytes = if (contentType.contains("application/json")) {
                val json = JSONObject(String(bytes, Charsets.UTF_8))
                val nestedResult = json.optJSONObject("result")
                val b64 = json.optString("image")
                    .ifBlank { nestedResult?.optString("image").orEmpty() }
                    .ifBlank { if (nestedResult == null) json.optString("result") else "" }
                if (b64.isBlank()) error("JSON Cloudflare tidak berisi field 'image' base64.")
                val cleanB64 = b64.substringAfter("base64,", b64)
                android.util.Base64.decode(cleanB64, android.util.Base64.DEFAULT)
            } else {
                bytes
            }
            return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                ?: error("Gagal membaca gambar dari Cloudflare Workers AI.")
        } finally {
            conn.disconnect()
        }
    }
}
