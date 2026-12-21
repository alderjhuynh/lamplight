package com.aura.lamplight.ambrosia.stations.api.client.book;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public interface PageCanvas {
   float width();

   float height();

   float left();

   float middle();

   boolean leftPage();

   boolean live();

   float time();

   int ink();

   void rect(float var1, float var2, float var3, float var4, int var5, int var6);

   void outline(float var1, float var2, float var3, float var4, int var5, int var6);

   void image(
      Identifier var1,
      int var2,
      int var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      int var12,
      int var13
   );

   void link(float var1, float var2, float var3, float var4, Object var5);

   void item(ItemStack var1, float var2, float var3, float var4);

   void silhouette(ItemStack var1, float var2, float var3, float var4, int var5);

   float text(Component var1, float var2, float var3, float var4);

   float centred(Component var1, float var2, float var3);

   float wrapped(Component var1, float var2, float var3, float var4, float var5, int var6);

   float measure(Component var1, float var2);

   boolean hovered(float var1, float var2, float var3, float var4);

   void tooltip(float var1, float var2, float var3, float var4, List<Component> var5);

   void tooltip(float var1, float var2, float var3, float var4, ItemStack var5);
}
