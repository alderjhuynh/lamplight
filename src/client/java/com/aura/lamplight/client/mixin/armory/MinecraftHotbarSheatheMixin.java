package com.aura.lamplight.client.mixin.armory;

import com.aura.lamplight.armory.BackSlotAttachments;
import com.aura.lamplight.armory.DrawSheathPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Minecraft.class)
public abstract class MinecraftHotbarSheatheMixin {
	@Redirect(
			method = "handleKeybinds",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"
			)
	)
	private void armory$sheatheOnParkedSlotKey(Inventory inventory, int slot) {
		Player player = inventory.player;
		if (slot == inventory.getSelectedSlot() && BackSlotAttachments.isHolding(player)) {
			BackSlotAttachments.setHolding(player, false);
			if (ClientPlayNetworking.canSend(DrawSheathPayload.TYPE)) {
				ClientPlayNetworking.send(new DrawSheathPayload(false));
			}
			return;
		}
		inventory.setSelectedSlot(slot);
	}
}
