package com.exemplo.limpadorwhatsapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.exemplo.limpadorwhatsapp.R
import com.exemplo.limpadorwhatsapp.model.AudioStatus
import com.exemplo.limpadorwhatsapp.model.WhatsappFile
import com.exemplo.limpadorwhatsapp.ui.theme.AppLanguage
import com.exemplo.limpadorwhatsapp.ui.theme.AppStrings
import com.exemplo.limpadorwhatsapp.ui.theme.getStrings
import com.exemplo.limpadorwhatsapp.viewmodel.CleanerViewModel

@Composable
fun MainScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    checkStoragePermission: () -> Boolean,
    onRequestPermission: () -> Unit,
    viewModel: CleanerViewModel = viewModel()
) {
    val strings = getStrings(currentLanguage)

    var hasPermission by remember { mutableStateOf(checkStoragePermission()) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showLanguageMenu by remember { mutableStateOf(false) }

    var fileToDelete by remember { mutableStateOf<WhatsappFile?>(null) }
    var audioToCompress by remember { mutableStateOf<WhatsappFile?>(null) }
    var showCompressAllDialog by remember { mutableStateOf(false) }
    var showDeleteAllDuplicatesDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = checkStoragePermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Cabeçalho com Logo + Título WMRepair + Seletor de Idioma + Botão de Tema
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_wmrepair_logo),
                    contentDescription = "Logo WMRepair",
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Botão com DropdownMenu para escolher o idioma
                Box {
                    OutlinedButton(
                        onClick = { showLanguageMenu = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(currentLanguage.shortLabel)
                    }
                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false }
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${lang.shortLabel}  ${lang.label}",
                                        fontWeight = if (lang == currentLanguage) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onLanguageChange(lang)
                                    showLanguageMenu = false
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onToggleTheme,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (isDarkTheme) strings.themeLight else strings.themeDark)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!hasPermission) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.permissionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.permissionDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.grantPermission)
                    }
                }
            }
            return@Column
        }

        val savedMb = viewModel.totalSavedBytes / (1024.0 * 1024.0)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.spaceFreed,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = String.format("%.2f MB", savedMb),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = { viewModel.scanWhatsapp() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.isLoading && !viewModel.isCompressingAll && !viewModel.isDeletingDuplicates
        ) {
            Text(if (viewModel.isLoading) strings.analyzingBtn else strings.analyzeBtn)
        }

        if (viewModel.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        val tabs = listOf(
            strings.tabDuplicates(viewModel.duplicates.size),
            strings.tabAudios(viewModel.audios.size)
        )

        TabRow(selectedTabIndex = selectedTabIndex) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTabIndex) {
            0 -> DuplicatesTabContent(
                viewModel = viewModel,
                strings = strings,
                onRequestDelete = { file -> fileToDelete = file },
                onRequestDeleteAllExtras = { showDeleteAllDuplicatesDialog = true }
            )
            1 -> AudiosTabContent(
                viewModel = viewModel,
                strings = strings,
                onRequestCompress = { audio -> audioToCompress = audio },
                onRequestCompressAll = { showCompressAllDialog = true }
            )
        }
    }

    // --- DIÁLOGOS DE CONFIRMAÇÃO ---
    fileToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = { Text(text = strings.deleteDialogTitle) },
            text = { Text(text = strings.deleteDialogText(target.name, target.formattedSize())) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDuplicate(target)
                        fileToDelete = null
                    }
                ) {
                    Text(strings.deleteBtn, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (showDeleteAllDuplicatesDialog) {
        val extras = viewModel.getExtraDuplicateFiles()
        val totalExtraMb = String.format("%.2f", extras.sumOf { it.sizeBytes } / (1024.0 * 1024.0))
        AlertDialog(
            onDismissRequest = { showDeleteAllDuplicatesDialog = false },
            title = { Text(text = strings.deleteExtrasDialogTitle) },
            text = { Text(text = strings.deleteExtrasDialogText(extras.size, totalExtraMb)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAllDuplicatesDialog = false
                        viewModel.deleteAllExtraDuplicates()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.deleteExtrasConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDuplicatesDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    audioToCompress?.let { target ->
        AlertDialog(
            onDismissRequest = { audioToCompress = null },
            title = { Text(text = strings.compressDialogTitle) },
            text = { Text(text = strings.compressDialogText(target.name, target.formattedSize())) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.compressAudio(target)
                        audioToCompress = null
                    }
                ) {
                    Text(strings.compressBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { audioToCompress = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (showCompressAllDialog) {
        val pendingCount = viewModel.audios.count {
            it.status == AudioStatus.IDLE || it.status == AudioStatus.ERROR
        }
        AlertDialog(
            onDismissRequest = { showCompressAllDialog = false },
            title = { Text(text = strings.compressAllDialogTitle) },
            text = { Text(text = strings.compressAllDialogText(pendingCount)) },
            confirmButton = {
                Button(
                    onClick = {
                        showCompressAllDialog = false
                        viewModel.compressAllAudios()
                    }
                ) {
                    Text(strings.startQueueBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompressAllDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}

@Composable
private fun DuplicatesTabContent(
    viewModel: CleanerViewModel,
    strings: AppStrings,
    onRequestDelete: (WhatsappFile) -> Unit,
    onRequestDeleteAllExtras: () -> Unit
) {
    if (viewModel.duplicates.isEmpty() && !viewModel.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = strings.noDuplicates,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val extras = viewModel.getExtraDuplicateFiles()
    val extraMb = String.format("%.2f", extras.sumOf { it.sizeBytes } / (1024.0 * 1024.0))

    Column(modifier = Modifier.fillMaxSize()) {
        if (extras.isNotEmpty()) {
            Button(
                onClick = onRequestDeleteAllExtras,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                enabled = !viewModel.isDeletingDuplicates,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(
                    if (viewModel.isDeletingDuplicates) strings.deletingExtrasBtn
                    else strings.deleteExtrasBtn(extras.size, extraMb)
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            items(viewModel.duplicates, key = { it.hash }) { group ->
                val sortedFiles = group.files.sortedBy { it.file.lastModified() }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = strings.identicalCopies(sortedFiles.size),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        sortedFiles.forEachIndexed { index, file ->
                            val isOriginal = index == 0
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${file.name} (${file.formattedSize()})",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isOriginal) {
                                    Text(
                                        text = strings.originalTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                } else {
                                    TextButton(
                                        onClick = { onRequestDelete(file) },
                                        enabled = !viewModel.isDeletingDuplicates
                                    ) {
                                        Text(strings.deleteBtn, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudiosTabContent(
    viewModel: CleanerViewModel,
    strings: AppStrings,
    onRequestCompress: (WhatsappFile) -> Unit,
    onRequestCompressAll: () -> Unit
) {
    if (viewModel.audios.isEmpty() && !viewModel.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = strings.noAudios,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val pendingCount = viewModel.audios.count {
        it.status == AudioStatus.IDLE || it.status == AudioStatus.ERROR
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (viewModel.isCompressingAll) {
            OutlinedButton(
                onClick = { viewModel.cancelBatchCompression() },
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(strings.cancelQueueBtn)
            }
        } else if (pendingCount > 0) {
            Button(
                onClick = onRequestCompressAll,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Text(strings.compressAllBtn(pendingCount))
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            items(viewModel.audios, key = { it.file.absolutePath }) { audio ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = audio.name,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.currentSize(audio.formattedSize()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            when (audio.status) {
                                AudioStatus.IDLE, AudioStatus.ERROR -> {
                                    Button(
                                        onClick = { onRequestCompress(audio) },
                                        enabled = !viewModel.isCompressingAll
                                    ) {
                                        Text(if (audio.status == AudioStatus.ERROR) strings.retryBtn else strings.compressBtn)
                                    }
                                }
                                AudioStatus.COMPRESSING -> {
                                    Text(
                                        text = "${(audio.progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                AudioStatus.DONE -> {
                                    Text(
                                        text = strings.doneTag,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                AudioStatus.NO_SAVING -> {
                                    Text(
                                        text = strings.optimizedTag,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (audio.status == AudioStatus.COMPRESSING) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { audio.progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (audio.statusMessage.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = audio.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = when (audio.status) {
                                    AudioStatus.ERROR -> MaterialTheme.colorScheme.error
                                    AudioStatus.DONE -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
