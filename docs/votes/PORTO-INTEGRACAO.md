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
