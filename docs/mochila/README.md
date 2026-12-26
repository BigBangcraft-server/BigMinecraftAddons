# Diário de viagem • BigMonCraft

![Prévia ortográfica de detalhe, costas e frente](colecao.png)

Estudo de proporção com manequim de tronco e iluminação simplificada. As imagens são projeções das caixas geradas, sem o acabamento do atlas do jogo. A categoria está desconectada por padrão. Esta entrega não muda o inicializador Fabric, o protocolo ou a loja.

## Ligação à vitrine

1. No inicializador compartilhado **do cliente**, chamar uma vez `com.pedrodalben.bigminecraftaddons.client.mochila.Mochilas.register(lookup, alcance)` antes da primeira recarga de recursos.
2. `lookup` é uma `Function<AbstractClientPlayer, Mochilas.Selection>`. Para o manequim exclusivo da vitrine, devolver `new Mochilas.Selection(idEmProva, true)`. Usar um UUID próprio, sem élitra, sem asas e sem vínculo com o jogador. Usar o mesmo manequim em 0° e 180° com ajuste de orientação da câmera. Provar não envia compra ou seleção.
3. Para jogadores, fornecer `new Mochilas.Selection(idConfirmado, false)` a partir do estado compartilhado por UUID. Devolver null sem suporte de protocolo, sem seleção ou aguardando sincronização. Reusar o snapshot da vitrine em tracking, troca de dimensão, respawn e reconexão. Limpar no disconnect. Esta camada não guarda seleção nem usa índices de WingFrame.
4. `alcance` é um IntSupplier da configuração de visibilidade em blocos. Zero desliga em mundo. Limite de 64. O lookup pode ainda aplicar preferências por jogador. A prévia ignora distância. A camada acompanha o tronco inclusive durante voo e agachamento, ajusta alças e corpo ao peitoral e dá prioridade visual a élitra e asas equipadas. A ponte MochilaWingVisibility só lê o estado de asas. Em caso de conflito, a seleção permanece no servidor.
5. Consultar `Mochilas.catalog()` após a recarga. `Entry.status(idsComRecibo, idEquipado)` retorna BLOQUEADA, DESBLOQUEADA ou EQUIPADA. Não usar essa apresentação como autorização. Fonte dos nomes, IDs e ícones em `assets/bigminecraftaddons/mochila/catalog.json`. Categoria estável `mochila`. Usar IDs completos, nunca a ordem do JSON. Filtrar pelo catálogo autorizado antes de oferecer a categoria.
6. BigBangEssentials deve validar posse permanente, compra por gemas, comprovante e seleção exclusiva por categoria pelo fluxo comum. Manter vendas desativadas até configurar preço positivo para a categoria. Valor ausente, zero ou negativo bloqueia compra. Não criar inventário, item, bônus ou permissão de voo. A categoria requer o protocolo comum da vitrine. Não enviar IDs pelo canal legado de asas.

## Reprodução e verificação

Com Python 3, Pillow e fontes DejaVu Sans, executar na raiz:

```sh
python3 tools/mochila/gerar.py
python3 tools/mochila/validar.py
./gradlew --offline --max-workers=2 build
python3 tools/mochila/validar.py build/libs/<jar-remapeado>.jar
```

O formato de cada caixa é [u,v,x,y,z,largura,altura,profundidade] em meios pixels do jogador. Atlas UV vanilla de 128×128 e ícone de 64×64. Z positivo aponta para trás. Z negativo separa as alças da frente e, em Y zero, a ponte do ombro. O bake ocorre só na recarga. Um modelo inválido é ignorado.

Na homologação privada em sequência, conferir Steve/Alex, andar, correr, agachar, nadar, voo, peitoral, capa, élitra, asas, invisibilidade, limite de distância, prévia com item bloqueado, reconexão, mudança de dimensão e recarga F3+T. Confirmar ausência de cobrança ao provar e persistência de compra exclusivamente com ambiente simulado. Para retirar, omitir o registro e a categoria na vitrine. Preservar recibos.
