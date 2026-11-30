package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.enchantment.RemovedEnchantments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.stream.Stream;

@Mixin(EnchantRandomlyFunction.class)
public class EnchantRandomlyRemovedMixin {

    @ModifyExpressionValue(method = "run", at = @At(value = "INVOKE",
            target = "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"))
    private Stream<Holder<Enchantment>> arcanum$dropRemoved(Stream<Holder<Enchantment>> candidates) {
        return candidates.filter(h -> !RemovedEnchantments.isRemoved(h));
    }
}
