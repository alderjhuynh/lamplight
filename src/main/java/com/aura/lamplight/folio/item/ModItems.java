package com.aura.lamplight.folio.item;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.spell.SpellSchool;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class ModItems {
    private ModItems() {}

    public static final int SCROLL_MAX_STACK_SIZE = 16;

    public static final Item BLANK_SCROLL = register("blank_scroll", Item::new, new Item.Properties());
    public static final Item ICE_SCROLL = register("ice_scroll", p -> new ScrollItem(p, SpellSchool.ICE), new Item.Properties().stacksTo(SCROLL_MAX_STACK_SIZE));
    public static final Item ARCANE_SCROLL = register("arcane_scroll", p -> new ScrollItem(p, SpellSchool.ARCANE), new Item.Properties().stacksTo(SCROLL_MAX_STACK_SIZE));
    public static final Item BLOOD_SCROLL = register("blood_scroll", p -> new ScrollItem(p, SpellSchool.BLOOD), new Item.Properties().stacksTo(SCROLL_MAX_STACK_SIZE));
    public static final Item FLAME_SCROLL = register("flame_scroll", p -> new ScrollItem(p, SpellSchool.FLAME), new Item.Properties().stacksTo(SCROLL_MAX_STACK_SIZE));
    public static final Item LIGHTNING_SCROLL = register("lightning_scroll", p -> new ScrollItem(p, SpellSchool.LIGHTNING), new Item.Properties().stacksTo(SCROLL_MAX_STACK_SIZE));
    public static final Item NATURE_SCROLL = register("nature_scroll", p -> new ScrollItem(p, SpellSchool.NATURE), new Item.Properties().stacksTo(SCROLL_MAX_STACK_SIZE));
    public static final Item WIND_SCROLL = register("wind_scroll", p -> new ScrollItem(p, SpellSchool.WIND), new Item.Properties().stacksTo(SCROLL_MAX_STACK_SIZE));
    public static final Item HOLY_SCROLL = register("holy_scroll", p -> new ScrollItem(p, SpellSchool.HOLY), new Item.Properties().stacksTo(SCROLL_MAX_STACK_SIZE));
    public static final Item APPRENTICES_SPELLBOOK = spellbook("apprentices_spellbook", SpellbookTier.APPRENTICE, new Item.Properties());

    public static final Item FLIMSY_NOTEBOOK = spellbook("flimsy_notebook", SpellbookTier.NOTEBOOK, new Item.Properties());
    public static final Item ADEPTS_SPELLBOOK = spellbook("adepts_spellbook", SpellbookTier.ADEPT,
        new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item ARCHMAGE_GRIMOIRE = spellbook("archmage_grimoire", SpellbookTier.ARCHMAGE,
        new Item.Properties().rarity(Rarity.EPIC).fireResistant());

    public static final Map<SpellSchool, Item> TOMES = elemental("_tome", SpellbookTier::tome,
        () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Map<SpellSchool, Item> GRIMOIRES = elemental("_grimoire", SpellbookTier::grimoire,
        () -> new Item.Properties().rarity(Rarity.EPIC).fireResistant());

    public static final Item TATTERED_SPELLBOOK = ruinedBook("tattered_spellbook");
    public static final Item ROTTING_SPELLBOOK = ruinedBook("rotting_spellbook");
    public static final Item RAMBLING_NOTES = ruinedBook("rambling_notes");
    public static final Item CHARRED_NOTEBOOK = ruinedBook("charred_notebook");
    public static final Item PRISTINE_JOURNAL = ruinedBook("pristine_journal");
    public static final Item FROZEN_FOLIO = ruinedBook("frozen_folio");
    public static final Item SINGED_ALMANAC = ruinedBook("singed_almanac");
    public static final Item BLOODSTAINED_DIARY = ruinedBook("bloodstained_diary");
    public static final Item WINDSWEPT_PAGES = ruinedBook("windswept_pages");

    public static List<Item> ruinedBooks() {
        return List.of(TATTERED_SPELLBOOK,
            ROTTING_SPELLBOOK,
            RAMBLING_NOTES,
            CHARRED_NOTEBOOK,
            PRISTINE_JOURNAL,
            FROZEN_FOLIO,
            SINGED_ALMANAC,
            BLOODSTAINED_DIARY,
            WINDSWEPT_PAGES);
    }

    private static Item ruinedBook(String name) {
        return register(name, Item::new, new Item.Properties().stacksTo(1));
    }

    public static List<Item> spellbooks() {
        List<Item> books = new ArrayList<>(List.of(FLIMSY_NOTEBOOK, APPRENTICES_SPELLBOOK, ADEPTS_SPELLBOOK));
        books.addAll(TOMES.values());
        books.add(ARCHMAGE_GRIMOIRE);
        books.addAll(GRIMOIRES.values());
        return books;
    }

    private static Item spellbook(String name, SpellbookTier tier, Item.Properties properties) {
        return register(name, p -> new SpellbookItem(tier, p), properties.stacksTo(1));
    }

    private static Map<SpellSchool, Item> elemental(String suffix, Function<SpellSchool, SpellbookTier> tier,
                                                    Supplier<Item.Properties> properties) {
        Map<SpellSchool, Item> books = new EnumMap<>(SpellSchool.class);
        for (SpellSchool school : SpellSchool.values()) {
            books.put(school, spellbook(school.id() + suffix, tier.apply(school), properties.get()));
        }
        return books;
    }

    private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Folio.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
    }

    public static void initialize() {
        Folio.LOGGER.info("Registering {} items for {}", 9 + spellbooks().size() + ruinedBooks().size(), Folio.MOD_ID);
    }
}
