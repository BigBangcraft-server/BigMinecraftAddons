# Descrição proposta para avaliação • não publicada

## Português

Estamos testando uma opção de conteúdo visual para a asa Monarca Solar. A versão normal não inclui o piloto. Na versão de laboratório, o recurso vem desligado e exige adesão no cliente e no servidor. Usa apenas a conexão Fabric já aberta com o servidor local autenticado. O cliente envia um desafio aleatório e a versão do formato a cada 25 segundos. Se faltar a arte validada, pede seu hash. A identidade já autenticada no jogo vincula a prova à sessão. Não enviamos lista de mods, arquivos pessoais ou credenciais.

A atualização contém uma imagem PNG de 40 × 48 pixels e uma escolha entre espessuras já programadas, ou uma instrução fixa para voltar à arte original. Os dados assinados ocupam até 8 KiB de conteúdo. O jogo guarda a versão verificada em bigminecraftaddons-content-v1 na pasta do jogo. É possível desativar a opção e apagar esse cache com o jogo fechado. O recurso não abre conexões externas, executa código recebido, troca JARs ou altera perfis. Se a validação falhar, a arte original permanece disponível.

## English

We are testing an optional visual update for the Monarca Solar wing. The standard build excludes this pilot. The lab build defaults to off and requires both client and server opt-in. It uses the existing Fabric connection to an authenticated local server. Every 25 seconds the client sends a random challenge and the supported format version. On a cache miss it requests the offered content by hash. The proof is bound to the authenticated game identity. No mod lists, personal files or credentials are sent.

The signed content is limited to 8 KiB. It contains a 40 × 48 PNG and a fixed choice of built-in wing thickness, or a reset to the original artwork. Verified content is cached under bigminecraftaddons-content-v1 in the game directory. Players can disable the option and remove that cache while the game is closed. This feature makes no external connections, runs no received code, replaces no JARs and does not modify launcher profiles. Built-in artwork remains available if validation fails.

## Draft to CurseForge Support • unsent

Subject — Optional signed cosmetic data over Fabric play packets

Could you confirm whether an opt-in Fabric mod may receive signed cosmetic data over its existing game connection under your Code and File Safety Policy? Our local pilot accepts one bounded PNG and a fixed JSON preset or reset, verifies Ed25519 signatures and SHA-256, and caches up to one release in its own directory. No downloaded code, scripts, shaders, archives, arbitrary URLs, JAR replacement or profile edits are supported. Before considering a multiplayer release, what disclosures, source samples, server identity checks and review steps would you require? Would content-only changes require a separate submission?

[Code and File Safety Policy](https://support.curseforge.com/support/solutions/articles/9000305672-code-and-file-safety-policy)
