package com.exemplo.limpadorwhatsapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.exemplo.limpadorwhatsapp.data.StorageManager
import com.exemplo.limpadorwhatsapp.model.AudioStatus
import com.exemplo.limpadorwhatsapp.model.DuplicateGroup
import com.exemplo.limpadorwhatsapp.model.WhatsappFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class CleanerViewModel : ViewModel() {

    private val storageManager = StorageManager()

    private var batchJob: Job? = null

    var isLoading by mutableStateOf(false)
        private set

    var isCompressingAll by mutableStateOf(false)
        private set

    var isDeletingDuplicates by mutableStateOf(false)
        private set

    var duplicates by mutableStateOf<List<DuplicateGroup>>(emptyList())
        private set

    var audios by mutableStateOf<List<WhatsappFile>>(emptyList())
        private set

    var totalSavedBytes by mutableLongStateOf(0L)
        private set

    fun scanWhatsapp() {
        viewModelScope.launch {
            isLoading = true
            duplicates = storageManager.findDuplicates()
            audios = storageManager.findAudios()
            isLoading = false
        }
    }

    fun deleteDuplicate(fileToDelete: WhatsappFile) {
        viewModelScope.launch {
            if (storageManager.deleteFile(fileToDelete)) {
                totalSavedBytes += fileToDelete.sizeBytes
                duplicates = storageManager.findDuplicates()
            }
        }
    }

    // Retorna apenas as cópias extras (mantendo o arquivo mais antigo de cada grupo)
    fun getExtraDuplicateFiles(): List<WhatsappFile> {
        return duplicates.flatMap { group ->
            group.files
                .sortedBy { it.file.lastModified() }
                .drop(1) // Mantém o 1º arquivo (original) intacto
        }
    }

    // Apaga todas as cópias extras em lote e atualiza o espaço liberado
    fun deleteAllExtraDuplicates() {
        if (isDeletingDuplicates) return

        val extras = getExtraDuplicateFiles()
        if (extras.isEmpty()) return

        viewModelScope.launch {
            isDeletingDuplicates = true
            var savedNow = 0L
            for (file in extras) {
                if (storageManager.deleteFile(file)) {
                    savedNow += file.sizeBytes
                }
            }
            totalSavedBytes += savedNow
            duplicates = storageManager.findDuplicates()
            isDeletingDuplicates = false
        }
    }

    fun compressAudio(audio: WhatsappFile) {
        viewModelScope.launch {
            compressSingleAudio(audio)
        }
    }

    fun compressAllAudios() {
        if (isCompressingAll) return

        val queue = audios.filter {
            it.status == AudioStatus.IDLE || it.status == AudioStatus.ERROR
        }
        if (queue.isEmpty()) return

        batchJob = viewModelScope.launch {
            isCompressingAll = true
            try {
                for (audio in queue) {
                    compressSingleAudio(audio)
                }
            } catch (e: CancellationException) {
                // Fila cancelada pelo usuário
            } finally {
                isCompressingAll = false
                batchJob = null
            }
        }
    }

    fun cancelBatchCompression() {
        batchJob?.cancel()
    }

    private suspend fun compressSingleAudio(audio: WhatsappFile) {
        updateAudioItem(audio.file.absolutePath) {
            it.copy(
                status = AudioStatus.COMPRESSING,
                progress = 0f,
                statusMessage = "Iniciando compressão..."
            )
        }

        val savedBytes = try {
            storageManager.compressAudioWithProgress(audio) { percent ->
                updateAudioItem(audio.file.absolutePath) {
                    it.copy(
                        progress = percent,
                        statusMessage = "Comprimindo... ${(percent * 100).toInt()}%"
                    )
                }
            }
        } catch (e: CancellationException) {
            updateAudioItem(audio.file.absolutePath) {
                it.copy(
                    status = AudioStatus.IDLE,
                    progress = 0f,
                    statusMessage = "Cancelado"
                )
            }
            throw e
        }

        when {
            savedBytes > 0L -> {
                totalSavedBytes += savedBytes
                val savedKb = savedBytes / 1024.0
                val msg = if (savedKb >= 1024) {
                    String.format("Economizou %.2f MB", savedKb / 1024.0)
                } else {
                    String.format("Economizou %.1f KB", savedKb)
                }
                updateAudioItem(audio.file.absolutePath) {
                    it.copy(
                        status = AudioStatus.DONE,
                        progress = 1f,
                        statusMessage = msg
                    )
                }
            }
            savedBytes == 0L -> {
                updateAudioItem(audio.file.absolutePath) {
                    it.copy(
                        status = AudioStatus.NO_SAVING,
                        progress = 0f,
                        statusMessage = "Já está otimizado (mantido)"
                    )
                }
            }
            else -> {
                updateAudioItem(audio.file.absolutePath) {
                    it.copy(
                        status = AudioStatus.ERROR,
                        progress = 0f,
                        statusMessage = "Erro ao comprimir"
                    )
                }
            }
        }
    }

    private fun updateAudioItem(path: String, transform: (WhatsappFile) -> WhatsappFile) {
        audios = audios.map { item ->
            if (item.file.absolutePath == path) transform(item) else item
        }
    }
}
