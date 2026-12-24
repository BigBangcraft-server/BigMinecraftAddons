# Homologação de asas no servidor dedicado

24 de dezembro de 2026 · ambiente local descartável · Minecraft 1.21.1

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

**Pendência para o Essentials.** A confirmação continua disponível no cliente antigo. O ensaio parou antes de confirmar nessa conta. Para impedir uma compra sem uso imediato, a loja pode verificar o canal `bigminecraftaddons:wings/state_v1` no jogador antes de mostrar a confirmação e antes de lançar o débito de um produto `wing_*`. Esse sinal serve só para compatibilidade. Propriedade e autorização continuam no servidor. A leitura de direitos via contrato v1 funcionou e o Essentials não foi editado.

## Regressão de renascimento

Após `/kill` em `c799600`, a seleção sumiu do cliente, a sessão indicou `skin=-1` e o foguete permaneceu em três. Uma reconexão recuperou a compra sem novo débito. A leitura de vida e posição da sonda antiga após a morte foi descartada, pois o servidor havia substituído a entidade. Os registros de seleção vieram do mapa de sessão independente dessa entidade, e a ausência do visual também foi confirmada no cliente.

O Fabric copia o anexo persistente na fase padrão de `AFTER_RESPAWN`. A correção `d4f1f3b` registra a restauração numa fase posterior à transferência e mantém a revalidação assíncrona da propriedade. A sonda passou a consultar a lista atual de jogadores em cada leitura.

Na rodada corrigida, o jogador renasceu com 20 de vida, `skin=1`, pausa de voo ativa e seleção já visível no próprio cliente. Uma elytra convencional ocupando o peitoral impediu o voo virtual. Ao trocá-la por um peitoral de diamante, a elegibilidade voltou. Com o peitoral intacto e sem elytra, o servidor confirmou o planeio, a pilha de foguetes caiu de três para dois e o deslocamento horizontal foi de aproximadamente 88,7 blocos até a amostra anterior ao teleporte. O dano do peitoral permaneceu zero. O teleporte encerrou o planeio. Essa distância se refere ao intervalo observado e não determina uma velocidade de referência.

## Alertas de movimento

Em `network3`, 59 das 60 verificações passaram. O verificador estrito de ausência de alertas no log completo reprovou. Os quatro registros `moved too quickly` ocorreram no mesmo segundo de teleportes longos pelo console. Ver linhas 885, 1216, 2245 e 2304 de `network3/server.log`. Os dois primeiros precedem a seleção da asa de cada jogador. Não houve aviso no intervalo entre a queda da plataforma e o teleporte que encerrou o voo com foguete. Os registros não bastam para atribuir a causa dos alertas às asas nem para descartar interrupções em outros cenários.

## Limites e decisão antes de ativar

1. Conferir a combinação exata de mods, anticheat, configuração e latência da rede numa réplica autorizada. O diretório de teste local tem `allow-flight=true` e não forneceu um JAR externo de anticheat. O ensaio manteve `allow-flight=false`, sem exceções de movimento ou permissões de bypass. Essa configuração não certifica anticheat de terceiros.
2. O código local do Grim em `3a9cdf10c` exige elytra física utilizável em `GrimPlayer.canGlide()` no 1.21.1. O teste experimental `ElytraD` identifica o planeio sem o item. É um risco de incompatibilidade por inspeção do código. Não foi confirmado o uso dessa revisão na rede. Se a proteção em uso não suportar planeio virtual autorizado, manter o recurso desligado. Não simular equipamento nem desabilitar a fiscalização.
3. Validar em cada arena e modalidade competitiva o acesso antes da largada, durante a prova e no encerramento. Instâncias e inscrições do BigBangEventos foram exercitadas com dados de laboratório. Eventos de mundo aberto fora dessa API precisam aplicar o bloqueio específico ou a tag `bma_no_wing_flight`. O teste anterior de esmeralda é uma prova sintética de coleta. Não representa cada torneio, missão ou batalha da rede. Confirmar o equilíbrio de aproximação e fuga com armadura e a progressão comum sem atalhos pagos.
4. A atualização do Addons deve estar claramente sinalizada antes de qualquer oferta. Revalidar a política de comercialização, a distinção visual em relação a capas e a ausência de vantagem paga. A loja e o voo dependem de decisões separadas. O preço usado é de laboratório e não define valor em dinheiro.

## Reprodução e evidências

O coordenador depende dos utilitários locais de `BigBangEssentials/tools/bigmoncraft`, das bibliotecas Java 21 e do Minecraft 1.21.1 em cache, dos módulos locais indicados, Xvfb, XTest e Pillow. Na raiz do Addons, com os caminhos locais já definidos e uma pasta de saída inédita, executar o comando abaixo. O diretório temporário é removido ao fim. A pasta de evidências permanece fora do Git.

```sh
/home/pedro/.local/bin/codex-minecraft -- unshare -Urn python3 -B \
  tools/wings-network/run.py "$ADDONS" "$ESSENTIALS" "$ANTIGO" "$RESULTADOS"
```

A configuração atual usa o BigBangEventos 0.4.0-SNAPSHOT. O ensaio encerra com erro se alguma verificação falhar, inclusive alertas de movimento. Os resultados locais ficam em `local/wing-results/network1`, `network2` e `network3`. Consultar `manifest.txt`, `checks.json`, `server.log`, os logs individuais e as capturas de cada conta. Para movimento, usar a terceira rodada. Na primeira a sonda registrava uma amostra vertical no terceiro campo da posição e esse campo foi descartado. A partir da segunda, a sonda usa a coordenada Z do servidor. As mensagens de serviços de autenticação indisponíveis são esperadas na rede isolada.
