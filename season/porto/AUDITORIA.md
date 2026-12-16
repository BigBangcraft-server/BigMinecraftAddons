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
