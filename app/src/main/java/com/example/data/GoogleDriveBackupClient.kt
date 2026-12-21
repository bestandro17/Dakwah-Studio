package com.example.data

import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed interface DriveAuthResult {
    data class Authorized(val accessToken: String) : DriveAuthResult
    data class NeedsResolution(val intentSender: IntentSender) : DriveAuthResult
    data class Error(val message: String) : DriveAuthResult
}

object GoogleDriveBackupClient {

    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    const val BACKUP_FILE_NAME = "dakwah-studio-backup.json"

    private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
    private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"

    suspend fun authorizeDrive(activity: Activity): DriveAuthResult = try {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()
        val result = Identity.getAuthorizationClient(activity)
            .authorize(request)
            .await()
        if (result.hasResolution()) {
            val pendingIntent = result.pendingIntent
            if (pendingIntent != null) {
                DriveAuthResult.NeedsResolution(pendingIntent.intentSender)
            } else {
                DriveAuthResult.Error("Dialog izin Google Drive tidak tersedia.")
            }
        } else {
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthResult.Authorized(token)
            } else {
                DriveAuthResult.Error("Token akses Google Drive kosong.")
            }
        }
    } catch (e: Exception) {
        DriveAuthResult.Error(e.localizedMessage ?: "Gagal meminta izin Google Drive.")
    }

    fun extractTokenFromIntent(activity: Activity, data: Intent?): Result<String> = try {
        val result = Identity.getAuthorizationClient(activity)
            .getAuthorizationResultFromIntent(data)
        val token = result.accessToken
        if (!token.isNullOrBlank()) {
            Result.success(token)
        } else {
            Result.failure(IllegalStateException("Izin Google Drive dibatalkan atau token tidak diterima."))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun uploadBackup(accessToken: String, jsonContent: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val existingId = findLatestBackupFileId(accessToken)
                val boundary = "dakwah_studio_${System.currentTimeMillis()}"
                val metadata = JSONObject().apply {
                    put("name", BACKUP_FILE_NAME)
                    put("mimeType", "application/json")
                }.toString()

                val bodyBytes = buildMultipartBody(
                    boundary = boundary,
                    metadataJson = metadata,
                    payloadJson = jsonContent
                )

                val endpoint = if (existingId != null) {
                    "$DRIVE_UPLOAD_URL/$existingId?uploadType=multipart&fields=id,name,modifiedTime"
                } else {
                    "$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id,name,modifiedTime"
                }

                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = if (existingId != null) "PATCH" else "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    setRequestProperty("Authorization", "Bearer $accessToken")
                    setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                }

                conn.outputStream.use { it.write(bodyBytes) }
                val code = conn.responseCode
                val responseText = readBody(conn, code in 200..299)
                conn.disconnect()

                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException("Upload Drive gagal (HTTP $code): ${responseText.take(180)}")
                    )
                }

                val fileName = runCatching {
                    JSONObject(responseText).optString("name", BACKUP_FILE_NAME)
                }.getOrDefault(BACKUP_FILE_NAME)

                val actionWord = if (existingId != null) "diperbarui" else "dibuat"
                Result.success("Backup '$fileName' berhasil $actionWord di Google Drive.")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadLatestBackup(accessToken: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val fileId = findLatestBackupFileId(accessToken)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Belum ada file '$BACKUP_FILE_NAME' di Google Drive Anda.")
                    )

                val conn = (URL("$DRIVE_FILES_URL/$fileId?alt=media").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    setRequestProperty("Authorization", "Bearer $accessToken")
                }
                val code = conn.responseCode
                val body = readBody(conn, code in 200..299)
                conn.disconnect()

                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException("Unduh Drive gagal (HTTP $code): ${body.take(180)}")
                    )
                }
                Result.success(body)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun findLatestBackupFileId(accessToken: String): String? {
        val rawQuery = "name = '$BACKUP_FILE_NAME' and trashed = false"
        val encodedQ = URLEncoder.encode(rawQuery, StandardCharsets.UTF_8.name())
        val endpoint = "$DRIVE_FILES_URL?q=$encodedQ&spaces=drive&orderBy=modifiedTime%20desc&fields=files(id,name,modifiedTime)&pageSize=1"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        val code = conn.responseCode
        val body = readBody(conn, code in 200..299)
        conn.disconnect()
        if (code !in 200..299) return null
        val files = runCatching { JSONObject(body).optJSONArray("files") }.getOrNull() ?: return null
        if (files.length() == 0) return null
        return files.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
    }

    private fun buildMultipartBody(
        boundary: String,
        metadataJson: String,
        payloadJson: String
    ): ByteArray {
        val out = ByteArrayOutputStream()
        fun writeStr(s: String) = out.write(s.toByteArray(StandardCharsets.UTF_8))
        writeStr("--$boundary\r\n")
        writeStr("Content-Type: application/json; charset=UTF-8\r\n\r\n")
        writeStr(metadataJson)
        writeStr("\r\n--$boundary\r\n")
        writeStr("Content-Type: application/json; charset=UTF-8\r\n\r\n")
        writeStr(payloadJson)
        writeStr("\r\n--$boundary--\r\n")
        return out.toByteArray()
    }

    private fun readBody(conn: HttpURLConnection, isSuccess: Boolean): String {
        val stream = (if (isSuccess) conn.inputStream else conn.errorStream) ?: return ""
        return stream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
    }
}
