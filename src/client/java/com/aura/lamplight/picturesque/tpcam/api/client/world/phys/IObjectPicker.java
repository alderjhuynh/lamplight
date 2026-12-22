package com.aura.lamplight.picturesque.tpcam.api.client.world.phys;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public interface IObjectPicker {
   HitResult pick(PickContext var1, double var2, float var4, Player var5);

   EntityHitResult pickEntities(PickContext var1, double var2, float var4);

   BlockHitResult pickBlocks(PickContext var1, double var2, float var4);

   BlockHitResult clip(BlockGetter var1, ClipContext var2, BlockCollisionPredicate var3);

   static double maxInteractionRange(Player player) {
      return Math.max(player.blockInteractionRange(), player.entityInteractionRange());
   }
}
