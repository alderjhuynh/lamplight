package com.aura.lamplight.ambrosia.cookinganims;

import java.util.Optional;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public final class ItemNbt {
   private ItemNbt() {
   }

   public static Tag save(ItemStack stack, Provider registries) {
      return (Tag)(stack.isEmpty()
         ? new CompoundTag()
         : (Tag)ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow());
   }

   public static ItemStack parse(Provider registries, Tag tag) {
      return tag instanceof CompoundTag compound && compound.isEmpty()
         ? ItemStack.EMPTY
         : ItemStack.OPTIONAL_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).result().orElse(ItemStack.EMPTY);
   }

   public static ItemStack parse(Provider registries, Optional<? extends Tag> tag) {
      return tag.<ItemStack>map(found -> parse(registries, found)).orElse(ItemStack.EMPTY);
   }
}
