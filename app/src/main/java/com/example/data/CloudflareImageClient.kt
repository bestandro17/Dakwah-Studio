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
 * Calls a user-supplied Cloudflare Worker proxy running FLUX.1 (Workers AI).
 * Rotates automatically across up to 10 worker URLs (each line may be either
 * `https://your-worker.workers.dev` or `https://your-worker.workers.dev|OPTIONAL_TOKEN`).
 */
object CloudflareImageClient {

    data class WorkerEntry(val url: String, val token: String = "")

    fun parseWorkerEntries(rawLines: List<String>): List<WorkerEntry> =
        rawLines.mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val parts = trimmed.split("|", limit = 2)
            val url = parts[0].trim()
            if (!url.startsWith("https://") && !url.startsWith("http://")) return@mapNotNull null
            val token = parts.getOrNull(1)?.trim().orEmpty()
            WorkerEntry(url, token)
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
            return "Terdeteksi KODE JavaScript Worker! Jangan tempel kode di sini — deploy dulu di dashboard Cloudflare Workers (binding AI), lalu tempel URL https://nama-worker.akun.workers.dev."
        }
        if (t.contains("api.cloudflare.com/client/v4", ignoreCase = true)) {
            return "Terdeteksi REST API api.cloudflare.com (bukan URL Worker!). Buat Worker proxy dari template kami agar bisa menghasilkan gambar FLUX.1."
        }
        val valid = parseWorkerEntries(t.lines())
        if (valid.isEmpty()) {
            return "Belum ada URL Worker valid. Format benar: https://nama-worker.akun.workers.dev|token_opsional"
        }
        return null
    }

    suspend fun testWorkerPool(workerLines: List<String>): String = withContext(Dispatchers.IO) {
        val raw = workerLines.joinToString("\n")
        val validationMsg = validateWorkerText(raw)
        if (validationMsg != null) return@withContext "⚠️ $validationMsg"
        val entries = parseWorkerEntries(workerLines)
        if (entries.isEmpty()) return@withContext "⚠️ Belum ada URL Worker yang dimasukkan."
        val entry = entries.first()
        val conn = (URL(entry.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "OPTIONS"
            connectTimeout = 10_000
            readTimeout = 10_000
            if (entry.token.isNotBlank()) setRequestProperty("Authorization", "Bearer ${entry.token}")
        }
        try {
            val code = conn.responseCode
            when (code) {
                in 200..299, 204 -> "✓ Worker #1 aktif & siap (HTTP $code). Total ${entries.size}/10 URL valid."
                405 -> "✓ Worker #1 merespons (HTTP 405 — hanya menerima POST, artinya endpoint aktif). Total ${entries.size}/10 URL valid."
                401, 403 -> "⚠️ Worker #1 terhubung tapi menolak token (HTTP $code). Periksa |TOKEN."
                else -> "⚠️ Worker #1 mengembalikan HTTP $code. Periksa URL & deployment Worker."
            }
        } catch (e: Exception) {
            "❌ Gagal terhubung ke Worker #1: ${e.localizedMessage ?: "Periksa URL/internet."}"
        } finally {
            conn.disconnect()
        }
    }

    suspend fun generateImageWithPool(
        workerLines: List<String>,
        startIndex: Int,
        prompt: String,
        negativePrompt: String,
        aspectRatio: String
    ): Pair<Bitmap, Int> = withContext(Dispatchers.IO) {
        val validationMsg = validateWorkerText(workerLines.joinToString("\n"))
        if (validationMsg != null) error(validationMsg)
        val entries = parseWorkerEntries(workerLines)
        if (entries.isEmpty()) {
            error("Belum ada URL Cloudflare Worker. Buka 'Mode & Update' untuk menambahkan URL Worker FLUX.1 Anda.")
        }
        val (width, height) = dimensionsForRatio(aspectRatio)
        var lastError: Exception? = null

        for (offset in entries.indices) {
            val idx = (startIndex + offset) % entries.size
            val entry = entries[idx]
            try {
                val bmp = executeSingle(entry, prompt, negativePrompt, width, height)
                return@withContext bmp to ((idx + 1) % entries.size)
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Semua Cloudflare Worker gagal merespons.")
    }

    private fun executeSingle(
        entry: WorkerEntry,
        prompt: String,
        negativePrompt: String,
        width: Int,
        height: Int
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
                put("negative_prompt", negativePrompt)
                put("width", width)
                put("height", height)
                put("num_steps", 4)
            }.toString()

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            if (code !in 200..299) {
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty().take(180)
                error("Worker HTTP $code: ${body.ifBlank { "Periksa URL/token Cloudflare Worker." }}")
            }
            val contentType = conn.contentType.orEmpty().lowercase()
            val bytes = stream?.readBytes() ?: error("Respons Worker kosong.")
            val imageBytes = if (contentType.contains("application/json")) {
                val json = JSONObject(String(bytes, Charsets.UTF_8))
                val b64 = json.optString("image").ifBlank { json.optString("result") }
                if (b64.isBlank()) error("Worker JSON tidak berisi field 'image' base64.")
                val cleanB64 = b64.substringAfter("base64,", b64)
                android.util.Base64.decode(cleanB64, android.util.Base64.DEFAULT)
            } else {
                bytes
            }
            return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                ?: error("Gagal membaca gambar dari Cloudflare Worker.")
        } finally {
            conn.disconnect()
        }
    }
}
