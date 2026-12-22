package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.CastingStatePayload;
import com.aura.lamplight.folio.CastSpellPayload;
import com.aura.lamplight.folio.ReleaseSpellPayload;
import com.aura.lamplight.folio.SelectSpellPayload;
import com.aura.lamplight.folio.SpellCooldownPayload;
import com.aura.lamplight.folio.item.SpellbookItem;
import com.aura.lamplight.folio.spell.ChargeSpell;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.Spells;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SpellbookClientState {
    private SpellbookClientState() {}

    private static List<Identifier> spells = List.of();
    private static int selected = -1;
    private static boolean equipped = false;

    private static boolean casting = false;
    private static String castingSpell = "";
    private static @Nullable Spell castingSpellType;
    private static int castTotal = 0;
    private static int castRemaining = 0;
    private static boolean channeled = false;

    private static boolean holdingCast = false;

    private static final Map<Identifier, Integer> COOLDOWNS = new HashMap<>();
    private static final Map<Identifier, Integer> COOLDOWN_TOTALS = new HashMap<>();
    private static int lastSentSelection = Integer.MIN_VALUE;
   private static int pendingSelection = Integer.MIN_VALUE;

    public static void refresh(final Minecraft client) {
        equipped = client.player != null && SpellbookItem.findEquipped(client.player) != null;
        if (!equipped) {
            spells = List.of();
            selected = -1;
            pendingSelection = Integer.MIN_VALUE;
            return;
        }

        SpellbookItem.Equipped book = SpellbookItem.findEquipped(client.player);
        spells = List.copyOf(SpellbookItem.getSpells(book.stack()));

        int bookSelected = SpellbookItem.getSelected(book.stack());
        if (pendingSelection != Integer.MIN_VALUE) {
            if (bookSelected == pendingSelection || pendingSelection >= spells.size()) {
                pendingSelection = Integer.MIN_VALUE;
                selected = bookSelected;
            } else if (selected < 0 || selected >= spells.size()) {
                selected = bookSelected;
            }
        } else {
            selected = bookSelected;
        }
    }

    public static List<Identifier> spells() {
        return spells;
    }

    public static boolean hasSpellbook() {
        return equipped;
    }

    public static int selected() {
        return spells.isEmpty() ? -1 : Math.max(0, Math.min(selected, spells.size() - 1));
    }

    public static @Nullable Spell selectedSpell() {
        int index = selected();
        return index < 0 || index >= spells.size() ? null : Spells.byId(spells.get(index));
    }

    public static void select(final int index) {
        if (spells.isEmpty() || index < 0 || index >= spells.size()) {
            return;
        }
        selected = index;
        if (index != lastSentSelection) {
            lastSentSelection = index;
            pendingSelection = index;
            ClientPlayNetworking.send(new SelectSpellPayload(index));
        }
    }

    public static void castSelected() {
        castSelectedHeld();
        releaseCast();
    }

    public static void castSelectedHeld() {
        if (spells.isEmpty()) {
            return;
        }
        int index = selected();
        ClientPlayNetworking.send(new CastSpellPayload(index < 0 ? -1 : index, SpellAimClient.payload()));
        holdingCast = selectedSpell() instanceof ChargeSpell;
    }

    public static boolean isHoldingCast() {
        return holdingCast;
    }

    public static void releaseCast() {
        if (!holdingCast) {
            return;
        }
        holdingCast = false;
        ClientPlayNetworking.send(new ReleaseSpellPayload(SpellAimClient.payload()));
    }

    public static boolean isCasting() {
        return casting;
    }

    public static boolean isCastingChargeSpell() {
        return casting && castingSpellType instanceof ChargeSpell;
    }

    public static String castingSpell() {
        return castingSpell;
    }

    public static int castTotal() {
        return castTotal;
    }

    public static int castRemaining() {
        return castRemaining;
    }

    public static boolean channeled() {
        return channeled;
    }

    public static float castProgress() {
        if (!casting || castTotal <= 0) {
            return 0.0F;
        }
        return 1.0F - (float) castRemaining / (float) castTotal;
    }

    public static int cooldown(final Identifier spellId) {
        return COOLDOWNS.getOrDefault(spellId, 0);
    }

    public static float cooldownFraction(final Identifier spellId, final float partialTick) {
        int remaining = COOLDOWNS.getOrDefault(spellId, 0);
        if (remaining <= 0) {
            return 0.0F;
        }
        int total = Math.max(remaining, COOLDOWN_TOTALS.getOrDefault(spellId, remaining));
        return Mth.clamp((remaining - partialTick) / total, 0.0F, 1.0F);
    }

    public static int cooldownForSelected() {
        Spell spell = selectedSpell();
        return spell == null ? 0 : cooldown(spell.id());
    }

    public static void applyCasting(final CastingStatePayload payload) {
        if (payload.spell().isEmpty()) {
            casting = false;
            castingSpell = "";
            castingSpellType = null;
            castTotal = 0;
            castRemaining = 0;
            channeled = false;
            return;
        }
        casting = true;
        castingSpell = payload.spell();
        Identifier spellId = Identifier.tryParse(payload.spell());
        castingSpellType = spellId == null ? null : Spells.byId(spellId);
        castTotal = payload.totalTicks();
        castRemaining = Math.min(payload.totalTicks(), payload.remainingTicks());
        channeled = payload.channeled();
    }

    public static void applyCooldown(final SpellCooldownPayload payload) {
        Identifier id = Identifier.tryParse(payload.spell());
        if (id == null) {
            return;
        }
        if (payload.remainingTicks() <= 0) {
            COOLDOWNS.remove(id);
            COOLDOWN_TOTALS.remove(id);
        } else {
            COOLDOWNS.put(id, payload.remainingTicks());
            COOLDOWN_TOTALS.put(id, Math.max(payload.remainingTicks(), payload.totalTicks()));
        }
    }

    public static void tick() {
        if (casting && castRemaining > 0) {
            castRemaining--;
            if (castRemaining <= 0) {
                casting = false;
            }
        }
        if (COOLDOWNS.isEmpty()) {
            return;
        }
        List<Identifier> expired = new ArrayList<>();
        for (Map.Entry<Identifier, Integer> entry : COOLDOWNS.entrySet()) {
            int next = entry.getValue() - 1;
            if (next <= 0) {
                expired.add(entry.getKey());
            } else {
                entry.setValue(next);
            }
        }
        for (Identifier id : expired) {
            COOLDOWNS.remove(id);
            COOLDOWN_TOTALS.remove(id);
        }
    }

    public static void reset() {
        spells = List.of();
        selected = -1;
        equipped = false;
        casting = false;
        castingSpell = "";
        castingSpellType = null;
        castTotal = 0;
        castRemaining = 0;
        channeled = false;
        holdingCast = false;
        COOLDOWNS.clear();
        COOLDOWN_TOTALS.clear();
        lastSentSelection = Integer.MIN_VALUE;
        pendingSelection = Integer.MIN_VALUE;
    }
}
