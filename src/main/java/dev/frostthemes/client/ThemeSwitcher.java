package dev.frostthemes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Switching themes and toggles: update the config, then reload resources so the live pack serves the new set. */
public final class ThemeSwitcher {
    private ThemeSwitcher() {}

    /** Texture settings changed since the last reload (applied when you leave the settings screens). */
    public static boolean pending;

    /** The active theme, or null when off. */
    public static FrostThemes.Theme current() {
        return FrostThemes.byId(FrostConfig.get().theme);
    }

    /** XP level colour for the active theme (keeping the original alpha), or the original colour. */
    public static int xpColor(int original) {
        FrostConfig cfg = FrostConfig.get();
        FrostThemes.Theme t = current();
        if (t == null || !cfg.xpColor) return original;
        return (original & 0xFF000000) | (t.xp() & 0xFFFFFF);
    }

    /** Switches to the theme (null = plain Minecraft UI). */
    public static void apply(FrostThemes.Theme theme) {
        FrostConfig cfg = FrostConfig.get();
        cfg.theme = theme == null ? "off" : theme.id();
        cfg.save();
        reload(true);
    }

    /**
     * Reloads resources. With cleanUp, also turns off loose Tide UI zips (and the Tide PvP zips while themed items are
     * on) in your pack list: the mod replaces them, and leftovers would show through any part you switch to vanilla.
     */
    public static void reload(boolean cleanUp) {
        Minecraft mc = Minecraft.getInstance();
        if (cleanUp) {
            PackRepository repo = mc.getResourcePackRepository();
            List<String> selected = new ArrayList<>(repo.getSelectedIds());
            boolean items = FrostConfig.get().partOn(FrostConfig.Part.ITEMS);
            boolean changed = selected.removeIf(id -> {
                String l = id.toLowerCase(Locale.ROOT);
                return l.startsWith("file/tide ui") || (items && l.startsWith("file/tide pvp"));
            });
            if (changed) {
                repo.setSelected(selected);
                mc.options.updateResourcePacks(repo);      // saves options.txt and reloads
                pending = false;
                return;
            }
        }
        mc.reloadResourcePacks();
        pending = false;
    }
}
