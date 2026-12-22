# Retratos do PokéMarket — candidato local

O renderer `ServiceScreen.pokemonIdentity` lê `bma_pokemon_species`, `bma_pokemon_form` e `bma_pokemon_shiny` do CUSTOM_DATA enviado pelo Essentials. Reaproveita `PhonePokemonPortrait` e os modelos/texturas do Cobblemon, incluindo os aspectos da forma e shiny. Em erro de modelo ou ligação da API, `PhonePokemonPortrait` desenha uma Poké Bola. Se não há identidade válida, permanece o item sincronizado (papel nos novos templates). Não envia ações novas nem altera o protocolo de cliques.

Este candidato recompila o renderer que já existe em c6cf056; não modifica a lógica de /warp nem os avisos da Jornada. O sufixo da versão distingue o artefato dos JARs antigos com o mesmo nome. É para revisão e teste, sem aplicação em produção.

Instalar a mesma versão no cliente e no servidor, mantendo Fabric 1.21.1, Cobblemon 1.8.4 e owo 0.12.15.4+1.21. Conferir o SHA-256 e os marcadores `pokemonIdentity` e `bma_pokemon_species` na classe ServiceScreen, em vez de confiar apenas no nome do JAR. Reiniciar as duas pontas apenas após aprovação. Preservar configurações existentes; não apagar a pasta menus para ativar retratos.

O detalhe (+) reutiliza o lore inteiro, permitindo ler os seis IVs enviados pelo Essentials. A grade mantém o resumo compacto e as ações originais. UUID continua apenas no backend.

Rollback: restaurar o JAR anterior no cliente e no servidor. O contrato service_v1 não muda. Não há migração destrutiva de configuração do Addons neste candidato.
