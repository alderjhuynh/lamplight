package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gather.PlantFoods;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.tree.Stat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoodProperties.class)
public abstract class PlantFoodMixin {
	@Unique
	private static final ThreadLocal<Double> LAMPLIGHT$PLANT_BONUS = new ThreadLocal<>();

	@Inject(method = "onConsume", at = @At("HEAD"))
	private void lamplight$stash(final Level level, final LivingEntity eater, final ItemStack stack, final Consumable consumable,
		final CallbackInfo ci) {
		double bonus = 0.0;
		if (eater instanceof ServerPlayer player && JourneymanConfig.get().enabled && PlantFoods.isPlantBased(stack)) {
			bonus = Skills.stat(player, Stat.PLANT_FOOD_NUTRITION_PCT);
		}
		LAMPLIGHT$PLANT_BONUS.set(bonus);
	}

	@ModifyArg(method = "onConsume", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/food/FoodProperties;)V"))
	private FoodProperties lamplight$nourish(final FoodProperties props) {
		Double bonus = LAMPLIGHT$PLANT_BONUS.get();
		if (bonus == null || bonus <= 0.0) {
			return props;
		}
		return new FoodProperties(props.nutrition() + Math.max(1, (int) Math.round(props.nutrition() * bonus)),
			(float) (props.saturation() * (1.0 + bonus)), props.canAlwaysEat());
	}

	@Inject(method = "onConsume", at = @At("RETURN"))
	private void lamplight$clear(final Level level, final LivingEntity eater, final ItemStack stack, final Consumable consumable,
		final CallbackInfo ci) {
		LAMPLIGHT$PLANT_BONUS.remove();
	}
}
