package com.vahanbook.app.data.backup

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.vahanbook.app.data.model.BackupSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class LocalJsonBackupManager(
    private val context: Context
) {
    private val writeMutex = Mutex()

    private val _lastBackupTimestamp = MutableStateFlow(readExistingBackupTimestamp())
    val lastBackupTimestamp: StateFlow<Long?> = _lastBackupTimestamp.asStateFlow()

    suspend fun writeBackup(snapshot: BackupSnapshot): Result<File> = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            try {
                val targetFile = getBackupFile()
                val parentDir = targetFile.parentFile
                    ?: throw IOException("Backup parent directory is unavailable")
                if (!parentDir.exists() && !parentDir.mkdirs()) {
                    throw IOException("Failed to create backup directory: ${parentDir.absolutePath}")
                }

                val tempFile = File(parentDir, BACKUP_TEMP_FILE_NAME)
                val encodedJson = encodeBackupJson(snapshot)

                try {
                    FileOutputStream(tempFile).use { fos ->
                        fos.write(encodedJson.toByteArray(Charsets.UTF_8))
                        fos.flush()
                        fos.fd.sync()
                    }
                    moveAtomically(tempFile, targetFile)
                } catch (e: Throwable) {
                    if (tempFile.exists()) {
                        tempFile.delete()
                    }
                    throw e
                }

                val timestamp = targetFile.lastModified().takeIf { it > 0L }
                    ?: System.currentTimeMillis()
                _lastBackupTimestamp.value = timestamp
                Result.success(targetFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Result.failure(e)
            }
        }
    }

    suspend fun readBackupFromUri(uri: Uri): Result<BackupSnapshot> = withContext(Dispatchers.IO) {
        try {
            val rawText = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.bufferedReader(Charsets.UTF_8).readText()
            } ?: return@withContext Result.failure(
                IOException("Unable to open selected backup file")
            )

            decodeAndValidateBackupJson(rawText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    fun getBackupFile(): File {
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: context.filesDir
        return File(File(baseDir, BACKUP_FOLDER_NAME), BACKUP_FILE_NAME)
    }

    fun getBackupFileSizeBytes(): Long {
        val file = getBackupFile()
        return if (file.exists()) file.length() else 0L
    }

    fun getShareableUri(): Uri? {
        val file = getBackupFile()
        if (!file.exists()) return null
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun readExistingBackupTimestamp(): Long? {
        val file = getBackupFile()
        return if (file.exists() && file.length() > 0L) {
            file.lastModified().takeIf { it > 0L }
        } else {
            null
        }
    }

    private fun moveAtomically(source: File, target: File) {
        try {
            Files.move(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: IOException) {
            try {
                Files.move(
                    source.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: IOException) {
                if (target.exists() && !target.delete()) {
                    throw IOException("Unable to replace existing backup file: ${target.absolutePath}")
                }
                if (!source.renameTo(target)) {
                    throw IOException("Unable to move temp backup file to ${target.absolutePath}")
                }
            }
        }
    }

    companion object {
        private const val BACKUP_FOLDER_NAME = "VahanBook"
        private const val BACKUP_FILE_NAME = "vahanbook_backup.json"
        private const val BACKUP_TEMP_FILE_NAME = "vahanbook_backup.json.tmp"

        private val backupJson = Json {
            prettyPrint = true
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

        internal fun encodeBackupJson(snapshot: BackupSnapshot): String {
            return backupJson.encodeToString(snapshot)
        }

        internal fun decodeAndValidateBackupJson(rawText: String): Result<BackupSnapshot> {
            return try {
                if (rawText.isBlank()) {
                    return Result.failure(
                        IllegalArgumentException("Selected backup file is empty")
                    )
                }

                val rootElement = backupJson.parseToJsonElement(rawText)
                if (rootElement !is JsonObject ||
                    ("schemaVersion" !in rootElement &&
                        "vehicles" !in rootElement &&
                        "poolTransactions" !in rootElement)
                ) {
                    return Result.failure(
                        IllegalArgumentException("Invalid VahanBook backup JSON structure")
                    )
                }

                val snapshot = backupJson.decodeFromJsonElement<BackupSnapshot>(rootElement)

                if (snapshot.schemaVersion !in 1..BackupSnapshot.CURRENT_SCHEMA_VERSION) {
                    return Result.failure(
                        IllegalArgumentException(
                            "Unsupported backup schema version: ${snapshot.schemaVersion}"
                        )
                    )
                }

                if (snapshot.vehicles.any { it.id.isBlank() } ||
                    snapshot.poolTransactions.any { it.id.isBlank() } ||
                    snapshot.partnerProfiles.any { it.uid.isBlank() }
                ) {
                    return Result.failure(
                        IllegalArgumentException("Backup contains records with missing IDs")
                    )
                }

                Result.success(snapshot)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Result.failure(e)
            }
        }
    }
}
