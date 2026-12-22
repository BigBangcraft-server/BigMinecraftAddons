# Missões

Na versão 0.4.2, a missão fixa `farol_raid_vitoria` concede duas Ultra Balls pela primeira vitória em raid paga. O evento `raid_win` exige a confirmação de vitória pelo Raid Dens para o chefe da tentativa paga. Cada participante tem seu próprio recibo. A entrada conta apenas para `raid_enter`. O comando de marcos não concede esta vitória. Em instalações existentes, inclua a nova definição de `mission_defaults.json` em `fixed` no arquivo `missions.json` e use `/bmamissions reload`.

Abra **/jornada**. Para diárias e fixas, escolha **Prêmios → Resgatar**. Retire as diárias antes da renovação. Se uma entrega automática ficou guardada, use **Retirar** em **Prêmios**. Há abas próprias para a campanha, o guia de serviços, pesquisas de Pokémon, desafios e as três diárias. O contador usa o relógio do servidor. Passe o cursor sobre ele para ver a data, a hora e o deslocamento do fuso. Consulte [a instalação da temporada](jornada.md) para configurar as provas, os NPCs e os ranks.

## Temporada do Porto

O catálogo da temporada tem 174 missões fixas e 18 modelos de diárias. O servidor valida a proximidade e a interação com o guia. As seis visitas existentes conservam seus identificadores e a regra de XP. As 20 novas descobertas concedem itens e zero XP de passe. As vitórias da Liga ficam registradas durante a tentativa. A liberação usa o mesmo recibo da vitória, inclusive após uma reconexão. A falta de espaço mantém o direito em **/jornada → Prêmios**. A reconciliação de uma vitória antiga recupera o direito de retirada sem gerar novo XP.

## Configurar no servidor

