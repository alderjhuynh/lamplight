package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.Folio;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class WarlockItems {
    private WarlockItems() {}

    public static final DataComponentType<IdolInfo> IDOL_INFO = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, Folio.id("idol_info"),
        DataComponentType.<IdolInfo>builder()
            .persistent(IdolInfo.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(IdolInfo.CODEC))
            .build());

    public static final Item TARNISHED_IDOL = register("tarnished_idol", TarnishedIdolItem::new,
        new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final Item BOUND_IDOL = register("bound_idol", IdolItem::new,
        new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant());

    private static Item register(final String name, final Function<Item.Properties, Item> factory,
                                 final Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Folio.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
    }

    public static void initialize() {
        Folio.LOGGER.info("Registered warlock idols");
    }
}
