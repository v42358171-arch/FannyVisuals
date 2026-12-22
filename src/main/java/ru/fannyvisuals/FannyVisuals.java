package ru.fannyvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class FannyVisuals implements ModInitializer, ClientModInitializer {
    private static KeyBinding openGuiKey;

    public static boolean jumpCircles = true;
    public static boolean chinaHat = true;
    public static boolean targetEsp = true;
    public static boolean trails = true;
    public static boolean hitParticles = true;
    public static boolean watermark = true;
    public static boolean fullbright = true;
    public static boolean purpleTint = false;
    public static boolean vignette = true;
    public static boolean armorHud = true;
    public static boolean targetHud = true;
    public static boolean customCrosshair = true;

    private static final List<JumpCircle> circles = new ArrayList<>();
    private static final List<Vec3d> trailPoints = new ArrayList<>();
    private static boolean wasOnGround = true;

    @Override
    public void onInitialize() {
    }

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fannyvisuals.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "FannyVisuals"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new FannyClickGui());
                }
            }
            onTick(client);
        });

        WorldRenderEvents.AFTER_ENTITIES.register(this::onWorldRender);
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> onHudRender(drawContext));
    }

    private void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        boolean onGround = client.player.isOnGround();
        if (wasOnGround && !onGround && client.player.getVelocity().y > 0 && jumpCircles) {
            circles.add(new JumpCircle(new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ())));
        }
        wasOnGround = onGround;

        Iterator<JumpCircle> it = circles.iterator();
        while (it.hasNext()) {
            JumpCircle c = it.next();
            c.age++;
            if (c.age > 35) it.remove();
        }

        if (trails) {
            trailPoints.add(new Vec3d(client.player.getX(), client.player.getY() + 0.15, client.player.getZ()));
            if (trailPoints.size() > 35) trailPoints.remove(0);
        } else {
            trailPoints.clear();
        }

        if (hitParticles && client.player.handSwinging && client.crosshairTarget instanceof EntityHitResult hit) {
            Entity target = hit.getEntity();
            for (int i = 0; i < 4; i++) {
                client.world.addParticle(
                        ParticleTypes.DRAGON_BREATH,
                        target.getX() + (Math.random() - 0.5),
                        target.getY() + target.getHeight() * 0.5,
                        target.getZ() + (Math.random() - 0.5),
                        (Math.random() - 0.5) * 0.15, 0.1, (Math.random() - 0.5) * 0.15
                );
            }
        }

        if (fullbright && client.options.getGamma().getValue() < 15.0) {
            client.options.getGamma().setValue(15.0);
        }
    }

    private void onWorldRender(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        MatrixStack matrices = context.matrices();
        VertexConsumerProvider consumers = context.consumers();
        if (matrices == null || consumers == null) return;

        Vec3d cam = context.camera().getPos();
        VertexConsumer buffer = consumers.getBuffer(RenderLayers.lightning());
        float tickDelta = context.tickCounter().getTickProgress(true);

        if (jumpCircles && !circles.isEmpty()) {
            for (JumpCircle c : circles) {
                float progress = (c.age + tickDelta) / 35.0f;
                float radius = 0.25f + progress * 1.45f;
                float alpha = Math.max(0f, 1.0f - progress);
                drawRing(matrices, buffer, c.pos.x - cam.x, c.pos.y - cam.y + 0.03, c.pos.z - cam.z, radius, alpha);
            }
        }

        if (chinaHat && !client.options.getPerspective().isFirstPerson()) {
            Vec3d pPos = client.player.getLerpedPos(tickDelta);
            double x = pPos.x - cam.x;
            double y = pPos.y + client.player.getHeight() + 0.05 - cam.y;
            double z = pPos.z - cam.z;
            drawCone(matrices, buffer, x, y, z, 0.62f, 0.34f);
        }

        if (trails && trailPoints.size() > 1) {
            Matrix4f mat = matrices.peek().getPositionMatrix();
            for (int i = 0; i < trailPoints.size() - 1; i++) {
                Vec3d p1 = trailPoints.get(i).subtract(cam);
                Vec3d p2 = trailPoints.get(i + 1).subtract(cam);
                float a = (float) i / trailPoints.size();
                buffer.vertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).color(0.55f, 0.36f, 0.96f, a * 0.85f);
                buffer.vertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).color(0.75f, 0.52f, 0.99f, a * 0.85f);
            }
        }

        if (targetEsp && client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target) {
            Vec3d tPos = target.getLerpedPos(tickDelta);
            double offset = Math.sin(System.currentTimeMillis() / 220.0) * (target.getHeight() * 0.45) + target.getHeight() * 0.5;
            drawRing(matrices, buffer, tPos.x - cam.x, tPos.y + offset - cam.y, tPos.z - cam.z, 0.65f, 0.9f);
        }
    }

    private void onHudRender(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        TextRenderer tr = client.textRenderer;

        if (purpleTint) {
            ctx.fill(0, 0, w, h, new Color(138, 92, 246, 26).getRGB());
        }

        if (vignette) {
            int c = new Color(138, 92, 246, 55).getRGB();
            ctx.fill(0, 0, w, 4, c);
            ctx.fill(0, h - 4, w, h, c);
            ctx.fill(0, 0, 4, h, c);
            ctx.fill(w - 4, 0, w, h, c);
        }

        if (watermark) {
            String text = "✦ FannyVisuals | " + client.getCurrentFps() + " FPS";
            int boxW = tr.getWidth(text) + 14;
            ctx.fill(8, 8, 8 + boxW, 24, new Color(14, 14, 22, 210).getRGB());
            ctx.fill(8, 8, 10, 24, new Color(138, 92, 246, 255).getRGB());
            ctx.drawTextWithShadow(tr, text, 15, 12, 0xFFFFFF);
        }

        if (armorHud) {
            int x = w / 2 + 12;
            int y = h - 55;
            for (ItemStack stack : client.player.getInventory().armor) {
                if (!stack.isEmpty()) {
                    ctx.drawItem(stack, x, y);
                    ctx.drawStackOverlay(tr, stack, x, y);
                    x += 18;
                }
            }
        }

        if (targetHud && client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target) {
            int tx = w / 2 + 16;
            int ty = h / 2 + 16;
            ctx.fill(tx, ty, tx + 115, ty + 32, new Color(14, 14, 22, 220).getRGB());
            ctx.fill(tx, ty, tx + 2, ty + 32, new Color(138, 92, 246, 255).getRGB());
            ctx.drawTextWithShadow(tr, target.getName().getString(), tx + 7, ty + 5, 0xFFFFFF);
            float hpPct = Math.min(1f, target.getHealth() / Math.max(1f, target.getMaxHealth()));
            ctx.fill(tx + 7, ty + 19, tx + 108, ty + 25, new Color(35, 33, 55, 255).getRGB());
            ctx.fill(tx + 7, ty + 19, tx + 7 + (int) (101 * hpPct), ty + 25, new Color(138, 92, 246, 255).getRGB());
        }

        if (customCrosshair) {
            int cx = w / 2;
            int cy = h / 2;
            int col = new Color(168, 130, 255, 230).getRGB();
            ctx.fill(cx - 5, cy, cx - 2, cy + 1, col);
            ctx.fill(cx + 3, cy, cx + 6, cy + 1, col);
            ctx.fill(cx, cy - 5, cx + 1, cy - 2, col);
            ctx.fill(cx, cy + 3, cx + 1, cy + 6, col);
        }
    }

    private void drawRing(MatrixStack matrices, VertexConsumer buffer, double cx, double cy, double cz, float radius, float alpha) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        int segs = 48;
        for (int i = 0; i < segs; i++) {
            double a1 = 2 * Math.PI * i / segs;
            double a2 = 2 * Math.PI * (i + 1) / segs;
            buffer.vertex(mat, (float) (cx + Math.cos(a1) * radius), (float) cy, (float) (cz + Math.sin(a1) * radius)).color(0.55f, 0.36f, 0.96f, alpha);
            buffer.vertex(mat, (float) (cx + Math.cos(a2) * radius), (float) cy, (float) (cz + Math.sin(a2) * radius)).color(0.75f, 0.52f, 0.99f, alpha);
        }
    }

    private void drawCone(MatrixStack matrices, VertexConsumer buffer, double cx, double cy, double cz, float radius, float height) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        int segs = 36;
        for (int i = 0; i < segs; i++) {
            double a1 = 2 * Math.PI * i / segs;
            double a2 = 2 * Math.PI * (i + 1) / segs;
            float x1 = (float) (cx + Math.cos(a1) * radius);
            float z1 = (float) (cz + Math.sin(a1) * radius);
            float x2 = (float) (cx + Math.cos(a2) * radius);
            float z2 = (float) (cz + Math.sin(a2) * radius);
            buffer.vertex(mat, (float) cx, (float) (cy + height), (float) cz).color(0.78f, 0.55f, 1.0f, 0.75f);
            buffer.vertex(mat, x1, (float) cy, z1).color(0.48f, 0.25f, 0.92f, 0.45f);
            buffer.vertex(mat, x1, (float) cy, z1).color(0.48f, 0.25f, 0.92f, 0.45f);
            buffer.vertex(mat, x2, (float) cy, z2).color(0.65f, 0.42f, 0.98f, 0.65f);
        }
    }

    private static class JumpCircle {
        final Vec3d pos;
        int age = 0;
        JumpCircle(Vec3d pos) { this.pos = pos; }
    }

    public static class FannyClickGui extends Screen {
        private static final int BG_DARK = new Color(13, 13, 21, 242).getRGB();
        private static final int HEADER_BG = new Color(21, 19, 35, 255).getRGB();
        private static final int ACCENT = new Color(138, 92, 246, 255).getRGB();
        private static final int ACCENT_GLOW = new Color(138, 92, 246, 65).getRGB();
        private static final int MUTED = new Color(155, 155, 180, 255).getRGB();

        private final List<ModBtn> buttons = new ArrayList<>();
        private float anim = 0f;

        public FannyClickGui() {
            super(Text.literal("FannyVisuals"));
        }

        @Override
        protected void init() {
            buttons.clear();
            int pw = 360;
            int ph = 260;
            int sx = (this.width - pw) / 2;
            int sy = (this.height - ph) / 2 + 38;
            int cw = (pw - 30) / 2;

            addBtn("✧ Jump Circle", "Кольца при прыжке", sx + 10, sy, cw, () -> jumpCircles, v -> jumpCircles = v);
            addBtn("✧ ChinaHat", "Неоновая шляпа", sx + 20 + cw, sy, cw, () -> chinaHat, v -> chinaHat = v);
            addBtn("TargetESP", "Подсветка цели в PvP", sx + 10, sy + 34, cw, () -> targetEsp, v -> targetEsp = v);
            addBtn("Trails", "Фиолетовый шлейф", sx + 20 + cw, sy + 34, cw, () -> trails, v -> trails = v);
            addBtn("HitParticles", "Частицы при ударе", sx + 10, sy + 68, cw, () -> hitParticles, v -> hitParticles = v);
            addBtn("Watermark", "Плашка с FPS", sx + 20 + cw, sy + 68, cw, () -> watermark, v -> watermark = v);
            addBtn("Fullbright", "Яркость в темноте", sx + 10, sy + 102, cw, () -> fullbright, v -> fullbright = v);
            addBtn("PurpleTint", "Фиолетовый фильтр", sx + 20 + cw, sy + 102, cw, () -> purpleTint, v -> purpleTint = v);
            addBtn("Vignette", "Неоновая рамка", sx + 10, sy + 136, cw, () -> vignette, v -> vignette = v);
            addBtn("ArmorHUD", "Показ брони", sx + 20 + cw, sy + 136, cw, () -> armorHud, v -> armorHud = v);
            addBtn("TargetHUD", "ХП цели на экране", sx + 10, sy + 170, cw, () -> targetHud, v -> targetHud = v);
            addBtn("Crosshair+", "Кастомный прицел", sx + 20 + cw, sy + 170, cw, () -> customCrosshair, v -> customCrosshair = v);
        }

        private void addBtn(String n, String d, int x, int y, int w, BooleanSupplier g, Consumer<Boolean> s) {
            buttons.add(new ModBtn(n, d, x, y, w, g, s));
        }

        @Override
        public void render(DrawContext ctx, int mx, int my, float delta) {
            anim = Math.min(1f, anim + delta * 0.2f);
            ctx.fill(0, 0, this.width, this.height, new Color(8, 8, 14, (int) (145 * anim)).getRGB());

            int pw = 360;
            int ph = 260;
            int x = (this.width - pw) / 2;
            int y = (this.height - ph) / 2;

            ctx.fill(x - 2, y - 2, x + pw + 2, y + ph + 2, ACCENT_GLOW);
            ctx.fill(x, y, x + pw, y + ph, BG_DARK);
            ctx.fill(x, y, x + pw, y + 28, HEADER_BG);
            ctx.fill(x, y + 28, x + pw, y + 30, ACCENT);

            ctx.drawTextWithShadow(this.textRenderer, "✦ FannyVisuals", x + 12, y + 10, 0xFFFFFF);
            String badge = "⚙ Меню на Right Shift";
            ctx.drawTextWithShadow(this.textRenderer, badge, x + pw - this.textRenderer.getWidth(badge) - 10, y + 10, ACCENT);

            for (ModBtn b : buttons) b.render(ctx, this.textRenderer, mx, my);
            super.render(ctx, mx, my, delta);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int btn) {
            if (btn == 0) {
                for (ModBtn b : buttons) {
                    if (b.hovered(mx, my)) {
                        b.setter.accept(!b.getter.getAsBoolean());
                        return true;
                    }
                }
            }
            return super.mouseClicked(mx, my, btn);
        }

        @Override
        public boolean shouldPause() {
            return false;
        }

        private record ModBtn(String name, String desc, int x, int y, int w, BooleanSupplier getter, Consumer<Boolean> setter) {
            void render(DrawContext ctx, TextRenderer tr, int mx, int my) {
                boolean on = getter.getAsBoolean();
                int bg = on ? new Color(138, 92, 246, 55).getRGB() : (hovered(mx, my) ? new Color(34, 32, 54, 220).getRGB() : new Color(23, 22, 37, 210).getRGB());
                ctx.fill(x, y, x + w, y + 28, bg);
                if (on) ctx.fill(x, y, x + 3, y + 28, ACCENT);
                ctx.drawTextWithShadow(tr, name, x + 8, y + 5, on ? 0xFFFFFF : MUTED);
                ctx.drawTextWithShadow(tr, desc, x + 8, y + 16, MUTED);
                String st = on ? "ON" : "OFF";
                ctx.drawTextWithShadow(tr, st, x + w - tr.getWidth(st) - 7, y + 10, on ? ACCENT : MUTED);
            }
            boolean hovered(double mx, double my) {
                return mx >= x && mx <= x + w && my >= y && my <= y + 28;
            }
        }
    }
}
