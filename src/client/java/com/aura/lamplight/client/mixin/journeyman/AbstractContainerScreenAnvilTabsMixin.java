package com.aura.lamplight.client.mixin.journeyman;

import com.aura.lamplight.journeyman.client.AnvilReforgeTabs;
import com.aura.lamplight.journeyman.gear.ReforgeMenu;
import com.aura.lamplight.journeyman.net.JourneymanPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenAnvilTabsMixin {
	@Shadow
	protected int leftPos;

	@Shadow
	protected int topPos;

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void lamplight$clickAnvilTab(final MouseButtonEvent event, final boolean doubleClick,
	                                     final CallbackInfoReturnable<Boolean> cir) {
		if (!((Object) this instanceof AnvilScreen)) {
			return;
		}
		AbstractContainerMenu menu = ((AbstractContainerScreen<?>) (Object) this).getMenu();
		if (!(menu instanceof ReforgeMenu reforge) || event.button() != 0) {
			return;
		}
		int action = AnvilReforgeTabs.hit(event.x(), event.y(), this.leftPos, this.topPos);
		if (action == AnvilReforgeTabs.ACTION_NONE) {
			return;
		}
		boolean wantReforge = action == AnvilReforgeTabs.ACTION_REFORGE;
		if (wantReforge != reforge.lamplight$isReforge()) {
			ClientPlayNetworking.send(new JourneymanPackets.AnvilMode(wantReforge));
		}
		cir.setReturnValue(true);
	}
}
