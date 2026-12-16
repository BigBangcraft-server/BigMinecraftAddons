# Jornada do Porto

O catálogo da temporada é opcional. O BigMinecraftAddons 0.7.0 reconhece o roteiro por `porto_p01`. Instale a mesma versão no cliente e no servidor. No servidor, use BigMonNPCs 1.2.0, Essentials Fabric 1567 e BigBangGyms 0.4.1. Copie missions.json em config/bigminecraftaddons e mantenha o pacote de compatibilidade de vitórias do Cobblemon ativo. No mundo do Porto remova o pacote legado porto_guia, o marco bma_guia e seu texto. Desative a antiga função de visita em rotas, não agende porto:azul e mantenha config/bigmonnpcs/trilha.json como [].

## Primeiro acesso

A missão de Lia aparece ao entrar. Clique com o botão direito. Abra a Central com B ou com o celular e entre na aba Jornada. A rota muda sozinha. O botão Fixar acompanha uma tarefa manualmente. Desafixar pausa a orientação daquela etapa e a próxima volta a ser automática. O servidor registra o uso da Central, da aba e da fixação. Não exige fixação manual.

1. Lia entrega cinco pães. Abrir Jornada rende oito tochas.
2. Sineiro e laboratório entregam quatro Poké Bolas e quatro frutas. Escolher o parceiro com M rende mais seis bolas. Quem já tem equipe segue automaticamente.
3. Passe pela Casa das Caixas, estação, contratos, Centro Pokémon, loja de jogador, mercado e banco. A visita dá comida, três Mounjaros, frutas, esmeraldas e mais seis bolas. Se faltar espaço, retire em B → Jornada → Resgatar.
4. Capture um selvagem após a última visita. O Cartão de Treinador chega no inventário. Retire a recompensa da missão em B → Jornada de qualquer lugar. A próxima rota aponta para o Vigia. Depois vêm Marina e Iara. Só vitórias confirmadas valem para as insígnias.

Uma captura feita antes do banco não libera o cartão. Quem já tinha concluído a primeira captura no catálogo antigo mantém seu progresso, sem novo pagamento pelas visitas acrescentadas.

## Navegação e validação

O JAR inclui porto.tsv. Uma cópia em config/bigminecraftaddons/porto.tsv com os destinos do passeio tem prioridade. Reabra o jogo ao trocar o JAR ou o mapa. Mantenha o placar ligado. A linha azul cobre a introdução e a dourada segue pela Liga. A orientação é local ao jogador na superfície do servidor. O ponto de exclamação no JourneyMap e o contorno do alvo acompanham a missão atual. Fora da malha, volte com /spawn.

Use `python3 season/porto/validar.py` para verificar os 42 destinos, textos e 27 trechos. Veja [a auditoria](AUDITORIA.md) para atualizar a malha quando o mundo mudar. O Mestre das Expedições na estação é separado do comandante. mestre.console registra sua criação.

Os testes PortoTest usam o catálogo da temporada, com persistência, migração, ordenação, bloqueios e tamanho do pacote. Os testes CampaignGuideTest cobrem a seleção do destino. Confira no jogo o clique fora de ordem, as revisitas, as teclas B e M, a troca do alvo após a captura e a vitória em cada ginásio.

## Licença de Explorador

A primeira captura vem depois da visita ao banco. O Vigia usa Bidoof 6, Marina usa Psyduck 9 e Poliwag 11 e Iara usa Oddish 13, Deerling 15 e Ivysaur 16. Os limites do jogador são 10, 13, 20 e 27. Os bônus de preparação aparecem na seção Pokémon e são opcionais.

Depois da segunda insígnia, use `/warp laboratorio` e fale com a pesquisadora P02 com sete espaços livres. A conclusão de `licenca_porto` libera o mundo aberto. O kit inclui pão, ferramentas de ferro, cama, Poké Bolas e poções. O Farol permanece disponível a partir da primeira insígnia.

Para instalar, use o catálogo em `config/bigminecraftaddons/missions.json`. Copie `route.json` e `porto.json` para `datapacks/rotas/data/bigminecraftaddons/journey/` e aplique `rotas/rctmod/` em `datapacks/rotas/data/rctmod/`. Publique junto com os mods Gyms, NPCs e Addons da mesma revisão da temporada. O cliente recebe somente o Addons. Execute `python3 validar.py` e `python3 limites.py` antes de publicar.

A fronteira vale para sobrevivência e aventura. Criativo e espectador ficam livres para vistoria. As instâncias do Safári e das expedições mantêm suas próprias regras. Os pontos de retorno usam piso sólido, com a praça como alternativa. As áreas de captura usam grama com céu aberto em chunks carregados. Para cada área, o servidor registra a primeira geração bem-sucedida após iniciar.
