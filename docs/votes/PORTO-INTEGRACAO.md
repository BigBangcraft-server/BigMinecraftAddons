# Candidato Porto integrado para votação

A composição de servidor usa o Porto caixa.1 da implantação de 31/12 e o build aprovado de `e472a178`. A saída mantém as classes da Vitrine, Caixa, Jornada e demais módulos do Porto. O cliente vitrine.5 e os JARs de Skills e Gyms são entradas de conferência. O script não escreve nesses três arquivos. [Doador compilado](https://github.com/BigBangcraft-server/BigMinecraftAddons/actions/runs/52988084565/artifacts/18339591358)

Execute no staging com Python 3.9 ou superior. Use os JARs identificados por hash, independentemente dos nomes legados do diretório `mods`. O script também aceita a mesma linha sem `--output` para verificar a composição em memória.

```sh
python3 tools/compose_porto_votes.py --porto porto-caixa.1.jar \
  --skills skills-pokemon.4.jar --gyms gyms-0.5.12.jar --client vitrine.5.jar \
  --ci big-minecraft-addons.zip --output porto-votos-integracao.1-server.jar > manifesto-votos.json
```

O manifesto registra o SHA-256 da saída, do doador, das bases e os nomes exatos das entradas alteradas. Somente `fabric.mod.json` e classes das famílias `VoteConfig`, `VoteMenu` e `Votes` podem mudar. A única classe nova permitida é `Votes$PublicSiteView.class`. Uma divergência na base ou no cliente bloqueia a composição. O Skills Pokémon.4 instalado usa cobertura de APIs por versão base e não contém o antigo pin `VitrinePack` desse Porto. A sessão de deploy ainda precisa confirmar o contexto ativo e conferir as verificações operacionais de hash após a troca.

## Instalação e ordem

1. Confira o estado efetivo do servidor e a exclusão mútua da janela com os cosméticos. Faça backup verificável do JAR Porto e de `config/bigbangvotes/votes.json`. Conserve o Skills, Gyms, Essentials, cliente, ledger e dados dos jogadores. Troque apenas o JAR do Addons, garantindo uma única cópia por ID.
2. No primeiro boot mantenha o perfil de produção existente, com `menuOnly: true`, `enabled: false`, `publicLinks: true` e `minecraftMpApi: true`. Confira `Done`, contexto Pokémon, `/gemas`, `/votar`, inicialização da API e ausência de listener. Nenhum JAR de cliente precisa ser republicado.
3. Homologue o **ceu.gg** antes de habilitar um callback. Use a sonda isolada e um token exclusivo de laboratório, fora da comunidade e fila reais. No produto, use `ceugg.secret`, modo 0600 e acesso do usuário do receptor, serviço `ceu.gg`, 24 horas corridas, `testNames` com o nick de laboratório reservado, `signedTestFlag: false` e `testIdentityVerified: true` após validar o procedimento. O token de produção vai apenas no campo V2 do painel autorizado. Uma rota candidata é TCP 18192 no ingresso de votação aprovado, encaminhada para bind privado do receptor. Confirme disponibilidade, propriedade da VNIC e regras antes de aprovar. A porta existente 8192 fica fora da mudança. Use o painel Recebidos para correlacionar um voto orgânico com a entrega de um recibo.
4. Ao habilitar o primeiro callback, mude para `enabled: true` e `menuOnly: false`. Preserve `publicLinks: true` e `minecraftMpApi: true`. Ligue inicialmente apenas a entrada `ceugg`. No **MinecraftServers.org**, que entra depois, primeiro confirme o serviço exato no ensaio autorizado. Use outra credencial em `minecraftserversorg.secret`, janela `dailyZone: "UTC"`, `rollingHours: 0` e outro destino TCP aprovado, por exemplo 18193 se estiver livre. O receptor tem um único bind privado. O encaminhamento precisa preservar a restrição de origem aprovada e segregar as credenciais. Acompanhe a ficha 698369 e o ledger antes de abrir o segundo provedor.
5. O **MineVotes** fica fora das duas primeiras ativações. A gestão da ficha existente pede a senha da ficha, embora o formulário genérico de teste seja público. Para avançar, confirme o acesso de gestão, use token de produção próprio e verifique que o provedor mantém ID ou timestamp original em reenvios. O teste anterior comprovou V2 e serviço `minevotes.com`, mas não exercitou reenvio. O testador público recebe apenas credencial de laboratório.

Registre o destinatário, as portas e o rollback na janela de infraestrutura aprovada antes de qualquer mudança de painel ou firewall. Não solicite um segundo voto para repetir uma falha. Para conter um provedor após a ativação, pause somente seu envio e sua entrada no receptor pela janela operacional. Para falha de boot, restaure JAR e configuração do backup verificado pelo manifesto. Não restaure ledger ou playerdata antigos. Reabra `/votar` e confira que o resgate por API continua operacional.

O CI do doador testa autenticação, identidade, expiração e recibos. Antes de liberar produção, a sessão de deploy deve verificar separadamente o boot integrado e o resgate de um evento já confirmado ou de um voto orgânico, incluindo reconexão, inventário cheio e anúncio global após a entrega. Não envie votos externos de teste ao credenciamento de produção.

## Ensaio integrado no laboratório conhecido

O script `tools/validate_porto_votes_lab.py` usa o preparo já homologado de `lab12.py`, conferido por SHA-256. Ele prepara uma cópia descartável com o Skills Pokémon.4, Gyms 0.5.12, Essentials 1699, MySQL de laboratório e o Porto composto. O mod cliente vitrine.5 é conferido e copiado para a área descartável. Dois clientes de protocolo Mineflayer verificam o servidor pelo Velocity local. O ensaio não inicia o cliente pessoal.

```sh
candidato=/tmp/bigmoncraft-votes-380258ed.SGGtgr/porto-votos-integracao.1-server.jar
python3 tools/validate_porto_votes_lab.py --check --candidate "$candidato"
saida="/tmp/vote-porto-hml-$(date +%s)"
CODEX_MINECRAFT_MAX_GIB=14 "$HOME/.local/bin/codex-minecraft" -- bash -c '
  parent_netns=$(readlink /proc/self/ns/net) || exit 1
  exec unshare -Urn python3 -u "$@" --parent-netns "$parent_netns"
' bash tools/validate_porto_votes_lab.py --candidate "$candidato" --output "$saida"
```

`--check` só confere os insumos e a sintaxe composta. A execução completa precisa de autorização normal de laboratório, guarda de RAM, trava livre e namespace sem acesso externo. O comando lê o namespace pai antes do `unshare`. O ensaio exige outro namespace e somente a interface `lo`, confirmados pelo marcador `VOTE_PORTO_NETNS_PASS`. Os dois tokens V2 e a chave API são sintéticos e exclusivos do ensaio. As notificações são observadas nos logs, e o diretório de evidências é preservado em `$saida`. Os logs e o marcador `VOTE_PORTO_INTEGRATION_PASS` confirmam o fluxo. Em caso de erro, informe o estágio e o log correspondente. Sem o marcador, o ensaio não libera o deploy.

A execução verifica o boot com `activeContext=true`. Antes de interagir, ela confirma o piso de pedra no servidor descartável, posiciona os dois jogadores e exige o marcador `FIXTURE_GROUNDED_SURVIVAL` de cada login. Qualquer morte do cliente de teste invalida a rodada. `/votar` exige a janela de votação pronta para clicar e o link sem prêmio na abertura. Em seguida verifica que token de outra origem, token inválido, challenge incorreto, teste assinado e identidade reservada não gravam recibo. Um voto sintético aceito enquanto o jogador está offline produz um único recibo. Inventário cheio mantém o recibo pendente e o chat sem anúncio. Após liberar espaço, o observador recebe o anúncio exato, e o item e o recibo persistem no mesmo playerdata. O ensaio reinicia apenas o backend descartável e verifica que o reenvio e a reconexão preservam um único item e um único recibo. A chave sintética preserva a configuração mista, sem consultar a API externa. O marcador `VOTE_PORTO_FLOW_PASS` fecha as verificações de voto. Depois, `/gemas` é verificado pelo pacote de abertura `GEMS_OPEN_PACKET` com título da loja. O cliente de protocolo não valida o renderizador vitrine.5. `VOTE_PORTO_INTEGRATION_PASS` exige que ambas as etapas passem.

## Janela inicial de produção com o piloto preservado

Use `tools/install_porto_votes_candidate.sh` no diretório do backend. Primeiro execute a conferência somente leitura. Aplique apenas após coordenação explícita com cosméticos e demais mudanças, com a janela confirmada. O `--apply` verifica a contagem de jogadores antes do primeiro aviso, antes do aviso final e antes da parada. O padrão exige zero. Com autorização explícita de até dois jogadores na janela, use `--apply --max-online 2`. O instalador usa as travas operacionais existentes e confere o save completo em `ops/parar.sh`. A troca atômica altera somente o JAR Porto. O manifesto de rede precisa continuar válido, Skills e Gyms têm hashes conferidos e o script aborta antes de parar se detectar outra manutenção ou alteração de base.

```sh
bash /caminho/staging/install_porto_votes_candidate.sh /caminho/staging/porto-votos-integracao.1-server.jar
bash /caminho/staging/install_porto_votes_candidate.sh /caminho/staging/porto-votos-integracao.1-server.jar --apply
```

Guarde o caminho de backup impresso. A saída `PORTO_VOTOS_SWAP_OK` prova a troca e o hash, mas a liberação ainda depende do boot. Acompanhe um log novo após a janela, confirme `Done`, `activeContext=true`, `Resgate Minecraft-MP por HTTPS habilitado. Receptor Votifier desativado.`, ping/ticks e o hash do JAR. Verifique `/gemas` e `/votar` com cliente autorizado em jogo, sem fazer compra ou gerar voto. Confira os totais do ledger com o [inventário somente leitura](README.md#conferência-de-produção-e-prova-por-provedor). Preserve os recibos, as configurações dos demais módulos, o cliente vitrine.5, o proxy e o lobby.

Em caso de falha com o backend ainda funcional, agende a mesma janela, valide `sha256sum -c backup.sha256` dentro do backup e use `--rollback` com o caminho de `porto-anterior.jar`. O script exige a mesma configuração do piloto e as mesmas travas. Se o backend não chegar ao ping ou o listener impedir a partida, o watchdog pode já ter tentado recuperar o processo. Nesse caso, a sessão operacional precisa confirmar parada e launcher travado antes de restaurar atomicamente o JAR anterior. Nunca restaurar o ledger ou o playerdata de um backup antigo.

A ativação V2 é uma janela posterior. O código lê a configuração no evento `SERVER_STARTED` e encerra o receptor em `SERVER_STOPPING`. Não há comando de recarga do receptor e o `/reload` do Minecraft não executa esses eventos. Para cada fornecedor aprovado, faça backup do perfil, instale seu token exclusivo e reinicie somente o backend sob a mesma guarda operacional. O primeiro perfil misto preserva `minecraftMpApi: true`, usa `enabled: true` e `menuOnly: false`, e liga somente `ceugg`. Após o boot local, confira o listener em bind privado antes de alterar o destino no painel ou liberar a rota pública já autorizada. A primeira validação passa por voto orgânico e recibo na conta autenticada. No rollback do primeiro callback, restaure o perfil piloto com callbacks desligados e reinicie, preservando o ledger.

## Instalação pendente para o próximo start completo

A supervisão atual mantém `ops/servidor.lock` aberto durante a JVM. Um `stop` simples no console pode reiniciar a JVM dentro do mesmo processo de launcher, ainda lendo a versão anterior de `startserver.sh`. O próximo reinício precisa usar a parada normal do backend e iniciar um processo novo de launcher. O preparo abaixo não para a instância, não envia avisos e não substitui o JAR carregado.

Execute do diretório do backend com o script revisado em staging. Confira o hash do launcher que está em uso antes de usar a mesma referência em ambas as chamadas.

```sh
launcher_sha=$(sha256sum startserver.sh | cut -d' ' -f1)
python3 /caminho/staging/stage_porto_votes_next_start.py \
  --stage /caminho/staging/porto-votos-integracao.1-server.jar --launcher-sha256 "$launcher_sha" --dry-run
python3 /caminho/staging/stage_porto_votes_next_start.py \
  --stage /caminho/staging/porto-votos-integracao.1-server.jar --launcher-sha256 "$launcher_sha"
```

Revise o diff da primeira chamada e o marcador `PORTO_VOTOS_STAGE_CHECK_OK`. O preparo efetivo copia o candidato e os backups para `ops/votos-next-start` fora de `mods`, grava um marcador pendente e adiciona um hook atômico ao arquivo do launcher. O marcador `PORTO_VOTOS_STAGED` confirma que o hook está pronto e o JAR ativo ainda tem o hash anterior. Se a estrutura do launcher ou o manifesto operacional tiverem mudado, o script recusa o preparo.

Na próxima janela completa, a supervisão existente deve salvar e encerrar o backend através de `ops/parar.sh`. Depois a rotina de recuperação atual inicia um launcher novo. Antes da JVM, o hook verifica a trava efetiva no descritor 9, ausência da JVM antiga no diretório, hashes do Porto, Skills e Gyms, perfil piloto e manifesto de rede. Só então troca o Porto atomicamente e consome o marcador uma vez. Procure `PORTO_VOTOS_NEXT_START_APPLIED` em `ops/votos-next-start/apply.log`, confira o hash no disco, `Done`, `activeContext=true`, inicialização do piloto Minecraft-MP e `/votar` em jogo. Os novos callbacks continuam desligados nessa partida.

Se for preciso cancelar antes do boot, sob a trava da janela operacional renomeie `ops/votos-next-start/pending` para `ops/votos-next-start/cancelled`. A ausência do marcador deixa o hook inerte. Se o candidato já entrou e o boot não estiver saudável, coordene a parada normal, aguarde a JVM encerrar e faça rollback sob a trava de launcher. Exemplo, com o backend comprovadamente parado e a janela já trancada pelo operador:

```sh
( flock -n 9 && python3 ops/votos-next-start/apply.py --rollback-offline ) 9>ops/servidor.lock
```

O rollback repõe apenas o JAR salvo. Não restaure versões antigas do ledger, do inventário ou da configuração de voto durante a reversão. A ativação do ceu.gg depende da conferência em jogo e de uma janela própria.
