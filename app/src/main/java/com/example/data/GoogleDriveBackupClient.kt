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
import org.json.JSONArray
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
    const val DRIVE_FOLDER_NAME = "Dakwah Studio AI"
    const val BACKUP_FILE_NAME = "dakwah-studio-backup.json"
    const val PROJECT_FILE_PREFIX = "projek_"

    private const val FOLDER_MIME = "application/vnd.google-apps.folder"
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
                val folderId = ensureAppFolder(accessToken)
                val existingId = findFileIdByName(accessToken, BACKUP_FILE_NAME, folderId)
                    ?: findFileIdByName(accessToken, BACKUP_FILE_NAME, null)
                val boundary = "dakwah_studio_${System.currentTimeMillis()}"
                val metadata = JSONObject().apply {
                    put("name", BACKUP_FILE_NAME)
                    put("mimeType", "application/json")
                    if (existingId == null && !folderId.isNullOrBlank()) {
                        put("parents", JSONArray().put(folderId))
                    }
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

                val locationLabel = if (!folderId.isNullOrBlank()) "folder '$DRIVE_FOLDER_NAME'" else "My Drive"
                val actionWord = if (existingId != null) "diperbarui" else "dibuat"
                Result.success("Backup '$fileName' berhasil $actionWord di $locationLabel.")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun saveProjectFile(
        accessToken: String,
        projectTitle: String,
        projectJson: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val folderId = ensureAppFolder(accessToken)
            val slug = projectTitle.lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(40)
                .ifBlank { "storyboard_${System.currentTimeMillis()}" }
            val fileName = "$PROJECT_FILE_PREFIX$slug.json"
            val existingId = findFileIdByName(accessToken, fileName, folderId)
            val boundary = "dakwah_proj_${System.currentTimeMillis()}"
            val metadata = JSONObject().apply {
                put("name", fileName)
                put("mimeType", "application/json")
                if (existingId == null && !folderId.isNullOrBlank()) {
                    put("parents", JSONArray().put(folderId))
                }
            }.toString()

            val bodyBytes = buildMultipartBody(boundary, metadata, projectJson)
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
                    IllegalStateException("Simpan proyek ke Drive gagal (HTTP $code): ${responseText.take(180)}")
                )
            }
            val locationLabel = if (!folderId.isNullOrBlank()) "$DRIVE_FOLDER_NAME/$fileName" else fileName
            Result.success("Proyek lengkap tersimpan di Drive: $locationLabel")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listProjectFiles(accessToken: String): Result<List<DriveProjectFile>> =
        withContext(Dispatchers.IO) {
            try {
                val rawQuery = "mimeType = 'application/json' and trashed = false and name contains '$PROJECT_FILE_PREFIX'"
                val encodedQ = URLEncoder.encode(rawQuery, StandardCharsets.UTF_8.name())
                val endpoint = "$DRIVE_FILES_URL?q=$encodedQ&spaces=drive&orderBy=modifiedTime%20desc&fields=files(id,name,modifiedTime)&pageSize=30"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("Authorization", "Bearer $accessToken")
                }
                val code = conn.responseCode
                val body = readBody(conn, code in 200..299)
                conn.disconnect()
                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException("Gagal membaca daftar proyek Drive (HTTP $code).")
                    )
                }
                val files = JSONObject(body).optJSONArray("files") ?: JSONArray()
                val out = buildList {
                    for (i in 0 until files.length()) {
                        val o = files.optJSONObject(i) ?: continue
                        val id = o.optString("id")
                        val name = o.optString("name")
                        if (id.isNotBlank() && name.isNotBlank()) {
                            add(
                                DriveProjectFile(
                                    id = id,
                                    name = name,
                                    modifiedTime = o.optString("modifiedTime").take(10)
                                )
                            )
                        }
                    }
                }
                Result.success(out)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadLatestBackup(accessToken: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val folderId = findFolderId(accessToken)
                val fileId = (if (!folderId.isNullOrBlank()) findFileIdByName(accessToken, BACKUP_FILE_NAME, folderId) else null)
                    ?: findFileIdByName(accessToken, BACKUP_FILE_NAME, null)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Belum ada file '$BACKUP_FILE_NAME' di Google Drive Anda.")
                    )
                downloadByFileId(accessToken, fileId)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadProjectFile(accessToken: String, fileId: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                downloadByFileId(accessToken, fileId)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun downloadByFileId(accessToken: String, fileId: String): Result<String> {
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
            return Result.failure(
                IllegalStateException("Unduh Drive gagal (HTTP $code): ${body.take(180)}")
            )
        }
        return Result.success(body)
    }

    private fun ensureAppFolder(accessToken: String): String? {
        findFolderId(accessToken)?.let { return it }
        return try {
            val payload = JSONObject().apply {
                put("name", DRIVE_FOLDER_NAME)
                put("mimeType", FOLDER_MIME)
            }.toString()
            val conn = (URL("$DRIVE_FILES_URL?fields=id").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            conn.outputStream.use { it.write(payload.toByteArray(StandardCharsets.UTF_8)) }
            val code = conn.responseCode
            val body = readBody(conn, code in 200..299)
            conn.disconnect()
            if (code in 200..299) JSONObject(body).optString("id").takeIf { it.isNotBlank() } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun findFolderId(accessToken: String): String? {
        val safeName = DRIVE_FOLDER_NAME.replace("'", "\\'")
        val rawQuery = "name = '$safeName' and mimeType = '$FOLDER_MIME' and trashed = false"
        val encodedQ = URLEncoder.encode(rawQuery, StandardCharsets.UTF_8.name())
        val endpoint = "$DRIVE_FILES_URL?q=$encodedQ&spaces=drive&fields=files(id,name)&pageSize=1"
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
        return files.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
    }

    private fun findFileIdByName(accessToken: String, name: String, parentFolderId: String?): String? {
        val safeName = name.replace("'", "\\'")
        val parentClause = if (!parentFolderId.isNullOrBlank()) " and '$parentFolderId' in parents" else ""
        val rawQuery = "name = '$safeName' and trashed = false$parentClause"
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
