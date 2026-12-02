package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.server.TrackedCooldowns;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

@Mixin(ItemCooldowns.class)
public abstract class ItemCooldownsMixin implements TrackedCooldowns {

    @Shadow
    private int tickCount;

    @Shadow
    public abstract Identifier getCooldownGroup(ItemStack item);

    @Unique
    private final Map<Identifier, Integer> lamplight$endTicks = new HashMap<>();

    @Inject(method = "addCooldown(Lnet/minecraft/resources/Identifier;I)V", at = @At("TAIL"))
    private void lamplight$trackStart(Identifier group, int time, CallbackInfo ci) {
        this.lamplight$endTicks.put(group, this.tickCount + time);
    }

    @Inject(method = "removeCooldown", at = @At("TAIL"))
    private void lamplight$trackRemove(Identifier group, CallbackInfo ci) {
        this.lamplight$endTicks.remove(group);
    }

    @Override
    public int lamplight$remainingTicks(ItemStack stack) {
        Integer end = this.lamplight$endTicks.get(this.getCooldownGroup(stack));
        return end == null ? 0 : Math.max(0, end - this.tickCount);
    }
}
