package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.trade.FolioTrades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WanderingTrader.class)
public abstract class WanderingTraderTradeMixin {

    @Inject(method = "updateTrades", at = @At("TAIL"))
    private void lamplight$addFolioScrollTrade(final ServerLevel level, final CallbackInfo ci) {
        WanderingTrader self = (WanderingTrader) (Object) this;
        ((AbstractVillagerTradeInvoker) self).lamplight$addOffersFromTradeSet(
            level,
            self.getOffers(),
            FolioTrades.WANDERING_TRADER_FOLIO_SCROLL
        );
    }
}
