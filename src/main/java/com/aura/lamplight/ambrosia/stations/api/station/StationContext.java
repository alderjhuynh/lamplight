package com.aura.lamplight.ambrosia.stations.api.station;

import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import java.util.Collection;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public interface StationContext {
   StationType type();

   Level level();

   BlockPos pos();

   BlockState blockState();

   Direction facing();

   StationState state();

   Collection<? extends Player> users();

   default Optional<String> seatOf(Player player) {
      return Optional.empty();
   }

   default Optional<? extends Player> playerAt(String seat) {
      return this.users().stream().filter(player -> this.seatOf(player).filter(seat::equals).isPresent()).findFirst();
   }

   default BlockEntity blockEntity() {
      return this.heldHand().isPresent() ? null : this.level().getBlockEntity(this.pos());
   }

   default Optional<InteractionHand> heldHand() {
      return Optional.empty();
   }

   default ItemStack heldStack() {
      return ItemStack.EMPTY;
   }

   default Optional<Entity> entity() {
      return Optional.empty();
   }

   default boolean isClientSide() {
      return this.level().isClientSide();
   }

   void effect(Identifier var1, String var2, CompoundTag var3);

   default void effect(Identifier effect, String node) {
      this.effect(effect, node, new CompoundTag());
   }
}
