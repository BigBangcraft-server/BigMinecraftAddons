package com.pedrodalben.bigminecraftaddons.tutorial;

import java.util.List;

/** Guias da temporada Além das Ruínas, apresentados em Celular → Guias. */
public final class GuideBook {
    private GuideBook() {}

    public record Lesson(String title, String text, String item) {}
    public record Guide(String id, String title, String item, List<Lesson> lessons) {}

    private static Lesson lesson(String title, String text, String item) {
        return new Lesson(title, text, "minecraft:" + item);
    }

    public static final List<Guide> ALL = List.of(
        new Guide("dungeon", "Ruínas do Farol", "minecraft:lantern", List.of(
            lesson("Entre com a chave", "Vença Marina para ganhar duas chaves. Fale com o Faroleiro em /warp dungeon. Com a chave, clique com o botão direito no pedestal e escolha Fácil.", "tripwire_hook"),
            lesson("Seu equipamento", "Guardamos seu inventário e emprestamos espada e armadura. Ao entrar na arena, a visita já conta para a Jornada. Atravesse o arco para começar.", "leather_chestplate"),
            lesson("Vença as hordas", "Derrote os inimigos de cada onda e abra o baú para avançar. Prepare sua equipe de Pokémon para enfrentar o treinador no final.", "iron_sword"),
            lesson("Evolua a cada tentativa", "Derrotar inimigos rende XP de expedição. Ao subir de nível, você ganha ataque e defesa dentro da dungeon. Seu nível permanece entre tentativas.", "experience_bottle"),
            lesson("Se você cair", "A chave é gasta na entrada. Mesmo se perder, você mantém o XP confirmado e recebe seu inventário de volta. Para desistir, use /dungeon sair.", "shield"),
            lesson("Prêmios e novas chaves", "Veja /dungeon resgates e /dungeon contratos. O cofre pode dar uma chave de raid. Use o Ingresso de Dungeon da pesca na mão principal para obter uma chave pessoal.", "chest")
        )),
        new Guide("safari", "Safári", "minecraft:spyglass", List.of(
            lesson("Sua primeira visita", "Depois de Marina, escolha uma região aberta em /safari. Sua primeira visita é grátis e inclui cinco Safari Balls. Entrar já vale para a Jornada.", "map"),
            lesson("Mire e lance", "Selecione a bola do primeiro espaço e use o botão direito mirando no Pokémon. Aqui você captura sem batalha. Cada arremesso conta, mesmo se errar.", "snowball"),
            lesson("Volte com as capturas", "Você volta após a última bola ou em cinco minutos. Para sair antes, use /safari sair. Seus itens voltam e as capturas ficam com você. Use /jornada → Prêmios → Resgatar.", "clock"),
            lesson("Como voltar", "O Ingresso de Safári é virtual. Retire o ingresso diário em /safari. Cada nova visita usa um ingresso e dá dez bolas, com três extras no fim de semana.", "paper")
        )),
        new Guide("raids", "Raids", "minecraft:amethyst_cluster", List.of(
            lesson("Consiga uma chave", "Vença a dungeon e abra o cofre final. Ele pode dar uma chave de raid. Se o prêmio ficar pendente, retire em /dungeon resgates.", "chest"),
            lesson("Confira as estrelas", "Em Celular → Chaves, veja a quantidade de estrelas da chave. Procure pelo mundo um cristal com o mesmo número de estrelas.", "nether_star"),
            lesson("Entre pelo cristal", "Com a chave de raid na mão principal, clique com o botão direito no cristal. Cada participante precisa da própria chave. Ela é gasta na entrada.", "amethyst_shard"),
            lesson("Derrote o chefe", "Recupere a equipe antes de entrar. Escolha golpes fortes contra o tipo do chefe e ajude o grupo a vencer antes que o tempo acabe.", "iron_sword")
        )),
        new Guide("banco", "Banco do Porto", "minecraft:gold_ingot", List.of(
            lesson("Duas moedas", "O banco troca CobbleDollars por coins do servidor. Abra /banco ou visite o atendente em /warp banco para consultar a cotação.", "gold_nugget"),
            lesson("Faça uma simulação", "Digite /banco trocar 20 para ver quantas coins você receberia por 20 CobbleDollars. Leia a proposta antes de confirmar.", "paper"),
            lesson("Entenda os limites", "Troque de 1 a 100 CobbleDollars por operação, até 300 por dia. Confira o valor que será descontado antes de aceitar a troca.", "clock"),
            lesson("Confira o recibo", "Consulte /banco historico para ver suas trocas. Se uma operação ficar pendente, guarde o recibo e peça ajuda à equipe antes de repetir.", "writable_book")
        )),
        new Guide("contratos", "Contratos e diárias", "minecraft:writable_book", List.of(
            lesson("Casa dos Contratos", "Em /warp contratos, a escrivã explica os desafios do dia. Use /jornada → Hoje para ver suas três tarefas. Elas já estão ativas.", "oak_sign"),
            lesson("Resgate no prazo", "Confira a quantidade pedida em cada tarefa. Ao terminar, use /jornada → Prêmios → Resgatar antes da meia-noite de Brasília, quando a lista muda.", "clock"),
            lesson("Chaves do Farol", "Para conseguir mais entradas na dungeon, abra /dungeon contratos. Escolha e aceite um contrato do Farol antes de começar a tarefa.", "tripwire_hook"),
            lesson("Cumpra o combinado", "Cumpra a tarefa, como pescar na costa. Volte a /dungeon contratos, clique em Concluir e confirme. Retire a chave em /dungeon resgates.", "fishing_rod")
        )),
        new Guide("ginasios", "Ginásios comunitários", "minecraft:golden_helmet", List.of(
            lesson("Desafie outro jogador", "Com a Licença de Explorador e o limite de treino 25, abra /ginasio. Escolha um ginásio disponível e leia as regras da arena.", "iron_sword"),
            lesson("Prepare o time", "Confira o nível da arena e quantos parceiros são exigidos. Escolha a equipe e confirme o desafio quando estiver pronto.", "shield"),
            lesson("Medalhas e insígnias", "As medalhas registram conquistas em ginásios de jogadores. Para ganhar as seis insígnias oficiais e subir o limite de treino, siga /trilha.", "gold_nugget"),
            lesson("Abra seu ginásio", "Com as seis insígnias e o limite 70, proteja o terreno no FTB Chunks. Em /ginasio, crie a arena, escolha a defesa e publique em /ginasio meu.", "bricks")
        )),
        new Guide("ranked", "Ranqueada e Elo", "minecraft:diamond_sword", List.of(
            lesson("Entre na competição", "Após vencer Miro, alcance a graduação Veterano e abra /ranked. Você enfrenta outros jogadores em partidas que valem pontos de classificação, chamados Elo.", "iron_helmet"),
            lesson("Escolha o formato", "Para batalhas individuais, selecione três Pokémon. Para duplas, escolha quatro. As partidas usam cópias dos seus parceiros no nível 50.", "shield"),
            lesson("Encontre um rival", "Abra Meu time, selecione os parceiros e clique em Entrar na fila. Para desistir antes de achar um rival, clique em Sair da fila.", "clock"),
            lesson("Acompanhe seu Elo", "Vitórias podem aumentar seu Elo e derrotas podem reduzi-lo. Confira /ranked top para ver a classificação e /ranked temporada para ver a temporada.", "gold_ingot")
        )),
        new Guide("terrenos", "Proteção de terrenos", "minecraft:oak_fence", List.of(
            lesson("Escolha sua base", "Com a Licença de Explorador, use /rtp para explorar. Procure uma área livre. Cada quadrado do mapa de proteção mede 16 por 16 blocos.", "compass"),
            lesson("Abra o FTB Chunks", "Abra o inventário e procure o ícone de mapa do FTB Chunks. Abra o gerenciador de terrenos. Se estiver no mapa grande do FTB, pressione C.", "filled_map"),
            lesson("Marque os quadrados", "Arraste com o botão esquerdo sobre a base e os baús. Confira se a área ficou no nome da sua equipe. O botão direito remove a proteção.", "oak_fence_gate"),
            lesson("Construa em equipe", "No inventário, abra o FTB Teams. Crie um grupo e convide pessoas de confiança. Revise quem pode quebrar blocos, abrir baús e usar portas.", "oak_door")
        ))
    );
}
