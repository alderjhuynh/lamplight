package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.Refinement;
import com.aura.lamplight.journeyman.gear.ReforgeMenu;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.xp.XpGovernor;
import com.aura.lamplight.journeyman.xp.XpSource;
import com.aura.lamplight.journeyman.xp.XpTable;
import com.aura.lamplight.mixin.arcanum.ItemCombinerMenuAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AnvilMenu.class, priority = 500)
public abstract class AnvilMenuReforgeMixin implements ReforgeMenu {
	@Shadow
	@Final
	private DataSlot cost;
	@Shadow
	public abstract void createResult();

	@Unique
	private DataSlot lamplight$mode;
	@Unique
	private DataSlot lamplight$materials;
	@Unique
	private DataSlot lamplight$status;

	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
	private void lamplight$addReforgeSlots(final int id, final Inventory inventory, final ContainerLevelAccess access, final CallbackInfo ci) {
		MenuDataSlotInvoker invoker = (MenuDataSlotInvoker) (Object) this;
		this.lamplight$mode = invoker.lamplight$addDataSlot(DataSlot.standalone());
		this.lamplight$materials = invoker.lamplight$addDataSlot(DataSlot.standalone());
		this.lamplight$status = invoker.lamplight$addDataSlot(DataSlot.standalone());
	}

	@Override
	public boolean lamplight$isReforge() {
		return this.lamplight$mode != null && this.lamplight$mode.get() == 1;
	}

	@Override
	public void lamplight$setReforge(final boolean reforge) {
		if (this.lamplight$mode == null || this.lamplight$isReforge() == reforge) {
			return;
		}
		this.lamplight$mode.set(reforge ? 1 : 0);
		this.createResult();
	}

	@Override
	public int lamplight$reforgeCost() {
		return this.lamplight$materials == null ? 0 : this.lamplight$materials.get();
	}

	@Override
	public int lamplight$reforgeStatus() {
		return this.lamplight$status == null ? 0 : this.lamplight$status.get();
	}

	@Unique
	private Refinement.Preview lamplight$preview() {
		ItemCombinerMenuAccessor inputs = (ItemCombinerMenuAccessor) (Object) this;
		Player player = ((ItemCombinerPlayerAccessor) (Object) this).lamplight$getPlayer();
		Container slots = inputs.arcanum$getInputSlots();
		return Refinement.preview(player, slots.getItem(0), slots.getItem(1));
	}

	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void lamplight$createReforgeResult(final CallbackInfo ci) {
		if (!this.lamplight$isReforge() || !JourneymanConfig.get().enabled) {
			return;
		}
		Refinement.Preview preview = this.lamplight$preview();
		this.lamplight$materials.set(preview.materialCost());
		this.lamplight$status.set(preview.status().ordinal());
		this.cost.set(0);
		((ItemCombinerMenuAccessor) (Object) this).arcanum$getResultSlots().setItem(0, preview.result());
		((AbstractContainerMenu) (Object) this).broadcastChanges();
		ci.cancel();
	}

	@Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
	private void lamplight$mayPickReforge(final Player player, final boolean hasItem, final CallbackInfoReturnable<Boolean> cir) {
		if (this.lamplight$isReforge() && JourneymanConfig.get().enabled) {
			cir.setReturnValue(hasItem && this.lamplight$preview().ready()
				&& (player.hasInfiniteMaterials() || player.experienceLevel >= JourneymanConfig.get().refineXpLevels));
		}
	}

	@Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
	private void lamplight$takeReforge(final Player player, final ItemStack carried, final CallbackInfo ci) {
		if (!JourneymanConfig.get().enabled) {
			return;
		}
		if (!this.lamplight$isReforge()) {
			if (player instanceof ServerPlayer sp) {
				int levels = this.cost.get();
				SkillManager.award(sp, XpSource.ANVIL, XpGovernor.Kind.ACTION, "anvil", null, XpTable.anvil(levels), 1.0);
			}
			return;
		}
		Refinement.Preview preview = this.lamplight$preview();
		if (!preview.ready()) {
			ci.cancel();
			return;
		}
		Container slots = ((ItemCombinerMenuAccessor) (Object) this).arcanum$getInputSlots();
		ItemStack material = slots.getItem(1);
		if (material.getCount() > preview.materialCost()) {
			material.shrink(preview.materialCost());
			slots.setItem(1, material);
		} else {
			slots.setItem(1, ItemStack.EMPTY);
		}
		slots.setItem(0, ItemStack.EMPTY);
		if (!player.hasInfiniteMaterials() && JourneymanConfig.get().refineXpLevels > 0) {
			player.giveExperienceLevels(-JourneymanConfig.get().refineXpLevels);
		}
		ContainerLevelAccess access = ((ItemCombinerPlayerAccessor) (Object) this).lamplight$getAccess();
		access.execute((level, pos) -> lamplight$wearAnvil(player, level, pos));
		if (player instanceof ServerPlayer sp) {
			int tier = Refinement.currentTier(preview.result()).ordinal();
			SkillManager.award(sp, XpSource.SMITHING, XpGovernor.Kind.ACTION, "reforge", null, 6.0 + 4.0 * tier, 1.0);
		}
		ci.cancel();
	}

	@Unique
	private static void lamplight$wearAnvil(final Player player, final net.minecraft.world.level.Level level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!player.hasInfiniteMaterials() && state.is(BlockTags.ANVIL) && player.getRandom().nextFloat() < 0.12F) {
			BlockState damaged = AnvilBlock.damage(state);
			if (damaged == null) {
				level.removeBlock(pos, false);
				level.levelEvent(1029, pos, 0);
			} else {
				level.setBlock(pos, damaged, 2);
				level.levelEvent(1030, pos, 0);
			}
		} else {
			level.levelEvent(1030, pos, 0);
		}
	}
}
