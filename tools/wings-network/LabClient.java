package wingtest;

import java.nio.charset.StandardCharsets;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Only observes the client's synchronized cosmetic map. No listener on the wings channel. */
public final class LabClient implements ClientModInitializer {
    private int tick;

    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++tick % 10 != 0) return;
            try {
                var f=Class.forName("com.pedrodalben.bigminecraftaddons.client.wings.WingClient").getDeclaredField("DISPLAY");
                f.setAccessible(true);
                Map<?,?> skins=(Map<?,?>) f.get(null);
                System.out.println("WING_VIEW Sol="+skins.get(id("AsaSol"))+" Lua="+skins.get(id("AsaLua")));
            } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
        });
    }
    private static UUID id(String user) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:"+user).getBytes(StandardCharsets.UTF_8));
    }
}
