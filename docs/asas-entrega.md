# Resultado consolidado das asas com Essentials 1615

> **BigMonCraft 1.0.13 em preparação** • Consulte a [integração Porto](porto-1.0.13.md). Para esse pacote, use as variantes separadas de cliente e servidor. O build genérico não inclui todas as integrações das bases instaladas.

24/12/2026 • **GO local para a combinação 1615 e a partida em mapa preparado. NO-GO para produção e venda**. A geração do terreno e a partida com mapa preparado são cenários distintos. Ver [instalação e reversão](asas-instalacao.md) e `manifest.json` no pacote. A única combinação candidata desta entrega é o par Addons 0.8.16+asas.1 com BigBangEssentials 1615. Os builds 1612 e 1613 permanecem descartados.

## Versões e escopo

- A correção do Essentials em `de5e44e973992d14759c0ebabfb133e2b199f458` restaurou a compatibilidade com BigBangGyms 0.5.4. O JAR do ZIP de origem e o usado no teste têm SHA-256 `1635be34b9306caa0c0a31ca3565df675909a205268cb48a659dc93ca7ba38c3`. A evidência do responsável pela loja registra 128 testes aprovados e 16 controles com o cliente, incluindo /sellall bloqueado e liberado. Ele simulou uma trava de compra no Gyms. A nova prova do Bingo usa inscrição pelo comando do jogador.
- O Addons conserva os dois hashes do pacote anterior, com 197 testes do código em `ed0f340`. O empacotamento repetido conferiu as 4.692 entradas preservadas em cada lado. A correção não mudou a carteira ou o protocolo de asas. As capturas de dois clientes, cliente anterior e voo com foguete na pasta `historico` são da rodada anterior. Não foram repetidos os ensaios independentes.
- O manifesto de laboratório registra os artefatos e respectivas somas. O servidor usou todos os IDs de mods com suporte a servidor no diretório local `servidor-teste/mods`, com substituições pelos candidatos explícitos e inclusão dos módulos de proteção e do Bingo. O Fabric informou 213 módulos, incluindo dependências e a sonda de laboratório. A lista de hashes inclui também o Addons do cliente e o cliente anterior, que não foi conectado nesta etapa. A inspeção anterior do backend público registrou 237 módulos. Os 213 módulos locais não comprovam paridade integral com a rede.
- A fronteira do Porto e a Jornada ficaram ativas. O ensaio validou os 114 hashes de rotas e RCT, a configuração do Gyms e a carga do Bingo 0.4.1. Permissões locais com LuckPerms, sem OP na conta, sem alteração no perfil pessoal, sem venda externa e sem desativar proteções na partida. Em rede privada de loopback, o mundo plano usou `allow-flight=false`, dificuldade pacífica e distâncias reduzidas. A conta sintética recebeu o registro de licença do Porto antes da rodada, o avanço Idade do Ferro e 50 gemas de teste. A sonda não inseriu o jogador na competição nem mudou o controle da arena, a elegibilidade de voo, o direito a uma asa ou o saldo. O crédito foi feito pelo comando administrativo da carteira no laboratório.

## Mundo novo e mapa preparado

Em `network15`, a loja abriu e a Andorinha estava autorizada antes da competição. O cliente recebeu a confirmação de `/bingo entrar`, mas a thread do servidor parou de responder. A observação por `jcmd Thread.print` mostrou a espera pelo carregamento de chunk em `FluidInteractionRegistry.canInteract`, durante a colocação de água por `BingoTerrain.generate` na linha 143, com o callback de geração na linha 57. O servidor incluía Porting Lib Fluids 3.1.0-beta.47 e Raid Dens. A amostra localiza a espera, sem demonstrar qual projeto a causou. O último estado disponível ainda era do Porto. Não há evidência de que voo ou compra tenham sido liberados na arena. Uma condição de diagnóstico do coordenador também falhou ao tentar consultar uma variável fora de escopo. O coordenador foi corrigido para as rodadas seguintes.

Para separar a geração inicial da autorização, a etapa de preparo criou os chunks com o gerador oficial do mesmo Bingo em um processo separado de geração, sem logins, com Fabric API, Cobblemon, core de eventos e Bingo. Somente os arquivos de região da dimensão foram reaproveitados. O servidor da partida conservou o conjunto completo do ensaio anterior. O preparo não é uma correção do travamento nem autorização para instalar o mapa.

## Entrada, bloqueio e saída da competição

Em `network16`, o participante entrou pelo comando normal, ficou impedido de planar e de abrir a loja e recuperou seu inventário no retorno. A compra foi debitada uma vez e o cliente mostrou 2/16. Passaram 27 de 28 verificações. O comando final de seleção não equipou a asa. A rotina de teclado do laboratório digitava o código físico de menos sem pressionar Shift para produzir o sublinhado. A repetição `network17` usou a digitação corrigida na tentativa sem direito e o botão Equipar no fim da partida.

