package com.exemplo.limpadorwhatsapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.exemplo.limpadorwhatsapp.viewmodel.CleanerViewModel

@Composable
fun MainScreen(
    checkStoragePermission: () -> Boolean,
    onRequestPermission: () -> Unit,
    viewModel: CleanerViewModel = viewModel()
) {
    // Estado que guarda se a permissão está ativa ou não
    var hasPermission by remember { mutableStateOf(checkStoragePermission()) }

    // Estado da aba selecionada: 0 = Duplicatas, 1 = Áudios
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // Observa quando o usuário volta das Configurações do Android para atualizar a tela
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
        Text(
            text = "Limpador de WhatsApp",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Se ainda NÃO tiver permissão, mostra o cartão de aviso e para aqui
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
                        text = "No Android 11+, você precisa autorizar o acesso a todos os arquivos para que o app consiga encontrar e apagar duplicatas ou áudios do WhatsApp.",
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

        // Espaço liberado na sessão
        val savedMb = viewModel.totalSavedBytes / (1024.0 * 1024.0)
        Text(
            text = "Espaço liberado: ${String.format("%.2f MB", savedMb)}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.scanWhatsapp() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !viewModel.isLoading
        ) {
            Text(if (viewModel.isLoading) "Analisando arquivos..." else "Analisar WhatsApp")
        }

        if (viewModel.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Títulos das abas com a quantidade atual de cada lista
        val tabs = listOf(
            "Duplicatas (${viewModel.duplicates.size})",
            "Áudios (${viewModel.audios.size})"
        )

        // Barra de abas (TabRow)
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

        // Conteúdo exibido conforme a aba ativa
        when (selectedTabIndex) {
            0 -> DuplicatesTabContent(
                viewModel = viewModel
            )
            1 -> AudiosTabContent(
                viewModel = viewModel
            )
        }
    }
}

// --- CONTEÚDO DA ABA 1: DUPLICATAS ---
@Composable
private fun DuplicatesTabContent(viewModel: CleanerViewModel) {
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

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(viewModel.duplicates) { group ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "${group.files.size} cópias idênticas",
                        fontWeight = FontWeight.Bold
                    )
                    group.files.forEach { file ->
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
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(onClick = { viewModel.deleteDuplicate(file) }) {
                                Text("Apagar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- CONTEÚDO DA ABA 2: ÁUDIOS ---
@Composable
private fun AudiosTabContent(viewModel: CleanerViewModel) {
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

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(viewModel.audios) { audio ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = audio.name, fontWeight = FontWeight.Medium)
                        Text(
                            text = "Tamanho atual: ${audio.formattedSize()}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(onClick = { viewModel.compressAudio(audio) }) {
                        Text("Comprimir")
                    }
                }
            }
        }
    }
}
