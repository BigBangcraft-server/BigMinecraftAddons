# Diário do Treinador · BigMonCraft — Além das Ruínas

Pressione **J** para ver a próxima tarefa. O comando **/jornada** abre diretamente a campanha no cliente. Para receber itens, entre na categoria e clique em **Resgatar**. O próximo objetivo fica disponível assim que o anterior termina. Guardar o prêmio para mais tarde não bloqueia a rota.

## O que o jogador encontra

| Aba | Uso |
| --- | --- |
| Início | Próximo objetivo da história, insígnias, diárias, resgates da campanha, personagem e dados da rede disponíveis. |
| Jornada | Seis passos de chegada e doze metas de campanha, incluindo os seis líderes e a Liga. |
| Guia | 21 lições sobre o servidor. O botão **Entendi** marca leitura. Não emite itens, rank, insígnias ou conclusão de atividades. |
| Pokémon | 29 pesquisas, incluindo os 18 tipos, espécies, evolução, nível, batalhas, ovos, pesca e troca. |
| Diárias | Uma captura, uma vitória e um terceiro desafio de treino ou pesca por jogador. Há 18 modelos. Renovação às 00h de São Paulo. |
| Desafios | 19 atividades de exploração, economia, competição, coleção, raid e expedição. Há atividades que precisam dos serviços abaixo. |
| Equipe e Chaves | Time sincronizado e consulta das sete chaves de raid. O nível da chave deve coincidir com o cristal. |
| Rede | Atalhos de jogador. A Central consulta a árvore de comandos enviada ao cliente. Botão indisponível indica comando ausente, sem permissão ou sem ação na raiz. O atalho de mercado prefere `/pokemarket browse`. |

### Como se joga

1. Abra o Diário, retire o lanche, escolha o inicial e confira a equipe. Visite o guia da praça e capture um Pokémon selvagem, em qualquer ordem. Presentes e trocas não substituem a captura.
2. Em **Rede → Promoção**, confirme Aprendiz no menu do Essentials. Vença o Vigia da Ponte e a líder do Lago. Só o resultado da prova oficial registra a insígnia. O Diário controla os créditos de missão. As regras de admissão e os limites de time pertencem ao RCT e às arenas.
3. Com a Água, confirme Desafiante e consulte **Rede → Expedições**. A Dungeon registra a insígnia `agua` e emite a primeira chave conforme o perfil do Farol. A Jornada não cria outra. A Chave da Jornada e a de Expedição são virtuais, pertencem às crates da rede e precisam das tabelas e benefícios configurados no Essentials.
4. Passe por Bosque, Basalto, Serra, Brejo e Eclipse. A sexta insígnia permite completar a Liga. Para Veterano, escolha dois caminhos distintos entre chegar ao ponto da Serra, registrar 20 capturas e resgatar um contrato. Repetir o mesmo marco não soma.
5. A rota de elite desta configuração usa um guardião e uma campeã. Depois de Veterano e das duas vitórias, confirme Campeão. Se já cumpriu a etapa seguinte antes de promover, reabra o Diário para sincronizar o novo alvo.
6. Explore as missões paralelas enquanto avança. O guia de serviços, as medalhas comunitárias, a fila de Elo e os eventos agendados não são obrigatórios para a Liga.

## Instalação da temporada

Execute `./gradlew build journeyPack` para gerar o ZIP em `build/distributions/`. O ZIP contém o addon, o datapack de rotas, modelos de configuração e documentação. Comece por esta página e copie apenas os conteúdos necessários para cada lado. Não inclui os mods de terceiros, o mapa ou credenciais. Teste em cópia do mundo. Preserve configurações personalizadas antes de mesclar os exemplos.

| Destino | Arquivo |
| --- | --- |
| Cliente e servidor | Mesmo JAR do Big Minecraft Addons da release em `mods/`. Use as versões de homologação abaixo. A comunicação de missões usa o protocolo v2. |
| Cliente | `config/bigminecraftaddons/menus/treinador.json`. O JAR já inclui [o modelo](../src/client/resources/assets/bigminecraftaddons/menus/treinador.json). O layout antigo original recebe as abas em memória. Um layout modificado continua intacto. Use `/jornada` para acessar o modelo integrado quando faltar a aba. |
| Servidor | `config/bigminecraftaddons/missions.json`. O [catálogo](../src/main/resources/data/bigminecraftaddons/mission_defaults.json) é criado no primeiro início. Se o JSON for idêntico ao original de duas missões, o addon usa o conteúdo novo em memória. Para editar o catálogo completo, copie o modelo da temporada. Qualquer personalização exige mesclagem explícita. Aplique com `/bmamissions reload`. |
| Mundo | Coloque [rotas](../season/rotas/) em `<mundo>/datapacks/rotas/`, com `pack.mcmeta` nessa pasta. Requer RCT 0.19.2-beta e RCT API 0.16.2-beta. Reinicie e confira `/datapack list`. |
| RCT | Mescle o [trecho de configuração](../season/rctmod-jornada.toml) em `config/rctmod-server.toml` para treino livre. Um limite de nível fixo de 15 prejudica a segunda rota. Revise jogadores antigos separadamente. |
| BigBangEssentials | Use o [modelo de ranks](../season/bigbangessentials/rankup.json) no diretório efetivo do mundo, normalmente `<mundo>/serverconfig/bigbangessentials/rankup.json`. Habilite o módulo RankUp e crie os cinco grupos no LuckPerms. Defina os privilégios de homes, lojas e caixas nos módulos da rede. O exemplo não emite coins. |
| Permissões | Acrescente os nós de [permissoes-jogador.json](../season/bigbangessentials/permissoes-jogador.json) à lista do grupo de jogadores no provedor ativo. Este fragmento não substitui `permissions.json`. Com `useExternalPermissions=false`, a lista do Essentials é a utilizada. Reconecte após recarregar as permissões para o cliente receber os comandos. |
| BigBangDungeon | Use perfil com mapa `farol`, `badge: agua`, primeira chave ativa e graus `facil`, `medio`, `dificil`, `impossivel`. No perfil livre sem requisito, a missão de insígnia não é a condição de acesso. |
| BigBangGyms | Mantenha o rank mínimo `desafiante`. Configure terrenos oficiais, espelhos, arenas e Elo no mod responsável. O Diário consulta os resultados do servidor. |

