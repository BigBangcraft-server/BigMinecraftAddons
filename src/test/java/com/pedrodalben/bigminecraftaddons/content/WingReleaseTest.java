package com.pedrodalben.bigminecraftaddons.content;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static com.pedrodalben.bigminecraftaddons.content.WingRelease.*;
import static java.nio.charset.StandardCharsets.US_ASCII;

public class WingReleaseTest {
    private static final String NORMAL = "{\"id\":\"wing_01\",\"preset\":\"normal\"}";
    private static final long NOW = 1_800_000_000;
    private final KeyPair key;
    public WingReleaseTest() throws Exception { key = KeyPairGenerator.getInstance("Ed25519").generateKeyPair(); }

    private static void chunk(DataOutputStream out, String name, byte[] data) throws Exception {
        CRC32 crc = new CRC32();
        crc.update(name.getBytes(US_ASCII));
        crc.update(data);
        out.writeInt(data.length);
        out.writeBytes(name);
        out.write(data);
        out.writeInt((int)crc.getValue());
    }
    private static byte[] png(int width, int bytes, boolean extra) throws Exception {
        var file = new ByteArrayOutputStream();
        var out = new DataOutputStream(file);
        out.writeLong(0x89504e470d0a1a0aL);
        chunk(out,"IHDR",ByteBuffer.allocate(13).putInt(width).putInt(48).putInt(0x08060000).put((byte)0).array());
        var compressed = new ByteArrayOutputStream();
        try (var z = new DeflaterOutputStream(compressed)) {
            byte[] raw = new byte[bytes];
            raw[4] = (byte)255;
            z.write(raw);
        }
        chunk(out,"IDAT",compressed.toByteArray());
        if (extra) chunk(out,"tEXt",new byte[3]);
        chunk(out,"IEND",new byte[0]);
        return file.toByteArray();
    }

    private byte[] signed(long seq,String model,byte[] png,int badHash) throws Exception {
        byte[] json = model.getBytes(US_ASCII);
        byte[] data = ByteBuffer.allocate(json.length+png.length).put(json).put(png).array();
        byte[] raw = ByteBuffer.allocate(HEADER-64).put("BigMonCraft/HML/1.21.1/wing_01/v1\0".getBytes(US_ASCII))
                .putLong(seq).putLong(NOW+3600).putInt(json.length).putInt(png.length)
                .put(hash(json)).put(hash(png)).put(hash(data)).array();
        if (badHash > 0) raw[raw.length-32*badHash] ^= 1;
        var signer = Signature.getInstance("Ed25519");
        signer.initSign(key.getPrivate());
        signer.update(raw);
        return ByteBuffer.allocate(HEADER+data.length).put(raw).put(signer.sign()).put(data).array();
    }

    byte[] approve(WingRecovery request) throws Exception {
        var sig = Signature.getInstance("Ed25519");
        sig.initSign(key.getPrivate());
        sig.update(request.message());
        return sig.sign();
    }
    PublicKey publicKey() { return key.getPublic(); }
    Verified example(long seq) throws Exception { return parse(signed(seq,NORMAL,png(40,7728,false),0)); }
    Verified reset(long seq) throws Exception { return parse(signed(seq,NORMAL.replace("normal","base"),new byte[0],0)); }

    private Verified parse(byte[] b) throws Exception { return WingCache.parse(b,key.getPublic(),NOW); }

