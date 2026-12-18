<p align="center">
  <img src="assets/logo.svg" alt="WMRepair Logo" width="160" height="160" />
</p>

<h1 align="center">WMRepair</h1>

<p align="center">
  <strong>Limpador e Reparador de Armazenamento do WhatsApp</strong><br />
  Libere espaço, elimine duplicatas e otimize áudios pesados de forma inteligente.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?logo=jetpackcompose&logoColor=white" alt="Compose" />
  <img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License MIT" />
</p>

---

Aplicativo Android nativo desenvolvido em **Kotlin** e **Jetpack Compose** com **Material 3** para ajudar a liberar espaço na memória interna do dispositivo, identificando arquivos duplicados do WhatsApp e comprimindo arquivos de áudio pesados.

---

## Funcionalidades

- **Detecção de arquivos duplicados via SHA-256:** Varre recursivamente o diretório de mídia do WhatsApp (`Android/media/com.whatsapp/WhatsApp/Media`) e compara o hash criptográfico dos arquivos para encontrar cópias idênticas, mesmo com nomes diferentes.
- **Exclusão segura com confirmação:** Exibe grupos de duplicatas em abas organizadas e solicita confirmação via `AlertDialog` antes de remover qualquer arquivo permanentemente.
- **Listagem e compressão de áudios:** Identifica arquivos de áudio (`.opus`, `.mp3`, `.m4a`, `.wav`, `.aac`, `.ogg`), ordena dos mais pesados para os mais leves e permite comprimi-los para **Opus 24kbps** utilizando **FFmpegKit**.
- **Proteção contra perda de espaço:** O arquivo de áudio original só é excluído se a versão comprimida ficar realmente menor.
- **Interface moderna com Material 3:**
  - Navegação por abas (`TabRow`) separando **Duplicatas** e **Áudios**.
  - Alternância de **Tema Claro e Escuro** integrada ao sistema.
  - Verificação e solicitação automática da permissão `MANAGE_EXTERNAL_STORAGE` (Android 11+) com atualização em tempo real ao retornar das Configurações (`ON_RESUME`).
- **Processamento assíncrono:** Leitura de disco, cálculo de hash e compressão executados em segundo plano com **Kotlin Coroutines**, mantendo a interface fluida.

---

## 🛠️ Tecnologias Utilizadas

| Tecnologia | Finalidade |
| :--- | :--- |
| **Kotlin** | Linguagem principal (Android Nativo) |
| **Jetpack Compose** | Construção declarativa da interface (UI) |
| **Material 3** | Componentes visuais, `TabRow`, `AlertDialog` e temas claro/escuro |
| **Kotlin Coroutines** | Execução assíncrona em threads de I/O |
| **FFmpegKit** | Motor de reencodificação e compressão de áudio (`libopus`) |
| **MVVM** | Arquitetura de separação de responsabilidades |

---

## 🏗️ Arquitetura do Projeto

O projeto segue o padrão **MVVM (Model - View - ViewModel)**:

```text
limpador-whatsapp/
├── .gitignore
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
└── app/
    ├── build.gradle.kts
    └── src/
        └── main/
            ├── AndroidManifest.xml
            └── java/com/exemplo/limpadorwhatsapp/
                ├── MainActivity.kt          # Ponto de entrada, tema e permissões
                ├── model/
                │   └── WhatsappFile.kt      # Modelos de dados (WhatsappFile, DuplicateGroup)
                ├── data/
                │   └── StorageManager.kt    # Varredura, SHA-256, exclusão e FFmpeg
                ├── viewmodel/
                │   └── CleanerViewModel.kt  # Gerenciamento de estado e Coroutines
                └── ui/
                    └── MainScreen.kt        # Tela principal (TabRow, listas e diálogos)
