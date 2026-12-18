package com.exemplo.limpadorwhatsapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.exemplo.limpadorwhatsapp.data.StorageManager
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
            isLoading = true
            val saved = storageManager.compressAudio(audio)
            totalSavedBytes += saved
            audios = storageManager.findAudios()
            isLoading = false
        }
    }
}
