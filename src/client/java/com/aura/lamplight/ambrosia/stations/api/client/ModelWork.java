package com.aura.lamplight.ambrosia.stations.api.client;

import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record ModelWork(Vector3fc point, String gesture, ItemStack item, float distance, Consumer<Vec3> done) {
   @SuppressWarnings("unused")
   public ModelWork {
      Vector3fc var6 = new Vector3f(point);
      item = item.copy();
   }

   public static ModelWork at(Vector3fc point, String gesture, Consumer<Vec3> done) {
      return new ModelWork(point, gesture, ItemStack.EMPTY, 0.0F, done);
   }

   public ModelWork carrying(ItemStack stack) {
      return new ModelWork(this.point, this.gesture, stack, this.distance, this.done);
   }

   public ModelWork from(float pixels) {
      return new ModelWork(this.point, this.gesture, this.item, pixels, this.done);
   }
}
