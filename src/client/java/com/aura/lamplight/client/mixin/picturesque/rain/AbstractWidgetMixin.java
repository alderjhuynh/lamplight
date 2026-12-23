package com.aura.lamplight.client.mixin.picturesque.rain;

import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import com.aura.lamplight.picturesque.rain.config.gui.AbstractWidgetAccess;

@Mixin(AbstractWidget.class)
public class AbstractWidgetMixin implements AbstractWidgetAccess {
   @Unique
   public int xOffset = 0;

   @Override
   public int rain$getOffset() {
      return this.xOffset;
   }

   @Override
   public void rain$setOffset(int value) {
      this.xOffset = value;
   }
}