Instale o Big Minecraft Addons no servidor e nos clientes com as dependências da [seção de compatibilidade](../README.md#compatibilidade). Na primeira execução, o servidor gera `config/bigminecraftaddons/missions.json` a partir do [modelo distribuído no JAR](../src/main/resources/data/bigminecraftaddons/mission_defaults.json).

Edite o arquivo na instância do **servidor** e execute `/bmamissions reload` como operador, ou `bmamissions reload` pelo console. O horário padrão é meia-noite em `America/Sao_Paulo`.

Este é um exemplo completo que pode substituir o conteúdo do arquivo:

```json
{
  "timezone": "America/Sao_Paulo",
  "reset_time": "04:00",
  "fixed": [
    {
      "id": "primeira_captura",
      "title": "Faça sua primeira captura",
      "objective": {"type": "capture", "count": 1},
      "reward": {"item": "cobblemon:poke_ball", "count": 5}
    }
  ],
  "daily": [
    {
      "id": "agua_do_dia",
      "title": "Capture 2 Pokémon de Água",
      "objective": {"type": "capture", "count": 2, "pokemon_type": "water"},
      "reward": {"item": "cobblemon:great_ball", "count": 3}
    },
    {
      "id": "duas_vitorias",
      "title": "Vença 2 batalhas selvagens",
      "objective": {"type": "battle_win", "count": 2, "opponent": "wild"},
      "reward": {"item": "cobblemon:oran_berry", "count": 4}
    },
    {
      "id": "captura_do_dia",
      "title": "Capture 3 Pokémon",
      "objective": {"type": "capture", "count": 3},
      "reward": {"item": "cobblemon:poke_ball", "count": 8}
    }
  ]
}
```

### Campos do arquivo

| Campo | O que define |
| --- | --- |
| `timezone` | Identificador de fuso, como `America/Sao_Paulo`, ou `UTC`. O calendário usa a data local desse fuso. |
| `reset_time` | Hora local da renovação, em `HH:mm` ou `HH:mm:ss`. |
| `fixed` | Lista de até 192 missões fixas. Pode ser omitida ou ficar vazia. |
| `daily` | Lista com 3 a 256 modelos. Inclua pelo menos um de captura e um de vitória. Adicione mais modelos para variar a seleção do dia. |
| `id` | Identificador único entre as duas listas. Use até 48 caracteres com letras minúsculas, números, hífen ou sublinhado. |
| `title` | Nome visível da missão, em uma linha de até 120 caracteres. O texto vem do arquivo do servidor. |
| `group` | Para fixas, use `intro`, `league`, `pokemon`, `extras`, `guide` ou `fixed` (padrão). |
| `hint` | Instrução de até 240 caracteres. |
| `requires` | Lista de até 16 IDs fixos distintos definidos antes deste. O objetivo libera quando os anteriores terminam, mesmo com prêmio pendente. Leituras não podem liberar outros objetivos. |
| `minimum` | Se positivo, determina quantos dos pré-requisitos são necessários. Por padrão exige todos. |
| `objective.type` | Eventos repetíveis aceitam `capture`, `battle_win`, `level_up`, `evolve`, `trade`, `hatch`, `fish`, `mega`, `raid_enter` e `raid_win`. Só para fixas de contagem 1, use `open_diary`, `party`, `read`, `milestone` e `signal`. |
| `objective.count` | Quantidade necessária, de 1 a 100000. |
| `objective.species` | Filtro opcional de captura. Use o ID de uma espécie, como `cobblemon:eevee`. |
| `objective.pokemon_type` | Filtro opcional de captura pelo tipo do Pokémon capturado, como `water` ou `electric`. Se houver espécie e tipo, ambos precisam corresponder. |
| `objective.opponent` | Filtro opcional de vitória. Aceita `any` (padrão), `wild`, `npc` ou `player`. |
| `reward` | Um item registrado em `item` e uma quantidade de 1 a 64 em `count`. Só `read` exige `count` zero e uma dica. Essa entrada usa o item como ícone e nunca entrega um prêmio. |

As capturas contam quando o Cobblemon confirma a captura. Pokémon recebidos por troca ou comando ficam fora desse objetivo. As vitórias contam para cada jogador vencedor informado pelo Cobblemon. Uma batalha encerrada por captura avança as missões de captura.

### Rotação, progresso e resgate

- A rotação atribui três missões distintas por jogador e ciclo. Ela inclui uma captura, uma vitória e uma terceira categoria diferente quando houver. Se só houver capturas e vitórias, escolhe outro ID da lista. O jogo grava as definições atribuídas junto ao progresso, então reconectar, morrer ou reiniciar o servidor preserva o quadro.
- Uma diária pode ser concluída e resgatada até o reset do próprio ciclo. Na virada, o quadro é renovado. O servidor aplica isso ao observar o quadro ou processar uma ação do jogador, inclusive após tempo offline.
- As missões fixas mantêm progresso e resgate pelo `id`. Use outro ID ao criar uma missão com um objetivo diferente. Remover uma fixa do JSON a oculta, e reutilizar seu ID recupera o estado anterior.
- Alterações na lista fixa entram no recarregamento. Alterações nos modelos diários valem para os quadros atribuídos a partir daquele ponto. Um quadro já atribuído mantém seus objetivos e recompensas até a renovação.
- O botão **Resgatar** fica disponível quando o objetivo é concluído. O servidor confirma o jogador, a missão, o ciclo e o espaço no inventário. Se a recompensa inteira não couber, libere espaço e tente novamente. Cada fixa permite um resgate por jogador e cada diária permite um por ciclo.
- O progresso e os itens ficam na persistência normal do jogador no mundo. As cópias de segurança do mundo devem incluir `playerdata`. Guarde também o arquivo de configuração para restaurar a lista de missões.

## Usar os blocos em outros menus

O [menu padrão](../src/client/resources/assets/bigminecraftaddons/menus/treinador.json) separa cada categoria em uma aba. Para incluir a aba em um layout personalizado, acrescente este objeto à lista `tabs` do JSON **no cliente**:

```json
{
  "id": "missoes",
  "label": {"translate": "screen.bigminecraftaddons.missions.title"},
  "icon": "minecraft:written_book",
  "widgets": [{"type": "missions"}]
}
```

O bloco `missions` aceita `"filter": "all"` (padrão), `"filter": "daily"` `"filter": "fixed"`, `next`, `journey`, `guide`, `pokemon` ou `extras` como valores de `filter`. Isso permite criar abas separadas para cada grupo. Use **B** para abrir a Central ou `/bmamenu nome` para abrir outro menu que contenha o bloco. Salve e reabra o menu para aplicar alterações visuais.

## Diagnóstico

| Sintoma | O que conferir |
| --- | --- |
| `/bmamissions reload` informa erro | O retorno indica a entrada inválida. Corrija o JSON e recarregue. O servidor conserva a última configuração válida. |
| O servidor abriu com o modelo padrão | Confira no log o motivo da falha ao carregar `missions.json` e recarregue após corrigir. |
| A Central mostra missões indisponíveis | Confira se o servidor está com o JAR que inclui o módulo e se o log registrou o carregamento das missões. |
| Uma captura ou vitória não contou | Confira os filtros do objetivo, se a ação ocorreu no ciclo ativo e se o Cobblemon concluiu a captura ou a batalha. |
| O botão informa inventário cheio | Libere os espaços necessários no inventário principal. O estado da missão continua disponível para resgate. |

## Implementação e referências

O servidor indexa as missões fixas por tipo de evento e confere três modelos ativos por jogador. Capturas e vitórias avançam o progresso diretamente pelos eventos do Cobblemon. Alterações ficam na memória do servidor até o save normal do jogador. A Central se inscreve ao abrir o bloco e recebe um quadro após alterações, agrupadas por tick. O cronômetro é calculado no cliente a partir do prazo enviado pelo servidor e pede um quadro atualizado na virada.

- A implementação de resgate e a separação entre progresso e recompensa no FTB Quests serviram de referência para validar o pedido no servidor. [ClaimRewardMessage](https://github.com/FTBTeam/FTB-Quests/blob/a6ec0e1dbeadebb3355c06a82edf76e94fbe3b50/common/src/main/java/dev/ftb/mods/ftbquests/net/ClaimRewardMessage.java) · [TeamData](https://github.com/FTBTeam/FTB-Quests/blob/a6ec0e1dbeadebb3355c06a82edf76e94fbe3b50/common/src/main/java/dev/ftb/mods/ftbquests/quest/TeamData.java)
- O add-on Cobblemon Quests serviu de referência para ligar objetivos aos eventos de captura e vitória. [CobblemonQuestsEventHandler](https://github.com/WinterWolfSV/Cobblemon_Quests/blob/385949d0cf27a870d3b3e3863da2302504b9bc88/common/src/main/java/winterwolfsv/cobblemon_quests/events/CobblemonQuestsEventHandler.java)
- O mod CobblemonQuests documenta a preservação das definições atribuídas durante a rotação. [Documentação do projeto](https://modrinth.com/mod/cobblemonquests)
- O progresso é persistido com o jogador pelo Data Attachment do Fabric. [Fabric Data Attachments](https://docs.fabricmc.net/develop/serialization/data-attachments)

Para desenvolvimento, rode `./gradlew build`. Os testes do módulo conferem a virada no fuso configurado, horário de verão, seleção das três diárias, validação do catálogo e serialização do progresso.

### Retomar a rota no Porto

Ao entrar pelo lobby ou trocar de mundo, o cliente solicita o quadro de missões ao servidor e reconstrói o caminho. O marcador do JourneyMap é conferido a cada dois segundos. Uma missão opcional de preparação não substitui o duelo principal.

Use `/rota` para reativar o placar e retomar a campanha. O chat mostra as coordenadas do destino ou a instrução da etapa quando não há um NPC. O comando não altera avanços nem resgata itens. Em terrenos sem caminho calculável, volte para uma rua do Porto ou use `/spawn`.
