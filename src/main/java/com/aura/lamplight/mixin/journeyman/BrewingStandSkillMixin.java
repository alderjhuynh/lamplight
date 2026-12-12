package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import com.aura.lamplight.journeyman.workstation.WorkstationUsers;
import com.aura.lamplight.journeyman.xp.XpGovernor;
import com.aura.lamplight.journeyman.xp.XpSource;
import com.aura.lamplight.journeyman.xp.XpTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandSkillMixin {
	@Unique
	private static final ThreadLocal<ItemStack> LAMPLIGHT$INGREDIENT = new ThreadLocal<>();

	@Inject(method = "serverTick", at = @At("HEAD"))
	private static void lamplight$swiftBrewing(final Level level, final BlockPos pos, final BlockState state,
		final BrewingStandBlockEntity entity, final CallbackInfo ci) {
		if (!JourneymanConfig.get().enabled || level.isClientSide()) {
			return;
		}
		BrewingStandAccessor accessor = (BrewingStandAccessor) entity;
		if (accessor.lamplight$getBrewTime() <= 1) {
			return;
		}
		ServerPlayer user = WorkstationUsers.user(entity, level.getServer());
		if (user == null) {
			return;
		}
		double speed = Skills.stat(user, Stat.BREW_SPEED_PCT);
		int extra = (int) Math.floor(speed) + (level.getRandom().nextDouble() < speed - Math.floor(speed) ? 1 : 0);
		if (extra > 0) {
			accessor.lamplight$setBrewTime(Math.max(1, accessor.lamplight$getBrewTime() - extra));
		}
	}

	@Inject(method = "doBrew", at = @At("HEAD"))
	private static void lamplight$beforeBrew(final Level level, final BlockPos pos, final NonNullList<ItemStack> items, final CallbackInfo ci) {
		LAMPLIGHT$INGREDIENT.set(items.get(3).copy());
		if (!JourneymanConfig.get().enabled || level.isClientSide()) {
			return;
		}
		BlockEntity be = level.getBlockEntity(pos);
		ServerPlayer user = be == null ? null : WorkstationUsers.user(be, level.getServer());
		if (user == null) {
			return;
		}
		int potions = 0;
		for (int i = 0; i < 3; i++) {
			if (!items.get(i).isEmpty()) {
				potions++;
			}
		}
		if (potions > 0) {
			SkillManager.award(user, XpSource.BREWING, XpGovernor.Kind.ACTION, "brew", new SkillManager.Spot(user.level(), pos),
				XpTable.BREW_PER_POTION * potions, 1.0);
		}
	}

	@Inject(method = "doBrew", at = @At("RETURN"))
	private static void lamplight$afterBrew(final Level level, final BlockPos pos, final NonNullList<ItemStack> items, final CallbackInfo ci) {
		ItemStack before = LAMPLIGHT$INGREDIENT.get();
		LAMPLIGHT$INGREDIENT.remove();
		if (before == null || before.isEmpty() || !JourneymanConfig.get().enabled || level.isClientSide()) {
			return;
		}
		BlockEntity be = level.getBlockEntity(pos);
		ServerPlayer user = be == null ? null : WorkstationUsers.user(be, level.getServer());
		if (user == null || level.getRandom().nextDouble() >= Skills.stat(user, Stat.BREW_SAVE_INGREDIENT)) {
			return;
		}
		ItemStack slot = items.get(3);
		if (slot.isEmpty()) {
			ItemStack restored = before.copy();
			restored.setCount(1);
			items.set(3, restored);
		} else if (ItemStack.isSameItemSameComponents(slot, before) && slot.getCount() < slot.getMaxStackSize()) {
			slot.grow(1);
		}
	}
}
