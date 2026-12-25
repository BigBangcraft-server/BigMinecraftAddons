# Coleção de asas

> **BigMonCraft 1.0.13 em preparação** • Consulte a [integração Porto](porto-1.0.13.md). Para esse pacote, use as variantes separadas de cliente e servidor. O build genérico não inclui todas as integrações das bases instaladas.

Fabric 1.21.1 com Java 21 e Cobblemon 1.8.4. Candidato local [0.8.16+asas.1](asas-entrega.md) com [manifesto e reversão](asas-instalacao.md). Voo desligado por padrão. Sem ativação na rede.

`/asas` abre a coleção. Clique no desenho e escolha **Costas**, **Frente** ou **Voo** para testar o visual com a própria skin. **Equipar** troca o único par ativo quando o jogador está no chão. **Desativar** remove a seleção. A asa básica Andorinha é gratuita. Um visual bloqueado abre a vitrine `/gemas asas` se a integração estiver disponível. Após a compra, reabra `/asas`. A compra é permanente, sem desgaste, expiração, entrega de item ou ocupação de slot.

![Andorinha seguida pelos 15 modelos, da esquerda para a direita](asas.png)

| ID | Nome | ID | Nome |
| --- | --- | --- | --- |
| basic | Andorinha | wing_08 | Fênix de Brasa |
| wing_01 | Monarca Solar | wing_09 | Geada Boreal |
| wing_02 | Dragão de Jade | wing_10 | Flor de Lótus |
| wing_03 | Véu Fantasma | wing_11 | Serafim Dourado |
| wing_04 | Mariposa do Eclipse | wing_12 | Morcego Rubro |
| wing_05 | Fada do Orvalho | wing_13 | Engrenagem a Vapor |
| wing_06 | Ametista Imperial | wing_14 | Raio Cobalto |
| wing_07 | Maré de Coral | wing_15 | Lua Crescente |

## Capturas do laboratório

A primeira rodada rodou no cliente Loom com servidor integrado, sem o Essentials dedicado. A mensagem de loja indisponível nas prévias confirma esse cenário.

| Dragão de Jade de costas | Frente | Voo |
| --- | --- | --- |
| ![Costas](asas/jade.png) | ![Frente](asas/frente.png) | ![Voo](asas/voo.png) |

Veja também [Monarca Solar](asas/monarca.png), [Véu Fantasma](asas/fantasma.png), [Andorinha equipada](asas/mundo.png) e [voo com foguete](asas/foguete.png).

## Integração com a loja

BigBangEssentials controla os 15 produtos a 50 gemas cada por padrão e é o único responsável por preço, saldo, débito, transação e propriedade. Usar esses nomes no catálogo `gem_shop.json`, preservando os IDs. Os PNGs de `textures/wings/<id>_icon.png` são imagens da coleção do Addons. O campo de item da loja do Essentials requer um identificador de item registrado. Não registrar essas texturas como itens.

O contrato `docs/modules/gems/INTEGRACAO_ASAS.md` do Essentials define `GemsApi.version() == 1` e `wingsAsync(UUID)`. A resposta volta à thread do servidor e exige a mesma sessão, o mesmo UUID e a solicitação mais recente. Uma espera além de cinco segundos resulta em modo gratuito. A desativação é imediata. Builds antigos do contrato sem a consulta assíncrona ficam em modo gratuito. O servidor consulta os direitos ao restaurar o visual pago, abrir a coleção e efetuar uma ação. Uma falha da API bloqueia as skins pagas na consulta e preserva a preferência salva. O anexo persistente Fabric `bigminecraftaddons:wing` guarda só a seleção. Não há pacote de concessão, nem escrita no Essentials. `/asas equipar <id>` e `/asas desativar` usam o jogador da conexão. A coleção usa 16 bits, com a asa grátis no bit zero. Uma expansão além de 16 entradas requer novo protocolo.

