package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.FeralClaws;
import com.aura.lamplight.folio.server.FeralClawsHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Player.class, priority = 900)
public abstract class FeralClawsPlayerMixin {
    @Unique
    private float lamplight$clawCharge;

    @Inject(method = "getWeaponItem", at = @At("HEAD"), cancellable = true)
    private void lamplight$clawWeapon(final CallbackInfoReturnable<ItemStack> cir) {
        Player self = (Player) (Object) this;
        if (!self.isAutoSpinAttack() && FeralClaws.active(self)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void lamplight$rememberCharge(final Entity target, final CallbackInfo ci) {
        this.lamplight$clawCharge = ((Player) (Object) this).getAttackStrengthScale(0.5F);
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double lamplight$clawDamage(final double original) {
        Player self = (Player) (Object) this;
        return FeralClaws.active(self) ? FeralClaws.attackDamage(self) : original;
    }

    @Inject(method = "getCurrentItemAttackStrengthDelay", at = @At("HEAD"), cancellable = true)
    private void lamplight$clawSpeed(final CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        if (FeralClaws.active(self)) {
            cir.setReturnValue((float) (20.0D / FeralClaws.attackSpeed(self)));
        }
    }

    @Inject(method = "isSweepAttack", at = @At("HEAD"), cancellable = true)
    private void lamplight$noSwordSweep(final CallbackInfoReturnable<Boolean> cir) {
        if (FeralClaws.active((Player) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "attack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;attackVisualEffects(Lnet/minecraft/world/entity/Entity;ZZZZF)V"))
    private void lamplight$clawHit(final Entity target, final CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player && FeralClaws.active(player)) {
            FeralClawsHandler.onHit(player, target, this.lamplight$clawCharge);
        }
    }
}
