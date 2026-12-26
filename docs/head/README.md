# BigMonCraft · Cabeça

![Prancha da coleção](collection.png)

Prancha ortográfica gerada a partir da geometria, com uma cabeça fictícia. A iluminação do Minecraft e a skin podem alterar o resultado. Consulte o [provador privado](../vitrine-contrato.md), desligado por padrão. Não distribuir o JAR local de teste com a versão da base.

## Integração no cliente da vitrine

Usar `com.pedrodalben.bigminecraftaddons.client.head.HeadCosmetics`. Durante a inicialização do cliente, registrar uma vez antes da primeira recarga de recursos. Exemplo de adaptação com funções ilustrativas da vitrine.

```java
HeadCosmetics.register(
    player -> wardrobe.displayId(player.getUUID(), "head"),
    settings::showHeadCosmetics,
    settings::cosmeticRangeBlocks
);
```

- A função retorna o ID completo ou `null` para ausência, cliente incompatível ou sincronização pendente. Ler o snapshot autorizado atual, sem gravar nada no jogador. A vitrine limpa a seleção no desligamento e solicita o snapshot no ingresso, troca de dimensão, respawn e rastreamento de outros jogadores. A camada não mantém cache de jogadores.
- Ler `HeadCosmetics.items()` após a recarga. O catálogo visual está em `assets/bigminecraftaddons/head/catalog.json`. Usar a interseção com a lista autorizada do servidor por ID estável, sem índices de rede. Uma edição local de recursos nunca concede propriedade.
- Na tela compartilhada, usar o ícone 64×64, a prévia 112×112 ou um manequim exclusivo da vitrine que implemente `HeadCosmetics.Preview` e devolva o ID em `headId()`. Usar slot HEAD vazio no manequim. Não trocar o equipamento do jogador. A prévia independe da distância e da seleção no mundo.
- Mostrar **Equipado** se há direito confirmado e seleção ativa, **Desbloqueado** se há direito sem seleção, **Bloqueado** sem direito. Durante sincronização desabilitar ações. Permitir experimentar localmente sem modificar o snapshot. Compra e equipar passam pela autoridade e recibos permanentes do Essentials. Usar o preço configurado em gemas da categoria apenas quando positivo e habilitado explicitamente. Preço ausente ou zero bloqueia compra. Não há item inicial gratuito.
- Não alterar o pacote WingFrame, máscara das asas ou capacidade de voo. Exigir negociação da extensão pela vitrine antes de enviar novos dados. Não há pacote novo neste módulo.
- Cabeça ocupada por qualquer item, jogador invisível, espectador ou câmera local em primeira pessoa suspendem o desenho. Peitoral e elytra permanecem visíveis. Alcance não positivo desliga a camada no mundo. Uma textura de paleta 8×1 por modelo, até 24 caixas nesta coleção, sem animação nem partículas. Cada linha do JSON de geometria representa caixas no formato `[centroX, alturaDaBase, centroFrontal, largura, altura, profundidade, índiceDeCor]` em pixels de skin a partir do pescoço.

## Validação

Na raiz, `python3 tools/head/collection.py` regenera os recursos e a prancha com Pillow, NumPy e DejaVu Sans Bold. `python3 tools/head/verify.py` verifica a árvore. Executar `./gradlew build --offline --max-workers=1` e repetir o verificador com o caminho do JAR remapeado como argumento.

Após a integração, reservar uma sessão privada sem outro pack ativo. Conferir os 12 IDs em skins slim e clássica, cabelo externo, giro, agachamento, elytra e asas. Ensaio de alternância de capacete, invisibilidade, espectador, câmera local e remota, limite de distância, F3+T, manequim e prévia bloqueada. Verificar reconexão, troca de dimensão, cliente sem extensão, ausência de preço, recibos e os três estados em dados de laboratório. Não usar conta pessoal. Para desativar, remover o registro no inicializador da vitrine e ocultar a categoria sem excluir direitos.
