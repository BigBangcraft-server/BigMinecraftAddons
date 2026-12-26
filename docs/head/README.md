# Coleção de cabeça · XP de habilidades

![Modelos e habilidades](collection.png)

Estudo ortográfico, sem captura do Minecraft. As 23 peças são permanentes e têm preço aprovado de **15 gemas cada**. O catálogo completo está em [offers.json](offers.json) para integração com a vitrine. É um arquivo de revisão, fora do JAR. As vendas continuam bloqueadas em WardrobeOffers. A paginação do Essentials mantém um único slot e o mesmo ID de recibo por peça.

## Contrato

- Canal privado v2 da vitrine, até 47 peças. A prévia usa 23 cabeças, 12 mochilas e 12 efeitos. A seleção multiplayer vem de FittingRoom.refresh, com interseção entre catálogo do Essentials e recibos atuais. O cliente apenas desenha. Capacete real oculta o visual e preserva o slot lógico.
- O provador liga uma função de leitura ao HeadSkillXp do Essentials. Um único ID da sessão confirmada pode gerar o percentual. A preferência salva não dá direito por si só. Consulta pendente, desconexão, incompatibilidade e falha negam bônus. No ensaio habilitado, a renovação acontece entre 20 e 25 segundos e a seleção expira em 30 segundos. A revalidação é assíncrona. Eventos sem confirmação recebem apenas a XP normal.
- No servidor, o prefixo de propriedades é `bigbangessentials.gems.headXp.`. As opções `preview23` e `enabled` vêm desligadas. A primeira expande a prévia e a segunda habilita o cálculo após validação. O sufixo de cada ID, por exemplo `head_lamp`, recebe um percentual inteiro de 0 a 10. Padrão proposto de 10. Valores inválidos desligam a peça. Não mudar propriedades no ambiente HML21 nem em produção.
- Skills consulta o percentual apenas em jogo autorizado. Nas clássicas, extra = percentual sobre o menor valor entre XP reduzida pelo anti-farm e XP após modificadores, arredondado para baixo em quatro casas. O adicional entra na janela de retornos decrescentes. Uma ação gera uma revisão e um evento. O log registra aceite, base e extra. Administrador, concessão manual, PvP, origem não reconhecida, carga pendente e atividade vetada não geram bônus.
- Pokémon calcula dentro da transação original depois de repetição, procedência e teto. A XP é inteira. Com 10%, 12 rende 13, 18 rende 19 e 6 continua 6. Sem resíduo entre ações. O limite de 720/dia e o limite total continuam valendo. O cálculo de marcas de teste recebe a base. Nenhuma chave, loot ou outro prêmio é concedido pela camada.
- Salvamento e Fundição mantêm os níveis derivados. Em Skills 64342df, a opção independente `bigbangskills.headPractice.enabled` vem desligada. No ensaio habilitado, a Cartola e o Aro acrescentam até 10% apenas ao XP de prática local da respectiva especialidade. Cada tipo elegível rende 1 ponto uma vez ao dia, até 10 tipos por especialidade. O comando `/skills pratica` mostra os saldos. Não há nível adicional ou alteração do rateio dos pais. Para detalhes, consultar `docs/chapeus-xp.md` no Skills.
- A HML21 confere versões e hashes de servidor em VitrinePack. Os binários novos precisam de outra homologação conjunta. Preservar os hashes atuais. Para reversão, desativar a ligação no próximo pacote validado, preservando recibos, preferências e bancos.

## Catálogo

