# Diário do Treinador · BigMonCraft — Além das Ruínas

Use **/jornada** ou clique com o botão direito no ar com o **Celular do Treinador** na mão. Selecione **Jornada** e, se aparecer a página de explicação, clique em **Abrir**. No painel, escolha **Prêmios → Resgatar** na missão concluída. A aba **Hoje** mostra as diárias e pode pedir o tutorial de contratos no primeiro acesso. O tutorial termina com a entrega da licença. O Cartão orienta e a vitória libera o próximo desafio.

## O que o jogador encontra

| Aba | Uso |
| --- | --- |
| Início | Na chegada, o passo obrigatório. Após a licença, exploração, campanha, atividades e uma sugestão opcional. |
| Jornada | Passo atual, preparação, caminho para o Cartão e relatos das cinco luzes. Depois da licença, escolha o que fixar no placar. |
| Conhecer o Porto | 26 conversas opcionais com prêmio único. As sugestões começam após a licença. |
| Prêmios | Histórico e pendências. Vitórias e conversas pagam automaticamente. Na Liga, os itens chegam ao final de cada tentativa. |
| Guias | Lições e tutoriais. Ler uma explicação não concede prêmios nem conclui a atividade. |
| Pokémon | 29 pesquisas, incluindo os 18 tipos, espécies, evolução, nível, batalhas, ovos, pesca e troca. |
| Hoje | Uma captura, uma vitória e um terceiro desafio de treino ou pesca por jogador. Há 18 modelos. Renovação às 00h de São Paulo. |
| Desafios | Missões de exploração, economia, competição, coleção, raid e expedição. |
| Equipe e Chaves | Time sincronizado e consulta das sete chaves de raid. O nível da chave deve coincidir com o cristal. |
| Rede | Atalhos de jogador. A Central consulta a árvore de comandos enviada ao cliente. Botão indisponível indica comando ausente, sem permissão ou sem ação na raiz. O atalho de mercado prefere `/pokemarket browse`. |

### Como se joga

1. Fale com Lia em **/spawn** e abra **/jornada**. Visite o sineiro, fale com a pesquisadora em **/warp laboratorio** e escolha seu inicial com **M**. Visite a enfermeira em **/warp centro**. O roteiro inicial entrega dez Poké Bolas.
2. Capture um Pokémon selvagem na grama perto da ponte. O servidor entrega o Cartão de Treinador. Leve-o no inventário. O limite de treino indica até que nível você pode treinar cada parceiro. Guarde os que ultrapassarem esse limite no PC.
3. Vença o Vigia da Ponte, resgate os doces em **/jornada → Prêmios** e desafie Marina. Use **/warp dungeon** e clique no pedestal com a Chave do Farol. Entre no Fácil. Se vencer, o cofre pode conter uma chave de raid. Use a chave de raid no cristal do mesmo nível.
4. Na recepção de **/warp safari**, entre em uma região. Na primeira visita você recebe cinco Safari Balls. Mire e clique com o botão direito. Ao terminar a última bola, o retorno é automático. Use **/safari sair** para voltar antes. Você pode visitar a dungeon e o Safári em qualquer ordem. Basta entrar em ambos para liberar Iara.
5. Vença Iara e use **/warp laboratorio**. Deixe sete espaços vazios no inventário e fale com a pesquisadora. O kit tem ferramentas de ferro, uma cama, oito Poké Bolas, três poções e 16 pães. A licença permite desafiar ginásios de jogadores e explorar com **/rtp**.
6. Explore planícies ou florestas. Vença Bia para chegar ao limite 27. Volte ao Porto para desafiar Bento após Miro. A graduação Veterano permite disputar a ranqueada.
7. Derrote mais dez treinadores e os cinco Guardiões. No limite 95, prepare a equipe, poções e revives antes de entrar no Pátio da Elite. As cinco lutas usam a mesma equipe e os mesmos suprimentos. Use remédios somente entre batalhas. Derrota ou desconexão em combate exige recomeçar na Elite 1, mantendo o limite já obtido. Uma reinicialização do servidor permite repetir apenas a luta interrompida. A vitória sobre a Campeã libera o treino até 100.

## Instalação da temporada

Execute `./gradlew build journeyPack` para gerar o ZIP em `build/distributions/`. O ZIP contém o addon, o datapack de rotas, modelos de configuração e documentação. Comece por esta página e copie apenas os conteúdos necessários para cada lado. Não inclui os mods de terceiros, o mapa ou credenciais. Teste em cópia do mundo. Preserve configurações personalizadas antes de mesclar os exemplos.

