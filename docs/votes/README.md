# BigMonCraft · Votação confirmada

O módulo roda no BigMinecraftAddons do dedicado Fabric 1.21.1. O Velocity continua sendo a entrada dos jogadores. Com o módulo ativo, `/vote` abre um menu de inventário com votos confirmados, situação de cada site e prêmios guardados. O clique no site envia seu link ao chat. A Jornada oferece o mesmo menu em **Prêmios → Votação e prêmios**. O baú e o comando `/vote resgatar` retiram um prêmio de cada vez.

O jogador entra pelo fluxo autenticado da rede ao menos uma vez após ativar o módulo para vincular o nome atual ao UUID. Depois pode votar enquanto estiver offline. O aviso de entrada é limitado a um a cada 20 minutos por UUID. O aviso de janela liberada é emitido uma vez quando o prazo termina durante a sessão e agrupa os sites que liberaram juntos.

## Listas e janelas

| Lista | Janela publicada | Preparação |
| --- | --- | --- |
| MineVotes | 8 horas corridas | Listagem existente com Cobblemon e português, link direto pronto. O cadastro documenta V2 com token e serviço `minevotes.com`. Falta verificar como o teste assinado se distingue do voto antes de habilitar recompensas. [Bigbangcraft](https://minevotes.com/server/bigbangcraft/) · [Voto](https://minevotes.com/server/bigbangcraft/vote/) · [Janela e regras](https://minevotes.com/about/) · [Votifier](https://minevotes.com/add/) |
| Minecraft Server List | Uma vez por dia, com virada à meia-noite da Europa Central | Suporta Cobblemon e V2. O modelo usa `Europe/Copenhagen`, com horário de verão, e serviço `MCSL`. O testador usa serviço `MCSL-Test` e usuário `MCSLTest`. Preencha o URL da listagem, quando disponível. A lista publica entrega única e pode perder o envio se o receptor estiver fora do ar. [Categoria Cobblemon](https://minecraft-server-list.com/sort/Cobblemon/) · [V2 e entrega](https://minecraft-server-list.com/guides/votifier/) · [Virada no formulário público](https://minecraft-server-list.com/server/496837/#vote) · [Testador](https://minecraft-server-list.com/tools/votifier-tester/) |
| Minecraft-MP | Uma vez por dia. A consulta de resgate olha as últimas 24 horas | A documentação de callback descreve chave pública V1. A API tem consulta HTTPS para recompensas e marcação de resgate. A janela de consulta não esclarece por si só o fuso ou a virada da votação. Candidata a uma integração separada pela API com identificadores e estado idempotente. [Regras](https://minecraft-mp.com/help/) · [Votifier](https://minecraft-mp.com/votifier/) · [API](https://minecraft-mp.com/help/api/) |
| MC Game List | 8 horas corridas | A página atual tem botão de votação e lista o servidor Java como Cobblemon/Modded. A faixa detectada pelo ping inclui 1.21.1; confira a edição da faixa no painel, pois ela não prova compatibilidade do modpack. O cadastro documenta Votifier para recompensas. Confirme versão do protocolo, serviço e comportamento de teste no painel antes de ativar. [Página BigBangCraft](https://mcgamelist.com/server/bigbangcraft/) · [Cadastro, janela e recompensas](https://mcgamelist.com/add-server/) |
| ceu.gg (Brasil) | 24 horas corridas por conta e comunidade | Suporta V2, recompensa e publicação de servidor externo. No site o jogador entra por Google ou Discord. O testador aceita um nick, então confirme o marcador assinado do teste antes de ativar. A ajuda descreve tentativas após 1, 4 e 16 minutos. [Lista e janela](https://www.ceu.gg/help/server-list) · [V2 e testes](https://www.ceu.gg/help/ceuvotos) · [Termos](https://www.ceu.gg/terms) |
| MinecraftServers.org | Uma vez por servidor por dia, com virada à meia-noite UTC e limite de três servidores na lista | A ajuda confirma V2, recompensas e categoria Cobblemon. Há servidores Fabric 1.21.1 publicados. Confirme o serviço assinado e o marcador de teste antes de habilitar. [Ajuda do proprietário](https://minecraftservers.org/help) · [Categoria Cobblemon](https://minecraftservers.org/type/cobblemon/) · [Exemplo Fabric 1.21.1](https://minecraftservers.org/server/695613) |
| StarPlugins (Brasil) | 24 horas corridas | O formulário público descreve Votifier e prêmio em jogo. Confirme a disponibilidade de V2, o serviço e o marcador de teste no suporte. [Formulário de votação](https://starplugins.com.br/servidores/rede-elo/votar) |
| Top Cobblemon Servers | Uma vez por dia, com limite de um servidor nesta lista | Lista especializada em Cobblemon. A ajuda aceita recompensas via Votifier. Confirme o fuso da virada, a versão do protocolo e o marcador de teste antes de habilitar. [Ajuda oficial](https://topcobblemonservers.com/help) |

O módulo mantém um prazo a partir do horário enviado pelo provedor. As regras de navegador, IP, conta e verificação do próprio site ainda determinam se o visitante consegue votar.

## Recompensa

| Item registrado | Quantidade | Peso inicial |
| --- | ---: | ---: |
| `bigminecraftaddons:ticket_de_expedicao` | 1 | 90 |
| `bigminecraftaddons:raid_key_1` | 1 | 9 |
| `bigminecraftaddons:raid_key_2` | 1 | 1 |

Cada voto confirmado sorteia e grava exatamente um ingresso de Dungeon ou uma chave de raid. Cada peso vale de 1 a 10.000 e a chance é o peso dividido pela soma. A tabela permite incluir tiers 3★ a 5★, fora da proposta inicial. Configurações antigas com Poké Bolas ou Doce de EXP precisam trocar a tabela antes de ativar. Recibos gravados continuam com o prêmio original.

O Ingresso de Dungeon usa a regra de mapa desbloqueado do BigBangDungeon. As chaves reais de 1★ e 2★ exigem os limites de treino 10 e 20 da Jornada. O prêmio fica guardado enquanto o progresso ou o espaço de inventário impedir o resgate.

### Capacidade com três listas

| Combinação após aprovação dos provedores | Votos por dia em cadência normal | Ingressos esperados | Chaves 1★ esperadas | Chaves 2★ esperadas |
| --- | ---: | ---: | ---: | ---: |
| MineVotes + Minecraft Server List + ceu.gg ou MinecraftServers.org | 5 | 4,50 | 0,45 | 0,05 |
| MineVotes + MC Game List + Minecraft Server List | 7 | 6,30 | 0,63 | 0,07 |

São estimativas por conta que vota em todas as janelas. Um site de 8 horas oferece três oportunidades por ciclo de 24 horas. Os sites diários usam os prazos da matriz, e a virada de um calendário pode cruzar uma janela móvel de 24 horas. A proposta concentra o sorteio em Dungeon. Para calibrar a oferta de ingressos, acompanhe o volume por lista antes de acrescentar o segundo provedor de 8 horas.

## Teste do MineVotes sem pagamento

O formulário público informa o serviço `minevotes.com`, oferece token NuVotifier e tem um botão de teste. A página pública de administração orienta como assumir a listagem, mas o material público consultado deixa indeterminado se o callback de teste tem assinatura própria, serviço diferente, nome reservado ou uma flag assinada. A assinatura V2 autentica a origem do pacote. O módulo precisa de uma distinção verificável entre teste e voto para ativar prêmios. MineVotes permanece desativado. [Configuração Votifier do MineVotes](https://minevotes.com/add/) · [Página de administração](https://minevotes.com/claim/?s=bigbangcraft) · [Especificação NuVotifier](https://github.com/NuVotifier/NuVotifier/wiki/Technical-QA)

1. Na sessão autorizada de deploy, obtenha com o provedor a descrição do marcador e, se disponível, a lista oficial de origens de callback. Use um receptor descartável, uma porta e um token exclusivos de homologação, sem acesso ao Fabric, ao ledger ou às credenciais de produção. Restrinja a entrada aos IPs oficialmente confirmados, quando disponíveis, e aceite somente serviços explicitamente permitidos com assinatura V2 válida.
2. Com autorização específica, use somente o controle oficial de teste para o destino descartável. Registre o resultado da autenticação e o marcador apresentado pelo provedor, sem reter token, payload integral ou IP do jogador. A porta temporária e o token expiram ao encerrar o ensaio.
3. Configure `testServices` para serviço reservado, `testNames` para um nome de teste garantido pelo provedor ou `signedTestFlag` se o provedor garantir a flag assinada. Verifique localmente que o pacote classificado como teste deixa total e prêmios zerados. Se o provedor não disponibilizar um marcador confiável, mantenha o MineVotes desligado. Uma lista de IPs autentica o caminho e, sozinha, também admite votos normais da mesma origem.

## Habilitação na janela de deploy

1. Use o candidato no dedicado, com Java 21, a combinação Fabric 1.21.1 validada e os componentes de encaminhamento BungeeGuard e EasyLogin passivo da rede. Preserve o lobby nLogin obrigatório e a restrição do backend ao proxy. Mantenha uma única instância dona do mundo e do inventário.
2. Copie [votes.example.json](votes.example.json) para `config/bigbangvotes/votes.json`. Para cada site, confirme o URL, o serviço, a janela e os sinais de teste antes de preencher `testNames` e/ou `testServices` e marcar `testIdentityVerified`. Configure ao menos um nome de teste, um serviço de teste ou `signedTestFlag: true` se o provedor emitir o campo assinado `test: true`. Para descobrir um marcador indisponível na documentação, use um receptor V2 descartável sem módulo de prêmios, com token de homologação e destino aprovado. Compare somente serviço, nome reservado e flag do envio de teste com o formato confirmado pelo suporte. Se o fornecedor emitir um teste indistinguível de voto real, mantenha o site desabilitado.
3. Gere um token aleatório independente para cada site habilitado e guarde em `config/bigbangvotes/tokens/<id>.secret`, com dono sendo o usuário do servidor e modo 0600. Use, por exemplo, `umask 077` e `openssl rand -hex 32` diretamente no arquivo privado. Cole cada token apenas no painel do respectivo site. Não use o token do Velocity e não envie arquivos de token em evidências.
4. Com a rede aprovada em janela própria, publique exclusivamente o TCP do receptor V2 por um encaminhamento de camada 4 dedicado para o bind privado. Escolha endereços e portas conforme a topologia revisada. O padrão de laboratório é loopback. Mantenha o acesso ao Fabric pelo Velocity e preserve as portas do jogo. Nesse desenho, o proxy TCP deixa os bytes V2 atravessarem até o receptor, sem depender de um jogador online nem de canal de mensagens do Minecraft.
5. Marque `enabled` no módulo e no site aprovado. Reinicie na janela autorizada. Confira o log de início e o listener. Acompanha a especificação NuVotifier V2 com assinatura de token e challenge por conexão, limite de tamanho e prazo. O servidor responde pelo recebimento do transporte, enquanto o menu conta somente registros aceitos. [Especificação NuVotifier](https://github.com/NuVotifier/NuVotifier/wiki/Technical-QA)
6. Confira o envio de teste apenas com identidade diferenciável e autorização da sessão de deploy. O total e a lista de pendências devem permanecer iguais. Rode o ensaio completo com fixtures sintéticas e tokens descartáveis em loopback. Acompanhe passivamente o primeiro voto espontâneo depois de ativar. Evite gerar votos para a homologação.

### Segurança e recuperação operacional

- A lista confirma que registrou um voto e fornece o nick. O vínculo local comprova qual conta da rede possui aquele nome. Sites que só pedem nick não comprovam quem operou o navegador. UUID recebido no pacote, quando presente, precisa coincidir com o perfil vinculado. Colisões e retomada de nomes ficam bloqueadas para revisão. Não vincule nomes a partir do cache do jogo ou da API pública.
- Registram-se a hora do evento, o site, o destinatário, o recibo e o prêmio. O IP do votante fica somente no processamento do pacote. O transporte descarta V1, serviços desconhecidos, assinatura/challenge inválidos e testes. Também descarta timestamps vencidos, acima de dois minutos no futuro ou anteriores ao vínculo. A deduplicação usa UUID, ID estável do site, horário e janela. Quando há `voteId` assinado, ele também é verificado. A V2 padrão não exige um ID de evento. O provedor precisa reenviar o horário original ou o mesmo ID para reconhecer uma repetição após a janela.
- Preserve os IDs dos sites ao ajustar configuração. Preserve os dados do mundo em `bigbangvotes/` e `playerdata/` no mesmo backup coerente. O aceite exige gravação do voto; a entrega grava o item e o recibo na mesma imagem do jogador e depois confirma o recibo no registro. O resgate seguinte reconcilia o recibo em caso de interrupção entre as gravações. Use armazenamento Linux local com rename atômico e sincronização durável. Se o storage falhar, avalie o registro e o save antes de repetir a operação ou restaurar snapshots.
- Para pausar, desligue a entrega no painel autorizado e mantenha os dados. Na próxima janela, desative os sites ou o módulo no arquivo e reinicie. Uma volta para um JAR anterior deve preservar os arquivos e o save. Teste o retorno aos prêmios já confirmados ao reativar.
- Votar offline significa que o jogador pode estar desconectado. Para receber, o processo de votação ainda precisa estar disponível, ou o provedor precisa reenviar. Minecraft Server List publica que envia apenas uma vez.

## Ensaio local

Use `./gradlew --offline --no-daemon --max-workers=2 test --tests '*VoteFlowTest'`. A suíte usa diretórios descartáveis, um listener em loopback e credenciais sintéticas. Confira também no dedicado descartável o comando, o clique, o aviso, o resgate com inventário cheio, o consumo do item pelos mods reais e a reconexão pelo proxy. Execute o laboratório pelo lançador local na sua janela.
