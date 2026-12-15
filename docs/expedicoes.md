# Expedições do BigBangDungeon

Instale o Big Minecraft Addons 0.4.2 nos dois lados do BigMonCraft e o BigBangDungeon 1.6.0 no servidor. Remova as versões antigas antes de reiniciar. As dependências normais do Addons, entre elas Cobblemon e owo-lib, continuam necessárias. A instalação independente do Dungeon continua funcionando sem o Addons.

## Chave do Farol

A chave de entrada tem um farol esmaltado e uma haste dourada. O cliente reconhece o código de emissão `bbd_key` que o Dungeon já grava no gancho. A mudança de visual inclui as chaves que o jogador já guardou. O pedestal continua conferindo proprietário, mapa, emissão e componentes da chave no servidor. Um gancho renomeado não serve para entrar.

Desde a versão 1.3.1, o Dungeon também identifica as prévias de chave na Central com `bbd_key_icon`. Essa marca não concede entrada. Ganchos comuns, tíquetes, chaves de raid e chaves virtuais da caixa mantêm o próprio visual. O modelo se aplica a expedições que usam `minecraft:tripwire_hook` como `keyIcon`. Os demais itens configurados conservam seus modelos.

Para personalizar a arte por pacote de recursos, substitua `assets/bigminecraftaddons/textures/item/chave_do_farol.png` (128 × 128, fundo transparente). O modelo fica em `assets/bigminecraftaddons/models/item/chave_do_farol.json`. O Addons acrescenta a condição ao modelo carregado pelo Fabric sem distribuir um arquivo de substituição do gancho vanilla.

## Equipamento e lembranças

O cliente lê `bbd_visual` em `minecraft:custom_data` e escolhe um modelo local. A peça acompanha sua função mesmo que o servidor mude o material ou o espaço do inventário. O Dungeon continua responsável por uso, atributos, consumo e devolução. Somente as pilhas marcadas recebem o visual. Recursos comuns e lembranças físicas antigas conservam a aparência anterior.

| Uso | Nomes dos desenhos |
| --- | --- |
| Barra rápida e mão secundária | `espada`, `curativo`, `bussola`, `pluma`, `diario`, `escudo` |
| Armadura | `elmo`, `peitoral`, `calcas`, `botas` |
| Diário e provisões | `provisoes`, `tonico`, `lente` |
| Saque | `medalha`, `reliquia`, `chave_caixa` |
| Inimigos | `coroa`, `arco`, `arco_1`, `arco_2`, `arco_3` |

Para criar um pacote de recursos, use a raiz `assets/bigminecraftaddons/`. Os ícones de 128 × 128 ficam em `textures/item/expedition/` e os modelos em `models/item/expedition/`. O modelo `escudo_erguido` reutiliza o desenho do escudo. A camada transparente reserva a primeira cor das peças de couro para o tingimento do Minecraft.

As quatro texturas de 256 × 128 em `textures/models/armor/` dividem o traje em camadas. A primeira, `farol_1.png`, veste o boné, a jaqueta, os braços e os tênis. A segunda, `farol_2.png`, cobre as pernas. A terceira, `farol_3.png`, cobre as peças em relevo. A aba do boné e as antenas acompanham a cabeça. As asas e o cinto com cápsulas acompanham o tronco. Os punhos deixam as mãos livres. A coroa do Vigia usa `vigia.png`.

A espada e o escudo usam modelos de cubos do Minecraft. O arquivo `draco.png` contém as cores dos materiais e `pulso.png` anima os dois núcleos em oito quadros. O escudo sobe ao defender e volta à lateral ao soltar. No cliente do treinador, um breve arco de partículas acompanha o início do golpe ou do bloqueio durante a expedição. As mudanças são visuais e preservam os atributos do kit nas quatro dificuldades.

Para reproduzir a arte a partir da raiz do repositório, use os comandos abaixo. O primeiro compila a [matriz de ícones](../tools/art/farol.md), a chave e os quadros do arco. O segundo desenha o traje e seus ícones e chama [dragon_kit.py](../tools/dragon_kit.py) para gerar os modelos, as poses e as texturas dos materiais. Os arquivos gerados ficam versionados e o Gradle os inclui diretamente no JAR.

```sh
java tools/FarolAtlas.java
python3 -B tools/generate_equipment.py
./gradlew build
```

### Capturas do conjunto

Em 15/12/2026, o cliente e o servidor isolados do BigMonCraft usaram o mesmo JAR do Addons no Minecraft 1.21.1. As capturas mostram o kit na primeira sala do Farol após a primeira horda do Fácil.

| Câmera | Em repouso | Em defesa |
| --- | --- | --- |
| Primeira pessoa | [Espada e escudo](visual/farol-clean.png) | [Escudo erguido](visual/farol-up.png) |
| Terceira pessoa | [Traje completo](visual/farol-front.png) | [Postura de bloqueio](visual/farol-block.png) |

Confira também [as asas nas costas](visual/farol-back.png) e [os ícones no inventário](visual/farol-inv.png).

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