### Mods para homologação

Use as variantes **Fabric para Minecraft 1.21.1** com **Java 21** e **Fabric Loader 0.20.1**. Instale somente uma cópia de cada mod. O JAR do Addons é o mesmo da pasta `mods/` do ZIP.

| O que testar | Versões de referência |
| --- | --- |
| Central, missões, HUD, perfil, itens e passe | Big Minecraft Addons 0.2.0, Fabric API `0.116.19+1.21.1`, [Cobblemon 1.8.4F](https://modrinth.com/mod/cobblemon/version/PdOzYHKU) e [owo-lib `0.12.15.4+1.21`](https://modrinth.com/mod/owo-lib/version/0.12.15.4%2B1.21), no cliente e no servidor. O Cobblemon já inclui Fabric Language Kotlin. A instância de homologação carregou também `1.14.4+kotlin.2.5.0`. |
| Raids, chaves e bússola | [Raid Dens `0.14.6+1.21.1`](https://modrinth.com/mod/cobblemonraiddens/version/UGFLiA31), Asymmetric Battles API `1.5.5+1.21.1`, GeckoLib 4.9.6 e Cloth Config 15.0.166, no cliente e no servidor. |
| Expedições e ticket | [BigBangDungeon](https://github.com/BigBangcraft-server/BigBangDungeon) 1.1.1 com a API de ticket, no servidor. Configure o mapa `farol` e os quatro graus. |
| Ginásios, Elo e avisos de aprovação | [BigBangGyms 0.3.0](https://github.com/BigBangcraft-server/BigBangGyms/releases/tag/v0.3.0) no servidor. Para o aviso de aprovação na Central, use a compilação 0.3.0 que inclui `TrainerInboxBridge`. Dependências de referência no cliente e servidor são Cobblemon Multi Battle `1.2.0+1.21.1`, FTB Chunks 2101.1.25, FTB Teams 2101.1.12, FTB Library 2101.1.41 e Architectury API 13.0.12. |
| PokéCoins, PokéMarket e promoção | [BigBangEssentials](https://github.com/BigBangcraft-server/BigBangEssentials) Fabric `1.0.2.6+build.1543` da homologação, com SQLite. A build 1545 acompanha o ZIP privado do Gyms e expõe as mesmas APIs de economia e avisos. Use LuckPerms Fabric 5.4.140 para os ranks. CobbleDollars `2.0.0+Beta-6.1+1.21.1` e Accessories `1.1.0-beta.54+1.21.1` também estavam no ambiente de integração. |
| Treinadores e rotas do ZIP | [Radical Cobblemon Trainers 0.19.2-beta](https://modrinth.com/mod/rctmod/version/rgfBfnW9), [RCT API 0.16.2-beta](https://modrinth.com/mod/rctapi/version/DoQNDXAU), Architectury API 13.0.12 e Forge Config API Port 21.1.6, no cliente e no servidor. |

Configure as arenas, os eventos e a zona de pesca no servidor de testes. Os resultados de campeonato podem ser registrados por operador com `/bmaevents resultado`. A release do Addons contém seu próprio JAR, modelos e o datapack da Jornada.

### Montagem do mapa

Posicione o guia da cidade e o marco da Serra em entidades que aceitem interação e sejam permitidas pela proteção e pela lista de mobs. Atribua as tags `bma_guia` e `bma_serra_marco`, respectivamente, a uma única entidade de cada ponto. Use o UUID da entidade correta com `/tag <uuid> add bma_guia`. A interação deve completar o avanço `minecraft:player_interacted_with_entity`. Se o NPC interceptar o clique, use a ação de servidor documentada abaixo. A visita ao guia é obrigatória para Aprendiz.

Os treinadores têm equipes propostas e IDs exclusivos para a temporada. Para instalar um treinador no local escolhido, use `/rctmod trainer summon_persistent bma_lago <x> <y> <z>` com as coordenadas da arena. Confira se ele já existe antes de repetir o comando. O pacote permite revanches e usa `requiredDefeats` para ordenar o circuito. Cada avanço de vitória chama uma função da Jornada, que valida os pré-requisitos e rejeita repetições. As medalhas locais nunca geram insígnias oficiais.

| Local | ID RCT | Nível máximo proposto | Marco |
| --- | --- | ---: | --- |
| Ponte | `bma_vigia` | 8 | `treino_lago` |
| Lago | `bma_lago` | 13 | `insignia_agua` |
| Bosque | `bma_bosque` | 20 | `insignia_planta` |
| Basalto | `bma_basalto` | 27 | `insignia_rocha` |
| Serra | `bma_serra` | 34 | `insignia_eletrico` |
| Brejo | `bma_brejo` | 41 | `insignia_fantasma` |
| Eclipse | `bma_eclipse` | 48 | `insignia_sombrio` |
| Elite | `bma_elite` | 55 | `elite` |
| Final | `bma_campeao` | 62 | `campeao_liga` |

## Integrações e limites

| Origem | O que a Jornada registra |
| --- | --- |
| Cobblemon | Captura real com filtros, vitória por adversário, evento de ganho de nível, pesca com aparição, troca concluída, ovo chocado, evolução e Mega. Uma captura em batalha não conta como vitória. |
| FTB Chunks | Ao reabrir a Central, reconhece a existência de terreno da equipe atual, inclusive equipe pessoal. Não muda permissões. |
| Essentials | Converte os quatro marcos de promoção em avanços `bigminecraftaddons:jornada/<rank>` para o próximo rank. O jogador confirma no Essentials. Os adaptadores opcionais observam o resgate de contrato e a conclusão de compra no PokéMarket para o comprador conectado. O GTS depende do backend de economia correto. |
| Gyms e Multi Battle | Perfil, Elo e medalhas locais usam os dados disponíveis. Uma vitória ou derrota registrada vale o desafio de ranqueada. |
| Dungeon | Entrega da insígnia pela API, consulta das vitórias por dificuldade ao abrir e bloqueio de resgate de itens durante inventário temporário. Repetir o registro da insígnia é seguro pela API da Dungeon. |
| Raid Dens | Entrada aceita e chave consumida acionam o objetivo de participação. |
| Cartas, Torre e Monumentos | Ao abrir, o servidor consulta o booster no inventário, o recorde de três vitórias e a estrutura de Legendary Monuments na posição atual. |
| Banco, campeonato, safári e chefe | As missões existem. Cada serviço precisa enviar seu resultado confirmado conforme a tabela abaixo. A leitura do guia não concede o crédito. |

### Eventos de outros sistemas

A API `com.pedrodalben.bigminecraftaddons.mission.Missions.recordMilestone(ServerPlayer, String)` é chamada na thread do servidor com o jogador online. O retorno é verdadeiro apenas para a primeira conclusão válida. Para funções do datapack e console de confiança, use `bmamissions marco <jogador> <id>` com permissão de nível 2. Somente objetivos fixos de tipo `signal` aceitam essa entrada. Não publique o comando como ação de cliente. Para resultados offline, o serviço responsável deve armazenar o recibo e reenviá-lo ao reconectar.

| Marco | Momento para enviar |
| --- | --- |
| `cambio` | O banco confirmou o débito e o crédito, uma única vez. |
| `torneio` | O organizador confirmou o resultado de um confronto. |
| `safari` | O servidor validou espécie, área, ingresso e horário da captura. |
| `chefe` | O evento confirmou a vitória e a participação válida do jogador. |
| `visita_inicial`, `exploracao` | Alternativa para o NPC autorizado, se o clique não passar pelo avanço vanilla. |

O diagnóstico do Essentials 1537 reportou falha na inscrição de `Jobs Compat / cobblemon_base`. As capturas próprias do Diário funcionaram nesse ambiente. Valide os contratos do Jobs e o fluxo de compra com banco de dados antes da abertura. Mantenha as regras das diárias independentes desses serviços.

## Evidências e verificações pendentes

Na instalação isolada, a campanha foi verificada com uma captura feita em jogo, interação com guia, um terreno protegido, leitura de Elo, abertura da Dungeon, promoção pelo menu e reinício do servidor. O RCT reconheceu os nove treinadores. As vitórias da rota e um contrato foram simulados com avanços e comando de servidor. Os quatro ranks foram confirmados no Essentials. Duas tentativas de premiar a mesma insígnia renderam uma chave do Farol. Com inventário cheio, o resgate permaneceu disponível.

Antes de abrir ao público, percorra as arenas no mapa final, vença os nove treinadores em combate, confira revanches e teste os quatro graus do Farol. Verifique a navegação com os comandos reais da rede e valide as fontes opcionais de resultado, especialmente compras, contratos, chefes, torneios e safári. As equipes, recompensas e os níveis são valores de projeto ajustáveis.
