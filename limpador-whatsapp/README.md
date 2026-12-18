# Limpador de WhatsApp (Android)

Aplicativo Android desenvolvido em **Kotlin** e **Jetpack Compose** para liberar espaço na memória interna do dispositivo:
- Identificação de arquivos duplicados do WhatsApp via hash **SHA-256** e exclusão seletiva.
- Listagem de áudios do WhatsApp ordenados por tamanho e compressão para **Opus 24kbps** via **FFmpegKit**, removendo o arquivo original apenas se o novo for menor.

## Arquitetura
Padrão **MVVM** (`model`, `data`, `viewmodel`, `ui`).

## Requisitos
- Android Studio (Koala ou superior)
- Android 11+ (conceder permissão `MANAGE_EXTERNAL_STORAGE` ao executar)
