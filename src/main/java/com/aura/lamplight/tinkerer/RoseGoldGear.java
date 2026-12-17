package com.aura.lamplight.tinkerer;

import java.util.function.Function;

import com.aura.lamplight.folio.attribute.FolioAttributes;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class RoseGoldGear {
    private RoseGoldGear() {
    }

    private static final double MAX_MANA_PER_PIECE = 10.0D;
    private static final double MANA_REGEN_PER_PIECE = 0.05D;
    private static final double SPELL_DAMAGE_PER_PIECE = 0.03D;

    public static final Item SWORD = item("rose_gold_sword", Item::new,
        new Item.Properties().sword(RoseGoldMaterials.TOOL, 3.0F, -2.4F));
    public static final Item SHOVEL = item("rose_gold_shovel",
        p -> new ShovelItem(RoseGoldMaterials.TOOL, 1.5F, -3.0F, p), new Item.Properties());
    public static final Item PICKAXE = item("rose_gold_pickaxe", Item::new,
        new Item.Properties().pickaxe(RoseGoldMaterials.TOOL, 1.0F, -2.8F));
    public static final Item AXE = item("rose_gold_axe",
        p -> new AxeItem(RoseGoldMaterials.TOOL, 6.0F, -3.0F, p), new Item.Properties());
    public static final Item HOE = item("rose_gold_hoe",
        p -> new HoeItem(RoseGoldMaterials.TOOL, 0.0F, -3.0F, p), new Item.Properties());
    public static final Item SPEAR = item("rose_gold_spear", Item::new,
        new Item.Properties().spear(RoseGoldMaterials.TOOL,
            0.95F, 0.7F, 0.7F, 3.5F, 13.0F, 8.5F, 5.1F, 13.75F, 4.6F));

    public static final Item HELMET = armor("rose_gold_helmet", ArmorType.HELMET);
    public static final Item CHESTPLATE = armor("rose_gold_chestplate", ArmorType.CHESTPLATE);
    public static final Item LEGGINGS = armor("rose_gold_leggings", ArmorType.LEGGINGS);
    public static final Item BOOTS = armor("rose_gold_boots", ArmorType.BOOTS);

    public static final ResourceKey<Block> BLOCK_KEY =
        ResourceKey.create(Registries.BLOCK, Tinkerer.id("rose_gold_block"));

    public static final Block BLOCK = Registry.register(
        BuiltInRegistries.BLOCK,
        BLOCK_KEY,
        new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PINK)
            .requiresCorrectToolForDrops()
            .strength(5.0F, 6.0F)
            .sound(SoundType.METAL)
            .setId(BLOCK_KEY)));

    public static final Item BLOCK_ITEM = item("rose_gold_block",
        p -> new BlockItem(BLOCK, p), new Item.Properties().useBlockDescriptionPrefix());

    private static Item item(final String name, final Function<Item.Properties, Item> factory,
        final Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Tinkerer.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
    }

    private static Item armor(final String name, final ArmorType type) {
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(type.getSlot());
        Identifier id = Tinkerer.id("rose_gold/" + type.getName());
        Item.Properties properties = new Item.Properties()
            .humanoidArmor(RoseGoldMaterials.ARMOR, type)
            .attributes(RoseGoldMaterials.ARMOR.createAttributes(type)
                .withModifierAdded(holder(FolioAttributes.MAX_MANA),
                    new AttributeModifier(id, MAX_MANA_PER_PIECE, AttributeModifier.Operation.ADD_VALUE), slot)
                .withModifierAdded(holder(FolioAttributes.MANA_REGEN),
                    new AttributeModifier(id, MANA_REGEN_PER_PIECE, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot)
                .withModifierAdded(holder(FolioAttributes.SPELL_DAMAGE),
                    new AttributeModifier(id, SPELL_DAMAGE_PER_PIECE, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot));
        return item(name, Item::new, properties);
    }

    private static Holder<Attribute> holder(final Attribute attribute) {
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute);
    }

    private static ResourceKey<CreativeModeTab> tab(final String name) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace(name));
    }

    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(tab("tools_and_utilities")).register(output -> {
            output.accept(SHOVEL);
            output.accept(PICKAXE);
            output.accept(AXE);
            output.accept(HOE);
        });
        CreativeModeTabEvents.modifyOutputEvent(tab("combat")).register(output -> {
            output.accept(SWORD);
            output.accept(SPEAR);
            output.accept(AXE);
            output.accept(HELMET);
            output.accept(CHESTPLATE);
            output.accept(LEGGINGS);
            output.accept(BOOTS);
        });
        CreativeModeTabEvents.modifyOutputEvent(tab("building_blocks"))
            .register(output -> output.accept(BLOCK_ITEM));
        Tinkerer.LOGGER.info("Registered rose gold gear");
    }
}
