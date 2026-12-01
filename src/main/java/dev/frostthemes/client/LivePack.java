package dev.frostthemes.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.resources.IoSupplier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The one resource pack Frost Themes adds: always on, always on top. Each time resources load it serves the active
 * theme's files from the mod, leaving out every part and item that's switched back to vanilla (so those fall
 * through to whatever is below: vanilla, or another pack). Switching theme or a toggle is just a resource reload.
 */
public final class LivePack implements PackResources {
    public static final String ID = "frostthemes:live";
    static final PackLocationInfo INFO = new PackLocationInfo(ID, Component.literal("Frost Themes"), PackSource.BUILT_IN, Optional.empty());

    private final PathPackResources delegate;
    private final boolean active;

    private LivePack(PackLocationInfo info) {
        FrostConfig cfg = FrostConfig.get();
        if (cfg.theme == null) migrate(cfg);
        FrostThemes.Theme t = FrostThemes.byId(cfg.theme);
        this.active = t != null;
        Path root = modPath("resourcepacks/" + (active ? t.id() : "tide"));   // "off" still needs a pack.mcmeta
        this.delegate = new PathPackResources(info, root);
    }

    static Path modPath(String p) {
        return FabricLoader.getInstance().getModContainer(FrostThemes.MOD_ID).orElseThrow().findPath(p).orElseThrow();
    }

    /** First start: pick up the theme you were already using (a loose Tide UI zip or an old Frost Themes pack). */
    private static void migrate(FrostConfig cfg) {
        String found = "off";
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) return;          // too early: decide on the next load instead
        try {
            List<String> selected = mc.options.resourcePacks;
            for (String s : selected) {
                String l = s.toLowerCase(Locale.ROOT);
                if ((l.startsWith("tidethemes:") || l.startsWith("zoomthemes:") || l.startsWith("frostthemes:")) && !l.endsWith(":live")) found = l.substring(l.indexOf(':') + 1);
                else if (l.startsWith("file/tide ui")) {
                    for (FrostThemes.Theme t : FrostThemes.THEMES) {
                        if (l.contains(t.name().toLowerCase(Locale.ROOT))) found = t.id();
                    }
                    if (l.contains("essentials")) found = "tide";
                }
            }
        } catch (Exception ignored) {}
        cfg.theme = FrostThemes.byId(found) != null ? found : "off";
        cfg.save();
        FrostThemes.LOG.info("Frost Themes: starting with the {} theme", cfg.theme);
    }

    /** Other themes' folders, opened only when an item is swapped to come from them. */
    private final Map<String, PathPackResources> others = new HashMap<>();

    private String activeId() {
        return active ? FrostConfig.get().theme : null;
    }

    private PathPackResources packFor(String themeId) {
        if (active && themeId.equals(activeId())) return delegate;
        return others.computeIfAbsent(themeId, id -> new PathPackResources(delegate.location(), modPath("resourcepacks/" + id)));
    }

    private static String full(Identifier id) {
        return "assets/" + id.getNamespace() + "/" + id.getPath();
    }

    /** For an item file: the theme it comes from (null = vanilla). For anything else: the active theme or null. */
    private String sourceFor(Identifier id) {
        String path = full(id);
        FrostConfig cfg = FrostConfig.get();
        if (FrostConfig.isItemPath(path)) {
            String key = FrostConfig.itemKeyOf(path.substring(path.lastIndexOf('/') + 1));
            String src = key == null ? (cfg.partOn(FrostConfig.Part.ITEMS) ? activeId() : null) : cfg.sourceOf(key, activeId());
            return src == null || FrostConfig.VANILLA.equals(src) || FrostThemes.byId(src) == null ? null : src;
        }
        return active && cfg.allows(path) ? activeId() : null;
    }

    /** Textures with Subtle / Vivid variants: path -> {item key (whose style applies), variant file prefix}. */
    private static final Map<String, String[]> STYLED = Map.of(
            "textures/item/mace.png", new String[]{"mace", "mace"},
            "textures/item/end_crystal.png", new String[]{"end_crystal", "end_crystal"},
            "textures/entity/end_crystal/end_crystal.png", new String[]{"end_crystal", "end_crystal_entity"});

    /** Mace / crystal style Subtle or Vivid swaps in that variant of the theme's texture (stored outside assets/ in each theme folder). */
    private static IoSupplier<InputStream> vividMace(String src, Identifier id) {
        if (!"minecraft".equals(id.getNamespace())) return null;
        String[] s = STYLED.get(id.getPath());
        if (s == null) return null;
        String style = FrostConfig.get().styleOf(s[0]);
        if (style == null || "regular".equals(style)) return null;
        Path p = modPath("resourcepacks/" + src).resolve("variants/" + s[1] + "_" + style + ".png");
        return java.nio.file.Files.exists(p) ? IoSupplier.create(p) : null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        if (type != PackType.CLIENT_RESOURCES) return null;
        String src = sourceFor(id);
        if (src == null) return null;
        IoSupplier<InputStream> vivid = vividMace(src, id);
        return vivid != null ? vivid : packFor(src).getResource(type, id);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput out) {
        if (type != PackType.CLIENT_RESOURCES) return;
        // Everything the active theme provides (each file only if it's served from the active theme) ...
        Set<String> sources = new HashSet<>();
        if (active) sources.add(activeId());
        // ... plus the other themes that some swapped item comes from.
        for (String[] it : FrostConfig.ITEMS) {
            String s = FrostConfig.get().sourceOf(it[0], activeId());
            if (!FrostConfig.VANILLA.equals(s) && FrostThemes.byId(s) != null) sources.add(s);
        }
        for (String s : sources) {
            packFor(s).listResources(type, namespace, path, (id, supplier) -> {
                if (!s.equals(sourceFor(id))) return;
                IoSupplier<InputStream> vivid = vividMace(s, id);
                out.accept(id, vivid != null ? vivid : supplier);
            });
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        if (type != PackType.CLIENT_RESOURCES) return Set.of();
        return delegate.getNamespaces(type);                       // every theme folder has the same namespaces
    }

    @Override public PackLocationInfo location() { return delegate.location(); }
    @Override public IoSupplier<InputStream> getRootResource(String... path) { return delegate.getRootResource(path); }
    @Override public <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException { return delegate.getMetadataSection(type); }
    @Override public void close() {
        delegate.close();
        others.values().forEach(PathPackResources::close);
    }

    // ---------------------------------------------------------------- registration

    static final Pack.ResourcesSupplier SUPPLIER = new Pack.ResourcesSupplier() {
        @Override public net.minecraft.server.packs.PackMetadataResources openMetadata(PackLocationInfo info) { return new LivePack(info); }
        @Override public Stream<PackResources> openResources(PackLocationInfo info, Pack.Metadata metadata) { return Stream.of(new LivePack(info)); }
    };

    /** Offers the live pack to the client's pack list: required (always on) and fixed at the top. */
    public static final RepositorySource SOURCE = consumer -> {
        Pack pack = Pack.readMetaAndCreate(INFO, SUPPLIER, PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, true));
        if (pack != null) consumer.accept(pack);
        else FrostThemes.LOG.warn("Frost Themes: the live pack couldn't be created");
    };
}
