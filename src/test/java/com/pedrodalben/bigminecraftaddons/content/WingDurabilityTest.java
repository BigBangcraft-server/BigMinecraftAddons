package com.pedrodalben.bigminecraftaddons.content;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

public class WingDurabilityTest {
    private static final long NOW = 1_800_000_000;
    private final WingReleaseTest fixture;
    public WingDurabilityTest() throws Exception { fixture = new WingReleaseTest(); }

    @Test public void unsupportedBackend(@TempDir Path root) {
        assertFalse(WingCache.supported("Windows 11",root));
        assertFalse(WingCache.supported("Mac OS X",root));
        assertFalse(WingCache.supported("Linux",root.resolve("absent")));
        if (!System.getProperty("os.name").equals("Linux")) {
            assertThrows(IOException.class,() -> new WingCache(root,fixture.publicKey()));
            assertFalse(Files.exists(root.resolve("bigminecraftaddons-content-v1")));
        }
    }
    @Test public void grantBindingAndExpiry() throws Exception {
        var old = fixture.example(42);
        var next = fixture.reset(43);
        var grant = new WingRecovery(next,NOW);
        var signature = fixture.approve(grant);
        assertThrows(Exception.class,() -> grant.consume(old,fixture.publicKey(),NOW,signature));
        assertThrows(Exception.class,() -> grant.consume(next,fixture.publicKey(),NOW+300,signature));
        assertThrows(Exception.class,() -> new WingRecovery(next,NOW).consume(next,fixture.publicKey(),NOW,signature));
        assertThrows(Exception.class,() -> grant.consume(next,new WingReleaseTest().publicKey(),NOW,signature));
        grant.consume(next,fixture.publicKey(),NOW,signature);
        assertThrows(Exception.class,() -> grant.consume(next,fixture.publicKey(),NOW,signature));
    }
    @EnabledOnOs(OS.LINUX)
    @Test public void lostHistoryAndOldBootHash(@TempDir Path root) throws Exception {
        var key = fixture.publicKey();
        var old = fixture.example(42);
        var reset = fixture.reset(43);
        var first = WingCache.server(root,key);
        var grant = new WingRecovery(old,NOW);
        byte[] oldSignature = fixture.approve(grant);
        first.recover(old,NOW,grant,oldSignature);
        first.commit(reset,NOW);
        var client = new WingCache(root,key);
        client.plan(reset.offer().header(),NOW);
        Files.delete(root.resolve("bigminecraftaddons-hml-direct-authority-v1/wing-v1.bin"));
        Files.delete(root.resolve("bigminecraftaddons-content-v1/wing-v1.bin"));
        // Even after the operator supplies the old, matching digest, commit must refuse an empty store.
        var reopened = WingCache.server(root,key);
        assertThrows(WingCache.MissingHistory.class,() -> reopened.commit(old,NOW));
        assertThrows(Exception.class,() -> reopened.recover(old,NOW,new WingRecovery(old,NOW),oldSignature));
        assertThrows(Exception.class,() -> reopened.recover(old,NOW,grant,oldSignature));
        var fresh = new WingRecovery(reset,NOW);
        assertNull(reopened.recover(reset,NOW,fresh,fixture.approve(fresh)).art());
        assertThrows(Exception.class,() -> WingCache.server(root,key).commit(old,NOW));
    }
    @EnabledOnOs(OS.LINUX)
    @Test public void failedDirectorySync(@TempDir Path root) throws Exception {
        var key = fixture.publicKey();
        var old = fixture.example(42);
        var reset = fixture.reset(43);
        new WingCache(root,key).commit(old,NOW);
        var failures = new AtomicInteger();
        var fault = new WingCache(root,key,false,channel -> {
            failures.incrementAndGet();
            throw new IOException("injected directory force failure");
        });
        assertThrows(IOException.class,() -> fault.plan(reset.offer().header(),NOW));
        Path slot = root.resolve("bigminecraftaddons-content-v1/wing-v1.bin");
        assertArrayEquals(reset.file(),Files.readAllBytes(slot));
        assertThrows(IOException.class,() -> fault.plan(reset.offer().header(),NOW));
        assertEquals(2,failures.get());
        var reopened = new WingCache(root,key);
        assertThrows(Exception.class,() -> reopened.commit(old,NOW));
        assertNull(reopened.plan(reset.offer().header(),NOW).hit().art());
    }
    @EnabledOnOs(OS.LINUX)
    @Test public void completedOrphanOnly(@TempDir Path root) throws Exception {
        var key = fixture.publicKey();
        var cache = new WingCache(root,key);
        var old = fixture.example(42);
        var next = fixture.example(43);
        cache.commit(old,NOW);
        Path dir = root.resolve("bigminecraftaddons-content-v1");
        Path moved = root.resolve("interrupted");
        var calls = new AtomicInteger();
        assertThrows(Exception.class,() -> cache.commit(next,NOW,() -> {
            if (calls.incrementAndGet()!=2) return true;
            // Hide the directory during cleanup, simulating a completed temp surviving interruption.
            try { Files.move(dir,moved); }
            catch (IOException error) { throw new AssertionError(error); }
            return false;
        }));
        Files.move(moved,dir);
        Path orphan;
        try (var files = Files.list(dir)) {
            orphan = files.filter(f -> f.getFileName().toString().startsWith("pending-")).findFirst().orElseThrow();
        }
        Path copy = Files.copy(orphan,dir.resolve("pending-"+UUID.randomUUID()+"-"+"0".repeat(64)),
                StandardCopyOption.COPY_ATTRIBUTES);
        Path partial = Files.writeString(dir.resolve("pending-"+UUID.randomUUID()),"unknown");
        Path other = Files.writeString(root.resolve("outside"),"preserve");
        Path link = Files.createSymbolicLink(dir.resolve("pending-"+UUID.randomUUID()+"-"+"1".repeat(64)),other);
        var reopened = new WingCache(root,key);
        assertArrayEquals(old.file(),reopened.plan(old.offer().header(),NOW).hit().file());
        assertFalse(Files.exists(orphan));
        assertArrayEquals(next.file(),Files.readAllBytes(copy));
        assertEquals("unknown",Files.readString(partial));
        assertTrue(Files.isSymbolicLink(link));
        assertEquals("preserve",Files.readString(other));
    }
}
