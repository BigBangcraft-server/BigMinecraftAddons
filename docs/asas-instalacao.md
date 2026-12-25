# Asas • candidato local de 24/12/2026

> **BigMonCraft 1.0.13 em preparação** • Consulte a [integração Porto](porto-1.0.13.md). Para esse pacote, use as variantes separadas de cliente e servidor. O build genérico não inclui todas as integrações das bases instaladas.

**Somente homologação.** Sem autorização para instalar, publicar, reiniciar a rede, vender ou ativar o voo. Proposta para uma próxima versão pública do BigMonCraft, **1.0.13**, sujeita a reserva do número e revisão do pacote completo. Mod Fabric 1.21.1 com Java 21 e Cobblemon 1.8.4. O cliente e o servidor trazem Addons **0.8.16+asas.1**. Os arquivos de cada lado são diferentes.

## Conferência e composição

Na raiz da entrega extraída, conferir `sha256sum -c SHA256SUMS`. Em caso de divergência, interromper a preparação. O arquivo `manifest.json` identifica as bases e o módulo de origem. O comando é uma verificação de integridade local. Não constitui assinatura do distribuidor.

| Destino | Arquivo | SHA-256 |
|---|---|---|
| Servidor | `server/big-minecraft-addons-0.8.16+asas.1-server.jar` | `da8e6bae948a5d444c2478f50989453dc180d5eb8b24fecead2ba9ff6ec9fb4b` |
| Servidor | `server/bigbangessentials-fabric-1.0.2.6+build.1615.jar` | `1635be34b9306caa0c0a31ca3565df675909a205268cb48a659dc93ca7ba38c3` |
| Cliente | `client/big-minecraft-addons-0.8.16+asas.1-client.jar` | `72ed5a2d938925a551092314bee3feb20ea8a7929dc9e2054cb6b10237ff752f` |

O servidor parte de `0.8.14+map.1.rct.rc2.leave.1` e o cliente da versão `0.8.15+map.1.market.1` presente no Technic 1.0.12. O código das asas vem de `ed0f3401085ffd6abe9f04598393f5512621d337`, compilado via Gradle Wrapper em arquivo Git isolado. A ferramenta `tools/wings-network/package.py` exige os hashes de entrada, acrescenta 49 entradas incluindo 32 PNGs, altera apenas `fabric.mod.json` entre as entradas anteriores e compara as 4.692 restantes de cada base byte a byte. Combinação binária do código das asas com os artefatos verificados. As bases contêm mudanças paralelas ausentes do commit isolado. Compilar apenas aquele commit não recompõe mapa, RCT e PokéMarket. O Essentials 1615 incorpora a correção de compatibilidade com Gyms em `de5e44e9`, com /sellall. Não há sonda de laboratório na entrega.

## Sequência para manutenção futura autorizada

1. Reconfirmar os hashes e versões em uso. Se algum lado mudou, refazer a integração com sua base e repetir a homologação. Arquivar fora de `mods` os JARs anteriores de cada lado. Preparar cópia consistente do mundo, anexos Fabric dos jogadores, regras, configurações e banco inteiro do Essentials, incluindo recibos, auditoria, reservas e chaves idempotentes.
2. Com acesso público e compras suspensos, parar o servidor na janela autorizada. Substituir somente os dois mods correspondentes pelos JARs de `server/`. Manter uma única cópia de cada ID. A distribuição do cliente recebe apenas o arquivo de `client/` no lugar do Addons anterior. Preservar o restante da instalação. Atualizar lista de mods obrigatórios, hashes e manifesto do pacote somente na preparação autorizada da distribuição.
3. Inicializar em acesso restrito. Conferir a versão no log, os pontos de entrada, as APIs, o catálogo e a ausência de `Wing flight blocked`. Verificar explicitamente `/gamerule bigWingFlight false` em cada mundo aplicável. A regra persiste após reinicializações. Ela controla exclusivamente o planeio virtual. Para evitar venda, manter a vitrine indisponível retirando as ofertas do catálogo válido e restringindo acesso à loja até aprovação. A primeira abertura pode gerar ofertas em `world/serverconfig/bigbangessentials/gem_shop.json`. Não usar a regra de voo como chave da loja.
4. Em contas descartáveis, abrir `/asas` com a Andorinha, alternar prévias e desativar. Validar `/gemas asas` apenas no laboratório com 50 gemas fictícias e um único débito por direito permanente. Verificar um cliente anterior e um observador tardio. Confirmar a conservação da carteira, seleção e visual após reinício. Revalidar mapa, RCT, PokéMarket e /sellall no conjunto final.
5. Somente em área e janela aprovadas para avaliação, testar `/gamerule bigWingFlight true` após o avanço Idade do Ferro. Pular em queda e usar foguete. Comparar Andorinha e asa paga com o mesmo equipamento. Conferir as restrições em cada percurso e nas transições de inscrição, largada, recuperação e saída. Usar a tag de servidor `bma_no_wing_flight` durante toda atividade sem integração própria e confirmar que foi aplicada pela API. Se faltar essa confirmação, manter a regra global desligada. Não criar exceções de anticheat. Finalizar a avaliação com a regra falsa.

## Reversão

Os builds 1612 e 1613 são incompatíveis com a injeção do Gyms e ficam descartados para instalação ou reversão. O backup verificado pelo responsável do Essentials é o 1611. Reconfirmar o estado e o hash autorizados no momento da manutenção.

Voltar primeiro a `/gamerule bigWingFlight false` e suspender novas compras. Recolher o extrato e aguardar as transações em curso. Tirar uma cópia consistente atualizada antes de parar. Restaurar em conjunto os JARs e configurações anteriores de cada lado e o manifesto anterior do cliente. Confirmar no log os hashes e as versões de retorno. Conservar todos os direitos adquiridos e preferências em backup, inclusive para versões anteriores que não os leem. Conciliar recibos por UUID e produto. Restaurar somente saldos ou apagar o histórico pode duplicar ou perder direitos. Não reabrir o tráfego até concluir a conciliação e os testes de conexão e inventário.
