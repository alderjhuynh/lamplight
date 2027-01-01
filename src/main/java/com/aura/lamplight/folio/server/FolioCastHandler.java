package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.AimUpdatePayload;
import com.aura.lamplight.folio.CastSpellPayload;
import com.aura.lamplight.folio.CastingStatePayload;
import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.OpenSpellbookPayload;
import com.aura.lamplight.folio.ReleaseSpellPayload;
import com.aura.lamplight.folio.SelectSpellPayload;
import com.aura.lamplight.folio.SpellCooldownPayload;
import com.aura.lamplight.folio.TargetLockPayload;
import com.aura.lamplight.folio.effect.FolioDamageTypes;
import com.aura.lamplight.folio.effect.Frozen;
import com.aura.lamplight.folio.effect.SwirlReset;
import com.aura.lamplight.folio.item.SpellbookItem;
import com.aura.lamplight.folio.menu.SpellbookMenu;
import com.aura.lamplight.folio.spell.CastOrigin;
import com.aura.lamplight.folio.spell.ChanneledSpell;
import com.aura.lamplight.folio.spell.ChargeSpell;
import com.aura.lamplight.folio.spell.MultiCastSpell;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellAim;
import com.aura.lamplight.folio.spell.SpellTargeting;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.aura.lamplight.apostasy.NullDimension;
import com.aura.lamplight.folio.warlock.Devotion;
import com.aura.lamplight.folio.warlock.DevotionTree;
import com.aura.lamplight.folio.warlock.Warlocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

@SuppressWarnings ("all")
public final class FolioCastHandler {
    private FolioCastHandler() {}

    private static final int CHANNEL_INTERVAL = 10;
    private static final int FIZZLE_LOCKOUT_TICKS = 20;
    private static final Identifier CAST_SLOW_ID = Folio.id("casting_slow");

    private static final Map<UUID, Casting> CASTING = new HashMap<>();
    private static final Map<UUID, Holding> HOLDING = new HashMap<>();
    private static final Map<UUID, MultiCasting> MULTICAST = new HashMap<>();
    private static final Map<UUID, Map<Identifier, Cooldown>> COOLDOWNS = new HashMap<>();

    private static final Map<UUID, Map<Identifier, FollowUp>> FOLLOW_UPS = new HashMap<>();
    private static boolean bookCast;
    private static int cooldownOverride = -1;

