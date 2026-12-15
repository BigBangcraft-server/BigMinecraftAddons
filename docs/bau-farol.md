# Baú das Ruínas do Farol

O Addons apresenta um modelo visual para os baús de sala e o cofre final do BigBangDungeon. A arte usa cobre, madeira escura e símbolos marítimos. O modelo tem corpo estreito, tampa facetada e fechadura em relevo. O cliente omite o baú original apenas quando encontra o modelo marcado na mesma posição. A textura fica fora do atlas de blocos. Isso preserva os níveis de mipmap das demais texturas.

O servidor mantém o baú original para detectar a interação. Um `ItemDisplay` protegido representa sua aparência e fica visível somente para jogadores cujo cliente informa suporte ao recurso. O modelo é retirado quando a arena é limpa. Clientes sem suporte continuam vendo o baú normal. Instale uma compilação com `ExpeditionChestRenderer` e o canal `dungeon_chest_v1` no servidor e no cliente. Versões anteriores do Addons mantêm a aparência padrão.

A coleta e o saque permanecem a cargo do BigBangDungeon. O modelo não é um bloco adicional e não contém itens.
