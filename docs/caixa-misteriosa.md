# Caixa Misteriosa no servidor

A primeira inicialização gera `config/bigminecraftaddons/mystery_box.json` se estiver ausente. Edite no servidor e use `/bmaitens reload` com permissão 2 ou superior e o módulo de itens habilitado. Exemplo com a distribuição original

```json
[
  {"item":"cobblemon:great_ball","count":6,"weight":50},
  {"item":"cobblemon:ultra_ball","count":4,"weight":30},
  {"item":"minecraft:emerald","count":3,"weight":15},
  {"item":"bigminecraftaddons:raid_key_2","count":1,"weight":5}
]
```

O arquivo UTF-8 aceita até 64 KiB. Use uma lista não vazia de objetos com exatamente esses três campos. Informe o ID completo registrado de um item disponível no pacote, exceto ar. Cada entrada entrega uma pilha comum, sem componentes personalizados. A quantidade vai de 1 ao limite da pilha. Pesos são inteiros positivos e sua soma não pode superar 2147483647. A chance de cada entrada é seu peso dividido pela soma. Pode repetir itens com quantidades diferentes. Confira que os clientes têm os mods dos itens escolhidos.

Na inicialização, erros ficam no log e a caixa usa os quatro padrões sem sobrescrever o arquivo inválido. Na recarga, qualquer erro em uma das duas configurações mantém ambas as tabelas ativas, inclusive pesca e expedição de `field_items.json`. Corrija o arquivo e repita o comando.

## Persistência e reversão

O sorteio ocorre ao concluir o uso no servidor. Se faltar espaço, a caixa fica com o prêmio reservado. Os índices 0 a 3 de `bigminecraftaddons:mystery_roll` sempre representam os quatro prêmios acima, na ordem original. Até reservas novas usam esse formato quando item e quantidade coincidem. Pesos e ordem futuros não alteram reservas.

Para os demais prêmios a caixa leva somente um UUID em `minecraft:custom_data`. O servidor guarda item e quantidade em `<mundo>/data/bigminecraftaddons_pending_boxes.dat` via SavedData. A entrega remove a reserva. Cópia resgatada, referência inválida ou item ausente bloqueiam a abertura. Restaure o dado ou mod correspondente antes de tentar de novo. Reservas de caixas descartadas não expiram automaticamente.

Faça backup consistente de mundo, inventários e configurações juntos, com o servidor parado ou após salvamento coordenado. Uma falha abrupta entre gravações independentes pode exigir restauração. Não mova caixas pendentes entre mundos sem o registro. **O servidor antigo ignora os UUIDs e sortearia de novo.** Para reverter a distribuição, recarregue a tabela padrão mantendo o código novo. Para reverter o binário, use uma versão que entenda as reservas, ou restaure o conjunto completo anterior com a devida avaliação de progresso perdido. Revalide também as versões e hashes exigidos pelo Skills.

O cliente continua usando a mesma animação, o mesmo componente numérico e o pacote de revelação original. Não há comando de sorteio nem envio de prêmio pelo cliente.
