package com.aura.lamplight.ambrosia.stations.api.client.motion;

import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public final class WorldHooks {
   private WorldHooks() {
   }

   public static void onBlockUse(Block block, WorldHooks.BlockUse listener) {
      Motions.get().addUse(block, listener);
   }

   public static void onBlockChange(Block block, WorldHooks.BlockChange listener) {
      Motions.get().addChange(block, listener);
   }

   public static void onBlockUse(Predicate<BlockState> which, WorldHooks.BlockUse listener) {
      Motions.get().addUse(which, listener);
   }

   public static void onBlockChange(BiPredicate<BlockState, BlockState> which, WorldHooks.BlockChange listener) {
      Motions.get().addChange(which, listener);
   }

   public static void onPlayerChange(BiPredicate<BlockState, BlockState> which, WorldHooks.PlayerChange listener) {
      Motions.get().addPlayerChange(which, listener);
   }

   @Nullable
   public static InteractionHand usedLately(BlockPos pos) {
      return Motions.get().usedLately(pos);
   }

   public static void holdSounds(SoundEvent... events) {
      Motions.get().addSounds(() -> true, events);
   }

   public static void holdSounds(BooleanSupplier when, SoundEvent... events) {
      Motions.get().addSounds(when, events);
   }

   public static void onBlockEvent(Predicate<BlockState> which, WorldHooks.BlockEvent listener) {
      Motions.get().addEvent(which, listener);
   }

   public static void byPlayer(ClientLevel level, BlockPos pos, BiConsumer<AbstractClientPlayer, InteractionHand> who) {
      Motions.get().byPlayer(level, pos, who);
   }

   @FunctionalInterface
   public interface BlockChange {
      void changed(ClientLevel var1, BlockPos var2, BlockState var3, BlockState var4);
   }

   @FunctionalInterface
   public interface BlockEvent {
      void happened(ClientLevel var1, BlockPos var2, BlockState var3, int var4, int var5);
   }

   @FunctionalInterface
   public interface BlockUse {
      void used(LocalPlayer var1, InteractionHand var2, BlockHitResult var3, BlockState var4);
   }

   @FunctionalInterface
   public interface PlayerChange {
      void changed(AbstractClientPlayer var1, InteractionHand var2, BlockPos var3, BlockState var4, BlockState var5);
   }
}