Clientes com o canal `bigminecraftaddons:wings/state_v1` recebem o visual dos jogadores rastreados. Somente o dono recebe a coleção e a indicação de voo. Clientes sem esse canal recebem um aviso de atualização pelo comando e não ativam o recurso. A versão candidata do Essentials 1615 consulta o canal antes de abrir a vitrine e ao autorizar a compra. Sem o canal, a loja deve orientar a atualização e impedir a transação.

## Contrato de voo independente da compra

A coleção responde à pergunta “qual aparência mostrar?”. A política de voo responde a “este jogador pode planar agora?”. A primeira usa os direitos da loja. A segunda recebe apenas o jogador e o prazo de bloqueio. O cliente recebe a permissão para prever a ação e o servidor revalida o voo na partida e em cada tick. O serviço de gemas não fornece, acelera ou prolonga o voo.

| Situação | Aparência | Voo |
| --- | --- | --- |
| Desativada ou cliente sem canal | Nenhuma | Desligado |
| Andorinha ativa | Andorinha | Regra comum |
| Compra confirmada e par ativo | Aparência adquirida | Mesma regra comum |
| Preferência paga salva, direito indisponível na consulta | Andorinha até nova consulta válida | Mesma regra comum |
| Tentativa de equipar sem direito | Mantém a seleção válida anterior | Não ativa voo |

Uma indisponibilidade da loja não apaga a preferência paga nem derruba o jogador. A passagem para a aparência básica não acrescenta itens ao inventário. O desbloqueio comum de Idade do Ferro é uma proposta para avaliação. Não oferecer atalhos pagos, nem mesmo por meio de saldo, kit, VIP ou avanço concedido por compra.

## Voo e equilíbrio

Instalar a mesma versão do Addons no servidor e no cliente e reiniciar em manutenção autorizada. O comando administrativo `/gamerule bigWingFlight true` habilita o voo gratuito. O padrão é falso. A regra pode ser revertida para falso sem apagar compras. Após concluir o avanço vanilla de fundir ferro (`minecraft:story/smelt_iron`), todos os jogadores elegíveis podem usar a Andorinha ou qualquer outro par adquirido. Pressione pulo em queda e use foguete normalmente. O Fabric verifica a autorização no início e durante o voo. Minecraft continua responsável pela trajetória, colisão, dano, impulso e consumo. Uma elytra física tem precedência e segue as próprias regras de desgaste.

A configuração inicial limita o voo a sobrevivência no mundo principal, sem montaria, água, lava, container aberto, item no cursor, batalha Cobblemon ou instância. Entrada, renascimento, recarga, teleporte e combate causam pausa de cinco segundos de jogo. As APIs opcionais de Regions, Instances e BigBangEventos bloqueiam o voo se falharem. Uma sessão ativa de evento identificada por BigBangEventos.api().getSessionByPlayer(UUID) também o bloqueia. A região resolvida deve permitir elytra e voo, e visitantes precisam de autorização explícita. O Addons não concede permissões ao anticheat. Validar o ambiente real com armadura no peitoral, PvP, corridas, áreas competitivas e regras de movimento antes de ativar. Se o anticheat exigir elytra física ou se o voo prejudicar o progresso ou o equilíbrio, manter a regra desligada nessas condições.

O candidato também consulta o combate do Essentials, as filas e batalhas de ginásio e ranqueada, a Liga, a equipe travada e a sessão de torneio, a recuperação de arena, as expedições de dungeon e safári, os eventos mundiais e as sessões de torre ou raid. O [relatório de entrega](asas-entrega.md) especifica os cenários exercitados, as dependências opcionais e a validação com o Gyms 0.5.4. O voo da Andorinha e o de cada aparência paga passam pela mesma decisão do servidor.

### Coleta cronometrada, travessia e combate

Para provas sem integração própria, o módulo da prova deve aplicar a tag de entidade `bma_no_wing_flight` na thread do servidor antes da largada. No ensaio com o Essentials 1611, o console rejeitou `tag`, inclusive via `execute as` e `minecraft:tag`. Não confiar no envio de um comando como confirmação. Conferir a presença da marca no jogador, aplicar o mesmo controle ao reconectar ou renascer e suspender a largada se a proteção não estiver presente.