    private static @Nullable UUID castScope;
    private static boolean castFizzled;

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(FolioCastHandler::tick);
        com.aura.lamplight.arcanum.server.StunHandler.onStun(entity -> {
            if (entity instanceof ServerPlayer stunned && stunned.connection != null) {
                cancelHold(stunned, true);
                cancel(stunned, true);
            }
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register(FolioCastHandler::afterDamage);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register(
            (handler, server) -> {
                UUID id = handler.player.getUUID();
                cancelHold(handler.player, false);
                CASTING.remove(id);
                CastAnimations.end(handler.player);
                MULTICAST.remove(id);
                COOLDOWNS.remove(id);
                FOLLOW_UPS.remove(id);
                SpellAim.clear(id);
                SpellTargeting.storeLock(id, -1);
            });

        ServerPlayNetworking.registerGlobalReceiver(CastSpellPayload.TYPE, (payload, context) ->
            context.server().execute(() -> {
                SpellAim.store(context.player().getUUID(), payload.aim());
                castSelected(context.player(), payload.spellIndex());
            }));

        ServerPlayNetworking.registerGlobalReceiver(ReleaseSpellPayload.TYPE, (payload, context) ->
            context.server().execute(() -> {
                SpellAim.store(context.player().getUUID(), payload.aim());
                release(context.player());
            }));

        ServerPlayNetworking.registerGlobalReceiver(AimUpdatePayload.TYPE, (payload, context) ->
            context.server().execute(() -> SpellAim.store(context.player().getUUID(), payload.aim())));

        ServerPlayNetworking.registerGlobalReceiver(TargetLockPayload.TYPE, (payload, context) ->
            context.server().execute(() -> SpellTargeting.storeLock(context.player().getUUID(), payload.entityId())));

        ServerPlayNetworking.registerGlobalReceiver(SelectSpellPayload.TYPE, (payload, context) ->
            context.server().execute(() -> select(context.player(), payload.spellIndex())));

        ServerPlayNetworking.registerGlobalReceiver(OpenSpellbookPayload.TYPE, (payload, context) ->
            context.server().execute(() -> SpellbookItem.openEquippedMenu(context.player())));
    }

    public static void select(final ServerPlayer player, final int index) {
        if (player.containerMenu instanceof SpellbookMenu menu) {
            menu.select(index);
            return;
        }
        SpellbookItem.Equipped equipped = SpellbookItem.findEquipped(player);
        if (equipped == null) {
            return;
        }
        int size = SpellbookItem.getSpells(equipped.stack()).size();
        if (size == 0) {
            return;
        }
        SpellbookItem.setSelected(equipped.stack(), index);
        equipped.sync(player);
    }

    public static void castSelected(final ServerPlayer player, final int requestedIndex) {
        if (NullDimension.is(player.level())) {
            message(player, Component.literal("Spells cannot be cast here."), ChatFormatting.GRAY);
            return;
        }
        if (com.aura.lamplight.folio.warlock.Communion.active(player)) {
            return;
        }
        if (!player.isAlive() || player.isRemoved() || Frozen.is(player)
            || com.aura.lamplight.arcanum.server.StunHandler.isStunned(player)
            || com.aura.lamplight.arcanum.server.ZephyrState.isActive(player)) {
            return;
        }

        SpellbookItem.Equipped equipped = SpellbookItem.findEquipped(player);
        if (equipped == null) {
            message(player, "message.lamplight.spellbook.missing", ChatFormatting.RED);
            return;
        }

        ItemStack book = equipped.stack();
        int size = SpellbookItem.getSpells(book).size();
        if (size == 0) {
            message(player, "message.lamplight.spellbook.empty", ChatFormatting.GRAY);
            return;
        }

        int index = requestedIndex < 0 ? SpellbookItem.getSelected(book) : Math.floorMod(requestedIndex, size);
        Spell spell = SpellbookItem.spellAt(book, index);
        if (spell == null) {
            return;
        }

        if (AstralHandler.blocksCasting(player, spell)) {
            message(player, "message.lamplight.spellbook.astral", ChatFormatting.GRAY);
            return;
        }

        UUID uuid = player.getUUID();
        if (CASTING.containsKey(uuid) || HOLDING.containsKey(uuid)) {
            message(player, "message.lamplight.spellbook.busy", ChatFormatting.GRAY);
            return;
        }

        long now = player.level().getGameTime();
        FollowUp follow = followUp(uuid, spell.id());
        if (follow != null) {
            if (now < follow.expiryTick && player.level().dimension() == follow.dimension) {
                if (follow.action != null) {
                    SpellbookItem.setSelected(book, index);
                    equipped.sync(player);
                    if (follow.action.test(player)) {
                        endFollowUp(player, follow);
                    }
                }
                return;
            }
            endFollowUp(player, follow);
        }

        MultiCasting activeMulti = MULTICAST.get(uuid);
        if (activeMulti != null) {
            if (now >= activeMulti.expiryTick
                || player.level().dimension() != activeMulti.dimension) {
                MULTICAST.remove(uuid);
                startCooldown(player, activeMulti.spell, activeMulti.level, now);
                activeMulti = null;
            } else if (activeMulti.spell != spell) {
                message(player, "message.lamplight.spellbook.busy", ChatFormatting.GRAY);
                return;
            }
        }

        if (activeMulti == null) {
            long remaining = remainingCooldown(uuid, spell.id(), now);
            if (remaining > 0) {
                message(player, Component.translatable("message.lamplight.spellbook.cooldown",
                    Math.max(1, (remaining + 19) / 20)), ChatFormatting.GRAY);
                return;
            }
        }

        Component blocker = spell.castBlocker(player);
        if (blocker != null) {
            message(player, blocker, ChatFormatting.RED);
            return;
        }

        if (!FolioManaHandler.hasMana(player, spell.manaCost())) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO,
                SoundSource.PLAYERS, 0.7F, 1.0F);
            message(player, "message.lamplight.spellbook.no_mana", ChatFormatting.RED);
            return;
        }

