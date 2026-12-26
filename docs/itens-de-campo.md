# Itens de campo

Os itens estão na aba de ferramentas do Criativo. Em um servidor de teste, use `/give <jogador> bigminecraftaddons:<id>`. Segure o botão de uso para completar a ação. Cada item tem um modelo de repouso e um de uso, com texturas de 16×16. O servidor valida o uso completo e emite som e partículas breves.

| ID | Uso |
| --- | --- |
| `energetico` | Velocidade por 25 segundos e resistência por 12 segundos. Intervalo de 30 segundos. |
| `globo_de_neve` | Efeito cosmético reutilizável de neve. |
| `caixa_misteriosa` | Sorteia um prêmio. Se o inventário estiver cheio, conserva o sorteio para depois. |
| `incenso_pokemon` | Por 10 minutos na dimensão em que foi ativado, dá peso 1,5 aos spawns válidos do tipo base escolhido. O efeito termina ao desconectar. Escolha com `/bmaitens incenso <tipo>`, por exemplo `grass`. |
| `amuleto_da_sorte` | Por 10 minutos, acrescenta até 25% a recompensas elegíveis de quatro ou mais Poké Bolas e Bagas em missões e pesquisas. A Master Ball e os prêmios de outros sistemas ficam fora do bônus. |
| `radar_pokemon` | Localiza Pokémon selvagens visíveis ao jogador até 48 blocos. Escolha com `/bmaitens radar <espécie>`, por exemplo `bulbasaur`. |
| `bussola_de_raids` | Indica até 80 blocos de distância um cristal conhecido e disponível em um chunk carregado. Requer Raid Dens. |
| `extrator_de_iv` | Adiciona exatamente 1 IV ao primeiro Pokémon próprio da equipe fora de batalhas. Limite de 31. Selecione com `/bmaitens iv <atributo>`. Valores aceitos são `hp`, `attack`, `defence`, `special_attack`, `special_defence` e `speed`. |
| `ticket_de_expedicao` | Troca o Ingresso de Dungeon da mão principal por uma chave pessoal para um mapa desbloqueado. Requer BigBangDungeon com a API de ticket. |
| `passe_de_pesca` | Libera por 20 minutos a pesca de Pokémon na área configurada. |

## Configuração do servidor

Ajuste `config/bigminecraftaddons/field_items.json`. Para reler, execute `/bmaitens reload` com permissão de nível 2. A configuração vazia usa a expedição `farol` e deixa o Passe de Pesca sem área.

```json
{
  "expedition_map": "farol",
  "fishing_zone": {
    "dimension": "minecraft:overworld",
    "from": [110, 61, 40],
    "to": [150, 76, 65]
  }
}
```

O alcance informado pelos instrumentos é calculado na hora da conclusão do uso. A bússola consulta apenas os chunks já carregados. O incenso usa a seleção de spawns do jogador sem gerar novas entidades diretamente. Os itens de campo verificam se o inventário é permanente antes de aplicar sua ação.

## Arte

Os PNGs e os modelos estão em `src/main/resources/assets/bigminecraftaddons`. O [gerador](../tools/generate_field_items.py) recria os desenhos e as poses de uso com Python e Pillow. Os recursos do cliente podem ser testados com `F3 + T`. Mudanças em Java requerem recompilar e reiniciar.


A Caixa Misteriosa mostra a tampa entreabrindo enquanto o jogador segura o botão. Depois que o servidor entrega o prêmio, o cliente mostra uma barra breve e revela o ícone, a quantidade e o nome. Cancelar o uso ou encontrar o inventário cheio preserva a caixa e a recompensa.
