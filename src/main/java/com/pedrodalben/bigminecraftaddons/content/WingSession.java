package com.pedrodalben.bigminecraftaddons.content;

import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import static com.pedrodalben.bigminecraftaddons.content.WingRelease.*;

/** HML direct, authenticated Minecraft connections only. Never accepts a key over the wire. */
public final class WingSession {
    private static final byte[] ROUTE = "BigMonCraft/HML/direct:25565/wing_01/cap2\0".getBytes(StandardCharsets.US_ASCII);
    public static final int PROOF = HEADER + 8 + 64;
    static final int HELLO = 33;
    public static final int LEASE = 45;
    static final long MIN_SEQUENCE = 42;
    private final UUID player;
    private final byte[] challenge = new byte[HELLO];
    private final PublicKey authority;
    private boolean used;

    public static boolean local(SocketAddress address) {
        return address instanceof InetSocketAddress peer && peer.getAddress() != null &&
                peer.getAddress().isLoopbackAddress();
    }
    public static PublicKey pinned() throws Exception {
        String hex = System.getProperty("bigminecraftaddons.content.hmlSessionPublic","");
        require(hex.matches("302a300506032b6570032100[0-9a-f]{64}"));
        return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(HexFormat.of().parseHex(hex)));
    }
    public WingSession(UUID player,PublicKey authority) {
        this.player = Objects.requireNonNull(player);
        this.authority = Objects.requireNonNull(authority);
        new SecureRandom().nextBytes(challenge);
        challenge[0] = 2;
    }
    public byte[] hello() { return challenge.clone(); }

    private static byte[] transcript(UUID id,byte[] nonce,byte[] header,long expires) {
        require(nonce.length == HELLO && nonce[0] == 2 && header.length == HEADER);
        return ByteBuffer.allocate(ROUTE.length+16+HELLO+HEADER+8).put(ROUTE)
                .putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits())
                .put(nonce).put(header).putLong(expires).array();
    }
    static byte[] issue(PrivateKey secret,UUID player,byte[] nonce,Offer active,long now) throws Exception {
        require(active.sequence() >= MIN_SEQUENCE && active.current(now));
        long expiry = Math.min(active.expires(),now+LEASE);
        Signature sig = Signature.getInstance("Ed25519");
        sig.initSign(secret);
        sig.update(transcript(player,nonce,active.header(),expiry));
        return ByteBuffer.allocate(PROOF).put(active.header()).putLong(expiry).put(sig.sign()).array();
    }
    public record Approval(byte[] header,long expires) {}
    public synchronized Approval accept(byte[] proof,PublicKey releaseKey,long now) throws Exception {
        require(!used);
        used = true;
        require(proof.length == PROOF && !authority.equals(releaseKey));
        byte[] header = Arrays.copyOf(proof,HEADER);
        long expiry = ByteBuffer.wrap(proof).getLong(HEADER);
        require(expiry > now && expiry <= now+LEASE);
        var sig = Signature.getInstance("Ed25519");
        sig.initVerify(authority);
        sig.update(transcript(player,challenge,header,expiry));
        require(sig.verify(proof,HEADER+8,64));
        Offer offer = inspect(header,releaseKey);
        require(offer.sequence() >= MIN_SEQUENCE && offer.current(now) && expiry <= offer.expires());
        return new Approval(header,expiry);
    }
}
