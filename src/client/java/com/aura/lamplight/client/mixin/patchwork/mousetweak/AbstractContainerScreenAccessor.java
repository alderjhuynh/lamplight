package com.aura.lamplight.client.mixin.patchwork.mousetweak;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Set;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {

    @Accessor("isQuickCrafting")
    boolean patchwork$getIsQuickCrafting();

    @Accessor("isQuickCrafting")
    void patchwork$setIsQuickCrafting(boolean value);

    @Accessor("quickCraftingButton")
    int patchwork$getQuickCraftingButton();

    @Accessor("skipNextRelease")
    boolean patchwork$getSkipNextRelease();

    @Accessor("skipNextRelease")
    void patchwork$setSkipNextRelease(boolean value);

    @Accessor("quickCraftSlots")
    Set<Slot> patchwork$getQuickCraftSlots();

    @Invoker("getHoveredSlot")
    Slot patchwork$invokeGetHoveredSlot(double mouseX, double mouseY);

    @Invoker("slotClicked")
    void patchwork$invokeSlotClicked(Slot slot, int slotId, int mouseButton, ContainerInput input);
}
