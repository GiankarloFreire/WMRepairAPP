package com.exemplo.limpadorwhatsapp.model

import java.io.File

data class WhatsappFile(
    val file: File,
    val name: String,
    val sizeBytes: Long,
    val hash: String = ""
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
