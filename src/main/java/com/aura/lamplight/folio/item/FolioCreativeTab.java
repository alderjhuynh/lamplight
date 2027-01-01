package com.aura.lamplight.folio.item;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.spell.Spells;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class FolioCreativeTab {
    private FolioCreativeTab() {}

    public static final CreativeModeTab FOLIO_TAB = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(ModItems.APPRENTICES_SPELLBOOK))
            .title(Component.translatable("itemGroup.lamplight.folio"))
            .displayItems((params, output) -> {
                output.accept(ModItems.BLANK_SCROLL);
                for (SpellSchool school : SpellSchool.values()) {
                    BuiltInRegistries.ITEM.getOptional(school.scrollItemId())
                            .ifPresent(output::accept);
                }
                ModItems.ruinedBooks().forEach(output::accept);
                ModItems.spellbooks().forEach(output::accept);
                output.accept(com.aura.lamplight.folio.warlock.WarlockItems.TARNISHED_IDOL);

                for (Spell spell : Spells.all()) {
                    for (int level = 1; level <= Math.max(1, spell.maxLevel()); level++) {
                        ItemStack scroll = SpellbookItem.scrollFor(spell, level);
                        if (!scroll.isEmpty()) {
                            output.accept(scroll);
                        }
                    }
                }
            })
            .build();

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Folio.id("folio"), FOLIO_TAB);
        Folio.LOGGER.info("Registering creative tab for {}", Folio.MOD_ID);
    }
}
