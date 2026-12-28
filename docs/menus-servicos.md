# Menus de serviços da Central

**B → Comandos** reúne os atalhos por atividade. A edição atual do BigBangDungeon abre expedições com `/dungeon`. A do BigBangGyms abre ginásios com `/ginasio` e competição com `/ranked`. Abrir por comando, diário, portal ou atalho passa pelo mesmo menu do servidor quando a página pertence a um desses dois mods.

## Central VIP

No BigMonCraft, use **B → VIPs** ou `/vips`. Em **Meus kits**, clique no nome para ver os itens e em **Resgatar agora** para confirmar a retirada. Quem tem Maré e Aurora ativos pode retirar os quatro kits, cada um com seu próprio prazo. **Minhas compras** reúne os pedidos vinculados ao jogador. O QR do Pix aparece no próprio menu.

Instale a mesma versão do Addons no cliente e no servidor. O EasyVip 1.6.0 e o BigBangEssentials 1.0.2.6+build.1567 ficam no servidor. O EasyVip envia a aba, o layout e as ações disponíveis. Ele verifica a sessão e as permissões novamente antes de entregar o kit.

Para editar a Central VIP, altere `config/easyvip/vip-menus.json` no servidor, execute `/easyvip menus validate` e depois `/easyvip menus reload`. Reabra o painel na mesma conexão. Os modelos locais descritos abaixo se aplicam aos outros serviços.

## Tela e controles

Desde a versão 0.2.1, a Central se ajusta à escala da interface e deixa margens ao redor dos cartões. Use a roda do mouse para percorrer as listas. Em um serviço, **Esc** volta dos detalhes para a lista e fecha a janela quando você já está na lista. A tecla de inventário também fecha o serviço.

Os atalhos de inventário do FTB e os itens do JEI ficam no inventário normal. A Central adia a exibição das notificações flutuantes do Minecraft enquanto estiver aberta. Não é preciso mudar a escala global, as teclas ou a configuração dos outros mods.

## Instalar

