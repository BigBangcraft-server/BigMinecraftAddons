# Páginas do celular

O servidor pode abrir páginas do celular e enviar valores e botões para o cliente. O cliente devolve o identificador do botão, e a ação é executada pelo servidor.

## Configuração

Na primeira inicialização, o Addons cria `config/bigminecraftaddons/phone.json` no servidor. O comando `/bmphone` abre a página inicial e `/bmphone reload` carrega alterações para operadores. Se o arquivo estiver inválido, a última configuração válida continua em uso. `/bmphone open <namespace:página>` permite que operadores testem uma página.

Além do arquivo principal, o administrador pode criar arquivos em `config/bigminecraftaddons/phone/pages/`, inclusive em até três níveis de subpastas, como `phone/pages/loja/catalogo.json`. Cada arquivo usa `{"schema":1,"pages":[...]}`; as páginas podem apontar para páginas de qualquer arquivo do conjunto. O tema global fica no `phone.json`; cada página adicional pode ter seu próprio `theme`. O reload valida todos os arquivos antes de aplicar qualquer alteração: uma página duplicada, destino inexistente ou JSON inválido mantém a configuração anterior inteira. O conjunto aceita até 64 páginas e 64 arquivos adicionais; cada arquivo tem limite de 256 KB e o conjunto, de 1 MB.

```json
{
  "schema": 1,
  "pages": [{
    "id": "bigminecraftaddons:home",
    "title": "Central do treinador",
    "orientation": "portrait",
    "elements": [
      {"id":"name", "kind":"value", "label":"Treinador", "binding":"bigminecraftaddons:player"},
      {"id":"bank", "kind":"button", "label":"Banco", "icon":"minecraft:gold_ingot", "command":"banco"},
      {"id":"extra", "kind":"button", "label":"Ver mais", "page":"meumod:outra_pagina"}
    ]
  }, {
    "id": "meumod:outra_pagina",
    "title": "Outra página",
    "orientation": "landscape",
    "elements": [{"id":"back", "kind":"button", "label":"Início", "page":"bigminecraftaddons:home"}]
  }]
}
```

Os tipos disponíveis são `text`, `value`, `button`, `input`, `progress`, `pokemon` e `grid_cell`. Um botão possui exatamente uma ação, que pode ser `command`, `page` ou `action`; um retrato de Pokémon também pode receber uma dessas ações. Comandos usam a origem e as permissões do jogador. A configuração não executa comandos como console. Fontes de dados usam `binding`, com identificadores registrados por mods do servidor. `progress` recebe uma fração entre 0 e 1. Para Pokémon, `value` aceita um identificador como `cobblemon:eevee` seguido, quando necessário, de `|` e aspectos separados por vírgula, como `shiny`.

Qualquer componente pode declarar `"visibleWhen": "meumod:condicao"`. O servidor reavalia a condição ao atualizar a página e antes de aceitar uma ação; componentes ocultos não são enviados ao cliente. Uma condição ausente ou com erro oculta o componente. A condição pronta `bigminecraftaddons:operator` identifica jogadores com nível de operador 2 ou superior. Quando um comando era indisponível ao abrir a página e passa a ser permitido depois, reabra a página para incluir sua ação.

Para restringir a página inteira, declare `"accessWhen": "meumod:condicao"` na página. A condição é conferida também em aberturas diretas pela API e enquanto a página está aberta; se deixar de valer, a sessão é encerrada. Links para uma página inacessível ficam ocultos. `visibleWhen` por si só restringe o componente, não outras formas de acessar sua página de destino. Os serviços continuam responsáveis por conferir a autorização de cada operação.

Um operador pode executar `/bmphone validate` para verificar os arquivos sem alterar a configuração ativa. Campos desconhecidos ou com tipo incorreto são erros, inclusive quando a grafia de `visibleWhen` ou `accessWhen` está errada. Além dos erros de estrutura e referência entre páginas, o comando informa provedores, ações, condições e comandos que não estão disponíveis no servidor. Uma referência não registrada aparece como aviso; `/bmphone reload` aplica o conjunto somente quando a validação estrutural termina com sucesso. `/bmphone open <id>` permite ao operador pré-visualizar uma página cujo acesso ele possua.

