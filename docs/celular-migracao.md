# Migração para o celular

O celular apresenta páginas enviadas pelo servidor e painéis sincronizados com os mods integrados. A [API e a configuração](celular-api.md) descrevem como registrar páginas e ações.

## Capturas no Minecraft

- [Início com Pokémon](celular-inicio.png) e [início sem favorito](celular-sem-favorito.png). A primeira captura usa um Pokémon da equipe para testar a aparência. A configuração distribuída usa o favorito.
- [Profissões](celular-profissoes.png) e [editor de caixas](celular-editor.png) no painel em paisagem.

## Integrações

| Área | Estado atual |
| --- | --- |
| Abertura e página inicial | Item, tecla B e `/bmphone` abrem páginas do servidor quando o protocolo está disponível. O dashboard oferece retrato clicável, saldos, missão e atalhos. O atalho Central mantém as abas no painel horizontal com a mesma carcaça. |
| Conteúdo e recursos | Páginas JSON em arquivos separados, ações e provedores Java, condições por componente ou página, campos, progresso, Pokémon do Cobblemon, cores, ícones e papel de parede. A grade informativa possui negociação própria de capacidade. |
| Guias do Porto | Índice e lições tentam usar o celular, com textos quebrados em linhas e paginação. A conclusão continua persistida e abre o serviço correspondente; clientes sem suporte conservam o menu anterior. |
| Perfil e conquistas | Perfil, escolha de favorito e conquistas tentam usar o celular; o favorito também aparece em um retrato do Cobblemon. Perfis com moldura ou fundo personalizados usam o painel sincronizado do celular para exibir o avatar com esses efeitos. |
| Grupos e avisos | Diretório, criação, convite e administração de grupos, caixa de avisos e preferências tentam usar o celular. Consultas assíncronas do PokéMarket verificam se a página de origem continua aberta. |
| Calendário, pesquisas e temporadas | As páginas tentam usar o celular, com contagem regressiva do calendário atualizada pelo servidor. As recompensas continuam sujeitas às validações existentes; estágios em destaque recebem uma estrela. |
| Menus do Essentials | O adaptador Fabric apresenta menus configuráveis de leitura e navegação, profissões, kits e editores de caixas e trabalhos no painel sincronizado. A sessão do Essentials continua responsável por permissões, cliques e paginação. Inventários reais, edição direta de recompensas e gestos especiais como descarte ou clique com Shift conservam a tela nativa. |
| Banco do Essentials | Início, seleção de valor, formulário, cotação, confirmação, histórico e recibo usam o celular quando disponível. O banco mantém o diário e as validações originais no servidor. |
| Ginásios e ranked | Páginas de `Menus.Page` tentam usar o celular. Páginas que não cabem nos limites conservam a apresentação anterior; o editor expõe a remoção como segunda ação e usa formulários para os campos de texto e prêmios. |
| Expedições | Catálogo, fila, entrada, chaves, contratos, loja, confirmação de compra, diário, cuidados, provisões, resumo, saque virtual, monitoramento e editor usam o celular quando compatíveis. Ações verificam a conta, a versão das regras, a sessão e a fase. A retirada de itens mantém o painel sincronizado de resgates. |
| Bingo do BigBangEventos | Cartela em grade, entrada e saída da arena usam o celular em clientes compatíveis. O módulo conserva o menu anterior e o cofre de inventário próprio. |
| Safári | Regiões, ingresso, recordes e controles da expedição tentam usar o celular, com saída e lançamento destacados durante a visita. Sem o Addons ou se a página exceder o protocolo, o menu original continua disponível. |
| Terrenos | Página principal, membros, flags, convites recebidos e enviados e terrenos de amigos tentam usar o celular. A promoção de um membro foi confirmada no celular e no banco de dados; rebaixamento, remoção e transferência ainda precisam de testes visuais específicos. O envio, a recusa de duplicatas e o cancelamento de convites foram verificados com dois jogadores em um mundo temporário. As flags verificam o cargo e os valores ainda atuais; alterações sensíveis para visitantes pedem confirmação. O aceite e o teleporte passam novamente pelos serviços originais. A seleção de bioma, expansão, exclusão, gestão de chunks e painel administrativo também oferecem navegação pelo celular. O preço é conferido de novo na expansão. Em mundo temporário, verificamos a escolha de bioma, o painel de chunks e o percurso de expansão até a cotação, sem efetivar a compra. Ao fechar um painel nativo aberto pela página principal, o celular pode retornar se a sessão e a permissão continuarem válidas. |
| Professor Carvalho | Os controles principais do radar e HUD tentam usar o celular; o menu vanilla permanece como alternativa. |
| Torneios de duplas | A seleção obrigatória de quatro Pokémon tenta usar o celular, mantém o prazo e respeita a visibilidade do adversário. O menu de baú continua como alternativa. Dois jogadores confirmaram suas escolhas em um teste local. |
| EasyVip | Páginas públicas usam cartões. Contato, pedidos e pagamentos usam o painel compacto do celular com o protocolo privado original. Prévia de itens e temporizadores usam o painel sincronizado em paisagem. O JSON público não contém e-mail, links de pagamento ou QR. |
| Versão do modpack | O exportador prepara manifestos para cliente e servidor. Uma geração local dos três formatos conferiu os manifestos e o JAR do Addons; a instalação por cada launcher ainda precisa de homologação. A conferência só é ativada após instalar o manifesto no servidor conforme o README da distribuição. |

A homologação de todos os fluxos e permissões continua pendente, incluindo as telas privadas com a loja real. O [dashboard revisado](celular-inicio.png), o item nas duas mãos, a aparência em terceira pessoa e o movimento reduzido foram observados no cliente do jogo. Trocar de item, abrir o inventário ou morrer durante a abertura não sobrepôs a tela seguinte; um teste com atraso artificial também verificou que uma resposta tardia não substitui o inventário aberto. Ainda faltam testes abrangentes com latência, escalas e animação em terceira pessoa. Um teste local com dois jogadores verificou saldos, Pokémon e navegação independentes; outro conferiu aceite e revogação de convites de terreno. Isso não substitui a homologação dos demais fluxos em partidas simultâneas. Também falta publicar uma versão do modpack. Sem o Addons, cada mod mantém sua interface de origem.

Os testes locais usam mundos temporários. Eles não atualizam o servidor nem publicam arquivos de distribuição.

## Atualização de uma instalação existente

Distribua juntos servidor e cliente com suporte ao tema `trainer`. O modelo de página inicial está em [default.json](../src/main/resources/assets/bigminecraftaddons/phone/default.json). Mescle as opções desejadas em `config/bigminecraftaddons/phone.json` e execute `/bmphone validate` e `/bmphone reload`. Os arquivos de tema já existentes em `config/bigminecraftaddons/menus/` são preservados. Para adotar a nova aparência nos painéis sincronizados, use `"theme": "trainer"` e `"accent": "#28DDF4"` nos arquivos personalizados. O EasyVip usa `config/easyvip/vip-menus.json` e valida o tema com `/easyvip menus validate` antes de `/easyvip menus reload`.
