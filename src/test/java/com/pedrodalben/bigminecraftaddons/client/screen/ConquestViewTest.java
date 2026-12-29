package com.pedrodalben.bigminecraftaddons.client.screen;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConquestViewTest {
    private static final List<String> TEAM=List.of("Domínio • 1 h 2 min • Defesas 3",
            "garchomp • Normal", "corviknight • Normal", "rotom • Wash",
            "dragapult • Normal", "volcarona • Normal", "clefable • Normal");

    @Test void preservesEveryMemberAndFormInServerOrder() {
        var view=ConquestView.read("Líder do ginásio: Lua",TEAM,"",-1,false,-1,1000);
        assertEquals("Lua",view.name());
        assertEquals("3",view.defenses());
        assertEquals(6,view.members().size());
        assertEquals(new ConquestView.Member("cobblemon:rotom","Wash"),view.members().get(2));
        assertEquals("cobblemon:clefable",view.members().getLast().species());
        assertEquals("≈ 1 h 3 min",view.clock(61000));
    }

    @Test void clockUsesSnapshotAndMonotonicTimeAcrossMidnight() {
        var view=ConquestView.read("",TEAM,"Lua",7,false,86399910,1000);
        assertEquals("23:59:59",view.clock(1000));
        assertEquals("1d 00:00:00",view.clock(1090));
        assertEquals("1d 00:00:01",view.clock(2090));
        assertEquals("7",view.defenses());
    }

    @Test void distinguishesGuardianNewWinnerAndMissingInformation() {
        assertEquals("Sem conquista",ConquestView.read("",TEAM,"Guardião",2,true,-1,0).clock(90000));
        assertEquals("00:00:03",ConquestView.read("",TEAM,"Lua",0,false,0,0).clock(3000));
        var empty=ConquestView.read("",List.of(),"",-1,false,-1,0);
        assertTrue(empty.members().isEmpty());
        assertEquals("—",empty.clock(4000));
        assertEquals("—",ConquestView.read("Líder",List.of("Domínio • 0 h 0 min • Defesas 1"),
                "",-1,false,-1,0).clock(4000));
    }
}
