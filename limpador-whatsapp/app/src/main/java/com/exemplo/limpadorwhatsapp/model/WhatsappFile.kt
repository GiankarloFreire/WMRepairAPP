package com.exemplo.limpadorwhatsapp.model

import java.io.File

enum class AudioStatus {
    IDLE,         // Pronto para comprimir
    COMPRESSING,  // FFmpegKit rodando agora
    DONE,         // Comprimido e original apagado
    NO_SAVING,    // Novo arquivo não ficou menor que o original
    ERROR         // Falha no FFmpeg
}

data class WhatsappFile(
    val file: File,
    val name: String,
    val sizeBytes: Long,
    val hash: String = "",
    val status: AudioStatus = AudioStatus.IDLE,
    val progress: Float = 0f,        // 0.0f até 1.0f (0% a 100%)
    val statusMessage: String = ""   // Ex: "Economizou 420.5 KB"
) {
    fun formattedSize(): String {
        val kb = sizeBytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1) String.format("%.2f MB", mb) else String.format("%.1f KB", kb)
    }
}

data class DuplicateGroup(
    val hash: String,
    val files: List<WhatsappFile>
)
