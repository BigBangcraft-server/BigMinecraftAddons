# Verificação adicional de trajes.9 · 31/12/2026

A execução full-18 usa o mesmo cliente de distribuição de 68ce6a3. O SHA-256 da cópia carregada consta de resultado.txt. A revisão altera somente as ferramentas de laboratório. A série original de integração continua suficiente para compor o cliente.

## Como ler cobertura.tsv

Os 1.823 recursos foram localizados no pacote embutido com o hash individual previsto. As categorias abaixo são exclusivas.

| Quantidade | Prova |
|---|---|
| 1.807 | Resolução individual no renderizador ou no carregador, incluindo 1.679 treinadores RCT. |
| 13 | Pedido de textura na camada de desenho de uma entidade da cena. Inclui sete camadas profissionais ou regionais, três mercadores, Associação, Nácar e Guardião. |
| 3 | Arquivos de reserva sem vínculo encontrado no registro ativo. São raid_artist e as duas variantes de nurse_joy. A profissão ativa cobblemon:nurse usa nurse.png. |

A sonda executa o renderizador com buffers separados para registrar as texturas solicitadas antes de desenhar na tela. O número após # é a posição da entidade na cena, começando em zero. Os TSVs layers registram os pedidos por entidade. O teste comprova o caminho usado pelo desenho. Não mede a quantidade de NPCs ou o número de encontros no mapa real.

- Em vila#2 o traje regional e o avental de empresário são solicitados juntos. O emblema aparece abaixo dos braços nas imagens vila.png e servicos.png. A forma zumbi mantém a marca no avental.
- A classe real CobbleMerchant também usa a camada da profissão em comercio#3. A cena natural registra o calendário do mod. As duas chamadas extras simulam NONE e CHRISTMAS no cache da sonda apenas durante o desenho. A sonda confere a restauração do valor anterior. O nome especial morshu continua acionando a terceira variante nos dois casos.
- Nácar e Vigia encoberto usam o mesmo traje nos dois primeiros lugares do Farol. O Guardião é verificado em defensor#3. O líder dinâmico de teste conserva o perfil sintético. Nenhuma conta pessoal foi alterada.

## Controle da batalha

O ensaio full-17 selecionou Final Gambit aleatoriamente. O Pokémon sintético caiu e a sonda encerrou por timeout sem vitória. Esse ensaio não conta como validação de derrota. Em full-18 o conjunto de golpes do Lucario descartável foi limitado a Aura Sphere pela API. A sonda exige a escolha desse golpe, o registro da vitória e o aumento da experiência. Não houve alteração de time de treinador ou de jogador real.

## Origem dos dados

servidor.json compara o laboratório com o levantamento de leitura no servidor. O hash de cada grupo usa a lista de sha256sum dos JSONs da pasta relativa a data/rctmod, ordenada com LC_ALL=C sort e passada novamente a sha256sum. O laboratório reproduz as 54 definições e 54 regras de rotas, as 54 definições e 54 regras de cinco_luzes, os 12 do vigia, a série bigmoncraft e os 12 scripts de vitória compat. O RCT também coincide byte a byte. A descrição anterior da série no primeiro teste foi substituída pela cópia em oficial/payload, sem mudança de progressão. Isso não verifica configurações de todos os mods ou a conexão ao servidor dedicado.

Repetição em laboratório com cópia isolada da sonda e a trava do Minecraft. Execute installed.py com número novo e --battle. Depois use prove_inputs.py, prove_layers.py e prove_packets.py com esse número, passando --layers ao último. A sonda deve ficar fora de toda distribuição.
