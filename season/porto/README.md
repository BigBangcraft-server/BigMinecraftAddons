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
