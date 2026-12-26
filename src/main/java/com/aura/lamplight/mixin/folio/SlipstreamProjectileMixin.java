package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.slipstream.SlipstreamHandler;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public abstract class SlipstreamProjectileMixin {

    @Inject(
        method = "spawnProjectile(Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Ljava/util/function/Consumer;)Lnet/minecraft/world/entity/projectile/Projectile;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z")
    )
    private static <T extends Projectile> void lamplight$slipstreamBoost(
        final T projectile, final ServerLevel level, final ItemStack stack, final Consumer<T> shoot,
        final CallbackInfoReturnable<T> cir
    ) {
        SlipstreamHandler.boost(level, projectile);
    }

    @Inject(
        method = "spawnProjectile(Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Ljava/util/function/Consumer;)Lnet/minecraft/world/entity/projectile/Projectile;",
        at = @At("RETURN")
    )
    private static <T extends Projectile> void lamplight$slipstreamTrail(
        final T projectile, final ServerLevel level, final ItemStack stack, final Consumer<T> shoot,
        final CallbackInfoReturnable<T> cir
    ) {
        if (SlipstreamHandler.boosts(projectile)) {
            SlipstreamHandler.launched(level, projectile);
        }
    }
}
