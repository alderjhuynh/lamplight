package com.aura.lamplight.ambrosia.cookinganims.client;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

public final class BlockSounds {
   public static final SoundEvent BAMBOO_HIT = net.minecraft.world.level.block.SoundType.BAMBOO.getHitSound();
   public static final SoundEvent BAMBOO_PLACE = net.minecraft.world.level.block.SoundType.BAMBOO.getPlaceSound();
   public static final SoundEvent CHAIN_HIT = net.minecraft.world.level.block.SoundType.CHAIN.getHitSound();
   public static final SoundEvent CHAIN_PLACE = net.minecraft.world.level.block.SoundType.CHAIN.getPlaceSound();
   public static final SoundEvent COPPER_HIT = net.minecraft.world.level.block.SoundType.COPPER.getHitSound();
   public static final SoundEvent COPPER_PLACE = net.minecraft.world.level.block.SoundType.COPPER.getPlaceSound();
   public static final SoundEvent COPPER_STEP = net.minecraft.world.level.block.SoundType.COPPER.getStepSound();
   public static final SoundEvent GLASS_BREAK = net.minecraft.world.level.block.SoundType.GLASS.getBreakSound();
   public static final SoundEvent HONEY_BLOCK_HIT = net.minecraft.world.level.block.SoundType.HONEY_BLOCK.getHitSound();
   public static final SoundEvent HONEY_BLOCK_STEP = net.minecraft.world.level.block.SoundType.HONEY_BLOCK.getStepSound();
   public static final SoundEvent LANTERN_HIT = net.minecraft.world.level.block.SoundType.LANTERN.getHitSound();
   public static final SoundEvent LANTERN_PLACE = net.minecraft.world.level.block.SoundType.LANTERN.getPlaceSound();
   public static final SoundEvent LANTERN_STEP = net.minecraft.world.level.block.SoundType.LANTERN.getStepSound();
   public static final SoundEvent SAND_STEP = net.minecraft.world.level.block.SoundType.SAND.getStepSound();
   public static final SoundEvent STONE_HIT = net.minecraft.world.level.block.SoundType.STONE.getHitSound();
   public static final SoundEvent WOOD_BREAK = net.minecraft.world.level.block.SoundType.WOOD.getBreakSound();
   public static final SoundEvent WOOD_HIT = net.minecraft.world.level.block.SoundType.WOOD.getHitSound();
   public static final SoundEvent WOOD_PLACE = net.minecraft.world.level.block.SoundType.WOOD.getPlaceSound();
   public static final SoundEvent WOOL_STEP = net.minecraft.world.level.block.SoundType.WOOL.getStepSound();

   private BlockSounds() {
   }

   private static SoundEvent get(Optional<Holder<SoundEvent>> sound) {
      return (SoundEvent)sound.orElseThrow().value();
   }
}
