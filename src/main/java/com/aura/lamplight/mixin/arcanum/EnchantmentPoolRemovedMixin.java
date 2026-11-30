package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.enchantment.RemovedEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.stream.Stream;

@Mixin(EnchantmentHelper.class)
public class EnchantmentPoolRemovedMixin {

    @ModifyVariable(method = "selectEnchantment", at = @At("HEAD"), argsOnly = true)
    private static Stream<Holder<Enchantment>> arcanum$dropRemoved(Stream<Holder<Enchantment>> source) {
        return source.filter(h -> !RemovedEnchantments.isRemoved(h));
    }
}
