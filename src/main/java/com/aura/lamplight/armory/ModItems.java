package com.aura.lamplight.armory;

import com.aura.lamplight.tinkerer.RoseGoldMaterials;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class ModItems {
	private ModItems() {
	}

	private static void addScytheAttributes(DefaultItemComponentEvents.ModifyContext context, Item scythe) {
		context.modify(scythe, builder -> {
			ItemAttributeModifiers existing = builder.getOrDefault(
					DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
			builder.set(DataComponents.ATTRIBUTE_MODIFIERS, existing
					.withModifierAdded(
							Attributes.ENTITY_INTERACTION_RANGE,
							new AttributeModifier(Armory.id("scythe_reach"), 1.0D,
									AttributeModifier.Operation.ADD_VALUE),
							EquipmentSlotGroup.MAINHAND)
					.withModifierAdded(
							Attributes.SWEEPING_DAMAGE_RATIO,
							new AttributeModifier(Armory.id("scythe_sweep"), 1.0D,
									AttributeModifier.Operation.ADD_VALUE),
							EquipmentSlotGroup.MAINHAND));
		});
	}

	private static void addRapierAttributes(DefaultItemComponentEvents.ModifyContext context, Item rapier) {
		context.modify(rapier, builder -> {
			ItemAttributeModifiers existing = builder.getOrDefault(
					DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
			builder.set(DataComponents.ATTRIBUTE_MODIFIERS, existing
					.withModifierAdded(
							Attributes.ENTITY_INTERACTION_RANGE,
							new AttributeModifier(Armory.id("rapier_reach"), 0.5D,
									AttributeModifier.Operation.ADD_VALUE),
							EquipmentSlotGroup.MAINHAND));
		});
	}

	private static void addTwoHanded(DefaultItemComponentEvents.ModifyContext context, Item item) {
		context.modify(item, builder -> {
			builder.set(ModDataComponents.TWO_HANDED, true);
		});
	}

	private static void addDualWielded(DefaultItemComponentEvents.ModifyContext context, Item item) {
		context.modify(item, builder -> builder.set(ModDataComponents.DUAL_WIELDED, true));
	}

	private static void addGreatswordBlocking(DefaultItemComponentEvents.ModifyContext context, Item greatsword) {
		GreatswordItem.addBlockingComponent(context, greatsword);
	}

	public static final ResourceKey<Item> NETHERITE_DAGGER_KEY =
        ResourceKey.create(Registries.ITEM, Armory.id("netherite_dagger"));

	public static final Item NETHERITE_DAGGER = Registry.register(
			BuiltInRegistries.ITEM,
			NETHERITE_DAGGER_KEY,
			new DaggerItem(ToolMaterial.NETHERITE, 1.0F, -2.0F, new Item.Properties().setId(NETHERITE_DAGGER_KEY))
	);

	public static final ResourceKey<Item> DIAMOND_DAGGER_KEY =
            ResourceKey.create(Registries.ITEM, Armory.id("diamond_dagger"));

	public static final Item DIAMOND_DAGGER = Registry.register(
			BuiltInRegistries.ITEM,
			DIAMOND_DAGGER_KEY,
			new DaggerItem(ToolMaterial.DIAMOND, 1.0F, -2.0F, new Item.Properties().setId(DIAMOND_DAGGER_KEY))
	);

	public static final ResourceKey<Item> IRON_DAGGER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("iron_dagger"));

	public static final Item IRON_DAGGER = Registry.register(
			BuiltInRegistries.ITEM,
			IRON_DAGGER_KEY,
			new DaggerItem(ToolMaterial.IRON, 1.0F, -2.0F, new Item.Properties().setId(IRON_DAGGER_KEY))
	);

	public static final ResourceKey<Item> GOLDEN_DAGGER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("golden_dagger"));

	public static final Item GOLDEN_DAGGER = Registry.register(
			BuiltInRegistries.ITEM,
			GOLDEN_DAGGER_KEY,
			new DaggerItem(ToolMaterial.GOLD, 1.0F, -2.0F, new Item.Properties().setId(GOLDEN_DAGGER_KEY))
	);

	public static final ResourceKey<Item> COPPER_DAGGER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("copper_dagger"));

	public static final Item COPPER_DAGGER = Registry.register(
			BuiltInRegistries.ITEM,
			COPPER_DAGGER_KEY,
			new DaggerItem(ToolMaterial.COPPER, 1.0F, -2.0F, new Item.Properties().setId(COPPER_DAGGER_KEY))
	);

	public static final ResourceKey<Item> STONE_DAGGER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("stone_dagger"));

	public static final Item STONE_DAGGER = Registry.register(
			BuiltInRegistries.ITEM,
			STONE_DAGGER_KEY,
			new DaggerItem(ToolMaterial.STONE, 1.0F, -2.0F, new Item.Properties().setId(STONE_DAGGER_KEY))
	);

	public static final ResourceKey<Item> WOODEN_DAGGER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("wooden_dagger"));

	public static final Item WOODEN_DAGGER = Registry.register(
			BuiltInRegistries.ITEM,
			WOODEN_DAGGER_KEY,
			new DaggerItem(ToolMaterial.WOOD, 1.0F, -2.0F, new Item.Properties().setId(WOODEN_DAGGER_KEY))
	);

	public static final ResourceKey<Item> IRON_KATANA_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("iron_katana"));

	public static final Item IRON_KATANA = Registry.register(
			BuiltInRegistries.ITEM,
			IRON_KATANA_KEY,
			new Item(new Item.Properties().sword(ToolMaterial.IRON, 3.0F, -3.0F).setId(IRON_KATANA_KEY)));

	public static final ResourceKey<Item> NETHERITE_GREATSWORD_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("netherite_greatsword"));
	public static final Item NETHERITE_GREATSWORD = Registry.register(
			BuiltInRegistries.ITEM,
			NETHERITE_GREATSWORD_KEY, 
			new GreatswordItem(ToolMaterial.NETHERITE, 5.0F, -3.3F, new Item.Properties().setId(NETHERITE_GREATSWORD_KEY)));
	

	public static final ResourceKey<Item> WOODEN_GREATSWORD_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("wooden_greatsword"));
	public static final Item WOODEN_GREATSWORD = Registry.register(
			BuiltInRegistries.ITEM,
			WOODEN_GREATSWORD_KEY,
			new GreatswordItem(ToolMaterial.WOOD, 4.0F, -3.3F, new Item.Properties().setId(WOODEN_GREATSWORD_KEY)));

	public static final ResourceKey<Item> STONE_GREATSWORD_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("stone_greatsword"));
	public static final Item STONE_GREATSWORD = Registry.register(
			BuiltInRegistries.ITEM,
			STONE_GREATSWORD_KEY,
			new GreatswordItem(ToolMaterial.STONE, 4.0F, -3.3F, new Item.Properties().setId(STONE_GREATSWORD_KEY)));

	public static final ResourceKey<Item> COPPER_GREATSWORD_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("copper_greatsword"));
	public static final Item COPPER_GREATSWORD = Registry.register(
			BuiltInRegistries.ITEM,
			COPPER_GREATSWORD_KEY,
			new GreatswordItem(ToolMaterial.COPPER, 4.0F, -3.3F, new Item.Properties().setId(COPPER_GREATSWORD_KEY)));
        // Flame Strike deals indirect magic with the caster as both direct and causing entity.
	public static final ResourceKey<Item> IRON_GREATSWORD_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("iron_greatsword"));
	public static final Item IRON_GREATSWORD = Registry.register(
			BuiltInRegistries.ITEM,
			IRON_GREATSWORD_KEY,
			new GreatswordItem(ToolMaterial.IRON, 5.0F, -3.3F, new Item.Properties().setId(IRON_GREATSWORD_KEY)));

	public static final ResourceKey<Item> GOLDEN_GREATSWORD_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("golden_greatsword"));
	public static final Item GOLDEN_GREATSWORD = Registry.register(
			BuiltInRegistries.ITEM,
			GOLDEN_GREATSWORD_KEY,
			new GreatswordItem(ToolMaterial.GOLD, 4.0F, -3.3F, new Item.Properties().setId(GOLDEN_GREATSWORD_KEY)));

	public static final ResourceKey<Item> DIAMOND_GREATSWORD_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("diamond_greatsword"));
	public static final Item DIAMOND_GREATSWORD = Registry.register(
			BuiltInRegistries.ITEM,
			DIAMOND_GREATSWORD_KEY,
			new GreatswordItem(ToolMaterial.DIAMOND, 5.0F, -3.3F, new Item.Properties().setId(DIAMOND_GREATSWORD_KEY)));

	public static final ResourceKey<Item> WOODEN_SCYTHE_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("wooden_scythe"));
	public static final Item WOODEN_SCYTHE = Registry.register(
			BuiltInRegistries.ITEM,
			WOODEN_SCYTHE_KEY,
			new ScytheItem(ToolMaterial.WOOD, 4.0F, -3.0F, new Item.Properties().setId(WOODEN_SCYTHE_KEY)));

	public static final ResourceKey<Item> STONE_SCYTHE_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("stone_scythe"));
	public static final Item STONE_SCYTHE = Registry.register(
			BuiltInRegistries.ITEM,
			STONE_SCYTHE_KEY,
			new ScytheItem(ToolMaterial.STONE, 4.0F, -3.0F, new Item.Properties().setId(STONE_SCYTHE_KEY)));

	public static final ResourceKey<Item> COPPER_SCYTHE_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("copper_scythe"));
	public static final Item COPPER_SCYTHE = Registry.register(
			BuiltInRegistries.ITEM,
			COPPER_SCYTHE_KEY,
			new ScytheItem(ToolMaterial.COPPER, 4.0F, -3.0F, new Item.Properties().setId(COPPER_SCYTHE_KEY)));

	public static final ResourceKey<Item> IRON_SCYTHE_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("iron_scythe"));
	public static final Item IRON_SCYTHE = Registry.register(
			BuiltInRegistries.ITEM,
			IRON_SCYTHE_KEY,
			new ScytheItem(ToolMaterial.IRON, 4.0F, -3.0F, new Item.Properties().setId(IRON_SCYTHE_KEY)));

	public static final ResourceKey<Item> GOLDEN_SCYTHE_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("golden_scythe"));
	public static final Item GOLDEN_SCYTHE = Registry.register(
			BuiltInRegistries.ITEM,
			GOLDEN_SCYTHE_KEY,
			new ScytheItem(ToolMaterial.GOLD, 4.0F, -3.0F, new Item.Properties().setId(GOLDEN_SCYTHE_KEY)));

	public static final ResourceKey<Item> DIAMOND_SCYTHE_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("diamond_scythe"));
	public static final Item DIAMOND_SCYTHE = Registry.register(
			BuiltInRegistries.ITEM,
			DIAMOND_SCYTHE_KEY,
			new ScytheItem(ToolMaterial.DIAMOND, 4.0F, -3.0F, new Item.Properties().setId(DIAMOND_SCYTHE_KEY)));

	public static final ResourceKey<Item> NETHERITE_SCYTHE_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("netherite_scythe"));
	public static final Item NETHERITE_SCYTHE = Registry.register(
			BuiltInRegistries.ITEM,
			NETHERITE_SCYTHE_KEY,
			new ScytheItem(ToolMaterial.NETHERITE, 5.0F, -3.0F,
					new Item.Properties().fireResistant().setId(NETHERITE_SCYTHE_KEY)));

	private static final float CHAKRAM_DAMAGE = 1.0F;
	private static final float CHAKRAM_SPEED = -2.4F;

	public static final ResourceKey<Item> WOODEN_CHAKRAM_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("wooden_chakram"));
	public static final Item WOODEN_CHAKRAM = Registry.register(
			BuiltInRegistries.ITEM,
			WOODEN_CHAKRAM_KEY,
			new ChakramItem(ToolMaterial.WOOD, CHAKRAM_DAMAGE, CHAKRAM_SPEED,
					new Item.Properties().setId(WOODEN_CHAKRAM_KEY)));

	public static final ResourceKey<Item> STONE_CHAKRAM_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("stone_chakram"));
	public static final Item STONE_CHAKRAM = Registry.register(
			BuiltInRegistries.ITEM,
			STONE_CHAKRAM_KEY,
			new ChakramItem(ToolMaterial.STONE, CHAKRAM_DAMAGE, CHAKRAM_SPEED,
					new Item.Properties().setId(STONE_CHAKRAM_KEY)));

	public static final ResourceKey<Item> COPPER_CHAKRAM_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("copper_chakram"));
	public static final Item COPPER_CHAKRAM = Registry.register(
			BuiltInRegistries.ITEM,
			COPPER_CHAKRAM_KEY,
			new ChakramItem(ToolMaterial.COPPER, CHAKRAM_DAMAGE, CHAKRAM_SPEED,
					new Item.Properties().setId(COPPER_CHAKRAM_KEY)));

	public static final ResourceKey<Item> IRON_CHAKRAM_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("iron_chakram"));
	public static final Item IRON_CHAKRAM = Registry.register(
			BuiltInRegistries.ITEM,
			IRON_CHAKRAM_KEY,
			new ChakramItem(ToolMaterial.IRON, CHAKRAM_DAMAGE, CHAKRAM_SPEED,
					new Item.Properties().setId(IRON_CHAKRAM_KEY)));

	public static final ResourceKey<Item> GOLDEN_CHAKRAM_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("golden_chakram"));
	public static final Item GOLDEN_CHAKRAM = Registry.register(
			BuiltInRegistries.ITEM,
			GOLDEN_CHAKRAM_KEY,
			new ChakramItem(ToolMaterial.GOLD, CHAKRAM_DAMAGE, CHAKRAM_SPEED,
					new Item.Properties().setId(GOLDEN_CHAKRAM_KEY)));

	public static final ResourceKey<Item> DIAMOND_CHAKRAM_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("diamond_chakram"));
	public static final Item DIAMOND_CHAKRAM = Registry.register(
			BuiltInRegistries.ITEM,
			DIAMOND_CHAKRAM_KEY,
			new ChakramItem(ToolMaterial.DIAMOND, CHAKRAM_DAMAGE, CHAKRAM_SPEED,
					new Item.Properties().setId(DIAMOND_CHAKRAM_KEY)));

	public static final ResourceKey<Item> NETHERITE_CHAKRAM_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("netherite_chakram"));
	public static final Item NETHERITE_CHAKRAM = Registry.register(
			BuiltInRegistries.ITEM,
			NETHERITE_CHAKRAM_KEY,
			new ChakramItem(ToolMaterial.NETHERITE, CHAKRAM_DAMAGE, CHAKRAM_SPEED,
					new Item.Properties().fireResistant().setId(NETHERITE_CHAKRAM_KEY)));

	private static final float RAPIER_DAMAGE = 2.0F;
	private static final float RAPIER_SPEED = -2.2F;

	public static final ResourceKey<Item> WOODEN_RAPIER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("wooden_rapier"));
	public static final Item WOODEN_RAPIER = Registry.register(
			BuiltInRegistries.ITEM,
			WOODEN_RAPIER_KEY,
			new RapierItem(ToolMaterial.WOOD, RAPIER_DAMAGE, RAPIER_SPEED,
					new Item.Properties().setId(WOODEN_RAPIER_KEY)));

	public static final ResourceKey<Item> STONE_RAPIER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("stone_rapier"));
	public static final Item STONE_RAPIER = Registry.register(
			BuiltInRegistries.ITEM,
			STONE_RAPIER_KEY,
			new RapierItem(ToolMaterial.STONE, RAPIER_DAMAGE, RAPIER_SPEED,
					new Item.Properties().setId(STONE_RAPIER_KEY)));

	public static final ResourceKey<Item> COPPER_RAPIER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("copper_rapier"));
	public static final Item COPPER_RAPIER = Registry.register(
			BuiltInRegistries.ITEM,
			COPPER_RAPIER_KEY,
			new RapierItem(ToolMaterial.COPPER, RAPIER_DAMAGE, RAPIER_SPEED,
					new Item.Properties().setId(COPPER_RAPIER_KEY)));

	public static final ResourceKey<Item> IRON_RAPIER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("iron_rapier"));
	public static final Item IRON_RAPIER = Registry.register(
			BuiltInRegistries.ITEM,
			IRON_RAPIER_KEY,
			new RapierItem(ToolMaterial.IRON, RAPIER_DAMAGE, RAPIER_SPEED,
					new Item.Properties().setId(IRON_RAPIER_KEY)));

	public static final ResourceKey<Item> GOLDEN_RAPIER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("golden_rapier"));
	public static final Item GOLDEN_RAPIER = Registry.register(
			BuiltInRegistries.ITEM,
			GOLDEN_RAPIER_KEY,
			new RapierItem(ToolMaterial.GOLD, RAPIER_DAMAGE, RAPIER_SPEED,
					new Item.Properties().setId(GOLDEN_RAPIER_KEY)));

	public static final ResourceKey<Item> DIAMOND_RAPIER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("diamond_rapier"));
	public static final Item DIAMOND_RAPIER = Registry.register(
			BuiltInRegistries.ITEM,
			DIAMOND_RAPIER_KEY,
			new RapierItem(ToolMaterial.DIAMOND, RAPIER_DAMAGE, RAPIER_SPEED,
					new Item.Properties().setId(DIAMOND_RAPIER_KEY)));

	public static final ResourceKey<Item> NETHERITE_RAPIER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("netherite_rapier"));
	public static final Item NETHERITE_RAPIER = Registry.register(
			BuiltInRegistries.ITEM,
			NETHERITE_RAPIER_KEY,
			new RapierItem(ToolMaterial.NETHERITE, RAPIER_DAMAGE, RAPIER_SPEED,
					new Item.Properties().fireResistant().setId(NETHERITE_RAPIER_KEY)));

	public static final ResourceKey<Item> ROSE_GOLD_DAGGER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("rose_gold_dagger"));
	public static final Item ROSE_GOLD_DAGGER = Registry.register(
			BuiltInRegistries.ITEM,
			ROSE_GOLD_DAGGER_KEY,
			new DaggerItem(RoseGoldMaterials.TOOL, 1.0F, -2.0F,
					new Item.Properties().setId(ROSE_GOLD_DAGGER_KEY)));

	public static final ResourceKey<Item> ROSE_GOLD_GREATSWORD_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("rose_gold_greatsword"));
	public static final Item ROSE_GOLD_GREATSWORD = Registry.register(
			BuiltInRegistries.ITEM,
			ROSE_GOLD_GREATSWORD_KEY,
			new GreatswordItem(RoseGoldMaterials.TOOL, 4.0F, -3.3F,
					new Item.Properties().setId(ROSE_GOLD_GREATSWORD_KEY)));

	public static final ResourceKey<Item> ROSE_GOLD_SCYTHE_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("rose_gold_scythe"));
	public static final Item ROSE_GOLD_SCYTHE = Registry.register(
			BuiltInRegistries.ITEM,
			ROSE_GOLD_SCYTHE_KEY,
			new ScytheItem(RoseGoldMaterials.TOOL, 4.0F, -3.0F,
					new Item.Properties().setId(ROSE_GOLD_SCYTHE_KEY)));

	public static final ResourceKey<Item> ROSE_GOLD_CHAKRAM_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("rose_gold_chakram"));
	public static final Item ROSE_GOLD_CHAKRAM = Registry.register(
			BuiltInRegistries.ITEM,
			ROSE_GOLD_CHAKRAM_KEY,
			new ChakramItem(RoseGoldMaterials.TOOL, CHAKRAM_DAMAGE, CHAKRAM_SPEED,
					new Item.Properties().setId(ROSE_GOLD_CHAKRAM_KEY)));

	public static final ResourceKey<Item> ROSE_GOLD_RAPIER_KEY =
			ResourceKey.create(Registries.ITEM, Armory.id("rose_gold_rapier"));
	public static final Item ROSE_GOLD_RAPIER = Registry.register(
			BuiltInRegistries.ITEM,
			ROSE_GOLD_RAPIER_KEY,
			new RapierItem(RoseGoldMaterials.TOOL, RAPIER_DAMAGE, RAPIER_SPEED,
					new Item.Properties().setId(ROSE_GOLD_RAPIER_KEY)));

	public static final ResourceKey<CreativeModeTab> COMBAT_TAB =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("combat"));

	public static void register() {
		DefaultItemComponentEvents.MODIFY.register(context -> {
			for (Item dagger : new Item[] {
					WOODEN_DAGGER, STONE_DAGGER, COPPER_DAGGER, IRON_DAGGER,
					GOLDEN_DAGGER, ROSE_GOLD_DAGGER, DIAMOND_DAGGER, NETHERITE_DAGGER }) {
				addDualWielded(context, dagger);
			}
			for (Item scythe : new Item[] {
					WOODEN_SCYTHE, STONE_SCYTHE, COPPER_SCYTHE, IRON_SCYTHE,
					GOLDEN_SCYTHE, ROSE_GOLD_SCYTHE, DIAMOND_SCYTHE, NETHERITE_SCYTHE }) {
				addScytheAttributes(context, scythe);
			}
			for (Item rapier : new Item[] {
					WOODEN_RAPIER, STONE_RAPIER, COPPER_RAPIER, IRON_RAPIER,
					GOLDEN_RAPIER, ROSE_GOLD_RAPIER, DIAMOND_RAPIER, NETHERITE_RAPIER }) {
				addRapierAttributes(context, rapier);
			}
			for (Item item : new Item[] {
					WOODEN_GREATSWORD, STONE_GREATSWORD, COPPER_GREATSWORD, IRON_GREATSWORD,
					GOLDEN_GREATSWORD, ROSE_GOLD_GREATSWORD, DIAMOND_GREATSWORD, NETHERITE_GREATSWORD,
					Items.BOW, Items.CROSSBOW, Items.MACE }) {
				addTwoHanded(context, item);
			}
			for (Item greatsword : new Item[] {
					WOODEN_GREATSWORD, STONE_GREATSWORD, COPPER_GREATSWORD, IRON_GREATSWORD,
					GOLDEN_GREATSWORD, ROSE_GOLD_GREATSWORD, DIAMOND_GREATSWORD, NETHERITE_GREATSWORD }) {
				addGreatswordBlocking(context, greatsword);
			}
		});
		CreativeModeTabEvents.modifyOutputEvent(COMBAT_TAB).register((output) -> {
			output.accept(IRON_KATANA);
			output.accept(WOODEN_GREATSWORD);
			output.accept(STONE_GREATSWORD);
			output.accept(COPPER_GREATSWORD);
			output.accept(IRON_GREATSWORD);
			output.accept(GOLDEN_GREATSWORD);
			output.accept(ROSE_GOLD_GREATSWORD);
			output.accept(DIAMOND_GREATSWORD);
			output.accept(NETHERITE_GREATSWORD);
			output.accept(WOODEN_RAPIER);
			output.accept(STONE_RAPIER);
			output.accept(COPPER_RAPIER);
			output.accept(IRON_RAPIER);
			output.accept(GOLDEN_RAPIER);
			output.accept(ROSE_GOLD_RAPIER);
			output.accept(DIAMOND_RAPIER);
			output.accept(NETHERITE_RAPIER);
			output.accept(WOODEN_SCYTHE);
			output.accept(STONE_SCYTHE);
			output.accept(COPPER_SCYTHE);
			output.accept(IRON_SCYTHE);
			output.accept(GOLDEN_SCYTHE);
			output.accept(ROSE_GOLD_SCYTHE);
			output.accept(DIAMOND_SCYTHE);
			output.accept(NETHERITE_SCYTHE);
			output.accept(WOODEN_DAGGER);
			output.accept(STONE_DAGGER);
			output.accept(COPPER_DAGGER);
			output.accept(IRON_DAGGER);
			output.accept(GOLDEN_DAGGER);
			output.accept(ROSE_GOLD_DAGGER);
			output.accept(DIAMOND_DAGGER);
			output.accept(NETHERITE_DAGGER);
			output.accept(WOODEN_CHAKRAM);
			output.accept(STONE_CHAKRAM);
			output.accept(COPPER_CHAKRAM);
			output.accept(IRON_CHAKRAM);
			output.accept(GOLDEN_CHAKRAM);
			output.accept(ROSE_GOLD_CHAKRAM);
			output.accept(DIAMOND_CHAKRAM);
			output.accept(NETHERITE_CHAKRAM);
		});
		Armory.LOGGER.info("Registered armory items");
	}
}
