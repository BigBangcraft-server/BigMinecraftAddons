package com.pedrodalben.bigminecraftaddons.menu;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SkillProgressTest {
    @Test void preservesServerValuesAndStatus() {
        var p = SkillProgress.parse(new String[]{"Somente observação", "|||······· 35%", "10,5 XP total", "Faltam 19,5 XP"});
        assertEquals(new SkillProgress(35,"Somente observação","10,5 XP total","Faltam 19,5 XP"), p);
        assertEquals(0, SkillProgress.parse(new String[]{"·········· 0%", "0 XP total", "Faltam 1020 XP"}).percent());
    }

    @Test void skipsDerivedMaxAndIncompleteBars() {
        assertNull(SkillProgress.parse(new String[]{"Nível máximo", "50 XP total"}));
        assertNull(SkillProgress.parse(new String[]{"Média dos níveis de","Pesca","Reparo"}));
        assertNull(SkillProgress.parse(new String[]{"·········· 0%"}));
        assertNull(SkillProgress.parse(new String[]{"|||||||||| 101%", "a", "b"}));
    }
}
