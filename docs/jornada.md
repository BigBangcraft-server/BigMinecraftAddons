# Diário do Treinador · BigMonCraft — Além das Ruínas

Pressione **B** para ver a próxima tarefa. O comando **/jornada** abre diretamente a campanha no cliente. Para receber itens, entre na categoria e clique em **Resgatar**. O próximo objetivo fica disponível assim que o anterior termina. Guardar o prêmio para mais tarde não bloqueia a rota.

## O que o jogador encontra

| Aba | Uso |
| --- | --- |
| Início | Próximo objetivo da história, insígnias, diárias, resgates da campanha, personagem e dados da rede disponíveis. |
| Jornada | 24 etapas, com seu objetivo atual em primeiro lugar. Clique em **Minha trilha** para ver o Card e seguir a seta. |
| Guia | 21 lições sobre o servidor. O botão **Entendi** marca leitura. Não emite itens, rank, insígnias ou conclusão de atividades. |
| Pokémon | 29 pesquisas, incluindo os 18 tipos, espécies, evolução, nível, batalhas, ovos, pesca e troca. |
| Diárias | Uma captura, uma vitória e um terceiro desafio de treino ou pesca por jogador. Há 18 modelos. Renovação às 00h de São Paulo. |
| Desafios | 22 atividades de exploração, economia, competição, coleção, raid e expedição. Há atividades que precisam dos serviços abaixo. |
| Equipe e Chaves | Time sincronizado e consulta das sete chaves de raid. O nível da chave deve coincidir com o cristal. |
| Rede | Atalhos de jogador. A Central consulta a árvore de comandos enviada ao cliente. Botão indisponível indica comando ausente, sem permissão ou sem ação na raiz. O atalho de mercado prefere `/pokemarket browse`. |

### Como se joga

1. Digite **/jornada** e escolha o inicial. Retire o kit em **/trilha** ou na missão do inicial. Se acabar, há uma reposição de três Poké Bolas antes da primeira captura. A visita a Lia é opcional.
2. Capture um selvagem. O Diário registra Aprendiz e o servidor entrega o Card do RCT. O inicial, ovos, presentes e trocas não completam a captura. Se a mochila estiver cheia, libere espaço. Pode recuperar um Card perdido em **/trilha** após cinco minutos da última emissão.
3. Leve o Card, vença o Vigia e depois Marina para receber Desafiante e liberar a chave do Farol. Siga as outras cinco insígnias. O teto do Card limita o XP. O nível dos seus Pokémon depende do treino. Guarde os que passam do teto no PC.
4. Depois do Eclipse, treine um parceiro até 50. Já pode enfrentar ginásios comunitários de nível 50. Para abrir o seu e entrar na ranked, vença **Maré Alta** com três espécies diferentes e a **Guarda do Pátio** com quatro em duplas. Nas duas provas todos devem estar aptos, ao menos um no nível 50 e nenhum acima. Derrotas mantêm o avanço e há cura entre tentativas.
5. Como Veterano, use **/ginasio criar** ou **/ranked**. Para continuar no PvE, vença Guardião e Campeã. Campeão libera 70. As quatro revanches abrem 80, 90, 95 e 100. Leve um parceiro no nível 100 para registrar a meta. A última revanche é opcional, em Desafios.
6. Em **/trilha**, selecione o destino ou uma área de treino. A seta mostra direção e distância por cinco minutos. Ginásios comunitários, Elo, exploração, expedições, contratos e resgates de itens são independentes da campanha.

## Instalação da temporada

Execute `./gradlew build journeyPack` para gerar o ZIP em `build/distributions/`. O ZIP contém o addon, o datapack de rotas, modelos de configuração e documentação. Comece por esta página e copie apenas os conteúdos necessários para cada lado. Não inclui os mods de terceiros, o mapa ou credenciais. Teste em cópia do mundo. Preserve configurações personalizadas antes de mesclar os exemplos.

