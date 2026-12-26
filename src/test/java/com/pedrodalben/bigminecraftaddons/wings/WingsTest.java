package com.pedrodalben.bigminecraftaddons.wings;

import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class WingsTest {
    private static final class Legacy { private static Object events; }
    private static final class Modular {
        private final Object events = new Object();
        private final java.util.List<Object> modules = java.util.List.of(events);
    }

    @Test void eventLayoutsAreExplicitAndNeverAssumeNoEvent() throws Exception {
        var legacy = new Legacy();
        var modular = new Modular();
        String name = Object.class.getName();
        assertSame(legacy, ActivityGates.resolveWorldModule(legacy, "0.1.0", name));
        assertSame(modular.events, ActivityGates.resolveWorldModule(modular, "0.3.3", name));
        assertThrows(NoSuchFieldException.class, () -> ActivityGates.resolveWorldModule(legacy, "future", name));
        assertThrows(NoSuchFieldException.class, () -> ActivityGates.resolveWorldModule(modular, "0.1.0", name));
        assertThrows(java.util.NoSuchElementException.class,
            () -> ActivityGates.resolveWorldModule(modular, "0.3.3", "invalid"));
    }

    @Test void integrationsMustExplicitlyReportNoRestriction() {
        assertFalse(ActivityGates.denied(Boolean.FALSE));
        assertTrue(ActivityGates.denied(Boolean.TRUE));
        assertTrue(ActivityGates.denied(null));
        assertTrue(ActivityGates.denied("false"));
    }

    @Test void stableKeysAndNoClientGrants() {
        assertEquals(16, Wings.ALL.size());
        assertEquals(0, Wings.index("basic"));
        for (int n=1; n<=15; n++) assertEquals(n,Wings.index(String.format(Locale.ROOT,"wing_%02d",n)));
        assertEquals(16, Wings.ALL.stream().map(Wings::name).distinct().count());
        assertEquals(-1,Wings.index(null));
        assertEquals(-1,Wings.index("wing_01 "));
        int mask = Wings.mask(Set.of("wing_03","wing_15","wing_16","WING_06","basic","vip"));
        for (int i=-1; i<=33; i++) assertEquals(i==3 || i==15, Wings.owned(mask,i));
        assertEquals(0,Wings.mask(Set.of()));
    }

    static final UUID OWNER = UUID.randomUUID();
    public static class Contract {
        public static boolean salesEnabled() { return true; }
        public static int version() { return 1; }
        public static CompletableFuture<Set<String>> wingsAsync(UUID uuid) {
            if (uuid == null) return CompletableFuture.failedFuture(new IllegalStateException("Storage unavailable"));
            return CompletableFuture.completedFuture(OWNER.equals(uuid) ? Set.of("wing_01", "wing_15", "unknown") : Set.of());
        }
    }
    public static final class Future extends Contract {
        public static int version() { return 2; }
    }

    public static final class Closed extends Contract {
        public static boolean salesEnabled() { return false; }
    }

    @Test void closingShopPreservesOwnedSkins() {
        assertEquals(new GemRights(0x8002, false), GemRights.query(OWNER, Closed.class.getName()).join());
    }

    public static final class Slow extends Contract {
        static final CompletableFuture<Set<String>> RESULT = new CompletableFuture<>();
        public static CompletableFuture<Set<String>> wingsAsync(UUID uuid) { return RESULT; }
    }

    @Test void shopDoesNotBlockTickOrAssumeAReceipt() {
        var pending = GemRights.query(OWNER,Slow.class.getName());
        assertFalse(pending.isDone());
        Slow.RESULT.complete(Set.of("wing_03"));
        assertEquals(new GemRights(8,true), pending.getNow(null));
    }

    @Test void contractIsVersionedAndDoesNotShareRights() {
        String api = Contract.class.getName();
        assertEquals(new GemRights(0x8002, true), GemRights.query(OWNER,api).getNow(null));
        assertEquals(new GemRights(0, true), GemRights.query(UUID.randomUUID(),api).getNow(null));
        assertEquals(new GemRights(0, false), GemRights.query(OWNER,Future.class.getName()).getNow(null));
        assertEquals(new GemRights(0, false), GemRights.query(null,api).getNow(null));
        assertEquals(new GemRights(0, false), GemRights.query(OWNER,"absent.GemsApi").getNow(null));
    }

    @Test void onlyAnOwnedAppearanceCanBeRestored() {
        for (int mask : new int[]{0, 1, 0x8000, 0xFFFF}) {
            assertEquals(-1, Wings.display(-1, mask));
            assertEquals(-1, Wings.display(16, mask));
            for (int saved = 0; saved < Wings.ALL.size(); saved++) {
                int display = Wings.display(saved, mask);
                assertEquals(Wings.owned(mask, saved) ? saved : -1, display);
            }
        }
    }

    @Test void collectionReplyCanCarryAnEmptyCollectionWithoutGrantingAnyWing() {
        var reply = new WingFrame(OWNER, -1, false, 0, true, WingFrame.COLLECTION | 2);
        assertTrue(reply.opensCollection());
        assertEquals(0, reply.mask());
        assertEquals(2, reply.flightStatus());
        assertFalse(new WingFrame(OWNER, -1, false, 0, false, 0).opensCollection());
    }

    @Test void regionRestrictions() {
        assertTrue(FlightZones.permits(Map.of(),true));
        assertFalse(FlightZones.permits(Map.of(),false));
        assertTrue(FlightZones.permits(Map.of("visitor-flight","ALLOW"),false));
        assertFalse(FlightZones.permits(Map.of("allow-elytra","DENY"),true));
        assertFalse(FlightZones.permits(Map.of("allow-flight-inside","DENY","allow-elytra","ALLOW"),true));
        assertFalse(FlightZones.permits(Map.of("allow-elytra","invalid"),true));
    }

    @Test void eachWingHasItsOwnSilhouetteAndIcon() throws IOException {
        var textures = Path.of(System.getProperty("expedition.art"),"wings");
        var silhouettes = new HashSet<String>();
        for (var wing : Wings.ALL) {
            var image = ImageIO.read(textures.resolve(wing.id()+".png").toFile());
            var icon = ImageIO.read(textures.resolve(wing.id()+"_icon.png").toFile());
            assertEquals(40,image.getWidth());
            assertEquals(48,image.getHeight());
            assertEquals(48,icon.getWidth());
            assertEquals(32,icon.getHeight());
            StringBuilder shape = new StringBuilder();
            for (int x=0; x<40; x++) for (int y=0; y<48; y++)
                shape.append(image.getRGB(x,y)>>>24 == 0 ? ' ' : '#');
            assertTrue(shape.toString().chars().filter(c -> c=='#').count() > 140);
            assertTrue(silhouettes.add(shape.toString()),wing.id());
        }
    }
}
