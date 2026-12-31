package com.pedrodalben.bigminecraftaddons.menu;

import com.pedrodalben.bigminecraftaddons.wardrobe.FittingFrame;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BenefitDisplayTest {
    @Test void onlyPaidBagsCountRegardlessOfSkin() {
        var first = new FittingFrame.Item("mochila_treinador",true,false);
        var second = new FittingFrame.Item("mochila_polar",true,true);
        var locked = new FittingFrame.Item("mochila_raio",false,false);
        var hat = new FittingFrame.Item("head_lamp",true,true);
        assertEquals(2,BenefitDisplay.bags(new FittingFrame(List.of(first,second,locked,hat))));
        assertEquals(0,BenefitDisplay.bags(new FittingFrame(List.of(locked))));
        assertEquals(-1,BenefitDisplay.bags(new FittingFrame(List.of(first,first))));
        assertEquals(-1,BenefitDisplay.bags(new FittingFrame(List.of(hat))));
        assertEquals(-1,BenefitDisplay.bags(null));
        assertEquals("1 baú • 54 espaços",BenefitDisplay.capacity(1));
        assertEquals("2 baús • 108 espaços",BenefitDisplay.capacity(2));
        assertEquals("12 baús • 648 espaços",BenefitDisplay.capacity(12));
        assertEquals("Sem confirmação",BenefitDisplay.capacity(-1));
    }

    @Test void statusExpiresWithoutServerConfirmation() {
        assertTrue(BenefitDisplay.fresh(2999));
        assertFalse(BenefitDisplay.fresh(3000));
        assertFalse(BenefitDisplay.fresh(-1));
        assertEquals("0:00",BenefitDisplay.clock(-5));
        assertEquals("0:05",BenefitDisplay.clock(5));
        assertEquals("30:00",BenefitDisplay.clock(1800));
    }
}
