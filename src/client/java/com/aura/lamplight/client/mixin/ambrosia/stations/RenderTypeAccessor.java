package com.aura.lamplight.client.mixin.ambrosia.stations;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderType.class)
public interface RenderTypeAccessor {
   @Invoker("create")
   static RenderType stations$create(String name, RenderSetup setup) {
      throw new AssertionError();
   }
}
