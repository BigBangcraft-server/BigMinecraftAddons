# Radar da Pokédex no JourneyMap

O radar faz parte do Big Minecraft Addons. Para o cliente, use o JourneyMap 6.0.11 para Fabric e a API já incluída nele. O servidor dedicado não precisa do JourneyMap.

Os 2.945 PNGs do [Maxi’s JourneyMap Cobblemon Minimap Icons, Pixel U11](https://www.curseforge.com/minecraft/texture-packs/journeymap-cobblemon-icons/files/7787657), de Maxitotito (Maxii_x3), estão no próprio JAR. O Addons usa o caminho interno `bigminecraftaddons:textures/radar/maxi`. Não instale o ZIP do Maxi no perfil. Os créditos e a [licença publicada](https://www.curseforge.com/minecraft/texture-packs/journeymap-cobblemon-icons/license) acompanham os recursos em `assets/bigminecraftaddons/textures/radar/license-maxi.txt`.

A compilação expande o arquivo-fonte `src/client/radar/maxi-pixel-u11.zip` durante `processClientResources`. Não há downloads de arte em tempo de execução. A primeira consulta indexa os nomes. O cliente só decodifica cada imagem selecionada quando necessário e descarta o cache ao recarregar recursos.

No minimapa e no mapa aberto, os contatos que o JourneyMap envia ao radar seguem a Pokédex de cada jogador.

| Registro | Exibição |
|---|---|
| Sem registro | Interrogação |
| Visto ao escanear ou obtido | Imagem representativa da espécie |
| Sem arte compatível | Interrogação |
| Bloqueado por evento | Nenhum símbolo |

O contato no mapa não concede registro. Os sinais próprios não têm nomes, dicas de identidade ou distinção de shiny. O Addons escolhe uma arte por número nacional, inclusive para arquivos cujos nomes têm hífen, formas ou pastas aninhadas. O maior lado visível da espécie tem como referência 12 pixels de interface. A interrogação usa 8. A escala é limitada entre 1,5 e 3. Para atualizar o índice de imagens, use F3 + T.

## Administração

Instale o Addons atualizado no cliente e no servidor. Os comandos abaixo exigem nível de permissão 2. Valem para todos os jogadores e dimensões. As restrições duram de 1 a 1.440 minutos de relógio, sem persistência após reiniciar o servidor.

| Comando | Efeito |
|---|---|
| `/bmaradar status` | Mostra a regra atual e as espécies protegidas |
| `/bmaradar ocultar pikachu 30` | Protege Pikachu por 30 minutos, inclusive de quem já o registrou |
| `/bmaradar liberar pikachu` | Retira apenas a proteção de Pikachu |
| `/bmaradar bloquear 10` | Remove por 10 minutos todos os contatos de Pokémon |
| `/bmaradar dex` | Encerra todas as restrições e volta à Pokédex |

Repetir um bloqueio preserva o prazo mais longo. A proteção geral prevalece sobre liberações individuais. O servidor só avalia as entidades que o Fabric já rastreia para aquele jogador. Ao mudar a lista permitida, envia os UUIDs dos contatos identificados e anônimos. O cliente não recebe uma lista de espécies secretas. A consulta ocorre a cada dez ticks e após os comandos. Até 4.096 contatos por jogador podem integrar uma atualização. A opção de mostrar nomes no JourneyMap e o pacote visual não substituem o filtro.

Em servidores antigos sem o protocolo, o cliente consulta o progresso da Pokédex já sincronizada pelo Cobblemon. Os comandos adicionais dependem da atualização do servidor. As restrições são específicas desta integração do JourneyMap. Não bloqueiam clientes modificados, outros mapas ou buscas do PokéFinder do CobbleNav. O servidor continua enviando os Pokémon visíveis no mundo.
