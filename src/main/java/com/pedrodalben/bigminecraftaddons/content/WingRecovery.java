package com.pedrodalben.bigminecraftaddons.content;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import static com.pedrodalben.bigminecraftaddons.content.WingRelease.*;

/** Offline, one-time authorization for an empty authority store. Never accepted from the network. */
final class WingRecovery {
    private static final byte[] DOMAIN =
            "BigMonCraft/HML/direct:25565/wing_01/recover-v1\0".getBytes(StandardCharsets.US_ASCII);
    private final byte[] challenge;
    private final long expires;
    private boolean spent;

    WingRecovery(Verified release,long now) throws GeneralSecurityException {
        byte[] nonce = new byte[32];
        new SecureRandom().nextBytes(nonce);
        expires = Math.min(now+300,release.offer().expires());
        challenge = ByteBuffer.allocate(DOMAIN.length+80).put(DOMAIN).put(nonce).putLong(expires)
                .putLong(release.offer().sequence()).put(hash(release.file())).array();
    }
    byte[] message() { return challenge.clone(); }
    boolean matches(Verified candidate,long now) throws Exception {
        return !spent && expires > now && expires <= now+300 && candidate.offer().current(now)
                && candidate.offer().sequence() >= WingSession.MIN_SEQUENCE
                && Arrays.equals(hash(candidate.file()),Arrays.copyOfRange(challenge,challenge.length-32,challenge.length));
    }
    synchronized void consume(Verified candidate,PublicKey key,long now,byte[] signature) throws Exception {
        require(matches(candidate,now) && signature.length==64);
        var verifier = Signature.getInstance("Ed25519");
        verifier.initVerify(key);
        verifier.update(challenge);
        require(verifier.verify(signature));
        spent = true;
    }
    static byte[] read(Path signature) throws IOException {
        if (!Files.isRegularFile(signature,LinkOption.NOFOLLOW_LINKS)) throw new IOException("Missing approval");
        try (var input = Files.newInputStream(signature,LinkOption.NOFOLLOW_LINKS)) {
            return input.readNBytes(65);
        }
    }
}
