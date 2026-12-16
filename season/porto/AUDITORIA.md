# Auditoria das rotas do Porto

Conferência de 16/12/2026 no mundo principal do BigMonCraft. O arquivo porto.tsv tem SHA-256 `5a440ef48744f5117eaf11076aaffab7c206723431d1ab8d880ad7687fa96b7c`.

## O que foi conferido

- Li as coordenadas vigentes de config/bigmonnpcs/guias.json, o cadastro dos 16 duelos em datapacks/rotas/data/bigminecraftaddons/journey/route.json e os blocos salvos em world/region. A verificação de piso cobriu as 30.463 posições do arquivo final. Todas têm piso sem terra, grama ou água e dois blocos de ar para o jogador. As escadas usam a altura da face superior.
- Cada um dos 42 alvos tem uma posição de aproximação a no máximo um bloco do destino. Assim o marcador fica sobre o NPC, enquanto as partículas terminam ao lado dele. Os interiores agora fazem parte do grafo. A conversa inicial aponta para a guia e a etapa de captura aponta para a entrada da ponte. A abertura do menu e a escolha de parceiro dispensam deslocamento.
- A busca começa no destino e percorre os vizinhos na ordem norte, sul, leste e oeste. Cada trecho foi calculado da posição onde o jogador terminou o anterior. Os seis ginásios oficiais são alcançados sem cruzar o bloco de spawn. Água → Planta mede 236 blocos. Em partes avançadas, a praça pode ser atravessada no trajeto entre vilas opostas.
- A vistoria antiga usava ruas cobertas por grama depois das mudanças de terreno. Recoloquei na malha duas pontes da Serra nos pisos reais. Em simulação, Rocha → Elétrico passou de 1.463 para 235 blocos, e Elétrico → Fantasma de 526 para 278 blocos.
- São verificações do NBT, das coordenadas e da busca. O funcionamento das interações e a renderização das partículas exigem testes no cliente.

## Repetir os testes

Execute `python3 validar.py` nesta pasta para verificar o catálogo e imprimir os 27 trechos da sequência de campanha. A validação inclui limites de distância para detectar novas desconexões que provoquem desvios longos.

Para reconstruir o arquivo com `python3 mapa.py`, mantenha a vistoria de altura no caminho indicado em ORIGINAL. Aplique as exclusões antigas em bloqueios.tsv antes de incorporar os pisos medidos de ponte.tsv, serra.tsv e interiores.tsv e as correções finais de escadas.tsv. Em destinos.tsv, cada linha contém o ID, X/Z de aproximação e X/Y/Z do alvo. Um ponto antes excluído pode voltar a ser válido em uma nova altura.

Se houver mudança no mapa, confira as colunas do mundo novamente e atualize esses dados antes de publicar. Recompile o cliente se o arquivo estiver embutido e distribua a mesma cópia em config/bigminecraftaddons/porto.tsv.

## Verificação integrada de 16/12/2026

Um cliente Fabric de teste entrou com personagem novo em um servidor local e cópia dos quarteirões do Porto. Os deslocamentos entre os pontos de teste foram acelerados por teleporte. O teste usou cliques reais e confirmou 12 pagamentos únicos, inclusive as 16 Poké Bolas, visita fora de ordem, reconexão, escolha do inicial, pausa e retomada da trilha e resgate da captura. A seleção do parceiro com M e a abertura da Central com B foram conferidas com os atalhos da instância CurseForge. O celular também abre a Central.

A captura de um Magikarp colocado para o teste entregou o cartão e iluminou o Vigia. Para validar transições sem medir o balanceamento, os níveis e golpes da equipe foram ajustados no laboratório. Após vencer Vigia e Marina, a indicação passou para Iara. O guia de Água confirmou a insígnia. O clique em Marina orientou sobre Iara e agachar e clicar abriu a revanche. Após vencer Iara, Marina passou a indicar Bento. O mapa exibiu uma exclamação no novo destino. As demais lutas foram cobertas pela validação de sequência e diálogos, sem batalha manual.

O primeiro teste sem datapacks de compatibilidade caiu ao processar o MoLang da vitória. Repetir com o pacote compat do servidor resolveu. Em produção, o utilitário de console jornada_mapa 1.0.0 declara a dependência exata de BigBangGyms 0.4.0. No Fabric Loader, config/fabric_loader_dependencies.json substitui a seção depends de jornada_mapa pela lista original com apenas bigbanggyms atualizado para 0.4.1. Rever essa regra ao trocar qualquer dos dois JARs. A verificação jmapa verificar passou com 87 pontos e 4 chunks de quadras. O servidor confirmou 88 guias e o catálogo com 114 missões fixas e 18 modelos de diárias.
