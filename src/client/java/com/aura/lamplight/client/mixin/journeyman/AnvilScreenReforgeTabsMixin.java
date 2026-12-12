package com.aura.lamplight.client.mixin.journeyman;

import com.aura.lamplight.journeyman.client.AnvilReforgeTabs;
import com.aura.lamplight.journeyman.client.JourneymanSprites;
import com.aura.lamplight.journeyman.gear.ReforgeMenu;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilScreen.class)
public abstract class AnvilScreenReforgeTabsMixin extends AbstractContainerScreen<AnvilMenu> {
	@Unique
	private static final Identifier LAMPLIGHT$ANVIL_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/anvil.png");

	@Shadow
	private EditBox name;

	protected AnvilScreenReforgeTabsMixin(final AnvilMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
	}

	@Unique
	private boolean lamplight$reforge() {
		return this.menu instanceof ReforgeMenu reforge && reforge.lamplight$isReforge();
	}

	@Unique
	private void lamplight$syncMode() {
		boolean reforge = this.lamplight$reforge();
		if (this.name != null) {
			this.name.setVisible(!reforge);
			this.name.setEditable(!reforge && this.menu.getSlot(0).hasItem());
		}
		((ItemCombinerScreenAccessor) this).lamplight$setMenuResource(
			reforge ? JourneymanSprites.REFORGE_SCREEN : LAMPLIGHT$ANVIL_TEXTURE);
		AnvilReforgeTabs.placeSlots(this.menu, reforge);
	}

	@Inject(method = "extractBackground", at = @At("HEAD"))
	private void lamplight$syncBeforeBackground(final GuiGraphicsExtractor gfx, final int mouseX, final int mouseY, final float delta,
	                                            final CallbackInfo ci) {
		this.lamplight$syncMode();
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void lamplight$drawTabs(final GuiGraphicsExtractor gfx, final int mouseX, final int mouseY, final float delta,
	                                final CallbackInfo ci) {
		if (this.menu instanceof ReforgeMenu reforge) {
			AnvilReforgeTabs.extract(gfx, this.font, this.leftPos, this.topPos, reforge.lamplight$isReforge(), mouseX, mouseY);
		}
	}

	@WrapOperation(
		method = "extractBackground",
		at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void lamplight$skipNameFieldSprite(final GuiGraphicsExtractor gfx, final RenderPipeline pipeline, final Identifier sprite,
	                                           final int x, final int y, final int width, final int height, final Operation<Void> original) {
		if (!this.lamplight$reforge()) {
			original.call(gfx, pipeline, sprite, x, y, width, height);
		}
	}

	@Inject(method = "extractErrorIcon", at = @At("HEAD"), cancellable = true)
	private void lamplight$noErrorIcon(final GuiGraphicsExtractor gfx, final int xo, final int yo, final CallbackInfo ci) {
		if (this.lamplight$reforge()) {
			ci.cancel();
		}
	}

	@Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
	private void lamplight$reforgeLabels(final GuiGraphicsExtractor gfx, final int mouseX, final int mouseY, final CallbackInfo ci) {
		if (this.menu instanceof ReforgeMenu reforge && reforge.lamplight$isReforge()) {
			AnvilReforgeTabs.labels(gfx, this.font, reforge, this.playerInventoryTitle);
			ci.cancel();
		}
	}

	@Inject(method = "containerTick", at = @At("TAIL"))
	private void lamplight$tickMode(final CallbackInfo ci) {
		this.lamplight$syncMode();
	}

	@Inject(method = "resize", at = @At("TAIL"))
	private void lamplight$resizeMode(final int width, final int height, final CallbackInfo ci) {
		this.lamplight$syncMode();
	}
}
