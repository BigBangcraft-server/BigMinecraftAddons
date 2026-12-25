package com.pedrodalben.bigminecraftaddons.wings;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Read-only bridge. Nothing from the player save or network is a purchase receipt. */
record GemRights(int mask, boolean available) {
    private static final GemRights OFFLINE = new GemRights(1, false);
    private static final AtomicBoolean WARNED = new AtomicBoolean();

    static CompletableFuture<GemRights> read(UUID player) {
        if (!FabricLoader.getInstance().isModLoaded("bigbangessentials")) return CompletableFuture.completedFuture(OFFLINE);
        return query(player, "com.pedrodalben.bigbangessentials.economy.gems.api.GemsApi");
    }

    static CompletableFuture<GemRights> query(UUID player, String contract) {
        try {
            Class<?> api = Class.forName(contract);
            if (!Integer.valueOf(1).equals(api.getMethod("version").invoke(null))) return CompletableFuture.completedFuture(OFFLINE);
            var rights = (CompletableFuture<?>) api.getMethod("wingsAsync", UUID.class).invoke(null, player);
            return rights.thenApply(value -> new GemRights(Wings.mask((Set<?>) value), salesEnabled(api)))
                    .orTimeout(5, TimeUnit.SECONDS).exceptionally(GemRights::failure);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            return CompletableFuture.completedFuture(failure(error));
        }
    }

    // An older contract may expose receipts but cannot confirm an open storefront.
    private static boolean salesEnabled(Class<?> api) {
        try {
            return Boolean.TRUE.equals(api.getMethod("salesEnabled").invoke(null));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            return false;
        }
    }

    private static GemRights failure(Throwable error) {
        if (WARNED.compareAndSet(false, true))
            LoggerFactory.getLogger("bigminecraftaddons/wings").warn("GemsApi unavailable", error);
        return OFFLINE;
    }
}
