package com.aura.lamplight.folio.trade;

import com.aura.lamplight.folio.Folio;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.trading.TradeSet;

public final class FolioTrades {

    /**
     * Trade set added to every wandering trader. The set, its trade and its tag live in
     * {@code data/lamplight/}, so the trade remains data-driven while this key is what
     * connects it to the wandering trader entity.
     */
    public static final ResourceKey<TradeSet> WANDERING_TRADER_FOLIO_SCROLL =
        ResourceKey.create(Registries.TRADE_SET, Folio.id("wandering_trader/folio_scroll"));

    private FolioTrades() {}

    public static void initialize() {
        Registry.register(
            BuiltInRegistries.LOOT_FUNCTION_TYPE,
            Folio.id("random_folio_scroll"),
            RandomFolioScrollFunction.MAP_CODEC
        );
    }
}
