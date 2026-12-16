# Perfil, objetivos fixados e pesquisas semanais

## Jogar

- Abra **B → Início → Meu perfil** ou use `/perfil`. O perfil começa privado. Use **Visibilidade** para permitir a consulta por outros jogadores conectados com `/perfil <treinador>`. Também é possível consultar um perfil público clicando no treinador com a mão principal vazia enquanto agacha. A página exibe o personagem 3D, título, insígnias disponíveis, estatísticas registradas, Pokémon favorito e histórico de temporadas. As molduras e os fundos da coleção aparecem no mesmo perfil.
- Escolha o favorito entre os Pokémon no time. Depois da escolha, ele também aparece quando estiver no PC. O perfil deixa de exibir um Pokémon que o jogador perdeu ou trocou.
- Abra **Conquistas e títulos** no perfil ou use `/conquistas`. Abra uma conquista concluída para equipar ou remover o título e resgatar o prêmio, se houver.
- O placar lateral mostra jogadores conectados, latência, diárias e insígnias. O limite de treino, a graduação, as medalhas e o Elo aparecem quando a integração correspondente está disponível.
- Clique em **Fixar** num cartão de missão disponível e volte ao jogo para ver seu progresso no placar. Você pode acompanhar até três objetivos. Clique em **Desafixar** para retirar um objetivo. Missões resgatadas e diárias vencidas saem automaticamente. Use `/placar` para alternar a visibilidade.
- Abra **B → Início → Pesquisas semanais** ou use `/pesquisas`. Clique numa pesquisa concluída para resgatar. O próximo ciclo começa às segundas-feiras à meia-noite, no horário de São Paulo.

## Configurar

No servidor, a primeira execução cria `config/bigminecraftaddons/achievements.json` e `config/bigminecraftaddons/weekly_hunts.json`. Os comandos `/bmachievements reload` e `/bmahunts reload` exigem permissão de nível 2. Configurações inválidas geram erro e preservam o catálogo em uso. A rotação semanal é salva no mundo e continua a mesma até a segunda-feira seguinte, inclusive após reiniciar.

| Arquivo | Conteúdo |
| --- | --- |
| [Conquistas](../src/main/resources/data/bigminecraftaddons/achievement_defaults.json) | Cada entrada tem ID estável, nome, título, métrica, meta, `points` e `reward` opcionais. O prêmio oferece `item` com `count` ou `cosmetic`. Use o mesmo ID durante toda a vida da conquista. |
| [Pesquisas](../src/main/resources/data/bigminecraftaddons/weekly_hunt_defaults.json) | Até uma pesquisa por dificuldade a cada semana. Os filtros de captura incluem espécie, tipo, shiny, escala mínima, IVs perfeitos e espécies distintas. A vitória de raid aceita um mínimo de estrelas. Vitórias comuns das pesquisas contam contra selvagens ou NPCs. Cada prêmio usa `item` com `count`, uma moldura em `cosmetic` ou um valor inteiro em `coins`. PokéCoins exigem a API de crédito com recibo do BigBangEssentials. |
| Layout dos novos menus | Edite `config/bigminecraftaddons/menus/services/bigminecraftaddons.json` no cliente. `player_preview_slot` indica o cartão com o perfil do personagem. |
| Preferências do HUD | Edite os arquivos criados em `config/bigminecraftaddons/hud/` com o jogo fechado. Cada arquivo corresponde a um jogador num servidor ou mundo. |

O placar aceita `visible`, `hide_in_battle`, `corner` com `middle_right` (padrão), `top_left`, `top_right`, `bottom_left` ou `bottom_right` e `width` de 110 a 220 (padrão de 132). O campo `opacity` ajusta o trilho das barras de progresso entre 15 e 100. O placar fica no centro vertical da lateral direita por padrão e ajusta a posição quando precisa liberar espaço para o minimapa. Durante batalhas do Cobblemon, o placar fica oculto por padrão.

Um `treinador.json` padrão da versão anterior ganha os atalhos em memória após a atualização. Se a sua Central já é personalizada, adicione os widgets `service` com os comandos `perfil` e `pesquisas` na aba desejada. O caminho e os slots dos cartões seguem o [guia de menus de serviços](menus-servicos.md).

## Persistência e permissões

O servidor persiste as estatísticas, a seleção de título, a visibilidade e a pesquisa do jogador. O perfil começa a registrar capturas e batalhas a partir da instalação. A sequência ranqueada e as dificuldades concluídas são consultadas nos registros dos respectivos provedores. Capturas vêm da confirmação do Cobblemon. O Dungeon informa uma vitória após gravar o resultado da tentativa. O Raid Dens precisa confirmar o resultado para o jogador com uma entrada paga.

A Central consulta a identidade de quem abriu o menu. Só o dono pode ajustar a exposição e selecionar o título ou favorito. A consulta pública exige consentimento do treinador. Resgates semanais validam a semana, o objetivo, o estado do resgate e espaço para a pilha completa. O mod recusa pagamentos no inventário temporário de expedição. A assinatura do HUD autoriza a leitura do quadro do próprio jogador. O cliente oficial solicita resgates da Jornada pela tela de missões. O servidor exige a assinatura de missões e verifica os dados do próprio jogador antes de conceder qualquer item.


## Critérios de conquistas

`monotype_wins` acompanha as vitórias separadamente por tipo e usa a maior contagem. A equipe registrada na batalha precisa compartilhar o mesmo tipo entre todos os membros. `shiny_party` retém o maior número de shinies que já estiveram juntos na equipe. `dungeon_grades` consulta as quatro dificuldades das Ruínas do Farol. `ranked_streak` lê a melhor sequência confirmada pelo Mirror Trainers. `seasons` conta temporadas em que a conta recebeu XP. `market_sales` soma o valor líquido das operações concluídas como vendedor e requer a versão do BigBangEssentials com a API de vendas concluídas. Os saldos e dados econômicos nunca vêm do cliente.

O catálogo padrão inclui as novas conquistas. Se o mundo já tiver um arquivo próprio, inclua as entradas desejadas do [catálogo padrão](../src/main/resources/data/bigminecraftaddons/achievement_defaults.json) e rode o comando de recarga. Use os IDs existentes para preservar os resgates.

## PokéCoins nas pesquisas

A solicitação fica em processamento até o retorno da economia. Uma resposta incerta reaproveita o identificador do crédito. A próxima tentativa recebe um novo identificador somente quando a economia confirma uma recusa sem mudança de saldo. A combinação de jogador, semana e pesquisa identifica o prêmio em mundos que compartilham a mesma economia.
