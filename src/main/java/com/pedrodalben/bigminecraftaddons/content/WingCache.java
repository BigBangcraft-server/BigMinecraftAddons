package com.pedrodalben.bigminecraftaddons.content;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.PublicKey;
import java.util.Arrays;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.*;
import static com.pedrodalben.bigminecraftaddons.content.WingRelease.*;

/** One signed slot. Local corruption fails closed instead of silently resetting the sequence. */
public final class WingCache {
    private final Path dir;
    private final PublicKey key;
    public WingCache(Path game, PublicKey key) throws IOException {
        this.key = key;
        dir = game.toRealPath().resolve("bigminecraftaddons-content-v1");
        try { Files.createDirectory(dir); } catch (FileAlreadyExistsException existing) { /* check below */ }
        require(Files.isDirectory(dir, NOFOLLOW_LINKS));
    }
    public static byte[] read(Path path) throws IOException {
        require(Files.isRegularFile(path, NOFOLLOW_LINKS));
        try (var in = Files.newInputStream(path, READ, NOFOLLOW_LINKS)) {
            byte[] bytes = in.readNBytes(HEADER+LIMIT+1);
            require(bytes.length >= HEADER && bytes.length <= HEADER+LIMIT);
            return bytes;
        }
    }
    public static Verified parse(byte[] bytes, PublicKey key, long now) throws Exception {
        require(bytes.length >= HEADER && bytes.length <= HEADER+LIMIT);
        return verify(inspect(Arrays.copyOf(bytes,HEADER),key),Arrays.copyOfRange(bytes,HEADER,bytes.length),now);
    }
    private Path slot() throws IOException {
        require(Files.isDirectory(dir,NOFOLLOW_LINKS));
        return dir.resolve("wing-v1.bin");
    }
    private Verified lookup(Offer next, long now) throws Exception {
        Path path = slot();
        if (Files.notExists(path, NOFOLLOW_LINKS)) return null;
        byte[] file = read(path);
        Offer old = inspect(Arrays.copyOf(file,HEADER),key);
        require(old.permits(next));
        if (old.sequence() != next.sequence()) return null;
        try { return parse(file,key,now); }
        catch (Exception damagedBody) { return null; } // refetch only the identical signed release
    }
    public record Plan(Offer offer, Verified hit) {}
    public Plan plan(byte[] header, long now) throws Exception {
        Offer next = inspect(header,key);
        require(next.current(now));
        Verified hit = lookup(next,now);
        // Only one canonical body can have no PNG. Authenticate all three hashes
        // and persist the signed revocation without waiting for another packet.
        if (hit == null && next.png() == 0) hit = commit(resetFromHeader(next,now),now);
        return new Plan(next,hit);
    }
    public Verified commit(Verified candidate, long now) throws Exception {
        Path path = slot();
        try (var channel = FileChannel.open(dir.resolve("update.lock"), CREATE, WRITE, NOFOLLOW_LINKS);
             var lock = channel.tryLock()) {
            require(lock != null);
            Verified valid = parse(candidate.file(),key,now);
            Verified existing = lookup(valid.offer(),now);
            if (existing != null) return existing;
            Path tmp = dir.resolve("pending");
            // A prior crash may leave this private staging file. Never truncate an existing inode.
            Files.deleteIfExists(tmp);
            try {
                try (var output = FileChannel.open(tmp,CREATE_NEW,WRITE,NOFOLLOW_LINKS)) {
                    var bytes = ByteBuffer.wrap(valid.file());
                    while (bytes.hasRemaining()) output.write(bytes);
                    output.force(true);
                }
                require(Arrays.equals(read(tmp),valid.file()));
                Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(tmp);
            }
            return valid;
        }
    }
}
