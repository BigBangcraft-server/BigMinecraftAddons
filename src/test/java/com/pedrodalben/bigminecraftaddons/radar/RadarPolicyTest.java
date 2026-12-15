package com.pedrodalben.bigminecraftaddons.radar;

import static com.cobblemon.mod.common.api.pokedex.PokedexEntryProgress.*;
import static com.pedrodalben.bigminecraftaddons.radar.RadarPolicy.Signal.*;
import static org.junit.jupiter.api.Assertions.*;

import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

final class RadarPolicyTest {
    private static final ResourceLocation A = ResourceLocation.parse("cobblemon:a");
    private static final ResourceLocation B = ResourceLocation.parse("cobblemon:b");

    @Test void noDiscoveryStillHasAnIcon() {
        var policy = new RadarPolicy();
        assertEquals(UNKNOWN, policy.resolve(A, UNREGISTERED, 1));
        assertEquals(UNKNOWN, policy.resolve(A, null, 1));
        assertEquals(SPECIES, policy.resolve(A, SEEN, 1));
        assertEquals(SPECIES, policy.resolve(A, OWNED, 1));
    }

    @Test void eventRestrictionsNeverUnlockTheSpecies() {
        var policy = new RadarPolicy();
        policy.hide(A, 30);
        policy.hide(A, 20);
        assertEquals(HIDDEN, policy.resolve(A, OWNED, 25));
        assertEquals(UNKNOWN, policy.resolve(B, UNREGISTERED, 25));
        assertEquals(SPECIES, policy.resolve(B, SEEN, 25));
        policy.hideAll(29);
        policy.restore(A);
        assertEquals(HIDDEN, policy.resolve(A, UNREGISTERED, 28));
        assertEquals(UNKNOWN, policy.resolve(A, UNREGISTERED, 29));
        policy.hide(B, 31);
        assertEquals(SPECIES, policy.resolve(B, OWNED, 31));
        policy.hideAll(40);
        policy.reset();
        assertEquals(UNKNOWN, policy.resolve(A, UNREGISTERED, 32));
    }

    @Test void packetsHaveNoDefaultPermissionForMissingContacts() {
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            RadarFrame.CODEC.encode(buffer, new RadarFrame(Set.of(a), Set.of(b)));
            var frame = RadarFrame.CODEC.decode(buffer);
            assertEquals(SPECIES, frame.signal(a));
            assertEquals(UNKNOWN, frame.signal(b));
            assertEquals(HIDDEN, frame.signal(UUID.randomUUID()));
            assertFalse(buffer.isReadable());
            buffer.writeVarInt(RadarFrame.LIMIT + 1);
            assertThrows(IllegalArgumentException.class, () -> RadarFrame.CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }

    @Test void embeddedIconsCoverTheNationalDexWithoutAResourcePack() throws IOException {
        var root = Path.of(System.getProperty("radar.icons"));
        var index = new IconIndex();
        try (var files = Files.walk(root)) {
            var images = files.filter(path -> path.toString().endsWith(".png")).toList();
            assertEquals(2945, images.size());
            for (var image : images) {
                index.add(IconIndex.ROOT + "/" + root.relativize(image).toString().replace('\\', '/'));
            }
        }
        assertEquals(1025, index.size());
        for (int i = 1; i <= 1025; i++) {
            String icon = index.path(i);
            assertNotNull(icon, "Missing species " + i);
            assertFalse(icon.contains("shiny"));
            assertFalse(icon.contains("gigantamax"));
        }
    }

    @Test void actualFormAndRarityCannotChooseTheRepresentative() {
        var index = new IconIndex();
        for (String path : new String[]{"0001_a/a_shiny", "0001_a/a_gigantamax", "0001_a/a_extra",
                "0001_a/a", "0002_b/b_shiny", "0003_cc/base/c_c", "0003_cc/c_c_rare",
                "0004_d/d_f", "0004_d/d_m", "0005_e/e_gigantamax", "ignore"}) {
            index.add(IconIndex.ROOT + "/" + path + ".png");
        }
        assertTrue(index.path(1).endsWith("/a.png"));
        assertTrue(index.path(3).endsWith("/base/c_c.png"));
        assertTrue(index.path(4).endsWith("/d_f.png"));
        assertNull(index.path(2));
        assertNull(index.path(5));
        assertEquals(3, index.size());
    }
}
