package dev.frostthemes.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Frost Themes (Mod Menu -> Frost Themes). One panel: a sidebar with the current theme's icon, the pages and Done; on
 * the right the page's controls. Themes switch instantly; part and item changes are applied with one resource reload
 * when you press Apply or leave the screen.
 */
public final class FrostScreen extends PanelScreen {
    private enum Page {
        THEMES("Themes", Ui.ICON_COLOURS, "Pick a theme; it switches instantly"),
        PARTS("Parts", Ui.ICON_LAYERS, "Choose which parts of the game are themed"),
        ITEMS("Items", Ui.ICON_SWORD, "Pick each item's texture from any theme"),
        PRESETS("Presets", Ui.ICON_BOOK, "Save which texture every item uses"),
        LOOKS("Looks", Ui.ICON_LOOKS, "Colour, style, size, sounds and animations of this screen");
        final String label, hint;
        final String[] icon;
        Page(String label, String[] icon, String hint) { this.label = label; this.icon = icon; this.hint = hint; }
    }

    private static Page page = Page.THEMES;
    /** Items page: the item whose texture is being picked, or null for the item list. */
    private static String pickKey, pickName;

    private static final int NAV_H = 22;
    private static final String[] STYLES3 = {"regular", "subtle", "vivid"};

    private final Screen parent;
    private int px, py, pw, ph, sw, cx, cy, cw, ch;
    private boolean compact;
    private float scroll, scrollTarget, frameDt = 0.016f, pageAnim = 1f;
    private int contentH, mouseX, mouseY;
    private final List<Control> controls = new ArrayList<>();
    private Slider dragging;
    private String status, armedDelete, nameText = "";
    private int statusColor;
    private boolean nameFocused, relayoutAfterClick;

    public FrostScreen(Screen parent) {
        super(Component.literal("Frost Themes"));
        this.parent = parent;
    }

    // ================================================================ look

    /** The UI colour for an option on the Looks page; "theme" follows the active theme. */
    static int uiColour(String id) {
        if (!id.equals("theme")) return Ui.accentOf(id);
        FrostThemes.Theme t = ThemeSwitcher.current();
        int c = t == null ? 0x8EC6F0 : t.color() & 0xFFFFFF;
        float[] hsb = java.awt.Color.RGBtoHSB((c >> 16) & 255, (c >> 8) & 255, c & 255, null);
        return java.awt.Color.HSBtoRGB(hsb[0], Math.min(hsb[1], 0.7f), Math.max(hsb[2], 0.78f)) & 0xFFFFFF;
    }

    @Override protected void applyLook() {
        FrostConfig c = FrostConfig.get();
        Ui.apply(uiColour(c.uiAccent), c.uiStyle, c.uiSounds, c.uiVolume, c.uiAnimations, c.uiSoundSet);
    }

    @Override protected boolean smallUi() { return !"normal".equals(FrostConfig.get().uiSize); }
    @Override protected String backdrop() { return FrostConfig.get().uiBackdrop; }

    // ================================================================ layout

    @Override
    protected void layout() {
        pw = Math.min(vw - 16, 540);
        ph = Math.min(vh - 16, 300);
        int nav = 0;
        for (Page p : Page.values()) nav = Math.max(nav, this.font.width(p.label));
        sw = Math.max(112, Math.min(170, Math.max(nav + 40, this.font.width("Frost Themes") + 20)));
        px = (vw - pw) / 2;
        py = (vh - ph) / 2;
        compact = ph < 250;
        cx = px + sw + 12;
        cw = px + pw - 14 - cx;
        cy = py + 34;
        ch = py + ph - 10 - cy;
        build();
    }

    private void refresh() {
        float keep = scrollTarget;
        relayout();
        scrollTarget = scroll = Math.min(keep, Math.max(0, contentH - ch));
    }

