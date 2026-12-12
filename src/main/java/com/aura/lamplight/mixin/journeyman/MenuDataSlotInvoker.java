package com.aura.lamplight.mixin.journeyman;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerMenu.class)
public interface MenuDataSlotInvoker {
	@Invoker("addDataSlot")
	DataSlot lamplight$addDataSlot(DataSlot slot);
}
