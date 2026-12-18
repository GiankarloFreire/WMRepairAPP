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
import com.exemplo.limpadorwhatsapp.viewmodel.CleanerViewModel

@Composable
fun MainScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    checkStoragePermission: () -> Boolean,
    onRequestPermission: () -> Unit,
    viewModel: CleanerViewModel = viewModel()
) {
    var hasPermission by remember { mutableStateOf(checkStoragePermission()) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }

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
        // Cabeçalho com Logo + Título WMRepair + Botão de Tema
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_wmrepair_logo),
                    contentDescription = "Logo WMRepair",
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "WMRepair",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            OutlinedButton(
                onClick = onToggleTheme,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(if (isDarkTheme) "☀️ Claro" else "🌙 Escuro")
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
                        text = "Permissão necessária",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "No Android 11+, você precisa autorizar o acesso a todos os arquivos para que o WMRepair encontre e limpe duplicatas ou áudios do WhatsApp.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Conceder Permissão")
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
                    text = "Espaço liberado",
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
            Text(if (viewModel.isLoading) "Analisando arquivos..." else "Analisar WhatsApp")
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
            "Duplicatas (${viewModel.duplicates.size})",
            "Áudios (${viewModel.audios.size})"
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
                onRequestDelete = { file -> fileToDelete = file },
                onRequestDeleteAllExtras = { showDeleteAllDuplicatesDialog = true }
            )
            1 -> AudiosTabContent(
                viewModel = viewModel,
                onRequestCompress = { audio -> audioToCompress = audio },
                onRequestCompressAll = { showCompressAllDialog = true }
            )
        }
    }

    // --- DIÁLOGO DE CONFIRMAÇÃO: APAGAR DUPLICATA INDIVIDUAL ---
    fileToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = { Text(text = "Apagar arquivo?") },
            text = {
                Text(
                    text = "Tem certeza que deseja apagar permanentemente:\n\n${target.name}\nTamanho: ${target.formattedSize()}"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDuplicate(target)
                        fileToDelete = null
                    }
                ) {
                    Text("Apagar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- DIÁLOGO DE CONFIRMAÇÃO: APAGAR TODAS AS CÓPIAS EXTRAS ---
    if (showDeleteAllDuplicatesDialog) {
        val extras = viewModel.getExtraDuplicateFiles()
        val totalExtraMb = extras.sumOf { it.sizeBytes } / (1024.0 * 1024.0)
        AlertDialog(
            onDismissRequest = { showDeleteAllDuplicatesDialog = false },
            title = { Text(text = "Apagar cópias extras?") },
            text = {
                Text(
                    text = "Serão apagadas ${extras.size} cópias duplicadas (${String.format("%.2f MB", totalExtraMb)}).\n\nO arquivo original (mais antigo) de cada grupo será mantido intacto."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAllDuplicatesDialog = false
                        viewModel.deleteAllExtraDuplicates()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Apagar Extras")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDuplicatesDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- DIÁLOGO DE CONFIRMAÇÃO: COMPRIMIR ÁUDIO INDIVIDUAL ---
    audioToCompress?.let { target ->
        AlertDialog(
            onDismissRequest = { audioToCompress = null },
            title = { Text(text = "Comprimir áudio?") },
            text = {
                Text(
                    text = "O arquivo ${target.name} (${target.formattedSize()}) será convertido para Opus 24kbps.\n\nO original só será apagado se a nova versão ficar realmente menor."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.compressAudio(target)
                        audioToCompress = null
                    }
                ) {
                    Text("Comprimir")
                }
            },
            dismissButton = {
                TextButton(onClick = { audioToCompress = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- DIÁLOGO DE CONFIRMAÇÃO: COMPRIMIR TODOS ---
    if (showCompressAllDialog) {
        val pendingCount = viewModel.audios.count {
            it.status == AudioStatus.IDLE || it.status == AudioStatus.ERROR
        }
        AlertDialog(
            onDismissRequest = { showCompressAllDialog = false },
            title = { Text(text = "Comprimir todos os áudios?") },
            text = {
                Text(
                    text = "Serão processados $pendingCount áudios pendentes em fila (um por vez) para Opus 24kbps.\n\nOs arquivos originais só serão apagados se as novas versões ficarem menores."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCompressAllDialog = false
                        viewModel.compressAllAudios()
                    }
                ) {
                    Text("Iniciar Fila")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompressAllDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun DuplicatesTabContent(
    viewModel: CleanerViewModel,
    onRequestDelete: (WhatsappFile) -> Unit,
    onRequestDeleteAllExtras: () -> Unit
) {
    if (viewModel.duplicates.isEmpty() && !viewModel.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Nenhuma duplicata encontrada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val extras = viewModel.getExtraDuplicateFiles()
    val extraMb = extras.sumOf { it.sizeBytes } / (1024.0 * 1024.0)

    Column(modifier = Modifier.fillMaxSize()) {
        if (extras.isNotEmpty()) {
            Button(
                onClick = onRequestDeleteAllExtras,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                enabled = !viewModel.isDeletingDuplicates,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(
                    if (viewModel.isDeletingDuplicates) {
                        "Apagando cópias..."
                    } else {
                        "Apagar ${extras.size} cópias extras (${String.format("%.2f MB", extraMb)})"
                    }
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(viewModel.duplicates, key = { it.hash }) { group ->
                // Ordena do mais antigo para o mais novo para destacar o original
                val sortedFiles = group.files.sortedBy { it.file.lastModified() }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${sortedFiles.size} cópias idênticas",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        sortedFiles.forEachIndexed { index, file ->
                            val isOriginal = index == 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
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
                                        text = "Original",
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
                                        Text("Apagar", color = MaterialTheme.colorScheme.error)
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
    onRequestCompress: (WhatsappFile) -> Unit,
    onRequestCompressAll: () -> Unit
) {
    if (viewModel.audios.isEmpty() && !viewModel.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Nenhum áudio encontrado.",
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Cancelar Fila")
            }
        } else if (pendingCount > 0) {
            Button(
                onClick = onRequestCompressAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                Text("Comprimir Todos ($pendingCount pendentes)")
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(viewModel.audios, key = { it.file.absolutePath }) { audio ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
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
                                    text = "Tamanho atual: ${audio.formattedSize()}",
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
                                        Text(if (audio.status == AudioStatus.ERROR) "Tentar de novo" else "Comprimir")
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
                                        text = "✓ Pronto",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                AudioStatus.NO_SAVING -> {
                                    Text(
                                        text = "Otimizado",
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
