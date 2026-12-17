# Implantação do celular no BigMonCraft

O perfil de teste é **BigMonCraft - O inicio**, no CurseForge. O backend é **bigmoncraft-ruinas**, no Brainiac. A versão do modpack é **1.0.3**, com o Addons **0.8.0**. Os JARs internos podem conservar o mesmo número de versão, por isso a conferência da entrega usa SHA-256.

| Local | Arquivos |
| --- | --- |
| Cliente | JAR principal do Addons em `mods/`, manifesto `config/bigminecraftaddons/modpack.json` e tema dos painéis em `config/bigminecraftaddons/menus/`. |
| Backend | JAR principal do Addons, JARs Fabric dos serviços existentes, `config/bigminecraftaddons/phone.json`, manifesto `required-modpack.json` e tema em `config/easyvip/vip-menus.json`. |
| Diretório da entrega | Cópias dos arquivos substituídos, hashes anteriores e novos e artefatos opcionais fora de `mods/`. |

A troca dos arquivos em disco antecede a janela de reinício autorizada pela operação. Guarde apenas um JAR de cada mod na pasta `mods/`. O manifesto exige as versões dos mods obrigatórios e aceita mods extras. Para adicionar páginas, siga o [contrato da API](celular-api.md).

## Validação depois do reinício

1. Confira a partida do Fabric e os erros de carregamento de JARs, dependências e configurações em `logs/latest.log`.
2. Entre pelo endereço habitual com o perfil 1.0.3. Confira a recusa de um perfil anterior e a aceitação de um cliente atualizado com mods adicionais compatíveis.
3. Execute `/bmphone validate` e `/easyvip menus validate` com uma conta da equipe.
4. Abra o celular pela tecla B e pelo item. Confira favorito, Pokébola, saldo, missão, navegação e retorno de inventário nativo.
5. Confira o banco até a cotação, o editor de caixas, o catálogo do Farol, o Safári, ginásios e a prévia da Central VIP com uma conta de teste. Use o ambiente de teste do provedor para exercitar pagamento.
6. Verifique o fluxo com uma conta comum e com uma conta administrativa, inclusive a retirada de permissões com a página já aberta.

## Reversão

Na janela de manutenção, use os manifestos `backup-*/arquivos.json` no diretório da entrega para identificar os arquivos originais e os nomes que mudaram. Compare os hashes antes de recolocar os JARs e as configurações correspondentes. Reponha o manifesto anterior ou retire o manifesto acrescentado pela entrega. A reversão de versão usa a cópia de JARs e configurações. Dados do mundo e bancos seguem o procedimento de recuperação próprio.

## Registro de 17 de dezembro de 2026

Os JARs instalados no Brainiac foram Addons, Essentials, EasyVip, Gyms, Dungeon, Safari e Torneios. As cópias e os hashes ficaram em `ops/celular-20261217-ytIAWZ`. O Safári usa a base `3885070` com a integração do commit `d118890`, compatível com a arena deste backend. O JAR de ginásios incorpora as coordenadas do Porto usadas no servidor.

Regions, Professor e o módulo de Bingo estão em `opcionais/`. A página inicial desse backend omite os três atalhos enquanto os respectivos comandos estiverem indisponíveis. Para ativar o Bingo, confira primeiro a migração do core de eventos e a configuração da arena.

O console validou o JSON da Central VIP e a página do celular. A validação final da página retornou zero referências indisponíveis. O backend carregou Addons, Essentials e EasyVip durante a manutenção paralela do Porto. Os JARs gravados depois dessa partida ainda precisam ser carregados na próxima inicialização. O pacote CurseForge 1.0.3 foi regenerado com o mapa atualizado e passou na conferência de SHA-256.

## Correção do acesso pelo Velocity

O perfil 1.0.3 requer o Addons **0.8.1** nos dois lados. O Addons verifica a versão do perfil e dos mods obrigatórios durante a configuração do backend, inclusive quando o jogador entra pelo lobby do Velocity. O teste de compatibilidade termina antes de o jogador entrar no mundo. Uma versão divergente aparece na mensagem de recusa. Mods adicionais são aceitos.

A implantação do 0.8.1 troca o JAR nos dois lados e a entrada `bigminecraftaddons` em `required-modpack.json` no servidor. Feche e reabra o cliente depois da troca do JAR.
