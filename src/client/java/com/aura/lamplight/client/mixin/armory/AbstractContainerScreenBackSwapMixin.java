package com.aura.lamplight.client.mixin.armory;

import com.aura.lamplight.armory.BackSlot;
import com.aura.lamplight.armory.BackSlotAttachments;
import com.aura.lamplight.armory.BackSlotContainer;
import com.aura.lamplight.armory.BackSlotSwapPayload;
import com.aura.lamplight.armory.client.ArmoryClient;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenBackSwapMixin {
	@Shadow
	protected @Nullable Slot hoveredSlot;

	@Shadow
	@Final
	protected AbstractContainerMenu menu;

	@Inject(method = "checkHotbarKeyPressed", at = @At("HEAD"), cancellable = true)
	private void armory$swapBackSlotOnKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (ArmoryClient.drawSheathKey == null || !ArmoryClient.drawSheathKey.matches(event)) {
			return;
		}
		if ((Object) this instanceof CreativeModeInventoryScreen) {
			return;
		}
		Slot hovered = this.hoveredSlot;
		if (hovered == null || !this.menu.getCarried().isEmpty()) {
			return;
		}
		if (hovered instanceof BackSlot || hovered.container instanceof BackSlotContainer) {
			return;
		}
		if (hovered.index < 0 || hovered.index >= this.menu.slots.size() || this.menu.slots.get(hovered.index) != hovered) {
			return;
		}
		if (!ClientPlayNetworking.canSend(BackSlotSwapPayload.TYPE)) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.player.isSpectator()) {
			return;
		}
		if (!hovered.hasItem() && BackSlotAttachments.getBackStack(minecraft.player).isEmpty()) {
			return;
		}
		ClientPlayNetworking.send(new BackSlotSwapPayload(this.menu.containerId, hovered.index));
		cir.setReturnValue(true);
	}
}
