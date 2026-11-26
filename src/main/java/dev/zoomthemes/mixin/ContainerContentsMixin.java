package dev.zoomthemes.mixin;

import dev.zoomthemes.client.ZoomConfig;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drops vanilla's "1 x Item / ... and 18 more" list under shulker boxes and other containers, when that setting is
 * on (a shulker preview mod already shows the contents). Only the text list; the item itself is untouched.
 */
@Mixin(ItemContainerContents.class)
public abstract class ContainerContentsMixin {
    @Inject(method = "addToTooltip", at = @At("HEAD"), cancellable = true)
    private void zoomthemes$hideList(CallbackInfo ci) {
        if (ZoomConfig.get().hideContainerContents) ci.cancel();
    }
}
