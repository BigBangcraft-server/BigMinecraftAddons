package com.pedrodalben.bigminecraftaddons.notice;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FirstJoinAnnouncementsTest {
    @Test void vanillaPresenceOnly() {
        for (String suffix : new String[]{"joined", "joined.renamed", "left"})
            assertFalse(FirstJoinAnnouncements.allowAnnouncement("multiplayer.player." + suffix));
        assertTrue(FirstJoinAnnouncements.allowAnnouncement("chat.type.text"));
        assertTrue(FirstJoinAnnouncements.allowAnnouncement("multiplayer.player.kicked"));
    }

    @Test void returningPlayer(@TempDir Path root) throws Exception {
        assertTrue(FirstJoinAnnouncements.firstEntry(root, "new"));
        for (String file : new String[]{"playerdata/p.dat", "playerdata/p.dat_old", "stats/p.json", "advancements/p.json"}) {
            Path marker = root.resolve(file);
            Files.createDirectories(marker.getParent());
            Files.createFile(marker);
            assertFalse(FirstJoinAnnouncements.firstEntry(root, "p"));
            Files.delete(marker);
        }
    }
}
