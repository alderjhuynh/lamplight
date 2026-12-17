package com.aura.lamplight.tinkerer;

import java.util.Map;

import com.aura.lamplight.Lamplight;
import com.google.common.collect.Maps;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

public final class RoseGoldMaterials {
    private RoseGoldMaterials() {
    }

    public static final TagKey<Item> TOOL_REPAIR =
        TagKey.create(Registries.ITEM, Lamplight.id("rose_gold_tool_materials"));
    public static final TagKey<Item> ARMOR_REPAIR =
        TagKey.create(Registries.ITEM, Lamplight.id("repairs_rose_gold_armor"));

    public static final ResourceKey<EquipmentAsset> ASSET =
        ResourceKey.create(EquipmentAssets.ROOT_ID, Lamplight.id("rose_gold"));

    public static final ToolMaterial TOOL = new ToolMaterial(
        BlockTags.INCORRECT_FOR_IRON_TOOL, 250, 13.0F, 0.0F, 25, TOOL_REPAIR);

    public static final ArmorMaterial ARMOR = new ArmorMaterial(
        24,
        Maps.newEnumMap(Map.of(
            ArmorType.HELMET, 3,
            ArmorType.CHESTPLATE, 6,
            ArmorType.LEGGINGS, 5,
            ArmorType.BOOTS, 2,
            ArmorType.BODY, 9)),
        25,
        SoundEvents.ARMOR_EQUIP_GOLD,
        1.0F,
        0.0F,
        ARMOR_REPAIR,
        ASSET);
}
