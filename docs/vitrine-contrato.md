# Contrato de integração da vitrine

Estado de desenvolvimento. Sem registro de renderizadores, preços, pacotes ou vendas para cabeça e mochila. Os ativos e as classes estão compilados no candidato. O protocolo de seleção continua pendente. Referência do servidor em com.pedrodalben.bigbangessentials.economy.gems.shop.Wardrobe.

## Catálogo e propriedade

- Usar as categorias head e mochila com IDs completos e estáveis. Conferir os 12 itens de HeadCosmetics.items() em head/catalog.json e os 12 de Mochilas.catalog() em mochila/catalog.json após a recarga. O catálogo local só restringe a interseção entre ativos aprovados pelo servidor e capacidades da conexão. Falta de negociação ou de recibos sincronizados oculta a categoria. Um conjunto vazio de recibos concluídos indica que todos os modelos visíveis seguem bloqueados.
- Proposta para o próximo protocolo, ainda sem canal registrado. Negociar versão e IDs suportados por conexão antes de enviar a coleção. O servidor lê GemsManager.entitlements(UUID) fora da thread do jogo e valida a mesma conexão no retorno. Reconstruir Wardrobe.snapshot por categoria e jogador com o catálogo aprovado e a seleção persistida. Responder ao titular com revisão, categoria, IDs visíveis, propriedades e seleção. Para observadores rastreando o titular, replicar somente UUID, revisão e seleção pública válida por categoria.
- Rejeitar revisões antigas. Limpar no desligamento e atualizar ao rastrear, entrar, renascer, trocar de dimensão e recarregar recursos. A seleção é uma por categoria, nula para remover. O servidor verifica o ID e recibo atual antes de aplicar Snapshot.select e persistir. Nunca aceitar preço, propriedade ou UUID de comprador do cliente. Não usar WingFrame para essas categorias.
- Compra futura somente após aprovação visual, capacidade negociada, autorização expressa e preço positivo no servidor. Revalidar cotação na confirmação e usar o débito permanente gemshop por UUID e ID do Essentials. O recibo define a propriedade. Reconsultar o resultado após falha incerta. A vitrine atual filtra essas categorias e também rejeita a compra direta pelo catálogo genérico. O desbloqueio requer integração de código e homologação.

## Cliente

No inicializador compartilhado futuro, registrar uma única vez antes da primeira recarga. HeadCosmetics.register recebe a seleção de head por UUID, a opção de mostrar cabeça e o alcance. Mochilas.register recebe uma função que retorna Mochilas.Selection(id,false) para a seleção pública válida ou null, e o alcance. Provar usa um manequim com UUID distinto, sem equipamento, HeadCosmetics.Preview ou Mochilas.Selection(id,true). A prova local não envia compra e não muda a seleção real. Respeitar capacete, élitra, asas, invisibilidade e preferências de alcance. Não conceder voo nem bônus.

## Pagamentos e Safári

GemShopMenu usa service_v1 para apresentar os cartões. O servidor controla os slots, confirmações, preços e bloqueios. A aba Comprar gemas consulta o contrato opcional GemPixMenu.open(ServerPlayer) do laboratório de pagamentos. Estados do pedido e QR privado permanecem naquele módulo. A aba Safári usa GemBoosts.offersV1 e buyV1. O prazo vem de boosters.expires e o cliente apenas apresenta a contagem regressiva.


## Efeitos

A categoria effects reserva os slots effects_aura, effects_trail, effects_arrival e effects_capture, três IDs por slot. Wardrobe.effects valida a seleção contra o catálogo aprovado, a conexão e os recibos, descartando os IDs incompatíveis. A fonte de autoridade do EffectServer permanece sem vínculo e não emite efeitos. Uma futura integração deverá rejeitar arenas e indisponibilidade, invalidar revisões antigas e consultar somente o snapshot em memória. Consulte docs/effects.md e os guias de head e mochila antes de conectar os renderizadores. Não há preços definidos.
