package com.railzaripov.sandevistan.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class SandevistanClient implements ClientModInitializer {
    private static KeyBinding activateKey;
    private static double energy = 100.0;
    private static int activeTicks = 0;
    private static final int MAX_ACTIVE_TICKS = 300; // 15 seconds (must match server ACTIVE_TICKS)
    private static final double DRAIN_PER_TICK = 100.0 / MAX_ACTIVE_TICKS;
    private static final double REGEN_PER_TICK = 100.0 / 400.0;

    @Override
    public void onInitializeClient() {
        activateKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.sandevistan.activate", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V,
            "category.sandevistan"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                activeTicks = 0;
                energy = 100.0;
                SandevistanGhostRenderer.tick(null, false);
                return;
            }
            while (activateKey.wasPressed()) {
                if (activeTicks > 0) {
                    activeTicks = 0;
                    client.player.networkHandler.sendChatCommand("sandevistan");
                } else if (energy >= 15.0) {
                    activeTicks = (int) Math.min(MAX_ACTIVE_TICKS, Math.floor(energy / DRAIN_PER_TICK));
                    client.player.networkHandler.sendChatCommand("sandevistan");
                } else {
                    client.player.sendMessage(Text.literal("§bНедостаточно заряда батареи"), true);
                }
            }
            if (activeTicks > 0) {
                activeTicks--;
                energy = Math.max(0.0, energy - DRAIN_PER_TICK);
                if (energy <= 0.0) activeTicks = 0;
            } else {
                energy = Math.min(100.0, energy + REGEN_PER_TICK);
            }
            SandevistanGhostRenderer.tick(client.player, activeTicks > 0);
        });

        SandevistanGhostRenderer.register();
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> renderHud(MinecraftClient.getInstance(), drawContext));
    }

    private static void renderHud(MinecraftClient client, DrawContext context) {
        if (client.player == null || client.options.hudHidden) return;
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        int x = width - 146;
        int y = height - 42;
        int fill = (int) Math.round(energy * 1.24);

        if (activeTicks > 0) {
            context.fill(0, 0, width, height, 0x1600CFFF);
            for (int line = 0; line < height; line += 5) {
                context.fill(0, line, width, line + 1, 0x1200DFFF);
            }
        }

        context.fill(x - 8, y - 8, width - 8, height - 8, 0xB9001018);
        context.drawTextWithShadow(client.textRenderer, "SANDEVISTAN", x, y - 3, 0xFF55E9FF);
        context.fill(x, y + 12, x + 124, y + 20, 0xFF263640);
        if (fill > 0) context.fill(x, y + 12, x + fill, y + 20, energy > 20 ? 0xFF35DDF5 : 0xFFFFB347);
        String status = activeTicks > 0 ? "ACTIVE" : "CHARGING";
        context.drawTextWithShadow(client.textRenderer,
            String.format(java.util.Locale.ROOT, "%s  %d%%", status, Math.round(energy)),
            x, y + 23, 0xFFE6F9FF);
    }
}