```java
// ServerPlayer player, na thread do servidor
player.addTag("bma_no_wing_flight");
boolean bloqueado = player.getTags().contains("bma_no_wing_flight");
```

No encerramento ou cancelamento, o módulo que controla a prova deve chamar `player.removeTag("bma_no_wing_flight")` somente se não houver outro bloqueio ativo. A integração com cada modalidade ainda precisa de validação. Sem integração, manter o voo virtual desligado durante a prova.

A tag desliga apenas o voo virtual. Uma competição a pé também deve restringir a elytra convencional, montarias e demais formas de deslocamento pelas próprias regras. Aplicar o bloqueio em terra, pois não há imunidade à queda. Em combate, o dano entre entidades interrompe o voo do atacante e da vítima e bloqueia nova decolagem por 100 ticks. O sistema não desfaz o impulso de movimento anterior nem elimina a vantagem de aproximação antes do primeiro golpe. Proibir voo nas arenas inteiras quando necessário.

## Comercialização

As [diretrizes de uso do Minecraft](https://www.minecraft.net/en-us/usage-guidelines) nas seções *Servers and hosting* e *Extended functionality and modifications* proíbem vantagens competitivas pagas e cosméticos que imitem capas. Os dois apêndices se abrem lateralmente e não substituem a capa. A compra não libera nem acelera o voo. A regra gratuita igual para todos deve ser preservada. Rever a forma visual e a política antes da venda, pois a interpretação final cabe à Mojang. Não há aprovação comercial presumida.

O [suporte oficial de Pokémon](https://support.pokemon.com/hc/en-us/articles/360000634094-Can-I-use-Pok%C3%A9mon-images-or-materials) solicita que nomes, personagens e desenhos da marca não sejam usados nem associados a projetos. Dragão de Jade e Véu Fantasma usam ilustrações e nomes próprios. A oferta futura deve manter os desenhos e os títulos próprios, sem associar o produto a uma franquia. Revisar também as imagens de divulgação e a apresentação completa antes da venda.

As gemas não podem ter valor resgatável, conversão em dinheiro, transferência entre servidores ou associação enganosa com Minecoins. Exigir contas legítimas, preços e condições disponíveis antes da entrada, histórico on-line das compras em dinheiro, privacidade e conteúdo adequado a todas as idades. Não atrelar benefícios à posse de produto externo. O valor em dinheiro de uma gema permanece indefinido.

## Reprodução local

- `python3 tools/generate_wings.py` usa Pillow para gerar o catálogo, as texturas e os ícones originais.
- `./gradlew --no-daemon build` inclui os testes de IDs, máscaras, regiões e silhuetas.
- `/home/pedro/.local/bin/codex-minecraft -- bash tools/wings-lab.sh` abre o cliente Loom sob Xvfb com mundo plano descartável. Não usar o perfil pessoal. O script exige a vaga normal do coordenador local e caches Gradle preparados. Os resultados ficam em `local/wing-results`. O código do laboratório não entra no JAR.

### Resultado da homologação local de equilíbrio

No mundo plano descartável, o jogador de sobrevivência com Andorinha, peitoral vazio e avanço Idade do Ferro percorreu 36,04 blocos em 23 ticks do cliente após usar um foguete. O servidor confirmou o consumo de 3 para 2. Essa medição depende da trajetória e não representa velocidade garantida. Um ataque de jogador simulado pelo Fabric reduziu a vida de 20 para 18, encerrou o planeio e negou nova decolagem imediata.

Com a tag de bloqueio, a coleta normal de uma esmeralda foi confirmada em até 20 ticks do servidor, dentro da janela de 40. Na mesma prova o cliente e a tentativa direta no servidor não conseguiram iniciar o voo em queda. Remover o bloqueio permitiu planar de novo. Desativar a asa em voo interrompeu o movimento de elytra.

A [homologação no servidor dedicado](asas-homologacao.md) cobre a compra com créditos fictícios, dois clientes simultâneos, um cliente antigo e os módulos de proteção. A decisão de ativar o voo e oferecer os produtos na rede continua pendente.