1. Use o mesmo JAR do Big Minecraft Addons com `service_v1` nos clientes e no servidor Fabric 1.21.1, junto das [dependências da Central](../README.md#compatibilidade). Troque os JARs antigos, inclusive os que tenham o mesmo nome.
2. Atualize os serviços desejados no servidor e mantenha suas dependências. Cada um funciona sem o outro. Reinicie as duas pontas. O BigBangDungeon e o BigBangGyms continuam exclusivos do servidor.
3. Abra cada serviço pelo comando. Se o comando estiver ausente ou indisponível, confira o carregamento do serviço e as permissões. Se abrir um baú, confira se o servidor está com a versão integrada dos dois JARs envolvidos. O modo de baú é automático quando falta o tipo de menu no servidor. Não misture versões da Central entre cliente e servidor.
4. Se um `treinador.json` personalizado omitir um atalho, acrescente um widget na lista `widgets` da aba desejada. Por exemplo, use `{"type":"service","command":"dungeon","label":"Expedições","icon":"minecraft:sea_lantern"}`. A raiz do comando precisa estar na lista permitida de `MenuDefinition.Service` e anunciada ao jogador pelo servidor.

## Configurar as páginas

O cliente copia cada modelo na primeira abertura do serviço. Distribua os arquivos pela pasta `config/bigminecraftaddons/menus/services/` do modpack para padronizar o visual. Os modelos são [bigbangdungeon.json](../src/client/resources/assets/bigminecraftaddons/menus/services/bigbangdungeon.json) e [bigbanggyms.json](../src/client/resources/assets/bigminecraftaddons/menus/services/bigbanggyms.json).

Edite o JSON em UTF-8 e reabra a página. Só o arquivo alterado é relido. Para recuperar o padrão, mova a cópia local para fora da pasta e abra o serviço. Um erro de leitura gera um aviso no log do cliente e usa o modelo embarcado ou a grade automática. Arquivos personalizados existentes são preservados nas atualizações.

| Campo | Função |
| --- | --- |
| `title`, `icon` | Identidade do serviço e ID de item registrado. O servidor informa o título de cada página. |
| `theme`, `accent` | `christmas` ou `classic` e cor `#RRGGBB`. |
| `pages` | Objeto por ID local estável, por exemplo `home`. Use letras minúsculas sem acento, números, hífen e sublinhado, de 1 a 48 caracteres. |
| `groups` | Lista de seções na ordem de leitura. Cada uma tem `slots` com índices lógicos de 0 a 53 sem repetição na página, `heading` opcional e `highlight` opcional. Grupos sem conteúdo ficam ocultos. |
| `columns`, `lines` | Cada grupo e a lista de itens restantes têm seus próprios limites. De 1 a 4 colunas e de 0 a 6 linhas por descrição. Ambos começam em 2. A grade reduz as colunas em janelas menores. |
| `buttons` | Legendas `primary` e `secondary` para detalhes de cartões com duas ações. Exemplo na página `team` dos ginásios. |
| `empty` | Mensagem opcional quando a lista de itens restantes estiver vazia. Útil para históricos e resgates. |

O botão **Rede** fecha o contêiner e abre a aba de serviços. Os campos de texto do modelo aceitam texto literal ou `{"translate":"chave.de.idioma"}`. O cartão mostra o ícone, nome e resumo recebidos do servidor. Use **+** para o texto completo e **Voltar** para retornar. Um clique normal executa a ação existente. O clique direito é reservado à ação secundária quando existir. Os demais cartões com **+** também aceitam o clique direito para leitura.

## Integrar outro mod de servidor

No cliente, `ServiceScreen` usa `MenuAccess<ServiceMenu>` para manter os cliques e o estado sincronizados. A página é uma tela comum do owo, sem os slots gráficos de `AbstractContainerScreen`. Essa separação evita que integrações de inventário desenhem controles sobre os cartões. O servidor continua validando as ações.

A Central registra `bigminecraftaddons:service_v1` em `BuiltInRegistries.MENU`. Faça a consulta opcional ao construir a página, depois da inicialização dos mods. Quando o tipo existir, use esse tipo no menu do servidor e abra um `ExtendedScreenHandlerFactory<CompoundTag>` com `ServerPlayer.openMenu`. Sem ele, mantenha o provedor vanilla. O tipo estendido usa `ByteBufCodecs.COMPOUND_TAG`.

| Chave NBT | Contrato da versão 1 |
| --- | --- |
| `page` | String `namespace:pagina`. O namespace identifica o JSON e a parte local identifica a página. |
| `rows` | Inteiro de 1 a 6. O servidor usa a ordem de slots de `ChestMenu`, com 9 por linha, seguidos pelo inventário do jogador. |
| `primary`, `secondary` | Dois valores long. Para cada ação habilitada, marque `1L << slotFisico` no valor do botão correspondente. Use zero para ações ausentes. |
| `slots` | Array opcional de inteiros, uma permutação completa dos slots do painel. O índice é lógico e o valor é físico. Omitir mantém a ordem original. |
| `back`, `close` | Índices lógicos reservados à navegação, ou −1 quando ausentes. Fechar usa o ciclo normal do contêiner. |
| `pagination` | Booleano. Na última linha, reserve as colunas 2, 4 e 6, contando de zero, para anterior, indicador e próxima. |

O conteúdo vem da sincronização normal do contêiner. Deixe vazios os slots decorativos. O cliente organiza todos os itens restantes, mesmo quando a página ainda não foi cadastrada no JSON. Para acrescentar uma ação, implemente-a primeiro no servidor. O clique usa o ID do contêiner, slot físico e botão 0 ou 1 com `ClickType.PICKUP`. Sempre valide jogador, menu ativo, revisão e regras do serviço. Bloqueie a movimentação dos ícones. Ao terminar, abra outra página, feche a janela ou chame `sendAllDataToRemote()` se a página continuar aberta, inclusive em recusas. A Central aguarda essa atualização antes de aceitar outra ação.

Para lançar um modelo padrão, inclua `assets/bigminecraftaddons/menus/services/<namespace>.json` nos recursos do cliente. Para uma mudança incompatível no contrato, registre outro identificador de versão. Os exemplos dos dois provedores estão em `Menus.java` de cada serviço.

## Pódio do ranking

No cliente Porto com a apresentação de ranking, `/ranking` e `/rank` abrem o top 5. Se o servidor oferecer a integração do BigBangSkills, `/mctop` abre o poder geral e `/mctop mining` abre a Mineração. Use `/skills top` e `/ranking texto` para consultar o chat. A apresentação pode ser desativada no cliente com `-Dbigminecraftaddons.legacyRanking=true`.

O servidor Leaderboards 0.2.0 usa a página `bigbangleaderboards:podium_v1` em `service_v1` com 54 posições. Todas as ações usam a máscara primária e o contêiner ativo. A máscara `highlighted` marca os filtros selecionados. Categorias ficam em 0–3, métricas em 9–12, períodos em 18–21 e dificuldades em 27–31. Em Skills, o slot 3 selecionado troca os três últimos grupos por até seis habilidades em cada uma das três linhas a partir de 9, 18 e 27. O slot 46 traz o estado da consulta. Os nomes vêm nos slots 36–40 e a posição e o valor nas duas primeiras linhas da descrição. O cartão pessoal em 45 usa a mesma ordem de linhas. O cliente usa as skins da lista de jogadores e a resolução assíncrona padrão do jogo com avatar local de reserva.

A versão do Addons no servidor Porto permanece votes.6 no conjunto Retro de referência. Para combinar telas, preserve as demais rotas na fábrica de ServiceScreen e as classes e recursos do cliente Porto homologado. O JAR completo de desenvolvimento não substitui o pacote específico do servidor.

## Skills no Celular do Treinador

Em **B → Skills** ou `/skills`, consulte o poder geral, abra as trilhas Pokémon e acompanhe o XP das clássicas. Clique para ler os benefícios e as condições. A roda do mouse e as setas mudam de página. Esc volta uma etapa. Em **Guia e recargas**, atualize os tempos e consulte o resumo ou a posição no chat. A estrela abre o pódio via `/mctop`.

O cliente reconhece a página `bigbangskills:panel` de 45 slots e `skills_schema=1` em service_v1. Os campos card0 a card44 guardam as linhas completas de apresentação. A máscara primary identifica os cliques enviados ao servidor. A tela lê o percentual calculado pelo Skills e conserva a ficha textual nas páginas sem barra. Nenhum pacote ou comando novo é necessário. O registro do pódio e o da galeria são independentes.

Para atualizar o telefone existente, rode `python3 tools/skills_phone.py phone.json phone.candidato.json` em cópia separada e revise a diferença antes de aplicar. O destino deve ser novo. Os modelos do Porto e padrão já incluem o botão. Para compor o cliente congelado, compile com `./gradlew -Pmod_version=0.8.23+ranking.2.skills.1 build` e execute `python3 tools/compose_porto_skills.py cliente-ranking.2.jar build-remapeado.jar cliente-final.jar`. Use o Porto ranking.2 revisado. O script confere o hash de entrada e rejeita divergência no pódio ou na galeria. Preserve o Addons do servidor votes.6.
