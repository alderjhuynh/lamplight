package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.component.ModDataComponents;
import com.aura.lamplight.folio.item.SpellbookItem;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.spell.Spells;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.journeyman.skill.SkillAttachments;
import com.aura.lamplight.journeyman.skill.SkillNodes;
import com.aura.lamplight.journeyman.skill.Skills;
import com.aura.lamplight.journeyman.stats.DerivedStats;
import com.aura.lamplight.tinkerer.charm.CharmAttachments;
import com.aura.lamplight.tinkerer.charm.CharmSlotTypes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import org.jspecify.annotations.Nullable;

public final class Pacts {
    private Pacts() {}

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if ((player.tickCount + player.getId()) % 10 == 0 && player.isAlive()) {
                    sync(player);
                }
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> sync(newPlayer));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && item.getItem().is(WarlockItems.BOUND_IDOL)) {
                SpellKit.later(1, item::discard);
            }
        });
    }

    public static boolean isSorceryNode(final String id) {
        return id.startsWith("sorcery.") || id.equals("bridge.spellrunner") || id.equals("bridge.battlemage");
    }

    public static @Nullable Component blocker(final ServerPlayer player, final SpellSchool school) {
        SpellSchool current = Warlocks.pact(player);
        if (current == school) {
            return Component.translatable("message.lamplight.pact.already");
        }
        boolean free = player.getAbilities().instabuild;
        JourneymanConfig config = JourneymanConfig.get();
        if (current == null) {
            if (findTarnished(player) < 0) {
                return Component.translatable("message.lamplight.pact.no_idol");
            }
            if (!free && player.experienceLevel < config.warlockPactCostLevels) {
                return Component.translatable("message.lamplight.pact.levels", config.warlockPactCostLevels);
            }
            return null;
        }
        return breakBlocker(player);
    }

    public static @Nullable Component breakBlocker(final ServerPlayer player) {
        if (player.getAbilities().instabuild) {
            return null;
        }
        JourneymanConfig config = JourneymanConfig.get();
        if (player.experienceLevel < config.warlockBreakCostLevels
            || countShards(player) < config.warlockBreakCostShards) {
            return Component.translatable("message.lamplight.pact.break_cost",
                config.warlockBreakCostLevels, config.warlockBreakCostShards);
        }
        return null;
    }

    public static boolean pact(final ServerPlayer player, final SpellSchool school) {
        Component blocker = blocker(player, school);
        if (blocker != null) {
            player.sendSystemMessage(blocker.copy().withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (Warlocks.pact(player) == null) {
            int slot = findTarnished(player);
            if (!player.getAbilities().instabuild) {
                player.giveExperienceLevels(-JourneymanConfig.get().warlockPactCostLevels);
            }
            player.getInventory().getItem(slot).shrink(1);
            bind(player, school);
        } else {
            payBreak(player);
            abandon(player);
            bind(player, school);
        }
        player.sendSystemMessage(Component.translatable("message.lamplight.pact.formed", God.name(school))
            .withColor(God.color(school)));
        return true;
    }

    public static boolean breakPact(final ServerPlayer player) {
        if (!Warlocks.isWarlock(player)) {
            return false;
        }
        Component blocker = breakBlocker(player);
        if (blocker != null) {
            player.sendSystemMessage(blocker.copy().withStyle(ChatFormatting.RED), true);
            return false;
        }
        payBreak(player);
        release(player);
        return true;
    }

    public static void release(final ServerPlayer player) {
        SpellSchool old = Warlocks.pact(player);
        if (old == null) {
            return;
        }
        abandon(player);
        player.setAttached(Warlocks.DATA, Warlocks.data(player).withPact(Optional.empty()));
        sweep(player);
        ItemStack tarnished = new ItemStack(WarlockItems.TARNISHED_IDOL);
        if (!player.getInventory().add(tarnished)) {
            player.drop(tarnished, false);
        }
        DerivedStats.refresh(player);
        player.sendSystemMessage(Component.translatable("message.lamplight.pact.broken", God.name(old))
            .withStyle(ChatFormatting.GRAY));
    }

    public static void bind(final ServerPlayer player, final SpellSchool school) {
        FolioCastHandler.abortCasting(player);
        ejectSpellbooks(player);
        player.setAttached(Warlocks.DATA, Warlocks.data(player).withPact(Optional.of(school)));
        removeSorcery(player);
        sync(player);
    }

    private static void abandon(final ServerPlayer player) {
        SpellSchool old = Warlocks.pact(player);
        if (old == null) {
            return;
        }
        FolioCastHandler.abortCasting(player);
        WarlockData data = Warlocks.data(player);
        WarlockData.God god = data.god(old);
        god = god.withDevotion(WarlockRules.afterBreaking(god.devotion()));
        god = god.withNodes(DevotionTree.trim(old, god.nodes(), god.points()));
        player.setAttached(Warlocks.DATA, data.withGod(old, god));
        Devotion.forgetProgress(player);
    }

    private static void payBreak(final ServerPlayer player) {
        if (player.getAbilities().instabuild) {
            return;
        }
        JourneymanConfig config = JourneymanConfig.get();
        player.giveExperienceLevels(-config.warlockBreakCostLevels);
        int owed = config.warlockBreakCostShards;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && owed > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(Items.ECHO_SHARD)) {
                int taken = Math.min(owed, stack.getCount());
                stack.shrink(taken);
                owed -= taken;
            }
        }
    }

    private static int countShards(final ServerPlayer player) {
        int count = 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(Items.ECHO_SHARD)) {
                count += inventory.getItem(i).getCount();
            }
        }
        return count;
    }

    private static int findTarnished(final ServerPlayer player) {
        Inventory inventory = player.getInventory();
        int selected = inventory.getSelectedSlot();
        if (inventory.getItem(selected).is(WarlockItems.TARNISHED_IDOL)) {
            return selected;
        }
        if (inventory.getItem(Inventory.SLOT_OFFHAND).is(WarlockItems.TARNISHED_IDOL)) {
            return Inventory.SLOT_OFFHAND;
        }
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(WarlockItems.TARNISHED_IDOL)) {
                return i;
            }
        }
        return -1;
    }

    private static void removeSorcery(final ServerPlayer player) {
        Set<String> kept = new HashSet<>(Skills.nodes(player).ids());
        if (kept.removeIf(Pacts::isSorceryNode)) {
            player.setAttached(SkillAttachments.NODES, new SkillNodes(kept));
            DerivedStats.refresh(player);
        }
    }

    private static void ejectSpellbooks(final ServerPlayer player) {
        for (Map.Entry<String, ItemStack> entry : new HashMap<>(CharmAttachments.wornCharms(player)).entrySet()) {
            ItemStack stack = entry.getValue();
            Identifier slot = Identifier.tryParse(entry.getKey());
            if (slot == null || !(stack.getItem() instanceof SpellbookItem) || stack.getItem() instanceof IdolItem) {
                continue;
            }
            CharmAttachments.setCharm(player, slot, ItemStack.EMPTY);
            ItemStack book = stack.copy();
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
        }
    }

    private static @Nullable Identifier spellbookSlot() {
        for (CharmSlotTypes.CharmSlotType type : CharmSlotTypes.all()) {
            if (type.def().slotType().equals(SpellbookItem.SLOT_TYPE)) {
                return type.id();
            }
        }
        return null;
    }

    public static void sync(final ServerPlayer player) {
        SpellSchool pact = Warlocks.pact(player);
        sweep(player);
        if (pact == null) {
            return;
        }
        Identifier slot = spellbookSlot();
        if (slot == null) {
            return;
        }
        ItemStack worn = CharmAttachments.charmIn(player, slot);
        if (!worn.isEmpty() && !(worn.getItem() instanceof IdolItem)) {
            ejectSpellbooks(player);
            worn = CharmAttachments.charmIn(player, slot);
            if (!worn.isEmpty()) {
                return;
            }
        }
        ItemStack wanted = idolFor(player, pact, worn);
        if (worn.isEmpty() || !ItemStack.isSameItemSameComponents(worn, wanted)) {
            CharmAttachments.setCharm(player, slot, ItemStack.EMPTY);
            CharmAttachments.setCharm(player, slot, wanted);
        }
    }

    private static void sweep(final ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(WarlockItems.BOUND_IDOL)) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
        if (player.containerMenu.getCarried().is(WarlockItems.BOUND_IDOL)) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
        boolean pacted = Warlocks.isWarlock(player);
        Identifier home = spellbookSlot();
        for (Map.Entry<String, ItemStack> entry : new HashMap<>(CharmAttachments.wornCharms(player)).entrySet()) {
            Identifier slot = Identifier.tryParse(entry.getKey());
            if (slot != null && entry.getValue().is(WarlockItems.BOUND_IDOL) && !(pacted && slot.equals(home))) {
                CharmAttachments.setCharm(player, slot, ItemStack.EMPTY);
            }
        }
    }

    private static ItemStack idolFor(final ServerPlayer player, final SpellSchool pact, final ItemStack worn) {
        WarlockData.God god = Warlocks.data(player).god(pact);
        ItemStack idol = new ItemStack(WarlockItems.BOUND_IDOL);
        List<Identifier> spells = new ArrayList<>();
        List<Integer> levels = new ArrayList<>();
        for (Identifier id : god.spells()) {
            Spell spell = Spells.byId(id);
            if (spell != null && spell.school() == pact && spells.size() < WarlockRules.SPELL_SLOTS) {
                spells.add(id);
                levels.add(spell.clampLevel(god.rank()));
            }
        }
        SpellbookItem.setSpells(idol, spells, levels);
        int selected = worn.isEmpty() ? 0 : Math.max(0, SpellbookItem.getSelected(worn));
        idol.set(ModDataComponents.SPELLBOOK_SELECTED, spells.isEmpty() ? 0 : Math.floorMod(selected, spells.size()));
        idol.set(WarlockItems.IDOL_INFO, new IdolInfo(pact, (int) god.devotion()));
        idol.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
            new CustomModelData(List.of(), List.of(), List.of(), List.of(God.color(pact))));
        return idol;
    }

    public static void chooseSpells(final ServerPlayer player, final List<Identifier> requested) {
        SpellSchool pact = Warlocks.pact(player);
        if (pact == null) {
            return;
        }
        Set<Identifier> chosen = new LinkedHashSet<>();
        for (Identifier id : requested) {
            Spell spell = Spells.byId(id);
            if (spell != null && spell.school() == pact && chosen.size() < WarlockRules.SPELL_SLOTS) {
                chosen.add(id);
            }
        }
        if (chosen.isEmpty()) {
            return;
        }
        FolioCastHandler.abortCasting(player);
        WarlockData data = Warlocks.data(player);
        player.setAttached(Warlocks.DATA, data.withGod(pact, data.god(pact).withSpells(List.copyOf(chosen))));
        sync(player);
    }

}
