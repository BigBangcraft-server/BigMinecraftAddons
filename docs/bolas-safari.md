# Bolas do Safári

O BigBangSafari entrega no primeiro espaço da barra uma pilha de `minecraft:clay_ball` com o componente inteiro `minecraft:custom_model_data`. O jogador mira e usa o botão direito. As seis artes de 32 × 32 aparecem na mão, no inventário e na barra de acesso rápido. O Cobblemon renderiza o projétil em voo separadamente.

| Região | ID do modelo | Símbolo |
| --- | ---: | --- |
| floresta | 731201 | Folhas |
| deserto | 731202 | Duna |
| oceano | 731203 | Onda |
| vale | 731204 | Neve |
| ruinas | 731205 | Labirinto |
| draconico | 731206 | Chifres |

Os predicados da 1.21.1 usam limites inferiores. A partir de 731207 o modelo volta ao aspecto de argila. Pacotes que também definem `assets/minecraft/models/item/clay_ball.json` precisam combinar as listas de predicados em ordem crescente para preservar os dois conjuntos de modelos.

## Distribuição

O JAR do Addons inclui os modelos. Atualize o JAR no cliente e reinicie o jogo. Para testar com o cliente já aberto ou manter uma versão anterior do Addons, copie `build/safari/BigMonCraft-Safari-1.21.1.zip` para `resourcepacks` e habilite o pacote nos recursos do jogo. A atualização visual por si só não altera o inventário nem concede capturas. A regra do botão direito depende da versão correspondente do BigBangSafari no servidor.

## Reprodução

As imagens fazem parte dos recursos versionados. Para editar a arte ou gerar o pacote avulso, use Python 3 com Pillow na raiz do projeto.

```bash
python3 tools/generate_safari.py
python3 tools/check_safari.py
```

Confira `build/safari/safari.png` para comparar os seis modelos. Para validar os arquivos empacotados, passe o caminho do JAR compilado como argumento adicional de `tools/check_safari.py`.

Para verificar a arte no jogo com uma conta de teste, use `/give @s minecraft:clay_ball[minecraft:custom_model_data=731201]`. Verifique também a argila sem componente, o último modelo 731206 e o retorno à argila em 731207. O lançamento precisa ser testado em expedição real.

## Boosters de exploração

O Safari fornece fragmentos de ametista com nome, descrição e modelo. O Addons distribui os recursos visuais. Na ordem floresta, deserto, oceano, vale, ruinas, draconico e shiny, os IDs são 731211 a 731217. Em 731218 o modelo volta ao fragmento comum. Combine os predicados se houver outro pacote que também substitua o modelo de amethyst_shard.

Reproduza os sete sprites de 32 × 32 com `python3 -B tools/generate_boosters.py` e Pillow. A paleta e os símbolos vêm de generate_safari.py. Instale o JAR com os recursos atualizados no cliente. O comando de entrega no servidor é `/safari admin booster <jogador> <tipo>`.
