package com.pedrodalben.bigminecraftaddons.client.screen;

import com.google.gson.*;
import com.pedrodalben.bigminecraftaddons.menu.VipWire;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** Display tickets are ciphertext. Only the official HTTPS endpoint receives the verifier or email. */
final class VipPrivateView {
    private static final URI STORE=URI.create("https://bigbangcraft.com.br/api/v1/minecraft/vip/display");
    private static final HttpClient HTTP=HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(5)).build();
    private static String verifier;
    private static boolean announced;

    static void register() {
        ClientPlayConnectionEvents.JOIN.register((handler,sender,mc)->{
            verifier=HexFormat.of().formatHex(new SecureRandom().generateSeed(32));
            announced=false;
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if (verifier==null || announced || mc.getConnection()==null || !ClientPlayNetworking.canSend(VipWire.TYPE)) return;
            try {
                var hash=MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.UTF_8));
                ClientPlayNetworking.send(new VipWire(HexFormat.of().formatHex(hash)));
                announced=true;
            } catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{ verifier=null; VipNavigation.clear(); });
    }

    static CompletableFuture<JsonObject> fetch(String ticket,String email) {
        JsonObject body=new JsonObject();
        body.addProperty("ticket",ticket);
        body.addProperty("verifier",verifier);
        if (email!=null) body.addProperty("email",email);
        var request=HttpRequest.newBuilder(STORE).timeout(Duration.ofSeconds(10)).header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
        return HTTP.sendAsync(request,HttpResponse.BodyHandlers.ofString()).thenApply(reply->{
            if (reply.statusCode()!=200 || reply.body().length()>16384) throw new IllegalStateException();
            return JsonParser.parseString(reply.body()).getAsJsonObject();
        });
    }

    final Map<Integer,ItemStack> items=new HashMap<>();
    final Map<Integer,URI> links=new HashMap<>();
    final String action, amount;
    final boolean input;
    final byte[] bits;
    final long expires;

    VipPrivateView(JsonObject data) {
        action=UUID.fromString(data.get("action").getAsString()).toString();
        amount=data.has("amount") ? data.get("amount").getAsString() : "";
        input=data.has("input") && data.get("input").getAsBoolean();
        bits=data.has("bits")?Base64.getDecoder().decode(data.get("bits").getAsString()):null;
        expires=data.has("expires")?data.get("expires").getAsLong():0;
        if(bits!=null && bits.length!=2048) throw new IllegalArgumentException();
        for (var entry:data.getAsJsonObject("cards").entrySet()) {
            int slot=Integer.parseInt(entry.getKey());
            var card=entry.getValue().getAsJsonObject();
            var icon=BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(card.get("icon").getAsString())).orElseThrow();
            var stack=new ItemStack(icon);
            stack.set(DataComponents.CUSTOM_NAME,Component.literal(card.get("name").getAsString()));
            List<Component> lines=new ArrayList<>();
            for(var line:card.getAsJsonArray("lines")) lines.add(Component.literal(line.getAsString()));
            stack.set(DataComponents.LORE,new ItemLore(lines));
            items.put(slot,stack);
            if(data.has("url"+slot)) links.put(slot,VipDisplayPolicy.checkedUrl(data.get("url"+slot).getAsString()));
        }
    }

    void reply(int slot,String sealed) {
        ClientPlayNetworking.send(new VipWire(action+":"+slot+":"+sealed));
    }

    void clear() {
        if (bits!=null) Arrays.fill(bits,(byte)0);
        items.clear();
        links.clear();
    }
}
