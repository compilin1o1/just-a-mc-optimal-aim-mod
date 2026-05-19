package com.optimalhit.mod;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class OptimalHitRenderer {

    // Vanilla reach distance
    private static final double MAX_REACH = 3.0;

    // World-space half-size of the dot quad
    private static final float DOT_HALF = 0.030f;
    private static final float DOT_INNER = 0.014f;

    public static void onWorldRender(WorldRenderContext context) {
        if (!OptimalHitMod.isEnabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) return;

        MatrixStack matrices = context.matrixStack();
        Camera camera = context.camera();
        Vec3d camPos = camera.getPos();

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity)) continue;
            if (entity == client.player) continue;
            if (entity instanceof PlayerEntity pe && pe.isSpectator()) continue;

            Vec3d eyePos = client.player.getEyePos();

            // Broad distance cull before expensive box math
            double roughDist = eyePos.distanceTo(entity.getPos());
            if (roughDist > MAX_REACH + entity.getHeight() + 1.0) continue;

            // Closest point on bounding box to the player's eye
            Box box = entity.getBoundingBox();
            Vec3d closest = closestPointOnBox(eyePos, box);

            double distToBox = eyePos.distanceTo(closest);
            if (distToBox > MAX_REACH) continue;

            renderDot(matrices, camPos, camera, closest);
        }
    }

    private static Vec3d closestPointOnBox(Vec3d point, Box box) {
        double x = Math.max(box.minX, Math.min(point.x, box.maxX));
        double y = Math.max(box.minY, Math.min(point.y, box.maxY));
        double z = Math.max(box.minZ, Math.min(point.z, box.maxZ));
        return new Vec3d(x, y, z);
    }

    private static void renderDot(MatrixStack matrices, Vec3d camPos, Camera camera, Vec3d worldPos) {
        matrices.push();

        // Move to dot position in camera-relative space
        matrices.translate(
            worldPos.x - camPos.x,
            worldPos.y - camPos.y,
            worldPos.z - camPos.z
        );

        // Billboard: apply inverse camera rotation so quad always faces us
        Quaternionf rot = new Quaternionf(camera.getRotation());
        matrices.multiply(rot);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();  // renders through walls; change to enableDepthTest() to hide behind geometry
        RenderSystem.disableCull();

        Tessellator tessellator = Tessellator.getInstance();
        Matrix4f mat = matrices.peek().getPositionMatrix();

        // ── Outer dark red quad ──────────────────────────────────────────
        BufferBuilder buf = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        float r = 0.55f, g = 0.0f, b = 0.0f, a = 1.0f;
        float h = DOT_HALF;
        buf.vertex(mat, -h, -h, 0).color(r, g, b, a);
        buf.vertex(mat,  h, -h, 0).color(r, g, b, a);
        buf.vertex(mat,  h,  h, 0).color(r, g, b, a);
        buf.vertex(mat, -h,  h, 0).color(r, g, b, a);
        BufferRenderer.drawWithGlobalProgram(buf.end());

        // ── Bright red inner highlight ───────────────────────────────────
        BufferBuilder buf2 = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        float ih = DOT_INNER;
        buf2.vertex(mat, -ih, -ih, 0).color(1.0f, 0.08f, 0.08f, 1.0f);
        buf2.vertex(mat,  ih, -ih, 0).color(1.0f, 0.08f, 0.08f, 1.0f);
        buf2.vertex(mat,  ih,  ih, 0).color(1.0f, 0.08f, 0.08f, 1.0f);
        buf2.vertex(mat, -ih,  ih, 0).color(1.0f, 0.08f, 0.08f, 1.0f);
        BufferRenderer.drawWithGlobalProgram(buf2.end());

        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        matrices.pop();
    }
}
