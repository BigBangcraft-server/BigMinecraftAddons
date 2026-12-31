# BigMonCraft · trajes.9 · integração de cliente

Candidato de laboratório sobre a vitrine.6. O launcher público ainda contém a base sem os trajes. Nenhuma publicação, troca de servidor ou atualização do perfil do Pedro foi feita nesta etapa. Os candidatos até trajes.8 ficam retirados da fila. A série integracao.mbox é única e deve ser aplicada somente uma vez na base abaixo.

| Item | Identificação |
|---|---|
| origin/main verificada em 31/12/2026 às 14h04 BRT | a5ac1719ba93bf005688654440111174ac9f1dc7 |
| Manifesto HTTPS do launcher conferido às 14h05 BRT | 711ad36d6591fa9ad96964e4decf064537604833056b8bdf480ad3e84420f615 |
| SHA-256 da vitrine.6 publicado | e6d699d7e15846843f88237e1d6d46b7aa766b5fbb661460c5a7e66e2e23c926 |
| Versão candidata do cliente | 0.8.23+porto.p4.g1.a1.gin1.luzes1.vitrine.6.trajes.9 |
| SHA-256 do candidato em duas montagens | 5a2447d2a3420bf190ff9b84655d6445709f69e088f2fee469e936ad8c5c102a |
| SHA-256 do pacote de arte | ee6b368ca4d93684bb2673b0a719c9337a7e15f1ba64fea4c7d1ac04c0cd281b |

## Integração

A série entrou sem conflito em uma worktree limpa. Permanecem os oito commits do checkout original, as mudanças de votação e os ajustes de mochila, asas e coleção. As cinco classes principais Mochilas, GemGalleryScreen, FittingClient, FittingScreen e WingLayer e suas 11 internas estão idênticas à vitrine.6. Consulte preservados.sha256. A conferência de todos os arquivos da base no novo JAR permite diferenças somente em fabric.mod.json e bigminecraftaddons.client.mixins.json. Foram adicionadas seis classes de cliente e o pacote embutido. As sondas não entram na entrega. O build completo 0.8.22 do repositório é intermediário.

A versão compacta cabe no limite de 64 caracteres do protocolo. Os 260 testes passaram. O relatório CONEXAO.md descreve a batalha e os limites da validação. Os registros da galeria são recursos, funções e variantes, sem inferência de presença simultânea em produção.

## Antes de promover

1. Conferir SHA256SUMS, origin/main e o módulo do launcher. Se os refinamentos de HUD e descrições ou outras mudanças chegarem, reconciliar primeiro e repetir a homologação. Jamais rebaixar o cliente ou forçar push.
2. A sessão original deve validar a conexão em ambiente dedicado com conta comum, pacote efetivo e regras de versão. Quando exigida, sincronizar required_mods.bigminecraftaddons. Conferir progressão, menus, recompensas, Coroa dinâmica e Torre, preservando contas. Não colocar o JAR cliente no servidor nem duplicar a arte embutida com outro ZIP.
3. A publicação e a confirmação de download ficam com a sessão original. Os IDs 10773754 e 10776396 representam bases anteriores. O modpack 1.0.27 arquivo 10775819 refere vitrine.5. O candidato precisa de ID próprio aprovado no projeto 1910658. Rodar check_channels.py com diretório de release, JAR e --cf-file do candidato. Preservar manifestos e JAR prévios para retorno coordenado.