    private void build() {
        controls.clear();
        FrostConfig c = FrostConfig.get();
        int y = 0;
        switch (page) {
            case THEMES -> {
                controls.add(new OffCard(y)); y += 26;
                int tw = (cw - 10) / 3;
                for (FrostThemes.Group g : FrostThemes.GROUPS) {
                    controls.add(new Note(g.name().toUpperCase(java.util.Locale.ROOT), y, g.color())); y += 15;
                    List<FrostThemes.Theme> list = FrostThemes.in(g);
                    for (int i = 0; i < list.size(); i++) controls.add(new ThemeCard(list.get(i), i * (tw + 5), y, i == list.size() - 1 ? cw - 2 * (tw + 5) : tw));
                    y += 54;
                }
            }
            case PARTS -> {
                y = header(y, "Themed parts");
                for (FrostConfig.Part p : FrostConfig.Part.values()) {
                    controls.add(new Toggle(p.label, () -> c.partOn(p) ? "Themed" : "Vanilla (plain Minecraft)", y, () -> c.partOn(p), v -> { c.setPart(p, v); ThemeSwitcher.pending = true; }));
                    y += 31;
                }
                y += 4;
                y = header(y, "Extras");
                controls.add(new Toggle("XP number in theme colour", () -> "The level number takes the theme's colour", y, () -> c.xpColor, v -> c.xpColor = v)); y += 31;
                controls.add(new Toggle("Hide container contents list", () -> "Hides \"1 x Item ... and 18 more\" under shulkers", y, () -> c.hideContainerContents, v -> c.hideContainerContents = v)); y += 31;
                controls.add(new Toggle("Keep chat above hearts", () -> "Chat moves up for extra hearts and armour", y, () -> c.liftChat, v -> c.liftChat = v)); y += 31;
            }
            case ITEMS -> {
                if (pickKey != null) {
                    int bw = this.font.width("< All items") + 20;
                    controls.add(new Action(() -> "< All items", 0, y, bw, false, () -> { pickKey = null; scroll = scrollTarget = 0; refresh(); }));
                    y += 26;
                    y = header(y, pickName + ": pick a texture");
                    List<String> sources = new ArrayList<>();
                    sources.add(null);
                    sources.add(FrostConfig.VANILLA);
                    for (FrostThemes.Theme t : FrostThemes.THEMES) sources.add(t.id());
                    int sw4 = 0;
                    for (String s : sources) sw4 = Math.max(sw4, this.font.width(sourceLabel(s)) + 12);
                    int cols = Math.max(2, Math.min(5, (cw + 5) / (Math.max(60, sw4) + 5)));
                    int w = (cw - (cols - 1) * 5) / cols;
                    for (int i = 0; i < sources.size(); i++) controls.add(new SourceCard(sources.get(i), (i % cols) * (w + 5), y + (i / cols) * 47, w));
                    y += ((sources.size() + cols - 1) / cols) * 47;
                } else {
                    y = header(y, "Styles");
                    controls.add(new Segmented("Mace", STYLES3, y, () -> c.maceStyle, v -> { c.maceStyle = v; ThemeSwitcher.pending = true; })); y += 40;
                    controls.add(new Segmented("End crystal", STYLES3, y, () -> c.crystalStyle, v -> { c.crystalStyle = v; ThemeSwitcher.pending = true; })); y += 46;
                    y = header(y, "Items");
                    int iw = 0;
                    for (String[] it : FrostConfig.ITEMS) iw = Math.max(iw, this.font.width(it[1]) + 30);
                    int cols = Math.max(1, Math.min(3, (cw + 5) / (Math.max(100, iw) + 5)));
                    int w = (cw - (cols - 1) * 5) / cols;
                    for (int i = 0; i < FrostConfig.ITEMS.size(); i++)
                        controls.add(new ItemTile(FrostConfig.ITEMS.get(i)[0], FrostConfig.ITEMS.get(i)[1], (i % cols) * (w + 5), y + (i / cols) * 31, w));
                    y += ((FrostConfig.ITEMS.size() + cols - 1) / cols) * 31 + 4;
                    int half = (cw - 5) / 2;
                    controls.add(new Action(() -> "All: theme", 0, y, half, false, () -> { c.itemSource.clear(); c.save(); ThemeSwitcher.pending = true; }));
                    controls.add(new Action(() -> "All: vanilla", half + 5, y, cw - half - 5, false, () -> {
                        for (String[] it : FrostConfig.ITEMS) c.itemSource.put(it[0], FrostConfig.VANILLA);
                        c.save(); ThemeSwitcher.pending = true;
                    }));
                    y += 24;
                }
            }
            case PRESETS -> {
                y = header(y, "Save this item setup");
                int saveW = this.font.width("Save") + 26;
                controls.add(new NameField(y, cw - saveW - 5));
                controls.add(new Action(() -> "Save", cw - saveW, y, saveW, true, this::savePreset));
                y += 24;
                if (status != null) { controls.add(new Note(status, y, statusColor)); y += 14; }
                y += 6;
                y = header(y, "Your presets");
                if (c.itemPresets.isEmpty()) { controls.add(new Note("Nothing saved yet.", y, Ui.MUTED)); y += 18; }
                for (String n : c.itemPresets.keySet()) { controls.add(new PresetRow(n, y)); y += 26; }
            }
            case LOOKS -> {
                y = header(y, "UI colour");
                List<String[]> opts = new ArrayList<>();
                opts.add(new String[]{"theme", "Match theme"});
                for (String[] a : Ui.ACCENTS) opts.add(new String[]{a[0], a[1]});
                int aw = 0;
                for (String[] o : opts) aw = Math.max(aw, this.font.width(o[1]) + 30);
                int cols = Math.max(1, Math.min(3, (cw + 5) / (aw + 5)));
                aw = (cw - (cols - 1) * 5) / cols;
                for (int i = 0; i < opts.size(); i++)
                    controls.add(new AccentCard(opts.get(i)[0], opts.get(i)[1], (i % cols) * (aw + 5), y + (i / cols) * 25, aw));
                y += ((opts.size() + cols - 1) / cols) * 25 + 6;
                y = header(y, "Style");
                controls.add(new Segmented("Panels", Ui.STYLES, y, () -> c.uiStyle, v -> c.uiStyle = v)); y += 40;
                controls.add(new Segmented("Behind the panel", Ui.BACKDROPS, y, () -> c.uiBackdrop, v -> c.uiBackdrop = v)); y += 40;
                controls.add(new Segmented("Size", Ui.SIZES, y, () -> c.uiSize, v -> { c.uiSize = v; relayoutAfterClick = true; })); y += 46;
                y = header(y, "Sound");
                controls.add(new Toggle("Sounds", () -> "Clicks, switches, slider ticks and chimes", y, () -> c.uiSounds, v -> c.uiSounds = v)); y += 31;
                {
                    int sw = 0;
                    for (String[] s : Ui.SOUND_SETS) sw = Math.max(sw, this.font.width(s[1]) + 26);
                    int scols = Math.max(1, Math.min(3, (cw + 5) / (sw + 5)));
                    sw = (cw - (scols - 1) * 5) / scols;
                    for (int i = 0; i < Ui.SOUND_SETS.length; i++)
                        controls.add(new SoundCard(Ui.SOUND_SETS[i][0], Ui.SOUND_SETS[i][1], (i % scols) * (sw + 5), y + (i / scols) * 25, sw));
                    y += ((Ui.SOUND_SETS.length + scols - 1) / scols) * 25 + 4;
                }
                controls.add(new Slider("Volume", 0f, 3f, y, () -> c.uiVolume, v -> c.uiVolume = v)); y += 40;
                y = header(y, "Animations");
                controls.add(new Toggle("Animations", () -> "Smooth scrolling, sliding pages and switches", y, () -> c.uiAnimations, v -> c.uiAnimations = v)); y += 31;
            }
        }
        contentH = y;
    }

