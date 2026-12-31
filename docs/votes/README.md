# BigMonCraft · Votação confirmada

O módulo roda no BigMinecraftAddons do dedicado Fabric 1.21.1. O Velocity continua sendo a entrada dos jogadores. Com o módulo ativo, `/vote` abre o menu de votos confirmados, disponibilidade por site e prêmios guardados. O botão do site envia seu link ao chat. A Jornada oferece o mesmo menu em **Prêmios → Votação e prêmios**. O baú e `/vote resgatar` retiram um prêmio por vez.

O jogador precisa entrar pelo fluxo autenticado uma vez após a ativação para vincular seu nome atual ao UUID. Depois pode votar offline. O login avisa quando um site estiver disponível ou houver pendências, com um aviso a cada 20 minutos por UUID. Durante a sessão, o aviso sai quando a janela do site termina.

## Menu em modo de consulta

Para revisar o menu em jogo, copie o [perfil de consulta](votes.menu-only.json) para `config/bigbangvotes/votes.json` ou use `menuOnly: true`, com `enabled: false` e cada entrada de `sites` com `enabled: false`. Esse modo requer o mesmo login autenticado pelo proxy. `/vote` (ou `/votar`) e o atalho de Prêmios na Jornada abrem a tela com os provedores indisponíveis, o total e as pendências reais eventualmente gravadas para o jogador. Se ainda não houver histórico, os totais são zero.

O modo de consulta não inicia o receptor, não carrega tokens, não monta links de voto, não mostra cronômetros de elegibilidade e não permite resgates. `/vote resgatar` e `/votar resgatar` ficam indisponíveis. O registro existente é lido sem abrir o gravador. Se o módulo ou qualquer provedor estiver ativo na configuração, o modo de consulta é recusado. Os perfis sem `menuOnly` continuam com o comportamento anterior.

## Links e resgate pelo Minecraft-MP

O [perfil de links](votes.links.json) mantém `menuOnly: true`, `publicLinks: true` e o receptor e os quatro sites Votifier desligados. /vote e /votar oferecem os links oficiais e prazos informativos. A elegibilidade é verificada no próprio site.

Para habilitar o resgate do Minecraft-MP 369045, prepare `minecraftMpApi: true` e instale a chave daquela ficha em `config/bigbangvotes/tokens/minecraftmp-api.secret`, arquivo regular do usuário do jogo com modo 0600. O jogador entra pelo login real e usa `/votar resgatar` ou o baú do menu. Para combinar API e Votifier, use `enabled: true`, `menuOnly: false` e `publicLinks: true`, mantenha a entrada `minecraftmp` com Votifier desativado e habilite pelo menos um outro site com token próprio e teste distinguível. O modo de consulta sem listener continua usando `menuOnly: true`. Use o testador do Minecraft-MP em uma ficha isolada, pois seu teste oficial também pode alimentar a API. Configure os pesos nas entradas `rewards`. Os sites sem receptor validado ficam com links e sem premiação.

O piloto faz somente GET por HTTPS. Exige status 1 e um registro pendente no feed para o nick autenticado. O valor bruto identifica a ocorrência e não é usado como horário. A janela local móvel de 24 horas após o recibo é conservadora, inclusive perto da virada diária. Um segundo voto legítimo dentro desse intervalo pode precisar aguardar e expirar na API. Um mesmo registro não paga novamente depois da janela. O feed pode atrasar até três minutos. Sem prova consistente, peça nova consulta em jogo, sem outro voto.

O recibo e o item escolhido são gravados antes da entrega. Inventário cheio e interrupções retomam o mesmo recibo. O piloto não abre porta e não usa o POST de resgate do site. Preserve o ledger e o playerdata juntos. Para pausar, desative `minecraftMpApi` e mantenha os links.

### Avisos em jogo

Os sites com integração ativa indicam no menu e no link que um voto confirmado dá recompensa. O callback Votifier avisa o jogador depois de gravar o voto. Se a entrega estiver pendente quando ele entrar, o aviso de login oferece o atalho `/votar resgatar`. O Minecraft-MP confirma o voto durante a consulta de resgate. Os demais links indicam que o site está sem recompensa no servidor. O anúncio global sai depois da entrega e do registro do resgate: “O jogador %player% acabou de votar no servidor e ganhou uma recompensa! Use /votar.” O comando no anúncio é clicável.

