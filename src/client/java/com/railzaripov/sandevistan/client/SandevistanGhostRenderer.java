package com.railzaripov.sandevistan.client;

import com.railzaripov.sandevistan.client.render.PlayerPoseSnapshot;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.entity.EntityRenderDispatcher;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/**
 * Draws translucent copies of the local player's actual vanilla player model.
 * The snapshots are taken on client ticks, then rendered in world space after
 * normal entities so they are not tied to the player's current position.
 */
public final class SandevistanGhostRenderer {
    private static final int HISTORY_TICKS = 16;
    private static final int GHOST_COUNT = 6;
    private static final int SNAPSHOT_SPACING = 2;
    private static final Deque<PlayerPoseSnapshot> HISTORY = new ArrayDeque<>();
    private static boolean wasActive;

    private SandevistanGhostRenderer() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(SandevistanGhostRenderer::render);
    }

    public static void tick(AbstractClientPlayerEntity player, boolean active) {
        if (player == null) {
            HISTORY.clear();
            wasActive = false;
            return;
        }

        if (active) {
            if (!wasActive) HISTORY.clear();
            float limbPos = player.limbAnimator.getPos(1.0F);
            float limbSpeed = player.limbAnimator.getSpeed(1.0F);
            float relativeHeadYaw = MathHelper.wrapDegrees(player.getHeadYaw() - player.getBodyYaw());
            HISTORY.addFirst(new PlayerPoseSnapshot(
                player.getX(), player.getY(), player.getZ(),
                player.getYaw(), player.getBodyYaw(), player.getPitch(),
                relativeHeadYaw, limbPos, limbSpeed, player.age
            ));
            while (HISTORY.size() > HISTORY_TICKS) HISTORY.removeLast();
        } else if (wasActive || !HISTORY.isEmpty()) {
            // Leave a short visual tail after deactivation instead of cutting it off.
            HISTORY.pollLast();
        }
        wasActive = active;
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        AbstractClientPlayerEntity player = client.player;
        MatrixStack matrices = context.matrixStack();
        if (player == null || matrices == null || HISTORY.size() < (GHOST_COUNT * SNAPSHOT_SPACING + 1)) return;
        // WorldRenderContext.consumers() is allowed to be null depending on the
        // renderer path. Use Minecraft's entity buffer directly so ghosts are
        // still submitted in AFTER_ENTITIES instead of silently not rendering.
        VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();

        EntityRenderDispatcher dispatcher = client.getEntityRenderDispatcher();
        if (!(dispatcher.getRenderer(player) instanceof PlayerEntityRenderer playerRenderer)) return;

        PlayerEntityModel<AbstractClientPlayerEntity> model = playerRenderer.getModel();
        // World entity vertices in this render pass are camera-relative.
        // Use the same world-minus-camera coordinates as vanilla entity rendering.
        Vec3d camera = context.camera().getPos();
        float tickDelta = context.tickCounter().getTickDelta(false);

        // Oldest copy first: alpha blending then produces a readable layered trail.
        for (int ghost = GHOST_COUNT - 1; ghost >= 0; ghost--) {
            int historyIndex = (ghost + 1) * SNAPSHOT_SPACING;
            PlayerPoseSnapshot pose = getAt(historyIndex);
            if (pose == null) continue;

            float fade = 1.0F - (float) ghost / (GHOST_COUNT + 1.0F);
            int alpha = MathHelper.clamp((int) (42.0F + fade * 105.0F), 24, 150);
            int cyanTint = (alpha << 24) | 0x00BCEEFF;

            matrices.push();
            matrices.translate(pose.x() - camera.x, pose.y() - camera.y, pose.z() - camera.z);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - pose.bodyYaw()));
            // Match LivingEntityRenderer's vanilla model-space conversion.
            // Without the negative X/Y scale the player model is inverted.
            matrices.scale(-1.0F, -1.0F, 1.0F);
            matrices.scale(0.9375F, 0.9375F, 0.9375F);
            matrices.translate(0.0D, -1.501D, 0.0D);

            float animationProgress = pose.age() + tickDelta;
            model.setVisible(true);
            model.animateModel(player, pose.limbPos(), pose.limbSpeed(), tickDelta);
            model.setAngles(player, pose.limbPos(), pose.limbSpeed(), animationProgress,
                pose.relativeHeadYaw(), pose.pitch());

            VertexConsumer vertices = consumers.getBuffer(RenderLayer.getEntityTranslucent(playerRenderer.getTexture(player)));
            // Full-bright cyan tint keeps the afterimages visible in dark areas.
            model.render(matrices, vertices, 0x00F000F0, OverlayTexture.DEFAULT_UV, cyanTint);
            matrices.pop();
        }

        // Flush our translucent entity layer now; otherwise vertices may remain
        // queued until after the world pass and appear to be missing.
        consumers.draw();

        // Restore the live model pose; vanilla may render the player again in third person.
        float liveLimbPos = player.limbAnimator.getPos(tickDelta);
        float liveLimbSpeed = player.limbAnimator.getSpeed(tickDelta);
        model.animateModel(player, liveLimbPos, liveLimbSpeed, tickDelta);
        model.setAngles(player, liveLimbPos, liveLimbSpeed, player.age + tickDelta,
            MathHelper.wrapDegrees(player.getHeadYaw() - player.getBodyYaw()), player.getPitch());
    }

    private static PlayerPoseSnapshot getAt(int index) {
        if (index < 0 || index >= HISTORY.size()) return null;
        Iterator<PlayerPoseSnapshot> iterator = HISTORY.iterator();
        for (int i = 0; iterator.hasNext(); i++) {
            PlayerPoseSnapshot snapshot = iterator.next();
            if (i == index) return snapshot;
        }
        return null;
    }
}
