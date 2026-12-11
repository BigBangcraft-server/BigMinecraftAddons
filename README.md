# Big Minecraft Addons

Mod Java de código aberto com extensões para o Cobblemon no Fabric.

## Mounjaro

O boticário de campo prepara este aplicador com uma Fruta Oran para expedições longas. Combine a fruta, um lingote de cobre e um frasco de vidro em qualquer ordem na bancada. A receita aparece no livro quando você obtém a Fruta Oran. No criativo, procure em Comidas e Bebidas ou use `/give @s bigminecraftaddons:mounjaro`.

Cada caneta começa com três aplicações e ocupa um espaço próprio no inventário. Segure o botão de usar por 1,6 segundo para aplicar na barriga do personagem. Cada aplicação concluída gasta uma dose e reduz em 70% o gasto de fome durante 30 minutos de jogo, inclusive durante a regeneração natural. A próxima aplicação fica disponível quando o efeito termina.

Cada aplicação tem 15% de chance de causar Náusea I por cinco segundos junto com o efeito de redução de fome.

O reservatório e a descrição do item mostram as doses restantes. A caneta vazia fica no inventário. O comando `/give @s bigminecraftaddons:mounjaro` entrega uma caneta cheia. Para testar uma carga específica, use por exemplo `/give @s bigminecraftaddons:mounjaro[bigminecraftaddons:doses=1]`.

## Compatibilidade

| Componente | Versão de referência |
| --- | --- |
| Minecraft Java Edition | 1.21.1 |
| Java | 21 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.116.19+1.21.1 |
| Cobblemon para Fabric | 1.8.4 ([1.8.4F no Modrinth](https://modrinth.com/mod/cobblemon/version/PdOzYHKU)) |

Instale o Fabric Loader para Minecraft 1.21.1. Coloque os JARs do addon, da Fabric API e do Cobblemon para Fabric na pasta `mods/` da instância. O Cobblemon já inclui o Fabric Language Kotlin. [Instalador Fabric](https://fabricmc.net/use/installer/) · [Fabric API para 1.21.1](https://modrinth.com/mod/fabric-api/versions?g=1.21.1) · [Cobblemon para Fabric](https://modrinth.com/mod/cobblemon/version/PdOzYHKU)

## Desenvolvimento

Instale o JDK 21 e abra o repositório como um projeto Gradle no IDE. O Gradle Wrapper usa Gradle 9.8.1 com Fabric Loom 1.17.21. O plugin Kotlin do Gradle habilita o remapeamento dos metadados do Cobblemon. O código do addon é escrito em Java.

```sh
./gradlew build       # Compila e empacota o addon
./gradlew runClient   # Abre o cliente de desenvolvimento
./gradlew runServer   # Inicia o servidor dedicado de desenvolvimento
```

No Windows, use `.\gradlew.bat` para executar os comandos. O build gera o JAR instalável em `build/libs/big-minecraft-addons-0.1.0.jar`. O GitHub Actions executa o build e disponibiliza o JAR como artefato das execuções bem-sucedidas. [Histórico de builds](https://github.com/pedro-dalben/BigMinecraftAddons/actions/workflows/build.yml)

O Loom resolve o Cobblemon e a Fabric API para a instância local em `run/`. Na primeira execução do servidor, revise a EULA do Minecraft indicada em `run/eula.txt` antes de aceitá-la e executar o comando novamente.

## Contribuições

Abra uma issue para discutir uma extensão ou relatar um problema. Para correções e melhorias, envie um pull request com os passos usados para validar a mudança. [Issues](https://github.com/pedro-dalben/BigMinecraftAddons/issues) · [Convenções do projeto](AGENTS.md)

O código do Big Minecraft Addons é distribuído sob a [licença MIT](LICENSE).
