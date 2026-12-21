# Caminho e nomes do Porto no JourneyMap

A extensão desenha o caminho da visita ao Centro Pokémon (`porto_p03`) no mapa de tela cheia, aberto por J na configuração padrão. Os nomes Praça dos Sinos, Laboratório da Maré, Centro Pokémon, Mercado, Estação de Expedições, Farol e Ginásio de Água ficam no mapa, mesmo sem uma missão fixada. O minimapa conserva o ! existente.

O servidor resolve as posições pelo serviço de NPCs do Essentials, o mesmo usado pelo !. Lugares cujo NPC não está disponível não recebem uma posição inventada. A rota segue a malha `config/bigminecraftaddons/porto.tsv` (ou a versão embutida) e usa a busca de colisão nos trechos interiores. Atualizar a malha ou mover um NPC repercute nos próximos dados enviados ao cliente. A renderização independe da opção Partículas.

Somente o objetivo pendente e acompanhado `porto_p03` recebe o caminho nesta primeira versão. Concluir, desafixar ou suspender a orientação remove a linha junto do foco; sair do mundo ou trocar de dimensão limpa as sobreposições. Os rótulos não criam waypoints permanentes nos arquivos do usuário. Farol e Estação têm deslocamentos de texto diferentes para reduzir sobreposição.

## Compatibilidade e instalação

É uma alteração no BigMinecraftAddons, sem mod adicional obrigatório. A visualização nova requer atualizar o addon **no cliente e no servidor**, mantendo JourneyMap 6.0.11 / API 2.0.0-1.21.1 já suportados pelo pack. O servidor verifica suporte ao novo pacote antes de enviá-lo. Clientes antigos conservam o protocolo anterior do ! e da trilha; clientes novos em servidor antigo não recebem os rótulos novos.

O pacote `missions/map_guide_v1` é adicional, limitado a 1.100 pontos e 16 lugares. Há no máximo uma atualização de mapa por três segundos e dados idênticos não são reenviados, salvo solicitação de ressincronização ao mudar de mundo ou seleção. A busca compartilha o cache da malha; trechos retos são agrupados em faixas, sem unir pontos desconectados através de edifícios. O desenho não interfere com o radar de Pokémon, actionbar, prêmios ou opções globais.

Esta mudança exige reiniciar os processos que carregam o addon. Os comandos de reload de JSON não carregam classes novas. Antes de instalar, salvar o JAR atual do servidor e do perfil do cliente, conferir hashes e integrar sobre a versão de produção: o artefato do worktree isolado não incorpora alterações não commitadas de outras sessões. Rollback é restaurar os JARs anteriores e reiniciar em janela autorizada; não modifica progresso nem esquema de persistência.

Nenhuma instalação, publicação ou reinício em produção foi realizado por esta tarefa.

## Validação

- Gradle Wrapper `build`: compilação dedicada/cliente e testes, incluindo round-trip e limites do pacote novo, percurso inteiro com desvio, ausência de atalhos através de lacunas e preservação do horizonte de partículas.
- A malha embutida conecta o laboratório em 2146/68/-2228 à enfermeira em 2011/68/-2279 por 187 pontos contíguos. É validação do grafo, não prova das colisões atuais de produção.
- O teste visual foi tentado com a conta PortoMapQA em um mundo plano sintético e dados injetados por uma fixture local, mas **não foi concluído nem aprovado**. O cliente completo encontrou falta de heap na primeira tentativa e inicialização muito lenta sob o limite de memória na repetição; o teste foi encerrado. Um harness reduzido também falhou nas interfaces de modelo que o Loom injeta para o Cobblemon. Não houve confirmação visual da linha, dos rótulos, das partículas mínimas/ativas nem da limpeza ao concluir. Scripts e classes QA não fazem parte do JAR entregue.
- Fica pendente o teste end-to-end no backend e no perfil real, com memória disponível suficiente. O JAR é candidato de desenvolvimento, não release pronta para publicação.
- A cópia dos arquivos de região de produção para homologação foi recusada pela revisão automática por falta de autorização explícita para a transferência de dados privados. Não foi contornada. Conferência end-to-end no Porto real permanece pendente antes de publicar.
