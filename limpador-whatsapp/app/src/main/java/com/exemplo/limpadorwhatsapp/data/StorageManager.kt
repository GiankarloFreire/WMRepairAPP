package com.exemplo.limpadorwhatsapp.data

import android.os.Environment
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import com.exemplo.limpadorwhatsapp.model.DuplicateGroup
import com.exemplo.limpadorwhatsapp.model.WhatsappFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.resume

class StorageManager {

    private val whatsappMediaDir = File(
        Environment.getExternalStorageDirectory(),
        "Android/media/com.whatsapp/WhatsApp/Media"
    )

    suspend fun findDuplicates(): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        if (!whatsappMediaDir.exists()) return@withContext emptyList()

        val filesByHash = mutableMapOf<String, MutableList<WhatsappFile>>()

        whatsappMediaDir.walkTopDown()
            .filter { it.isFile && it.length() > 0 }
            .forEach { file ->
                val hash = calculateSha256(file)
                val item = WhatsappFile(file, file.name, file.length(), hash)
                filesByHash.getOrPut(hash) { mutableListOf() }.add(item)
            }

        filesByHash
            .filter { it.value.size > 1 }
            .map { (hash, list) -> DuplicateGroup(hash, list) }
    }

    suspend fun findAudios(): List<WhatsappFile> = withContext(Dispatchers.IO) {
        if (!whatsappMediaDir.exists()) return@withContext emptyList()

        val audioExtensions = setOf("opus", "mp3", "m4a", "wav", "aac", "ogg")

        whatsappMediaDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in audioExtensions }
            .map { WhatsappFile(it, it.name, it.length()) }
            .sortedByDescending { it.sizeBytes }
            .toList()
    }

    private fun calculateSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun deleteFile(target: WhatsappFile): Boolean = withContext(Dispatchers.IO) {
        return@withContext target.file.delete()
    }

    // Comprime o áudio enviando o progresso (0.0f a 1.0f) em tempo real
    suspend fun compressAudioWithProgress(
        target: WhatsappFile,
        onProgress: (Float) -> Unit
    ): Long = withContext(Dispatchers.IO) {
        val originalFile = target.file
        val compressedFile = File(
            originalFile.parent,
            "${originalFile.nameWithoutExtension}_compact.opus"
        )

        // 1. Descobre a duração total do áudio em milissegundos (ms)
        val mediaInfo = FFprobeKit.getMediaInformation(originalFile.absolutePath)
        val durationSeconds = mediaInfo.mediaInformation?.duration?.toDoubleOrNull() ?: 0.0
        val totalDurationMs = (durationSeconds * 1000.0).coerceAtLeast(1.0)

        val command = "-i \"${originalFile.absolutePath}\" -c:a libopus -b:a 24k -vn -y \"${compressedFile.absolutePath}\""

        // 2. Transforma o callback assíncrono do FFmpegKit em uma função suspend
        return@withContext suspendCancellableCoroutine { continuation ->
            val session = FFmpegKit.executeAsync(
                command,
                { completedSession ->
                    // Callback chamado quando o FFmpeg termina
                    if (ReturnCode.isSuccess(completedSession.returnCode) && compressedFile.exists()) {
                        val savedBytes = originalFile.length() - compressedFile.length()
                        if (savedBytes > 0) {
                            originalFile.delete()
                            continuation.resume(savedBytes)
                        } else {
                            compressedFile.delete()
                            continuation.resume(0L)
                        }
                    } else {
                        if (compressedFile.exists()) compressedFile.delete()
                        continuation.resume(-1L) // -1 indica erro
                    }
                },
                { /* Logs ignorados */ },
                { statistics ->
                    // Callback de progresso contínuo (statistics.time vem em ms)
                    val currentTimeMs = statistics.time.toDouble()
                    if (currentTimeMs > 0 && durationSeconds > 0) {
                        val percent = (currentTimeMs / totalDurationMs).toFloat().coerceIn(0f, 0.99f)
                        onProgress(percent)
                    }
                }
            )

            // Se a coroutine for cancelada (ex: usuário fechou a tela), cancela o FFmpeg
            continuation.invokeOnCancellation {
                FFmpegKit.cancel(session.sessionId)
            }
        }
    }
}