        double manaPaid = FolioManaHandler.scaledCost(player, spell.manaCost());
        FolioManaHandler.spend(player, spell.manaCost());
        SpellbookItem.setSelected(book, index);
        equipped.sync(player);

        int spellLevel = SpellbookItem.levelAt(book, index);
        ItemStack source = SpellbookItem.scrollFor(spell, spellLevel);
        if (source.isEmpty()) {
            source = player.getMainHandItem();
        }

        if (spell instanceof MultiCastSpell multiSpell) {
            MultiCasting multi = activeMulti;
            if (multi == null) {
                multi = new MultiCasting(multiSpell, player.level().dimension(), spellLevel);
            }
            final MultiCasting running = multi;
            final ItemStack castSource = source;
            boolean fizzled = guarded(player,
                () -> running.spell.castAt(player.level(), player, castSource, running.castsUsed));
            if (fizzled) {
                FolioManaHandler.refund(player, manaPaid);
                if (activeMulti == null) {
                    startLockout(player, multiSpell, now);
                }
                return;
            }
            CastGestures.play(player, multi.spell, multi.castsUsed);
            if (multi.castsUsed == 0) {
                Devotion.cast(player, multiSpell);
            }
            multi.castsUsed++;
            if (multi.castsUsed >= multi.total) {
                MULTICAST.remove(uuid);
                startCooldown(player, multiSpell, multi.level, now);
            } else {
                multi.expiryTick = now + multiSpell.castWindowTicks();
                MULTICAST.put(uuid, multi);
            }
            return;
        }

        if (spell instanceof ChargeSpell chargeSpell) {
            startHold(player, chargeSpell, source, CastOrigin.SPELLBOOK, now, manaPaid);
            return;
        }

        int total = (int) Math.round(Math.max(0, spell.castTime()) * castTimeScale(player));
        if (total <= 0) {
            complete(player, spell, source, now, manaPaid);
            return;
        }

