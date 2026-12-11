# Big Minecraft Addons

- Desenvolva em Java 21 para Minecraft 1.21.1 com Fabric e os mappings oficiais da Mojang. Use o Gradle Wrapper do repositório para compilar.
- Fixe as versões das dependências em `gradle.properties`. Ao atualizar o Cobblemon, confira também as versões das bibliotecas que ele inclui e que o Loom precisa carregar separadamente em desenvolvimento.
- Ao trocar a versão de Minecraft ou Cobblemon, revise o manifesto Fabric, o README e os ambientes de desenvolvimento.
- Mantenha `bigminecraftaddons` como namespace do mod e dos recursos próprios.
- Use as APIs e os eventos públicos do Fabric e do Cobblemon. Recorra a mixins quando a API pública não atender à necessidade.
- Mantenha o código comum compatível com servidor dedicado. Coloque renderização, telas e outras chamadas exclusivas do cliente em um ponto de entrada próprio.
- Anime itens no cliente a partir do progresso de uso do Minecraft. Prefira texturas pequenas, transformações do modelo e sinais de conclusão emitidos uma vez pelo servidor.
- Valide alterações com `./gradlew build`. Para mudanças de comportamento, exercite o fluxo com o Cobblemon em `./gradlew runClient` ou `./gradlew runServer`, conforme o lado afetado.
- Mantenha o JAR do addon com código e recursos próprios. Dependências de jogo são instaladas separadamente e arquivos locais como mundos, logs e configurações de teste ficam fora do Git.
