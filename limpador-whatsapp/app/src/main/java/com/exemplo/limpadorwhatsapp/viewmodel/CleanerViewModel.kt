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

    // Guarda a referência da Coroutine da fila para podermos cancelá-la
    private var batchJob: Job? = null

    var isLoading by mutableStateOf(false)
        private set

    var isCompressingAll by mutableStateOf(false)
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

    // Comprime um único áudio (usado ao clicar no botão individual do card)
    fun compressAudio(audio: WhatsappFile) {
        viewModelScope.launch {
            compressSingleAudio(audio)
        }
    }

    // Comprime todos os áudios pendentes (IDLE ou ERROR) um por um em fila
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

    // Interrompe a fila de compressão
    fun cancelBatchCompression() {
        batchJob?.cancel()
    }

    // Função suspensa interna: só retorna quando o FFmpegKit termina este áudio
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
            // Se foi cancelado no meio, volta o card para IDLE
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