| Momento | O que o servidor e o cliente registraram |
|---|---|
| Antes | A tentativa de equipar `wing_01` sem compra manteve a seleção vazia. A Andorinha ficou equipada com o voo inicialmente desligado. A regra foi ativada só no laboratório, depois do avanço comum. O servidor autorizou o voo, e a vitrine abriu com 50 gemas. |
| Durante | Após `bingo iniciar` no console e `/bingo entrar` pelo jogador sem OP, a inscrição foi confirmada, a dimensão passou a `bigbangcobbleevents:bingo` e o cofre substituiu sete barras de ouro e o celular pelo kit. Depois da pausa de teleporte, o servidor continuou sem autorizar voo. A tentativa direta em queda retornou `falling=true started=false flying=false`. |
| Compra bloqueada | A API da arena registrou `active=true shop=false exit=true`. O comando `/gemas asas` não abriu o menu. A conta conservou saldo e disponibilidade de 50, reserva zero e nenhum débito. A proteção se aplica às regras de comando e inventário da arena. Não é uma trava geral de todas as modalidades no serviço financeiro. |
| Saída | `/bingo sair` devolveu o jogador ao Porto. A lista de itens voltou idêntica à inicial. Após o tempo de segurança o voo gratuito estava autorizado e o servidor voltou a permitir a loja. |
| Depois | O jogador abriu a vitrine e confirmou Monarca Solar por 50 gemas. O extrato mostrou um único débito de `wing_01`, saldo zero e reserva zero. A seleção pelo menu mudou para `skin=1` e a mesma autorização de voo continuou ativa. |

A rodada `network17` passou em **29/29 verificações** com os mesmos três JARs da entrega. A rodada avalia permissão, tentativa de decolagem negada em queda, compra e restauração. A medição de propulsão com foguete pertence à homologação anterior. Não houve alteração no binário do Addons entre essas provas.

## Histórico de controles reaproveitados

As rodadas anteriores usaram o mesmo Addons e outra versão do Essentials. Os resultados abaixo documentam o alcance dos testes anteriores e não compõem a contagem de 29 verificações do candidato atual.

### Loja, propriedade e movimento

A rodada `network8` com o precursor `e236db4` passou nos 66 controles antes do acréscimo da fila de ginásios e da recuperação de arena. A rodada `network11` usou o Essentials 1613 e o par de Addons da entrega, com BigBangEventos 0.4.0, Regions 1.2.0 e Instances 1.0.0. O mundo desta rodada usa PvP ligado e `allow-flight=false`. A prova anterior na configuração de movimento observada na rede está documentada separadamente. O resultado bruto da rodada final foi **79/80**, com uma falha na amostragem da vida. Não houve modificação retroativa dos resultados.

- **Carteira.** A conta AsaSol recebeu 50 gemas de laboratório. Pela vitrine `/gemas asas` confirmou a Monarca Solar, abriu Minhas asas e equipou pelo menu. O extrato registrou um único débito de 50 para `wing_01`, saldo e reserva zero. A carteira manteve o recibo e a preferência após reinicialização completa do servidor local. A coleção exibiu 2/16. O cliente publicado anterior, `0.8.15+map.1.market.1`, recebeu o pedido de atualização e permaneceu com 50 disponíveis, reserva zero e sem débito.
- **Dois clientes.** A conta AsaLua entrou depois e recebeu o visual já equipado. A tentativa de equipar `wing_01` diretamente sem direito foi recusada. Os dois viram os respectivos visuais e o desaparecimento durante o isolamento de instância. Fechar a sessão restaurou as visões. Desativar pelo comando retirou a asa remota.
- **Mesma física.** A compra não substituiu o avanço. AsaLua usou a Andorinha sem comprar. A pilha caiu de três para dois foguetes em cada conta. Na amostra de voo sustentado de AsaSol, Z passou de 0,5 a 83,7. O peitoral de diamante permaneceu com dano zero. A elytra física teve prioridade. O teste de partida, fechamento de inventário, Nether, morte com renascimento, teleporte, região negada, inscrição de evento, instância e retorno registrou a mudança de autorização esperada.
- **PvP.** O golpe interrompeu a autorização de ambos até o fim da pausa. A vítima foi de Z 2,7 para 4,7. A verificação `pvp hit` procurava vida abaixo de 20 em amostras de quatro ticks no modo pacífico. A leitura ficou em 20. Os arquivos vanilla dos UUIDs descartáveis, preservados em `damage.json`, registraram `minecraft:damage_dealt=10` para AsaSol e `minecraft:damage_taken=10` para AsaLua. Esse contador usa décimos de ponto de vida. A sonda seguinte observa diretamente `AFTER_DAMAGE`. A repetição `network14` confirmou o golpe no evento direto, o bloqueio de ambos e a retomada. Passaram **16/16** verificações com os mesmos JARs 1613 e 0.8.16+asas.1.
- **Movimento.** Em queda com a marca competitiva, salto e solicitação direta de planeio foram recusados. O teste local submeteu um deslocamento inválido no chão e outro durante o voo. O servidor rejeitou ambos e interrompeu o planeio após a correção. Nenhum aviso nas janelas dos voos válidos. Dos cinco alertas, dois pertencem aos testes negativos e três ocorreram no mesmo segundo de teleportes administrativos do respectivo jogador. Ver `alerts.json`. Essa correlação não exclui a necessidade de revalidar com a latência da rede.

