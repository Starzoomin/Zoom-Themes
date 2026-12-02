package dev.frostthemes.mixin;

import dev.frostthemes.client.FrostConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Keeps the chat above the health and armour bars. Vanilla puts the chat's bottom edge 40px above the bottom of the
 * screen, which only clears one row of hearts; absorption hearts (golden apples, totems), extra max health and the
 * armour bar stack upward into it. This lifts the chat by exactly the height those extra rows take (same maths as
 * vanilla's health bar), gliding up and down as they appear and disappear.
 */
@Mixin(ChatComponent.class)
public abstract class ChatLiftMixin {
    @Unique private static float frostthemes$lift;
    @Unique private static long frostthemes$last;

    // The private extractRenderState(ChatGraphicsAccess, int height, int, DisplayMode): the first int is the screen
    // height the chat measures its bottom from. Also used for clicking chat lines, so clicks stay lined up.
    @ModifyVariable(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)   // optional: never stop the game from starting
    private int frostthemes$liftChat(int height) {
        float target = FrostConfig.get().liftChat ? frostthemes$target() : 0;
        long now = System.nanoTime();
        float dt = frostthemes$last == 0 ? 1f : Math.min(0.1f, (now - frostthemes$last) / 1e9f);
        frostthemes$last = now;
        frostthemes$lift += (target - frostthemes$lift) * Math.min(1f, dt * 12f);
        if (Math.abs(target - frostthemes$lift) < 0.5f) frostthemes$lift = target;
        return height - Math.round(frostthemes$lift);
    }

    /** How far the left HUD stack (hearts + armour) reaches above its normal single row. */
    @Unique
    private static float frostthemes$target() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.isCreative() || p.isSpectator()) return 0;
        float max = p.getMaxHealth(), absorb = p.getAbsorptionAmount();
        int rows = (int) Math.ceil((max + absorb) / 2f / 10f);
        int rowH = Math.max(10 - (rows - 2), 3);                       // vanilla squeezes rows when there are many
        float lift = Math.max(0, rows - 1) * rowH;
        if (p.getArmorValue() > 0) lift += 10;                          // the armour bar sits on top
        return lift > 0 ? lift + 2 : 0;                                 // a little breathing room
    }
}
