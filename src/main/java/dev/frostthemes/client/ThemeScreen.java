package dev.frostthemes.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Theme picker. Left: one tab per rainbow colour. Right: that colour's three themes as cards (pack icon + name).
 * Click a card to switch instantly; "Off" goes back to plain Minecraft.
 */
public final class ThemeScreen extends Screen {
    private static final int TAB_W = 96, TAB_H = 20, TAB_GAP = 3;
    private static final int CARD_W = 84, CARD_H = 70, GAP = 6;

    private final Screen parent;
    private FrostThemes.Group group;
    private final List<Object[]> cards = new ArrayList<>();   // {x, y, Theme}
    private final List<Object[]> tabs = new ArrayList<>();    // {x, y, Group}
    private int top, cardsX;

    public ThemeScreen(Screen parent) {
        super(Component.literal("Frost Themes"));
        this.parent = parent;
        FrostThemes.Theme current = ThemeSwitcher.current();
        this.group = current != null ? current.group() : FrostThemes.GROUPS.get(0);
    }

    @Override
    protected void init() {
        cards.clear();
        tabs.clear();
        int total = TAB_W + 12 + 3 * CARD_W + 2 * GAP;
        int x0 = this.width / 2 - total / 2;
        int tabsH = FrostThemes.GROUPS.size() * (TAB_H + TAB_GAP);
        top = Math.max(38, this.height / 2 - tabsH / 2 - 8);
        cardsX = x0 + TAB_W + 12;

        // Colour tabs
        for (int i = 0; i < FrostThemes.GROUPS.size(); i++) {
            FrostThemes.Group g = FrostThemes.GROUPS.get(i);
            int y = top + i * (TAB_H + TAB_GAP);
            tabs.add(new Object[]{x0, y, g});
            addRenderableWidget(Button.builder(Component.literal("   " + g.name()), b -> {
                group = g;
                this.clearWidgets();
                this.init();
            }).bounds(x0, y, TAB_W, TAB_H).build());
        }

        // The selected colour's themes
        List<FrostThemes.Theme> list = FrostThemes.in(group);
        for (int k = 0; k < list.size(); k++) {
            FrostThemes.Theme t = list.get(k);
            int x = cardsX + k * (CARD_W + GAP);
            cards.add(new Object[]{x, top, t});
            addRenderableWidget(Button.builder(Component.empty(), b -> ThemeSwitcher.apply(t)).bounds(x, top, CARD_W, CARD_H).build());
        }

        int cardsW = 3 * CARD_W + 2 * GAP;
        int half = (cardsW - GAP) / 2;
        addRenderableWidget(Button.builder(Component.literal("Off (plain Minecraft)"), b -> ThemeSwitcher.apply(null))
                .bounds(cardsX, top + CARD_H + 10, half, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Settings..."), b -> this.minecraft.gui.setScreen(new SettingsScreen(this)))
                .bounds(cardsX + half + GAP, top + CARD_H + 10, cardsW - half - GAP, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cardsX, top + tabsH - 20 - TAB_GAP, cardsW, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        FrostThemes.Theme current = ThemeSwitcher.current();

        g.centeredText(this.font, "Frost Themes", this.width / 2, top - 26, 0xFFFFFFFF);
        String sub = current == null ? "No theme on. Pick one; it switches instantly." : "Current: " + current.name();
        g.centeredText(this.font, sub, this.width / 2, top - 14, 0xFFB8B8C8);

        // Tabs: colour swatch, plus a marker on the selected colour and on the colour of the active theme
        for (Object[] tab : tabs) {
            int x = (int) tab[0], y = (int) tab[1];
            FrostThemes.Group gr = (FrostThemes.Group) tab[2];
            g.fill(x + 5, y + 5, x + 15, y + 15, gr.color());
            g.outline(x + 4, y + 4, 12, 12, 0xFF000000);
            if (gr.equals(group)) selected(g, x, y, TAB_W, TAB_H, gr.color());
            if (current != null && current.group().equals(gr)) g.fill(x + TAB_W - 8, y + 8, x + TAB_W - 4, y + 12, 0xFFFFFFFF);
        }

        for (Object[] c : cards) {
            int x = (int) c[0], y = (int) c[1];
            FrostThemes.Theme t = (FrostThemes.Theme) c[2];
            g.blit(RenderPipelines.GUI_TEXTURED, t.icon(), x + CARD_W / 2 - 16, y + 5, 0, 0, 32, 32, 128, 128, 128, 128);
            g.centeredText(this.font, t.name(), x + CARD_W / 2, y + 41, 0xFFFFFFFF);
            g.fill(x + 10, y + 53, x + CARD_W - 10, y + 55, t.color());
            if (t.equals(current)) {
                selected(g, x, y, CARD_W, CARD_H, t.color());
                g.centeredText(this.font, "On", x + CARD_W / 2, y + 58, t.color());
            }
        }
    }

    /** 2px outline in the given colour. */
    private static void selected(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.outline(x - 2, y - 2, w + 4, h + 4, color);
        g.outline(x - 1, y - 1, w + 2, h + 2, color);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
