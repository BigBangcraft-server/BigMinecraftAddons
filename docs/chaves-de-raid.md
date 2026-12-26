# Chaves de raid

Cada treinador gasta **uma chave do nível exato por entrada**. Selecione a chave na barra de atalhos e **clique com o botão direito no cristal com a chave na mão principal**. Se o jogador estiver de mão vazia, com outro item ou com a chave só no inventário ou na mão secundária, o servidor bloqueia a entrada e indica o nível exigido acima da barra de atalhos. Pilhas guardam até 16 unidades do mesmo nível. Uma chave maior não substitui uma menor.

## Roteiro do Porto para gravação

1. Use `/warp contratos` e fale com a Escrivã na Casa dos Contratos. As três diárias já estão ativas. Confira as metas em **/jornada → Campanha e diárias → Hoje**. O sorteio inclui uma captura e uma vitória.
2. Conclua uma delas. Em **/jornada → Prêmios**, retire a recompensa normal em **Resgatar**. O perfil original paga Poké Bolas, Grandes Bolas ou Frutas Oran.
3. **Somente com o bônus habilitado**, use **Escolher chave de raid** em Prêmios. Selecione **Retirar 1 chave** com as estrelas desejadas. No modo de duas chaves, complete as três diárias e repita a escolha. A ordem dos resgates comuns é livre. Voltar preserva a escolha pendente. Com inventário cheio, libere uma vaga e tente de novo antes de 00h de Brasília.
4. Confira **Celular → Chaves**. Conclua o guia de raids se solicitado e clique novamente no cristal. Todos os participantes devem manter a chave correspondente na mão principal até o aceite. A admissão consome uma unidade, mesmo se o jogador sair ou perder.

Outras fontes no Porto incluem Pesquisador das ruínas (1★), Campeão das ruínas (3★) e Ruínas do Farol nas dificuldades Fácil, Médio, Difícil e Impossível (1★ a 4★). O cofre de vitória da dungeon também pode sortear uma chave de raid. Use `/dungeon resgates` para pendências. Os contratos em `/dungeon contratos` dão entradas do Farol, que servem no pedestal da dungeon.

## Configuração do bônus opcional

No servidor, em `config/bigminecraftaddons/missions.json`, o campo inteiro `daily_raid_keys` na raiz aceita 0 (padrão, desligado), 1 (primeira diária concluída) ou 2 (primeira diária e conjunto de três). O perfil deve ser Porto, com `timezone` igual a `America/Sao_Paulo` e `reset_time` igual a `00:00`. Instale a versão de servidor em uma janela normal. Depois do teste com cliente compatível, aplique a configuração com `/bmamissions reload`. Para suspender, volte a 0 e recarregue. Os recibos permanecem até a troca de dia.

A tabela é uma política do bônus. A leitura vem da série bigmoncraft do RCT. Os limites de treino 10, 20, 35, 45 e 75 liberam respectivamente 1★, 2★, 3★, 4★ e 5★, incluindo as opções anteriores. Ficam reservados às demais fontes os tiers 6★ e 7★. Sem série válida, durante carregamento ou sem Raid Dens e Asymmetric Battles, o seletor não oferece retirada. A concessão usa o item físico `bigminecraftaddons:raid_key_N`, sem multiplicadores. O recibo guarda no progresso diário do jogador o tier de cada retirada. O menu perde validade no reset e na recarga do catálogo.

## Instalação

