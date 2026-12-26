# Contrato de integração da vitrine

## Provador pessoal • laboratório

Desligado por padrão. O servidor de ensaio precisa de `-Dbigminecraftaddons.wardrobe.preview=true`, Essentials com Wardrobe e Addons com `wardrobe/private_v2` nos dois lados. A versão distribuída 0.8.18+porto.vitrine.1 ainda não recebe esse canal. O atalho em /gemas depende também da vitrine aberta, da permissão de saldo e da presença do comando /bmcprovador. O provador é gratuito. A oferta no servidor continua desligada por padrão.

O servidor lê o catálogo de Wardrobe.Category e consulta GemsApi.entitlements por UUID fora da thread do jogo a cada abertura e troca. O quadro S2C é privado, limitado a 47 itens e enviado após conferir a conexão. Uma falha de leitura limpa a seleção. Somente uma consulta fica pendente por sessão.

No modo privado, FittingClient registra as duas camadas e mostra apenas os itens do próprio jogador. As setas usam a arte de prévia de cabeça, o ícone da mochila e as curvas de EffectPreview. A navegação não altera a seleção. Equipar e remover exigem nova leitura do recibo. No modo privado a seleção dura até a desconexão. O provador não cria recibos, não debita gemas e não concede benefícios.

## Ensaio multijogador opcional

Com preview e multiplayer explicitamente ligados, o servidor guarda somente a preferência nos dados Fabric do jogador. Ao entrar ou renascer, cruza os IDs salvos com recibos atuais antes de transmitir qualquer aparência. O canal appearance_v1 envia cabeça e mochila aos clientes compatíveis que rastreiam o jogador. O canal observed_v1 reutiliza efeitos autorizados a até dez blocos, com limite de dois emissores remotos por cliente. Capacete, asa ou élitro podem ocultar a peça sem removê-la. A prévia de um cartão permanece local. Ver [aceite com dois clientes](aceite-colecao-36.md).

## Antes da liberação pública

### Catálogo e propriedade

- Usar as categorias head e mochila com IDs completos e estáveis. Conferir os 12 itens de HeadCosmetics.items() em head/catalog.json e os 12 de Mochilas.catalog() em mochila/catalog.json após a recarga. O catálogo local só restringe a interseção entre ativos aprovados pelo servidor e capacidades da conexão. Falta de negociação ou de recibos sincronizados oculta a categoria. Um conjunto vazio de recibos concluídos indica que todos os modelos visíveis seguem bloqueados.
- Para a próxima versão pública, Negociar versão e IDs suportados por conexão antes de enviar a coleção. O servidor lê GemsManager.entitlements(UUID) fora da thread do jogo e valida a mesma conexão no retorno. Reconstruir Wardrobe.snapshot por categoria e jogador com o catálogo aprovado e a seleção persistida. Responder ao titular com revisão, categoria, IDs visíveis, propriedades e seleção. Para observadores rastreando o titular, replicar somente UUID, revisão e seleção pública válida por categoria.
- Rejeitar revisões antigas. Limpar no desligamento e atualizar ao rastrear, entrar, renascer, trocar de dimensão e recarregar recursos. A seleção é uma por categoria, nula para remover. O servidor verifica o ID e recibo atual antes de aplicar Snapshot.select e persistir. Nunca aceitar preço, propriedade ou UUID de comprador do cliente. Não usar WingFrame para essas categorias.
- Compra futura somente após aprovação visual, capacidade negociada, autorização expressa e preço positivo no servidor. Revalidar cotação na confirmação e usar o débito permanente gemshop por UUID e ID do Essentials. O recibo define a propriedade. Reconsultar o resultado após falha incerta. A vitrine atual filtra essas categorias e também rejeita a compra direta pelo catálogo genérico. O desbloqueio requer integração de código e homologação.

## Cliente

Manter registro único na inicialização antes da primeira recarga. HeadCosmetics.register recebe a seleção de head por UUID, a opção de mostrar cabeça e o alcance. Mochilas.register recebe uma função que retorna Mochilas.Selection(id,false) para a seleção pública válida ou null, e o alcance. Provar usa um manequim com UUID distinto, sem equipamento, HeadCosmetics.Preview ou Mochilas.Selection(id,true). A prova local não envia compra e não muda a seleção real. Respeitar capacete, élitra, asas, invisibilidade e preferências de alcance. Não conceder voo nem bônus.

## Pagamentos e Safári

GemShopMenu usa service_v1 para apresentar os cartões. O servidor controla os slots, confirmações, preços e bloqueios. A aba Comprar gemas consulta o contrato opcional GemPixMenu.open(ServerPlayer) do laboratório de pagamentos. Estados do pedido e QR privado permanecem naquele módulo. A aba Safári usa GemBoosts.offersV1 e buyV1. O prazo vem de boosters.expires e o cliente apenas apresenta a contagem regressiva.


## Efeitos

A categoria effects reserva os slots effects_aura, effects_trail, effects_arrival e effects_capture, três IDs por slot. Wardrobe.effects valida a seleção contra o catálogo aprovado, a conexão e os recibos, descartando os IDs incompatíveis. No provador, EffectServer recebe seleções privadas validadas em memória e as suspende em batalha. Uma futura integração deverá rejeitar arenas e indisponibilidade, invalidar revisões antigas e consultar somente o snapshot em memória. Consulte docs/effects.md e os guias de head e mochila antes de conectar os renderizadores. Cada efeito permanente custa 20 gemas.


## Preços aprovados para a coleção

Cabeça custa 15 gemas, mochila 25 e efeito 20 por item permanente. Asas continuam a 50 cada. O catálogo aprovado reside no Essentials em gem-shop/wardrobe.json dentro do JAR. A prévia permanece gratuita e não envia intenção de compra. Só a confirmação no servidor pode gastar gemas. Os preços no cliente não autorizam débito. Consulte [o aceite](aceite-colecao-36.md) antes de qualquer oferta.

Os 12 chapéus atuais ficam em prévia até a validação das 23 skills. Mochilas exigem integração de 54 espaços por recibo. Ambos os bloqueios são independentes dos efeitos.
