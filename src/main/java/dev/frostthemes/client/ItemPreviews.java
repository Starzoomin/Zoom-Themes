package dev.frostthemes.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Item textures from any theme (or vanilla) as GUI textures, so the item picker can show every option side by side,
 * not just the one currently loaded.
 */
public final class ItemPreviews {
    private ItemPreviews() {}

    private static final Map<String, Identifier> CACHE = new HashMap<>();

    /** The texture file that best shows an item (its inventory icon). */
    static String fileFor(String key) {
        return switch (key) {
            case "crossbow" -> "crossbow_standby.png";
            default -> key + ".png";
        };
    }

    /** A drawable 16x16 texture of the item as the given source has it ("vanilla" or a theme id), or null. */
    public static Identifier get(String source, String key) {
        String style = FrostConfig.get().styleOf(key);
        boolean vivid = style != null && !"regular".equals(style) && !FrostConfig.VANILLA.equals(source);
        String variant = vivid ? key + "_" + style : "";
        String cacheKey = source + "/" + key + "/" + variant;
        if (CACHE.containsKey(cacheKey)) return CACHE.get(cacheKey);
        Identifier result = null;
        try (InputStream in = open(source, key, variant)) {
            if (in != null) {
                NativeImage img = NativeImage.read(in);
                result = Identifier.fromNamespaceAndPath(FrostThemes.MOD_ID, "preview/" + source + "/" + key + (vivid ? "_" + variant : ""));
                Minecraft.getInstance().getTextureManager().register(result, new DynamicTexture(() -> "Frost Themes preview " + cacheKey, img));
            }
        } catch (Exception e) {
            FrostThemes.LOG.debug("Frost Themes: no preview for {} from {}", key, source, e);
        }
        CACHE.put(cacheKey, result);
        return result;
    }

    private static InputStream open(String source, String key, String variant) throws Exception {
        if (!variant.isEmpty()) {
            Path v = LivePack.modPath("resourcepacks/" + source).resolve("variants/" + variant + ".png");
            if (Files.exists(v)) return Files.newInputStream(v);
        }
        // With Wing-Lytra installed the elytra item is its wing item, so preview that instead of the vanilla elytra.
        if (key.equals("elytra") && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("winglytra")) {
            String wing = "assets/winglytra/textures/item/void_wings.png";
            Path p = FrostConfig.VANILLA.equals(source)
                    ? net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("winglytra").flatMap(m -> m.findPath(wing)).orElse(null)
                    : LivePack.modPath("resourcepacks/" + source).resolve(wing);
            if (p != null && Files.exists(p)) return Files.newInputStream(p);
        }
        String file = "textures/item/" + fileFor(key);
        if (FrostConfig.VANILLA.equals(source)) {
            IoSupplier<InputStream> s = Minecraft.getInstance().getVanillaPackResources().fullResources()
                    .getResource(PackType.CLIENT_RESOURCES, Identifier.withDefaultNamespace(file));
            return s == null ? null : s.get();
        }
        Path p = LivePack.modPath("resourcepacks/" + source).resolve("assets/minecraft/" + file);
        return Files.exists(p) ? Files.newInputStream(p) : null;
    }
}