| Destino | Arquivo |
| --- | --- |
| Cliente e servidor | Mesmo JAR do Big Minecraft Addons da release em `mods/`. Use as versões de homologação abaixo. A comunicação de missões usa o protocolo v2. |
| Cliente | `config/bigminecraftaddons/menus/treinador.json`. O JAR já inclui [o modelo](../src/client/resources/assets/bigminecraftaddons/menus/treinador.json). O layout antigo original recebe as abas em memória. Um layout modificado continua intacto. Use `/jornada` para acessar o modelo integrado quando faltar a aba. |
| Servidor | `config/bigminecraftaddons/missions.json`. O [catálogo](../src/main/resources/data/bigminecraftaddons/mission_defaults.json) é criado no primeiro início. Se o JSON for idêntico ao original de duas missões, o addon usa o conteúdo novo em memória. Para editar o catálogo completo, copie o modelo da temporada. Qualquer personalização exige mesclagem explícita. Aplique com `/bmamissions reload`. |
| Mundo | Coloque [rotas](../season/rotas/) em `<mundo>/datapacks/rotas/`, com `pack.mcmeta` nessa pasta. Requer RCT 0.19.2-beta e RCT API 0.16.2-beta. Reinicie e confira `/datapack list`. |
| RCT | Mescle o [trecho de configuração](../season/rctmod-jornada.toml) em `config/rctmod-server.toml` para a série bigmoncraft. Comece com limite 10. Mantenha as configurações alheias à campanha. |
| BigBangGyms | Ative `access.journey` e use `access.rank` igual a `veterano` em `config/bigbanggyms/server.json`. Configure `level` em 50 na ranked. Registre duas quadras protegidas pela equipe oficial. |
| BigBangEssentials | Use o [modelo de ranks](../season/bigbangessentials/rankup.json) no diretório efetivo do mundo, normalmente `<mundo>/serverconfig/bigbangessentials/rankup.json`. Habilite o módulo RankUp e crie os cinco grupos no LuckPerms. Defina os privilégios de homes, lojas e caixas nos módulos da rede. O exemplo não emite coins. |
| Permissões | Acrescente os nós de [permissoes-jogador.json](../season/bigbangessentials/permissoes-jogador.json) à lista do grupo de jogadores no provedor ativo. Este fragmento não substitui `permissions.json`. Com `useExternalPermissions=false`, a lista do Essentials é a utilizada. Reconecte após recarregar as permissões para o cliente receber os comandos. |
| BigBangDungeon | Use perfil com mapa `farol`, `badge: agua`, primeira chave ativa e graus `facil`, `medio`, `dificil`, `impossivel`. No perfil livre sem requisito, a missão de insígnia não é a condição de acesso. |

### Mods para homologação

Use as variantes **Fabric para Minecraft 1.21.1** com **Java 21** e **Fabric Loader 0.20.1**. Instale somente uma cópia de cada mod. O JAR do Addons é o mesmo da pasta `mods/` do ZIP.