    @Test public void rejectEvenWhenSigned() throws Exception {
        var image = png(40,161*48,false);
        var ok = signed(2,NORMAL,image,0);
        assertEquals(0xff000000,parse(ok).art().abgr()[0]);
        assertEquals(1920,parse(ok).art().abgr().length);
        assertThrows(Exception.class,() -> WingCache.parse(ok,key.getPublic(),NOW+3600));
        assertThrows(Exception.class,() -> WingCache.parse(ok,key.getPublic(),NOW-700000));
        assertThrows(Exception.class,() -> new WingReleaseTest().parse(ok));
        for (int at : new int[]{0,HEADER-1,HEADER,ok.length-1}) {
            byte[] changed = ok.clone();
            changed[at] ^= 1;
            assertThrows(Exception.class,() -> parse(changed));
        }
        for (int n : new int[]{0,HEADER-1,HEADER,ok.length-1,ok.length+1,HEADER+LIMIT+1})
            assertThrows(Exception.class,() -> parse(Arrays.copyOf(ok,n)));
        for (int i : new int[]{1,2,3}) {
            var bad = signed(2,NORMAL,image,i);
            assertThrows(Exception.class,() -> parse(bad));
        }
        for (String change : List.of("wing_16","../wing_01","a.jar","https://x","a.glsl","a.class",
                "wing_01\",\"id\":\"wing_01","wing_01\",\"script\":\"x")) {
            var bad = signed(2,NORMAL.replace("wing_01",change),image,0);
            assertThrows(Exception.class,() -> parse(bad));
        }
        for (byte[] invalid : List.of(png(41,7728,false),png(40,7727,false),png(40,1000000,false),
                png(40,7728,true),new byte[0],new byte[]{80,75,3,4},Arrays.copyOf(image,image.length+1))) {
            var bad = signed(2,NORMAL,invalid,0);
            assertThrows(Exception.class,() -> parse(bad));
        }
        image[30] ^= 1;
        assertThrows(Exception.class,() -> parse(signed(2,NORMAL,image,0)));
    }

    @org.junit.jupiter.api.condition.EnabledOnOs(org.junit.jupiter.api.condition.OS.LINUX)
    @Test public void isolatedCachesReplayRevocationAndRollback(@TempDir Path root) throws Exception {
        var a = new WingCache(Files.createDirectory(root.resolve("a")),key.getPublic());
        var b = new WingCache(Files.createDirectory(root.resolve("b")),key.getPublic());
        var image = png(40,7728,false);
        var first = parse(signed(1,NORMAL,image,0));
        var next = parse(signed(2,NORMAL.replace("normal","thin"),image,0));
        var reset = parse(signed(3,NORMAL.replace("normal","base"),new byte[0],0));
        var restore = parse(signed(4,NORMAL,image,0));
        assertNull(a.plan(first.offer().header(),NOW).hit());
        a.commit(first,NOW);
        assertArrayEquals(first.file(),a.plan(first.offer().header(),NOW).hit().file());
        assertNull(b.plan(first.offer().header(),NOW).hit());
        b.commit(first,NOW);
        assertNull(a.plan(next.offer().header(),NOW).hit()); // connection stops before body
        assertNotNull(a.plan(first.offer().header(),NOW).hit());
        assertEquals(.45f,a.commit(next,NOW).art().depth());
        assertThrows(Exception.class,() -> a.commit(first,NOW));
        assertThrows(Exception.class,() -> a.commit(parse(signed(2,NORMAL,image,0)),NOW));
        assertNull(a.commit(reset,NOW).art());
        assertThrows(Exception.class,() -> a.plan(next.offer().header(),NOW));
        assertNotNull(b.plan(first.offer().header(),NOW).hit());
        assertArrayEquals(first.art().abgr(),a.commit(restore,NOW).art().abgr());
        byte[] truncated = Arrays.copyOf(restore.file(),HEADER+2);
        Files.write(root.resolve("a/bigminecraftaddons-content-v1/wing-v1.bin"),truncated);
        assertNull(a.plan(restore.offer().header(),NOW).hit());
        assertThrows(Exception.class,() -> a.commit(next,NOW));
        assertNotNull(a.commit(restore,NOW));
    }

    @org.junit.jupiter.api.condition.EnabledOnOs(org.junit.jupiter.api.condition.OS.LINUX)
    @Test public void signedResetNeedsNoReply(@TempDir Path root) throws Exception {
        var cache = new WingCache(root,key.getPublic());
        var old = parse(signed(1,NORMAL,png(40,7728,false),0));
        cache.commit(old,NOW);
        String base = NORMAL.replace("normal","base");
        for (int i = 1; i <= 3; i++) {
            byte[] bad = Arrays.copyOf(signed(2,base,new byte[0],i),HEADER);
            assertThrows(Exception.class,() -> cache.plan(bad,NOW));
            assertNotNull(cache.plan(old.offer().header(),NOW).hit());
        }
        byte[] reset = Arrays.copyOf(signed(2,base,new byte[0],0),HEADER);
        var plan = cache.plan(reset,NOW);
        // No body arrives. Reopen the cache before trying a prior release.
        var reopened = new WingCache(root,key.getPublic());
        assertThrows(Exception.class,() -> reopened.plan(old.offer().header(),NOW));
        assertNotNull(plan.hit());
        assertNull(plan.hit().art());
        assertNotNull(reopened.plan(reset,NOW).hit());
    }

