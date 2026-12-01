package dev.frostthemes.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Save the current item setup under a name, load it back, or delete it. Stored in config/frost-themes.json. */
public final class ItemPresetsScreen extends Screen {
    private static final int PER_PAGE = 6;
    private final ItemsScreen parent;
    private EditBox nameBox;
    private String keptName = "", status = "", armedDelete;
    private int page, statusColor = 0xFFB9F2C4;

    public ItemPresetsScreen(ItemsScreen parent) {
        super(Component.literal("Item presets"));
        this.parent = parent;
    }

    private int top() { return Math.max(40, this.height / 2 - 100); }

    @Override
    protected void init() {
        FrostConfig cfg = FrostConfig.get();
        List<String> names = new ArrayList<>(cfg.itemPresets.keySet());
        int pages = Math.max(1, (names.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        int w = 300, x = this.width / 2 - w / 2, y = top();

        nameBox = new EditBox(this.font, x, y, w - 84, 20, Component.literal("Preset name"));
        nameBox.setMaxLength(32);
        nameBox.setHint(Component.literal("Name this item setup..."));
        nameBox.setValue(keptName);
        nameBox.setResponder(s -> keptName = s);
        addRenderableWidget(nameBox);
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save()).bounds(x + w - 80, y, 80, 20).build());
        y += 32;

        for (int i = page * PER_PAGE; i < Math.min(names.size(), page * PER_PAGE + PER_PAGE); i++) {
            String n = names.get(i);
            int count = cfg.itemPresets.get(n).size();
            addRenderableWidget(Button.builder(Component.literal(n + "  (" + count + " custom)"), b -> load(n)).bounds(x, y, w - 84, 20).build());
            addRenderableWidget(Button.builder(Component.literal(n.equals(armedDelete) ? "Sure?" : "Delete"), b -> delete(n))
                    .bounds(x + w - 80, y, 80, 20).build());
            y += 24;
        }
        if (pages > 1) {
            int py = top() + 32 + PER_PAGE * 24 + 4;
            Button prev = addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; rebuild(); }).bounds(x, py, 20, 20).build());
            Button next = addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; rebuild(); }).bounds(x + w - 20, py, 20, 20).build());
            prev.active = page > 0;
            next.active = page < pages - 1;
        }
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).bounds(this.width / 2 - 100, this.height - 30, 200, 20).build());
    }

    private void save() {
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) { status = "Type a name first"; statusColor = 0xFFFF9C9C; return; }
        FrostConfig cfg = FrostConfig.get();
        boolean replaced = cfg.itemPresets.containsKey(name);
        cfg.itemPresets.put(name, new TreeMap<>(cfg.itemSource));
        cfg.save();
        keptName = "";
        status = (replaced ? "Updated \"" : "Saved \"") + name + "\"";
        statusColor = 0xFFB9F2C4;
        rebuild();
    }

    private void load(String name) {
        FrostConfig cfg = FrostConfig.get();
        cfg.itemSource = new TreeMap<>(cfg.itemPresets.get(name));
        cfg.save();
        ThemeSwitcher.pending = true;
        armedDelete = null;
        status = "Loaded \"" + name + "\"";
        statusColor = 0xFFB9F2C4;
        rebuild();
    }

    private void delete(String name) {
        if (!name.equals(armedDelete)) { armedDelete = name; rebuild(); return; }
        FrostConfig cfg = FrostConfig.get();
        cfg.itemPresets.remove(name);
        cfg.save();
        armedDelete = null;
        status = "Deleted \"" + name + "\"";
        statusColor = 0xFFFFD29C;
        rebuild();
    }

    private void rebuild() { this.clearWidgets(); this.init(); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        g.centeredText(this.font, "Item presets", this.width / 2, top() - 26, 0xFFFFFFFF);
        g.centeredText(this.font, "Saves which texture every item uses", this.width / 2, top() - 14, 0xFFB8B8C8);
        if (FrostConfig.get().itemPresets.isEmpty()) g.centeredText(this.font, "No presets yet", this.width / 2, top() + 38, 0xFF8A8A99);
        if (!status.isEmpty()) g.centeredText(this.font, status, this.width / 2, this.height - 44, statusColor);
    }

    @Override
    public void onClose() {
        parent.rebuild();
        this.minecraft.gui.setScreen(parent);
    }
}
