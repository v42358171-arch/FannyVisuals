package ru.fannyvisuals.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class FannyClickGui extends Screen {
    private static final int BG_DARK = new Color(14, 14, 22, 240).getRGB();
    private static final int HEADER_BG = new Color(22, 20, 36, 255).getRGB();
    private static final int ACCENT_PURPLE = new Color(138, 92, 246, 255).getRGB();
    private static final int ACCENT_GLOW = new Color(138, 92, 246, 75).getRGB();
    private static final int TEXT_MUTED = new Color(160, 160, 185, 255).getRGB();

    public static boolean jumpCircleEnabled = true;
    public static boolean chinaHatEnabled = true;
    public static boolean targetEspEnabled = true;
    public static boolean trailsEnabled = true;
    public static boolean fullbrightEnabled = true;
    public static boolean aspectRatioEnabled = false;
    public static boolean customSkyEnabled = false;
    public static boolean hitParticlesEnabled = true;
    public static boolean swingAnimationEnabled = true;
    public static boolean armorHudEnabled = true;
    public static boolean noHurtCamEnabled = true;
    public static boolean worldFogEnabled = false;

    private final List<ModuleButton> buttons = new ArrayList<>();
    private float openProgress = 0f;

    public FannyClickGui() {
        super(Text.literal("FannyVisuals GUI"));
    }

    @Override
    protected void init() {
        buttons.clear();
        int panelWidth = 370;
        int panelHeight = 255;
        int startX = (this.width - panelWidth) / 2;
        int startY = (this.height - panelHeight) / 2 + 38;
        int colWidth = (panelWidth - 32) / 2;

        // Левая колонка (6 функций)
        addModule("✧ Jump Circle", "Круги при прыжке", startX + 12, startY, colWidth, () -> jumpCircleEnabled, v -> jumpCircleEnabled = v);
        addModule("✧ ChinaHat", "Неоновая шляпа", startX + 12, startY + 34, colWidth, () -> chinaHatEnabled, v -> chinaHatEnabled = v);
        addModule("TargetESP", "Кольцо вокруг цели", startX + 12, startY + 68, colWidth, () -> targetEspEnabled, v -> targetEspEnabled = v);
        addModule("Trails", "Неоновый след игрока", startX + 12, startY + 102, colWidth, () -> trailsEnabled, v -> trailsEnabled = v);
        addModule("HitParticles", "Частицы при ударе", startX + 12, startY + 136, colWidth, () -> hitParticlesEnabled, v -> hitParticlesEnabled = v);
        addModule("SwingAnim", "Плавный взмах руки", startX + 12, startY + 170, colWidth, () -> swingAnimationEnabled, v -> swingAnimationEnabled = v);

        // Правая колонка (6 функций)
        int col2X = startX + 20 + colWidth;
        addModule("Fullbright", "Яркость в темноте", col2X, startY, colWidth, () -> fullbrightEnabled, v -> fullbrightEnabled = v);
        addModule("PurpleSky", "Фиолетовое небо", col2X, startY + 34, colWidth, () -> customSkyEnabled, v -> customSkyEnabled = v);
        addModule("WorldFog", "Фиолетовый туман", col2X, startY + 68, colWidth, () -> worldFogEnabled, v -> worldFogEnabled = v);
        addModule("ArmorHUD", "Прочность брони", col2X, startY + 102, colWidth, () -> armorHudEnabled, v -> armorHudEnabled = v);
        addModule("NoHurtCam", "Без тряски экрана", col2X, startY + 136, colWidth, () -> noHurtCamEnabled, v -> noHurtCamEnabled = v);
        addModule("AspectRatio", "Растяг экрана PvP", col2X, startY + 170, colWidth, () -> aspectRatioEnabled, v -> aspectRatioEnabled = v);
    }

    private void addModule(String name, String desc, int x, int y, int width, BooleanSupplier getter, Consumer<Boolean> setter) {
        buttons.add(new ModuleButton(name, desc, x, y, width, getter, setter));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        openProgress = Math.min(1.0f, openProgress + delta * 0.15f);

        context.fill(0, 0, this.width, this.height, new Color(8, 8, 14, (int) (145 * openProgress)).getRGB());

        int panelWidth = 370;
        int panelHeight = 255;
        int x = (this.width - panelWidth) / 2;
        int y = (this.height - panelHeight) / 2;

        context.fill(x - 2, y - 2, x + panelWidth + 2, y + panelHeight + 2, ACCENT_GLOW);
        context.fill(x, y, x + panelWidth, y + panelHeight, BG_DARK);
        context.fill(x, y, x + panelWidth, y + 28, HEADER_BG);
        context.fill(x, y + 28, x + panelWidth, y + 30, ACCENT_PURPLE);

        context.drawTextWithShadow(this.textRenderer, "✦ FannyVisuals", x + 12, y + 10, 0xFFFFFF);
        String hint = "⚙ Меню на Right Shift";
        context.drawTextWithShadow(this.textRenderer, hint, x + panelWidth - this.textRenderer.getWidth(hint) - 12, y + 10, ACCENT_PURPLE);

        for (ModuleButton btn : buttons) {
            btn.render(context, this.textRenderer, mouseX, mouseY);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (ModuleButton btn : buttons) {
                if (btn.isHovered(mouseX, mouseY)) {
                    btn.toggle();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static class ModuleButton {
        private final String name;
        private final String desc;
        private final int x, y, width;
        private final BooleanSupplier getter;
        private final Consumer<Boolean> setter;

        public ModuleButton(String name, String desc, int x, int y, int width,
                            BooleanSupplier getter, Consumer<Boolean> setter) {
            this.name = name;
            this.desc = desc;
            this.x = x;
            this.y = y;
            this.width = width;
            this.getter = getter;
            this.setter = setter;
        }

        public void render(DrawContext ctx, net.minecraft.client.font.TextRenderer tr, int mouseX, int mouseY) {
            boolean enabled = getter.getAsBoolean();
            boolean hovered = isHovered(mouseX, mouseY);

            int bg = enabled ? new Color(138, 92, 246, 55).getRGB()
                    : (hovered ? new Color(35, 33, 55, 220).getRGB() : new Color(24, 23, 38, 200).getRGB());

            ctx.fill(x, y, x + width, y + 28, bg);
            if (enabled) {
                ctx.fill(x, y, x + 3, y + 28, ACCENT_PURPLE);
            }

            ctx.drawTextWithShadow(tr, name, x + 8, y + 5, enabled ? 0xFFFFFF : TEXT_MUTED);
            ctx.drawTextWithShadow(tr, desc, x + 8, y + 16, TEXT_MUTED);

            String status = enabled ? "ON" : "OFF";
            int statusColor = enabled ? ACCENT_PURPLE : TEXT_MUTED;
            ctx.drawTextWithShadow(tr, status, x + width - tr.getWidth(status) - 6, y + 10, statusColor);
        }

        public boolean isHovered(double mx, double my) {
            return mx >= x && mx <= x + width && my >= y && my <= y + 28;
        }

        public void toggle() {
            setter.accept(!getter.getAsBoolean());
        }
    }
}
