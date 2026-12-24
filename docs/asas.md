# Coleção de asas

Fabric 1.21.1 com Java 21 e Cobblemon 1.8.4. Prévia local. Não ativado na rede.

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

O contrato `docs/modules/gems/INTEGRACAO_ASAS.md` do Essentials define `GemsApi.version() == 1` e `wings(UUID)`. O servidor consulta os direitos ao restaurar o visual pago, abrir a coleção e efetuar uma ação. Uma falha da API bloqueia as skins pagas na consulta e preserva a preferência salva. O anexo persistente Fabric `bigminecraftaddons:wing` guarda só a seleção. Não há pacote de concessão, nem escrita no Essentials. `/asas equipar <id>` e `/asas desativar` usam o jogador da conexão. A coleção usa 16 bits, com a asa grátis no bit zero. Uma expansão além de 16 entradas requer novo protocolo.

Clientes com o canal `bigminecraftaddons:wings/state_v1` recebem o visual dos jogadores rastreados. Somente o dono recebe a coleção e a indicação de voo. Clientes sem esse canal recebem um aviso de atualização pelo comando e não ativam o recurso. No cliente antigo a loja do Essentials precisa comunicar o requisito do Addons antes de vender.

## Voo e equilíbrio

Instalar a mesma versão do Addons no servidor e no cliente e reiniciar em manutenção autorizada. O comando administrativo `/gamerule bigWingFlight true` habilita o voo gratuito. O padrão é falso. A regra pode ser revertida para falso sem apagar compras. Após concluir o avanço vanilla de fundir ferro (`minecraft:story/smelt_iron`), todos os jogadores elegíveis podem usar a Andorinha ou qualquer outro par adquirido. Pressione pulo em queda e use foguete normalmente. O Fabric verifica a autorização no início e durante o voo. Minecraft continua responsável pela trajetória, colisão, dano, impulso e consumo. Uma elytra física tem precedência e segue as próprias regras de desgaste.

A configuração inicial limita o voo a sobrevivência no mundo principal, sem montaria, água, lava, container aberto, item no cursor, batalha Cobblemon ou instância. Entrada, renascimento, recarga, teleporte e combate causam pausa de cinco segundos de jogo. As APIs opcionais de Regions e Instances bloqueiam o voo se falharem. A região resolvida deve permitir elytra e voo, e visitantes precisam de autorização explícita. O Addons não concede permissões ao anticheat. Validar o ambiente real com armadura no peitoral, PvP, corridas, áreas competitivas e regras de movimento antes de ativar. Se o anticheat exigir elytra física ou se o voo prejudicar o progresso ou o equilíbrio, manter a regra desligada nessas condições.

## Comercialização

As [diretrizes de uso do Minecraft](https://www.minecraft.net/en-us/usage-guidelines) nas seções *Servers and hosting* e *Extended functionality and modifications* proíbem vantagens competitivas pagas e cosméticos que imitem capas. Os dois apêndices se abrem lateralmente e não substituem a capa. A compra não libera nem acelera o voo. A regra gratuita igual para todos deve ser preservada. Rever a forma visual e a política antes da venda, pois a interpretação final cabe à Mojang. Não há aprovação comercial presumida.

As gemas não podem ter valor resgatável, conversão em dinheiro, transferência entre servidores ou associação enganosa com Minecoins. Exigir contas legítimas, preços e condições disponíveis antes da entrada, histórico on-line das compras em dinheiro, privacidade e conteúdo adequado a todas as idades. Não atrelar benefícios à posse de produto externo. O valor em dinheiro de uma gema permanece indefinido.

## Reprodução local

- `python3 tools/generate_wings.py` usa Pillow para gerar o catálogo, as texturas e os ícones originais.
- `./gradlew --no-daemon build` inclui os testes de IDs, máscaras, regiões e silhuetas.
- `/home/pedro/.local/bin/codex-minecraft -- bash tools/wings-lab.sh` abre o cliente Loom sob Xvfb com mundo plano descartável. Não usar o perfil pessoal. O script exige a vaga normal do coordenador local e caches Gradle preparados. Os resultados ficam em `local/wing-results`. O código do laboratório não entra no JAR.
