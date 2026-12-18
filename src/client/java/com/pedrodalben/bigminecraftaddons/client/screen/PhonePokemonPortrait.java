package com.pedrodalben.bigminecraftaddons.client.screen;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.client.gui.PokemonGuiUtilsKt;
import com.cobblemon.mod.common.client.gui.ProfileTransformType;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import com.cobblemon.mod.common.entity.PoseType;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Reuses the installed Cobblemon model and animation assets. */
final class PhonePokemonPortrait {
    private static final Logger LOGGER = LoggerFactory.getLogger("bigminecraftaddons");
    private String identity = "";
    private FloatingState state;
    private long lastFrame;
    private boolean failed;

    static String caption(String identity) {
        if (identity.isEmpty()) return "Escolha no perfil";
        var identifier = ResourceLocation.tryParse(identity.split("\\|", 2)[0]);
        var species = identifier == null ? null : PokemonSpecies.getByIdentifier(identifier);
        return species == null ? "Pokémon indisponível" : species.getTranslatedName().getString();
    }

    void render(GuiGraphics graphics, String identity, int x, int y, int size, boolean clip) {
        render(graphics, identity, x, y, size, clip, 1F);
    }

    void render(GuiGraphics graphics, String identity, int x, int y, int size, boolean clip, float zoom) {
        if (!this.identity.equals(identity)) {
            this.identity = identity;
            state = null;
            failed = false;
            lastFrame = 0;
        }
        String[] parts = identity.split("\\|", 2);
        ResourceLocation species = parts.length == 0 ? null : ResourceLocation.tryParse(parts[0]);
        if (failed || species == null || PokemonSpecies.getByIdentifier(species) == null) {
            fallback(graphics, x, y, size);
            return;
        }
        try {
            if (state == null) {
                state = new FloatingState();
                Set<String> aspects = parts.length == 1 ? Set.of() : Arrays.stream(parts[1].split(","))
                        .filter(aspect -> aspect.matches("[a-z0-9_-]{1,48}"))
                        .limit(24).collect(Collectors.toUnmodifiableSet());
                state.setCurrentAspects(aspects);
            }
            long now = Util.getMillis();
            float frameTicks = lastFrame == 0 ? 0 : Math.clamp((now - lastFrame) / 50F, 0F, 1F);
            boolean reduced = com.pedrodalben.bigminecraftaddons.client.PhoneMotion.reduced();
            if (reduced) frameTicks = 0;
            lastFrame = now;
            if (clip) graphics.enableScissor(x, y, x + size, y + size);
            graphics.pose().pushPose();
            try {
                double phase = now / 650.0;
                float bob = reduced ? 0 : (float) Math.sin(phase) * 1.3F;
                float sway = reduced ? 0 : (float) Math.cos(phase) * .025F;
                float top = size > 56 ? -size * .36F : 3 - size * (zoom - 1F) * .4F;
                graphics.pose().translate(x + size / 2F, y + top + bob, 100);
                graphics.pose().mulPose(new Quaternionf().rotationZ(sway));
                float scale = (size > 56 ? .77F : .45F) * size / 22F * zoom;
                graphics.pose().scale(scale, scale, scale);
                PokemonGuiUtilsKt.drawProfilePokemon(species, graphics.pose(),
                        new Quaternionf().rotationXYZ(.23F, .61F, 0), PoseType.PROFILE, state,
                        frameTicks, 20F, ProfileTransformType.PROFILE, false, !reduced,
                        1F, 1F, 1F, 1F, 0F, 0F, 13);
            } finally {
                graphics.pose().popPose();
                if (clip) graphics.disableScissor();
            }
        } catch (RuntimeException | LinkageError error) {
            failed = true;
            LOGGER.warn("Não foi possível desenhar um Pokémon no celular", error);
            fallback(graphics, x, y, size);
        }
    }

    static void fallback(GuiGraphics graphics, int x, int y, int size) {
        var id = ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball");
        if (!BuiltInRegistries.ITEM.containsKey(id)) return;
        int bounce = com.pedrodalben.bigminecraftaddons.client.PhoneMotion.reduced()
                ? 0 : (int) Math.round(Math.sin(Util.getMillis() / 300.0) * 1.5);
        float scale = Math.min(2.5F, size / 20F);
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(x + (size - 16 * scale) / 2F, y + (size - 16 * scale) / 2F + bounce, 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(id)), 0, 0);
        } finally {
            graphics.pose().popPose();
        }
    }
}
