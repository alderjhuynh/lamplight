package com.aura.lamplight.ambrosia.stations.impl.client.book;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.joml.Matrix4fc;

public final class SceneText {
   private SceneText() {
   }

   public static void drawInBatch(
      FormattedCharSequence text,
      float x,
      float y,
      int color,
      boolean shadow,
      Matrix4fc matrix,
      SceneBuffers buffers,
      DisplayMode mode,
      int background,
      int light
   ) {
      PoseStack at = new PoseStack();
      at.last().pose().set(matrix);
      buffers.submits().submitText(at, x, y, text, shadow, mode, light, color, background, 0);
   }

   public static void drawInBatch(
      Component text, float x, float y, int color, boolean shadow, Matrix4fc matrix, SceneBuffers buffers, DisplayMode mode, int background, int light
   ) {
      drawInBatch(text.getVisualOrderText(), x, y, color, shadow, matrix, buffers, mode, background, light);
   }

   public static ItemStack[] items(Ingredient ingredient) {
      return ingredient.items().map(ItemStack::new).toArray(ItemStack[]::new);
   }
}
