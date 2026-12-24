# Homologação de asas no servidor dedicado

24 de dezembro de 2026 · ambiente local descartável · Minecraft 1.21.1

Este documento preserva o histórico anterior à montagem do par de JARs. Consultar o [relatório consolidado do candidato](asas-entrega.md) para a decisão atual.

**GO para seguir com os testes locais da coleção. NO-GO para ativar o voo na rede, publicar ou vender.** Manter `bigWingFlight false`. A regra desliga o planeio virtual sem apagar a seleção nem os direitos da carteira. As condições comerciais continuam em [Coleção de asas](asas.md#comercialização).

## Pacote e isolamento

- BigMinecraftAddons original `0.8.9+wings.c799600`, SHA-256 `0265474909cef441769546cd0031f7da7569acb3e7a6b489bdd775976238273b`.
- Correção candidata `0.8.9+wings.d4f1f3b`, SHA-256 `e257f5202364482d2e84bce2446e9b7ba10ed2a6fb5f07c8c2ef984189c3ba79`. Compilação isolada com Gradle, 196 testes aprovados e 32 PNGs de asas conferidos no JAR.
- BigBangEssentials `1.0.2.6+build.1607`, SHA-256 `00ee9abb5226a820f4deb02229ca62a9a2319019bd80d1ea49af9d7f99e8373e`. Contrato `GemsApi` v1 com `wingsAsync(UUID)`.
- Fabric API 0.116.19, Cobblemon 1.8.4, owo 0.12.15.4, LuckPerms 5.4.140, BigBangRegions 1.2.0 e BigBangInstances 1.0.0. BigBangEventos 0.4.1-SNAPSHOT na primeira rodada e 0.4.0-SNAPSHOT do servidor de teste na segunda e na terceira.
- Uma JVM dedicada e dois clientes Fabric simultâneos em telas Xvfb independentes. Conexões de loopback em espaço de rede sem rota externa. Contas offline sem OP, mundo plano temporário, créditos de teste e configurações geradas do zero. Sem uso de perfil pessoal, banco de produção ou crédito real.
- Os dois clientes atuais usaram teclado e mouse virtuais e uma sonda que observa a seleção já sincronizada. A sonda de servidor observa autorização e planeio e prepara os cenários pelas APIs reais. Nenhuma sonda altera o direito de compra ou a física. O cliente antigo usou o Addons 0.8.10 sem sonda e sem o canal de asas. Os JARs do produto foram copiados sem mudanças.

## Fluxos observados

| Caso | Resultado |
| --- | --- |
| Compra e escolha | AsaSol abriu `/gemas asas`, confirmou a Monarca Solar, entrou em Minhas asas e equipou `wing_01`. Um débito de 50 gemas reduziu o saldo a zero e a coleção mostrou 2/16. A reconexão recuperou a seleção. |
| Progressão | Mesmo com o visual pago e a regra ligada, o servidor negou voo até Idade do Ferro. AsaLua usou a Andorinha sem compra, com o mesmo avanço. No ensaio, o console concedeu o avanço vanilla para isolar a condição. |
| Visibilidade | AsaLua entrou depois e recebeu a Monarca. Os clientes viram um ao outro e as duas seleções foram conferidas nas capturas e nos mapas locais. Desativar a Andorinha retirou o visual do observador. |
| Região e instância | Região em memória com `visitor-flight=ALLOW` e `allow-elytra=DENY` bloqueou voo. A sessão privada HIDDEN bloqueou voo e retirou as duas representações remotas. Fechar a sessão restaurou a autorização e a visibilidade. |
| Evento | BigBangEventos confirmou a inscrição por `joinEvent`. A sessão impediu o voo até a saída. O teste cobre um evento genérico registrado no núcleo. |
| PvP e inventário | Ataque normal de AsaSol reduziu a vida de AsaLua de 20 para 19. O servidor retirou a autorização de ambos e a devolveu após a pausa. Abrir a loja bloqueou o voo enquanto o contêiner estava aberto. |
| Dimensão | A entrada no Nether foi confirmada por comando condicional de dimensão. Voo negado mesmo após a pausa de teleporte. A volta ao mundo principal restaurou a autorização. |
| Cliente anterior | `/asas` avisou sobre a atualização. Mesmo com Idade do Ferro, `/asas equipar basic` não equipou nem autorizou voo. A loja mostrou o requisito de atualização no botão verde. Cancelar deixou o crédito fictício de 50 intacto. |

**Cliente antigo e loja.** A confirmação ainda aparecia no Essentials 1607. O ensaio parou antes de confirmar nessa conta. O Essentials corrigiu o controle de compatibilidade em `14a9f218` (ensaio histórico). A entrega para instalação e venda continua bloqueada. A versão candidata local é a 1615. Nas evidências de `gemas-20261224/compatibilidade/integrado`, os estados antes e depois da categoria, do atalho em cliente antigo e da perda do canal durante a compra são idênticos. O cliente novo manteve `wing_01` após reinício. Essa rodada da loja usou o Addons 0.8.10+map.1, cuja classe `WingFrame` tem SHA-256 igual à do candidato `d4f1f3b`. Repetir com os JARs consolidados antes da ativação. Compatibilidade declarada não concede propriedade ou voo.

## Regressão de renascimento

Após `/kill` em `c799600`, a seleção sumiu do cliente, a sessão indicou `skin=-1` e o foguete permaneceu em três. Uma reconexão recuperou a compra sem novo débito. A leitura de vida e posição da sonda antiga após a morte foi descartada, pois o servidor havia substituído a entidade. Os registros de seleção vieram do mapa de sessão independente dessa entidade, e a ausência do visual também foi confirmada no cliente.

O Fabric copia o anexo persistente na fase padrão de `AFTER_RESPAWN`. A correção `d4f1f3b` registra a restauração numa fase posterior à transferência e mantém a revalidação assíncrona da propriedade. A sonda passou a consultar a lista atual de jogadores em cada leitura.

Na rodada corrigida, o jogador renasceu com 20 de vida, `skin=1`, pausa de voo ativa e seleção já visível no próprio cliente. Uma elytra convencional ocupando o peitoral impediu o voo virtual. Ao trocá-la por um peitoral de diamante, a elegibilidade voltou. Com o peitoral intacto e sem elytra, o servidor confirmou o planeio, a pilha de foguetes caiu de três para dois e o deslocamento horizontal foi de aproximadamente 88,7 blocos até a amostra anterior ao teleporte. O dano do peitoral permaneceu zero. O teleporte encerrou o planeio. Essa distância se refere ao intervalo observado e não determina uma velocidade de referência.

## Alertas de movimento

Em `network3`, 59 das 60 verificações passaram. O verificador estrito de ausência de alertas no log completo reprovou. Os quatro registros `moved too quickly` ocorreram no mesmo segundo de teleportes longos pelo console. Ver linhas 885, 1216, 2245 e 2304 de `network3/server.log`. Os dois primeiros precedem a seleção da asa de cada jogador. Não houve aviso no intervalo entre a queda da plataforma e o teleporte que encerrou o voo com foguete. Os registros não bastam para atribuir a causa dos alertas às asas nem para descartar interrupções em outros cenários.

## Proteção de movimento na rota BigMonCraft

Em 24/12/2026, o inventário em modo de leitura do backend Fabric que atende a rota BigMonCraft e do proxy Velocity dessa rota não mostrou o Grim. Foram consultados os nomes dos JARs, classes do pacote do Grim e os registros de inicialização. No backend havia 100 JARs, 237 módulos carregados pelo Fabric, nenhum diretório de configuração do Grim e nenhuma indicação do anticheat no log atual. No proxy havia 14 plugins. O registro de PacketEvents 2.15.1-SNAPSHOT vinha do nLogin. PacketEvents sozinho não comprova a instalação do Grim. A inspeção se limita a essa rota e a esse instante.

Por isso não há uma versão ou configuração real do Grim nessa amostra para reproduzir. O repositório local em `3a9cdf10c` não identifica uma instalação. Não foi criado adaptador nem concedida exceção. Se a proteção mudar, o voo deve continuar desligado até um ensaio com o binário e a configuração correspondentes. Um eventual suporte precisaria distinguir a elegibilidade do começo efetivo do planeio, consultar o estado autorizado do servidor a cada transição e preservar todas as verificações de trajetória e impulso. Não aceitar o estado alegado pelo cliente, forjar peitoral ou isentar o jogador inteiro.

### Configuração reproduzida

- Minecraft 1.21.1, Fabric Loader 0.20.1, Fabric API 0.116.19, Cobblemon 1.8.4, Lithium 0.15.4 com `mixin.world.chunk_access=false`, LuckPerms 5.4.140, owo 0.12.15.4, Instances 1.0.0 e Eventos 0.4.0-SNAPSHOT. Foram comparados os SHA-256 de Fabric API, Cobblemon, Lithium, LuckPerms, owo, Instances, Eventos e Essentials. Regions estava ausente no backend e foi omitido do servidor deste ensaio.
- Sobrevivência, dificuldade normal, distâncias de visão 9 e simulação 6, `pvp=false`, `allow-flight=true` e `disableElytraMovementCheck=false`, conforme a leitura do backend. A permissão global de voo preexistente na rota afeta a fiscalização vanilla de flutuação. A regra de movimento de elytra permanece ativa. A rodada anterior com `allow-flight=false`, PvP ativo e Regions é complementar.
- O arquivo do Essentials com sufixo 1606 no servidor tem versão interna 1611 e SHA-256 `9bdc1ddb1d2682392c2a03b6a58f2b2756c6bc4b0a174faec687fb93ec38e112`. O JAR foi usado sem alterações, com dados descartáveis. Sem a classe GemsApi, a prova de movimento usou a Andorinha gratuita. A compra pertence ao ensaio anterior da versão candidata da loja.
- O pacote de referência tinha Addons `0.8.14+map.1.rct.rc2.leave.1`. O laboratório usou o candidato `d4f1f3b` nos dois clientes e no dedicado. A réplica cobre a configuração de movimento num mundo plano isolado, sem importar perfis, credenciais, proxy, mundo principal ou o restante do modpack. Não certifica o conjunto completo de produção ou uma versão futura consolidada do Addons.

### Ensaios negativos e controle físico

Em `network4` o console rejeitou o comando de tag e o jogador permaneceu autorizado. A sonda não deveria ter tratado o envio do comando como confirmação. Outra medição leu a aparência depois de o piloto sair do alcance de rastreamento do observador. A correção de movimento interrompeu o voo, o jogador recebeu dano fatal de queda ao ser teleportado para a plataforma e invalidou a comparação posterior com a elytra. Nenhuma imunidade foi concedida.

Em `network5`, o ensaio passou a consultar a marca na própria entidade antes da queda, medir a visibilidade dentro do alcance e usar água para amortecer quedas entre medições. As variantes de console `execute as` e `minecraft:tag` também falharam. A aplicação por `ServerPlayer.addTag` funcionou. O voo foi negado na queda e ambos os movimentos inválidos foram corrigidos. Passaram 55 de 56 verificações. A única falha foi tratar a imersão em água como pouso físico. O indicador vanilla de voo da elytra ainda estava ativo durante a imersão, com a autorização de voo virtual desativada.

Em `network6`, **59 de 59 verificações passaram** com dois clientes conectados. O teste de pouso físico passou a exigir chão sólido após o contato com a água. O jogador chegou com 20 de vida e sem planeio. Os oito alertas de movimento foram separados por etapa no log.

| Etapa | Alertas de movimento | Resultado |
| --- | ---: | --- |
| Andorinha com peitoral de diamante, dois trechos | 0 | Cada impulso consumiu um foguete de três. Dano do peitoral permaneceu zero. |
| Elytra física | 0 | Um foguete consumido. Autorização virtual desligada. Desgaste vanilla observado. |
| Movimento inválido em solo | 1 | Pedido de deslocamento instantâneo de 256 blocos recusado. A posição horizontal foi preservada. |
| Mesmo movimento inválido em pleno voo autorizado | 1 | Posição recusada e planeio interrompido pela correção. |
| Queda com bloqueio de competição confirmado | 0 | Tecla de salto e tentativa direta no servidor não iniciaram o planeio. Após remover a marca, o voo voltou. |
| Teleportes pelo console | 6 | Todos no mesmo segundo de um comando de teleporte. Inclui o retorno da elytra convencional. |

O controle negativo foi exercitado diretamente no manipulador do servidor em ambiente isolado. Esse resultado confirma a rejeição da entrada testada. Não demonstra cobertura de todo movimento inválido ou de clientes modificados. Os registros de referência são `network6/server.log`, linhas 1272–1273, 1416, 1479, 1616, 1743–1744, 1765, 1784, 1916 e 1938, e `network6/phases.json`. As janelas de teleporte permanecem registradas e são conferidas separadamente. Não há filtro ou permissão de exceção no produto.

## Limites e decisão antes de ativar

1. Repetir no pacote final com latência e rota de autenticação equivalentes às da rede. Separar os alertas de teleporte dos alertas de trajetória. Conferir as regras de flutuação e de deslocamento sem criar exceções globais.
2. O código local do Grim em `3a9cdf10c` exige elytra física utilizável em `GrimPlayer.canGlide()` no 1.21.1. O teste experimental `ElytraD` identifica o planeio sem o item. É um risco de incompatibilidade por inspeção do código. O Grim não foi encontrado na rota verificada. Se a proteção em uso não suportar planeio virtual autorizado, manter o recurso desligado. Não simular equipamento nem desabilitar a fiscalização.
3. Validar em cada arena e modalidade competitiva o acesso antes da largada, durante a prova e no encerramento. Instâncias e inscrições do BigBangEventos foram exercitadas com dados de laboratório. Eventos de mundo aberto fora dessa API precisam aplicar o bloqueio específico ou a tag `bma_no_wing_flight`. O teste anterior de esmeralda é uma prova sintética de coleta. Não representa cada torneio, missão ou batalha da rede. Confirmar o equilíbrio de aproximação e fuga com armadura e a progressão comum sem atalhos pagos.
4. A atualização do Addons deve estar claramente sinalizada antes de qualquer oferta. Revalidar a política de comercialização, a distinção visual em relação a capas e a ausência de vantagem paga. A loja e o voo dependem de decisões separadas. O preço usado é de laboratório e não define valor em dinheiro.

## Reprodução e evidências

O coordenador depende dos utilitários locais de `BigBangEssentials/tools/bigmoncraft`, das bibliotecas Java 21 e do Minecraft 1.21.1 em cache, dos módulos locais indicados, Xvfb, XTest e Pillow. Na raiz do Addons, com os caminhos locais já definidos e uma pasta de saída inédita, executar o comando abaixo. O diretório temporário é removido ao fim. A pasta de evidências permanece fora do Git.

```sh
/home/pedro/.local/bin/codex-minecraft -- unshare -Urn python3 -B \
  tools/wings-network/run.py "$ADDONS" "$ESSENTIALS" "$ANTIGO" "$RESULTADOS"
```

A configuração das rodadas iniciais usa o BigBangEventos 0.4.0-SNAPSHOT. O ensaio encerra com erro se alguma verificação falhar, inclusive alertas de movimento. Os resultados locais ficam em `local/wing-results/network1`, `network2` e `network3`. Consultar `manifest.txt`, `checks.json`, `server.log`, os logs individuais e as capturas de cada conta. Para movimento, usar a terceira rodada. Na primeira a sonda registrava uma amostra vertical no terceiro campo da posição e esse campo foi descartado. A partir da segunda, a sonda usa a coordenada Z do servidor. As mensagens de serviços de autenticação indisponíveis são esperadas na rede isolada.

Para a prova de movimento, usar a mesma invocação com `--movement` ao final e apontar `$ESSENTIALS` para a cópia verificada do build 1611. O argumento `$ANTIGO` não é carregado nesse modo. Além dos logs e do manifesto, o teste registra `lab.properties` e `phases.json` com os intervalos de bytes e os alertas por etapa. Os três ensaios de movimento são `network4`, `network5` e `network6`. A injeção de entrada inválida ocorre apenas no manipulador local de teste com um deslocamento fixo. Nenhum cliente envia pacotes forjados pela rede e não há código de ensaio no JAR do Addons.
