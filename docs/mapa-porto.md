# Caminho e nomes do Porto no JourneyMap

A extensão desenha os caminhos da visita ao Centro Pokémon (`porto_p03`) e do desafio do Vigia da Ponte (`treino_lago`) no mapa de tela cheia, aberto por J na configuração padrão. Os nomes Praça dos Sinos, Laboratório da Maré, Centro Pokémon, Mercado, Estação de Expedições, Farol, Ginásio de Água e Vigia da Ponte ficam no mapa, mesmo sem uma missão fixada. O minimapa conserva o ! existente.

O servidor resolve os locais de serviços pelo cadastro de NPCs do Essentials, o mesmo usado pelo !. O Vigia usa o destino da missão na malha, conferido com a entidade e o cadastro da campanha. Lugares cujo NPC não está disponível não recebem uma posição inventada. A rota segue a malha `config/bigminecraftaddons/porto.tsv` (ou a versão embutida) e usa a busca de colisão nos trechos interiores. Atualizar a malha ou mover um NPC repercute nos próximos dados enviados ao cliente. A renderização independe da opção Partículas.

Os objetivos pendentes e acompanhados `porto_p03` e `treino_lago` recebem o caminho. O Vigia da Ponte também recebe um nome fixo no mapa, mesmo fora dessa etapa; sua posição vem do destino `treino_lago` na malha do servidor, o mesmo usado pelo ! e pela trilha. O cadastro da campanha e a entidade em produção foram conferidos em 2072.5/68/-2310.5 (bloco 2072/68/-2311). Concluir, desafixar ou suspender a orientação remove a linha junto do foco; sair do mundo ou trocar de dimensão limpa as sobreposições. Os rótulos não criam waypoints permanentes nos arquivos do usuário. Farol e Estação têm deslocamentos de texto diferentes para reduzir sobreposição; o Vigia também usa uma posição de texto diferente do Ginásio de Água vizinho.

## Compatibilidade e instalação

É uma alteração no BigMinecraftAddons, sem mod adicional obrigatório. A visualização nova requer atualizar o addon **no cliente e no servidor**, mantendo JourneyMap 6.0.11 / API 2.0.0-1.21.1 já suportados pelo pack. O servidor verifica suporte ao novo pacote antes de enviá-lo. Clientes antigos conservam o protocolo anterior do ! e da trilha; clientes novos em servidor antigo não recebem os rótulos novos.

O pacote `missions/map_guide_v1` é adicional, limitado a 1.100 pontos e 16 lugares. Há no máximo uma atualização de mapa por três segundos e dados idênticos não são reenviados, salvo solicitação de ressincronização ao mudar de mundo ou seleção. A busca compartilha o cache da malha; trechos retos são agrupados em faixas, sem unir pontos desconectados através de edifícios. O desenho não interfere com o radar de Pokémon, actionbar, prêmios ou opções globais.

Esta mudança exige reiniciar os processos que carregam o addon. Os comandos de reload de JSON não carregam classes novas. Antes de instalar, salvar o JAR atual do servidor e do perfil do cliente, conferir hashes e integrar sobre a versão de produção: o artefato do worktree isolado não incorpora alterações não commitadas de outras sessões. Rollback é restaurar os JARs anteriores e reiniciar em janela autorizada; não modifica progresso nem esquema de persistência.

A versão 0.8.7-map.2 foi instalada no backend e no perfil CurseForge BigMonCraft - O inicio em 21/12/2026, após aviso de dois minutos, salvamento e reinício. O servidor confirmou a versão, MySQL READY, 173 missões fixas, 18 modelos de diárias e diálogos válidos; o protocolo Minecraft respondeu. Foram preservados os recursos e correções existentes, substituindo somente as classes pertinentes sobre os JARs instalados. O pacote público do modpack não foi publicado.

O backup do servidor está em `ops/mapa-porto-20261221-2118/anterior` e inclui o JAR e os textos. Os modelos `season/porto/missions.json` e `dialogos.json` incorporam as nove orientações instaladas: Sineiro, Laboratório e Centro Pokémon, com nome, direção conferida, J/!, trilha como apoio e dicas recuperáveis. Não há detecção de partículas pelo servidor, bloqueio de progresso ou mensagens periódicas novas.

## Validação

- Gradle Wrapper `build`: compilação dedicada/cliente e testes, incluindo round-trip e limites do pacote novo, percurso inteiro com desvio, ausência de atalhos através de lacunas e preservação do horizonte de partículas.
- A malha embutida conecta o laboratório em 2146/68/-2228 à enfermeira em 2011/68/-2279 por 187 pontos contíguos. É validação do grafo, não prova das colisões atuais de produção.
- Renderização conferida no cliente com Cobblemon e JourneyMap 6.0.11, abrindo J no perfil PortoMapQA e mundo plano sintético: sete rótulos, caminho azul com Partículas Mínimas e Todas, remoção da linha ao retirar o foco e limpeza dos rótulos quando os dados são removidos.
- A fixture injeta MapGuide e foco na mesma classe PortoMapOverlay usada no addon. Não testa o recebimento desses dados do backend nem a caminhada, colisões, balões ou B → Jornada no Porto real. Raid Dens, opcional para esta integração, foi excluído desse teste após falhar na própria inicialização do laboratório. A fixture e os mundos de teste ficam fora do JAR e do Git.
- O fluxo completo com uma conta pelo proxy e a missão no mundo real continua pendente. Inicialização e configurações de produção foram verificadas separadamente; não equivalem à aprovação desse fluxo.

A inclusão do Vigia requer atualizar o addon no servidor e no cliente: o protocolo de mapa continua o mesmo, mas o cliente antigo limita a linha ao Centro Pokémon. O nome do Vigia é persistente no mapa; a linha depende da missão pendente estar acompanhada.

## Atualização do Vigia (0.8.9)

O servidor e o perfil CurseForge receberam o JAR em disco para o próximo reinício, com backup, em 22/12/2026. Nenhum processo foi reiniciado ou fechado nesta atualização. A substituição foi atômica, preservando o nome do arquivo já aberto pelo processo; a versão interna do JAR é 0.8.9. Portanto, a versão em execução continua a anterior até reiniciar.

A inclusão passou em 188 testes e iniciou/parou corretamente com Cobblemon em `runServer` num mundo local isolado (Raid Dens opcional excluído do laboratório). A malha liga o Centro à aproximação do Vigia por 129 pontos contíguos. O teste verifica que rótulo e rota usam o mesmo destino do !, além da ocultação da linha ao mudar ou remover o foco e quando o destino recebido está desatualizado. A visualização dessa ampliação no perfil pessoal e o fluxo completo em produção aguardam o próximo reinício.
