# Metas da comunidade e passe

Use **J → Rede → Metas da comunidade** ou `/comunidade` para acompanhar contribuições e marcos coletivos. Abra **J → Início → Passe de temporada** ou `/passe` para consultar XP, níveis e prêmios. Níveis alcançados podem ser resgatados em qualquer ordem dentro do prazo. Na primeira abertura da página, um destaque breve indica os níveis que acabaram de ser desbloqueados. Em **Meu perfil → Histórico de temporadas**, consulte o XP e a quantidade de prêmios resgatados de cada período jogado.

Capturas reais, vitórias contra selvagens ou NPCs, expedições concluídas, raids vencidas, missões concluídas e conquistas inéditas podem contar. Cada pesquisa coletiva escolhe uma fonte e, se for captura, pode limitar por tipo básico do Pokémon. A trilha do passe permite combinar fontes com valores de XP diferentes. O progresso pessoal é registrado quando o evento ocorre, mesmo com a Central fechada.

## Operação

A primeira execução copia [seasons.json](../src/main/resources/data/bigminecraftaddons/season_defaults.json) para `config/bigminecraftaddons/seasons.json` no servidor. A configuração inicial da temporada de Natal tem quatro marcos, um passe gratuito de 50 níveis e uma trilha cosmética opcional. Confira os valores antes de instalar em outro mundo. Os prazos usam data ISO 8601 com deslocamento UTC. A Central mostra os horários de São Paulo.

Edite o JSON e execute `/bmaseasons reload` com permissão de nível 2. Cada período tem `starts_at`, `ends_at` e `claim_until`. Use outro ID para uma nova temporada. Enquanto houver resgates disponíveis, mantenha as entradas e a ordem dos marcos da temporada publicada. As tabelas temporárias de cada mundo ficam na pasta `data`.

As metas usam `goal`, `minimum_contribution` e uma lista ordenada de `stages`. Cada estágio requer `required` e oferece `item` com `count` ou um nome em `cosmetic`. O último estágio coincide com a meta coletiva. O passe define uma tabela de `xp` por fonte e até 50 `levels` com limiares crescentes. Use `cosmetic_levels` para exibir a trilha adicional. Cada entrada recebe apenas `cosmetic` e um `required` crescente dentro da faixa do passe. As duas trilhas compartilham o XP. Os prêmios e a animação de desbloqueio são registrados por trilha. Para vincular um evento ao último marco de uma meta, use `requires_community_goal` no [calendário](calendario-e-avisos.md).

Em **Minha coleção**, selecione um cosmético conquistado e use como moldura ou fundo do perfil. O servidor só aplica escolhas da coleção da conta. O perfil público mostra as mesmas escolhas feitas pelo dono.

## Resgates

A elegibilidade usa o progresso verificado pelo servidor, o horário da temporada e o estado de resgate da conta. Metas coletivas também exigem contribuição pessoal. A recompensa aguarda espaço para a entrega completa. O clique não entrega itens durante uma expedição com inventário temporário. O estado do resgate acompanha os dados persistentes do jogador.
