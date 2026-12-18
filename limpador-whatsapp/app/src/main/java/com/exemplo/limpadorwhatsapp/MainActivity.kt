package com.exemplo.limpadorwhatsapp

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.exemplo.limpadorwhatsapp.ui.MainScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    // Passamos as duas funções para a MainScreen
                    MainScreen(
                        checkStoragePermission = { hasAllFilesPermission() },
                        onRequestPermission = { requestAllFilesPermission() }
                    )
                }
            }
        }
    }

    // Verifica se o app já tem a permissão de Acesso a Todos os Arquivos
    private fun hasAllFilesPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11 (API 30) ou superior
            Environment.isExternalStorageManager()
        } else {
            // Android 10 ou inferior usa as permissões antigas do Manifest
            true
        }
    }

    // Abre a tela de configurações do Android para o usuário ativar a permissão
    private fun requestAllFilesPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                // Tenta abrir direto na página do seu aplicativo
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (e: Exception) {
                // Plano B: se o fabricante do celular bloquear o atalho direto,
                // abre a lista geral de apps com acesso a arquivos
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                startActivity(intent)
            }
        }
    }
}
