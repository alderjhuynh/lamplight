package com.aura.lamplight.folio.client.warlock;

import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.warlock.WarlockPayloads;
import com.aura.lamplight.folio.warlock.WarlockRules;
import com.aura.lamplight.folio.warlock.Warlocks;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class CommunionSession {
    public interface View {}

    public static final int HOLD_TICKS = 30;

    public enum Hold {
        NONE, PACT, BREAK
    }

    private final WarlockPayloads.Open terms;
    private final LocalPlayer player;
    private int god;
    private Hold holding = Hold.NONE;
    private int held;
    private boolean choosing;
    private final List<Identifier> chosen = new ArrayList<>();
    private @Nullable SpellSchool seenPact;

    CommunionSession(final WarlockPayloads.Open terms, final LocalPlayer player) {
        this.terms = terms;
        this.player = player;
        this.seenPact = Warlocks.pact(player);
        this.god = this.seenPact == null ? 0 : this.seenPact.ordinal();
    }

    public WarlockPayloads.Open terms() {
        return this.terms;
    }

    public SpellSchool school() {
        return SpellSchool.values()[this.god];
    }

    public @Nullable SpellSchool pact() {
        return this.seenPact;
    }

    public boolean atCurrentPact() {
        return this.seenPact == school();
    }

    public boolean choosing() {
        return this.choosing;
    }

    public List<Identifier> chosen() {
        return List.copyOf(this.chosen);
    }

    public Hold holding() {
        return this.holding;
    }

    public float holdProgress() {
        return (float) this.held / HOLD_TICKS;
    }

    public void turn(final int step) {
        if (this.choosing) {
            return;
        }
        this.god = Math.floorMod(this.god + step, SpellSchool.values().length);
        this.holding = Hold.NONE;
        this.held = 0;
        ClientPlayNetworking.send(new WarlockPayloads.View(this.god));
    }

    public void holdPact() {
        if (!this.choosing && !atCurrentPact()) {
            this.holding = Hold.PACT;
        }
    }

    public void holdBreak() {
        if (!this.choosing && atCurrentPact()) {
            this.holding = Hold.BREAK;
        }
    }

    public void releaseHold() {
        this.holding = Hold.NONE;
    }

    public void startChoosing() {
        if (!atCurrentPact()) {
            return;
        }
        this.chosen.clear();
        this.chosen.addAll(Warlocks.current(this.player).spells());
        this.choosing = true;
        this.holding = Hold.NONE;
    }

    public void toggle(final Identifier spell) {
        if (!this.choosing) {
            return;
        }
        if (!this.chosen.remove(spell)) {
            this.chosen.add(spell);
            while (this.chosen.size() > WarlockRules.SPELL_SLOTS) {
                this.chosen.removeFirst();
            }
        }
    }

    public void finishChoosing() {
        if (!this.choosing) {
            return;
        }
        if (!this.chosen.isEmpty()) {
            ClientPlayNetworking.send(new WarlockPayloads.ChooseSpells(List.copyOf(this.chosen)));
        }
        this.choosing = false;
    }

    public void cancelChoosing() {
        this.choosing = false;
    }

    void tick() {
        SpellSchool pact = Warlocks.pact(this.player);
        if (pact != this.seenPact) {
            this.seenPact = pact;
            if (pact == school() && Warlocks.current(this.player).spells().size() < WarlockRules.SPELL_SLOTS) {
                startChoosing();
            }
            return;
        }
        if (this.holding == Hold.NONE) {
            this.held = 0;
            return;
        }
        if (++this.held >= HOLD_TICKS) {
            ClientPlayNetworking.send(new WarlockPayloads.Confirm(this.god, this.holding == Hold.BREAK));
            this.holding = Hold.NONE;
            this.held = 0;
        }
    }
}