| Habilidade | Modelo | ID | Proposta | Situação |
|---|---|---|---|---|
| Mineração | Lanterna de Âmbar | `head_lamp` | 1,10× | A validar |
| Corte de Madeira | Gorro Pinhal | `head_pine` | 1,10× | A validar |
| Acrobacia | Óculos Aeropostal | `head_pilot` | 1,10× | A validar |
| Alquimia | Chapéu Infusão Lunar | `head_brew` | 1,10× | A validar |
| Arco | Pluma do Arqueiro | `head_quiver` | 1,10× | A validar |
| Machados | Elmo Presa Rubra | `head_tusk` | 1,10× | A validar |
| Bestas | Mira de Cobalto | `head_bolt` | 1,10× | A validar |
| Escavação | Lenço das Ruínas | `head_dune` | 1,10× | A validar |
| Pesca | Pescador de Marés | `head_fly` | 1,10× | A validar |
| Herbalismo | Boina Esporinho | `head_spore` | 1,10× | A validar |
| Maças | Cimeira do Malho | `head_forge` | 1,10× | A validar |
| Reparo | Fones Órbita | `head_orbit` | 1,10× | A validar |
| Salvamento | Cartola Meia-noite | `head_gala` | 1,10× na prática | A validar |
| Fundição | Aro Cometa | `head_comet` | 1,10× na prática | A validar |
| Arpões | Guarda do Vento | `head_lance` | 1,10× | A validar |
| Espadas | Coroa Dracônica | `head_wyrm` | 1,10× | A validar |
| Adestramento | Tiara Faísca | `head_pulse` | 1,10× | A validar |
| Tridentes | Elmo Recife | `head_reef` | 1,10× | A validar |
| Desarmado | Meia-máscara Vulto | `head_wisp` | 1,10× | A validar |
| Caçador Pokémon | Explorador do Cerrado | `head_atlas` | 1,10× | A validar |
| Treinador | Boné Circuito BigMon | `head_rally` | 1,10× | A validar |
| Criador | Grampo Flor da Névoa | `head_lotus` | 1,10× | A validar |
| Pesquisador | Boina do Observatório | `head_scale` | 1,10× | A validar |

## Validação

Na raiz, `python3 tools/head/collection.py` regenera os recursos e a prancha com Pillow, NumPy e DejaVu Sans Bold. `python3 tools/head/verify.py` verifica a árvore. Executar `./gradlew build --offline --max-workers=1` e repetir o verificador com o caminho do JAR remapeado como argumento.

Após a integração, reservar uma sessão privada sem outro pack ativo. Conferir os 23 IDs em skins slim e clássica, cabelo externo, giro, agachamento, elytra e asas. Ensaio de alternância de capacete, invisibilidade, espectador, câmera local e remota, limite de distância, F3+T, manequim e prévia bloqueada. Verificar reconexão, troca de dimensão, cliente sem extensão, venda indisponível, recibos e os três estados em dados de laboratório. Não usar conta pessoal. Para desativar, remover o registro no inicializador da vitrine e ocultar a categoria sem excluir direitos.

### Ensaio privado com A e B

1. Antes de iniciar JVM, reservar os locks da máquina fora da janela de produção. Conferir a consistência com `python3 tools/head/verify_contract.py CAMINHO_SKILLS CAMINHO_ESSENTIALS`. Executar HeadSkillXpTest e WardrobeOffersTest no Essentials, HeadBonusTest, DiminishedReturnsTest e PokemonLedgerTest no Skills e FittingRoomTest no Addons.
2. Em cópias descartáveis, usar dois perfis sem OP, A com recibos sintéticos de Lanterna e Boné, B sem recibos. Sem débito real. Testar cliente v2 e rejeição de v1. A equipa Lanterna, B observa. Só A recebe extra ao minerar minério natural. Bloco colocado, cancelamento, perfil falso, PvP, arena, comando administrativo e concessão manual dão zero extra.
3. Trocar para Boné e repetir mineração. A perde o bônus anterior. Vitória selvagem válida de 10 XP rende 11 para A e 10 para B em encontros distintos. Reenviar a mesma raiz, verificar um recibo, teto diário, marcas inalteradas, ausência de loot novo e logs de base e extra. Com asas, testar o mesmo valor de extra. Captura, ovo e pesquisa usam as outras três peças.
4. Testar remoção e revogação do recibo, expiração, timeout, retorno sem Skills, respawn, troca de mundo e reconexão. Verificar que a seleção só volta com direito confirmado, sem bônus durante a consulta. Observar custo das renovações e confirmar que o servidor nunca aguarda o banco na thread do jogo. A e B trocam de papel.
