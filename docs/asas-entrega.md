# Resultado do candidato consolidado das asas

24/12/2026 • **NO-GO para a rede e para venda**. Uso restrito ao laboratório. O plano de instalação e reversão, as bases e os hashes estão em [asas-instalacao.md](asas-instalacao.md). Não instalar os artefatos intermediários de `local/wing-results`. Os registros `networkN/` e `networkN.log` citados abaixo ficam nesse diretório.

## Escopo da validação

O build isolado de `ed0f340` passou em 197 testes, sem falhas, erros ou omissões. O Addons final é o par de JARs integrado às bases instaladas de cada lado. A loja usa o candidato Essentials 1613 do projeto irmão, sem modificações. O laboratório utilizou rede isolada por `unshare -Urn`, Java 21, servidor dedicado Fabric, identidades fictícias sem OP e Xvfb. Os arquivos de jogo temporários são descartados. A lista e os hashes por ensaio estão em `manifest.txt`. Somente o servidor escolhe a aparência a partir das concessões do Essentials. A capacidade declarada no canal de renderização nunca concede propriedade.

## Bloqueio de inicialização

Os testes `network9` com BigBangGyms 0.5.1 e `network12` com BigBangGyms 0.5.4 abortaram na inicialização. A injeção obrigatória `bigbanggyms.mixins.json:AdminShopGate` usa a assinatura anterior de `AdminShopTransactionService.runSingleTransactionPipeline`. O Essentials 1613, que traz /sellall, acrescenta um parâmetro `InventorySale$Line` entre a quantidade e o retorno da injeção. O Mixin rejeita a assinatura antes do primeiro jogador. Esse erro impede a inicialização mesmo com a regra de voo falsa.

A cópia de BigBangGyms 0.5.4 em `correcao-pedestal-20261219` tem SHA-256 `0da7e5685cd8b18d5e0d6dfe230dd667917bd3a123f154e805fe88ecce072b50`. As duas versões incluem o mesmo `AdminShopGate.class` com SHA-256 `041e611b1a6732a3db4cf024bf70944b789c50238782b26e6eea1ab85799e9d2`.

No controle `network13`, o mesmo BigBangGyms 0.5.4 iniciou com o Essentials anterior 1611, SHA-256 `9bdc1ddb1d2682392c2a03b6a58f2b2756c6bc4b0a174faec687fb93ec38e112`. Passaram **31/31 verificações**, inclusive bloqueio e restauração ao simular uma vaga na fila local de ginásios. Esse controle isola o problema de compatibilidade e não substitui o 1613, que contém a loja e /sellall. A configuração de laboratório usou o perfil padrão de ginásios sem a campanha completa.

A correção deve ser coordenada com os responsáveis por Gyms e Essentials. Preservar o bloqueio da loja durante partidas tanto na transação simples quanto na venda em lote. Homologar inicialização, bloqueio e desbloqueio, cancelamento, confirmação de /sellall e saldo antes de qualquer instalação. Não desabilitar o mixin, remover a proteção de compra ou liberar a rede sem os ginásios. Nenhum dos dois projetos foi alterado.

## Loja, propriedade e movimento

A rodada `network8` com o precursor `e236db4` passou nos 66 controles antes do acréscimo da fila de ginásios e da recuperação de arena. A rodada final `network11` usou os hashes da entrega, com BigBangEventos 0.4.0, Regions 1.2.0 e Instances 1.0.0. O mundo desta rodada usa PvP ligado e `allow-flight=false`. A prova anterior na configuração de movimento observada na rede está documentada separadamente. O resultado bruto da rodada final foi **79/80**, com uma falha na amostragem da vida. Não houve modificação retroativa dos resultados.

