package dev.frostthemes.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** config/frost-themes.json */
public final class FrostConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static FrostConfig instance;

    /** Active theme id, "off" for plain Minecraft; null until the first start picks it up from your old packs. */
    public String theme = null;
    /** Part id -> shown themed (true) or vanilla (false). Missing = themed. */
    public Map<String, Boolean> parts = new LinkedHashMap<>();
    /** Old setting (item keys shown vanilla); moved into itemSource on load. */
    public TreeSet<String> vanillaItems = new TreeSet<>();
    /** Per item: which theme's texture to use ("vanilla" = Minecraft's own). Missing = follow the active theme. */
    public TreeMap<String, String> itemSource = new TreeMap<>();
    /** Named item setups: preset name -> (item key -> source). */
    public TreeMap<String, TreeMap<String, String>> itemPresets = new TreeMap<>();

    public static final String VANILLA = "vanilla";

    /** Where an item's texture comes from right now: a theme id, or VANILLA. */
    public String sourceOf(String itemKey, String activeTheme) {
        if (!partOn(Part.ITEMS)) return VANILLA;
        String s = itemSource.get(itemKey);
        if (s == null) return activeTheme == null ? VANILLA : activeTheme;
        return s;
    }

    /** The item a texture/model file belongs to (longest matching key), or null if it isn't one of ours. */
    public static String itemKeyOf(String fileName) {
        int dot = fileName.indexOf('.');
        String name = dot < 0 ? fileName : fileName.substring(0, dot);
        if (name.startsWith("void_wings")) return "elytra";              // Wing-Lytra's wing item is the elytra
        if (name.equals("elytra") || name.equals("elytra_broken")) return "elytra";
        String best = null;
        for (String[] it : ITEMS) {
            String key = it[0];
            if ((name.equals(key) || name.startsWith(key + "_")) && (best == null || key.length() > best.length())) best = key;
        }
        return best;
    }
    /** Colour the XP level number in the theme's colour. */
    public boolean xpColor = true;
    /** Hide vanilla's "1 x Item ... and 18 more" list under shulker boxes and other containers. */
    public boolean hideContainerContents = true;
    /** Move the chat up so absorption hearts and the armour bar never cover it. */
    public boolean liftChat = true;

    // ---- The settings screen itself (Looks page)
    /** UI colour: theme (match the active theme), frost, rose, mint, amber, lavender, coral or mono. */
    public String uiAccent = "theme";
    /** glass (see-through), solid or clear (very see-through). */
    public String uiStyle = "glass";
    /** Behind the panel: clear (the game shows through), dim, or blur. */
    public String uiBackdrop = "clear";
    /** small (one GUI step smaller) or normal. */
    public String uiSize = "small";
    public boolean uiSounds = true;
    /** Sound set: frost, crystal, bubbly, pling, soft or classic. */
    public String uiSoundSet = "frost";
    public float uiVolume = 1.0f;
    /** Smooth scrolling, sliding pages and switches. */
    public boolean uiAnimations = true;
    /** Old on/off for the vivid mace; moved into maceStyle on load. */
    public Boolean vividMace = null;
    /** Mace look: "regular" (pastel), "subtle" (near-plain with a faint tint) or "vivid" (the theme's full colour). */
    public String maceStyle = "regular";
    /** End crystal look, same three choices as the mace. */
    public String crystalStyle = "regular";

    /** The chosen style for an item that has Subtle / Vivid variants, or null for items that don't. */
    public String styleOf(String key) {
        return switch (key) {
            case "mace" -> maceStyle;
            case "end_crystal" -> crystalStyle;
            default -> null;
        };
    }

    private transient Path path;

    /** The pieces of a theme that can each be switched back to vanilla. Prefixes are under assets/minecraft/. */
    public enum Part {
        SCREENS("Screen backgrounds", "textures/gui/container/", "textures/gui/recipe_book.png", "textures/gui/sprites/recipe_book/", "textures/font/"),
        BUTTONS("Buttons & sliders", "textures/gui/sprites/widget/"),
        TOOLTIPS("Tooltips", "textures/gui/sprites/tooltip/"),
        HOTBAR("Hotbar", "textures/gui/sprites/hud/hotbar"),
        HEARTS("Hearts", "textures/gui/sprites/hud/heart/"),
        HUNGER("Hunger bar", "textures/gui/sprites/hud/food_"),
        ARMOR("Armor bar", "textures/gui/sprites/hud/armor_"),
        XP_BAR("XP & jump bar", "textures/gui/sprites/hud/experience_bar", "textures/gui/sprites/hud/jump_bar"),
        ITEMS("Items", "textures/item/", "models/item/", "textures/entity/end_crystal/");

        public final String label;
        final String[] prefixes;

        Part(String label, String... prefixes) {
            this.label = label;
            this.prefixes = prefixes;
        }

        boolean covers(String p) {
            for (String pre : prefixes) if (p.startsWith(pre)) return true;
            return false;
        }
    }

    /** The items the Tide PvP packs retexture: {key, display name}. Keys match texture/model file names. */
    public static final List<String[]> ITEMS = List.of(
            new String[]{"mace", "Mace"}, new String[]{"totem_of_undying", "Totem"},
            new String[]{"golden_apple", "Golden Apple"}, new String[]{"enchanted_golden_apple", "Ench. Apple"},
            new String[]{"golden_carrot", "Golden Carrot"}, new String[]{"firework_rocket", "Rocket"},
            new String[]{"end_crystal", "End Crystal"}, new String[]{"elytra", "Elytra"},
            new String[]{"bow", "Bow"},
            new String[]{"crossbow", "Crossbow"}, new String[]{"trident", "Trident"},
            new String[]{"diamond_sword", "Dia. Sword"}, new String[]{"diamond_pickaxe", "Dia. Pickaxe"},
            new String[]{"diamond_axe", "Dia. Axe"}, new String[]{"diamond_shovel", "Dia. Shovel"},
            new String[]{"diamond_hoe", "Dia. Hoe"}, new String[]{"diamond_spear", "Dia. Spear"},
            new String[]{"netherite_sword", "Neth. Sword"}, new String[]{"netherite_pickaxe", "Neth. Pickaxe"},
            new String[]{"netherite_axe", "Neth. Axe"}, new String[]{"netherite_shovel", "Neth. Shovel"},
            new String[]{"netherite_hoe", "Neth. Hoe"}, new String[]{"netherite_spear", "Neth. Spear"});

    public boolean partOn(Part p) {
        return parts.getOrDefault(p.name().toLowerCase(), true);
    }

    public void setPart(Part p, boolean on) {
        parts.put(p.name().toLowerCase(), on);
    }

    /** Whether the live pack may serve this file (path inside the pack, e.g. assets/minecraft/textures/...). */
    public boolean allows(String path) {
        if (!path.startsWith("assets/minecraft/")) return allowsOther(path);
        String p = path.substring("assets/minecraft/".length());
        for (Part part : Part.values()) {
            if (!part.covers(p)) continue;
            if (!partOn(part)) return false;
        }
        return true;
    }

    /** True for item textures/models (served per item from their chosen source by LivePack). */
    public static boolean isItemPath(String path) {
        if (path.startsWith("assets/winglytra/textures/item/")) return true;    // Wing-Lytra's wing item (the elytra)
        if (!path.startsWith("assets/minecraft/")) return false;
        return Part.ITEMS.covers(path.substring("assets/minecraft/".length()));
    }

    /** AppleSkin's saturation sheet belongs with the hunger bar. */
    public boolean allowsOther(String path) {
        if (path.startsWith("assets/appleskin/")) return partOn(Part.HUNGER);
        return true;
    }

    public static FrostConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    private static FrostConfig load() {
        Path dir = FabricLoader.getInstance().getConfigDir();
        Path p = dir.resolve("frost-themes.json");
        // Carry over settings from the mod's earlier names (Zoom Themes, then Tide Themes).
        Path src = p;
        for (String old : new String[]{"zoom-themes.json", "tide-themes.json"}) {
            if (Files.exists(src)) break;
            src = dir.resolve(old);
        }
        FrostConfig cfg = null;
        if (Files.exists(src)) {
            try (Reader r = Files.newBufferedReader(src)) {
                cfg = GSON.fromJson(r, FrostConfig.class);
            } catch (Exception e) {
                FrostThemes.LOG.warn("Frost Themes: couldn't read {}, using defaults", p, e);
            }
        }
        if (cfg == null) cfg = new FrostConfig();
        if (cfg.parts == null) cfg.parts = new LinkedHashMap<>();
        if (cfg.vanillaItems == null) cfg.vanillaItems = new TreeSet<>();
        if (cfg.itemSource == null) cfg.itemSource = new TreeMap<>();
        if (cfg.itemPresets == null) cfg.itemPresets = new TreeMap<>();
        if (cfg.vividMace != null) { if (cfg.vividMace) cfg.maceStyle = "vivid"; cfg.vividMace = null; }
        if (cfg.maceStyle == null) cfg.maceStyle = "regular";
        if (cfg.crystalStyle == null) cfg.crystalStyle = "regular";
        for (String key : cfg.vanillaItems) cfg.itemSource.put(key, VANILLA);   // migrate the old switches
        cfg.vanillaItems.clear();
        cfg.path = p;
        return cfg;
    }

    public void save() {
        try {
            Files.createDirectories(path.getParent());
            try (Writer w = Files.newBufferedWriter(path)) { GSON.toJson(this, w); }
        } catch (Exception e) {
            FrostThemes.LOG.warn("Frost Themes: couldn't save {}", path, e);
        }
    }
}