| O que testar | Versões de referência |
| --- | --- |
| Central, missões, HUD, perfil, itens e passe | Big Minecraft Addons 0.4.0, Fabric API `0.116.19+1.21.1`, [Cobblemon 1.8.4F](https://modrinth.com/mod/cobblemon/version/PdOzYHKU) e [owo-lib `0.12.15.4+1.21`](https://modrinth.com/mod/owo-lib/version/0.12.15.4%2B1.21), no cliente e no servidor. O Cobblemon já inclui Fabric Language Kotlin. A instância de homologação carregou também `1.14.4+kotlin.2.5.0`. |
| Raids, chaves e bússola | [Raid Dens `0.14.6+1.21.1`](https://modrinth.com/mod/cobblemonraiddens/version/UGFLiA31), Asymmetric Battles API `1.5.5+1.21.1`, GeckoLib 4.9.6 e Cloth Config 15.0.166, no cliente e no servidor. |
| Expedições e ticket | [BigBangDungeon](https://github.com/BigBangcraft-server/BigBangDungeon) 1.3.2 com a API de ticket, no servidor. Configure o mapa `farol` e os quatro graus. |
| Ginásios, Elo e trilha | BigBangGyms 0.4.0 com acesso pela Jornada habilitado. |
| PokéCoins, PokéMarket e promoção | [BigBangEssentials](https://github.com/BigBangcraft-server/BigBangEssentials) Fabric `1.0.2.6+build.1566` da homologação, com SQLite. A build 1545 acompanha o ZIP privado do Gyms e expõe as mesmas APIs de economia e avisos. Use LuckPerms Fabric 5.4.140 para os ranks. CobbleDollars `2.0.0+Beta-6.1+1.21.1` e Accessories `1.1.0-beta.54+1.21.1` também estavam no ambiente de integração. |
| Treinadores e rotas do ZIP | [Radical Cobblemon Trainers 0.19.2-beta](https://modrinth.com/mod/rctmod/version/rgfBfnW9), [RCT API 0.16.2-beta](https://modrinth.com/mod/rctapi/version/DoQNDXAU), Architectury API 13.0.12 e Forge Config API Port 21.1.6, no cliente e no servidor. |

Configure as arenas, os eventos e a zona de pesca no servidor de testes. Os resultados de campeonato podem ser registrados por operador com `/bmaevents resultado`. A release do Addons contém seu próprio JAR, modelos e o datapack da Jornada.

### Montagem do mapa

Posicione o guia da cidade e o marco da Serra em entidades que aceitem interação e sejam permitidas pela proteção e pela lista de mobs. Atribua as tags `bma_guia` e `bma_serra_marco`, respectivamente, a uma única entidade de cada ponto. Use o UUID da entidade correta com `/tag <uuid> add bma_guia`. A interação deve completar o avanço `minecraft:player_interacted_with_entity`. Se o NPC interceptar o clique, use a ação de servidor documentada abaixo. A visita ao guia é obrigatória para Aprendiz.

Os treinadores têm equipes próprias e IDs exclusivos para a temporada. Para instalar um treinador no local escolhido, use `/rctmod trainer summon_persistent bma_lago <x> <y> <z>` com as coordenadas da arena. Confira se ele já existe antes de repetir o comando. O pacote permite revanches e usa `requiredDefeats` para ordenar o circuito. Cada avanço de vitória chama uma função da Jornada, que valida os pré-requisitos e rejeita repetições. As medalhas locais nunca geram insígnias oficiais.

| Treinador | XYZ | ID do RCT | Nível | Limite após vencer | Marco |
|---|---|---|---:|---:|---|
| Vigia da ponte | `-5 80 -118` | `bma_vigia` | 8 | 13 | `treino_lago` |
| Marina do Lago | `5 80 -118` | `bma_lago` | 13 | 20 | `insignia_agua` |
| Iara do Bosque | `112 80 -118` | `bma_bosque` | 20 | 27 | `insignia_planta` |
| Bento do Basalto | `224 80 -118` | `bma_basalto` | 27 | 34 | `insignia_rocha` |
| Faísca da Serra | `224 80 -6` | `bma_serra` | 34 | 41 | `insignia_eletrico` |
| Nina do Brejo | `224 80 106` | `bma_brejo` | 41 | 48 | `insignia_fantasma` |
| Noah do Eclipse | `112 80 106` | `bma_eclipse` | 48 | 50 | `insignia_sombrio` |
| Marina • Maré Alta | `0 80 -118` | `bma_prova_mare` | 50 | 50 | `prova_mare` |
| Examinadora Lia • Guarda do Pátio | `-5 80 106` | `bma_prova_patio` | 50 | 55 | `prova_patio` |
| Guardião da Liga | `0 80 106` | `bma_elite` | 55 | 62 | `elite` |
| Campeã das Ruínas | `-112 80 106` | `bma_campeao` | 62 | 70 | `campeao_liga` |
| Iara • Jardim antigo | `117 80 -118` | `bma_mestre_bosque` | 70 | 80 | `mestre_bosque` |
| Bento • Fortaleza | `229 80 -118` | `bma_mestre_basalto` | 80 | 90 | `mestre_basalto` |
| Faísca • Tempestade | `229 80 -6` | `bma_mestre_serra` | 90 | 95 | `mestre_serra` |
| Noah • Eclipse total | `117 80 106` | `bma_mestre_eclipse` | 95 | 100 | `mestre_eclipse` |
| Campeã • Além das Ruínas | `-107 80 106` | `bma_final` | 100 | 100 | `revanche_final` |

## Integrações e limites

| Origem | O que a Jornada registra |
| --- | --- |
| Cobblemon | Captura real com filtros, vitória por adversário, evento de ganho de nível, pesca com aparição, troca concluída, ovo chocado, evolução e Mega. Uma captura em batalha não conta como vitória. |
| FTB Chunks | Ao reabrir a Central, reconhece a existência de terreno da equipe atual, inclusive equipe pessoal. Não muda permissões. |
| Essentials | Converte os quatro marcos de promoção em avanços `bigminecraftaddons:jornada/<rank>` para o próximo rank. Com a trilha ativa, a promoção gratuita usa o serviço do Essentials e respeita o próximo rank. Os adaptadores opcionais observam o resgate de contrato e a conclusão de compra no PokéMarket para o comprador conectado. O GTS depende do backend de economia correto. |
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

## Verificações da temporada

Confira os 16 IDs e o carregamento de `bigminecraftaddons:journey/route.json`. Ao mudar o mapa, edite os destinos nesse recurso e mova os NPCs persistentes correspondentes. A série do RCT e as missões precisam preservar os mesmos IDs, níveis e ordem. A API de missões recebe resultados no servidor. Os pacotes de interface não concedem vitórias.

Antes de atualizar, salve o mundo, as configurações e os bancos. Faça o inventário da série e das vitórias por conta, inclusive quem já venceu a antiga Campeã. A reconciliação mantém as conquistas e exige as provas pendentes mesmo para ranks já concedidos. Quem venceu os dois confrontos da Liga anterior pode usar uma equipe de nível 50 ou superior com cópias ajustadas durante as provas pendentes. Um teto 100 antigo sozinho não libera a competição.

Em homologação, confira a captura sem OP, uma derrota, o retorno após desconexão, as filas nos dois formatos, o limite 70 depois da Liga e o limite 100 depois da última revanche obrigatória. Meça também o tempo de treino sem itens de teste.
