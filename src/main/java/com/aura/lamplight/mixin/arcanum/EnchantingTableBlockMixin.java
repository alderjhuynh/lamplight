package com.aura.lamplight.mixin.arcanum;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantingTableBlock.class)
public class EnchantingTableBlockMixin {

    @Inject(method = "isValidBookShelf", at = @At("RETURN"), cancellable = true)
    private static void arcanum$chiseledCounts(Level level, BlockPos pos, BlockPos offset,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        if (!level.getBlockState(pos.offset(offset)).is(Blocks.CHISELED_BOOKSHELF)) return;
        boolean clear = level.getBlockState(pos.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2))
                .is(BlockTags.ENCHANTMENT_POWER_TRANSMITTER);
        if (clear) cir.setReturnValue(true);
    }
}
