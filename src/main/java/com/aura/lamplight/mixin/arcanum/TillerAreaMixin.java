package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.server.RebuildHandler;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

@Mixin(HoeItem.class)
public class TillerAreaMixin {

    @Shadow
    @Final
    protected static Map<Block, Pair<Predicate<UseOnContext>, Consumer<UseOnContext>>> TILLABLES;

    @Inject(method = "useOn", at = @At("RETURN"))
    private void lamplight$tillerArea(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (level.isClientSide() || player == null || !cir.getReturnValue().consumesAction()
                || RebuildHandler.lvl(context.getItemInHand(), ArcanumEnchantments.TILLER) <= 0) {
            return;
        }
        BlockPos origin = context.getClickedPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos pos = origin.offset(dx, 0, dz);
                Pair<Predicate<UseOnContext>, Consumer<UseOnContext>> logic =
                        TILLABLES.get(level.getBlockState(pos).getBlock());
                if (logic == null) {
                    continue;
                }
                UseOnContext neighbour = new UseOnContext(level, player, context.getHand(), context.getItemInHand(),
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                if (logic.getFirst().test(neighbour)) {
                    logic.getSecond().accept(neighbour);
                }
            }
        }
    }
}
