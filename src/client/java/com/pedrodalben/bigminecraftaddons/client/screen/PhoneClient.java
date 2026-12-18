package com.pedrodalben.bigminecraftaddons.client.screen;

import com.pedrodalben.bigminecraftaddons.phone.PhonePackets;
import com.pedrodalben.bigminecraftaddons.phone.PhonePage;
import com.pedrodalben.bigminecraftaddons.phone.PhoneOpenPolicy;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Receives pages built by the server. */
public final class PhoneClient {
    private static final Logger LOGGER = LoggerFactory.getLogger("bigminecraftaddons");
    private static long nextRequest;
    private PhoneClient() {}

    public static void register() {
        // Registering this receiver advertises grid support to the server.
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.GridCapability.TYPE, (packet, context) -> {});
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.ComponentCapability.TYPE, (packet, context) -> {});
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.Open.TYPE, (packet, context) -> {
            PhonePage page;
            try {
                page = PhonePage.fromJson(packet.json());
            } catch (IllegalArgumentException error) {
                LOGGER.warn("Rejected invalid phone page", error);
                context.client().execute(() -> {
                    if (context.client().player != null) {
                        context.client().player.displayClientMessage(Component.literal("Não foi possível abrir o celular."), false);
                    }
                    if (ClientPlayNetworking.canSend(PhonePackets.Close.TYPE)) {
                        ClientPlayNetworking.send(new PhonePackets.Close(packet.session()));
                    }
                });
                return;
            }
            context.client().execute(() -> {
                var client = context.client();
                if (client.player == null || (packet.request() != 0
                        && (!(client.screen instanceof PhoneLoadingScreen loading) || loading.request() != packet.request()))) {
                    if (client.player != null && ClientPlayNetworking.canSend(PhonePackets.Close.TYPE)) {
                        ClientPlayNetworking.send(new PhonePackets.Close(packet.session()));
                    }
                    return;
                }
                var previous = client.screen instanceof PhoneScreen old ? old.orientation() : null;
                client.setScreen(new PhoneScreen(packet.session(), packet.revision(), page, previous));
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.OpenV2.TYPE, (packet, context) -> {
            PhonePage page;
            try {
                page = PhonePage.fromJson(packet.json());
            } catch (IllegalArgumentException error) {
                LOGGER.warn("Rejected invalid phone page", error);
                context.client().execute(() -> {
                    if (context.client().player != null) {
                        context.client().player.displayClientMessage(Component.literal("Não foi possível abrir o celular."), false);
                    }
                    closeRejected(packet.session());
                });
                return;
            }
            context.client().execute(() -> {
                var client = context.client();
                var screen = client.screen;
                var current = screen instanceof PhoneScreen phone ? phone.session() : null;
                long loading = screen instanceof PhoneLoadingScreen pending ? pending.request() : 0;
                boolean other = screen != null && !(screen instanceof PhoneScreen) && !(screen instanceof PhoneLoadingScreen);
                if (client.player == null || !PhoneOpenPolicy.accepts(packet.request(), loading, packet.origin(), current, other)) {
                    closeRejected(packet.session());
                    return;
                }
                var previous = screen instanceof PhoneScreen phone ? phone.orientation() : null;
                client.setScreen(new PhoneScreen(packet.session(), packet.revision(), page, previous));
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.Dismiss.TYPE, (packet, context) ->
                context.client().execute(() -> {
                    if (context.client().screen instanceof PhoneScreen screen && screen.session().equals(packet.session())) {
                        context.client().setScreen(null);
                    }
                }));
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.Update.TYPE, (packet, context) -> {
            PhonePage page;
            try {
                page = PhonePage.fromJson(packet.json());
            } catch (IllegalArgumentException error) {
                LOGGER.warn("Rejected invalid phone update", error);
                return;
            }
            context.client().execute(() -> {
                if (context.client().screen instanceof PhoneScreen screen && screen.session().equals(packet.session())) {
                    screen.update(packet.revision(), page);
                }
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.Unavailable.TYPE, (packet, context) ->
                context.client().execute(() -> {
                    var client = context.client();
                    if (client.screen instanceof PhoneLoadingScreen loading && loading.request() == packet.request()) {
                        MenuFiles.openLegacyDefault(client);
                    }
                }));
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.Legacy.TYPE, (packet, context) ->
                context.client().execute(() -> MenuFiles.openLegacyDefault(context.client())));
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.Journey.TYPE, (packet, context) ->
                context.client().execute(() -> {
                    if (context.client().screen instanceof PhoneScreen screen && screen.session().equals(packet.origin())) {
                        MenuFiles.openPhoneJourney(context.client());
                    }
                }));
        ClientPlayNetworking.registerGlobalReceiver(PhonePackets.LegacyV2.TYPE, (packet, context) ->
                context.client().execute(() -> {
                    if (context.client().screen instanceof PhoneScreen screen && screen.session().equals(packet.origin())) {
                        MenuFiles.openPhoneCentral(context.client());
                    }
                }));
    }

    static boolean supportsHome() {
        return ClientPlayNetworking.canSend(PhonePackets.Home.TYPE);
    }

    static boolean requestHome(Minecraft client) {
        if (client.player == null || !ClientPlayNetworking.canSend(PhonePackets.Home.TYPE)) return false;
        long request = ++nextRequest;
        if (request <= 0) request = nextRequest = 1;
        client.setScreen(new PhoneLoadingScreen(request));
        ClientPlayNetworking.send(new PhonePackets.Home(request));
        return true;
    }

    private static void closeRejected(String session) {
        if (Minecraft.getInstance().player != null && ClientPlayNetworking.canSend(PhonePackets.Close.TYPE)) {
            ClientPlayNetworking.send(new PhonePackets.Close(session));
        }
    }
}
