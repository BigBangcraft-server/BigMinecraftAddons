package com.pedrodalben.bigminecraftaddons.content;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.security.PublicKey;
import java.util.*;
import java.util.function.BooleanSupplier;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.*;
import static com.pedrodalben.bigminecraftaddons.content.WingRelease.*;

/** Single HML direct backend and channel. Unsupported filesystems fail closed. */
public final class WingCache {
    private static final Path SLOT = Path.of("wing-v1.bin");
    private final Path dir;
    private final Object identity;
    private final PublicKey key;
    private final boolean authority;
    @FunctionalInterface interface Sync { void force(FileChannel channel) throws IOException; }
    private final Sync sync;
    static final class MissingHistory extends IOException {}

    static boolean supported(Path root) {
        return supported(System.getProperty("os.name",""),root);
    }
    static boolean supported(String os,Path root) {
        if (!"Linux".equalsIgnoreCase(os)) return false;
        try (var stream = Files.newDirectoryStream(root)) {
            return stream instanceof SecureDirectoryStream<?> && Files.getFileStore(root).supportsFileAttributeView("posix")
                    && Files.getAttribute(root,"unix:nlink",NOFOLLOW_LINKS) instanceof Integer;
        } catch (IOException | RuntimeException unavailable) { return false; }
    }
    private static final FileAttribute<?> PRIVATE = PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString("rw-------"));

    public WingCache(Path game, PublicKey key) throws IOException {
        this(game,key,false,channel -> channel.force(true));
    }
    static WingCache server(Path game, PublicKey key) throws IOException {
        return new WingCache(game,key,true,channel -> channel.force(true));
    }
    WingCache(Path game, PublicKey key, boolean authority, Sync sync) throws IOException {
        if (!supported(game)) throw new IOException("Unsupported secure cache backend");
        this.authority = authority;
        this.sync = sync;
        String name = authority ? "bigminecraftaddons-hml-direct-authority-v1" : "bigminecraftaddons-content-v1";
        this.key = key;
        Path root = game.toRealPath();
        dir = root.resolve(name);
        try {
            Files.createDirectory(dir,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
            try (var parent = FileChannel.open(root,READ,NOFOLLOW_LINKS)) { parent.force(true); }
        } catch (FileAlreadyExistsException previous) { /* validate before use */ }
        var attrs = Files.readAttributes(dir,PosixFileAttributes.class,NOFOLLOW_LINKS);
        require(attrs.isDirectory() && attrs.owner().equals(Files.getOwner(root)) &&
                attrs.permissions().equals(PosixFilePermissions.fromString("rwx------")));
        identity = Objects.requireNonNull(attrs.fileKey());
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
    private void check(SecureDirectoryStream<Path> d) throws IOException {
        require(identity.equals(d.getFileAttributeView(BasicFileAttributeView.class).readAttributes().fileKey()));
        require(identity.equals(Files.readAttributes(dir,BasicFileAttributes.class,NOFOLLOW_LINKS).fileKey()));
    }
    private byte[] readAt(SecureDirectoryStream<Path> d, Path file) throws IOException {
        var before = d.getFileAttributeView(file,BasicFileAttributeView.class,NOFOLLOW_LINKS).readAttributes();
        require(before.isRegularFile() && before.size() >= HEADER && before.size() <= HEADER+LIMIT);
        try (var ch = d.newByteChannel(file,Set.of(READ,NOFOLLOW_LINKS))) {
            byte[] bytes = Channels.newInputStream(ch).readNBytes(HEADER+LIMIT+1);
            require(bytes.length == before.size());
            return bytes;
        }
    }
    private Verified lookup(SecureDirectoryStream<Path> d,Offer next,long now) throws Exception {
        byte[] file;
        try { file = readAt(d,SLOT); }
        catch (NoSuchFileException absent) { return null; }
        Offer old = inspect(Arrays.copyOf(file,HEADER),key);
        require(old.permits(next));
        if (old.sequence() != next.sequence()) return null;
        try { return parse(file,key,now); }
        catch (Exception damagedBody) { return null; }
    }
    public record Plan(Offer offer, Verified hit) {}
    public Plan plan(byte[] header, long now) throws Exception {
        Offer next = inspect(header,key);
        require(next.current(now));
        // Authenticate and reconstruct the entire reset without requesting its body.
        Verified reset = next.png() == 0 ? resetFromHeader(next,now) : null;
        return new Plan(next,access(next,reset,now,() -> true,null,null));
    }
    public Verified commit(Verified candidate,long now) throws Exception {
        return commit(candidate,now,() -> true);
    }
    public Verified commit(Verified candidate,long now,BooleanSupplier live) throws Exception {
        Verified valid = parse(candidate.file(),key,now);
        return access(valid.offer(),valid,now,live,null,null);
    }
    Verified recover(Verified candidate,long now,WingRecovery grant,byte[] signature) throws Exception {
        require(authority);
        Verified valid = parse(candidate.file(),key,now);
        return access(valid.offer(),valid,now,() -> true,grant,signature);
    }
    private Object slotIdentity(SecureDirectoryStream<Path> d) throws IOException {
        try {
            var attrs = d.getFileAttributeView(SLOT,BasicFileAttributeView.class,NOFOLLOW_LINKS).readAttributes();
            require(attrs.isRegularFile());
            return Objects.requireNonNull(attrs.fileKey());
        } catch (NoSuchFileException absent) { return null; }
    }
    private boolean owned(SecureDirectoryStream<Path> d,Path file,Object inode) throws IOException {
        check(d);
        var a = d.getFileAttributeView(file,PosixFileAttributeView.class,NOFOLLOW_LINKS).readAttributes();
        return a.isRegularFile() && inode.equals(a.fileKey()) && a.owner().equals(Files.getOwner(dir,NOFOLLOW_LINKS))
                && a.permissions().equals(PRIVATE.value())
                && Integer.valueOf(1).equals(Files.getAttribute(dir.resolve(file),"unix:nlink",NOFOLLOW_LINKS));
    }

    // Only completed signed files carrying this directory+inode-specific receipt are reclaimable.
    private Path receipt(UUID token,Object inode,byte[] bytes) throws Exception {
        String tag = identity + "/" + inode + "/" + token + "/" + HexFormat.of().formatHex(hash(bytes));
        return Path.of("pending-"+token+"-"+HexFormat.of().formatHex(
                hash(tag.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
    }
    private void reap(SecureDirectoryStream<Path> d) throws IOException {
        int seen = 0;
        for (var entry : d) {
            if (++seen > 32) break;
            Path name = entry.getFileName();
            String text = name.toString();
            if (!text.matches("pending-[0-9a-f-]{36}-[0-9a-f]{64}")) continue;
            check(d);
            try {
                Object inode = d.getFileAttributeView(name,BasicFileAttributeView.class,NOFOLLOW_LINKS)
                        .readAttributes().fileKey();
                if (!owned(d,name,inode)) continue;
                byte[] data = readAt(d,name);
                if (!name.equals(receipt(UUID.fromString(text.substring(8,44)),inode,data))) continue;
                Offer offer = inspect(Arrays.copyOf(data,HEADER),key);
                // Historical authenticity only. Never activate an orphan or use it as the sequence floor.
                verify(offer,Arrays.copyOfRange(data,HEADER,data.length),offer.expires()-1);
                if (owned(d,name,inode)) d.deleteFile(name);
            } catch (Exception uncertain) { /* preserve any unrecognized or concurrently changed entry */ }
        }
    }
    private Verified access(Offer next,Verified candidate,long now,BooleanSupplier live,
                            WingRecovery grant,byte[] signature) throws Exception {
        try (var stream = Files.newDirectoryStream(dir)) {
            if (!(stream instanceof SecureDirectoryStream<Path> d)) throw new IOException("No secure cache support");
            check(d);
            // Dedicated lock inode, never truncate, delete or write an existing path.
            Path lockPath = Path.of("direct-v1.lock");
            try (var lockChannel = (FileChannel)d.newByteChannel(lockPath,Set.of(CREATE,WRITE,NOFOLLOW_LINKS),PRIVATE);
                 var lock = lockChannel.tryLock()) {
                require(lock != null && live.getAsBoolean());
                check(d);
                var attrs = d.getFileAttributeView(lockPath,BasicFileAttributeView.class,NOFOLLOW_LINKS).readAttributes();
                require(attrs.isRegularFile() && attrs.size()==0 &&
                        Integer.valueOf(1).equals(Files.getAttribute(dir.resolve(lockPath),"unix:nlink",NOFOLLOW_LINKS)));
                reap(d);
                check(d);
                Object previous = slotIdentity(d);
                if (authority && previous == null) {
                    if (grant == null) throw new MissingHistory();
                    grant.consume(candidate,key,now,signature);
                }
                Verified hit = lookup(d,next,now);
                require(Objects.equals(previous,slotIdentity(d)));
                if (hit != null || candidate == null) {
                    // After a lost post-rename fsync, observing the new bytes alone is insufficient.
                    if (hit != null) try (var directory = (FileChannel)d.newByteChannel(Path.of("."),Set.of(READ,NOFOLLOW_LINKS))) {
                        sync.force(directory);
                    }
                    return hit;
                }
                UUID token = UUID.randomUUID();
                Path temp = Path.of("pending-"+token);
                Object inode = null;
                boolean created = false;
                try {
                    try (var out = (FileChannel)d.newByteChannel(temp,Set.of(CREATE_NEW,WRITE,NOFOLLOW_LINKS),PRIVATE)) {
                        created = true;
                        inode = d.getFileAttributeView(temp,BasicFileAttributeView.class,NOFOLLOW_LINKS).readAttributes().fileKey();
                        var bytes = ByteBuffer.wrap(candidate.file());
                        while (bytes.hasRemaining()) out.write(bytes);
                        out.force(true);
                    }
                    check(d);
                    require(Arrays.equals(readAt(d,temp),candidate.file()));
                    require(owned(d,temp,inode));
                    Path complete = receipt(token,inode,candidate.file());
                    require(Files.notExists(dir.resolve(complete),NOFOLLOW_LINKS));
                    d.move(temp,d,complete);
                    temp = complete;
                    try (var directory = (FileChannel)d.newByteChannel(Path.of("."),Set.of(READ,NOFOLLOW_LINKS))) {
                        check(d);
                        require(live.getAsBoolean());
                        check(d);
                        require(Objects.equals(previous,slotIdentity(d)));
                        require(owned(d,temp,inode) && Arrays.equals(readAt(d,temp),candidate.file()));
                        d.move(temp,d,SLOT);
                        created = false;
                        sync.force(directory);
                        check(d);
                        require(Arrays.equals(readAt(d,SLOT),candidate.file()));
                    }
                    return candidate;
                } finally {
                    if (created && inode != null) {
                        try {
                            if (owned(d,temp,inode)) d.deleteFile(temp);
                        } catch (IOException | RuntimeException uncertain) { /* preserve unknown names */ }
                    }
                }
            }
        }
    }
}
