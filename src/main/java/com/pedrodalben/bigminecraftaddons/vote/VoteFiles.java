package com.pedrodalben.bigminecraftaddons.vote;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

final class VoteFiles {
    @FunctionalInterface
    interface Writer {
        void write(Path temporary) throws IOException;
    }

    static void createDirectory(Path path) throws IOException {
        if (Files.isDirectory(path)) return;
        Files.createDirectory(path);
        force(path.getParent());
    }

    static void replace(Path path, Writer writer) throws IOException {
        Path parent = path.getParent();
        Path temporary = Files.createTempFile(parent, ".vote-", ".tmp");
        try {
            writer.write(temporary);
            try (FileChannel file = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                file.force(true);
            }
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            force(parent);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void force(Path directory) throws IOException {
        try (FileChannel handle = FileChannel.open(directory, StandardOpenOption.READ)) {
            handle.force(true);
        }
    }

    private VoteFiles() {}
}