Instale o mesmo JAR do Big Minecraft Addons no cliente e no servidor, junto com as [dependências básicas](../README.md#compatibilidade). Para habilitar raids, use estes arquivos Fabric para Minecraft 1.21.1 nos dois lados.

| Mod | Versão de referência |
| --- | --- |
| [Cobblemon Raid Dens](https://www.curseforge.com/minecraft/mc-mods/cobblemonraiddens) | [0.14.7+1.21.1](https://modrinth.com/mod/cobblemonraiddens/version/oXoTfJXD) |
| [Asymmetric Battles API](https://modrinth.com/mod/asymmetric-battles-api/version/vOMETpIt) | 1.5.6+1.21.1 |
| [GeckoLib](https://modrinth.com/mod/geckolib/version/RqHzSFlo) | 4.9.6 |

O Raid Dens inclui o Cloth Config. Com o Raid Dens instalado, a cobrança é automática. O addon substitui tanto a exigência genérica `requires_key` quanto a chave específica `key` dos chefes, inclusive Raidita e requisitos personalizados de datapacks. Revise essa regra antes de instalar num servidor que já usa custos personalizados. O evento de itens especiais no cristal continua disponível, por exemplo para a Wishing Piece.

O addon pode ser usado sem o Raid Dens. Nesse caso, os itens continuam registrados e não abrem uma raid por conta própria. Outras versões do Raid Dens estão bloqueadas no manifesto até revisão dos pontos de entrada. A instalação não inclui chefes novos. O conteúdo base traz chefes dos níveis 1 a 5. As chaves 6 e 7 servem para raids desses níveis adicionadas por datapacks.

## Menu da Central

Abra **J → Chaves**. Os cartões mostram o estoque de cada nível, incluindo a mão secundária. Selecione um cartão para ver se a chave está equipada, guardada ou em falta. A seleção serve para consulta. Não troca o item na mão nem inicia a raid. O painel usa o inventário que o Minecraft já sincroniza e só o consulta a cada dez ticks enquanto está visível.

Os layouts padrão anteriores recebem a aba ao abrir a Central. O arquivo local fica intacto. Para usar o painel em uma Central personalizada, acrescente o seguinte objeto à lista `tabs` em `config/bigminecraftaddons/menus/treinador.json` do cliente e reabra a tela.

```json
{
  "id": "chaves",
  "label": {"translate": "screen.bigminecraftaddons.raid_keys.tab"},
  "icon": "bigminecraftaddons:raid_key_7",
  "widgets": [
    {"type": "raid_keys"},
    {"type": "text", "text": {"translate": "screen.bigminecraftaddons.raid_keys.instructions"}}
  ]
}
```

O bloco `{"type": "raid_keys", "tiers": [3, 2, 1]}` exibe só os três primeiros níveis em ordem decrescente. Use uma lista sem repetições, com valores de 1 a 7. Sem `tiers`, o bloco inclui os sete níveis. É possível combinar esse bloco com outros textos, links e painéis. As configurações do menu não alteram as regras do servidor.

## Entrega por comando

Use o comando vanilla com permissão de operador. No console, retire a barra inicial e troque `@s` pelo nome do jogador. O último número é a quantidade.

| Estrelas | Comando |
| --- | --- |
| 1 | `/give @s bigminecraftaddons:raid_key_1 1` |
| 2 | `/give @s bigminecraftaddons:raid_key_2 1` |
| 3 | `/give @s bigminecraftaddons:raid_key_3 1` |
| 4 | `/give @s bigminecraftaddons:raid_key_4 1` |
| 5 | `/give @s bigminecraftaddons:raid_key_5 1` |
| 6 | `/give @s bigminecraftaddons:raid_key_6 1` |
| 7 | `/give @s bigminecraftaddons:raid_key_7 1` |

Para entregar três chaves de nível 4 a um treinador pelo console, use `give Treinador bigminecraftaddons:raid_key_4 3`. Os itens não entram em receitas, saques, lojas, abas do criativo ou recompensas padrão. Renomear outro item na bigorna não funciona.

## Quando a chave é gasta

| Situação | Resultado |
| --- | --- |
| Anfitrião interage com um cristal | O servidor verifica o nível antes de criar a sala e cobra quando o Raid Dens registra o participante, antes do teleporte. |
| Convidado pede entrada | O convidado deve manter a chave na mão principal. O pedido pode ser recusado ou expirar sem custo. |
| Anfitrião aceita | O servidor confere novamente a mão principal do convidado. Se ele estiver segurando outro item, o pedido é cancelado sem cobrança. Os dois recebem um aviso e o convidado pode pedir de novo. Cada aceito paga sua própria entrada. |
| Participante inicia o combate ou avança de etapa em uma aventura | A entrada que já foi paga vale para a sessão. O custo segue o nível do cristal da aventura. |
| Jogador sai, desconecta, perde ou vence | A chave já foi consumida. Não existe reembolso. O Raid Dens ainda decide se permite outra tentativa. |
| Jogador retorna ao cristal com a sala ainda ativa | Se o Raid Dens permitir o retorno, uma nova entrada exige outra chave. |
| Chefe de `/crd spawnboss` fora de um cristal | Clique com o botão direito no chefe com a chave na mão principal. Mantenha-a na mão e use o comando de desafio do Cobblemon (por padrão, **R**) em até 15 segundos. Cada tentativa exige um novo clique. A cobrança ocorre na primeira inclusão do treinador em combate na sessão. Uma tentativa que não inicia combate não gasta a chave. |

A regra também vale para operadores e jogadores no criativo. Restrições de lotação, vidas, progresso e repetição do Raid Dens continuam valendo. Uma chave não libera uma raid bloqueada por essas regras.

## Teste em um mundo separado

1. Com o personagem em terreno plano e um Pokémon na equipe, use `/crd dens ~ ~ ~3 boss cobblemonraiddens:rattata`. Aguarde aparecer o cristal de uma estrela.
2. Tente entrar sem itens. Depois entregue as chaves 1 e 2. Repita com a chave 1 guardada ou na mão secundária e com a chave 2 na mão principal. Confira o aviso do nível 1 e o saldo intacto em cada tentativa. Abra **J → Chaves** e compare os saldos com o inventário.
3. Coloque duas chaves 1 na mão principal. Clique no cristal e consulte `/clear @s bigminecraftaddons:raid_key_1 0`. O zero apenas conta os itens. Deve restar uma unidade, inclusive depois de iniciar a batalha.
4. Repita com outro treinador. Recuse o primeiro pedido. No segundo, peça ao convidado que troque de item enquanto espera e aceite. Confirme o bloqueio sem cobrança. Peça que ele equipe a chave novamente e aceite um pedido novo.
5. Saia com um participante e tente voltar sem chave. Repita com a chave correta. Perca uma batalha e confira o saldo. Quando houver nova tentativa, ela exige outra unidade.
6. Para testar uma aventura, use um cristal de `cobblemonraiddens:dragonite` e a chave 5. Para testar uma batalha direta, use `/crd spawnboss ~ ~ ~5 boss cobblemonraiddens:rattata` e tente desafiar o chefe antes e depois do clique com a chave.

## Manutenção

O código de [itens e acesso](../src/main/java/com/pedrodalben/bigminecraftaddons/raid) usa o nível do chefe resolvido pelo servidor. Os [mixins de integração](../src/main/java/com/pedrodalben/bigminecraftaddons/mixin/raid) existem porque o evento público `RAID_JOIN` antecede a validação final da fila e não cobre o retorno direto nem os chefes de comando.

- `RaidCrystalBlockMixin` valida a mão e a pilha do clique após o evento de itens especiais, bloqueia a interação sem item, evita o débito nativo e trata o retorno direto.
- `RaidRequestMixin` verifica o pedido pendente, a sala, o anfitrião e a identidade do jogador conectado antes do aceite.
- `RaidJoinMixin` desconta uma unidade quando `addParticipant` tem sucesso.
- `RaidChallengeMixin` valida a participação naquela sala e trata o fluxo de chefes sem cristal.

A visita guarda o UUID da sala e a indicação de pagamento. Para chefes sem cristal, o evento Fabric `UseEntityCallback` registra o UUID da raid e o instante do clique. A tentativa de desafio consome essa confirmação, válida por 300 ticks. Esses dados temporários são descartados ao sair da dimensão e não vão para o disco. Um pedido expirado não vale fora da fila nativa. Não há varredura periódica de jogadores. As sete texturas animadas usam quadros de 32 × 32 no atlas do Minecraft.

As versões ficam em [gradle.properties](../gradle.properties). O desenvolvimento usa GeckoLib 4.9.3 com Loom 1.17.21 e JDK 21. O JAR instalado foi exercitado com GeckoLib 4.9.6. O build não incorpora esses mods. Ao atualizar o Raid Dens, confira os fluxos acima, o manifesto Fabric e as versões do projeto. Rode `./gradlew build` e repita os testes com o JAR remapeado.
