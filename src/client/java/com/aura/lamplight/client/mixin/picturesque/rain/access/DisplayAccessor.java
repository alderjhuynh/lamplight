package com.aura.lamplight.client.mixin.picturesque.rain.access;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayAccessor {
   @Invoker
   void callSetTransformation(Transformation var1);

   @Invoker
   void callSetTransformationInterpolationDuration(int var1);

   @Invoker
   void callSetTransformationInterpolationDelay(int var1);
}
