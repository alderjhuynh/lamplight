package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.BloodhoundPayload;
import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.FolioDamageTypes;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.server.TimedBuffs;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class BloodhoundSpell extends Spell {
    private static final int SYNC_EVERY = 2;

    private static final int FRENZY_MAX_STACKS = 5;
    private static final int FRENZY_DURATION_TICKS = 4 * 20;
    private static final double FRENZY_ATTACK_SPEED_PER_STACK = 0.06D;
    private static final double FRENZY_MOVE_SPEED_PER_STACK = 0.04D;
    private static final Identifier FRENZY_ATTACK_SPEED = Folio.id("bloodhound_frenzy_attack_speed");
    private static final Identifier FRENZY_MOVE_SPEED = Folio.id("bloodhound_frenzy_move_speed");

    private static final class Cadence {
        int stacks;
        long expiresAt;
    }

    private static final class Quarry {
        final UUID id;
        final long hitTick;
        ServerLevel level;
        BlockPos pos;
        boolean dead;

        Quarry(final LivingEntity entity, final ServerLevel level) {
            this.id = entity.getUUID();
            this.hitTick = level.getGameTime();
            this.level = level;
            this.pos = entity.blockPosition();
        }

        void refresh(final ServerLevel from) {
            Entity entity = from.getEntityInAnyDimension(id);
            if (entity != null && entity.level() instanceof ServerLevel at) {
                level = at;
                pos = entity.blockPosition();
            }
        }
    }

    private static final Map<UUID, Quarry> LAST_HIT = new HashMap<>();
    private static final Map<UUID, Quarry> HUNTS = new HashMap<>();
    private static final Map<UUID, Cadence> FRENZY = new HashMap<>();

    BloodhoundSpell() {
        super(Folio.id("bloodhound"), Component.translatable("spell.lamplight.bloodhound"),
            SpellSchool.BLOOD, 16, 0, 20 * 45, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.CLENCH; }
    static int duration(final int level) { return tier(level, 20 * 15, 20 * 20, 20 * 30, 20 * 40, 20 * 60); }

    @SuppressWarnings("unused")
    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        Quarry quarry = LAST_HIT.get(player.getUUID());
        if (quarry == null || quarry.dead) {
            SpellKit.fail(caster, "bloodhound.no_quarry");
            return;
        }
        int spellLevel = levelOf(sourceItem);
        Cadence cadence = new Cadence();
        TimedBuffs.Buff buff = TimedBuffs.start(player, this, spellLevel, duration(spellLevel), true, new TimedBuffs.Listener() {
            @Override
            public void onTick(final ServerPlayer p, final TimedBuffs.Buff b) {
                if (quarry.dead) {
                    SpellKit.fail(p, "bloodhound.quarry_lost");
                    TimedBuffs.end(p, BloodhoundSpell.this);
                } else {
                    if (cadence.stacks > 0 && p.level().getGameTime() >= cadence.expiresAt) {
                        cadence.stacks = 0;
                        applyFrenzy(p, 0);
                    }
                    if (p.tickCount % SYNC_EVERY == 0) {
                        sync(p, quarry);
                    }
                }
            }

            @Override
            public void onEnd(final ServerPlayer p, final TimedBuffs.Buff b, final boolean expired) {
                cadence.stacks = 0;
                applyFrenzy(p, 0);
                FRENZY.remove(p.getUUID(), cadence);
                HUNTS.remove(p.getUUID(), quarry);
                send(p, new BloodhoundPayload(false, false, quarry.id, BlockPos.ZERO));
            }
        });
        buff.state = cadence;
        FRENZY.put(player.getUUID(), cadence);
        HUNTS.put(player.getUUID(), quarry);
        sync(player, quarry);
        player.connection.send(new ClientboundSoundPacket(
            BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.WARDEN_HEARTBEAT), SoundSource.PLAYERS,
            player.getX(), player.getY(), player.getZ(), 1.2F, 0.7F, level.getRandom().nextLong()));
    }

    private static void sync(final ServerPlayer player, final Quarry quarry) {
        quarry.refresh(player.level());
        send(player, new BloodhoundPayload(true, quarry.level == player.level(), quarry.id, quarry.pos));
    }

    private static void send(final ServerPlayer player, final BloodhoundPayload payload) {
        if (player.connection != null) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    static void registerHooks() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            record(entity, source);
            buildFrenzy(entity, source, damageTaken);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            record(entity, source);
            markDead(entity.getUUID());
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity.getRemovalReason() != null && entity.getRemovalReason().shouldDestroy()) {
                markDead(entity.getUUID());
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUUID();
            LAST_HIT.remove(id);
            FRENZY.remove(id);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            LAST_HIT.clear();
            HUNTS.clear();
            FRENZY.clear();
        });
    }

    private static void buildFrenzy(final LivingEntity victim, final DamageSource source, final float taken) {
        if (taken <= 0.0F || !(source.getEntity() instanceof ServerPlayer caster)
            || source.is(FolioDamageTypes.BLEED) || source.is(FolioDamageTypes.BURN)
            || source.is(FolioDamageTypes.SHOCK_CHAIN) || source.is(DamageTypes.THORNS)) {
            return;
        }
        Quarry quarry = HUNTS.get(caster.getUUID());
        if (quarry == null || quarry.dead || !quarry.id.equals(victim.getUUID())) {
            return;
        }
        Cadence cadence = FRENZY.get(caster.getUUID());
        if (cadence == null) {
            return;
        }
        long now = caster.level().getGameTime();
        if (cadence.stacks > 0 && now >= cadence.expiresAt) {
            cadence.stacks = 0;
        }
        if (cadence.stacks < FRENZY_MAX_STACKS) {
            cadence.stacks++;
        }
        cadence.expiresAt = now + FRENZY_DURATION_TICKS;
        applyFrenzy(caster, cadence.stacks);
    }

    private static void applyFrenzy(final Player caster, final int stacks) {
        AttributeInstance attackSpeed = caster.getAttribute(Attributes.ATTACK_SPEED);
        if (attackSpeed != null) {
            attackSpeed.removeModifier(FRENZY_ATTACK_SPEED);
            if (stacks > 0) {
                attackSpeed.addTransientModifier(new AttributeModifier(
                    FRENZY_ATTACK_SPEED, stacks * FRENZY_ATTACK_SPEED_PER_STACK,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
        AttributeInstance moveSpeed = caster.getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveSpeed != null) {
            moveSpeed.removeModifier(FRENZY_MOVE_SPEED);
            if (stacks > 0) {
                moveSpeed.addTransientModifier(new AttributeModifier(
                    FRENZY_MOVE_SPEED, stacks * FRENZY_MOVE_SPEED_PER_STACK,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    private static void record(final LivingEntity victim, final DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer attacker) || attacker == victim
            || !(victim.level() instanceof ServerLevel level)
            || source.is(FolioDamageTypes.BLEED) || source.is(FolioDamageTypes.BURN)
            || source.is(FolioDamageTypes.SHOCK_CHAIN) || source.is(DamageTypes.THORNS)) {
            return;
        }
        Quarry previous = LAST_HIT.get(attacker.getUUID());
        if (previous == null || previous.hitTick != level.getGameTime()) {
            LAST_HIT.put(attacker.getUUID(), new Quarry(victim, level));
        }
    }

    private static void markDead(final UUID id) {
        for (Map<UUID, Quarry> map : List.of(LAST_HIT, HUNTS)) {
            for (Quarry quarry : map.values()) {
                if (quarry.id.equals(id)) {
                    quarry.dead = true;
                }
            }
        }
    }
}
