# Expedições do BigBangDungeon

Instale o Big Minecraft Addons 0.3.1 nos dois lados do BigMonCraft e o BigBangDungeon 1.3.1 no servidor. Remova as versões antigas antes de reiniciar. As dependências normais do Addons, entre elas Cobblemon e owo-lib, continuam necessárias. A instalação independente do Dungeon continua funcionando sem o Addons.

## Chave do Farol

A chave de entrada tem um farol esmaltado e uma haste dourada. O cliente reconhece o código de emissão `bbd_key` que o Dungeon já grava no gancho. A mudança de visual inclui as chaves que o jogador já guardou. O pedestal continua conferindo proprietário, mapa, emissão e componentes da chave no servidor. Um gancho renomeado não serve para entrar.

O Dungeon 1.3.1 também identifica as prévias de chave na Central com `bbd_key_icon`. Essa marca não concede entrada. Ganchos comuns, tíquetes, chaves de raid e chaves virtuais da caixa mantêm o próprio visual. O modelo se aplica a expedições que usam `minecraft:tripwire_hook` como `keyIcon`. Os demais itens configurados conservam seus modelos.

Para personalizar a arte por pacote de recursos, substitua `assets/bigminecraftaddons/textures/item/chave_do_farol.png` (32 × 32, fundo transparente). O modelo fica em `assets/bigminecraftaddons/models/item/chave_do_farol.json`. O Addons acrescenta a condição ao modelo carregado pelo Fabric sem distribuir um arquivo de substituição do gancho vanilla.

## Painel

Durante uma partida, a HUD mostra nível e XP de expedição, tempo, horda e onda. A barra verde acompanha o nível permanente e a dourada mostra a horda ou os baús, conforme a fase. No combate de campo, o painel também indica as baixas e a vida do parceiro ativo. O escudo identifica a postura de guarda. O painel se adapta à escala de interface e cede espaço à tela de batalha por turnos.

O módulo `hud` em `config/bigminecraftaddons/modules.json` controla a HUD do servidor e também os objetivos fixados. Se estiver desabilitado ou o cliente não aceitar o canal, o Dungeon preserva as barras do Minecraft. F1 oculta a interface localmente. Os objetivos fixados reaparecem ao deixar a expedição.

## Aparência dos inimigos

As variantes são enviadas quando o servidor começa a mostrar cada inimigo ao jogador. A identificação usa o UUID da entidade. Um afogado comum fora da dungeon continua com o visual normal, mesmo se receber o nome de um inimigo especial.

Para substituir uma textura por pacote de recursos, use o caminho `assets/bigminecraftaddons/textures/entity/expedition/<tipo>/<função>_<n>.png`. Mantenha a malha de afogado de 64 × 64 ou de esqueleto de 64 × 32. Os três números disponíveis são 1, 2 e 3. Exemplo para a segunda máscara do curandeiro afogado, `assets/bigminecraftaddons/textures/entity/expedition/drowned/healer_2.png`.

| Tipo | Pasta |
| --- | --- |
| Afogado | `drowned` |
| Esqueleto | `skeleton` |

| Função | Nome do arquivo sem o sufixo |
| --- | --- |
| Comum | `normal` |
| Sentinela | `sentinel` |
| Curandeiro | `healer` |
| Guardião | `guard` |
| Invocador | `summoner` |
| Elite | `elite` |
| Amaldiçoado | `cursed` |
| Chefe de campo | `vigia` |

O treinador RCT e outros tipos de entidade configurados mantêm a aparência original. As 48 imagens e o atlas da HUD são desenhados por [generate_expedition.py](../tools/generate_expedition.py). Use `python3 tools/generate_expedition.py` para reproduzi-los e `./gradlew build` para validar os arquivos e gerar o JAR.

## Integração

O servidor usa o ponto de entrada Fabric `bigbangdungeon:display_v1` e os canais de saída `bigminecraftaddons:dungeon_status_v1` e `bigminecraftaddons:dungeon_skin_v1`. O cliente recebe os indicadores da sua tentativa e as variantes das entidades que já pode ver. A conexão não envia comandos de progressão, saldo, inventário ou resgate por esses canais. Um estado vazio limpa o painel e a desconexão limpa também as variantes temporárias.
