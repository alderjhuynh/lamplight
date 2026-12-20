package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.gear.GearTooltip;
import com.aura.lamplight.journeyman.gear.QualityStats;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.apache.commons.lang3.function.TriConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BiConsumer;

@Mixin(ItemStack.class)
public abstract class ItemStackJourneymanMixin {

	@Inject(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V",
		at = @At("TAIL"))
	private void lamplight$qualityModifiersGroup(final EquipmentSlotGroup group,
		final TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display> consumer, final CallbackInfo ci) {
		QualityStats.collect((ItemStack) (Object) this, group, (attribute, modifier) ->
			consumer.accept(attribute, modifier, ItemAttributeModifiers.Display.hidden()));
	}

	@Inject(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V", at = @At("TAIL"))
	private void lamplight$qualityModifiersSlot(final EquipmentSlot slot, final BiConsumer<Holder<Attribute>, AttributeModifier> consumer,
		final CallbackInfo ci) {
		QualityStats.collect((ItemStack) (Object) this, EquipmentSlotGroup.bySlot(slot), consumer);
	}

	@ModifyReturnValue(method = "getMaxDamage", at = @At("RETURN"))
	private int lamplight$qualityDurability(final int original) {
		return QualityStats.adjustMaxDamage((ItemStack) (Object) this, original);
	}

	@ModifyReturnValue(method = "getStyledHoverName", at = @At("RETURN"))
	private Component lamplight$qualityName(final Component original) {
		return GearTooltip.withQualityPrefix((ItemStack) (Object) this, original);
	}
}