- **Carteira.** A conta AsaSol recebeu 50 gemas de laboratório. Pela vitrine `/gemas asas` confirmou a Monarca Solar, abriu Minhas asas e equipou pelo menu. O extrato registrou um único débito de 50 para `wing_01`, saldo e reserva zero. A carteira manteve o recibo e a preferência após reinicialização completa do servidor local. A coleção exibiu 2/16. O cliente publicado anterior, `0.8.15+map.1.market.1`, recebeu o pedido de atualização e permaneceu com 50 disponíveis, reserva zero e sem débito.
- **Dois clientes.** A conta AsaLua entrou depois e recebeu o visual já equipado. A tentativa de equipar `wing_01` diretamente sem direito foi recusada. Os dois viram os respectivos visuais e o desaparecimento durante o isolamento de instância. Fechar a sessão restaurou as visões. Desativar pelo comando retirou a asa remota.
- **Mesma física.** A compra não substituiu o avanço. AsaLua usou a Andorinha sem comprar. A pilha caiu de três para dois foguetes em cada conta. Na amostra de voo sustentado de AsaSol, Z passou de 0,5 a 83,7. O peitoral de diamante permaneceu com dano zero. A elytra física teve prioridade. O teste de partida, fechamento de inventário, Nether, morte com renascimento, teleporte, região negada, inscrição de evento, instância e retorno registrou a mudança de autorização esperada.
- **PvP.** O golpe interrompeu a autorização de ambos até o fim da pausa. A vítima foi de Z 2,7 para 4,7. A verificação `pvp hit` procurava vida abaixo de 20 em amostras de quatro ticks no modo pacífico. A leitura ficou em 20. Os arquivos vanilla dos UUIDs descartáveis, preservados em `damage.json`, registraram `minecraft:damage_dealt=10` para AsaSol e `minecraft:damage_taken=10` para AsaLua. Esse contador usa décimos de ponto de vida. A sonda seguinte observa diretamente `AFTER_DAMAGE`. A repetição `network14` confirmou o golpe no evento direto, o bloqueio de ambos e a retomada. Passaram **16/16** verificações com os mesmos JARs 1613 e 0.8.16+asas.1.
- **Movimento.** Em queda com a marca competitiva, salto e solicitação direta de planeio foram recusados. O teste local submeteu um deslocamento inválido no chão e outro durante o voo. O servidor rejeitou ambos e interrompeu o planeio após a correção. Nenhum aviso nas janelas dos voos válidos. Dos cinco alertas, dois pertencem aos testes negativos e três ocorreram no mesmo segundo de teleportes administrativos do respectivo jogador. Ver `alerts.json`. Essa correlação não exclui a necessidade de revalidar com a latência da rede.

## Modos e atividades

A rodada `network10` passou nas **29 verificações** e isolou as demais integrações com os JARs finais e sem BigBangGyms. O servidor estava em sobrevivência. O jogador escolheu a Andorinha com `/asas equipar basic`, recebeu o avanço de teste e permaneceu sem voo até a autorização explícita. Os adaptadores consultam o estado atual no servidor em cada decisão. Na presença de um módulo que deveria responder, erros de resolução ou de execução bloqueiam o voo até reavaliação por reload ou reinício. Respostas booleanas ambíguas são tratadas como restrição.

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

## Critérios ainda abertos

- Corrigir a incompatibilidade de inicialização e repetir o conjunto com os binários definitivos. Confirmar a instalação real de cada proteção, os dados do mapa, as regras da largada ao encerramento e a recuperação após desconexão. Modalidades sem integração ou marcador confirmado mantêm o voo global desligado.
- Repetir testes de equilíbrio com armadura, fuga, provas de coleta e travessia no mapa real de homologação. O teste sintético de esmeralda e os ensaios anteriores de movimento estão em [asas.md](asas.md) e [asas-homologacao.md](asas-homologacao.md). O inventário anterior da rota não encontrou Grim. Uma mudança de anticheat exige nova validação, sem isenção ampla.
- Validar o conjunto completo do modpack e o transporte autenticado, revisar as regras comerciais oficiais e a economia antes de qualquer oferta. O mesmo progresso gratuito e a mesma mecânica valem para todos. Sem preço em dinheiro, venda, publicação, push, instalação ou reinício na rede.

## Reprodução em ambiente descartável

Na raiz do Addons, usar as bibliotecas locais de Java 21, Fabric e Cobblemon e os utilitários indicados em [asas-homologacao.md](asas-homologacao.md). Compilar um arquivo Git isolado de `ed0f340` com `./gradlew --offline --no-daemon --max-workers 2 -Pmod_version=0.8.9+wings.ed0f340 build`. Usar o JAR remapeado do build isolado para `$ASAS`, as bases conferidas para `$BASE_SERVIDOR` e `$BASE_CLIENTE` e o candidato 1613 para `$ESSENTIALS`. Executar as ferramentas do commit `9305825` com diretórios novos, fora do modpack pessoal e da instalação da rede.

```sh
python3 -B tools/wings-network/package.py "$ASAS" "$BASE_SERVIDOR" "$BASE_CLIENTE" "$ESSENTIALS" "$SAIDA"
(cd "$SAIDA" && sha256sum -c SHA256SUMS)
/home/pedro/.local/bin/codex-minecraft -- unshare -Urn python3 -B tools/wings-network/run.py \
  "$SAIDA"/server/*-server.jar "$ESSENTIALS" "$BASE_CLIENTE" "$RESULTADOS" "$SAIDA"/client/*-client.jar
```

Cada execução usa um `$RESULTADOS` inédito. Acrescentar `--activities` para a bateria de atividades independentes, `--with-gyms` para incluir o Gyms 0.5.4 ou `--pvp` para repetir até o fim da pausa de combate. O teste sem opção cobre loja, dois clientes simultâneos, PvP, movimento, áreas, reinício e cliente anterior. Em todos os casos, conferir `checks.json`, `manifest.txt`, a saída do coordenador e os registros do servidor, inclusive em caso de interrupção antes dos testes. Os resultados anteriores constituem evidência histórica e não substituem a repetição com a combinação corrigida.