    @org.junit.jupiter.api.condition.EnabledOnOs(org.junit.jupiter.api.condition.OS.LINUX)
    @Test public void hardLinkTargetIsPreserved(@TempDir Path root) throws Exception {
        var cache = new WingCache(root,key.getPublic());
        var old = parse(signed(1,NORMAL,png(40,7728,false),0));
        cache.commit(old,NOW);
        Path dir = root.resolve("bigminecraftaddons-content-v1");
        Path sentinel = root.resolve("outside");
        var next = example(2);
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        assertThrows(IllegalArgumentException.class,() -> cache.commit(next,NOW,() -> {
            if (calls.incrementAndGet() == 2) {
                try (var files = Files.list(dir)) {
                    var pending = files.filter(f -> f.getFileName().toString().startsWith("pending-"))
                            .findFirst().orElseThrow();
                    Files.createLink(sentinel,pending);
                } catch (IOException error) { throw new AssertionError(error); }
            }
            return true;
        }));
        assertEquals(2,calls.get());
        assertArrayEquals(old.file(),Files.readAllBytes(dir.resolve("wing-v1.bin")));
        assertArrayEquals(next.file(),Files.readAllBytes(sentinel));
        assertNotNull(new WingCache(root,key.getPublic()).plan(old.offer().header(),NOW).hit());
        assertEquals(2,Files.getAttribute(sentinel,"unix:nlink"));
    }

    @Test public void twoConnectionsAndDeadline() throws Exception {
        var release = parse(signed(8,NORMAL,png(40,7728,false),0));
        var sessions = new WingRequests<Object>();
        Object a = new Object(), b = new Object();
        byte[] digest = release.offer().totalHash();
        sessions.offer(a,0);
        sessions.offer(b,0);
        assertNull(sessions.claim(new Object(),digest,release,1,NOW));
        byte[] body = sessions.claim(a,digest,release,1,NOW);
        assertEquals(1,body[0]);
        assertArrayEquals(release.file(),verify(release.offer(),Arrays.copyOfRange(body,1,body.length),NOW).file());
        assertNull(sessions.claim(a,digest,release,2,NOW));
        assertNotNull(sessions.claim(b,digest,release,2,NOW));
        sessions.offer(a,0);
        assertNull(sessions.claim(a,digest,release,10_000_000_000L,NOW));
        sessions.offer(a,0);
        assertNull(sessions.claim(a,new byte[32],release,1,NOW));
        assertNull(sessions.claim(a,digest,release,2,NOW));
        sessions.offer(b,0);
        sessions.disconnect(b);
        assertNull(sessions.claim(b,digest,release,1,NOW));
    }

    @org.junit.jupiter.api.condition.EnabledOnOs(org.junit.jupiter.api.condition.OS.LINUX)
    @Test public void refuseSymlinks(@TempDir Path root) throws Exception {
        Path target = Files.createDirectory(root.resolve("outside"));
        Path dir = root.resolve("bigminecraftaddons-content-v1");
        Files.createSymbolicLink(dir,target);
        assertThrows(Exception.class,() -> new WingCache(root,key.getPublic()));
        Files.delete(dir);
        var cache = new WingCache(root,key.getPublic());
        var candidate = parse(signed(7,NORMAL,png(40,7728,false),0));
        Path sentinel = Files.writeString(target.resolve("sentinel"),"unchanged");
        Files.createSymbolicLink(dir.resolve("wing-v1.bin"),sentinel);
        assertThrows(Exception.class,() -> cache.commit(candidate,NOW));
        assertEquals("unchanged",Files.readString(sentinel));
    }
}