O retrato usa o modelo e as animações fornecidos pelo Cobblemon já instalado, sem baixar um pacote adicional de Pokémon. A fonte `bigminecraftaddons:favorite` usa o favorito escolhido no perfil; quando não há favorito ou o modelo não está disponível, aparece uma Pokébola animada. `bigminecraftaddons:first_party` usa o primeiro Pokémon da equipe. Uma espécie fixa pode ser definida com `value`; um mod pode registrar outra fonte para o destaque de um evento. A ação `bigminecraftaddons:choose_favorite` abre a escolha do favorito e retorna ao início. Clientes anteriores continuam podendo usar o botão de favorito separado.

Cada jogador pode usar `/bmphone-movimento reduzido` ou `/bmphone-movimento normal` no cliente. A preferência é salva em `config/bigminecraftaddons/phone-client.json` e reduz o movimento de abertura, rotação, Pokébola e retrato. Ela não altera o conteúdo configurado pelo servidor.

Como referência para uma futura opção de sprites 2D, o [PokeAPI Sprites](https://github.com/PokeAPI/sprites) cataloga animações do Pokémon Showdown. O [repositório do Smogon](https://github.com/smogon/sprites) diferencia a licença do código da situação das imagens e pede contato antes de usar os sprites criados pela comunidade. Nenhum desses arquivos foi incluído no Addons; a apresentação atual usa os recursos do Cobblemon disponíveis no cliente.

```json
{"id":"favorite", "kind":"pokemon", "label":"Pokémon favorito",
 "binding":"bigminecraftaddons:favorite", "action":"bigminecraftaddons:choose_favorite"}
```

As fontes `bigminecraftaddons:objective` e `bigminecraftaddons:unread` enviam a próxima missão disponível com progresso e a quantidade de avisos não lidos. `bigminecraftaddons:objective_progress` fornece a fração da missão atual para um componente `progress`. O modelo padrão inclui esses widgets. O arquivo `phone.json` já existente não é sobrescrito: copie para ele os componentes desejados do modelo padrão e use `/bmphone reload` para aplicá-los.

### Tela inicial com widgets

O modelo [default.json](../src/main/resources/assets/bigminecraftaddons/phone/default.json) inclui Perfil, Guias e Grupos. O dashboard mostra o contador de avisos no botão `notices` quando há um valor `unread` no formato padrão. O fundo do retrato pode ser substituído no pacote de recursos em `assets/bigminecraftaddons/textures/gui/trainer_valley.png` (416 × 160). A captura em [celular-inicio.png](celular-inicio.png) usa a primeira criatura da equipe no mundo de teste. A configuração distribuída usa o favorito.

Uma página pode declarar `"layout": "dashboard"` para usar a apresentação de celular com retrato, cartões de saldo e atalhos. O servidor continua escolhendo os componentes e sua ordem. No dashboard, um `value` seguido de `pokemon` forma o cartão de destaque; dois valores curtos consecutivos aparecem lado a lado; um `value` seguido de `progress` forma um cartão de progresso; e botões consecutivos aparecem em grupos de até quatro atalhos. Os demais componentes continuam disponíveis, e páginas maiores usam os botões de navegação. O layout padrão é `"list"`, usado quando o campo é omitido.

A temporada Além das Ruínas tem uma configuração em [phone.json](../season/porto/phone.json) com Loja, PokéMarket e páginas de apresentação dos serviços. Cada página mantém o botão para abrir o serviço; onde há destino cadastrado, o botão de viagem usa o comando de warp do próprio jogador e respeita as permissões e regras existentes. Em clientes atualizados, dois botões finais consecutivos com os IDs `travel` e `open` ficam lado a lado na parte inferior. Clientes anteriores continuam mostrando os dois na lista.

O detalhe iluminado no centro da borda inferior abre o início do celular, tanto nas páginas em pé quanto nos painéis deitados. No painel deitado, o botão `+` de um cartão abre suas informações completas; o restante do cartão continua executando sua ação original. O início fecha o menu de serviço antes de solicitar a página inicial ao servidor.

```json
"layout": "dashboard",
"elements": [
  {"id":"trainer", "kind":"value", "label":"Treinador", "binding":"bigminecraftaddons:player"},
  {"id":"favorite", "kind":"pokemon", "label":"Pokémon favorito", "binding":"bigminecraftaddons:favorite", "action":"bigminecraftaddons:choose_favorite"},
  {"id":"money", "kind":"value", "label":"Coins", "binding":"bigbangessentials:money", "icon":"minecraft:gold_ingot"},
  {"id":"gems", "kind":"value", "label":"Gems", "binding":"bigbangessentials:gems", "icon":"minecraft:diamond"},
  {"id":"objective", "kind":"value", "label":"Missão atual", "binding":"bigminecraftaddons:objective"},
  {"id":"progress", "kind":"progress", "label":"Progresso", "binding":"bigminecraftaddons:objective_progress"}
]
```

Para uma cartela, informe `gridColumns` de 1 a 5 na página e coloque os componentes `grid_cell` consecutivos na ordem de leitura. Cada célula mostra `icon` e `value`; o rótulo completo aparece ao passar o cursor. `PhoneMenus.openGridSimple` oferece a mesma apresentação pela ponte opcional para Java e aceita até 25 células. A disponibilidade do recurso é negociada com o cliente: se ele não oferecer suporte, a chamada retorna `false` para o mod abrir sua interface original.

O BigBangEssentials fornece `bigbangessentials:money` e `bigbangessentials:gems` quando a integração está instalada. As consultas são feitas em segundo plano. Gems mostra o saldo disponível depois das reservas. Falhas aparecem como `Indisponível`.

O objeto `theme` na raiz do arquivo define o visual padrão das páginas JSON e das páginas abertas pelas pontes `openSimple`, `openCards`, `openFormSimple` e `openGridSimple`. Cada página JSON também pode declarar seu próprio `theme`; quando o fizer, ele substitui o tema global para essa página. As cores `shell`, `screen`, `header`, `accent`, `card`, `text` e `muted` usam `#RRGGBB`; campos omitidos dentro de um tema usam o vermelho padrão. O campo opcional `wallpaper` aponta para uma textura de 256 × 256 pixels do mod ou de um pacote de recursos, por exemplo:

```json
"theme": {
  "shell": "#C92F2F",
  "header": "#122E47",
  "accent": "#2DDDF4",
  "wallpaper": "meuservidor:textures/gui/celular/fundo.png"
}
```

O papel de parede é esticado na área de conteúdo e fica atrás dos cartões. Se a textura não estiver disponível, a cor `screen` continua visível. Escolha cores de texto e cartões com contraste suficiente. A entrega e a ativação do pacote de recursos continuam sob responsabilidade do servidor. Páginas de pontes Java já abertas recebem o novo tema quando forem abertas novamente após o reload. Para uma página Java personalizada, `PhoneConfig.theme()` fornece o tema configurado pelo servidor.

`icon` aceita o identificador de um item registrado ou o caminho de uma textura PNG de 16 × 16 distribuída por um pacote de recursos, por exemplo `meuservidor:textures/gui/banco.png`. Se o recurso não existir no cliente, o celular usa um ícone de papel.

## Uso por um mod

```java
PhoneConfig.registerValue("meumod:pontos", player -> cache.getPoints(player.getUUID()));
PhoneConfig.registerAction("meumod:resgatar", player -> rewards.claimIfAllowed(player));
PhoneConfig.registerFormAction("meumod:cotacao", (player, fields) -> bank.quote(player, fields.get("valor")));
PhoneConfig.registerCondition("meumod:tem_premio", player -> rewards.hasCachedReward(player.getUUID()));
PhoneConfig.open(player, "meumod:outra_pagina");
```

Os registros exigem identificadores completos como `meumod:pontos`, callbacks não nulos e nomes sem duplicatas na mesma categoria. Os provedores de valores são chamados na thread do servidor. Consultas demoradas devem preencher um cache em segundo plano. Os callbacks devem validar as permissões, o formato dos campos e as condições da operação novamente, mesmo quando o botão estiver visível. A plataforma aceita campos de até 64 caracteres somente para entradas declaradas na página atual. A plataforma invalida páginas ao fechar, desconectar, morrer ou recarregar a configuração.

O cliente aguarda a resposta a um clique antes de enviar outro, e o servidor consome a revisão da página ao iniciar uma ação. Assim, dois pacotes da mesma revisão não executam a ação duas vezes, mesmo com sequências diferentes. Compras e resgates ainda precisam de identificadores persistentes e validações próprias no serviço, inclusive após reconexão ou erro.

Clientes compatíveis negociam a abertura `open_v2`: uma resposta de navegação só substitui a página que a originou, e uma solicitação do início só substitui seu próprio carregamento. A transição para a Central anterior também verifica sua origem. Uma resposta atrasada é descartada se o jogador já abriu outra tela. Clientes anteriores continuam usando o protocolo anterior.

Pedidos de abertura e ações compartilham um limite de 12 por segundo por conexão. Ao excedê-lo, a página ativa é encerrada ou a abertura é recusada; uma nova página não reinicia o limite.

Para um resultado assíncrono iniciado por uma ação, capture `PhoneMenus.currentOperationId(player)` durante o callback e, de volta à thread do servidor, use `isCurrentOperation(player, id)` antes de apresentar o resultado. Outra ação ou página invalida o identificador; uma simples atualização de dados não. `currentSessionId` e `isCurrentSession` continuam úteis quando basta verificar a página, independentemente das ações posteriores.

Uma página também pode ser construída diretamente por Java com `PhonePage`, `PhonePage.Element` e `PhoneMenus.open`. Para dados que mudam, `PhoneMenus.openDynamic` aceita um `Supplier<PhonePage>` não bloqueante. O servidor atualiza a tela quando o conteúdo muda. A API `PhoneMenus.openSimple` usa tipos comuns de Java e pode ser chamada por reflexão quando a dependência do Addons é opcional.

```java
var page = new PhonePage("Pontos", PhonePage.Orientation.PORTRAIT, List.of(
    PhonePage.Element.value("saldo", "Pontos", "120", "minecraft:emerald"),
    PhonePage.Element.button("resgatar", "Resgatar prêmio", "minecraft:chest")
), PhoneConfig.theme());
PhoneMenus.open(player, page, Map.of("resgatar", () -> rewards.claimIfAllowed(player)),
        () -> rewards.isAvailableFor(player));
```

O identificador `resgatar` faz a ligação com o callback mantido pelo servidor. Um retorno `false` de `open` indica que o jogador não pode receber a página; o mod pode abrir sua interface original.

Para integrar uma lista de cartões mantendo a dependência opcional, `PhoneMenus.openCards` recebe uma lista de mapas com `id`, `label`, `description` e `icon`, além de um mapa de callbacks indexados pelo mesmo `id` e uma verificação de disponibilidade. Cartões sem callback são informativos. A chamada retorna `false` quando o cliente não oferece o protocolo ou quando a página excede os limites; nesse caso o mod deve abrir sua interface original. Os identificadores de ação devem ser únicos mesmo quando dois cartões tiverem o mesmo nome.

`PhoneMenus.openFormSimple` oferece uma ponte semelhante para formulários: recebe valores informativos, campos em um mapa `id → rótulo` e callbacks que recebem um mapa `id → texto digitado`. Como em `openForm`, o servidor precisa validar os campos antes de realizar a operação. A opção **Digitar valor** do banco usa esse formulário quando disponível e conserva a sugestão de comando na interface anterior.

O build gera um JAR `*-phone-api.jar` para uso como dependência `compileOnly`. A implementação é fornecida pelo JAR principal do Addons. Quando o Addons for opcional, isole as referências à API em classes de integração carregadas apenas se ele estiver instalado. O JAR da API não deve ser instalado na pasta `mods`.

Uma sessão aceita apenas botões presentes na página atual, confere a revisão e descarta a repetição do mesmo número de sequência. Cada serviço ainda deve tratar idempotência de compras e resgates no próprio armazenamento.

Para uma resposta assíncrona, guarde `PhoneMenus.currentSessionId(player)` e confira `PhoneMenus.isCurrentSession(player, id)` antes de abrir o resultado. Isso evita substituir uma página que o jogador abriu enquanto aguardava. O banco usa essa conferência para mostrar o recibo de uma cotação confirmada no celular; se o jogador já navegou para outro lugar, recebe o resultado pelo chat e pode consultar o histórico.

Para abrir um inventário nativo a partir de um botão e voltar ao celular quando ele for fechado, use `PhoneMenus.openNativeWithReturn(player, abrirInventario, reabrirPagina, aindaPermitido)`. Os callbacks executam na thread do servidor. Um retorno `false` indica que a sessão do celular já não é válida e que o inventário não foi aberto. O retorno automático é cancelado se a permissão ou a página de origem deixar de ser válida, o jogador morrer ou desconectar, outro menu substituir o inventário, outra página do celular for aberta, o mod chamar `PhoneMenus.dismiss(player)` ou passarem cinco minutos. A operação e as permissões continuam sob responsabilidade do mod integrador.

## Limites atuais

A tecla B, o item e o comando `/bmphone` solicitam a página do servidor quando ambos os lados oferecem o novo protocolo. O atalho **Central** abre a interface anterior durante a migração. Em servidores antigos, B e o item continuam abrindo essa Central. Telas que precisam de sincronização de inventário ou dados privados usam a mesma carcaça com o protocolo de serviço apropriado.

O Bingo passou de BigBangCobbleEvents para BigBangEventos. Quando ambos os lados aceitam a grade, a cartela é enviada na ordem das missões; a entrada e a saída continuam sendo executadas pela arena do Bingo. Com clientes ou servidores sem esse recurso, o módulo usa seu menu anterior.

## Estrutura do código e fluxo

| Componente | Responsabilidade |
| --- | --- |
| `src/main/java/.../phone/PhoneConfig.java` | Carrega páginas JSON e resolve valores, condições e ações registradas por outros mods. |
| `PhonePage.java` | Contrato de dados enviado ao cliente. Contém tema, orientação, layout e elementos. |
| `PhoneMenus.java` e `PhoneSession.java` | Abrem a sessão por jogador, mantêm os callbacks no servidor e conferem a revisão de cada ação. |
| `src/client/java/.../client/screen/PhoneClient.java` e `PhoneScreen.java` | Recebem a página, renderizam os componentes e enviam interações. |
| `PhoneMotion.java`, `TrainerCase.java` e `PhonePokemonPortrait.java` | Animações e aparência do aparelho. O retrato usa o modelo disponível no Cobblemon. |
| `ServerPage` e `ServiceScreen` | Painéis sincronizados para serviços com protocolo de inventário e fluxos privados. |
| `PackHandshake` e `PackHandshakeClient` | Conferem o manifesto do perfil e as versões dos mods obrigatórios na entrada. |

1. O mod registra provedores e ações com identificadores próprios, como `meumod:saldo` e `meumod:resgatar`.
2. A configuração ou o mod abre a página para um jogador. O servidor calcula os valores e verifica a disponibilidade.
3. O cliente renderiza a página e devolve o identificador do elemento acionado. O servidor busca o callback associado à revisão atual e executa as regras do serviço.
4. O callback pode atualizar a página, navegar, fechar ou abrir um inventário nativo com retorno.

| Objetivo do integrador | API |
| --- | --- |
| Expor saldo, progresso ou outro valor ao JSON | `PhoneConfig.registerValue` |
| Registrar evento, formulário ou condição no JSON | `registerAction`, `registerFormAction`, `registerCondition` |
| Construir a página e decidir como atualizá-la | `PhoneMenus.open`, `openDynamic`, `openForm` |
| Integrar opcionalmente com tipos Java comuns | `openSimple`, `openCards`, `openFormSimple`, `openGridSimple` |
| Abrir um inventário a partir do celular | `openNativeWithReturn` |

Registre as integrações na inicialização do mod. Abra e atualize páginas na thread do servidor. Passe dados dinâmicos já disponíveis em memória ao fornecedor de `openDynamic`. Para bancos de dados ou serviços externos, faça a consulta fora da thread, volte com `server.execute` e valide o identificador da operação. Para testar, compare um cliente com Addons e outro com a interface original, confirme o resultado no serviço de origem e teste mudança de permissão com a página aberta.
