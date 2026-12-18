# Guia de desenvolvimento do APP


Vamos dividir este guia em três partes: fundamentos, arquitetura do aplicativo e o código comentado passo a passo.

Parte 1: Entendendo Kotlin e Jetpack Compose
O que é Kotlin (comparado ao Java)?

Kotlin é a linguagem oficial do Google para Android. Ele roda na mesma máquina virtual do Java (JVM), mas foi criado para ser mais seguro, enxuto e moderno. As principais diferenças que você vai notar logo de cara:

val vs var: Em vez de declarar o tipo antes (String nome = "Ana"), você usa val para valores imutáveis (parecido com const no JS ou final no Java) e var para valores que podem mudar.
Null Safety (Segurança contra nulos): No Java, o erro mais famoso é o NullPointerException. No Kotlin, uma variável String nunca pode ser nula. Se você quiser permitir nulo, precisa colocar uma interrogação: String?.
Sem ponto e vírgula (;): Não é necessário no final das linhas.
Data Classes: Para criar uma classe que só guarda dados (como um modelo de arquivo), basta escrever data class MeuArquivo(val nome: String, val tamanho: Long). O Kotlin gera automaticamente getters, setters, equals() e toString().
Coroutines (suspend): É a forma moderna do Kotlin fazer tarefas demoradas em segundo plano (como ler arquivos ou comprimir áudio) sem travar a tela do celular — muito parecido com async/await no JavaScript.
O que é Jetpack Compose (comparado ao HTML/CSS ou XML)?

Antigamente no Android, criava-se a tela em arquivos XML e conectava com o código Java. O Jetpack Compose muda isso para uma abordagem declarativa (muito parecida com React ou Flutter):

Tudo é função: Cada pedaço da tela é uma função Kotlin anotada com @Composable.
Estado (State): Você não busca um texto na tela para mudar o valor dele (txt.setText(...)). Você muda a variável de estado, e o Compose redesenha automaticamente apenas aquela parte da tela.
Modificadores (Modifier): Funcionam como o CSS — definem tamanho, espaçamento (padding), cor de fundo, alinhamento e ações de clique.
Parte 2: Arquitetura do Aplicativo (MVVM)

No Android moderno, usamos o padrão MVVM (Model - View - ViewModel) para não misturar código de tela com lógica de arquivos. Pense nisso como separar o HTML/CSS da lógica do servidor:

Model (WhatsappFile.kt): Define o formato dos dados (ex: um arquivo de áudio ou uma duplicata).
Logic / Repository (StorageManager.kt): Faz o trabalho pesado: varrer a pasta do WhatsApp, calcular o hash SHA-256 para achar duplicatas, comprimir áudios com FFmpeg e apagar arquivos.
ViewModel (CleanerViewModel.kt): É a ponte entre a tela e a lógica. Ele guarda o estado atual da tela (lista de duplicatas, lista de áudios, se está carregando, quanto espaço foi liberado) e dispara as tarefas em segundo plano usando Coroutines.
View (MainScreen.kt): Feita em Jetpack Compose. Ela apenas lê o estado do ViewModel, desenha os botões/listas e avisa o ViewModel quando o usuário clica em algo.

Parte 3: O Código Completo e Comentado

No Android Studio, ao criar um projeto Empty Activity (Compose), você precisará adicionar a biblioteca do FFmpeg no arquivo build.gradle.kts (Module: app) para a compressão de áudio funcionar:
dependencies {
    // Biblioteca FFmpegKit para comprimir áudios (ex: converter para Opus 24kbps)
    implementation("com.arthenica:ffmpeg-kit-min:6.0-2")
    // Para usar ViewModel junto com Jetpack Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
}


Também é preciso declarar a permissão no arquivo AndroidManifest.xml:

<!-- Permissão necessária no Android 11+ para acessar pastas de outros apps como o WhatsApp -->
<uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />


Agora, veja os 4 arquivos principais do app:

1. Model (WhatsappFile.kt)

Aqui definimos o que é um arquivo encontrado e o que é um grupo de duplicatas.

2. Lógica de Arquivos e FFmpeg (StorageManager.kt)

Esta classe contém os algoritmos reais: varrer pastas, gerar hash SHA-256 e comprimir áudios.

3. ViewModel (CleanerViewModel.kt)

Gerencia o estado da tela e conecta os cliques da interface com o StorageManager.

4. View (MainScreen.kt)

A interface visual construída com Jetpack Compose.

O que falta para rodar no celular?

Antes de clicar em "Analisar WhatsApp", o usuário precisa conceder a permissão MANAGE_EXTERNAL_STORAGE nas configurações do Android. No onCreate ou em um botão inicial, você pode abrir a tela de permissão usando Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION) passando o pacote do seu app.


