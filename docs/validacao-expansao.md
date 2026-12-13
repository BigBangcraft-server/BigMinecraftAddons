# Validação da expansão da Central

Ambientes locais de 13 de dezembro de 2026 com Minecraft 1.21.1, Java 21, Fabric Loader 0.20.1, Cobblemon 1.8.4 e owo-lib 0.12.15.4+1.21. Nos testes de integração foram usados Raid Dens 0.14.6, BigBangDungeon 1.1.1, BigBangGyms 0.3.0 e BigBangEssentials builds 1543 e 1545 com SQLite.

| Recurso | Evidência de jogo | Verificação defensiva |
| --- | --- | --- |
| Perfil | Prévia 3D em dois clientes, histórico com duas temporadas e moldura conquistada. Uma conta visitante perdeu acesso quando o dono voltou a deixar o perfil privado. | Consentimento por dono. O servidor confere a posse do favorito, do título e do cosmético. |
| Conquistas | Sortudo por captura, Monocromático com seis shinies, Especialista após a batalha, Explorador após quatro dificuldades, Invencível com sequência de uma vitória nativa e Magnata após venda. | O prêmio de Sortudo aguardou espaço e entregou exatamente três Bolas Ultra após duas tentativas. Testes de IDs, repetição de resultados, título bloqueado, alteração de limiar e recibo persistido. |
| Pesquisas | Capturas com prêmio em itens e cosmético na coleção, vitória com crédito de 2.500 PokéCoins e expedição com uma esmeralda. | Semana vencida, ID inexistente, objetivo incompleto, inventário cheio e repetição. O SQLite registrou um único crédito de 2.500. O recibo exige titular, valor, referência, moeda e mudança de saldo correspondentes. |
| Calendário | Inscrição, filtro semanal, acompanhamento de evento aberto, aviso, vencedores no histórico e viagem ao destino configurado. | Horários, lotação, posição válida, inscrição e liberação por marco coletivo. O aviso de início só é enfileirado para inscritos ou seguidores. |
| Grupos | Duas contas entraram em grupo de raid e em grupo de trocas por convite. A chave ainda estava com cada jogador ao fechar o grupo. | Remover a chave antes da aprovação bloqueou a admissão. Testes de destinatário, liderança, capacidade, expiração e clique obsoleto. A entrada real da raid consumiu a chave e o servidor registrou a vitória. |
| HUD | O progresso de uma captura mudou com a Central fechada. No combate do Cobblemon, o HUD se ocultou. | Até três fixações por conta e ambiente. A assinatura do HUD aceita leitura. A entrega de prêmios valida a assinatura das missões. Com a opção do servidor desativada, o cliente ficou sem o quadro. |
| Meta coletiva | Uma captura atualizou o total e a contribuição pessoal, o resgate deu três esmeraldas e o marco final liberou o botão de viagem. | Limiares de contribuição e total, vigência e resgate único. A viagem continua sujeita às verificações do calendário. |
| Itens | Os dez itens de campo foram usados. O ticket emitiu chave pessoal. A zona de pesca negou o arremesso sem passe e o servidor registrou a boia após usar o passe. A Caixa Misteriosa mostrou a barra e depois o item revelado. | Cancelamento, inventário cheio, espera entre usos, sorteio estável, faixa de bônus e limite da área de pesca. Com o módulo desativado, o Energético ficou no inventário e o jogador permaneceu sem efeitos. |
| Avisos | O aviso de evento chegou depois de uma reconexão e reinício. O ginásio aprovado chegou ao titular offline. O anúncio de 200 PokéCoins gerou venda com líquido de 190, aviso de venda para o dono e aviso de retirada para o comprador. | Consultas e leitura do mercado pelo UUID do titular. O comprador viu apenas seus avisos. A aprovação sem permissão e a repetição da revisão foram recusadas. |
| Passe | Uma captura deu 10 XP e liberou dois níveis no passe de teste. O destaque apareceu na primeira visita e sumiu na segunda. Foi possível resgatar nível anterior e aplicar cosmético no perfil. Com os mesmos 10 XP, a trilha opcional liberou Luzes da Trilha, que apareceu na coleção, e manteve Aurora da Trilha bloqueada até 20 XP. | Testes de prazos, nível 50, reabertura, limites, resgate único e cosméticos da própria conta. O clique repetido na trilha adicional preservou um único resgate e os dois prêmios da trilha principal continuaram disponíveis. |

## Evidências

- `run/trainer-preview/phase1/` contém os testes de perfil, HUD, itens, raid, metas, passe e aviso depois do reinício.
- `passe-trilha-cosmetica.png`, `passe-trilha-resgate.png` e `passe-trilha-colecao.png`, em `phase1/`, mostram os dois limiares da trilha, o resgate e o prêmio na coleção.
- `run/trainer-preview/interop/` contém o teste com SQLite, os avisos dos dois lados do PokéMarket, os convites, a aprovação do ginásio e a sequência ranqueada recuperada.
- `run/trainer-preview/dungeon-integration/` contém as quatro tentativas das Ruínas do Farol. O condutor automatizado de laboratório usou o fluxo de combate do Dungeon e do Cobblemon. A pesquisa e o resgate foram conferidos no cliente.

Execute `./gradlew --offline --no-daemon build journeyPack` para rodar a suíte e gerar o JAR e o pacote da Jornada. As evidências de cliente e servidor ficam nos diretórios de execução ignorados pelo Git.

A suíte executou 73 testes do Big Minecraft Addons, 28 do BigBangDungeon e 41 do BigBangGyms. O teste focado do repositório SQLite de avisos do BigBangEssentials também passou.

Os testes usaram jogadores e mundos de laboratório. A verificação do incenso cobre ativação, duração, dimensão e peso do tipo. A frequência de encontros com muitos jogadores simultâneos permanece sem medição. Os resultados de campeonato foram verificados pelo cadastro de eventos da Central. A instalação Fabric usada nesta validação não carregou o BigBang Tournaments.
