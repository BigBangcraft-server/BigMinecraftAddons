package com.pedrodalben.bigminecraftaddons.client.dialogue;

import com.pedrodalben.bigminecraftaddons.dialogue.DialogueSessions;
import java.util.List;
import java.util.ArrayDeque;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

public final class DialogueClient {
    private static final ArrayDeque<String> COMPLETIONS = new ArrayDeque<>();
    private static String completion;
    private static int completionTicks;

    private DialogueClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(DialogueSessions.Completion.TYPE, (packet, context) ->
                context.client().execute(() -> COMPLETIONS.addLast(packet.text())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            COMPLETIONS.clear();
            completion = null;
            completionTicks = 0;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.screen != null) return;
            if (completion == null && !COMPLETIONS.isEmpty()) {
                completion = COMPLETIONS.removeFirst();
                completionTicks = 120;
            }
            if (completion != null && --completionTicks <= 0) completion = null;
        });
        HudRenderCallback.EVENT.register((graphics, delta) -> drawCompletion(graphics));
        ClientPlayNetworking.registerGlobalReceiver(DialogueSessions.Open.TYPE, (packet, context) ->
                context.client().execute(() -> {
                    if (context.client().player == null) return;
                    if (context.client().screen != null && !(context.client().screen instanceof Bubble)) {
                        if (ClientPlayNetworking.canSend(DialogueSessions.Busy.TYPE))
                            ClientPlayNetworking.send(new DialogueSessions.Busy(packet.token()));
                        else if (ClientPlayNetworking.canSend(DialogueSessions.Finish.TYPE))
                            ClientPlayNetworking.send(new DialogueSessions.Finish(packet.token(), false));
                        return;
                    }
                    context.client().setScreen(new Bubble(packet));
                }));
        ClientPlayNetworking.registerGlobalReceiver(DialogueSessions.Options.TYPE, (packet, context) ->
                context.client().execute(() -> {
                    if (context.client().player == null) return;
                    if (context.client().screen != null) {
                        if (ClientPlayNetworking.canSend(DialogueSessions.Choose.TYPE))
                            ClientPlayNetworking.send(new DialogueSessions.Choose(packet.token(), -1));
                        return;
                    }
                    context.client().setScreen(new OptionsBubble(packet));
                }));
    }

    private static void drawCompletion(GuiGraphics graphics) {
        var client = Minecraft.getInstance();
        if (completion == null || client.player == null || client.screen != null || client.options.hideGui) return;
        int panelWidth = 212;
        var lines = client.font.split(Component.literal(completion), panelWidth - 20);
        int panelHeight = 27 + lines.size() * client.font.lineHeight;
        int left = Math.max(4, (graphics.guiWidth() - panelWidth) / 2);
        int top = Math.max(8, graphics.guiHeight() / 3 - panelHeight);
        graphics.fill(left + 2, top + 3, left + panelWidth + 2, top + panelHeight + 3, 0x80000000);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xFFF1E6CF);
        graphics.fill(left + 2, top + 2, left + panelWidth - 2, top + panelHeight - 2, 0xFF18283A);
        graphics.fill(left + 3, top + 3, left + panelWidth - 3, top + 18, 0xFF2D4B5F);
        graphics.drawString(client.font, "Missão concluída", left + 10, top + 6, 0xFFFFD984, false);
        for (int i = 0; i < lines.size(); i++)
            graphics.drawString(client.font, lines.get(i), left + 10, top + 22 + i * client.font.lineHeight, 0xFFF7F3E8, false);
        int tail = left + panelWidth / 2;
        graphics.fill(tail - 3, top + panelHeight, tail + 3, top + panelHeight + 3, 0xFFF1E6CF);
        graphics.fill(tail - 1, top + panelHeight + 3, tail + 1, top + panelHeight + 6, 0xFFF1E6CF);
    }

    private static final class Bubble extends Screen {
        private static final int PANEL_WIDTH = 212;
        private final DialogueSessions.Open dialogue;
        private List<FormattedCharSequence> lines = List.of();
        private int page;
        private List<Integer> pageSizes = List.of();
        private int left;
        private int top;
        private int panelHeight;
        private boolean answered;

        private Bubble(DialogueSessions.Open dialogue) {
            super(Component.literal(dialogue.speaker()));
            this.dialogue = dialogue;
        }

        @Override protected void init() {
            lines = font.split(Component.literal(dialogue.text()), PANEL_WIDTH - 24);
            var plainLines = new java.util.ArrayList<String>();
            for (var line : lines) {
                var text = new StringBuilder();
                line.accept((index, style, codePoint) -> {
                    text.appendCodePoint(codePoint);
                    return true;
                });
                plainLines.add(text.toString());
            }
            pageSizes = DialoguePagination.pageSizes(plainLines);
            page = Math.min(page, Math.max(0, pageSizes.size() - 1));
        }

        @Override public void tick() {
            var player = minecraft == null ? null : minecraft.player;
            if (player == null || player.distanceToSqr(dialogue.x(), dialogue.y(), dialogue.z()) > 36) onClose();
        }

        @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            if (minecraft == null || minecraft.player == null) return;
            var camera = minecraft.gameRenderer.getMainCamera();
            var origin = camera.getPosition();
            double x = dialogue.x() - origin.x;
            double y = dialogue.y() + 2.25 - origin.y;
            double z = dialogue.z() - origin.z;
            double yaw = Math.toRadians(camera.getYRot());
            double pitch = Math.toRadians(camera.getXRot());
            double right = x * Math.cos(yaw) + z * Math.sin(yaw);
            double forward = -x * Math.sin(yaw) + z * Math.cos(yaw);
            double depth = forward * Math.cos(pitch) - y * Math.sin(pitch);
            double up = y * Math.cos(pitch) + forward * Math.sin(pitch);
            double scale = height / (2.0 * Math.tan(Math.toRadians(minecraft.options.fov().get()) / 2));
            int anchorX = depth > .1 ? (int) (width / 2.0 + right * scale / depth) : width / 2;
            int anchorY = depth > .1 ? (int) (height / 2.0 - up * scale / depth) : height / 2;
            int first = pageSizes.stream().limit(page).mapToInt(Integer::intValue).sum();
            int count = pageSizes.isEmpty() ? 0 : pageSizes.get(page);
            panelHeight = 44 + Math.max(1, count) * font.lineHeight;
            // Some Minecraft notifications occupy up to 230 GUI pixels on the right.
            int maxLeft = width >= PANEL_WIDTH + 246 ? width - PANEL_WIDTH - 230 : width - PANEL_WIDTH - 8;
            left = Math.clamp(anchorX - PANEL_WIDTH / 2, 8, Math.max(8, maxLeft));
            top = Math.clamp(anchorY - panelHeight - 12, 8, Math.max(8, height - panelHeight - 8));
            if (width < PANEL_WIDTH + 246 && height - panelHeight - 8 >= 62) top = Math.max(top, 62);

            graphics.fill(left + 2, top + 3, left + PANEL_WIDTH + 2, top + panelHeight + 3, 0x80000000);
            graphics.fill(left, top, left + PANEL_WIDTH, top + panelHeight, 0xFFF1E6CF);
            graphics.fill(left + 2, top + 2, left + PANEL_WIDTH - 2, top + panelHeight - 2, 0xFF18283A);
            graphics.fill(left + 3, top + 3, left + PANEL_WIDTH - 3, top + 18, 0xFF2D4B5F);
            graphics.drawString(font, title, left + 10, top + 6, 0xFFFFD984, false);
            for (int i = 0; i < count; i++) {
                graphics.drawString(font, lines.get(first + i),
                        left + 10, top + 22 + i * font.lineHeight, 0xFFF7F3E8, false);
            }
            String button = page + 1 < pageSizes.size() ? "Continuar  ›" : "Concluir  ✓";
            int buttonY = top + panelHeight - 18;
            graphics.fill(left + PANEL_WIDTH - 79, buttonY, left + PANEL_WIDTH - 7, buttonY + 12, 0xFF426D78);
            graphics.drawCenteredString(font, button, left + PANEL_WIDTH - 43, buttonY + 2, 0xFFFFFFFF);
            int tail = Math.clamp(anchorX, left + 12, left + PANEL_WIDTH - 12);
            graphics.fill(tail - 3, top + panelHeight, tail + 3, top + panelHeight + 3, 0xFFF1E6CF);
            graphics.fill(tail - 1, top + panelHeight + 3, tail + 1, top + panelHeight + 6, 0xFFF1E6CF);
        }

        private void advance() {
            if (page + 1 < pageSizes.size()) {
                page++;
            } else {
                answer(true);
            }
        }

        private void answer(boolean completed) {
            if (answered) return;
            answered = true;
            if (ClientPlayNetworking.canSend(DialogueSessions.Finish.TYPE))
                ClientPlayNetworking.send(new DialogueSessions.Finish(dialogue.token(), completed));
            if (minecraft != null && minecraft.screen == this) minecraft.setScreen(null);
        }

        @Override public void onClose() { answer(false); }
        @Override public void removed() { answer(false); }
        @Override public boolean isPauseScreen() { return false; }

        @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && mouseX >= left + PANEL_WIDTH - 79 && mouseX < left + PANEL_WIDTH - 7
                    && mouseY >= top + panelHeight - 18 && mouseY < top + panelHeight - 6) {
                advance();
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                advance();
                return true;
            }
            return super.keyPressed(key, scanCode, modifiers);
        }
    }
    private static final class OptionsBubble extends Screen {
        private static final int PANEL_WIDTH = 212;
        private static final int PAGE_SIZE = 4;
        private final DialogueSessions.Options options;
        private int page;
        private int left;
        private int top;
        private int count;
        private boolean answered;

        private OptionsBubble(DialogueSessions.Options options) {
            super(Component.literal(options.speaker()));
            this.options = options;
        }

        @Override public void tick() {
            var player = minecraft == null ? null : minecraft.player;
            if (player == null || player.distanceToSqr(options.x(), options.y(), options.z()) > 36) onClose();
        }

        @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            if (minecraft == null || minecraft.player == null) return;
            var camera = minecraft.gameRenderer.getMainCamera();
            var origin = camera.getPosition();
            double x = options.x() - origin.x;
            double y = options.y() + 2.25 - origin.y;
            double z = options.z() - origin.z;
            double yaw = Math.toRadians(camera.getYRot());
            double pitch = Math.toRadians(camera.getXRot());
            double right = x * Math.cos(yaw) + z * Math.sin(yaw);
            double forward = -x * Math.sin(yaw) + z * Math.cos(yaw);
            double depth = forward * Math.cos(pitch) - y * Math.sin(pitch);
            double up = y * Math.cos(pitch) + forward * Math.sin(pitch);
            double scale = height / (2.0 * Math.tan(Math.toRadians(minecraft.options.fov().get()) / 2));
            int anchorX = depth > .1 ? (int) (width / 2.0 + right * scale / depth) : width / 2;
            int anchorY = depth > .1 ? (int) (height / 2.0 - up * scale / depth) : height / 2;
            count = Math.min(PAGE_SIZE, options.labels().size() - page * PAGE_SIZE);
            boolean paginated = options.labels().size() > PAGE_SIZE;
            int panelHeight = 28 + count * 18 + (paginated ? 18 : 0);
            int maxLeft = width >= PANEL_WIDTH + 246 ? width - PANEL_WIDTH - 230 : width - PANEL_WIDTH - 8;
            left = Math.clamp(anchorX - PANEL_WIDTH / 2, 8, Math.max(8, maxLeft));
            top = Math.clamp(anchorY - panelHeight - 12, 8, Math.max(8, height - panelHeight - 8));
            if (width < PANEL_WIDTH + 246 && height - panelHeight - 8 >= 62) top = Math.max(top, 62);
            graphics.fill(left + 2, top + 3, left + PANEL_WIDTH + 2, top + panelHeight + 3, 0x80000000);
            graphics.fill(left, top, left + PANEL_WIDTH, top + panelHeight, 0xFFF1E6CF);
            graphics.fill(left + 2, top + 2, left + PANEL_WIDTH - 2, top + panelHeight - 2, 0xFF18283A);
            graphics.fill(left + 3, top + 3, left + PANEL_WIDTH - 3, top + 18, 0xFF2D4B5F);
            graphics.drawString(font, title, left + 10, top + 6, 0xFFFFD984, false);
            for (int i = 0; i < count; i++) {
                int rowY = top + 22 + i * 18;
                graphics.fill(left + 8, rowY, left + PANEL_WIDTH - 8, rowY + 15, 0xFF426D78);
                String label = font.plainSubstrByWidth(options.labels().get(page * PAGE_SIZE + i), PANEL_WIDTH - 28);
                graphics.drawString(font, label, left + 12, rowY + 4, 0xFFFFFFFF, false);
            }
            if (paginated) {
                int yPage = top + 24 + count * 18;
                if (page > 0) graphics.drawString(font, "‹ Anterior", left + 10, yPage, 0xFFFFD984, false);
                if ((page + 1) * PAGE_SIZE < options.labels().size())
                    graphics.drawString(font, "Próximo ›", left + PANEL_WIDTH - 63, yPage, 0xFFFFD984, false);
            }
            int tail = Math.clamp(anchorX, left + 12, left + PANEL_WIDTH - 12);
            graphics.fill(tail - 3, top + panelHeight, tail + 3, top + panelHeight + 3, 0xFFF1E6CF);
        }

        private void answer(int index) {
            if (answered) return;
            answered = true;
            if (ClientPlayNetworking.canSend(DialogueSessions.Choose.TYPE))
                ClientPlayNetworking.send(new DialogueSessions.Choose(options.token(), index));
            if (minecraft != null && minecraft.screen == this) minecraft.setScreen(null);
        }

        @Override public void onClose() { answer(-1); }
        @Override public void removed() { answer(-1); }
        @Override public boolean isPauseScreen() { return false; }

        @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button != 0 || mouseX < left + 8 || mouseX >= left + PANEL_WIDTH - 8) return false;
            double offset = mouseY - (top + 22);
            if (offset >= 0 && offset < count * 18 && offset % 18 < 15) {
                answer(page * PAGE_SIZE + (int) offset / 18);
                return true;
            }
            if (options.labels().size() > PAGE_SIZE && offset >= count * 18 && offset < count * 18 + 18) {
                if (mouseX < left + PANEL_WIDTH / 2 && page > 0) page--;
                else if (mouseX >= left + PANEL_WIDTH / 2 && (page + 1) * PAGE_SIZE < options.labels().size()) page++;
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

}
