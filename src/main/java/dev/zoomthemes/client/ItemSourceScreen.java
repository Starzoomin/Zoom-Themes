package dev.zoomthemes.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Pick one item's texture: follow the theme, vanilla, or any of the 21 themes, each shown as it really looks. */
public final class ItemSourceScreen extends Screen {
    private static final int CW = 54, CH = 46, GAP = 4, COLS = 6;
    private final ItemsScreen parent;
    private final String key, name;
    private final List<Object[]> cards = new ArrayList<>();   // {x, y, source}  (source null = follow theme)

    public ItemSourceScreen(ItemsScreen parent, String key, String name) {
        super(Component.literal(name));
        this.parent = parent;
        this.key = key;
        this.name = name;
    }

    private int top() {
        int n = ZoomThemes.THEMES.size() + 2, rows = (n + COLS - 1) / COLS;
        return Math.max(34, this.height / 2 - (rows * (CH + GAP) + 30) / 2);
    }

    @Override
    protected void init() {
        cards.clear();
        List<String> sources = new ArrayList<>();
        sources.add(null);
        sources.add(ZoomConfig.VANILLA);
        for (ZoomThemes.Theme t : ZoomThemes.THEMES) sources.add(t.id());
        int total = COLS * CW + (COLS - 1) * GAP, x0 = this.width / 2 - total / 2, top = top();
        for (int i = 0; i < sources.size(); i++) {
            String src = sources.get(i);
            int x = x0 + (i % COLS) * (CW + GAP), y = top + (i / COLS) * (CH + GAP);
            cards.add(new Object[]{x, y, src});
            addRenderableWidget(Button.builder(Component.empty(), b -> {
                ZoomConfig cfg = ZoomConfig.get();
                if (src == null) cfg.itemSource.remove(key); else cfg.itemSource.put(key, src);
                cfg.save();
                ThemeSwitcher.pending = true;
                onClose();
            }).bounds(x, y, CW, CH).build());
        }
        int rows = (sources.size() + COLS - 1) / COLS;
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                .bounds(this.width / 2 - 60, top + rows * (CH + GAP) + 6, 120, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int top = top();
        g.centeredText(this.font, name + ": pick a texture", this.width / 2, top - 24, 0xFFFFFFFF);
        g.centeredText(this.font, "Shown exactly as each theme has it", this.width / 2, top - 12, 0xFFB8B8C8);
        ZoomConfig cfg = ZoomConfig.get();
        String chosen = cfg.itemSource.get(key);
        for (Object[] c : cards) {
            int x = (int) c[0], y = (int) c[1];
            String src = (String) c[2];
            String shown = src == null ? (ZoomThemes.byId(cfg.theme) != null ? cfg.theme : ZoomConfig.VANILLA) : src;
            Identifier tex = ItemPreviews.get(shown, key);
            if (tex != null) g.blit(RenderPipelines.GUI_TEXTURED, tex, x + CW / 2 - 12, y + 4, 0, 0, 24, 24, 16, 16, 16, 16);
            String label = src == null ? "Theme" : ZoomConfig.VANILLA.equals(src) ? "Vanilla" : ZoomThemes.byId(src).name();
            if (this.font.width(label) > CW - 4) label = this.font.plainSubstrByWidth(label, CW - 8) + ".";
            g.centeredText(this.font, label, x + CW / 2, y + 33, 0xFFFFFFFF);
            boolean on = src == null ? chosen == null : src.equals(chosen);
            if (on) {
                int col = src != null && ZoomThemes.byId(src) != null ? ZoomThemes.byId(src).color() : 0xFFFFFFFF;
                g.outline(x - 2, y - 2, CW + 4, CH + 4, col);
                g.outline(x - 1, y - 1, CW + 2, CH + 2, col);
            }
        }
    }

    @Override
    public void onClose() {
        parent.rebuild();
        this.minecraft.gui.setScreen(parent);
    }
}
