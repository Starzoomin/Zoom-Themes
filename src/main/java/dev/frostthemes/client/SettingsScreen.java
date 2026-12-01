package dev.frostthemes.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Which parts of the theme are on. A part switched to "Vanilla" shows Minecraft's own texture again.
 * Texture changes are applied with one resource reload when you leave the screen.
 */
public final class SettingsScreen extends Screen {
    private static final int W = 150, GAP = 6, ROW = 24;
    private final Screen parent;

    public SettingsScreen(Screen parent) {
        super(Component.literal("Frost Themes settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        FrostConfig cfg = FrostConfig.get();
        int x0 = this.width / 2 - W - GAP / 2, x1 = this.width / 2 + GAP / 2;
        FrostConfig.Part[] parts = FrostConfig.Part.values();
        int rows = (parts.length + 1) / 2;
        int top = Math.max(34, this.height / 2 - (rows + 4) * ROW / 2);

        for (int i = 0; i < parts.length; i++) {
            FrostConfig.Part p = parts[i];
            int x = i % 2 == 0 ? x0 : x1, y = top + (i / 2) * ROW;
            addRenderableWidget(Button.builder(partLabel(p), b -> {
                cfg.setPart(p, !cfg.partOn(p));
                cfg.save();
                ThemeSwitcher.pending = true;
                b.setMessage(partLabel(p));
            }).bounds(x, y, W, 20).build());
        }
        int y = top + rows * ROW + 6;
        addRenderableWidget(Button.builder(Component.literal("Items..."), b -> this.minecraft.gui.setScreen(new ItemsScreen(this)))
                .bounds(x1, top + (parts.length / 2) * ROW, W, 20).build());
        addRenderableWidget(Button.builder(toggle("XP number in theme colour", cfg.xpColor), b -> {
            cfg.xpColor = !cfg.xpColor; cfg.save();
            b.setMessage(toggle("XP number in theme colour", cfg.xpColor));
        }).bounds(x0, y, W * 2 + GAP, 20).build());
        y += ROW;
        addRenderableWidget(Button.builder(toggle("Hide container contents list", cfg.hideContainerContents), b -> {
            cfg.hideContainerContents = !cfg.hideContainerContents; cfg.save();
            b.setMessage(toggle("Hide container contents list", cfg.hideContainerContents));
        }).bounds(x0, y, W * 2 + GAP, 20).build());
        y += ROW;
        addRenderableWidget(Button.builder(styleLabel("Mace", cfg.maceStyle), b -> {
            cfg.maceStyle = next(cfg.maceStyle);
            cfg.save();
            ThemeSwitcher.pending = true;
            b.setMessage(styleLabel("Mace", cfg.maceStyle));
        }).bounds(x0, y, W, 20).build());
        addRenderableWidget(Button.builder(styleLabel("Crystal", cfg.crystalStyle), b -> {
            cfg.crystalStyle = next(cfg.crystalStyle);
            cfg.save();
            ThemeSwitcher.pending = true;
            b.setMessage(styleLabel("Crystal", cfg.crystalStyle));
        }).bounds(x1, y, W, 20).build());
        y += ROW + 6;
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(this.width / 2 - 100, y, 200, 20).build());
    }

    private static Component partLabel(FrostConfig.Part p) {
        return Component.literal(p.label + ": " + (FrostConfig.get().partOn(p) ? "Themed" : "Vanilla"));
    }

    /** Regular -> Subtle -> Vivid -> Regular. */
    private static String next(String s) {
        return switch (s) { case "regular" -> "subtle"; case "subtle" -> "vivid"; default -> "regular"; };
    }

    private static Component styleLabel(String what, String s) {
        return Component.literal(what + " style: " + Character.toUpperCase(s.charAt(0)) + s.substring(1));
    }

    private static Component toggle(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "On" : "Off"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int rows = (FrostConfig.Part.values().length + 1) / 2;
        int top = Math.max(34, this.height / 2 - (rows + 4) * ROW / 2);
        g.centeredText(this.font, "Frost Themes settings", this.width / 2, top - 24, 0xFFFFFFFF);
        g.centeredText(this.font, "Set any part back to Minecraft's own look", this.width / 2, top - 12, 0xFFB8B8C8);
    }

    @Override
    public void onClose() {
        if (ThemeSwitcher.pending) ThemeSwitcher.reload(false);
        this.minecraft.gui.setScreen(parent);
    }
}
