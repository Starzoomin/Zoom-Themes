package dev.frostthemes.mixin;

import dev.frostthemes.client.ThemeSwitcher;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Colours the XP level number to match the active theme. Vanilla draws the number five times: four black copies
 * for the outline, then the coloured one (ordinal 4). Only that last one changes, so the outline stays black.
 * VanillaHud replays this same draw call, so it picks the colour up too (as long as its own XP colour is white).
 */
@Mixin(ContextualBar.class)
public interface ExperienceLevelMixin {
    @ModifyArg(method = "extractExperienceLevel",
            at = @At(value = "INVOKE", ordinal = 4,
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
            index = 4)
    private static int frostthemes$themeXpColor(int color) {
        return ThemeSwitcher.xpColor(color);
    }
}
