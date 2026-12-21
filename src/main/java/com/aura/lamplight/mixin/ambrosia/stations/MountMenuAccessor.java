package com.aura.lamplight.mixin.ambrosia.stations;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractMountInventoryMenu.class)
public interface MountMenuAccessor {
   @Accessor("mountContainer")
   Container stations$mountContainer();
}
