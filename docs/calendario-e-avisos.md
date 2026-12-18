# Calendário e avisos

Abra **J → Rede → Calendário** ou use `/eventos`. As fichas mostram os horários de São Paulo e a contagem regressiva usa a referência enviada pelo servidor. Use **Atualizar** para consultar a transição de estado, **Esta semana** para ver os eventos que passam pela semana de segunda-feira a domingo e **Histórico de eventos** para consultar os resultados.

## Cadastrar eventos

Edite `config/bigminecraftaddons/events.json` no servidor e rode `/bmaevents reload` com permissão de nível 2. Use datas com deslocamento UTC explícito. A primeira execução cria a lista vazia.

```json
{
  "events": [
    {
      "id": "torneio_do_farol",
      "name": "Torneio do Farol",
      "description": "Confraternização na arena do porto.",
      "registration_opens": "2026-12-19T10:00:00-03:00",
      "starts_at": "2026-12-19T20:00:00-03:00",
      "ends_at": "2026-12-19T22:00:00-03:00",
      "capacity": 32
    }
  ]
}
```

Use IDs únicos. A inscrição abre na data informada e encerra no início do evento. Se houver limite de vagas, o jogador pode cancelar até esse horário. A vaga é confirmada pelo servidor no clique. Omita `capacity` para um evento aberto. Nesse caso, **Acompanhar evento** envia o aviso de início. A viagem aos eventos abertos fica disponível independentemente de quem pediu o aviso.

`requires_community_goal` pode indicar o ID de uma meta coletiva para liberar a viagem ao término da meta. Se o último marco for concluído durante o evento, os inscritos recebem o aviso nessa hora.

O campo opcional `destination` recebe um objeto como `{"dimension":"minecraft:overworld","x":120,"y":68,"z":40}`. Configure o bloco onde os pés ficarão, com dois espaços de ar, piso firme, dentro da borda e em um chunk carregado. O servidor verifica o horário, a inscrição quando exigida, a posição e o estado do jogador. Batalhas do Cobblemon e inventário de expedição bloqueiam a viagem.

Após o encerramento, registre os vencedores com `/bmaevents resultado torneio_do_farol Jogador`. O argumento aceita a seleção de perfis pelo operador. Para continuar exibindo resultados anteriores, mantenha as respectivas entradas no arquivo. O calendário informa os eventos fornecidos pela equipe do servidor. Os provedores do servidor executam as regras de cada evento, como batalhas, sorteios e bônus de spawn.

## Avisos do treinador

Abra **Celular → Avisos** ou use `/avisos`. A lista mostra o nome de cada aviso. Clique para abrir os detalhes e marcá-lo como lido; avisos lidos continuam disponíveis para consulta. Os avisos de missão mostram a orientação e a situação conhecida. Uma visita registrada não significa que a atividade do local já foi realizada. Para uma diária antiga, o estado do resgate pode não estar mais disponível. Em **Preferências de avisos**, cada categoria pode ficar só na caixa, aparecer também acima da barra rápida ou ficar desativada. O estado é individual e salvar as preferências mantém as outras categorias.

Missões concluídas, pesquisas prontas para resgatar, convites aceitos, conquistas, aprovações de ginásio, início de eventos e resultados alimentam a caixa. Os avisos ficam limitados aos 40 mais recentes. Avisos para jogadores offline ficam no mundo por até 30 dias. A conta recebe sua fila na próxima entrada, respeitando as preferências individuais.

Provedores confiáveis chamam `TrainerInbox.postTo(server, uuid, categoria, idDoEvento, mensagem)` na thread do servidor após confirmar a operação. Reutilize um identificador estável por resultado. A página **PokéMarket** aparece quando o mercado do BigBangEssentials está inicializado. Ela consulta e marca os avisos no repositório de origem pelo UUID da conta. A compatibilidade da venda e da entrega de Pokémon depende da versão do BigBangEssentials e segue o contrato do PokéMarket.
