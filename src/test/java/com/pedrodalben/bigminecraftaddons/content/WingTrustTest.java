package com.pedrodalben.bigminecraftaddons.content;

import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static com.pedrodalben.bigminecraftaddons.content.WingRelease.*;

public class WingTrustTest {
    private static final long NOW = 1_800_000_000;
    private final WingReleaseTest fixture;
    private final KeyPair sessionKey;
    private final UUID player = UUID.randomUUID();
    public WingTrustTest() throws Exception {
        fixture = new WingReleaseTest();
        sessionKey = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
    }
    private Verified release(long sequence) throws Exception { return fixture.example(sequence); }
    private WingSession client() { return new WingSession(player,sessionKey.getPublic()); }
    private byte[] issue(WingSession session,Offer offer) throws Exception {
        return WingSession.issue(sessionKey.getPrivate(),player,session.hello(),offer,NOW);
    }
    @Test public void identityFreshnessAndBinding() throws Exception {
        var key = fixture.publicKey();
        var c = client();
        var first = release(42).offer();
        var response = issue(c,first);
        assertArrayEquals(first.header(),c.accept(response,key,NOW).header());
        assertThrows(Exception.class,() -> c.accept(response,key,NOW));
        assertThrows(Exception.class,() -> client().accept(response,key,NOW));
        assertThrows(Exception.class,() -> issue(client(),release(41).offer()));
        var wrongPlayer = client();
        var bad = WingSession.issue(sessionKey.getPrivate(),UUID.randomUUID(),wrongPlayer.hello(),first,NOW);
        assertThrows(Exception.class,() -> wrongPlayer.accept(bad,key,NOW));
        var wrongPeer = new WingSession(player,KeyPairGenerator.getInstance("Ed25519").generateKeyPair().getPublic());
        assertThrows(Exception.class,() -> wrongPeer.accept(issue(wrongPeer,first),key,NOW));
        var expired = client();
        assertThrows(Exception.class,() -> expired.accept(issue(expired,first),key,NOW+WingSession.LEASE));
        var future = client();
        assertThrows(Exception.class,() -> future.accept(issue(future,first),key,NOW-1));
        var switched = client();
        var replaced = issue(switched,first);
        System.arraycopy(release(43).offer().header(),0,replaced,0,HEADER);
        assertThrows(Exception.class,() -> switched.accept(replaced,key,NOW));
        var wrongRelease = client();
        assertThrows(Exception.class,() -> wrongRelease.accept(issue(wrongRelease,first),
                new WingReleaseTest().publicKey(),NOW));
        assertThrows(Exception.class,() -> WingSession.issue(sessionKey.getPrivate(),player,new byte[33],first,NOW));
        assertFalse(WingSession.local(new java.net.InetSocketAddress("192.0.2.1",25565)));
        assertTrue(WingSession.local(new java.net.InetSocketAddress("127.0.0.1",25565)));
    }
    @org.junit.jupiter.api.condition.EnabledOnOs(org.junit.jupiter.api.condition.OS.LINUX)
    @Test public void persistedAuthorityAndColdClient(@TempDir Path root) throws Exception {
        var key = fixture.publicKey();
        var previous = release(42);
        var reset = fixture.reset(43);
        var server = WingCache.server(root,key);
        var grant = new WingRecovery(previous,NOW);
        server.recover(previous,NOW,grant,fixture.approve(grant));
        server.commit(reset,NOW);
        assertThrows(Exception.class,() -> WingCache.server(root,key).commit(previous,NOW));
        var fresh = client();
        var proof = issue(fresh,reset.offer());
        var header = fresh.accept(proof,key,NOW).header();
        var cache = new WingCache(root,key);
        assertNull(cache.plan(header,NOW).hit().art());
        assertThrows(Exception.class,() -> new WingCache(root,key).commit(previous,NOW));
        var rollback = release(44);
        assertNotNull(server.commit(rollback,NOW).art());
        assertNotNull(cache.commit(rollback,NOW).art());
    }
    @org.junit.jupiter.api.condition.EnabledOnOs(org.junit.jupiter.api.condition.OS.LINUX)
    @Test public void cancellationAndDirectorySwap(@TempDir Path root) throws Exception {
        var key = fixture.publicKey();
        var cache = new WingCache(root,key);
        var first = release(42);
        var second = release(43);
        cache.commit(first,NOW);
        var calls = new AtomicInteger();
        assertThrows(Exception.class,() -> cache.commit(second,NOW,() -> calls.incrementAndGet()==1));
        assertEquals(2,calls.get());
        assertNotNull(cache.plan(first.offer().header(),NOW).hit());
        Path dir = root.resolve("bigminecraftaddons-content-v1");
        Path target = Files.createDirectory(root.resolve("other"));
        Path saved = root.resolve("saved");
        Path sentinel = Files.writeString(target.resolve("wing-v1.bin"),"keep");
        var swaps = new AtomicInteger();
        assertThrows(Exception.class,() -> cache.commit(second,NOW,() -> {
            if (swaps.incrementAndGet()==2) {
                try {
                    Files.move(dir,saved);
                    Files.createSymbolicLink(dir,target);
                } catch (Exception failed) { throw new AssertionError(failed); }
            }
            return true;
        }));
        assertEquals(2,swaps.get());
        assertEquals("keep",Files.readString(sentinel));
        assertArrayEquals(first.file(),Files.readAllBytes(saved.resolve("wing-v1.bin")));
        try (var files = Files.list(target)) { assertEquals(1,files.count()); }
    }
    @org.junit.jupiter.api.condition.EnabledOnOs(org.junit.jupiter.api.condition.OS.LINUX)
    @Test public void conflictingWriterAndLinkedLock(@TempDir Path root) throws Exception {
        var cache = new WingCache(root,fixture.publicKey());
        var first = release(42);
        var next = release(43);
        var concurrent = release(44);
        cache.commit(first,NOW);
        var dir = root.resolve("bigminecraftaddons-content-v1");
        var slot = dir.resolve("wing-v1.bin");
        var other = Files.write(dir.resolve("concurrent"),concurrent.file());
        AtomicInteger calls = new AtomicInteger();
        assertThrows(Exception.class,() -> cache.commit(next,NOW,() -> {
            if (calls.incrementAndGet()==2) {
                try { Files.move(other,slot,StandardCopyOption.REPLACE_EXISTING); }
                catch (Exception e) { throw new AssertionError(e); }
            }
            return true;
        }));
        assertArrayEquals(concurrent.file(),Files.readAllBytes(slot));
        var sentinel = Files.createFile(root.resolve("external"));
        Files.delete(dir.resolve("direct-v1.lock"));
        Files.createLink(dir.resolve("direct-v1.lock"),sentinel);
        assertThrows(Exception.class,() -> cache.commit(release(45),NOW));
        assertEquals(0,Files.size(sentinel));
        assertArrayEquals(concurrent.file(),Files.readAllBytes(slot));
    }
    @Test public void boundedWork() {
        var budget = new WingRequests<Object>();
        Object a = new Object();
        assertTrue(budget.begin(a,0));
        assertFalse(budget.begin(a,1));
        for (int i=0; i<7; i++) assertTrue(budget.begin(new Object(),1));
        assertFalse(budget.begin(new Object(),2));
        for (long t=1; t<8; t++)
            for (int i=0; i<8; i++) assertTrue(budget.begin(new Object(),t*1_000_000_000L));
        assertFalse(budget.begin(new Object(),9_000_000_000L));
        budget.prune(10_000_000_000L);
        assertFalse(budget.authorized(a,10_000_000_000L));
        budget.prune(21_000_000_000L);
        assertTrue(budget.begin(a,21_000_000_000L));
        budget.disconnect(a);
        assertFalse(budget.authorized(a,21_000_000_001L));
    }
}
