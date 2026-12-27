# Big Minecraft Addons

> **BigMonCraft 1.0.13 em preparação** • Consulte a [integração Porto](docs/porto-1.0.13.md). Para esse pacote, use as variantes separadas de cliente e servidor. O build genérico não inclui todas as integrações das bases instaladas.

No BigMonCraft, abra **B → VIPs** ou use `/vips` para ver os planos, conferir as prévias, retirar kits e consultar suas compras. A [Central VIP](docs/menus-servicos.md#central-vip) recebe do servidor o conteúdo de cada tela.

A missão que dependia de profissões foi retirada. Para concluir Dois Marcos, visite a Serra e registre 20 capturas. Os contratos das expedições continuam independentes. Atualize o JAR do cliente e do servidor em conjunto e revise missões personalizadas já instaladas.

Mod Java de código aberto com extensões para o Cobblemon no Fabric.

## Coleção de asas

Use `/asas` para pré-visualizar, equipar ou desativar as asas. A Andorinha é gratuita. As 15 aparências permanentes usam a loja de gemas do BigBangEssentials. O voo gratuito requer ativação pelo operador e o avanço Idade do Ferro. Veja [catálogo, integração e homologação](docs/asas.md).

## Radar da Pokédex

O [radar no JourneyMap](docs/radar.md) identifica as espécies já vistas ou obtidas e mostra uma interrogação para as demais. O Addons já inclui as imagens do Maxi. A equipe pode ocultar espécies temporariamente durante caças.

## Expedições do BigBangDungeon

A versão 0.4.0 integra a campanha do primeiro selvagem ao treino no nível 100 com o RCT e o BigBangGyms. O traje de treinador do Farol combina jaqueta laranja e creme, boné com antenas, asas curtas e equipamentos 3D. A Chave do Farol, o kit, as provisões e as lembranças usam ícones de 128 × 128. O Addons também inclui a HUD e 48 texturas de inimigos. Use o mesmo JAR do Addons no cliente e no servidor, junto com o BigBangDungeon 1.6.0 apenas no servidor. Confira [como personalizar o conjunto, a HUD e os inimigos](docs/expedicoes.md).

## Central do Treinador

O **Celular do Treinador** é entregue uma vez por jogador. Se o inventário estiver cheio, a entrega acontece assim que houver espaço. Com o celular na mão, dê um clique direito. A tela do item acende, registra o toque e abre a Central. Operadores podem fornecer outra unidade com `/give <jogador> bigminecraftaddons:celular`.

No mundo, pressione **B** para abrir a Central. A aba **Equipe** mostra os Pokémon que o Cobblemon sincroniza com o cliente, com nome, nível e posição de cada vaga livre. A tela inicial mostra a prévia 3D do seu personagem. Em **Chaves**, selecione o nível da raid para consultar seu saldo e conferir se a chave está na mão principal. Em **Jornada**, acompanhe a campanha de Além das Ruínas. A aba **Rede** abre os serviços disponíveis para seu personagem. Perfis existentes podem manter o atalho anterior. A tecla pode ser alterada em **Opções → Controles → Atalhos**.

### Dungeons, Ginásios e Ranked

Em **B → Guias**, leia sobre a temporada. Em **B → Comandos**, abra os serviços agrupados por atividade, como expedições, ginásios e batalhas ranqueadas. Os mesmos serviços abrem com `/dungeon`, `/ginasio` e `/ranked`. Consulte [instalação, modelos em JSON e integração de outros serviços](docs/menus-servicos.md).

### Criar e editar menus

Ao abrir a Central pela primeira vez, o mod copia o [menu padrão](src/client/resources/assets/bigminecraftaddons/menus/treinador.json) para `config/bigminecraftaddons/menus/treinador.json` na pasta da instância do jogador. Edite o arquivo, salve e reabra com **B**. Para criar outro menu, salve o exemplo abaixo como `equipe.json` na mesma pasta e abra com `/bmamenu equipe`. O comando sugere os nomes dos arquivos disponíveis.

```json
{
  "title": "Meu time",
  "accent": "#83CFB4",
  "tabs": [
    {"id": "time", "label": "Equipe", "widgets": [{"type": "party"}]}
  ]
}
```

A lista `tabs` define a ordem das abas e a primeira delas abre por padrão. Cada aba aceita uma lista de `widgets` e uma lista opcional `sidebar` à direita. Use `icon` com o ID de um item no cabeçalho ou como ícone de uma aba nos atalhos. Textos aceitam uma string ou um objeto com a chave `translate` para usar uma tradução do jogo.

| Bloco | Campos |
| --- | --- |
| `text` | `text` com o conteúdo e `bold` opcional. Use `{player}` para incluir o nome do jogador. |
| `link` | `tab` com o ID de uma aba do menu e `description` opcional. Ao omitir a descrição em um atalho para uma aba com `party`, o atalho mostra as vagas livres. |
| `party` | Exibe a equipe do Cobblemon e as vagas livres. |
| `player_preview` | Exibe o personagem em 3D. |
| `raid_keys` | Mostra as chaves e a quantidade de cada nível. O campo opcional `tiers` escolhe os níveis e a ordem. [Exemplo](docs/chaves-de-raid.md#menu-da-central) |
| `missions` | Mostra missões, bloqueios e resgates do servidor. [Filtros e objetivos](docs/missoes.md) |
| `service` | Mostra um atalho para um comando de jogador autorizado. Use `command`, `label` e `icon` como em Rede. |
| `progress` | `label` com o texto e `value` inteiro de 0 a 100. |

Os menus são lidos da configuração do cliente. Se `treinador.json` tiver um erro, a Central abre com o modelo padrão e o log do Minecraft indica o problema.

O tema padrão é `"christmas"` e também vale para os menus existentes. Para voltar ao visual anterior em um menu, adicione `"theme": "classic"` na raiz do JSON e reabra a tela. O campo `accent` continua definindo a cor de destaque.

## Missões

Use **B** ou **/jornada**. Em **Guia** há 21 lições. Em **Jornada**, **Pokémon** e **Desafios**, acompanhe 76 missões com recompensas. A aba **Diárias** recebe três objetivos por jogador, renovados à meia-noite de São Paulo. Os IDs dos arquivos existentes são preservados. O servidor gera `config/bigminecraftaddons/missions.json`. Aplique mudanças com `/bmamissions reload`.

[Instalação da temporada, treinadores e integrações](docs/jornada.md) · [Formato das missões](docs/missoes.md) · [Arquivos da temporada](season/)

Use a mesma versão nos dois lados para o quadro de missões v2. O guia, os objetivos do Cobblemon e o menu funcionam sem a rede. A campanha completa depende dos treinadores do pacote de dados, do mapa e dos serviços indicados no guia.

## Módulos da Central

O servidor cria `config/bigminecraftaddons/modules.json`. Use `false` para desativar um módulo e reinicie o servidor para aplicar a seleção. A lista aceita `profile`, `achievements`, `weekly_hunts`, `events`, `groups`, `hud`, `community`, `field_items`, `inbox` e `season_pass`. As opções omitidas ficam habilitadas. Cada catálogo mantém seu próprio comando de recarga.

A desativação preserva os dados do jogador. Os itens continuam registrados para compatibilidade com mundos e clientes. Chaves de raid e Mounjaro têm seus fluxos próprios. A permissão de viajar para um evento vinculado a uma meta exige que a meta coletiva esteja habilitada e concluída.

## Perfil e pesquisas do treinador

Use **B → Início** para consultar o perfil, a coleção de títulos e a rotação semanal. Clique em **Fixar** num cartão de missão para acompanhar o progresso no placar lateral. Use `/placar` para ocultá-lo ou exibi-lo. Consulte o [guia do treinador](docs/treinador.md).

## Calendário, avisos e grupos

Consulte os horários de eventos, inscrições e resultados. Os avisos pessoais registram as conclusões e os convites. Jogadores podem anunciar grupos para raids e outras atividades em **B → Comandos → Comunidade**. Veja [calendário e preferências](docs/calendario-e-avisos.md) e [grupos e requisitos](docs/grupos.md).

## Temporadas e itens de campo

Consulte as [metas coletivas e o passe](docs/temporadas.md) para configurar as recompensas da temporada. Os [itens de campo](docs/itens-de-campo.md) incluem instrumentos de busca, efeitos temporários, o Ingresso de Dungeon e o passe para a área especial de pesca.

## Chaves de raid

Com o [Cobblemon Raid Dens 0.14.7](https://modrinth.com/mod/cobblemonraiddens/version/oXoTfJXD) instalado, cada treinador precisa **clicar com o botão direito no cristal com a chave do nível exato na mão principal** e mantê-la equipada até o aceite. Uma chave guardada ou na mão secundária não libera a entrada. Use `/give @s bigminecraftaddons:raid_key_1 1` e troque o nível de 1 a 7. No Porto, há chaves em missões fixas e no cofre da dungeon. O bônus opcional de diárias permite escolher as estrelas em /jornada → Prêmios. As chaves substituem o custo nativo dos cristais, inclusive a Raidita. O servidor consome uma unidade por entrada aceita. Sair, desconectar ou perder não devolve a chave.

[Instalação, comandos e testes das chaves](docs/chaves-de-raid.md)

## Mounjaro

O boticário de campo prepara este aplicador com uma Fruta Oran para expedições longas. Combine a fruta, um lingote de cobre e um frasco de vidro em qualquer ordem na bancada. A receita aparece no livro quando você obtém a Fruta Oran. No criativo, procure em Comidas e Bebidas ou use `/give @s bigminecraftaddons:mounjaro`.

Cada caneta começa com três aplicações e ocupa um espaço próprio no inventário. Segure o botão de usar por 1,6 segundo para aplicar na barriga do personagem. Cada aplicação concluída gasta uma dose e reduz em 70% o gasto de fome durante 30 minutos de jogo, inclusive durante a regeneração natural. A próxima aplicação fica disponível quando o efeito termina.

Cada aplicação tem 15% de chance de causar Náusea I por cinco segundos junto com o efeito de redução de fome.

O reservatório e a descrição do item mostram as doses restantes. A caneta vazia fica no inventário. O comando `/give @s bigminecraftaddons:mounjaro` entrega uma caneta cheia. Para testar uma carga específica, use por exemplo `/give @s bigminecraftaddons:mounjaro[bigminecraftaddons:doses=1]`.

## Compatibilidade

| Componente | Versão de referência |
| --- | --- |
| Minecraft Java Edition | 1.21.1 |
| Java | 21 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.116.19+1.21.1 |
| Cobblemon para Fabric | 1.8.4 ([1.8.4F no Modrinth](https://modrinth.com/mod/cobblemon/version/PdOzYHKU)) |
| oωo (owo-lib) | 0.12.15.4+1.21 ([Versão no Modrinth](https://modrinth.com/mod/owo-lib/version/0.12.15.4%2B1.21)) |

Instale o Fabric Loader para Minecraft 1.21.1. Coloque os JARs do addon, da Fabric API, do Cobblemon para Fabric e da owo-lib na pasta `mods/` do cliente e do servidor. O Cobblemon já inclui o Fabric Language Kotlin. [Instalador Fabric](https://fabricmc.net/use/installer/) · [Fabric API para 1.21.1](https://modrinth.com/mod/fabric-api/versions?g=1.21.1)

Para instalar as integrações de raids, ginásios, expedições, PokéMarket e treinadores da Jornada, consulte as [versões e instruções de homologação](docs/jornada.md#mods-para-homologação).

## Desenvolvimento

Instale o JDK 21 e abra o repositório como um projeto Gradle no IDE. O Gradle Wrapper usa Gradle 9.8.1 com Fabric Loom 1.17.21. O plugin Kotlin do Gradle habilita o remapeamento dos metadados do Cobblemon. O código do addon é escrito em Java.

```sh
./gradlew build       # Compila e empacota o addon
./gradlew runClient   # Abre o cliente de desenvolvimento
./gradlew runServer   # Inicia o servidor dedicado de desenvolvimento
./gradlew journeyPack # Gera o ZIP da temporada em build/distributions
```

No Windows, use `.\gradlew.bat` para executar os comandos. O build gera o JAR instalável em `build/libs/`. O GitHub Actions executa o build e disponibiliza o JAR como artefato das execuções bem-sucedidas. [Histórico de builds](https://github.com/BigBangcraft-server/BigMinecraftAddons/actions/workflows/build.yml)

O Loom resolve as dependências do addon para a instância local em `run/`. Na primeira execução do servidor, revise a EULA do Minecraft indicada em `run/eula.txt` antes de aceitá-la e executar o comando novamente.

## Contribuições

Abra uma issue para discutir uma extensão ou relatar um problema. Para correções e melhorias, envie um pull request com os passos usados para validar a mudança. [Issues](https://github.com/BigBangcraft-server/BigMinecraftAddons/issues) · [Convenções do projeto](AGENTS.md)

O código do Big Minecraft Addons é distribuído sob a [licença MIT](LICENSE).

## Conteúdo visual opcional em laboratório

O [piloto da asa Monarca Solar](docs/wing-content-v1.md) vem desligado. Quando habilitado nas duas pontas em laboratório, o Addons recebe pelo próprio jogo uma textura e uma opção de espessura assinadas. Salva uma cópia validada em `bigminecraftaddons-content-v1` no diretório do jogo. O cliente pode pedir o conteúdo pelo hash. Sem adesão ou em caso de falha, usa a arte incluída no mod. Nenhum site é acessado por esse recurso. Não altera o perfil, instala programas ou atualiza o código do mod.