### Modos e atividades

A rodada `network10` passou nas **29 verificações** e isolou as demais integrações com o Essentials 1613 e sem BigBangGyms. O servidor estava em sobrevivência. O jogador escolheu a Andorinha com `/asas equipar basic`, recebeu o avanço de teste e permaneceu sem voo até a autorização explícita. Os adaptadores consultam o estado atual no servidor em cada decisão. Na presença de um módulo que deveria responder, erros de resolução ou de execução bloqueiam o voo até reavaliação por reload ou reinício. Respostas booleanas ambíguas são tratadas como restrição.

| Sistema | Evidência e limite |
|---|---|
| BigBangDungeon 1.7.4 | O conjunto de expedição bloqueada marcou o UUID. O método de autorização devolveu 4 durante o bloqueio e 0 após a restauração. O código também consulta a área das arenas carregadas. Não foi criada uma dungeon completa. |
| BigBangSafari 0.1.2 | Verificados o registro de expedição, o interior de uma área configurada no Overworld e a saída. O campo em dimensão separada já é restrito pela regra de dimensão. |
| BigBangEventos 0.4.1 | A recuperação de inventário da arena impediu o voo. A 0.4.0 usa a API de inscrição e precede o módulo de recuperação. |
| Liga e ranqueada | A marca oficial `bbg_league_active` e a fila do MirrorTrainers 1.2.0 foram exercitadas separadamente. A marca não comprova uma campanha RCT completa. |
| Torneios 1.1.0 | Verificadas sessão de batalha e trava da equipe separadamente. A autorização retornou ao liberar cada estado. |
| Raid Dens 0.14.6 e Battle Tower 1.11.24 | Fila via `RaidJoinHelper` e sessão via `ActivePlayerTracker`. Não foram disputados confrontos inteiros contra chefes. |
| BigBangCobbleEvents 0.3.3 | O console abriu Enxame do Bosque. O participante estava bloqueado no perímetro antes da inscrição e continuou bloqueado após `/cobbleeventos entrar` e saída do perímetro. O encerramento restaurou o voo. |

Os testes de associação direta foram realizados dentro de um tick no servidor. A sonda instalou estados restritivos temporários em coleções reais ou chamou APIs dos módulos, leu `WingServer.flightStatus` para a entidade conectada e restaurou os dados em `finally`. Essas provas verificam as decisões de autorização. Não simulam uma temporada completa, os arquivos de todas as arenas ou o mapa público. O evento de mundo usou comandos reais. Nenhum desses testes cria direitos na loja.

## Limites e decisão

A inicialização com Gyms está resolvida. Ainda faltam corrigir e validar a geração sob demanda na pilha completa, o reset de 1.024 chunks, o comportamento em desconexão e recuperação dentro da arena, partidas de outras modalidades e compras durante uma luta real de ginásio. Também falta validar a rota pública equivalente de autenticação, latência, anticheat, mundo, configurações de todas as arenas, catálogo e demais regras de economia. O log do pacote de teste também registrou erros de tabela de loot de LegendaryMonuments e receitas de Supplementaries. A validação não cobriu esses conteúdos. A inspeção anterior da rota não encontrou Grim. Se a proteção de movimento mudar, repetir a prova sem isenções.

O voo fica desligado por padrão. Sem proteção confirmada para todas as atividades, manter `bigWingFlight false` e a loja suspensa. O preço de laboratório permanece 50 gemas por aparência permanente. A Andorinha usa o mesmo progresso e a mesma física. Não há preço em dinheiro ou aprovação de monetização. Nenhuma alteração em produção, instalação, reinício da rede, publicação ou push.

## Reprodução local

As entradas do empacotador constam em [asas-instalacao.md](asas-instalacao.md). Na raiz do Addons, com os caches e insumos locais descritos no coordenador, usar diretórios inéditos. O JAR do Essentials deve ter ao lado o `config-rotas.sha256` do candidato da loja.

```sh
python3 -B tools/wings-network/package.py "$ASAS" "$BASE_SERVIDOR" "$BASE_CLIENTE" "$ESSENTIALS" "$SAIDA"
(cd "$SAIDA" && sha256sum -c SHA256SUMS)
/home/pedro/.local/bin/codex-minecraft -- unshare -Urn python3 -B tools/wings-network/run.py \
  "$SAIDA"/server/*-server.jar "$ESSENTIALS" "$BASE_CLIENTE" "$RESULTADOS" "$SAIDA"/client/*-client.jar --bingo-map
```

A opção `--bingo` testa o mundo novo com risco de travamento, restrita ao laboratório. Logs integrais em `local/wing-results/networkN` e saída do coordenador em `networkN.log`. Os artefatos de teste não integram os JARs de entrega.
