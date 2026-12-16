package com.pedrodalben.bigminecraftaddons.client.mission;

import static org.junit.jupiter.api.Assertions.*;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.Board;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.Entry;
import com.pedrodalben.bigminecraftaddons.mission.MissionPackets.Notice;
import com.pedrodalben.bigminecraftaddons.mission.ObjectivePins;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class CampaignGuideTest {
    private static Entry entry(String id, String group, int progress, boolean claimed, String lock) {
        return new Entry(id, false, id, 1, progress, ResourceLocation.withDefaultNamespace("paper"),
                1, claimed, group, "", lock);
    }

    private static final Entry PORT = entry("porto_p01", "intro", 1, true, "");
    private static final Entry WATER = entry("insignia_agua", "league", 0, false, "");
    private static final Entry PLANT = entry("insignia_planta", "league", 0, false, "");
    private static final Entry SHOP = entry("mercado", "extras", 0, false, "");

    private static Board board(Entry... entries) {
        return new Board(1, 22, 60000, "00:00", Notice.NONE, "", List.of(entries));
    }

    @Test void reconnectAfterMarinaRestoresIaraInsteadOfOptionalPreparation() {
        var b=board(PORT,entry("insignia_agua","league",1,false,""),
                entry("preparo_bosque","league",0,false,""),PLANT);
        var guide=new CampaignGuide();
        assertEquals(PLANT,guide.target(guide.visible(b,List.of())));
        guide.toggleStory();
        var restored=new CampaignGuide();
        assertEquals(PLANT,restored.target(restored.visible(b,List.of())));
        var after=board(PORT,entry("insignia_planta","league",1,false,""),
                entry("licenca_porto","league",0,false,""));
        assertEquals("licenca_porto",restored.target(restored.visible(after,List.of())).id());
    }

    @Test void noSavedPinNeededToStartAtTheGuide() {
        var first = entry("visita_inicial", "intro", 0, false, "");
        var locked = entry("porto_p01", "intro", 0, false, "Converse com a guia");
        var guide = new CampaignGuide();
        var pins = guide.visible(board(first, locked, SHOP), List.of());
        assertEquals(List.of(first), pins);
        assertEquals(first, guide.target(pins));
    }

    @Test void completedWaterDoesNotSendPlayerBackEvenIfPrizeIsPending() {
        var old = ObjectivePins.DEFAULT.toggle(ObjectivePins.Pin.of(WATER, 22));
        var guide = new CampaignGuide();
        var water = board(PORT, WATER, entry("insignia_planta","league",0,false,"Água"));
        assertEquals(WATER, guide.target(guide.visible(water, List.of())));
        var plant = board(PORT, entry("insignia_agua","league",1,false,""), PLANT);
        assertTrue(CampaignGuide.clean(old,plant,false).pins().isEmpty());
        assertEquals(PLANT, guide.target(guide.visible(plant,List.of())));
    }

    @Test void temporaryManualOverrideExpiresOnNextStageOrCompletion() {
        var guide = new CampaignGuide();
        var pins = guide.visible(board(PORT, WATER, SHOP), List.of(SHOP));
        assertEquals(WATER, guide.target(pins));
        guide.prefer(SHOP.id());
        assertEquals(SHOP,guide.target(pins));
        assertEquals(WATER,guide.target(guide.visible(board(PORT,WATER),List.of())));
        assertEquals(PLANT,guide.target(guide.visible(board(PORT,PLANT,SHOP),List.of(SHOP))));
    }

    @Test void unpinOnlyPausesTheCurrentStage() {
        var guide = new CampaignGuide();
        var water = board(PORT, WATER);
        guide.visible(water, List.of());
        guide.toggleStory();
        assertTrue(guide.visible(water,List.of()).isEmpty());
        assertEquals(PLANT, guide.target(guide.visible(board(PORT, PLANT),List.of())));
    }

    @Test void fullInventoryPrioritizesCollectingSuppliesBeforeCapture() {
        var pending = entry("porto_p04","intro",1,false,"");
        var capture = entry("primeira_captura","intro",0,false,"");
        var guide = new CampaignGuide();
        var pins = guide.visible(board(PORT,pending,capture), List.of());
        assertEquals(List.of(pending),pins);
        assertNull(guide.target(pins));
        assertEquals(capture,guide.target(guide.visible(board(PORT,capture),List.of())));
    }
}
