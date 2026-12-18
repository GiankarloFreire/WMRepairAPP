package com.exemplo.limpadorwhatsapp.data

import android.os.Environment
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.exemplo.limpadorwhatsapp.model.DuplicateGroup
import com.exemplo.limpadorwhatsapp.model.WhatsappFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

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

    suspend fun compressAudio(target: WhatsappFile): Long = withContext(Dispatchers.IO) {
        val originalFile = target.file
        val compressedFile = File(originalFile.parent, "${originalFile.nameWithoutExtension}_compact.opus")

        val command = "-i \"${originalFile.absolutePath}\" -c:a libopus -b:a 24k -vn -y \"${compressedFile.absolutePath}\""
        val session = FFmpegKit.execute(command)

        if (ReturnCode.isSuccess(session.returnCode) && compressedFile.exists()) {
            val savedBytes = originalFile.length() - compressedFile.length()
            if (savedBytes > 0) {
                originalFile.delete()
                return@withContext savedBytes
            } else {
                compressedFile.delete()
                return@withContext 0L
            }
        }
        return@withContext 0L
    }
}
