package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.gear.QualityMastery;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Villager and wandering trader offers are built server-side in VillagerTrade#getOffer; the
 * client only ever decodes finished offers, so stamping here keeps both sides in agreement.
 */
@Mixin(VillagerTrade.class)
public abstract class VillagerTradeQualityMixin {

	@ModifyReturnValue(method = "getOffer", at = @At("RETURN"))
	private @Nullable MerchantOffer lamplight$stampTradeGear(final @Nullable MerchantOffer offer, final LootContext context) {
		JourneymanConfig config = JourneymanConfig.get();
		if (offer != null && config.enabled && config.qualityOnTrades) {
			QualityMastery.stampFound(offer.getResult(), context.getRandom());
		}
		return offer;
	}
}
