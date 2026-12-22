package ru.fannyvisuals.render;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import ru.fannyvisuals.gui.FannyClickGui;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class FannyVisualsRenderer {
    private static final List<JumpCircle> circles = new ArrayList<>();
    private static final List<TrailPoint> trailPoints = new ArrayList<>();
    private static boolean wasOnGround = true;

    public static void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        // Автоматический спавн круга при прыжке
        boolean onGround = client.player.isOnGround();
        if (wasOnGround && !onGround && client.player.getVelocity().y > 0 && FannyClickGui.jumpCircleEnabled) {
            circles.add(new JumpCircle(client.player.getPos(), System.currentTimeMillis()));
        }
        wasOnGround = onGround;

        // Запись точек для шлейфа (Trails)
        if (FannyClickGui.trailsEnabled) {
            trailPoints.add(new TrailPoint(client.player.getPos().add(0, 0.15, 0), System.currentTimeMillis()));
        } else {
            trailPoints.clear();
        }

        // Fullbright (яркость)
        if (FannyClickGui.fullbrightEnabled) {
            client.options.getGamma().setValue(16.0);
        }
    }

    public static void onRenderWorld(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        Vec3d cameraPos = client.gameRenderer.getCamera().getPos();
        float tickDelta = client.getRenderTickCounter().getTickDelta(true);

        // Безопасный пайплайн RenderLayers.lightning() (POSITION_COLOR) для 1.21.11
        VertexConsumer buffer = consumers.getBuffer(RenderLayers.lightning());

        // 1. Рендер ✧ Jump Circle
        if (FannyClickGui.jumpCircleEnabled && !circles.isEmpty()) {
            renderJumpCircles(matrices, buffer, cameraPos);
        }

        // 2. Рендер ✧ ChinaHat (от 3-го лица)
        if (FannyClickGui.chinaHatEnabled && !client.options.getPerspective().isFirstPerson()) {
            renderChinaHat(matrices, buffer, cameraPos, client, tickDelta);
        }

        // 3. Рендер Trails (неоновый шлейф)
        if (FannyClickGui.trailsEnabled && trailPoints.size() > 1) {
            renderTrails(matrices, buffer, cameraPos);
        }

        // 4. Рендер TargetESP (кольцо вокруг цели в PvP)
        if (FannyClickGui.targetEspEnabled && client.targetedEntity instanceof LivingEntity target && target != client.player) {
            renderTargetEsp(matrices, buffer, cameraPos, target, tickDelta);
        }
    }

    private static void renderJumpCircles(MatrixStack matrices, VertexConsumer buffer, Vec3d cameraPos) {
        long now = System.currentTimeMillis();
        Iterator<JumpCircle> it = circles.iterator();

        while (it.hasNext()) {
            JumpCircle c = it.next();
            float progress = (now - c.spawnTime) / 900.0f;
            if (progress >= 1.0f) {
                it.remove();
                continue;
            }

            float innerR = 0.15f + progress * 1.25f;
            float outerR = innerR + 0.14f;
            float alpha = (1.0f - progress) * 0.85f;

            matrices.push();
            matrices.translate(c.pos.x - cameraPos.x, c.pos.y - cameraPos.y + 0.02, c.pos.z - cameraPos.z);
            Matrix4f matrix = matrices.peek().getPositionMatrix();

            int segments = 48;
            for (int i = 0; i < segments; i++) {
                double a1 = Math.PI * 2 * i / segments;
                double a2 = Math.PI * 2 * (i + 1) / segments;

                float cos1 = (float) Math.cos(a1), sin1 = (float) Math.sin(a1);
                float cos2 = (float) Math.cos(a2), sin2 = (float) Math.sin(a2);

                // Квад сегмента кольца (RenderLayers.lightning использует QUADS)
                buffer.vertex(matrix, cos1 * innerR, 0, sin1 * innerR).color(0.54f, 0.36f, 0.96f, 0.0f);
                buffer.vertex(matrix, cos1 * outerR, 0, sin1 * outerR).color(0.65f, 0.45f, 1.0f, alpha);
                buffer.vertex(matrix, cos2 * outerR, 0, sin2 * outerR).color(0.65f, 0.45f, 1.0f, alpha);
                buffer.vertex(matrix, cos2 * innerR, 0, sin2 * innerR).color(0.54f, 0.36f, 0.96f, 0.0f);
            }
            matrices.pop();
        }
    }

    private static void renderChinaHat(MatrixStack matrices, VertexConsumer buffer, Vec3d cameraPos, MinecraftClient client, float tickDelta) {
        double x = client.player.prevX + (client.player.getX() - client.player.prevX) * tickDelta - cameraPos.x;
        double y = client.player.prevY + (client.player.getY() - client.player.prevY) * tickDelta - cameraPos.y + client.player.getHeight() + 0.05;
        double z = client.player.prevZ + (client.player.getZ() - client.player.prevZ) * tickDelta - cameraPos.z;

        if (client.player.isSneaking()) {
            y -= 0.25;
        }

        matrices.push();
        matrices.translate(x, y, z);
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        int segments = 40;
        float radius = 0.58f;
        float height = 0.32f;

        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments;
            double a2 = Math.PI * 2 * (i + 1) / segments;

            float cos1 = (float) Math.cos(a1) * radius, sin1 = (float) Math.sin(a1) * radius;
            float cos2 = (float) Math.cos(a2) * radius, sin2 = (float) Math.sin(a2) * radius;

            buffer.vertex(matrix, 0, height, 0).color(0.70f, 0.50f, 1.0f, 0.88f);
            buffer.vertex(matrix, cos1, 0, sin1).color(0.45f, 0.22f, 0.88f, 0.70f);
            buffer.vertex(matrix, cos2, 0, sin2).color(0.45f, 0.22f, 0.88f, 0.70f);
            buffer.vertex(matrix, 0, height, 0).color(0.70f, 0.50f, 1.0f, 0.88f);
        }

        matrices.pop();
    }

    private static void renderTrails(MatrixStack matrices, VertexConsumer buffer, Vec3d cameraPos) {
        long now = System.currentTimeMillis();
        trailPoints.removeIf(p -> now - p.time > 1400);
        if (trailPoints.size() < 2) return;

        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        for (int i = 0; i < trailPoints.size() - 1; i++) {
            TrailPoint p1 = trailPoints.get(i);
            TrailPoint p2 = trailPoints.get(i + 1);
            float alpha = (1.0f - (now - p1.time) / 1400.0f) * 0.75f;

            buffer.vertex(matrix, (float) p1.pos.x, (float) p1.pos.y, (float) p1.pos.z).color(0.54f, 0.36f, 0.96f, alpha);
            buffer.vertex(matrix, (float) p1.pos.x, (float) p1.pos.y + 0.35f, (float) p1.pos.z).color(0.70f, 0.50f, 1.0f, 0.0f);
            buffer.vertex(matrix, (float) p2.pos.x, (float) p2.pos.y + 0.35f, (float) p2.pos.z).color(0.70f, 0.50f, 1.0f, 0.0f);
            buffer.vertex(matrix, (float) p2.pos.x, (float) p2.pos.y, (float) p2.pos.z).color(0.54f, 0.36f, 0.96f, alpha);
        }

        matrices.pop();
    }

    private static void renderTargetEsp(MatrixStack matrices, VertexConsumer buffer, Vec3d cameraPos, Entity target, float tickDelta) {
        double x = target.prevX + (target.getX() - target.prevX) * tickDelta - cameraPos.x;
        double y = target.prevY + (target.getY() - target.prevY) * tickDelta - cameraPos.y;
        double z = target.prevZ + (target.getZ() - target.prevZ) * tickDelta - cameraPos.z;

        double wave = (Math.sin(System.currentTimeMillis() / 250.0) + 1.0) * 0.5 * target.getHeight();

        matrices.push();
        matrices.translate(x, y + wave, z);
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        int segments = 36;
        float radius = target.getWidth() * 0.85f;
        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments;
            double a2 = Math.PI * 2 * (i + 1) / segments;

            float cos1 = (float) Math.cos(a1) * radius, sin1 = (float) Math.sin(a1) * radius;
            float cos2 = (float) Math.cos(a2) * radius, sin2 = (float) Math.sin(a2) * radius;

            buffer.vertex(matrix, cos1, 0, sin1).color(0.65f, 0.45f, 1.0f, 0.9f);
            buffer.vertex(matrix, cos1, 0.08f, sin1).color(0.54f, 0.36f, 0.96f, 0.2f);
            buffer.vertex(matrix, cos2, 0.08f, sin2).color(0.54f, 0.36f, 0.96f, 0.2f);
            buffer.vertex(matrix, cos2, 0, sin2).color(0.65f, 0.45f, 1.0f, 0.9f);
        }

        matrices.pop();
    }

    private record JumpCircle(Vec3d pos, long spawnTime) {}
    private record TrailPoint(Vec3d pos, long time) {}
}
