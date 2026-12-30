package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.spell.SpellAim;
import com.aura.lamplight.folio.FlameStrikeSwingPayload;
import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.particle.FlameStrikeParticleOptions;
import com.aura.lamplight.folio.sound.FolioSounds;
import com.aura.lamplight.folio.spell.FlameStrikeSpell;
import com.aura.lamplight.folio.spell.SpellSchool;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class FlameStrikeHandler {

    private FlameStrikeHandler() {}

    private static final double STRIKE_DISTANCE = 2.6D;
    private static final double STRIKE_RADIUS = 2.6D;
    private static final float DAMAGE = 3.0F;
    private static final float IGNITE_SECONDS = 3.0F;

    private static final Map<UUID, Window> WINDOWS = new HashMap<>();
    private static final List<ServerPlayer> PENDING_STRIKES = new ArrayList<>();

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(FlameStrikeHandler::tick);
        ServerPlayNetworking.registerGlobalReceiver(FlameStrikeSwingPayload.TYPE,
            (payload, context) -> context.server().execute(() ->
                onAttack(context.player())));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            end(handler.getPlayer().getUUID()));
    }

    public static void begin(final ServerLevel level, final ServerPlayer caster, final int spellLevel) {
        end(caster.getUUID());

        int windowTicks = FlameStrikeSpell.windowTicks(spellLevel);
        int maxStrikes = FlameStrikeSpell.strikes(spellLevel);
        int attacksPerStrike = FlameStrikeSpell.attacksPerStrike(spellLevel);

        ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            bossBarName(maxStrikes, windowTicks),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.PROGRESS
        );
        bossBar.setProgress(1.0F);
        bossBar.addPlayer(caster);

        WINDOWS.put(caster.getUUID(), new Window(
            level.dimension(),
            level.getGameTime() + windowTicks,
            bossBar,
            windowTicks,
            maxStrikes,
            attacksPerStrike
        ));

        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
            FolioSounds.FLAME_STRIKE_CAST, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void onAttack(final ServerPlayer player) {
        Window window = WINDOWS.get(player.getUUID());
        if (window == null) {
            return;
        }

        if (player.level().dimension() != window.dimension
            || !player.isAlive()
            || player.isRemoved()
            || player.isSpectator()) {
            end(player.getUUID());
            return;
        }

        long now = player.level().getGameTime();
        if (now >= window.expiresAt) {
            end(player.getUUID());
            return;
        }

        window.attacks++;
        if (window.attacks % window.attacksPerStrike != 0) {
            return;
        }
        com.aura.lamplight.puppeteer.PlayerAnimationTracker.claim(player, com.aura.lamplight.puppeteer.Puppeteer.id("flame_strike"), "attack");

        PENDING_STRIKES.add(player);
        window.strikes++;
        if (window.strikes >= window.maxStrikes) {
            end(player.getUUID());
        }
    }

    private static void tick(final MinecraftServer server) {
        resolvePendingStrikes();

        if (WINDOWS.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<UUID, Window>> iterator = WINDOWS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Window> entry = iterator.next();
            Window window = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null
                || !player.isAlive()
                || player.isRemoved()
                || player.level().dimension() != window.dimension
                || player.level().getGameTime() >= window.expiresAt) {
                window.bossBar.removeAllPlayers();
                iterator.remove();
                continue;
            }

            long remaining = window.expiresAt - player.level().getGameTime();
            window.bossBar.setProgress(Mth.clamp(remaining / (float) window.durationTicks, 0.0F, 1.0F));
            window.bossBar.setName(bossBarName(window.maxStrikes - window.strikes, remaining));
        }
    }

    private static void end(final UUID playerId) {
        Window window = WINDOWS.remove(playerId);
        if (window != null) {
            window.bossBar.removeAllPlayers();
        }
    }

    private static Component bossBarName(final int slashesLeft, final long remainingTicks) {
        return Component.translatable("bossbar.lamplight.flame_strike",
            slashesLeft, (int) ((remainingTicks + 19L) / 20L));
    }

    private static void resolvePendingStrikes() {
        if (PENDING_STRIKES.isEmpty()) {
            return;
        }

        List<ServerPlayer> pending = List.copyOf(PENDING_STRIKES);
        PENDING_STRIKES.clear();
        for (ServerPlayer player : pending) {
            if (player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && player.level() instanceof ServerLevel level) {
                strike(level, player);
            }
        }
    }

    private static void strike(final ServerLevel level, final ServerPlayer caster) {
        Vec3 look = SpellAim.direction(caster, 1.0F).normalize();
        Vec3 center = strikeCenter(level, caster, look);

        level.sendParticles(new FlameStrikeParticleOptions(look),
            center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.FLAME,
            center.x, center.y, center.z, 24, 0.55D, 0.8D, 0.55D, 0.06D);
        level.sendParticles(ParticleTypes.LAVA,
            center.x, center.y, center.z, 6, 0.35D, 0.5D, 0.35D, 0.0D);
        level.sendParticles(ParticleTypes.SMOKE,
            center.x, center.y + 0.4D, center.z, 10, 0.45D, 0.55D, 0.45D, 0.02D);

        level.playSound(null, center.x, center.y, center.z,
            FolioSounds.FLAME_STRIKE_HIT, SoundSource.PLAYERS, 1.0F,
            0.95F + caster.getRandom().nextFloat() * 0.1F);

        AABB area = new AABB(center, center).inflate(STRIKE_RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
            entity -> entity != caster
                && entity.isAlive()
                && !entity.isSpectator()
                && !(entity instanceof ArmorStand))) {
            if (!hasLineOfSight(level, caster, center, target)) {
                continue;
            }

            target.hurtServer(level,
                new com.aura.lamplight.folio.effect.SpellMagicSource(level, caster, caster), DAMAGE);
            target.igniteForSeconds(IGNITE_SECONDS);
            SchoolEffects.onSpellDamage(SpellSchool.FLAME, caster, target, 1);
        }
    }

    private static Vec3 strikeCenter(
        final ServerLevel level,
        final ServerPlayer caster,
        final Vec3 look
    ) {
        Vec3 eye = caster.getEyePosition();
        Vec3 wanted = eye.add(look.scale(STRIKE_DISTANCE));

        BlockHitResult hit = level.clip(new ClipContext(
            eye, wanted, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() == HitResult.Type.MISS) {
            return wanted;
        }

        double distance = Math.max(0.9D, eye.distanceTo(hit.getLocation()) - 0.4D);
        return eye.add(look.scale(distance));
    }

    private static boolean hasLineOfSight(
        final ServerLevel level,
        final ServerPlayer caster,
        final Vec3 origin,
        final LivingEntity target
    ) {
        Vec3 targetCenter = target.getBoundingBox().getCenter();
        BlockHitResult hit = level.clip(new ClipContext(
            origin, targetCenter, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return hit.getType() == HitResult.Type.MISS
            || hit.getLocation().distanceToSqr(origin) >= targetCenter.distanceToSqr(origin);
    }

    private static final class Window {
        final ResourceKey<Level> dimension;
        final long expiresAt;
        final ServerBossEvent bossBar;
        final int durationTicks;
        final int maxStrikes;
        final int attacksPerStrike;
        int attacks;
        int strikes;

        Window(
            final ResourceKey<Level> dimension,
            final long expiresAt,
            final ServerBossEvent bossBar,
            final int durationTicks,
            final int maxStrikes,
            final int attacksPerStrike
        ) {
            this.dimension = dimension;
            this.expiresAt = expiresAt;
            this.bossBar = bossBar;
            this.durationTicks = durationTicks;
            this.maxStrikes = maxStrikes;
            this.attacksPerStrike = attacksPerStrike;
        }
    }
}
