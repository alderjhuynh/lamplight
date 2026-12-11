package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.server.ArsenalHandler;
import com.aura.lamplight.arcanum.server.ArsenalTools;
import com.aura.lamplight.arcanum.server.RebuildHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingHook.class)
@SuppressWarnings ("all")
public abstract class FishingHookArsenalMixin {
    @Shadow
    private Entity hookedIn;
    @Shadow
    private int timeUntilLured;
    @Shadow
    private int timeUntilHooked;
    @Shadow
    @Mutable
    private int luck;
    @Shadow
    private int nibble;

    @Unique
    private boolean arsenal$chummed;
    @Unique
    private boolean arsenal$bitten;
    @Unique
    private int arsenal$barbTicks;
    @Unique
    private ItemStack arsenal$bait = ItemStack.EMPTY;

    @Inject(method = "<init>(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;II)V",
            at = @At("TAIL"))
    private void arsenal$onCast(Player player, Level level, int luckBonus, int lureSpeed, CallbackInfo ci) {
        if (level.isClientSide()) {
            return;
        }
        FishingHook self = (FishingHook) (Object) this;
        int longcast = ArsenalTools.rodLevel(player, ArcanumEnchantments.LONGCAST);
        if (longcast > 0) {
            Vec3 d = self.getDeltaMovement();
            self.setDeltaMovement(d.x * (1.0D + 0.4D * longcast), d.y * (1.0D + 0.12D * longcast), d.z * (1.0D + 0.4D * longcast));
        }
        ItemStack taken = ArsenalTools.consumeChum(player);
        if (!taken.isEmpty()) {
            this.arsenal$chummed = true;
            this.arsenal$bait = taken;
            this.luck += 2;
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void arsenal$barbed(CallbackInfo ci) {
        FishingHook self = (FishingHook) (Object) this;
        if (!(self.level() instanceof ServerLevel level) || !(this.hookedIn instanceof LivingEntity target) || !target.isAlive()) {
            this.arsenal$barbTicks = 0;
            return;
        }
        Player owner = self.getPlayerOwner();
        if (owner == null) {
            return;
        }
        int barbed = ArsenalTools.rodLevel(owner, ArcanumEnchantments.BARBED);
        if (barbed <= 0) {
            return;
        }
        if (++this.arsenal$barbTicks >= 20) {
            this.arsenal$barbTicks = 0;
            float damage = 1.0F + 0.5F * barbed;
            int longcast = ArsenalTools.rodLevel(owner, ArcanumEnchantments.LONGCAST);
            if (longcast > 0) {
                float distance = (float) self.position().distanceTo(owner.position());
                damage *= 1.0F + Math.min(1.0F, distance / 12.0F);
                level.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY(0.5D), target.getZ(),
                        6, 0.2D, 0.2D, 0.2D, 0.05D);
            }
            RebuildHandler.bonusDamage(level, target, owner, damage);
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.5D), target.getZ(), 4, 0.2D, 0.2D, 0.2D, 0.1D);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void arsenal$tick(CallbackInfo ci) {
        FishingHook self = (FishingHook) (Object) this;
        if (!(self.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.arsenal$chummed) {
            if (this.timeUntilLured > 0) {
                this.timeUntilLured--;
            } else if (this.timeUntilHooked > 0) {
                this.timeUntilHooked--;
            }
        }
        if (this.nibble > 0) {
            this.arsenal$bitten = true;
        }
    }

    @Inject(method = "pullEntity", at = @At("TAIL"))
    private void arsenal$yank(Entity entity, CallbackInfo ci) {
        Player owner = ((FishingHook) (Object) this).getPlayerOwner();
        if (owner == null) {
            return;
        }
        int barbed = ArsenalTools.rodLevel(owner, ArcanumEnchantments.BARBED);
        if (barbed > 0) {
            entity.setDeltaMovement(entity.getDeltaMovement().scale(1.0D + 0.45D * barbed));
            entity.hurtMarked = true;
        }
    }

    @Inject(method = "retrieve", at = @At("HEAD"))
    private void arsenal$retrieve(ItemStack rod, CallbackInfoReturnable<Integer> cir) {
        FishingHook self = (FishingHook) (Object) this;
        Player owner = self.getPlayerOwner();
        if (owner == null || self.level().isClientSide()) {
            return;
        }
        if (!this.arsenal$bait.isEmpty()) {
            if (this.hookedIn == null && !this.arsenal$bitten && this.nibble <= 0) {
                ArsenalTools.returnBait(owner, this.arsenal$bait);
            }
            this.arsenal$bait = ItemStack.EMPTY;
        }
        int grapple = RebuildHandler.lvl(rod, ArcanumEnchantments.GRAPPLE);
        if (grapple <= 0 || this.hookedIn != null || self.isInWater() || !arsenal$anchored(self)) {
            return;
        }
        Vec3 to = self.position().subtract(owner.getEyePosition());
        if (to.length() < 2.0D) {
            return;
        }
        Vec3 pull = to.normalize().scale(0.9D + 0.2D * grapple);
        owner.setDeltaMovement(pull.x, pull.y + 0.25D, pull.z);
        owner.hurtMarked = true;
        ArsenalHandler.protectFromFall(owner, 60L);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void arsenal$releaseBait(Entity.RemovalReason reason, CallbackInfo ci) {
        if (this.arsenal$bait.isEmpty() || this.arsenal$bitten || !reason.shouldDestroy()) {
            return;
        }
        FishingHook self = (FishingHook) (Object) this;
        if (!(self.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack bait = this.arsenal$bait;
        this.arsenal$bait = ItemStack.EMPTY;
        Player owner = self.getPlayerOwner();
        if (owner != null) {
            ArsenalTools.returnBait(owner, bait);
        } else {
            self.spawnAtLocation(level, bait);
        }
    }

    @Unique
    private static boolean arsenal$anchored(FishingHook hook) {
        if (hook.onGround() || hook.horizontalCollision || hook.verticalCollision) {
            return true;
        }
        return hook.level().getBlockCollisions(hook, hook.getBoundingBox().inflate(0.2D)).iterator().hasNext();
    }
}
