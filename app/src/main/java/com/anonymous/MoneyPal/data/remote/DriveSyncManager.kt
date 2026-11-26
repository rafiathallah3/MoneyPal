package com.anonymous.MoneyPal.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class DriveSyncManager(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        const val BACKUP_FILE_NAME = "moneypal_backup.json"

        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"

        val backupJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
            coerceInputValues = true
        }
    }

    @Serializable
    private data class DriveFileItem(
        val id: String,
        val name: String? = null
    )

    @Serializable
    private data class DriveFileListResponse(
        val files: List<DriveFileItem> = emptyList()
    )

    fun encodeBackup(backup: MoneyPalBackup): String {
        return backupJson.encodeToString(backup)
    }

    fun decodeBackup(jsonString: String): MoneyPalBackup {
        return backupJson.decodeFromString<MoneyPalBackup>(jsonString)
    }

    suspend fun uploadBackup(accessToken: String, backup: MoneyPalBackup): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payloadJson = encodeBackup(backup)
                val existingId = findBackupFileId(accessToken)

                if (existingId != null) {
                    val patchRequest = Request.Builder()
                        .url("$DRIVE_UPLOAD_URL/$existingId?uploadType=media")
                        .header("Authorization", "Bearer $accessToken")
                        .patch(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()

                    client.newCall(patchRequest).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IOException("Drive update failed (${response.code}): ${response.body?.string().orEmpty()}")
                        }
                        existingId
                    }
                } else {
                    val boundary = "moneypal_boundary_${System.currentTimeMillis()}"
                    val metadataJson = """{"name":"$BACKUP_FILE_NAME","parents":["appDataFolder"]}"""
                    val multipartBody = buildString {
                        append("--").append(boundary).append("\r\n")
                        append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                        append(metadataJson).append("\r\n")
                        append("--").append(boundary).append("\r\n")
                        append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                        append(payloadJson).append("\r\n")
                        append("--").append(boundary).append("--\r\n")
                    }

                    val createRequest = Request.Builder()
                        .url("$DRIVE_UPLOAD_URL?uploadType=multipart&fields=id")
                        .header("Authorization", "Bearer $accessToken")
                        .post(
                            multipartBody.toRequestBody(
                                "multipart/related; boundary=$boundary".toMediaType()
                            )
                        )
                        .build()

                    client.newCall(createRequest).execute().use { response ->
                        val bodyStr = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            throw IOException("Drive upload failed (${response.code}): $bodyStr")
                        }
                        val created = backupJson.decodeFromString<DriveFileItem>(bodyStr)
                        created.id
                    }
                }
            }
        }

    suspend fun downloadBackup(accessToken: String): Result<MoneyPalBackup?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileId = findBackupFileId(accessToken) ?: return@runCatching null
                val request = Request.Builder()
                    .url("$DRIVE_FILES_URL/$fileId?alt=media")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IOException("Drive download failed (${response.code}): $bodyStr")
                    }
                    decodeBackup(bodyStr)
                }
            }
        }

    private fun findBackupFileId(accessToken: String): String? {
        val url = "$DRIVE_FILES_URL?spaces=appDataFolder&q=name%3D%27$BACKUP_FILE_NAME%27+and+trashed%3Dfalse&fields=files(id,name)&pageSize=1"
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Drive list failed (${response.code}): $bodyStr")
            }
            val list = backupJson.decodeFromString<DriveFileListResponse>(bodyStr)
            return list.files.firstOrNull()?.id
        }
    }
}
