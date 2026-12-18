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
import kotlinx.coroutines.launch

class CleanerViewModel : ViewModel() {

    private val storageManager = StorageManager()

    var isLoading by mutableStateOf(false)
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

    fun compressAudio(audio: WhatsappFile) {
        viewModelScope.launch {
            // 1. Marca apenas este áudio como COMPRESSING
            updateAudioItem(audio.file.absolutePath) {
                it.copy(
                    status = AudioStatus.COMPRESSING,
                    progress = 0f,
                    statusMessage = "Iniciando compressão..."
                )
            }

            // 2. Executa o FFmpegKit recebendo o progresso
            val savedBytes = storageManager.compressAudioWithProgress(audio) { percent ->
                updateAudioItem(audio.file.absolutePath) {
                    it.copy(
                        progress = percent,
                        statusMessage = "Comprimindo... ${(percent * 100).toInt()}%"
                    )
                }
            }

            // 3. Atualiza o status final do item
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
    }

    // Função auxiliar para atualizar um único item da lista de forma imutável
    private fun updateAudioItem(path: String, transform: (WhatsappFile) -> WhatsappFile) {
        audios = audios.map { item ->
            if (item.file.absolutePath == path) transform(item) else item
        }
    }
}
