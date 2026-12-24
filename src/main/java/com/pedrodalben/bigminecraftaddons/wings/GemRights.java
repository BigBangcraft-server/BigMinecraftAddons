package com.pedrodalben.bigminecraftaddons.wings;

import java.util.Set;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Read-only bridge. Nothing from the player save or network is a purchase receipt. */
record GemRights(int mask, boolean available) {
    private static final GemRights OFFLINE = new GemRights(1, false);
    private static boolean warned;

    static GemRights read(UUID player) {
        if (!FabricLoader.getInstance().isModLoaded("bigbangessentials")) return OFFLINE;
        return query(player, "com.pedrodalben.bigbangessentials.economy.gems.api.GemsApi");
    }

    static GemRights query(UUID player, String contract) {
        try {
            Class<?> api = Class.forName(contract);
            if (!Integer.valueOf(1).equals(api.getMethod("version").invoke(null))) return OFFLINE;
            var rights = (Set<?>) api.getMethod("wings", UUID.class).invoke(null, player);
            return new GemRights(Wings.mask(rights), true);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            if (!warned) LoggerFactory.getLogger("bigminecraftaddons/wings").warn("GemsApi unavailable", failure);
            warned = true;
            return OFFLINE;
        }
    }
}