    private int header(int y, String text) {
        controls.add(new Note(text.toUpperCase(java.util.Locale.ROOT), y, Ui.ACCENT));
        return y + 15;
    }

    private void setStatus(String s, int color) { status = s; statusColor = color; refresh(); }

    private void savePreset() {
        String name = nameText.trim();
        if (name.isEmpty()) { setStatus("Type a name first", Ui.DANGER); return; }
        FrostConfig c = FrostConfig.get();
        boolean replaced = c.itemPresets.containsKey(name);
        c.itemPresets.put(name, new TreeMap<>(c.itemSource));
        c.save();
        nameText = "";
        nameFocused = false;
        Ui.chime();
        setStatus((replaced ? "Updated \"" : "Saved \"") + name + "\"", Ui.GOOD);
    }

    private static String sourceLabel(String src) {
        if (src == null) return "Theme";
        if (FrostConfig.VANILLA.equals(src)) return "Vanilla";
        FrostThemes.Theme t = FrostThemes.byId(src);
        return t == null ? src : t.name();
    }

    private int maxScroll() { return Math.max(0, contentH - ch); }

    // ================================================================ drawing

    @Override
    protected void draw(GuiGraphicsExtractor g, int mx, int my, float dt) {
        mouseX = mx; mouseY = my;
        frameDt = dt;
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll()));
        scroll = Ui.approach(scroll, scrollTarget, dt, 14f);
        if (Math.abs(scrollTarget - scroll) < 0.3f) scroll = scrollTarget;
        pageAnim = Ui.approach(pageAnim, 1f, dt, 9f);

        Ui.panel(g, px, py, pw, ph);
        Ui.round(g, px, py, sw, ph, Ui.SIDEBAR);
        g.fill(px + sw, py + 8, px + sw + 1, py + ph - 8, Ui.LINE);
        drawSidebar(g, mx, my);

        g.text(this.font, page.label, cx, py + 10, Ui.TEXT, false);
        g.text(this.font, Ui.fit(this.font, page.hint, cw), cx, py + 21, Ui.MUTED, false);

        g.enableScissor(cx - 2, cy, cx + cw + 2, cy + ch);
        for (Control c : controls) {
            int sy = c.sy();
            if (sy + c.h < cy || sy > cy + ch) continue;
            c.draw(g, c.hoverable && inContent(mx, my) && c.hit(mx, my));
        }
        g.disableScissor();
        if (scroll > 0.5f) g.fillGradient(cx - 2, cy, cx + cw + 2, cy + 8, 0x70000000 | Ui.FADE, Ui.FADE);
        if (scroll < maxScroll() - 0.5f) g.fillGradient(cx - 2, cy + ch - 8, cx + cw + 2, cy + ch, Ui.FADE, 0x70000000 | Ui.FADE);
        if (maxScroll() > 0) {
            int barH = Math.max(16, ch * ch / contentH), barY = cy + (int) ((ch - barH) * (scroll / maxScroll()));
            Ui.round(g, px + pw - 7, cy, 3, ch, 0x30FFFFFF);
            Ui.round(g, px + pw - 7, barY, 3, barH, Ui.ACCENT_DIM);
        }
    }

    private boolean inContent(double mx, double my) { return Ui.in(mx, my, cx - 2, cy, cw + 4, ch); }

    private int navTop() { return compact ? py + 26 : py + 96; }

    private void drawSidebar(GuiGraphicsExtractor g, int mx, int my) {
        int x = px + 8, w = sw - 16;
        FrostThemes.Theme cur = ThemeSwitcher.current();
        int titleY;
        if (!compact) {
            Ui.glass(g, x, py + 8, w, 56, Ui.FIELD, Ui.LINE);
            if (cur != null) g.blit(RenderPipelines.GUI_TEXTURED, cur.icon(), px + sw / 2 - 24, py + 12, 0, 0, 48, 48, 128, 128, 128, 128);
            else {
                String off = "Off";
                g.text(this.font, off, px + sw / 2 - this.font.width(off) / 2, py + 32, Ui.MUTED, false);
            }
            titleY = py + 70;
        } else titleY = py + 6;
        g.text(this.font, "Frost Themes", px + sw / 2 - this.font.width("Frost Themes") / 2, titleY, Ui.TEXT, false);
        String sub = Ui.fit(this.font, cur == null ? "No theme" : cur.name(), w);
        g.text(this.font, sub, px + sw / 2 - this.font.width(sub) / 2, titleY + 10, cur == null ? Ui.MUTED : (0xFF000000 | cur.color()), false);

        int y = navTop();
        for (Page p : Page.values()) {
            boolean sel = p == page, hover = Ui.in(mx, my, x, y, w, NAV_H);
            if (sel) { Ui.round(g, x, y, w, NAV_H, Ui.ACCENT_DIM); g.fill(x, y + 5, x + 2, y + NAV_H - 5, Ui.ACCENT); }
            else if (hover) Ui.round(g, x, y, w, NAV_H, Ui.CARD);
            Ui.icon(g, p.icon, x + 6, y + 5, sel || hover ? Ui.TEXT : Ui.MUTED, Ui.ACCENT);
            g.text(this.font, Ui.fit(this.font, p.label, w - 30), x + 24, y + 7, sel || hover ? Ui.TEXT : Ui.MUTED, false);
            y += NAV_H + 2;
        }

        if (ThemeSwitcher.pending) Ui.button(g, this.font, "Apply changes", x, py + ph - 48, w, 18, Ui.in(mx, my, x, py + ph - 48, w, 18), false);
        Ui.button(g, this.font, "Done", x, py + ph - 26, w, 18, Ui.in(mx, my, x, py + ph - 26, w, 18), true);
    }

    // ================================================================ input

    @Override
    protected void press(double mx, double my) {
        nameFocused = false;
        int x = px + 8, w = sw - 16, y = navTop();
        for (Page p : Page.values()) {
            if (Ui.in(mx, my, x, y, w, NAV_H)) {
                if (page != p || pickKey != null) {
                    page = p; pickKey = null; scroll = scrollTarget = 0; status = null; armedDelete = null;
                    pageAnim = 0f;
                    Ui.page();
                    relayout();
                }
                return;
            }
            y += NAV_H + 2;
        }
        if (ThemeSwitcher.pending && Ui.in(mx, my, x, py + ph - 48, w, 18)) { Ui.chime(); ThemeSwitcher.reload(false); return; }
        if (Ui.in(mx, my, x, py + ph - 26, w, 18)) { Ui.click(); onClose(); return; }
        if (inContent(mx, my)) {
            for (Control c : controls) {
                if (c.hoverable && c.hit(mx, my)) {
                    c.click(mx, my);
                    if (c instanceof Slider sl) dragging = sl;
                    if (relayoutAfterClick) { relayoutAfterClick = false; refresh(); }
                    return;
                }
            }
        }
    }

    @Override protected void drag(double mx, double my) { if (dragging != null) dragging.click(mx, my); }

    @Override protected void release() { if (dragging != null) { dragging = null; FrostConfig.get().save(); } }

    @Override
    protected boolean scrolled(double mx, double my, double amount) {
        if (!inContent(mx, my)) return false;
        scrollTarget = (float) Math.max(0, Math.min(maxScroll(), scrollTarget - amount * 24));
        return true;
    }

    @Override
    protected boolean key(KeyEvent e) {
        if (!nameFocused) return false;
        int k = e.key();
        if (k == 257 || k == 335) { savePreset(); return true; }
        if (k == 259) { if (!nameText.isEmpty()) nameText = nameText.substring(0, nameText.length() - 1); return true; }
        return false;
    }

    @Override
    protected boolean typed(CharacterEvent e) {
        if (!nameFocused || !e.isAllowedChatCharacter()) return false;
        if (nameText.length() < 32) nameText += e.codepointAsString();
        return true;
    }

    @Override
    public void onClose() {
        FrostConfig.get().save();
        if (ThemeSwitcher.pending) ThemeSwitcher.reload(false);
        this.minecraft.gui.setScreen(parent);
    }

    // ================================================================ controls

    private abstract class Control {
        final int x, y, w, h;
        boolean hoverable = true;
        Control(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; }
        int sx() { return cx + x + Math.round((1 - Ui.ease(pageAnim)) * 18); }
        int sy() { return cy + y - Math.round(scroll); }
        boolean hit(double mx, double my) { return Ui.in(mx, my, sx(), sy(), w, h); }
        abstract void draw(GuiGraphicsExtractor g, boolean hover);
        void click(double mx, double my) {}
    }

    private final class Note extends Control {
        final String text; final int color;
        Note(String text, int y, int color) { super(0, y, cw, 12); this.text = text; this.color = color; hoverable = false; }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) { g.text(font, Ui.fit(font, text, w), sx(), sy() + 2, 0xFF000000 | color, false); }
    }

    private final class Toggle extends Control {
        final String label; final Supplier<String> sub; final Supplier<Boolean> get; final Consumer<Boolean> set;
        float knob = -1;
        Toggle(String label, Supplier<String> sub, int y, Supplier<Boolean> get, Consumer<Boolean> set) {
            super(0, y, cw, 27); this.label = label; this.sub = sub; this.get = get; this.set = set;
        }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            Ui.glass(g, sx(), sy(), w, h, hover ? Ui.CARD_HOVER : Ui.CARD, Ui.LINE);
            g.text(font, Ui.fit(font, label, w - 44), sx() + 8, sy() + 5, Ui.TEXT, false);
            g.text(font, Ui.fit(font, sub.get(), w - 44), sx() + 8, sy() + 15, Ui.MUTED, false);
            if (knob < 0) knob = get.get() ? 1 : 0;
            knob = Ui.approach(knob, get.get() ? 1 : 0, frameDt, 18f);
            Ui.toggle(g, sx() + w - 30, sy() + 8, knob);
        }
        @Override void click(double mx, double my) {
            set.accept(!get.get());
            FrostConfig.get().save();
            Ui.toggleSound(get.get());
        }
    }

    private final class Slider extends Control {
        final String label; final float min, max; final Supplier<Float> get; final Consumer<Float> set;
        Slider(String label, float min, float max, int y, Supplier<Float> get, Consumer<Float> set) {
            super(0, y, cw, 31); this.label = label; this.min = min; this.max = max; this.get = get; this.set = set;
        }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            Ui.glass(g, sx(), sy(), w, h, hover || dragging == this ? Ui.CARD_HOVER : Ui.CARD, Ui.LINE);
            String val = Math.round(get.get() * 100) + "%";
            g.text(font, label, sx() + 8, sy() + 5, Ui.TEXT, false);
            g.text(font, val, sx() + w - 8 - font.width(val), sy() + 5, Ui.ACCENT, false);
            float f = Math.max(0, Math.min(1, (get.get() - min) / (max - min)));
            int tx = sx() + 8, tw = w - 16, ty = sy() + 20, fill = Math.round(tw * f);
            Ui.round(g, tx, ty, tw, 4, Ui.OFF);
            if (fill > 0) Ui.round(g, tx, ty, Math.max(4, fill), 4, Ui.ACCENT);
            Ui.round(g, tx + fill - 3, ty - 3, 7, 10, 0xFFF0F2F6);
        }
        @Override void click(double mx, double my) {
            float f = (float) Math.max(0, Math.min(1, (mx - (sx() + 8)) / (w - 16)));
            float v = Math.round((min + f * (max - min)) * 20f) / 20f;
            if (v != get.get()) { set.accept(v); Ui.tick(); }
        }
    }

    private final class Segmented extends Control {
        final String label; final String[] values; final Supplier<String> get; final Consumer<String> set;
        Segmented(String label, String[] values, int y, Supplier<String> get, Consumer<String> set) {
            super(0, y, cw, 35); this.label = label; this.values = values; this.get = get; this.set = set;
        }
        int segW() { return (w - 16 - (values.length - 1) * 3) / values.length; }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            Ui.glass(g, sx(), sy(), w, h, Ui.CARD, Ui.LINE);
            g.text(font, label, sx() + 8, sy() + 5, Ui.TEXT, false);
            int segW = segW();
            for (int i = 0; i < values.length; i++) {
                int x = sx() + 8 + i * (segW + 3), y = sy() + 16;
                boolean sel = values[i].equalsIgnoreCase(get.get());
                boolean hov = Ui.in(mouseX, mouseY, x, y, segW, 14);
                Ui.round(g, x, y, segW, 14, sel ? Ui.ACCENT : (hov ? Ui.CARD_HOVER : Ui.FIELD));
                String t = Ui.fit(font, nice(values[i]), segW - 6);
                g.text(font, t, x + segW / 2 - font.width(t) / 2, y + 3, sel ? Ui.ON_ACCENT : Ui.TEXT, false);
            }
        }
        @Override void click(double mx, double my) {
            int segW = segW();
            for (int i = 0; i < values.length; i++) {
                int x = sx() + 8 + i * (segW + 3);
                if (Ui.in(mx, my, x, sy() + 16, segW, 14) && !values[i].equalsIgnoreCase(get.get())) {
                    set.accept(values[i]);
                    FrostConfig.get().save();
                    Ui.click();
                }
            }
        }
    }

    /** "Off": plain Minecraft. */
    private final class OffCard extends Control {
        OffCard(int y) { super(0, y, cw, 21); }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            boolean sel = ThemeSwitcher.current() == null;
            Ui.glass(g, sx(), sy(), w, h, sel ? Ui.SELECTED : (hover ? Ui.CARD_HOVER : Ui.CARD), sel ? Ui.ACCENT : Ui.LINE);
            g.text(font, "Off (plain Minecraft)", sx() + 9, sy() + 7, sel ? Ui.TEXT : 0xFFE0E4EA, false);
        }
        @Override void click(double mx, double my) {
            if (ThemeSwitcher.current() == null) return;
            Ui.chime();
            ThemeSwitcher.apply(null);
        }
    }

    /** One theme: its icon, name and a line about it. The active one is outlined in its own colour. */
    private final class ThemeCard extends Control {
        final FrostThemes.Theme t;
        ThemeCard(FrostThemes.Theme t, int x, int y, int w) { super(x, y, w, 48); this.t = t; }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            boolean on = t.equals(ThemeSwitcher.current());
            int col = 0xFF000000 | t.color();
            Ui.glass(g, sx(), sy(), w, h, on ? Ui.SELECTED : (hover ? Ui.CARD_HOVER : Ui.CARD), on ? col : (hover ? Ui.ACCENT_DIM : Ui.LINE));
            g.blit(RenderPipelines.GUI_TEXTURED, t.icon(), sx() + 6, sy() + 8, 0, 0, 32, 32, 128, 128, 128, 128);
            int tx = sx() + 44, tw = w - 50;
            g.text(font, Ui.fit(font, t.name(), tw), tx, sy() + 6, Ui.TEXT, false);
            smallText(g, t.tagline(), tx, sy() + 17, tw, 2, Ui.MUTED);     // smaller text, wraps onto two lines
            if (on) g.text(font, "ON", tx, sy() + 36, col, false);
            else g.fill(tx, sy() + 39, tx + Math.min(tw, 20), sy() + 41, col);
        }
        @Override void click(double mx, double my) {
            if (t.equals(ThemeSwitcher.current())) return;
            Ui.chime();
            ThemeSwitcher.apply(t);
        }
    }

    /** An item with the texture it uses now and where it comes from; opens the texture picker. */
    private final class ItemTile extends Control {
        final String key, name;
        ItemTile(String key, String name, int x, int y, int w) { super(x, y, w, 26); this.key = key; this.name = name; }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            FrostConfig c = FrostConfig.get();
            Ui.glass(g, sx(), sy(), w, h, hover ? Ui.CARD_HOVER : Ui.CARD, hover ? Ui.ACCENT_DIM : Ui.LINE);
            Identifier tex = ItemPreviews.get(c.sourceOf(key, c.theme), key);
            if (tex != null) g.blit(RenderPipelines.GUI_TEXTURED, tex, sx() + 5, sy() + 5, 0, 0, 16, 16, 16, 16, 16, 16);
            g.text(font, Ui.fit(font, name, w - 28), sx() + 25, sy() + 4, Ui.TEXT, false);
            g.text(font, Ui.fit(font, sourceLabel(c.itemSource.get(key)), w - 28), sx() + 25, sy() + 15, Ui.MUTED, false);
        }
        @Override void click(double mx, double my) {
            Ui.page();
            pickKey = key; pickName = name;
            scroll = scrollTarget = 0;
            pageAnim = 0f;
            refresh();
        }
    }

    /** A texture choice for the picked item, previewed exactly as that source has it. */
    private final class SourceCard extends Control {
        final String src;
        SourceCard(String src, int x, int y, int w) { super(x, y, w, 42); this.src = src; }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            FrostConfig c = FrostConfig.get();
            String chosen = c.itemSource.get(pickKey);
            boolean on = src == null ? chosen == null : src.equals(chosen);
            FrostThemes.Theme t = src == null ? null : FrostThemes.byId(src);
            int col = t != null ? 0xFF000000 | t.color() : Ui.ACCENT;
            Ui.glass(g, sx(), sy(), w, h, on ? Ui.SELECTED : (hover ? Ui.CARD_HOVER : Ui.CARD), on ? col : (hover ? Ui.ACCENT_DIM : Ui.LINE));
            String shown = src == null ? (FrostThemes.byId(c.theme) != null ? c.theme : FrostConfig.VANILLA) : src;
            Identifier tex = ItemPreviews.get(shown, pickKey);
            if (tex != null) g.blit(RenderPipelines.GUI_TEXTURED, tex, sx() + w / 2 - 10, sy() + 4, 0, 0, 20, 20, 16, 16, 16, 16);
            String label = Ui.fit(font, sourceLabel(src), w - 6);
            g.text(font, label, sx() + w / 2 - font.width(label) / 2, sy() + 29, on ? Ui.TEXT : 0xFFE0E4EA, false);
        }
        @Override void click(double mx, double my) {
            FrostConfig c = FrostConfig.get();
            if (src == null) c.itemSource.remove(pickKey); else c.itemSource.put(pickKey, src);
            c.save();
            ThemeSwitcher.pending = true;
            Ui.click();
        }
    }

    private final class Action extends Control {
        final Supplier<String> label; final boolean primary; final Runnable run;
        Action(Supplier<String> label, int x, int y, int w, boolean primary, Runnable run) {
            super(x, y, w, 19); this.label = label; this.primary = primary; this.run = run;
        }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) { Ui.button(g, font, label.get(), sx(), sy(), w, h, hover, primary); }
        @Override void click(double mx, double my) { Ui.click(); run.run(); }
    }

    private final class NameField extends Control {
        NameField(int y, int w) { super(0, y, w, 19); }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            Ui.round(g, sx(), sy(), w, h, nameFocused ? Ui.ACCENT : (hover ? Ui.ACCENT_DIM : Ui.LINE));
            Ui.round(g, sx() + 1, sy() + 1, w - 2, h - 2, Ui.FIELD);
            boolean empty = nameText.isEmpty();
            String shown = empty ? "Name this item setup" : nameText;
            while (!empty && shown.length() > 1 && font.width(shown) > w - 14) shown = shown.substring(1);
            g.text(font, Ui.fit(font, shown, w - 10), sx() + 6, sy() + 6, empty ? Ui.MUTED : Ui.TEXT, false);
            if (nameFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
                int cxp = sx() + 6 + (empty ? 0 : font.width(shown)) + 1;
                g.fill(cxp, sy() + 4, cxp + 1, sy() + h - 4, Ui.ACCENT);
            }
        }
        @Override void click(double mx, double my) { nameFocused = true; }
    }

    private final class PresetRow extends Control {
        final String name;
        PresetRow(String name, int y) { super(0, y, cw, 22); this.name = name; }
        int loadW() { return font.width("Load") + 16; }
        int delW() { return font.width(name.equals(armedDelete) ? "Sure?" : "Delete") + 16; }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            Ui.glass(g, sx(), sy(), w, h, hover ? Ui.CARD_HOVER : Ui.CARD, Ui.LINE);
            int dx = sx() + w - 3 - delW(), lx = dx - 4 - loadW();
            int count = FrostConfig.get().itemPresets.getOrDefault(name, new TreeMap<>()).size();
            g.text(font, Ui.fit(font, name + "  (" + count + " custom)", lx - sx() - 14), sx() + 8, sy() + 7, Ui.TEXT, false);
            Ui.button(g, font, "Load", lx, sy() + 3, loadW(), 16, Ui.in(mouseX, mouseY, lx, sy() + 3, loadW(), 16), true);
            boolean armed = name.equals(armedDelete);
            boolean dh = Ui.in(mouseX, mouseY, dx, sy() + 3, delW(), 16);
            Ui.round(g, dx, sy() + 3, delW(), 16, armed ? Ui.DANGER : (dh ? Ui.ACCENT_DIM : Ui.LINE));
            Ui.round(g, dx + 1, sy() + 4, delW() - 2, 14, armed ? 0xC05A2A30 : Ui.FIELD);
            String t = armed ? "Sure?" : "Delete";
            g.text(font, t, dx + delW() / 2 - font.width(t) / 2, sy() + 7, armed ? Ui.DANGER : Ui.MUTED, false);
        }
        @Override void click(double mx, double my) {
            int dx = sx() + w - 3 - delW(), lx = dx - 4 - loadW();
            FrostConfig c = FrostConfig.get();
            if (Ui.in(mx, my, lx, sy() + 3, loadW(), 16)) {
                c.itemSource = new TreeMap<>(c.itemPresets.get(name));
                c.save();
                ThemeSwitcher.pending = true;
                armedDelete = null;
                Ui.chime();
                setStatus("Loaded \"" + name + "\" (press Apply changes)", Ui.GOOD);
            } else if (Ui.in(mx, my, dx, sy() + 3, delW(), 16)) {
                Ui.click();
                if (!name.equals(armedDelete)) { armedDelete = name; return; }
                c.itemPresets.remove(name);
                c.save();
                armedDelete = null;
                setStatus("Deleted \"" + name + "\"", 0xFFFFD29C);
            }
        }
    }

    private final class AccentCard extends Control {
        final String id, name;
        AccentCard(String id, String name, int x, int y, int w) { super(x, y, w, 20); this.id = id; this.name = name; }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            boolean sel = id.equals(FrostConfig.get().uiAccent);
            Ui.glass(g, sx(), sy(), w, h, sel ? Ui.SELECTED : (hover ? Ui.CARD_HOVER : Ui.CARD), sel ? Ui.ACCENT : (hover ? Ui.ACCENT_DIM : Ui.LINE));
            int col = uiColour(id);
            Ui.round(g, sx() + 5, sy() + 5, 10, 10, 0xFF000000);
            Ui.round(g, sx() + 6, sy() + 6, 8, 8, 0xFF000000 | col);
            g.text(font, Ui.fit(font, name, w - 26), sx() + 20, sy() + 6, sel ? Ui.TEXT : 0xFFE0E4EA, false);
        }
        @Override void click(double mx, double my) {
            FrostConfig c = FrostConfig.get();
            if (id.equals(c.uiAccent)) return;
            c.uiAccent = id;
            c.save();
            applyLook();
            Ui.click();
        }
    }

    /** A sound set on the Looks page; picking one plays its chime so you hear it. */
    private final class SoundCard extends Control {
        final String id, name;
        SoundCard(String id, String name, int x, int y, int w) { super(x, y, w, 20); this.id = id; this.name = name; }
        @Override void draw(GuiGraphicsExtractor g, boolean hover) {
            boolean sel = id.equals(FrostConfig.get().uiSoundSet);
            Ui.glass(g, sx(), sy(), w, h, sel ? Ui.SELECTED : (hover ? Ui.CARD_HOVER : Ui.CARD), sel ? Ui.ACCENT : (hover ? Ui.ACCENT_DIM : Ui.LINE));
            int nx = sx() + 6, ny = sy() + 5, nc = sel ? Ui.ACCENT : Ui.MUTED;   // a little note glyph
            g.fill(nx + 5, ny, nx + 6, ny + 8, nc);
            g.fill(nx + 6, ny, nx + 9, ny + 2, nc);
            g.fill(nx + 2, ny + 6, nx + 6, ny + 10, nc);
            g.text(font, Ui.fit(font, name, w - 24), sx() + 18, sy() + 6, sel ? Ui.TEXT : 0xFFE0E4EA, false);
        }
        @Override void click(double mx, double my) {
            FrostConfig c = FrostConfig.get();
            c.uiSoundSet = id;
            c.save();
            applyLook();
            Ui.chime();                                     // preview
        }
    }

    private static String nice(String id) {
        if (id == null || id.isEmpty()) return "";
        return Character.toUpperCase(id.charAt(0)) + id.substring(1).toLowerCase();
    }
}
