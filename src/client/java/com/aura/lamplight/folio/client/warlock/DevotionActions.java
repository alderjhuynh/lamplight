package com.aura.lamplight.folio.client.warlock;

import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.warlock.DevotionTree;
import com.aura.lamplight.folio.warlock.WarlockData;
import com.aura.lamplight.folio.warlock.WarlockPayloads;
import com.aura.lamplight.folio.warlock.Warlocks;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.entity.player.Player;

public final class DevotionActions {
    private DevotionActions() {}

    public static int points(final Player player) {
        SpellSchool pact = Warlocks.pact(player);
        WarlockData.God god = Warlocks.current(player);
        return pact == null ? 0 : god.points() - DevotionTree.spent(pact, god.nodes());
    }

    public static boolean unlock(final Player player, final String id) {
        SpellSchool pact = Warlocks.pact(player);
        if (pact == null) {
            return false;
        }
        WarlockData.God god = Warlocks.current(player);
        if (DevotionTree.check(pact, god.nodes(), id, god.points()) != DevotionTree.Check.OK) {
            return false;
        }
        ClientPlayNetworking.send(new WarlockPayloads.DevotionUnlock(id));
        return true;
    }
}
