# Porto • integração do BigMonCraft 1.0.13

Candidato para Fabric 1.21.1 e Java 21. A versão 0.8.17+porto.4 combina as asas com o cliente do placar C. A troca de layout posterior fica no Essentials. Não inclui o protótipo de colisão do Addons. O módulo de regiões do Essentials usa as equipes de cada conexão e os claims do FTB.

O contrato v1 mantém o resultado de `wingsAsync(UUID)` separado da abertura da loja. Sem resposta explícita de `GemsApi.salesEnabled()` o botão de compra fica indisponível, inclusive em um servidor com contrato anterior. A preferência e as asas já adquiridas continuam consultáveis. O voo virtual inicia desligado, exige o mesmo avanço para a Andorinha e para os quinze visuais e respeita as proteções de atividade. Para BigBangCobbleEvents, a versão 0.1.0 tem o serviço estático no ponto de entrada. As demais versões exigem o módulo de mundo identificável. Falhas de resolução ou de leitura impedem a autorização.

## Convivência com o minimapa

Em janelas pequenas, o JourneyMap pode cobrir as primeiras linhas do placar. A composição usa um mixin do cliente para afastar somente o objetivo `bbe_porto` quando o minimapa está visível. O servidor mantém a escolha das linhas, a leitura do saldo e a missão ativa. Os objetivos de arena preservam o posicionamento original. O teste de geometria cobre 1 a 15 linhas e alturas lógicas de 240 a 1080.

## Empacotamento

O JAR genérico de Gradle e o artefato de CI não devem substituir o Addons do BigMonCraft. O cliente e o servidor publicados anteriormente têm bases distintas com integrações de mapa, RCT e PokéMarket. A variante correta de cada lado preserva essas entradas e o catálogo original. Usar os artefatos 0.8.16+asas.1 conferidos como **entradas de construção**. A revisão do mercado usa o Essentials 1626 ou a versão consolidada posterior.

```sh
./gradlew --no-daemon build
python3 -B tools/wings-network/porto.py build/libs/*porto.4.jar \
  "$BASE_ASAS_SERVIDOR" "$BASE_ASAS_CLIENTE" "$ESSENTIALS" "$DIRETORIO_NOVO"
```

Verificar o resultado contra o manifesto de homologação. O empacotador exige os hashes das duas bases e substitui apenas a versão, as classes de ServiceScreen e do painel, a declaração do mixin de posicionamento, a leitura da missão, a disponibilidade de compra e a integração com os eventos. Manter os JARs de servidor fora do cliente. A regra de voo e a loja continuam fechadas enquanto a operação não aprovar a abertura de cada recurso.

O [relatório de asas](asas-entrega.md) e as [instruções anteriores](asas-instalacao.md) registram a rodada histórica. Não usar os builds 1612 a 1615 nem a variante 1619 de regiões para implantar ou reverter esta composição. Restaurar o backup integral imediatamente anterior à troca, preservando o histórico da carteira, os recibos e as preferências.
