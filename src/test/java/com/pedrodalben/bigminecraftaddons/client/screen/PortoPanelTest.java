package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.*;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PortoPanelTest {
    static Entry entry(String id, int count) {
        return new Entry(id,false,id,1,count,ResourceLocation.withDefaultNamespace("paper"),
                1,false,"extras","","");
    }
    static Board board(Entry... entries) {
        return new Board(1,22,60000,"00:00",Notice.NONE,"",List.of(entries));
    }
    private static final Entry LICENSE=entry("licenca_porto",1);
    private static final Entry BASE=entry("descoberta_s08",0);
    private static final Entry BANK=entry("porto_p04",0);
    private static final Entry RANKED=entry("descoberta_c09",0);
    private static final Entry GYM=entry("descoberta_c08",0);

    @Test void recommendationsWaitForTheLicenseAndSkipCompletedVisitsEvenWhenUnclaimed() {
        assertNull(PortoPanel.suggest(board(entry("insignia_planta",1),BASE,BANK),"mercado"));
        assertEquals(BASE,PortoPanel.suggest(board(LICENSE,BANK,BASE),""));
        assertEquals(BANK,PortoPanel.suggest(board(LICENSE,BANK,BASE),"mercado"));
        assertEquals(BASE,PortoPanel.suggest(board(LICENSE,entry("porto_p04",1),BASE),"mercado"));
        assertNull(PortoPanel.suggest(board(LICENSE,entry("porto_p04",1)),"mercado"));
    }
    @Test void recommendationsRespectProgressionWithoutLockingTheVisit() {
        assertEquals(BASE,PortoPanel.suggest(board(LICENSE,BASE,GYM,RANKED),"lutas"));
        assertEquals(RANKED,PortoPanel.suggest(board(LICENSE,BASE,GYM,RANKED,entry("rota_18",1)),"lutas"));
        assertEquals(GYM,PortoPanel.suggest(board(LICENSE,BASE,GYM,RANKED,entry("rota_18",1),entry("rota_34",1)),"lutas"));
    }
}
