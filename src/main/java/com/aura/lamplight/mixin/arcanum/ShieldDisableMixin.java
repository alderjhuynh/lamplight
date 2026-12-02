package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.server.RebuildHandler;
import com.aura.lamplight.arcanum.server.ShieldCooldowns;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlocksAttacks.class)
public abstract class ShieldDisableMixin {

    /**
     * Durability is removed, so hurtBlockingItem would otherwise do nothing. Use it as the "a block just landed"
     * signal and charge the shield a cooldown based on the damage it absorbed. The shield is lowered afterwards by
     * ShieldCooldowns.enforce (not here, because vanilla still needs the shield raised to apply an axe's disable).
     */
    @Inject(method = "hurtBlockingItem", at = @At("HEAD"))
    private void lamplight$damageCooldown(Level level, ItemStack item, LivingEntity user, InteractionHand hand,
                                          float damage, CallbackInfo ci) {
        if (level.isClientSide() || damage <= 0.0F || !(user instanceof Player player)) {
            return;
        }
        if (ShieldCooldowns.isBlockingItem(item)) {
            ShieldCooldowns.onBlocked(player, item, damage);
        }
    }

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
            // 60% / 40% / 20% of the disable. The damage-based cooldown of the hit that did this is the floor, so
            // at max level an axe is treated like any other hit, never better.
            float factor = Math.max(0.1F, 0.8F - 0.2F * lvl);
            if (original > 0) {
                int scaled = Math.max(1, Math.round(original * factor));
                player.getCooldowns().addCooldown(blockingWith, Math.max(scaled, ShieldCooldowns.thisTickHitTicks(player)));
            }
        }
        user.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40 + 20 * lvl, 0, false, true));
    }
}
