# Jornada · Aviso e aba Prêmios

No cliente compatível, digite `/jornada` ou use o **Celular do Treinador** com o botão direito no ar. Entre em **Jornada** e, quando aparecer a explicação, clique em **Abrir**. Escolha **Prêmios → Resgatar** na missão concluída. Entregas automáticas guardadas usam **Retirar**. A página separa pendências e histórico. As diárias informam a data, a hora e o fuso da renovação.

## Arquivos do servidor

Copie apenas os modelos que quiser personalizar. Quando um arquivo de textos estiver ausente ou uma chave for omitida, o mod usa a redação do JAR.

| Caminho a partir de `config/bigminecraftaddons/` | Conteúdo |
| --- | --- |
| `phone/pages/jornada/inicio.json` | O menu `bigminecraftaddons:jornada` e a ordem de seus botões. Mantenha um único botão com a ação `bigminecraftaddons:journey_rewards` sempre disponível. Seu rótulo nomeia a página e aparece na orientação de resgate. O atalho `bigminecraftaddons:journey_legacy` abre a campanha e as diárias. Seu rótulo também aparece nas orientações que levam às abas Hoje e Desafios. |
| `textos/pt_br/jornada/notificacoes.json` | Conclusão, prêmio guardado, Liga e respostas ao resgate. Preserve as variáveis do modelo, como `{missao}` e `{caminho}`. `\n` separa as duas linhas dos avisos de conclusão. |
| `textos/pt_br/jornada/premios.json` | Rótulos e mensagens da página Prêmios. Use rótulos curtos para os botões. |
| `missions.json` | Objetivos, recompensas e ciclos. Edite este arquivo para mudanças na regra da missão. |

Use `/bmphone validate` e `/bmphone reload` como operador. O recarregamento valida os arquivos juntos. Se falhar, o servidor mantém a última configuração válida e informa o arquivo ou a chave que precisa de revisão. Se a página Prêmios estiver aberta, a revisão muda quando o servidor envia o novo conteúdo. Cliques de uma revisão anterior são descartados.

## Compatibilidade e recuperação

`missions/feedback_v1` é anunciado pelo cliente no Fabric. O servidor envia o novo aviso somente quando esse canal está disponível. Suporte ao Celular ou a `open_v2` não implica suporte ao aviso. O aviso novo substitui também o lembrete automático de missão da Caixa de Avisos. O registro continua disponível na Caixa. O cliente antigo conserva o painel e o aviso locais. O cliente novo em um servidor anterior também usa o painel local.

Nenhum formato de progresso ou recibo mudou. Para restaurar a versão anterior em homologação, salve o mundo local, pare o servidor do laboratório e recoloque o JAR e os arquivos de apresentação anteriores. Preserve o mundo e teste um prêmio já resgatado após restaurar.

## Roteiro de homologação

Use Fabric dedicado em loopback com Cobblemon 1.8.4 e perfis descartáveis. Use o candidato empacotado, o cliente anterior e o servidor anterior em três combinações. O catálogo de teste pode limitar as diárias a uma captura, uma vitória e `dia_treino_1`. Suba um Pokémon de nível com um Doce de EXP pelo jogo. Isso conclui a diária e a fixa `aprendizado` pelo evento de nível do Cobblemon.

- Confira o nome, a rota e a quantidade de avisos para cada missão. Use o item para abrir a nova página e o comando para voltar depois. Nas duas entradas, confira **Prêmios**, o estado do botão, as quantidades e o histórico.
- Resgate, reabra a página e reconecte. Registre a quantidade de Bagas Oran e verifique que a recompensa não pode ser obtida novamente. Preencha o inventário para validar o retorno de falta de espaço antes de liberar espaço.
- Altere o título de uma mensagem e o rótulo de Prêmios. Recarregue e confira o chat, a rota e o menu. Teste um JSON inválido sem substituir o último conjunto válido.
- Registre em cada caso a versão e o hash do JAR, o texto esperado e observado e a evidência em log ou captura. Compare as escalas 2 e 3, incluindo a navegação e a visibilidade do botão. Identifique cenários que não puderam ser exercitados, como a troca pelo proxy.
