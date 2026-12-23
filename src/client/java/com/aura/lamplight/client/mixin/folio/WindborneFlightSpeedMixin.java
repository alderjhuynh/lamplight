package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.SpellbookClientState;
import com.aura.lamplight.folio.spell.WindSpells;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class WindborneFlightSpeedMixin {
    @Inject(method = "getFlyingSpeed", at = @At("RETURN"), cancellable = true)
    private void lamplight$windborneSpeed(final CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof LocalPlayer player && player.getAbilities().flying && !player.isPassenger()
            && SpellbookClientState.isCasting()
            && WindSpells.WINDBORNE.id().toString().equals(SpellbookClientState.castingSpell())) {
            cir.setReturnValue(player.getAbilities().getFlyingSpeed() * WindSpells.Windborne.HORIZONTAL_SCALE);
        }
    }
}