        CASTING.put(uuid, new Casting(spell, source, now, now + total, total, now + CHANNEL_INTERVAL, manaPaid));
        applySlow(player);
        sendCastingState(player, spell, total, total, spell.channeled());
        CastAnimations.begin(player, spell);
        spell.castStarted(player.level(), player);
    }

    private static void tick(final MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID uuid = player.getUUID();
            tickFollowUps(player);

            Holding holding = HOLDING.get(uuid);
            if (holding != null) {
                tickHold(player, holding);
                continue;
            }

            Casting casting = CASTING.get(uuid);
            if (casting != null) {
                if (!player.isAlive() || player.isRemoved()) {
                    cancel(player, false);
                    continue;
                }

                long now = player.level().getGameTime();
                if (casting.spell.channeled() && now >= casting.nextChannelTick && now < casting.finishTick) {
                    casting.spell.castTick(player.level(), player, casting.source);
                    casting.nextChannelTick = now + CHANNEL_INTERVAL;
                    sendCastingState(player, casting.spell, casting.totalTicks,
                        (int) Math.max(0, casting.finishTick - now), true);
                }

                if (now >= casting.finishTick) {
                    complete(player, casting.spell, casting.source, now, casting.manaPaid);
                }
                continue;
            }

            MultiCasting multi = MULTICAST.get(uuid);
            if (multi == null) {
                continue;
            }

            if (!player.isAlive() || player.isRemoved()
                || player.level().dimension() != multi.dimension) {
                MULTICAST.remove(uuid);
                continue;
            }

            long now = player.level().getGameTime();
            if (now >= multi.expiryTick) {
                MULTICAST.remove(uuid);
                startCooldown(player, multi.spell, multi.level, now);
            }
        }
    }

    private static void complete(
        final ServerPlayer player,
        final Spell spell,
        final ItemStack source,
        final long now,
        final double manaPaid
    ) {
        CASTING.remove(player.getUUID());
        clearSlow(player);

        bookCast = true;
        cooldownOverride = -1;
        boolean fizzled;
        try {
            fizzled = guarded(player, () -> spell.cast(player.level(), player, source));
        } finally {
            bookCast = false;
        }
        if (fizzled) {
            FolioManaHandler.refund(player, manaPaid);
            startLockout(player, spell, now);
            sendCastingState(player, null, 0, 0, false);
            CastAnimations.end(player);
            return;
        }
        CastGestures.play(player, spell);
        Devotion.cast(player, spell);

        if (followUp(player.getUUID(), spell.id()) == null) {
            if (cooldownOverride < 0) {
                startCooldown(player, spell, spell.levelOf(source), now);
            } else if (!SwirlReset.tryConsume(player, spell)) {
                setCooldown(player, spell, cooldownOverride);
            }
        }
        sendCastingState(player, null, 0, 0, false);
    }

    public static void overrideCooldown(final ServerPlayer player, final int ticks) {
        if (bookCast && player.getUUID().equals(castScope)) {
            cooldownOverride = ticks;
        }
    }

    public static @Nullable FollowUp holdFollowUp(final ServerPlayer player, final Spell spell, final int level,
                                                  final int pendingTicks) {
        if (!bookCast || !player.getUUID().equals(castScope)) {
            return null;
        }
        FollowUp follow = new FollowUp(spell, player.level().dimension(), level);
        follow.expiryTick = player.level().getGameTime() + pendingTicks;
        FOLLOW_UPS.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>()).put(spell.id(), follow);
        return follow;
    }

    public static void openFollowUp(final ServerPlayer player, final FollowUp follow, final int windowTicks,
                                    final Predicate<ServerPlayer> action) {
        if (followUp(player.getUUID(), follow.spell.id()) != follow) {
            return;
        }
        follow.action = action;
        follow.windowTicks = windowTicks;
        follow.expiryTick = player.level().getGameTime() + windowTicks;
    }

    public static void endFollowUp(final ServerPlayer player, final FollowUp follow) {
        Map<Identifier, FollowUp> open = FOLLOW_UPS.get(player.getUUID());
        if (open != null && open.remove(follow.spell.id(), follow)) {
            startCooldown(player, follow.spell, follow.level, player.level().getGameTime());
        }
    }

    private static @Nullable FollowUp followUp(final UUID uuid, final Identifier spellId) {
        Map<Identifier, FollowUp> open = FOLLOW_UPS.get(uuid);
        return open == null ? null : open.get(spellId);
    }

    private static void tickFollowUps(final ServerPlayer player) {
        Map<Identifier, FollowUp> open = FOLLOW_UPS.get(player.getUUID());
        if (open == null || open.isEmpty()) {
            return;
        }
        long now = player.level().getGameTime();
        for (FollowUp follow : new ArrayList<>(open.values())) {
            if (!player.isAlive() || player.level().dimension() != follow.dimension || now >= follow.expiryTick) {
                endFollowUp(player, follow);
            }
        }
    }

    public static boolean guarded(final Player player, final Runnable body) {
        castScope = player.getUUID();
        castFizzled = false;
        boolean fizzled;
        try {
            body.run();
        } finally {
            fizzled = castFizzled;
            castScope = null;
            castFizzled = false;
        }
        return fizzled;
    }

    public static void markFizzled(final Player player) {
        if (castScope != null && castScope.equals(player.getUUID())) {
            castFizzled = true;
        }
    }

    public static void setCooldown(final ServerPlayer player, final Spell spell, final int ticks) {
        int scaled = (int) Math.round(ticks * cooldownScale(player)
            * SpellbookBonuses.cooldownScale(player, spell));
        if (scaled <= 0) {
            return;
        }
        COOLDOWNS.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>())
            .put(spell.id(), new Cooldown(player.level().getGameTime() + scaled, scaled));
        ServerPlayNetworking.send(player, new SpellCooldownPayload(spell.id().toString(), scaled, scaled));
    }

    private static double cooldownScale(final ServerPlayer player) {
        return FolioHooks.spell().cooldownScale(player) * Corruption.cooldownScale(player);
    }

    private static double castTimeScale(final ServerPlayer player) {
        return 1.0D - Warlocks.node(player, DevotionTree.CAST_SPEED) * DevotionTree.CAST_SPEED_PER_RANK;
    }

    private static int hastened(final ServerPlayer player, final ChargeSpell spell, final int held) {
        return spell instanceof ChanneledSpell ? held : (int) Math.floor(held / castTimeScale(player) + 1.0E-6D);
    }

    private static void startLockout(final ServerPlayer player, final Spell spell, final long now) {
        long end = now + FIZZLE_LOCKOUT_TICKS;
        Map<Identifier, Cooldown> cooldowns = COOLDOWNS.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>());
        Cooldown existing = cooldowns.get(spell.id());
        if (existing != null && existing.end() >= end) {
            return;
        }
        cooldowns.put(spell.id(), new Cooldown(end, FIZZLE_LOCKOUT_TICKS));
        ServerPlayNetworking.send(player,
            new SpellCooldownPayload(spell.id().toString(), FIZZLE_LOCKOUT_TICKS, FIZZLE_LOCKOUT_TICKS));
    }

    private static void startCooldown(final ServerPlayer player, final Spell spell, final int level, final long now) {
        startCooldown(player, spell, level, now, 0);
    }

    private static void startCooldown(final ServerPlayer player, final Spell spell, final int level, final long now,
                                      final int activeTicks) {
        int cooldown = (int) Math.round(spell.cooldownTicks(level, activeTicks) * cooldownScale(player)
            * SpellbookBonuses.cooldownScale(player, spell));
        if (cooldown > 0) {
            if (SwirlReset.tryConsume(player, spell)) {
                return;
            }
            COOLDOWNS.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>())
                .put(spell.id(), new Cooldown(now + cooldown, cooldown));
            ServerPlayNetworking.send(player,
                new SpellCooldownPayload(spell.id().toString(), cooldown, cooldown));
        }
    }

    public static int reduceCooldowns(final ServerPlayer player, final com.aura.lamplight.folio.spell.SpellSchool school, final int ticks) {
        Map<Identifier, Cooldown> cooldowns = COOLDOWNS.get(player.getUUID());
        if (cooldowns == null) {
            return 0;
        }
        long now = player.level().getGameTime();
        int changed = 0;
        for (Map.Entry<Identifier, Cooldown> entry : cooldowns.entrySet()) {
            Spell spell = com.aura.lamplight.folio.spell.Spells.byId(entry.getKey());
            Cooldown current = entry.getValue();
            if (spell == null || spell.school() != school || current.end() <= now) {
                continue;
            }
            long end = Math.max(now, current.end() - ticks);
            entry.setValue(new Cooldown(end, current.total()));
            ServerPlayNetworking.send(player,
                new SpellCooldownPayload(entry.getKey().toString(), (int) (end - now), current.total()));
            changed++;
        }
        return changed;
    }

    public static boolean beginScrollHold(final ServerPlayer player, final ChargeSpell spell, final ItemStack scroll) {
        if (!player.isAlive() || player.isRemoved() || Frozen.is(player)
            || com.aura.lamplight.arcanum.server.StunHandler.isStunned(player)
            || com.aura.lamplight.arcanum.server.ZephyrState.isActive(player)) {
            return false;
        }
        UUID uuid = player.getUUID();
        if (CASTING.containsKey(uuid) || HOLDING.containsKey(uuid)) {
            message(player, "message.lamplight.spellbook.busy", ChatFormatting.GRAY);
            return false;
        }
        return startHold(player, spell, scroll, CastOrigin.SCROLL, player.level().getGameTime(), 0.0D);
    }

    private static boolean startHold(
        final ServerPlayer player,
        final ChargeSpell spell,
        final ItemStack source,
        final CastOrigin origin,
        final long now,
        final double manaPaid
    ) {
        int spellLevel = spell.levelOf(source);
        HOLDING.put(player.getUUID(), new Holding(spell, source, origin, now, player.level().dimension(), spellLevel, manaPaid));
        if (origin == CastOrigin.SPELLBOOK) {
            applySlow(player);
        }
        boolean fizzled = guarded(player, () -> spell.chargeStart(player.level(), player, source, origin));
        if (fizzled) {
            HOLDING.remove(player.getUUID());
            clearSlow(player);
            spell.chargeCancel(player.level(), player, origin);
            if (origin == CastOrigin.SPELLBOOK) {
                FolioManaHandler.refund(player, manaPaid);
                startLockout(player, spell, now);
            }
            sendCastingState(player, null, 0, 0, false);
            return false;
        }

        int holdTicks = Math.max(1, spell.maxHoldTicks(spellLevel));
        if (!(spell instanceof ChanneledSpell)) {
            holdTicks = Math.max(1, (int) Math.ceil(holdTicks * castTimeScale(player)));
        }
        sendCastingState(player, spell, holdTicks, holdTicks, false);
        CastAnimations.begin(player, spell);
        return true;
    }

    private static void tickHold(final ServerPlayer player, final Holding holding) {
        if (!player.isAlive()
            || player.isRemoved()
            || player.level().dimension() != holding.dimension
            || (holding.origin == CastOrigin.SCROLL && !player.isUsingItem())) {
            cancelHold(player, false);
            return;
        }

        int held = hastened(player, holding.spell,
            (int) Math.min(Integer.MAX_VALUE, player.level().getGameTime() - holding.startTick));
        if (!holding.spell.chargeTick(player.level(), player, holding.source, holding.origin, held)) {
            cancelHold(player, false);
            return;
        }

        if (held >= holding.spell.maxHoldTicks(holding.level)) {
            if (holding.origin == CastOrigin.SCROLL) {
               player.releaseUsingItem();
            } else {
                release(player);
            }
        }
    }

    public static boolean release(final ServerPlayer player) {
        Holding holding = HOLDING.remove(player.getUUID());
        if (holding == null) {
            return false;
        }
        clearSlow(player);

        long now = player.level().getGameTime();
        int held = hastened(player, holding.spell, (int) Math.min(Integer.MAX_VALUE, now - holding.startTick));
        boolean fizzled = guarded(player,
            () -> holding.spell.chargeRelease(player.level(), player, holding.source, holding.origin, held));

        if (holding.origin == CastOrigin.SPELLBOOK) {
            if (fizzled) {
                FolioManaHandler.refund(player, holding.manaPaid);
                startLockout(player, holding.spell, now);
            } else {
                startCooldown(player, holding.spell, holding.level, now, held);
            }
        }
        sendCastingState(player, null, 0, 0, false);
        if (!fizzled) {
            Devotion.cast(player, holding.spell);
        }
        if (fizzled) {
            CastAnimations.end(player);
        } else {
            CastAnimations.finish(player, holding.spell, 0);
        }
        return !fizzled;
    }

    public static void cancelHold(final ServerPlayer player, final boolean interrupted) {
        Holding holding = HOLDING.remove(player.getUUID());
        if (holding == null) {
            return;
        }
        clearSlow(player);
        holding.spell.chargeCancel(player.level(), player, holding.origin);
        CastAnimations.end(player);
        long now = player.level().getGameTime();
        int held = (int) Math.min(Integer.MAX_VALUE, now - holding.startTick);
        if (interrupted && holding.origin == CastOrigin.SPELLBOOK && !(holding.spell instanceof ChanneledSpell)) {
            FolioManaHandler.refund(player, holding.manaPaid);
        } else if (holding.origin == CastOrigin.SPELLBOOK && holding.spell.cooldownOnCancel()) {
            startCooldown(player, holding.spell, holding.level, now, held);
        }
        sendCastingState(player, null, 0, 0, false);
        if (holding.origin == CastOrigin.SCROLL && player.isUsingItem()) {
            player.stopUsingItem();
        }
        if (interrupted) {
            message(player, "message.lamplight.spellbook.interrupted", ChatFormatting.RED);
        }
    }

    public static void cancel(final ServerPlayer player, final boolean interrupted) {
        Casting casting = CASTING.remove(player.getUUID());
        if (casting == null) {
            return;
        }
        clearSlow(player);
        CastAnimations.end(player);
        casting.spell.castCancelled(player.level(), player);
        sendCastingState(player, null, 0, 0, false);
        if (interrupted) {
            FolioManaHandler.refund(player, casting.manaPaid);
            message(player, "message.lamplight.spellbook.interrupted", ChatFormatting.RED);
        }
    }

    private static void afterDamage(
        final LivingEntity entity,
        final net.minecraft.world.damagesource.DamageSource source,
        final float baseDamage,
        final float damageTaken,
        final boolean blocked
    ) {
        if (!(entity instanceof ServerPlayer player) || damageTaken <= 0.0F || !interrupts(player, source)) {
            return;
        }
        Casting casting = CASTING.get(player.getUUID());
        if (casting != null && casting.spell.interruptible()) {
            cancel(player, true);
        }
        Holding holding = HOLDING.get(player.getUUID());
        if (holding != null && holding.spell.interruptible()) {
            cancelHold(player, true);
        }
    }

    private static boolean interrupts(final ServerPlayer player, final DamageSource source) {
        if (source.is(FolioDamageTypes.BURN) || source.is(FolioDamageTypes.BLEED)) {
            return false;
        }
        if (source.getEntity() == player) {
            return false;
        }
        return source.getEntity() != null || source.getDirectEntity() != null || source.is(DamageTypeTags.IS_EXPLOSION);
    }

    public static void abortCasting(final ServerPlayer player) {
        cancelHold(player, false);
        cancel(player, false);
        Map<Identifier, FollowUp> open = FOLLOW_UPS.get(player.getUUID());
        if (open != null) {
            for (FollowUp follow : new ArrayList<>(open.values())) {
                endFollowUp(player, follow);
            }
        }
        MultiCasting multi = MULTICAST.remove(player.getUUID());
        if (multi != null) {
            startCooldown(player, multi.spell, multi.level, player.level().getGameTime());
        }
    }

    public static boolean isCasting(final ServerPlayer player) {
        return CASTING.containsKey(player.getUUID()) || HOLDING.containsKey(player.getUUID());
    }

    static boolean isWindingUp(final ServerPlayer player) {
        return CASTING.containsKey(player.getUUID());
    }

    public record CastView(Spell spell, float progress, int sections, int remainingCasts) {
        public CastView(final Spell spell, final float progress) {
            this(spell, progress, 0, 0);
        }
    }

    public static @Nullable CastView castView(final ServerPlayer player) {
        Holding holding = HOLDING.get(player.getUUID());
        if (holding != null) {
            int held = hastened(player, holding.spell,
                (int) Math.min(Integer.MAX_VALUE, player.level().getGameTime() - holding.startTick));
            return new CastView(holding.spell, holding.spell.chargeProgress(player, held, holding.level));
        }
        Casting casting = CASTING.get(player.getUUID());
        if (casting != null) {
            long remaining = Math.max(0L, casting.finishTick - player.level().getGameTime());
            float progress = casting.totalTicks <= 0
                ? 1.0F
                : 1.0F - Math.min(1.0F, (float) remaining / (float) casting.totalTicks);
            return new CastView(casting.spell, progress);
        }
        Map<Identifier, FollowUp> open = FOLLOW_UPS.get(player.getUUID());
        if (open != null) {
            for (FollowUp follow : open.values()) {
                if (follow.action != null) {
                    long left = Math.max(0L, follow.expiryTick - player.level().getGameTime());
                    return new CastView(follow.spell, Math.min(1.0F, (float) left / follow.windowTicks));
                }
            }
        }
        MultiCasting multi = MULTICAST.get(player.getUUID());
        if (multi == null) {
            return null;
        }
        int total = multi.total;
        int remainingCasts = Math.max(0, total - multi.castsUsed);
        return new CastView(multi.spell, remainingCasts / (float) total, total, remainingCasts);
    }

    private static long remainingCooldown(final UUID uuid, final Identifier spellId, final long now) {
        Map<Identifier, Cooldown> cooldowns = COOLDOWNS.get(uuid);
        if (cooldowns == null) {
            return 0L;
        }
        Cooldown cooldown = cooldowns.get(spellId);
        if (cooldown == null) {
            return 0L;
        }
        long remaining = cooldown.end() - now;
        if (remaining <= 0L) {
            cooldowns.remove(spellId);
            return 0L;
        }
        return remaining;
    }

    private static void applySlow(final ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(CAST_SLOW_ID);
        speed.addTransientModifier(new AttributeModifier(
            CAST_SLOW_ID, -0.35D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void clearSlow(final ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(CAST_SLOW_ID);
        }
    }

    private static void sendCastingState(
        final ServerPlayer player,
        final @Nullable Spell spell,
        final int total,
        final int remaining,
        final boolean channeled
    ) {
        ServerPlayNetworking.send(player, new CastingStatePayload(
            spell == null ? "" : spell.id().toString(), total, remaining, channeled));
    }

    private static void message(final ServerPlayer player, final String key, final ChatFormatting color) {
        message(player, Component.translatable(key), color);
    }

    private static void message(final ServerPlayer player, final Component text, final ChatFormatting color) {
        player.sendSystemMessage(text.copy().withStyle(color), true);
    }

    private record Cooldown(long end, int total) {}

    public static final class FollowUp {
        private final Spell spell;
        private final ResourceKey<Level> dimension;
        private final int level;
        private long expiryTick;
        private int windowTicks = 1;
        private @Nullable Predicate<ServerPlayer> action;

        private FollowUp(final Spell spell, final ResourceKey<Level> dimension, final int level) {
            this.spell = spell;
            this.dimension = dimension;
            this.level = level;
        }
    }

    private static final class Holding {
        final ChargeSpell spell;
        final ItemStack source;
        final CastOrigin origin;
        final long startTick;
        final ResourceKey<Level> dimension;
        final int level;
        final double manaPaid;

        Holding(
            final ChargeSpell spell,
            final ItemStack source,
            final CastOrigin origin,
            final long startTick,
            final ResourceKey<Level> dimension,
            final int level,
            final double manaPaid
        ) {
            this.spell = spell;
            this.source = source;
            this.origin = origin;
            this.startTick = startTick;
            this.dimension = dimension;
            this.level = level;
            this.manaPaid = manaPaid;
        }
    }

    private static final class Casting {
        final Spell spell;
        final ItemStack source;
        final long startTick;
        final long finishTick;
        final int totalTicks;
        final double manaPaid;
        long nextChannelTick;

        Casting(
            final Spell spell,
            final ItemStack source,
            final long startTick,
            final long finishTick,
            final int totalTicks,
            final long nextChannelTick,
            final double manaPaid
        ) {
            this.manaPaid = manaPaid;
            this.spell = spell;
            this.source = source;
            this.startTick = startTick;
            this.finishTick = finishTick;
            this.totalTicks = totalTicks;
            this.nextChannelTick = nextChannelTick;
        }
    }

    private static final class MultiCasting {
        final MultiCastSpell spell;
        final ResourceKey<Level> dimension;
        final int level;
        final int total;
        int castsUsed;
        long expiryTick;

        MultiCasting(final MultiCastSpell spell, final ResourceKey<Level> dimension, final int level) {
            this.spell = spell;
            this.dimension = dimension;
            this.level = level;
            this.total = spell.casts(level);
        }
    }
}