| Destino | Arquivo |
| --- | --- |
| Cliente e servidor | Mesmo JAR do Big Minecraft Addons da release em `mods/`. Use as versões de homologação abaixo. O quadro de missões usa o protocolo board_v3. Clientes antigos precisam atualizar o JAR e reabrir o jogo. |
| Cliente | `config/bigminecraftaddons/menus/treinador.json`. O JAR já inclui [o modelo](../src/client/resources/assets/bigminecraftaddons/menus/treinador.json). O layout antigo original recebe as abas em memória. Um layout modificado continua intacto. Use `/jornada` para acessar o modelo integrado quando faltar a aba. |
| Servidor | `config/bigminecraftaddons/missions.json`. Copie o [catálogo específico do Porto](../season/porto/missions.json). O modelo padrão do addon é independente da campanha. Qualquer personalização exige mesclagem explícita. Aplique com `/bmamissions reload`. |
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
| Central, missões, HUD, perfil, itens e passe | Big Minecraft Addons 0.8.0, Fabric API `0.116.19+1.21.1`, [Cobblemon 1.8.4F](https://modrinth.com/mod/cobblemon/version/PdOzYHKU) e [owo-lib `0.12.15.4+1.21`](https://modrinth.com/mod/owo-lib/version/0.12.15.4%2B1.21), no cliente e no servidor. O Cobblemon já inclui Fabric Language Kotlin. A instância de homologação carregou também `1.14.4+kotlin.2.5.0`. |
| Raids, chaves e bússola | [Raid Dens `0.14.6+1.21.1`](https://modrinth.com/mod/cobblemonraiddens/version/UGFLiA31), Asymmetric Battles API `1.5.5+1.21.1`, GeckoLib 4.9.6 e Cloth Config 15.0.166, no cliente e no servidor. |
| Expedições e ticket | [BigBangDungeon](https://github.com/BigBangcraft-server/BigBangDungeon) 1.3.2 com a API de ticket, no servidor. Configure o mapa `farol` e os quatro graus. |
| Ginásios, Elo e trilha | BigBangGyms para a série de 54 vitórias com acesso pela Jornada habilitado. |
| PokéCoins, PokéMarket e promoção | [BigBangEssentials](https://github.com/BigBangcraft-server/BigBangEssentials) Fabric `1.0.2.6+build.1566` da homologação, com SQLite. A build 1545 acompanha o ZIP privado do Gyms e expõe as mesmas APIs de economia e avisos. Use LuckPerms Fabric 5.4.140 para os ranks. CobbleDollars `2.0.0+Beta-6.1+1.21.1` e Accessories `1.1.0-beta.54+1.21.1` também estavam no ambiente de integração. |
| Treinadores e rotas do ZIP | [Radical Cobblemon Trainers 0.19.2-beta](https://modrinth.com/mod/rctmod/version/rgfBfnW9), [RCT API 0.16.2-beta](https://modrinth.com/mod/rctapi/version/DoQNDXAU), Architectury API 13.0.12 e Forge Config API Port 21.1.6, no cliente e no servidor. |

Configure as arenas, os eventos e a zona de pesca no servidor de testes. Os resultados de campeonato podem ser registrados por operador com `/bmaevents resultado`. A release do Addons contém seu próprio JAR, modelos e o datapack da Jornada.

### Montagem do mapa

A chegada do Porto usa o clique no NPC virtual de Lia, com BigMonNPCs 1.3.1 e o [catálogo do Porto](../season/porto/README.md). Remova as antigas entidades bma_guia e bma_guia_txt. Preserve o marco bma_serra_marco para a exploração da Serra.

Instale como entidades persistentes apenas os sete treinadores do Porto e os cinco da Liga. As coordenadas zero em route.json identificam encontros naturais. Verifique duplicatas antes de usar o comando do RCT.

| Etapa | Adversário | Local | Nível | Limite liberado |
|---|---|---|---:|---:|
| 1 | Vigia da ponte | Ponte do Lago | 5 | 15 |
| 2 | Marina do Lago | Água Serena | 10 | 20 |
| 3 | Iara do Bosque | Copas | 14 | 25 |
| 4 | Bia | Planícies e florestas | 25 | 27 |
| 5 | Davi | Planícies e florestas | 27 | 29 |
| 6 | Nilo | Planícies e florestas | 29 | 30 |
| 7 | Ciro | Savanas e planícies | 30 | 32 |
| 8 | Flora | Savanas e planícies | 32 | 34 |
| 9 | Lia | Savanas e planícies | 34 | 35 |
| 10 | Kai | Rios e florestas | 35 | 37 |
| 11 | Eva | Rios e florestas | 37 | 39 |
| 12 | Raul | Rios e florestas | 39 | 40 |
| 13 | Igor | Montanhas e colinas | 40 | 42 |
| 14 | Theo | Montanhas e colinas | 42 | 44 |
| 15 | Luna | Montanhas e colinas | 44 | 45 |
| 16 | Celso | Florestas e savanas | 45 | 47 |
| 17 | Dara | Florestas e savanas | 47 | 49 |
| 18 | Miro | Florestas e savanas | 49 | 50 |
| 19 | Bento do Basalto | Ferraria | 50 | 52 |
| 20 | Lucas | Planícies e florestas | 52 | 53 |
| 21 | Pedro | Savanas e planícies | 53 | 54 |
| 22 | Nara | Rios e florestas | 54 | 55 |
| 23 | Faísca da Serra | Para-raios | 55 | 57 |
| 24 | Gael | Florestas e savanas | 57 | 58 |
| 25 | Iris | Planícies e florestas | 58 | 59 |
| 26 | Liz | Savanas e planícies | 59 | 60 |
| 27 | Nina do Brejo | Névoa | 60 | 62 |
| 28 | Ravi | Montanhas e colinas | 62 | 63 |
| 29 | Cora | Florestas e savanas | 63 | 64 |
| 30 | Otto | Planícies e florestas | 64 | 65 |
| 31 | Noah do Eclipse | Eclipse | 65 | 67 |
| 32 | Luan | Rios e florestas | 67 | 68 |
| 33 | Isa | Montanhas e colinas | 68 | 69 |
| 34 | Enzo | Florestas e savanas | 69 | 70 |
| 35 | Jade | Planícies e florestas | 70 | 72 |
| 36 | Caio | Savanas e planícies | 72 | 74 |
| 37 | Rosa | Rios e florestas | 74 | 76 |
| 38 | Bruno | Montanhas e colinas | 76 | 78 |
| 39 | Leila | Florestas e savanas | 78 | 80 |
| 40 | Tito | Planícies e florestas | 80 | 82 |
| 41 | Hugo | Savanas e planícies | 82 | 84 |
| 42 | Sofia | Rios e florestas | 84 | 86 |
| 43 | Tom | Montanhas e colinas | 86 | 88 |
| 44 | Mel | Florestas e savanas | 88 | 90 |
| 45 | Guardiã do Coral | Planícies e florestas | 90 | 91 |
| 46 | Guardião das Cinzas | Savanas e planícies | 91 | 92 |
| 47 | Guardiã da Aurora | Rios e florestas | 92 | 93 |
| 48 | Guardião do Trovão | Montanhas e colinas | 93 | 94 |
| 49 | Guardiã do Abismo | Florestas e savanas | 94 | 95 |
| 50 | Elite 1 • Neve | Pátio da Elite | 95 | 96 |
| 51 | Elite 2 • Dário | Pátio da Elite | 96 | 97 |
| 52 | Elite 3 • Celeste | Pátio da Elite | 97 | 98 |
| 53 | Elite 4 • Draco | Pátio da Elite | 98 | 99 |
| 54 | Campeã das Ruínas | Pátio da Elite | 99 | 100 |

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
| `porto_dungeon` | Entrada efetiva no Farol após Marina. |
| `porto_safari` | Entrada efetiva no Safári após Marina. |
| `safari` | O servidor validou espécie, área, ingresso e horário da captura. |
| `chefe` | O evento confirmou a vitória e a participação válida do jogador. |
| `exploracao` | Alternativa para o marco da Serra se o clique não passar pelo avanço vanilla. |

## Verificações da temporada

Confira os 54 IDs e o carregamento de `bigminecraftaddons:journey/route.json`. Ao mudar o mapa, edite os destinos nesse recurso e mova os NPCs persistentes correspondentes. A série do RCT e as missões precisam preservar os mesmos IDs, níveis e ordem. A API de missões recebe resultados no servidor. Os pacotes de interface não concedem vitórias.

Teste a ordem das duas visitas, os bloqueios do limite 25, 50 e 70, a retomada após derrota e o desbloqueio do limite 100. O catálogo da campanha pressupõe personagens novos. Não aplique a progressão anterior sem uma migração.

## Mapa visual do Porto

Veja [caminho e nomes no JourneyMap](mapa-porto.md) para a orientação inicial Laboratório → Centro Pokémon, requisitos de atualização e limites de validação.
