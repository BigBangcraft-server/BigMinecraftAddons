package com.pedrodalben.bigminecraftaddons.client.wings;

import java.io.File;
import java.io.IOException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.Difficulty;

/** Only compiled into the isolated runClient output by wings-lab.init.gradle. */
public final class WingLab implements ClientModInitializer {
    private boolean created, reconnect;
    private int ticks;
    private long start;
    private double crossingStart;
    private int collectionStart, emeralds;
    @Override public void onInitializeClient() {
        start = System.nanoTime();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (System.nanoTime()-start > 240_000_000_000L) throw new AssertionError("timeout " + mc.screen);
            if (reconnect && mc.screen instanceof TitleScreen && mc.getOverlay()==null) {
                reconnect = false;
                mc.createWorldOpenFlows().openWorld("WingLab", () -> { throw new AssertionError("reconnect"); });
            }
            if (!created && mc.screen instanceof TitleScreen && mc.getOverlay()==null) {
                created = true;
                mc.createWorldOpenFlows().createFreshLevel("WingLab", new LevelSettings("WingLab", GameType.SURVIVAL,
                    false,Difficulty.PEACEFUL,true,new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(7123L,false,false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),
                    mc.screen);
            }
            if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
            if (++ticks%20 == 0) System.out.println("WINGLAB " + ticks + " " + mc.screen + " " + mc.player.position()
                    + " flying=" + mc.player.isFallFlying() + " item=" + mc.player.getMainHandItem());
            if (ticks > 60 && ticks < 120 && mc.screen != null) mc.setScreen(null);
            switch (ticks) {
                case 120 -> command(mc,"asas");
                case 140 -> { shot(mc,"basic"); click(mc,1); }
                case 150 -> { shot(mc,"monarca"); click(mc,2); }
                case 160 -> { shot(mc,"jade"); click(mc,17); }
                case 170 -> { shot(mc,"frente"); click(mc,18); }
                case 180 -> { shot(mc,"voo"); click(mc,3); }
                case 190 -> { shot(mc,"fantasma"); mc.setScreen(null); command(mc,"asas equipar wing_03"); }
                case 210 -> {
                    check(mc,-1);
                    click(mc,0);
                    click(mc,19);
                }
                case 230 -> {
                    check(mc,0);
                    shot(mc,"ativa");
                    click(mc,20);
                }
                case 250 -> {
                    check(mc,-1);
                    click(mc,19);
                }
                case 270 -> {
                    check(mc,0);
                    mc.setScreen(null);
                    mc.level.disconnect();
                    mc.disconnect();
                    mc.setScreen(new TitleScreen());
                    reconnect = true;
                }
                case 330 -> {
                    if (mc.screen!=null) mc.setScreen(null);
                    command(mc,"asas");
                }
                case 350 -> {
                    check(mc,0);
                    System.out.println("WINGLAB PASS persistence after reconnect");
                    mc.setScreen(null);
                    command(mc,"reload");
                }
                case 440 -> command(mc,"asas");
                case 460 -> {
                    check(mc,0);
                    mc.setScreen(null);
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    command(mc,"gamerule bigWingFlight true");
                    command(mc,"advancement grant @s only minecraft:story/smelt_iron");
                    command(mc,"item replace entity @s weapon.mainhand with minecraft:firework_rocket 3");
                    command(mc,"setblock ~ 129 ~ minecraft:stone");
                    command(mc,"tp @s ~ 130 ~ 0 0");
                }
                case 570 -> mc.options.hideGui = true;
                case 585 -> {
                    shot(mc,"mundo");
                    command(mc,"setblock ~ 129 ~ minecraft:air");
                }
                case 594 -> mc.options.keyJump.setDown(true);
                case 597 -> mc.options.keyJump.setDown(false);
                case 604 -> {
                    crossingStart = mc.player.getZ();
                    shot(mc,"planando");
                    if (!mc.player.isFallFlying()) throw new AssertionError("not gliding");
                    mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
                }
                case 627 -> {
                    shot(mc,"foguete");
                    double distance = mc.player.getZ()-crossingStart;
                    if (distance < 20 || mc.player.horizontalCollision) throw new AssertionError("crossing " + distance);
                    System.out.println("WINGLAB CROSSING PASS " + distance + " blocks / 23 client ticks");
                    if (!mc.player.isFallFlying() || mc.player.getMainHandItem().getCount()!=2
                            || mc.player.getAbilities().flying) throw new AssertionError("rocket");
                    var server = mc.getSingleplayerServer();
                    server.execute(() -> {
                        var p = server.getPlayerList().getPlayers().getFirst();
                        if (!p.isFallFlying() || p.getMainHandItem().getCount()!=2 ||
                            !p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty())
                            throw new AssertionError("server flight");
                        System.out.println("WINGLAB SERVER PASS glide, rocket 3 -> 2, empty chest");
                    });
                    mc.options.hideGui = false;
                    command(mc,"tp @s ~ ~ ~");
                }
                case 640 -> {
                    if (mc.player.isFallFlying()) throw new AssertionError("teleport");
                    platform(mc);
                }
                case 765 -> command(mc,"setblock ~ 129 ~ minecraft:air");
                case 773 -> mc.options.keyJump.setDown(true);
                case 776 -> mc.options.keyJump.setDown(false);
                case 785 -> server(mc,p -> {
                    if (!p.isFallFlying()) throw new AssertionError("pre-PvP");
                    var opponent = FakePlayer.get(p.serverLevel());
                    opponent.setPos(p.getX()+1,p.getY(),p.getZ());
                    float hp = p.getHealth();
                    if (!p.hurt(p.damageSources().playerAttack(opponent), 2f) || p.getHealth() >= hp
                            || p.isFallFlying() || p.tryToStartFallFlying()) throw new AssertionError("PvP");
                    System.out.println("WINGLAB PVP PASS damage " + hp + " -> " + p.getHealth()
                            + ", glide stopped and restart denied");
                });
                case 796 -> {
                    if (mc.player.isFallFlying()) throw new AssertionError("combat interrupt not synced");
                    platform(mc);
                }
                case 915 -> {
                    command(mc,"tag @s add bma_no_wing_flight");
                    server(mc,p -> {
                        collectionStart = p.server.getTickCount();
                        emeralds = p.getInventory().countItem(Items.EMERALD);
                        var item = new ItemEntity(p.serverLevel(),p.getX(),p.getY(),p.getZ(),
                                new ItemStack(Items.EMERALD),0,0,0);
                        item.setNoPickUpDelay();
                        p.serverLevel().addFreshEntity(item);
                    });
                }
                case 935 -> server(mc,p -> {
                    int elapsed = p.server.getTickCount() - collectionStart;
                    if (elapsed <= 0 || elapsed > 40 || p.getInventory().countItem(Items.EMERALD) != emeralds+1
                            || !p.getTags().contains("bma_no_wing_flight")) throw new AssertionError("timed pickup");
                    System.out.println("WINGLAB COLLECTION PASS +1 emerald in <= " + elapsed + " server ticks");
                });
                case 940 -> command(mc,"setblock ~ 129 ~ minecraft:air");
                case 949 -> mc.options.keyJump.setDown(true);
                case 952 -> mc.options.keyJump.setDown(false);
                case 955 -> server(mc,p -> {
                    if (p.onGround() || p.isFallFlying() || p.tryToStartFallFlying())
                        throw new AssertionError("restricted event accepted flight");
                    System.out.println("WINGLAB RESTRICTION PASS denied midair");
                });
                case 960 -> command(mc,"tag @s remove bma_no_wing_flight");
                case 966 -> mc.options.keyJump.setDown(true);
                case 969 -> mc.options.keyJump.setDown(false);
                case 975 -> {
                    if (!mc.player.isFallFlying()) throw new AssertionError("flight not restored");
                    command(mc,"asas desativar");
                }
                case 990 -> {
                    check(mc,-1);
                    if (mc.player.isFallFlying()) throw new AssertionError("disable");
                    System.out.println("WINGLAB PASS");
                    mc.stop();
                }
            }
        });
    }
    private static void platform(Minecraft mc) {
        command(mc,"setblock 0 129 0 minecraft:stone");
        command(mc,"tp @s 0.5 130 0.5 0 0");
        server(mc,p -> {
            p.setDeltaMovement(0,0,0);
            p.hurtMarked = true;
            p.fallDistance = 0;
        });
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> action) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void command(Minecraft mc, String text) { mc.getConnection().sendCommand(text); }
    private static void check(Minecraft mc, int expected) {
        if (!(mc.screen instanceof WingScreen) || WingClient.DISPLAY.getOrDefault(mc.player.getUUID(),-1) != expected)
            throw new AssertionError("expected " + expected + " " + mc.screen + " " + WingClient.DISPLAY);
    }
    private static void click(Minecraft mc, int index) {
        Button button = (Button)mc.screen.children().get(index);
        if (!button.mouseClicked(button.getX()+3,button.getY()+3,0)) throw new AssertionError(button.getMessage());
    }
    private static void shot(Minecraft mc, String name) {
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(new File("../wing-results/" + name + ".png"));
        } catch (IOException e) { throw new AssertionError(e); }
    }
}
