# BigMonCraft • Efeitos

Estudo isolado de Addons e1c4621. Sem instalação. Não distribuir o JAR de teste como porto.5.
Consulte [a prancha](effects.png) e [o catálogo](effects.json). A prancha é uma projeção ampliada das curvas, com amostras sobrepostas. O jogo usa tamanho e densidade menores.

## Contrato para a vitrine

* Importar os 12 IDs imutáveis do catálogo na categoria effects. Uma seleção por slot independente (effects_aura, effects_trail, effects_arrival, effects_capture). Sem dependência de asa ou voo.
* No Essentials exigir recibo permanente por UUID e ID, como nas asas. O contrato wingsAsync da base 3bafd159 cobre apenas asas. A vitrine precisa consultar a extensão comum de recibos e equipamento, sem atribuir bits na máscara de asas. Preço de categoria em gemas ainda nulo. Recusar compra enquanto desabilitada, preço ausente, não positivo ou autoridade indisponível.
* No servidor registrar uma vez EffectServer.bind(player -> ...). Devolver Map<String,String> de slot para ID equipado validado pelo Essentials. Usar snapshot em memória, sem I/O, consultado a cada cinco ticks e na captura. Atualizar após compra/equipar e restaurar após login, respawn e dimensão. Retornar null até validação, em falha ou durante arenas/batalhas restritas. Retornar mapa vazio se permitido sem itens. Sem bind nada é exibido.
* Login e troca de dimensão já disparam chegada. Chamar EffectServer.arrived(player) na thread do servidor depois de confirmar um teleporte intra-mundo. Não conectar a correções de posição. Janela de restauração de 40 ticks, intervalo de 60 ticks. Captura somente em POKEMON_CAPTURED, intervalo de 30 ticks, sem fila. Em batalha restrita o sinal é descartado.
* Cliente da vitrine usa EffectPreview.state(effect, recibo, idEquipado) para Bloqueado, Desbloqueado e Equipado. EffectPreview.draw(gui, effect, x, y, tick) reserva 96×64, congelar em 9 para movimento reduzido. Usar EffectClient.setEnabled(false) ao aplicar a preferência local, inclusive ao carregar. Também aceita -Dbigminecraftaddons.effects.disabled=true.
* Apenas S2C bigminecraftaddons:effects/self_v1 para o titular com canSend. Sem coordenadas, espécie, dados de terceiros ou canal de compra. O cliente limita a 16 partículas (5 reduzidas, 0 mínimas), 18 ticks de vida, até 10 blocos da câmera. A autorização expira em 25 ticks sem atualização. Sem áudio.

## Reprodução

Na raiz com JDK 21 executar

    mkdir -p build/atlas
    javac -d build/atlas src/main/java/com/pedrodalben/bigminecraftaddons/effects/Effect.java tools/effects/Atlas.java
    java -Djava.awt.headless=true -cp build/atlas Atlas
    ./gradlew --offline --no-daemon --max-workers=1 -Pmod_version=0.8.17+effects.lab build

Na consolidação mesclar as duas entradas do fabric.mod.json preservando as demais. Validar em laboratório privado sequencial com autorização simulada, reconexão, troca de mundo, teleporte confirmado e cancelado, captura e falha, arena, cliente antigo, opt-out, partículas e asas simultâneas. Remover o bind para desligar a emissão.
