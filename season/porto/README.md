# Jornada do Porto

Para ativar a trilha do servidor, instale o BigMinecraftAddons 0.8.3 no servidor e atualize o cliente uma vez para a mesma versão. A integração de balões e posições atuais requer BigMonNPCs 1.3.1 ou posterior e versões de BigBangGyms, BigBangDungeon e BigBangSafari com suporte às visitas e à sequência de 54 treinadores. Siga a [documentação da temporada](../../docs/jornada.md) para conhecer o roteiro, os limites, os arquivos e as integrações.

## Primeiro acesso

O jogo mostra a missão de Lia na chegada. Fale com ela, abra **B → Jornada**, visite o sineiro e o laboratório, escolha o inicial com **M** e fale com a enfermeira. Capture um selvagem depois da visita ao Centro Pokémon. O banco, as lojas, os contratos, a estação e a Casa das Caixas são visitas opcionais em **B → Conhecer o Porto**.

O botão **Fixar** permite priorizar uma tarefa. Desafixar pausa a orientação daquela etapa. Até a licença, a rota volta no próximo objetivo. Depois, escolha sua tarefa. Use /rota para retomar a campanha. A missão de licença exige oito espaços vazios no inventário para entregar o kit e a mochila.

## Falas dos guias

Os balões requerem Big Minecraft Addons 0.8.3 no servidor e no cliente, junto ao BigMonNPCs atualizado. O arquivo inicial está em `season/porto/dialogos.json`. Copie-o para `config/bigminecraftaddons/dialogos.json` no servidor e edite as falas desejadas. O arquivo é um objeto JSON que associa cada chave ao texto em português; ele contém os textos iniciais e dos tutoriais, e as demais chaves abaixo podem ser acrescentadas conforme necessário. Para aplicar uma edição, execute `/bmamissions reloaddialogos`. Se o arquivo for inválido, as falas carregadas continuam em uso. Nos balões, os códigos de cor do Minecraft podem ser incluídos no próprio texto, por exemplo `§e` para amarelo, `§c` para vermelho e `§r` para voltar à cor padrão; confira o contraste no jogo.

```json
{
  "visita.p03": "Olá! Use a máquina para curar sua equipe e o PC para guardar Pokémon.",
  "guia.p03": "Precisa cuidar da equipe? A máquina e o PC estão aqui.",
  "guia.p03.primeira_captura.repetida": "Sua equipe está pronta? Siga até a ponte para capturar um Pokémon selvagem.",
  "historia.rota_04": "Bia • Minha avó deixa uma lamparina acesa para quem sai treinar."
}
```

As chaves `visita.<guia>` alteram a fala da visita obrigatória. `descoberta.<missão>` altera a fala que acompanha uma descoberta. `proxima.<missão>` altera a orientação de uma visita fora de ordem. Para respostas de guias, use `guia.<id>`, `guia.<id>.primeira`, `guia.<id>.repetida`, `guia.<id>.<etapa>` ou `guia.<id>.<etapa>.primeira` e `.repetida`. A chave mais específica tem prioridade. Os treinadores que respondem após a vitória usam o mesmo formato com o prefixo `treinador` e o identificador do treinador. As narrativas usam `historia.<missão>`, e a última orientação do Faroleiro usa `tutorial.dungeon.concluido`. Os títulos e textos dos guias podem ser alterados com `tutorial.<id>.titulo`, `tutorial.<id>.licao1.titulo` e `tutorial.<id>.licao1.texto`, substituindo o número da lição. Para trocar o rótulo de um serviço oferecido pelo guia, use `opcao.<comando>`, substituindo espaços por sublinhados.

Um relato de vitória fica salvo até o jogador concluir a leitura. Se o treinador não estiver mais por perto, após cerca de 30 segundos o balão aparece identificado como “Relato de” esse personagem. Fechar sem concluir conserva o relato para uma próxima tentativa. Clientes antigos, sem suporte ao balão, continuam recebendo o texto pelo chat durante a transição.

As falas do próprio RCT durante batalhas e impedimentos ficam em `season/rotas/data/rctmod/dialogs/trainers/default.json`, dentro do datapack de rotas do servidor. Cada situação aceita uma lista de objetos `{"translatable": "fala em português"}`; o RCT escolhe uma das falas da lista. O texto é enviado como uma chave sem tradução, que o jogo mostra diretamente. Não troque `translatable` por `literal`: o renderizador de balões do RCT 0.19.2 não aceita esse campo. Para escrever o caractere `%`, use `%%`. O balão do RCT tem fundo claro: mantenha o texto escuro ou confira o contraste antes de usar códigos de cor. Atualize o datapack no servidor e use `/reload` para aplicar essas alterações.

## Navegação e validação

O servidor usa `config/bigminecraftaddons/porto.tsv` quando presente e recorre à malha do JAR na inicialização. Depois de alterar a malha externa, execute `/bmamissions reloadtrail` no servidor. Um arquivo inválido é rejeitado e a malha em uso continua ativa.

Mova um guia virtual com `/npc movehere <id>`. A trilha consulta a posição ao vivo no Essentials e leva o jogador à nova posição. O BigMonNPCs precisa incluir a integração de proximidade dinâmica para que a conversa e a visita acompanhem esse movimento. Atualize a malha do servidor se a obra criou novos pisos ou caminhos. O marcador do JourneyMap usa a posição enviada pelo servidor.

Clientes anteriores continuam usando a trilha e o `porto.tsv` locais. A partir da primeira atualização do cliente, mover guias e atualizar a malha no servidor dispensa redistribuição. A trilha nativa é enviada ao jogador que acompanha a missão e fica suspensa durante expedições.

Os destinos de descoberta têm uma entrada na rua e o ponto da conversa. O último trecho usa a colisão dos blocos carregados. Execute `python3 season/porto/validar.py` para conferir as entradas dos destinos e `python3 season/porto/limites.py` para conferir os destinos acessíveis antes da licença. Use `--fronteira` para apontar para o `porto.json` instalado quando ele diferir da fonte. O gerador `mapa.py` ainda usa uma vistoria anterior: não o use para regenerar a malha atual. Consulte [a auditoria](AUDITORIA.md) para atualizar a malha após alterações no mapa. O Mestre das Expedições na estação é separado do comandante. `mestre.console` registra sua criação.

Use `/home/pedro/.local/bin/codex-minecraft -- ./gradlew --no-daemon build` para testar os dois caminhos possíveis após Marina, a persistência das vitórias, os bloqueios de graduação e o quadro de missões. Confira no jogo com conta sem OP a orientação de rua, a ativação das lojas opcionais e a mudança do objetivo após cada entrada.
