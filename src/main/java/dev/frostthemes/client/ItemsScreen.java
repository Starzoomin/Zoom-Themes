package dev.frostthemes.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Every themed item, with the texture it uses right now. Click one to pick its texture from any theme (or vanilla),
 * e.g. Lightning's sword with Fire's mace. Presets save and load a whole setup.
 */
public final class ItemsScreen extends Screen {
    private static final int W = 124, H = 20, GAP = 4, COLS = 3;
    private final Screen parent;
    private final List<Object[]> cells = new ArrayList<>();   // {x, y, key}

    public ItemsScreen(Screen parent) {
        super(Component.literal("Frost Themes items"));
        this.parent = parent;
    }

    private int top() {
        int rows = (FrostConfig.ITEMS.size() + COLS - 1) / COLS;
        return Math.max(34, this.height / 2 - (rows * (H + GAP) + 30) / 2);
    }

    /** Short label for where an item's texture comes from. */
    static String sourceName(String key) {
        String s = FrostConfig.get().itemSource.get(key);
        if (s == null) return "Theme";
        if (FrostConfig.VANILLA.equals(s)) return "Vanilla";
        FrostThemes.Theme t = FrostThemes.byId(s);
        return t == null ? "Theme" : t.name();
    }

    @Override
    protected void init() {
        cells.clear();
        FrostConfig cfg = FrostConfig.get();
        int total = COLS * W + (COLS - 1) * GAP, x0 = this.width / 2 - total / 2, top = top();
        for (int i = 0; i < FrostConfig.ITEMS.size(); i++) {
            String key = FrostConfig.ITEMS.get(i)[0], name = FrostConfig.ITEMS.get(i)[1];
            int x = x0 + (i % COLS) * (W + GAP), y = top + (i / COLS) * (H + GAP);
            cells.add(new Object[]{x, y, key});
            addRenderableWidget(Button.builder(Component.literal("    " + name + ": " + sourceName(key)),
                    b -> this.minecraft.gui.setScreen(new ItemSourceScreen(this, key, name))).bounds(x, y, W, H).build());
        }
        int rows = (FrostConfig.ITEMS.size() + COLS - 1) / COLS;
        int y = top + rows * (H + GAP) + 6;
        int bw = (total - 3 * GAP) / 4;
        addRenderableWidget(Button.builder(Component.literal("Presets..."), b -> this.minecraft.gui.setScreen(new ItemPresetsScreen(this)))
                .bounds(x0, y, bw, H).build());
        addRenderableWidget(Button.builder(Component.literal("All: theme"), b -> {
            cfg.itemSource.clear(); cfg.save(); ThemeSwitcher.pending = true; rebuild();
        }).bounds(x0 + (bw + GAP), y, bw, H).build());
        addRenderableWidget(Button.builder(Component.literal("All: vanilla"), b -> {
            for (String[] it : FrostConfig.ITEMS) cfg.itemSource.put(it[0], FrostConfig.VANILLA);
            cfg.save(); ThemeSwitcher.pending = true; rebuild();
        }).bounds(x0 + 2 * (bw + GAP), y, bw, H).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(x0 + 3 * (bw + GAP), y, total - 3 * (bw + GAP), H).build());
    }

    void rebuild() {
        this.clearWidgets();
        this.init();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int top = top();
        g.centeredText(this.font, "Themed items", this.width / 2, top - 24, 0xFFFFFFFF);
        g.centeredText(this.font, "Click an item to pick its texture from any theme", this.width / 2, top - 12, 0xFFB8B8C8);
        FrostConfig cfg = FrostConfig.get();
        for (Object[] c : cells) {
            String key = (String) c[2];
            Identifier tex = ItemPreviews.get(cfg.sourceOf(key, cfg.theme), key);
            if (tex != null) g.blit(RenderPipelines.GUI_TEXTURED, tex, (int) c[0] + 3, (int) c[1] + 2, 0, 0, 16, 16, 16, 16, 16, 16);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