## Integração no Porto HML26

O servidor HML26 usa um JAR composto a partir do Porto, com classes de compatibilidade que o JAR genérico não contém. Use `tools/compose_porto_hml26_menu.py` para aplicar o delta de consulta sobre o servidor HML26 exato, com o Votes.3 de origem e o build de menu Votes.4 já verificados. O script confere os quatro insumos por SHA-256, reaplica somente as classes alteradas pela consulta e verifica que o cliente HML26 permanece byte a byte igual.

Para integrar o alias ao Porto de consulta, `tools/compose_porto_hml26_votar.py` prepara o Votes.5 usando o Porto Votes.4, o JAR genérico verificado usado como referência, o build remapeado do commit do alias e o cliente congelado. A receita aceita somente a alteração em `Votes.class` e atualiza a versão do servidor. Na janela do HML26, o Gyms continua no pin 0.5.5.

Instale o servidor composto apenas em conjunto com o Skills repinado ao novo SHA-256 do Porto. O verificador do HML26 valida versão e hash dos artefatos na inicialização. A reversão também troca os dois JARs em conjunto. O cliente HML26 mantém o mesmo JAR.

## Provedores publicados

O [perfil](votes.example.json) mantém todos em OFF desde a entrega.

| Lista e links | Intervalo | Verificação pendente para ativar |
| --- | --- | --- |
| MineVotes · [listagem](https://minevotes.com/server/bigbangcraft/) · [voto](https://minevotes.com/server/bigbangcraft/vote/) | 8 horas corridas | Serviço oficial `minevotes.com` e opção V2 confirmados. Falta identificar o marcador de teste do payload assinado. [Política do prazo](https://minevotes.com/about/) · [Formulário Votifier](https://minevotes.com/add/) |
| Minecraft-MP · [listagem](https://minecraft-mp.com/server-s369045) · [voto](https://minecraft-mp.com/server/369045/vote/) | Um voto por dia de calendário. Fuso e virada aguardam confirmação. | O painel de proprietário mostra V1 e V2. O serviço assinado e o marcador de teste aguardam confirmação. A API de resgate consulta as últimas 24 horas. A janela da API não informa a próxima elegibilidade. [Regra do calendário](https://minecraft-mp.com/blog/75/vote-system-updated/) · [API](https://minecraft-mp.com/help/api/) |
| MinecraftServers.org · [listagem](https://minecraftservers.org/server/698369) · [voto](https://minecraftservers.org/vote/698369) | Um voto por servidor por dia, com virada às 00h UTC (21h do dia anterior em Brasília no fuso atual). Limite de três servidores distintos na lista por dia. | V1 e V2 documentados. O serviço assinado e o marcador de teste aguardam confirmação. [FAQ do provedor](https://minecraftservers.org/help) |
| ceu.gg · [comunidade](https://www.ceu.gg/c/bigmoncraft) · [voto](https://www.ceu.gg/c/bigmoncraft/vote) | Uma vez a cada 24 horas por conta em cada comunidade | V1 e V2 documentados. O testador oficial fica fora do ranking e não dá prêmio no fluxo do provedor. O serviço e o marcador no pacote assinado ainda precisam ser identificados. [Lista de servidores](https://www.ceu.gg/help/server-list) · [Teste CeuVotos](https://www.ceu.gg/help/ceuvotos) |

O prazo local usa o horário informado em callback e a política do site. Regras do navegador, do IP, da conta e de verificação pertencem à plataforma. O Minecraft-MP fica com janela ausente até haver uma política suportada. Separe os cenários de laboratório e produção.

## Recompensa

| Item registrado | Quantidade | Peso inicial |
| --- | ---: | ---: |
| `bigminecraftaddons:ticket_de_expedicao` | 1 | 90 |
| `bigminecraftaddons:raid_key_1` | 1 | 9 |
| `bigminecraftaddons:raid_key_2` | 1 | 1 |

Cada voto aceito grava uma escolha e a chance de cada item é o peso dividido pela soma. A tabela também admite chaves 3★ a 5★. A Jornada exige limites de treino 10/20/35/45/75 e o Ingresso de Dungeon depende do mapa desbloqueado pelo BigBangDungeon. O resgate espera espaço e acesso ao inventário permanente. Recibos gravados mantêm seus itens originais.

MineVotes, mais dois sites diários, representam cinco oportunidades nominais por dia. Com os quatro sites habilitados, são seis na cadência normal. Cada virada de calendário e regra do site pode alterar a contagem num intervalo móvel de 24 horas.

## Proteções do receptor

- **Autenticação.** O receptor aceita V2 com HMAC sobre o payload original e challenge aleatório por conexão. Exige serviço assinado exato e um token distinto por site, sem token universal. O modo V1 permanece fora do receptor. Conserve o backend privado e a autenticação Velocity/EasyLogin/BungeeGuard da rede. [Protocolo NuVotifier](https://github.com/NuVotifier/NuVotifier/wiki/Technical-QA)
- **Limites.** A recepção usa no máximo oito conexões em processamento, um frame de até 4 KiB por challenge e prazo de leitura de cinco segundos. O limitador admite rajada de 64 e recarga de 32 conexões por segundo no total, com rajada de 24 e recarga de 12 por segundo para cada origem TCP observada. A tabela de origens tem limite de 512. Atrás de um encaminhador, use controles de origem na borda que vê o remetente real.
- **Conta e replay.** Prêmio e resgate exigem vínculo entre nome e UUID obtido pela sessão autenticada. Um UUID assinado, quando presente, deve coincidir com o vínculo. Nomes em disputa, horários anteriores ao vínculo, callbacks vencidos e com mais de dois minutos de adiantamento ficam sem recompensa. O ledger verifica site, UUID, janela, horário original e ID do voto quando o provedor o oferece. Caso o provedor não use ID, ele precisa preservar o timestamp no reenvio para reconhecer a mesma ocorrência após a janela. O sucesso do transporte também pode reconhecer pacotes descartados, sem expor o vínculo do jogador.
- **Testes e revogação.** Um alias de serviço ou nome reservado garantido pelo provedor pode ser excluído pelo seu token autenticado. Use `signedTestFlag: true` quando existir garantia de que o campo assinado `test` é booleano tanto no teste quanto no voto real. Nesse modo, somente `false` explícito segue para o ledger. `true`, serviço de teste e nome reservado são registrados como transporte sem prêmio. Uma flag com outro nome exige revisão do parser antes de habilitar. Em caso de exposição de token, pause o envio no painel, feche a rota de ingresso, troque apenas o token daquele site e reinicie na janela aprovada. Preserve o ID do site e os recibos.
- **Persistência e privacidade.** O voto entra no registro com o item sorteado antes de ser confirmado. No resgate, item e recibo chegam juntos à imagem do jogador por substituição atômica, antes da liquidação no ledger. Um recibo já gravado permite reconciliar na próxima sessão. Preserve `bigbangvotes/` e `playerdata/` no mesmo backup coerente e use armazenamento Linux com suporte a rename atômico e sincronização durável. O IP informado do votante, a assinatura e o token ficam fora do ledger e dos logs de operação.

## Habilitação na janela de deploy

1. Confirme o JAR aprovado e o proprietário único do mundo e do inventário. Use o [perfil OFF](votes.example.json) como base para `config/bigbangvotes/votes.json`. Em configuração já existente, atualize somente os IDs dos sites aprovados e preserve nomes internos e recibos.
2. Confirme em homologação o serviço assinado e o marcador do comprovante de teste. Use um receptor descartável sem Minecraft e sem acesso ao ledger, com token temporário distinto e identidade fictícia quando o painel oferecer esse campo. Cada teste oficial e qualquer mudança de destino no painel exigem autorização própria. Identidade fictícia reforça o isolamento do teste. O descarte em produção depende de um sinal garantido, reconhecível dentro do payload assinado.
3. Em janela autorizada, confirme host, porta TCP temporária, tempo de expiração e responsável pelo rollback. Mantenha o receptor em bind privado. Restrinja as origens na entrada com as faixas oficiais quando disponíveis. Separe a rota de diagnóstico da produção. Desligue a rota e revogue o token de teste ao concluir.
4. Somente para cada provedor com evidência, configure nome do serviço, janela e o critério de teste. Gere um token aleatório exclusivo e proteja `config/bigbangvotes/tokens/<id>.secret` em arquivo regular modo 0600, com diretório privado. Transfira o token pelo painel daquele provedor. Habilite o site e o módulo na janela de instalação e verifique os registros do primeiro voto espontâneo. Conserve OFF os provedores cuja regra ou cujo teste estiver pendente.

Para pausar, desligue o envio no painel e feche a rota de ingresso. Prepare `enabled=false` para a próxima janela de reinício. Preserve o mundo, o inventário e o registro de votação durante ajustes de versão.

## Conferência de produção e prova por provedor

No diretório do backend, este inventário somente leitura mostra as flags e o total de recibos por origem. Informe como argumento o diretório efetivo do mundo quando ele não for `world`. Use a conta operacional existente. A saída omite nomes de jogadores, UUIDs, IDs de evento e credenciais.

```sh
python3 - world <<'PY'
from collections import Counter
from pathlib import Path
import json
import sys

config = json.loads(Path("config/bigbangvotes/votes.json").read_text())
for key in ("enabled", "menuOnly", "publicLinks", "minecraftMpApi"):
    print(key, config.get(key) is True)
for site in config.get("sites", []):
    print("site", site["id"], "callback", site.get("enabled") is True,
          "teste_verificado", site.get("testIdentityVerified") is True)

ledger = Path(sys.argv[1]) / "bigbangvotes" / "players"
counts = Counter()
if not ledger.is_dir():
    print("ledger ausente")
else:
    known = {site["id"] for site in config.get("sites", [])}
    unreadable = 0
    for file in ledger.glob("*.json"):
        try:
            for row in json.loads(file.read_text()).get("entries", []):
                origin = row["site"] if row["site"] in known else "outro"
                state = "entregue" if row.get("settled") is True else "pendente"
                counts[(origin, state)] += 1
        except (OSError, ValueError, TypeError, AttributeError, KeyError):
            unreadable += 1
    for (site, state), count in sorted(counts.items()):
        print("recibos", site, state, count)
    print("recibos contabilizados", sum(counts.values()), "arquivos ilegíveis", unreadable)
PY
```

Leia também a mensagem de inicialização do BigBangVotes no log do backend e compare os JARs e hashes com o manifesto da janela. O ping do jogo comprova apenas a disponibilidade do jogo. A prova de callback vem do painel do provedor e da observação redigida no receptor isolado, sem exportar o payload bruto. Correlacione uma ocorrência real com um recibo e confira o anúncio apenas após o resgate. Um painel com voto na fila ainda não comprova entrega.

| Provedor | Endpoint e credencial | Condição para habilitar recompensa |
| --- | --- | --- |
| Minecraft-MP | HTTPS de saída para a API oficial da ficha. Chave própria no arquivo `minecraftmp-api.secret`. | O testador oficial também exercita a API. Exija um campo ou consulta oficial que confirme que a mesma ocorrência é válida para o ranking. Status positivo, timestamp bruto e total mensal agregado não identificam teste por ocorrência. Use o testador apenas numa ficha isolada. |
| MineVotes | Destino TCP V2 dedicado, com token exclusivo `minevotes.secret`. | O transporte V2 já foi observado. Falta uma distinção comprovada entre o teste oficial e o voto válido, por exemplo sinal assinado ou identidade de teste fixa garantida pelo provedor. |
| MinecraftServers.org | Destino TCP V2 dedicado, com token exclusivo `minecraftserversorg.secret`. | Confirme serviço assinado e comportamento do testador antes de ativar o envio da ficha. A virada diária é 00h UTC. |
| ceu.gg | Destino TCP V2 dedicado, com token exclusivo `ceugg.secret`. | Compare o resultado do testador isolado com o contrato de voto real. O painel confirma validade e estado de entrega, mas o pacote assinado ainda precisa comprovar que é de produção. Não redirecione uma fila real para o receptor de teste. |

As portas públicas e o encaminhamento de cada destino dependem da aprovação da infraestrutura. O mod aceita um único bind por instância. Entradas públicas distintas podem encaminhar a esse receptor, que separa as origens pelo serviço assinado e tokens distintos. Use um receptor de homologação isolado sem acesso ao jogo e ao ledger, com credenciais próprias. Troque o destino do painel somente dentro da janela aprovada, com restauração confirmada. O perfil de recompensa continua desativado enquanto não houver prova suficiente por provedor.

### Evidência para a próxima janela

A leitura do backend em 31/12 às 12h17 BRT confirmou `menuOnly: true`, `publicLinks: true` e `minecraftMpApi: true`, com os quatro callbacks desligados. O ledger tinha dois recibos entregues do Minecraft-MP, zero pendentes e zero arquivos ilegíveis. Esses recibos ficam no lugar durante a troca, inclusive se o piloto for pausado. A mensagem global depende de uma entrega nova pelo fluxo normal.

| Provedor | O que já se sabe | Menor passo que falta |
| --- | --- | --- |
| **MineVotes** | A sonda isolada recebeu o teste oficial com serviço assinado `minevotes.com`, token V2 válido e timestamp inteiro. Não observou ID nem sinal de teste entre os campos pesquisados. O testador não oferece campo de nick, mas não há garantia publicada de que usa uma identidade fixa reservada. | Solicitar ao suporte o sinal assinado ou o nick/serviço invariável de teste e a garantia de estabilidade do timestamp original em reenvios, ou uma consulta oficial por ocorrência real. Reutilizar a captura existente, sem novo teste enquanto isso. |
| **MinecraftServers.org** | O painel da ficha 698369 mostrou Votifier desativado. A documentação confirma V2, mas não descreve campo de teste, ID ou API por ocorrência. O teste de conectividade anterior não foi enviado. | Obter o serviço assinado, o formato do testador e a chave de deduplicação do suporte. Se ainda for preciso testar, usar somente o botão oficial com destino e token de laboratório aprovados. Se o teste não for distinguível, deixar a ficha sem envio de recompensas. |
| **ceu.gg** | A sonda isolada autenticou um teste de serviço `ceu.gg` com o nick fictício informado pelo operador. O pacote observado não tinha o campo `test` nem ID nos campos sondados. O botão permite um nick escolhido, portanto esse exemplo não comprova uma identidade fixa. Às 12h00 houve um voto válido; o painel mostrou entrega na fila. | Solicitar o discriminador documentado para receptores V2 de terceiros ou um endpoint oficial por evento válido, além da política de reenvio. Não apontar o painel de produção para uma sonda, pois ela pode consumir um voto pendente. |
| **Minecraft-MP** | A API de saída confirmou um evento anterior e já entregou dois recibos localmente. No painel, o testador informa que pode alimentar a API sem pontuar no ranking. O GET de status e o feed autenticado documentado não prometem separar testes. | Solicitar um GET por evento ou campo no feed que comprove elegibilidade no ranking, vínculo com o evento consultado e ID estável. Contagem mensal agregada e `claim=1` por nick não fornecem essa prova. No próximo pacote coordenado, o perfil conservador `votes.links.json` pausa novos resgates do piloto com os links disponíveis. |

Para um callback com sinal assinado, configure `signedTestFlag: true` somente se o provedor garantir um campo booleano `test` em todos os envios, inclusive `false` nos reais. Para uma identidade reservada garantida pelo provedor, use `testNames` ou `testServices` conforme o contrato. Um nome escolhido localmente para um único ensaio não é garantia. Se a prova usar consulta independente por evento, será necessário o adaptador dessa consulta antes de ativar aquele provedor.

Na janela coordenada, valide primeiro a composição com os cosméticos e o perfil de links. Para cada provedor aprovado, altere somente sua entrada em `votes.json`, a credencial privada e o destino TCP autorizado, além das flags gerais exigidas para o primeiro callback. Teste contrato e reenvio no receptor isolado antes da ativação. Depois confira evento orgânico, recibo único e anúncio após a entrega. Se a configuração falhar, restaure o par de JARs e o perfil aprovados na janela e preserve a versão mais recente do ledger e dos dados dos jogadores.

## Validação local

`./gradlew --offline --no-daemon --max-workers=2 test --tests '*VoteFlowTest'` usa loopback e tokens sintéticos. Verifique callback aceito, origem simulada, teste sem prêmio, assinatura/nonce incorretos, replay, prazo e conta não vinculada. O ensaio com Minecraft deve ser executado pelo lançador local em janela de laboratório própria.
