# BigMonCraft · trajes.8 · integração de cliente

**Candidato para a sessão original de distribuição.** Não foi publicado por esta sessão. O checkout de Pedro continua em 1628221. A integração foi reconstruída em cópia separada de 85d9e1526f97f08ea913a1ce4ae566500212038f com o patch conciliado aplicado uma única vez. Não combinar com o mbox da entrega anterior. Os oito commits originais continuam no checkout local. Aplique apenas a série atual sobre a base indicada e revalide se a referência avançar.

| Item | Identificação |
|---|---|
| Base binária de cliente | vitrine.5 · referência 1910658/10773754 |
| SHA-256 de origem | 3423f6e234a691f14c39849ec96f50ad0dcdfb77becd6127081f2a577a3dbf8d |
| Versão de cliente | 0.8.23+porto.p4.g1.a1.gin1.luzes1.vitrine.5.trajes.8 |
| SHA-256 do candidato | 759b26241733ff5b06c6701e4a6d86f91c97993ee80218430c2a08f269915ae9 |
| SHA-256 do pacote de arte | ee6b368ca4d93684bb2673b0a719c9337a7e15f1ba64fea4c7d1ac04c0cd281b |

## Compatibilidade

A referência do código usa 0.8.22+galeria.2.votes.4. A votação é atualização separada de servidor. O JAR de cliente usa os bytes do vitrine.5 identificado no processo de votação. Mantém os recursos, classes, inicializadores e mixins da base. A composição altera os dois manifestos, adiciona seis classes e incorpora o pacote de trajes. As classes de teste estão excluídas. Não usar o build completo 0.8.22 como substituto do cliente ou do servidor.

A versão de vitrine.5 já ocupava 63 caracteres. O formato compacto preserva Porto, pódio 4, gemas 1, asas 1, ginásio 1, luzes 1 e vitrine 5. PackCheckPackets e PackRules limitam os campos a 64 caracteres. Quando a checagem for exigida, sincronizar o valor exato de required_mods.bigminecraftaddons com o campo version do JAR na mesma janela. O número público do modpack é definido pela sessão original. Não publicar os candidatos antigos trajes.5, trajes.6 ou trajes.7. Não somar outro ZIP de trajes ao pacote embutido.

## Passagem para homologação

1. Conferir SHA256SUMS e provas/compilacao.json na galeria. O relatório de arte e o CSV de fontes registram as escolhas de roupa e a procedência.
2. Com a base conjunta definida, verificar a conexão de uma conta comum ao servidor de homologação, sem OP. No Porto, conferir os perfis virtuais que o Essentials realmente envia. Testar a guia Lia, a treinadora Lia, Bia, Naira, a Coroa com defensor ativo e a Torre com perfil real autorizado. Comparar em cliente com os pacotes e a ordem efetivos. O identificador não deve substituir a aparência do jogador.
3. Conferir diálogo, desafio, derrota, recompensa e progressão sem manipular inventário ou conta de terceiros. Revalidar o Farol nos quatro níveis. A sonda de laboratório só verifica resolução de recursos, renderização e seleção de perfil.
4. Somente a sessão dona da publicação deve promover os artefatos aos canais oficiais, conferir os hashes baixados e manter a reversão conjunta dos manifestos. CurseForge permanece com a sessão original e exige referência aprovada própria para este novo JAR. O ID de vitrine.5 identifica exclusivamente a base. Não criar perfil adicional.
