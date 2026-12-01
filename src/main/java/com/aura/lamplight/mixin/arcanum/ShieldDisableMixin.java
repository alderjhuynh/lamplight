package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.server.RebuildHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlocksAttacks.class)
public abstract class ShieldDisableMixin {

    @Inject(method = "disable", at = @At("TAIL"))
    private void arsenal$secondWind(ServerLevel level, LivingEntity user, float baseSeconds, ItemStack blockingWith,
                                    CallbackInfo ci) {
        int lvl = RebuildHandler.lvl(blockingWith, ArcanumEnchantments.SECOND_WIND);
        if (lvl <= 0) {
            return;
        }
        if (user instanceof Player player) {
            BlocksAttacks self = (BlocksAttacks) (Object) this;
            int original = Math.round(baseSeconds * self.disableCooldownScale() * 20.0F);
            float factor = Math.max(0.1F, 0.65F - 0.2F * lvl);
            if (original > 0) {
                player.getCooldowns().addCooldown(blockingWith, Math.max(1, Math.round(original * factor)));
            }
        }
        user.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40 + 20 * lvl, 0, false, true));
    }
}
