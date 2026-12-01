package dev.frostthemes.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/** Frost Themes: 21 UI themes served through one live pack (see LivePack). Pick one from Mod Menu -> Frost Themes. */
public final class FrostThemes implements ClientModInitializer {
    public static final String MOD_ID = "frostthemes";
    public static final Logger LOG = LoggerFactory.getLogger("Frost Themes");

    /** A colour of the rainbow; each has three themes. */
    public record Group(String name, int color) {}

    /**
     * id = folder in resourcepacks/ and icon name; color = swatch in the picker; xp = XP level number colour.
     */
    public record Theme(Group group, String id, String name, String tagline, int color, int xp) {
        public Identifier packId() { return Identifier.fromNamespaceAndPath(MOD_ID, id); }
        public Identifier icon() { return Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/themes/" + id + ".png"); }
    }

    public static final Group RED = new Group("Red", 0xFFE0302A), ORANGE = new Group("Orange", 0xFFFF8A2A),
            YELLOW = new Group("Yellow", 0xFFFFD23A), GREEN = new Group("Green", 0xFF46B04A),
            LIGHT_BLUE = new Group("Light Blue", 0xFF4AC0E8), INDIGO = new Group("Indigo", 0xFF4A5CD8),
            VIOLET = new Group("Violet", 0xFF9B6BFF);

    public static final List<Group> GROUPS = List.of(RED, ORANGE, YELLOW, GREEN, LIGHT_BLUE, INDIGO, VIOLET);

    public static final List<Theme> THEMES = List.of(
            new Theme(RED, "fire", "Fire", "Flames and embers", 0xFFE04818, 0xFF6A3A),
            new Theme(RED, "redstone", "Redstone", "Glowing dust circuits", 0xFFFF5A3A, 0xFF4A3A),
            new Theme(RED, "crimson", "Crimson Nether", "Fungus, vines and spores", 0xFFF0607A, 0xFF6A8A),
            new Theme(ORANGE, "lava", "Lava", "Molten cracks", 0xFFFF9A2A, 0xFF9A2A),
            new Theme(ORANGE, "sunset", "Sunset", "Setting sun and clouds", 0xFFFFA040, 0xFFA050),
            new Theme(ORANGE, "autumn", "Autumn", "Falling maple leaves", 0xFFF0962E, 0xF0A040),
            new Theme(YELLOW, "honey", "Honey", "Golden honeycomb", 0xFFFFCC3A, 0xFFC83D),
            new Theme(YELLOW, "sunlight", "Sunlight", "Sun rays and dust", 0xFFFFE460, 0xFFE060),
            new Theme(YELLOW, "lightning", "Lightning", "Storm and bolts", 0xFFFFE040, 0xFFE84A),
            new Theme(GREEN, "forest", "Forest", "Leaves and fireflies", 0xFF46A048, 0x7CE07A),
            new Theme(GREEN, "emerald", "Emerald", "Gem facets and sparkles", 0xFF5EE88A, 0x5EE88A),
            new Theme(GREEN, "slime", "Toxic Slime", "Bubbles and drips", 0xFFA8F050, 0xA8F050),
            new Theme(LIGHT_BLUE, "tide", "Tide", "The original light blue", 0xFF3FB8E0, 0x89D0E5),
            new Theme(LIGHT_BLUE, "frost", "Frost", "Frost ferns and snowflakes", 0xFFA8D4F0, 0xA8D4F0),
            new Theme(LIGHT_BLUE, "sky", "Sky", "Soft drifting clouds", 0xFF96C8EC, 0x96C8EC),
            new Theme(INDIGO, "ocean", "Deep Ocean", "Light rays and bubbles", 0xFF4460D0, 0x7A8CFF),
            new Theme(INDIGO, "midnight", "Midnight", "Moon and stars", 0xFF7A8EC8, 0xA8B8F0),
            new Theme(INDIGO, "ender", "Ender", "The End's void", 0xFFA866D8, 0xC890FF),
            new Theme(VIOLET, "galaxy", "Galaxy", "Nebula and stars", 0xFF9B6BFF, 0xB57BFF),
            new Theme(VIOLET, "amethyst", "Amethyst", "Crystal geode", 0xFFC090EA, 0xC890F0),
            new Theme(VIOLET, "enchanted", "Enchanted", "Glowing runes", 0xFFD08AF4, 0xE090FF)
    );

    public static List<Theme> in(Group g) {
        return THEMES.stream().filter(t -> t.group().equals(g)).toList();
    }

    public static Theme byId(String id) {
        if (id == null) return null;
        for (Theme t : THEMES) if (t.id().equals(id)) return t;
        return null;
    }

    @Override
    public void onInitializeClient() {
        // The live pack is added by PackRepositoryMixin; loading the config here just surfaces config errors early.
        FrostConfig.get();
    }
}
