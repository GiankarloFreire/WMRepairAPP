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
# WMRepairAPP
Desenvolvimento de aplicativo de reparo de memória de celular, acessando a memória de armazenamento do dispositivo, liberando o espaço na memória interna do dispositivo, identificando arquivos duplicados do whatsapp, e fornecendo a opção de deletar as duplicatas, também identificando todos os arquivos de audio do whatsapp e fornecendo a opção de redimensionar o arquivo de audio e apagando o que ocupa mais espaço.

a viabilidade varia drasticamente entre Android e iOS.
No Android: É totalmente viável. Você consegue acessar as pastas de mídia do WhatsApp (com as devidas permissões do sistema), calcular hashes para achar duplicatas, comprimir áudios e apagar os arquivos antigos.
No iOS (iPhone): Não é possível. A Apple impõe um isolamento rigoroso (sandboxing) onde nenhum aplicativo de terceiros pode acessar, listar ou apagar arquivos internos de outros aplicativos (como o WhatsApp).
O que você precisa saber sobre as permissões no Android

Desde o Android 11+, o Google mudou as regras de armazenamento para o chamado Scoped Storage, e as pastas do WhatsApp mudaram de lugar. Para que seu app funcione em aparelhos modernos:

Caminho dos arquivos: O WhatsApp fica em Android/media/com.whatsapp/WhatsApp/Media/.
Permissão necessária: Seu app precisará solicitar a permissão especial MANAGE_EXTERNAL_STORAGE (Acesso a todos os arquivos) ou usar o Storage Access Framework (SAF) para pedir ao usuário que selecione manualmente a pasta Media do WhatsApp.
Atenção à Google Play Store: O Google é bem rigoroso ao aprovar apps com MANAGE_EXTERNAL_STORAGE. Você precisará justificar claramente que a função principal do app é gerenciamento/limpeza de arquivos (o que o seu app faz).

Como funcionam os dois recursos principais na prática
Detecção de duplicatas: Em vez de comparar apenas o nome do arquivo, o ideal é gerar um hash criptográfico (como MD5 ou SHA-256) de cada arquivo. Se dois arquivos tiverem o mesmo hash, eles são idênticos byte a byte, mesmo com nomes diferentes. Depois, basta exibir para o usuário escolher quais apagar.
Redimensionamento (compressão) de áudios: Os áudios do WhatsApp já costumam vir no formato Opus (.opus), que é muito leve. Porém, se houver arquivos .mp3, .wav ou .m4a pesados (ou áudios Opus com bitrate mais alto), seu app pode usar a biblioteca FFmpeg para reencodá-los em uma taxa de bits menor (ex: 24k ou 32k em formato Opus ou AAC), salvar o novo arquivo, verificar se ele realmente ficou menor e então apagar o original.

Linguagem de programação e tecnologias sugeridas

Como o app lida com sistema de arquivos nativo, permissões do Android e processamento pesado (hashing e compressão de áudio), a melhor escolha é nativa para Android.

Tecnologia,Papel no Projeto,Por que escolher?
Kotlin,Linguagem principal (Android Nativo),"É a linguagem oficial do Google para Android. Garante acesso direto, rápido e sem limitações às APIs de arquivo (File, DocumentFile) e permissões."
Jetpack Compose,Interface (UI),Permite criar telas modernas e reativas com menos código do que os antigos arquivos XML.
Coroutines (Kotlin),Processamento em segundo plano,"Essencial para ler centenas de arquivos, gerar hashes e comprimir áudios sem travar a tela do usuário."
FFmpegKit,Motor de compressão de áudio,A biblioteca mais confiável para converter e comprimir praticamente qualquer formato de áudio direto no celular.

Alternativa para multiplataforma: Você poderia usar Flutter (Dart), mas mesmo assim teria que escrever código nativo em Kotlin por baixo dos panos (usando Platform Channels) para lidar com as permissões do Android, e a versão para iOS continuaria bloqueada pela Apple. Por isso, ir direto de Kotlin + Jetpack Compose é o caminho mais curto e robusto.

Conceito Visual
Paleta: Gradiente de azul profundo (confiança, armazenamento/sistema) para verde vibrante (WhatsApp, limpeza e espaço liberado).
Símbolo: Ícone em formato squircle (padrão de apps Android) combinando um anel de reparo/reciclagem de memória, um balão de mensagem/chip estilizado e ondas de áudio embutidas em um monograma sutil W.
