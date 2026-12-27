package com.pedrodalben.bigminecraftaddons.content;

import net.fabricmc.loader.api.FabricLoader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** Fixed order = logical files visual/wing_01.json and textures/wings/wing_01.png.
 * No archive, filename, variable object graph, URL or general JSON parser. */
public final class WingRelease {
    private static final byte[] DOMAIN = ascii("BigMonCraft/HML/1.21.1/wing_01/v1\0");
    public static final int HEADER = DOMAIN.length + 24 + 96 + 64;
    public static final int LIMIT = 8192;
    private static final int ROW = 1 + 40 * 4;
    private static final String RESET = "{\"id\":\"wing_01\",\"preset\":\"base\"}";

    private static byte[] ascii(String s) { return s.getBytes(StandardCharsets.US_ASCII); }
    static void require(boolean condition) {
        if (!condition) throw new IllegalArgumentException("Invalid wing release");
    }
    public static PublicKey anchor() throws Exception {
        // Read only this mod's build metadata, never a resource pack or the peer's key.
        var metadata = FabricLoader.getInstance().getModContainer("bigminecraftaddons").orElseThrow().getMetadata();
        var pin = metadata.getCustomValue("bigminecraftaddons:wing_public_v1");
        require(pin != null && pin.getAsString().matches("302a300506032b6570032100[0-9a-f]{64}"));
        byte[] der = HexFormat.of().parseHex(pin.getAsString());
        return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(der));
    }
    static byte[] hash(byte[] data) throws GeneralSecurityException {
        return MessageDigest.getInstance("SHA-256").digest(data);
    }
    private static byte[] take(ByteBuffer b, int n) {
        byte[] out = new byte[n];
        b.get(out);
        return out;
    }
    public record Offer(long sequence, long expires, int json, int png, byte[] modelHash,
                        byte[] imageHash, byte[] totalHash, byte[] header) {
        public boolean current(long now) { return expires > now && expires - now <= 7 * 86400L; }
        public boolean permits(Offer next) {
            return next.sequence > sequence || Arrays.equals(header, next.header);
        }
    }
    public record Art(float depth, int[] abgr) {}
    public record Verified(Offer offer, Art art, byte[] file) {}

    // Expired signed headers are still the local high water mark.
    static Offer inspect(byte[] header, PublicKey key) throws GeneralSecurityException {
        require(header.length == HEADER);
        Signature s = Signature.getInstance("Ed25519");
        s.initVerify(key);
        s.update(header,0,HEADER-64);
        require(s.verify(header,HEADER-64,64));
        ByteBuffer b = ByteBuffer.wrap(header);
        require(Arrays.equals(take(b,DOMAIN.length),DOMAIN));
        long seq = b.getLong(), expires = b.getLong();
        int json = b.getInt(), png = b.getInt();
        require(seq > 0 && expires > 0 && json > 0 && json <= 64 && png >= 0 && png <= LIMIT-json);
        return new Offer(seq,expires,json,png,take(b,32),take(b,32),take(b,32),header);
    }

    static Verified resetFromHeader(Offer offer, long now) throws Exception {
        require(offer.png() == 0);
        return verify(offer,ascii(RESET),now);
    }

    public static Verified verify(Offer offer, byte[] body, long now) throws Exception {
        require(offer.current(now) && body.length == offer.json + offer.png);
        require(Arrays.equals(hash(body),offer.totalHash));
        ByteBuffer b = ByteBuffer.wrap(body);
        byte[] json = take(b,offer.json), png = take(b,offer.png);
        require(Arrays.equals(hash(json),offer.modelHash) && Arrays.equals(hash(png),offer.imageHash));
        String text = new String(json, StandardCharsets.US_ASCII);
        Art art;
        if (text.equals(RESET)) {
            require(png.length == 0);
            art = null;
        } else {
            float depth = switch (text) {
                case "{\"id\":\"wing_01\",\"preset\":\"thin\"}" -> .45f;
                case "{\"id\":\"wing_01\",\"preset\":\"normal\"}" -> .8f;
                case "{\"id\":\"wing_01\",\"preset\":\"thick\"}" -> 1.25f;
                default -> throw new IllegalArgumentException("Unknown model");
            };
            art = new Art(depth,decode(png));
        }
        return new Verified(offer,art,ByteBuffer.allocate(HEADER+body.length).put(offer.header).put(body).array());
    }

    // Only RGBA8, filter zero, non-interlaced, no ancillary chunks. No native image decoder.
    private static byte[] chunk(ByteBuffer b, int type) {
        require(b.remaining() >= 12);
        int n = b.getInt(), start = b.position();
        require(n >= 0 && n <= b.remaining()-8 && b.getInt() == type);
        byte[] data = take(b,n);
        CRC32 crc = new CRC32();
        crc.update(b.array(),start,n+4);
        require((int)crc.getValue() == b.getInt());
        return data;
    }
    private static int[] decode(byte[] png) throws DataFormatException {
        ByteBuffer b = ByteBuffer.wrap(png);
        require(b.remaining() >= 8 && b.getLong() == 0x89504e470d0a1a0aL);
        require(Arrays.equals(chunk(b,0x49484452), HexFormat.of().parseHex("00000028000000300806000000")));
        byte[] compressed = chunk(b,0x49444154);
        require(chunk(b,0x49454e44).length == 0 && !b.hasRemaining());
        byte[] raw = new byte[ROW*48+1];
        Inflater z = new Inflater();
        try {
            z.setInput(compressed);
            int size = z.inflate(raw);
            require(size == raw.length-1 && z.finished() && z.getRemaining() == 0);
        } finally { z.end(); }
        int[] pixels = new int[40*48];
        boolean visible = false;
        for (int y=0; y<48; y++) {
            require(raw[y*ROW] == 0);
            for (int x=0; x<40; x++) {
                int p=y*ROW+1+x*4;
                pixels[y*40+x]=(raw[p]&255) | ((raw[p+1]&255)<<8) | ((raw[p+2]&255)<<16) | (raw[p+3]<<24);
                visible |= (raw[p+3]&255) >= 128;
            }
        }
        require(visible);
        return pixels;
    }
}
