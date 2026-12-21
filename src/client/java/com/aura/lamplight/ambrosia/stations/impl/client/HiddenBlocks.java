package com.aura.lamplight.ambrosia.stations.impl.client;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class HiddenBlocks {
   private static final Set<BlockPos> HIDDEN = ConcurrentHashMap.newKeySet();
   private static volatile LongOpenHashSet hiddenPacked = new LongOpenHashSet();
   private static final Map<BlockPos, HiddenBlocks.Showing> SHOWING = new ConcurrentHashMap<>();
   private static final int FRAMES_AFTER_BUILT = 2;
   private static final int MOST_FRAMES = 30;
   private static volatile int changes;

   private HiddenBlocks() {
   }

   public static int changes() {
      return changes;
   }

   public static boolean isHidden(BlockPos pos) {
      LongOpenHashSet packed = hiddenPacked;
      return !packed.isEmpty() && packed.contains(pos.asLong());
   }

   public static boolean isStoodIn(BlockPos pos) {
      return isHidden(pos) || !SHOWING.isEmpty() && SHOWING.containsKey(pos);
   }

   public static void built(BlockPos pos) {
      if (!SHOWING.isEmpty()) {
         HiddenBlocks.Showing showing = SHOWING.get(pos);
         if (showing != null) {
            showing.built = true;
         }
      }
   }

   public static void built(int x, int y, int z) {
      if (!SHOWING.isEmpty()) {
         for (Entry<BlockPos, HiddenBlocks.Showing> entry : SHOWING.entrySet()) {
            BlockPos pos = entry.getKey();
            if (pos.getX() == x && pos.getY() == y && pos.getZ() == z) {
               entry.getValue().built = true;
            }
         }
      }
   }

   public static void frame() {
      if (!SHOWING.isEmpty()) {
         SHOWING.values().removeIf(showing -> {
            showing.frames++;
            if (showing.built) {
               showing.sinceBuilt++;
            }

            return showing.sinceBuilt > 2 || showing.frames > 30;
         });
      }
   }

   public static boolean isHidden(int x, int y, int z) {
      LongOpenHashSet packed = hiddenPacked;
      return !packed.isEmpty() && packed.contains(BlockPos.asLong(x, y, z));
   }

   static void sync(Set<BlockPos> wanted) {
      if (!HIDDEN.equals(wanted)) {
         Set<BlockPos> changed = new HashSet<>(HIDDEN);
         changed.addAll(wanted);
         changed.removeIf(posx -> HIDDEN.contains(posx) && wanted.contains(posx));

         for (BlockPos pos : changed) {
            if (wanted.contains(pos)) {
               SHOWING.remove(pos);
            } else {
               SHOWING.put(pos, new HiddenBlocks.Showing());
            }
         }

         HIDDEN.retainAll(wanted);
         HIDDEN.addAll(wanted);
         LongOpenHashSet packed = new LongOpenHashSet(wanted.size());
         wanted.forEach(posx -> packed.add(posx.asLong()));
         hiddenPacked = packed;
         changes++;
         Minecraft minecraft = Minecraft.getInstance();

         for (BlockPos pos : changed) {
            if (minecraft.level != null) {
               BlockState state = minecraft.level.getBlockState(pos);
               minecraft.level.sendBlockUpdated(pos, state, state, 8);
            }
         }
      }
   }

   private static final class Showing {
      private volatile boolean built;
      private int frames;
      private int sinceBuilt;
   }
}
