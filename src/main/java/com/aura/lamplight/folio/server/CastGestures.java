package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.CastGesturePayload;
import com.aura.lamplight.folio.spell.Spell;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class CastGestures {
    private CastGestures() {}

    public static void play(final ServerPlayer player, final Spell spell) {
        play(player, spell, 0, 0);
    }

    public static void play(final ServerPlayer player, final Spell spell, final int stage) {
        play(player, spell, stage, 0);
    }

    public static void play(final ServerPlayer player, final Spell spell, final int stage, final int holdTicks) {
        CastAnimations.finish(player, spell, stage);
        ServerPlayNetworking.send(player, new CastGesturePayload(spell.id().toString(), stage, holdTicks));
    }
}
