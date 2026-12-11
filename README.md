# Sword Client — Android starter

Projeto inicial em Java para Android Studio.

## Incluído
- Tela inicial escura com módulos INICIA, SKIN, PERSONALIZA e MIC (os três últimos são apenas itens visuais nesta versão).
- Seletor de aplicativos instalados usando intents de launcher.
- Campos para endereço e porta, com validação e salvamento local.
- Abertura do aplicativo escolhido.
- Menu flutuante básico, arrastável, após autorização explícita de sobreposição.
- Notificação persistente enquanto o menu flutuante está ativo.

## Abrir e compilar
1. Extraia o ZIP.
2. Abra a pasta `SwordClientAndroid` no Android Studio.
3. Aguarde a sincronização do Gradle.
4. Compile com **Build > Build APK(s)**.

Requisitos sugeridos: Android Studio recente, JDK 17 e SDK Android 35.

## Limitações importantes
- Este projeto é um ponto de partida; não foi compilado nem testado em aparelho nesta entrega.
- IP e porta são armazenados e validados, mas não são enviados automaticamente ao Minecraft. A conexão deve ser feita na interface normal do jogo.
- Não injeta código, não lê/escreve memória do jogo e não altera partidas.
- SKIN, PERSONALIZA e MIC ainda são espaços visuais, sem funções implementadas.
- O Android pode limitar serviços em segundo plano e sobreposições conforme versão, fabricante e permissões.

## Atualização dos módulos
- INICIA: tela de seleção de app e inicialização.
- SKIN: abre o seletor de imagens e salva a imagem escolhida como referência local; ainda não importa a skin no Minecraft.
- PERSONALIZA: permite escolher e salvar uma cor de destaque.
- MIC: explica e solicita permissão de microfone; não grava áudio nesta versão.
- Não há hacks, cheats, automação de combate, leitura de memória ou alteração do Minecraft.

## Menu visual (KsMenu)
- Botão "ABRIR MENU (VISUAL)" na tela inicial anexa o menu lateral com cards (COMBATE, ESP, RENDER, WORLD, MISC) à tela do app.
- É somente visual: interruptores, sliders e opções mudam de estado e agora salvam suas configurações localmente; não executam funções dentro do Minecraft. Não há código nativo, injeção nem comunicação com o Minecraft.
- O ajuste de cores (MISC > Cores) altera o tema do próprio menu e mantém a preferência salva.
- Depois de tocar em INICIAR, o menu flutuante tem a opção "Menu KS (visual)", que abre o mesmo menu por cima do app aberto (exige a permissão de sobreposição). FECHAR remove a janela.


## Correção aplicada nesta revisão
- Os estados dos interruptores, sliders e escolhas do menu visual são salvos em SharedPreferences e restaurados ao reabrir o menu.
- Os passos nomeados iniciam no valor padrão definido em cada item.
- As cores do tema são restauradas ao abrir o menu.
- As opções continuam sendo configurações locais da interface; não há implementação de ações de gameplay ou comunicação com o Minecraft.


## Ajuste das opções do tema visual
- MISC > Cores mostra imediatamente os controles Fundo e Cor ativa.
- O controle de expandir/recolher ficou maior e mais fácil de tocar.
- Os valores de matiz aparecem em graus junto ao indicador de cor.
- As cores são aplicadas somente à interface e salvas localmente.


## Correção adicional das opções visuais
- A opção visual identificada no código é MISC > Cores; Fly, Speed, Auto Jump e AutoMLG não são opções de aparência do menu.
- A mudança de "Cor ativa" agora também atualiza os separadores coloridos já criados.
- O título deixa explícito que Cores personaliza o tema do menu, evitando confusão com opções do jogo.


## Build pelo GitHub Actions
- O workflow `.github/workflows/build.yml` compila o APK de debug com JDK 17 e Gradle 8.11.1.
- O APK é publicado como artefato `SwordClient-apk` na execução do workflow.
- Para baixar: abra **Actions** → **Build APK** → execução mais recente → **Artifacts**.

## Laboratório visual local
- A tela **LABORATÓRIO VISUAL (DEMO)** demonstra estilos ESP Box, ESP Line, ESP Name e marcação de blocos com entidades e minérios fictícios.
- A demonstração é desenhada dentro do próprio Sword Client. Ela não lê a tela, memória, entidades ou blocos do Minecraft e não funciona como X-Ray/ESP dentro do jogo.
- Não existe integração de renderização com o Bedrock neste repositório. Uma integração real exigiria uma API/modificação oficialmente suportada para o ambiente de teste; o menu Android isolado não consegue alterar o renderizador do Minecraft.
