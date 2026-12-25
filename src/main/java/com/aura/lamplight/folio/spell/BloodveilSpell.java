package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.server.BloodveilState;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.SpellKit;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class BloodveilSpell extends ChanneledSpell {
    private static final ResourceKey<DamageType> UNVEILED =
        ResourceKey.create(Registries.DAMAGE_TYPE, Folio.id("bloodveil"));

    private static final int BLOOD = Fx.Palette.BLOOD.primary();
    private static final int BRIGHT = Fx.Palette.BLOOD.highlight();
    private static final int DEEP = Fx.Palette.BLOOD.deep();
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    public BloodveilSpell() {
        super(Folio.id("bloodveil"), Component.translatable("spell.lamplight.bloodveil"),
            SpellSchool.BLOOD, 24, 0.5D, 20 * 30, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.CLENCH; }
    @Override public int maxChannelTicks(final int level) { return tier(level, 20 * 6, 20 * 8, 20 * 12, 20 * 16, 20 * 22); }
    @Override public double manaPerTick(final int level) { return tierD(level, 0.6D, 0.5D, 0.45D, 0.4D, 0.35D); }

    @Override
    public int cooldownTicks(final int level, final int activeTicks) {
        return Math.min(cooldownTicks(level), 20 * 5 + activeTicks * 2);
    }

    @Override
    protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int spellLevel) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        mist(level, player.position());
        SpellKit.sound(level, player.position(), SoundEvents.SCULK_CLICKING, 1.0F, 0.6F);
        BloodveilState.set(player, true);
        ownSound(player, SoundEvents.AMBIENT_CAVE, 0.6F, 0.5F);
    }

    @Override
    protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin,
                                  final int spellLevel, final int heldTicks, final int remaining) {
        if (!(caster instanceof ServerPlayer player) || !BloodveilState.isVeiled(player)) {
            return false;
        }
        if (heldTicks % 30 == 0) {
            ownSound(player, net.minecraft.core.Holder.direct(SoundEvents.WARDEN_HEARTBEAT), 0.7F, 1.0F);
        }
        if (remaining == 40) {
            player.sendSystemMessage(Component.translatable("message.lamplight.spell.bloodveil.fading").withStyle(ChatFormatting.DARK_RED), true);
        }
        return true;
    }

    @Override
    protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
        if (!BloodveilState.isVeiled(caster)) {
            return;
        }
        BloodveilState.set(caster, false);
        mist(level, caster.position());
        SpellKit.sound(level, caster.position(), SoundEvents.SCULK_CLICKING_STOP, 1.0F, 0.7F);
    }

    private static void smoke(final ServerLevel level, final Vec3 at) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 24; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double out = random.nextDouble() * 0.35D;
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                at.x + cos * out, at.y + random.nextDouble() * 1.6D, at.z + sin * out,
                0, cos * 0.02D, 0.01D, sin * 0.02D, 1.0D);
        }
    }

    private static void mist(final ServerLevel level, final Vec3 at) {
        smoke(level, at);
        Fx fx = Fx.on(level);
        Vec3 chest = at.add(0.0D, 1.0D, 0.0D);
        fx.flash(chest, BRIGHT, 2.5F, 5);
        fx.ring(FxSprite.RING_SOFT, at.add(0.0D, 0.1D, 0.0D), UP, BLOOD, 2.2F, 12);
        fx.glyph(FxSprite.VORTEX, at.add(0.0D, 0.05D, 0.0D), UP, DEEP, 1.8F, 14);
        for (int i = 0; i < 10; i++) {
            fx.puff(chest.add(Fx.randomDirection(level.getRandom()).scale(0.4D)), i % 2 == 0 ? BLOOD : DEEP, 1.2F, 18,
                Fx.randomDirection(level.getRandom()).scale(0.05D), false);
        }
    }

    public static void breakVeil(final ServerPlayer player) {
        if (!BloodveilState.isVeiled(player)) {
            return;
        }
        FolioCastHandler.cancelHold(player, false);
        if (BloodveilState.isVeiled(player)) {
            BloodveilState.set(player, false);
        }
        player.sendSystemMessage(Component.translatable("message.lamplight.spell.bloodveil.broken").withStyle(ChatFormatting.DARK_RED), true);
    }

    private static boolean isHit(final ServerPlayer victim, final DamageSource source) {
        Entity direct = source.getDirectEntity();
        Entity causing = source.getEntity();
        return (direct != null && direct != victim) || (causing != null && causing != victim);
    }

    private static void unveilAndKill(final ServerLevel level, final ServerPlayer player, final DamageSource original) {
        breakVeil(player);
        DamageSource sentence = new DamageSource(
            level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(UNVEILED),
            original.getDirectEntity(), original.getEntity());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.6F, 1.6F);
        player.hurtServer(level, sentence, Float.MAX_VALUE);
        if (!player.isDeadOrDying()) {
            player.getCombatTracker().recordDamage(sentence, Float.MAX_VALUE);
            player.setHealth(0.0F);
            player.die(sentence);
        }
    }

    public static void registerHooks() {
        BloodveilState.init();

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (source.getEntity() instanceof ServerPlayer attacker && attacker != entity && BloodveilState.isVeiled(attacker)) {
                breakVeil(attacker);
            }
            if (entity instanceof ServerPlayer victim && BloodveilState.isVeiled(victim)
                && victim.level() instanceof ServerLevel level
                && isHit(victim, source)
                && !victim.getAbilities().invulnerable && !victim.isSpectator()) {
                unveilAndKill(level, victim, source);
                return false;
            }
            return true;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
            if (!world.isClientSide() && player instanceof ServerPlayer sp && BloodveilState.isVeiled(sp)) {
                breakVeil(sp);
            }
            return InteractionResult.PASS;
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Projectile projectile && projectile.tickCount == 0
                && projectile.getOwner() instanceof ServerPlayer owner && BloodveilState.isVeiled(owner)
                && !projectile.getType().equals(EntityTypes.FISHING_BOBBER)
                && !projectile.getType().equals(EntityTypes.ENDER_PEARL)) {
                breakVeil(owner);
            }
        });
    }

    private static void ownSound(final ServerPlayer player, final net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound,
                                 final float volume, final float pitch) {
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
            sound, SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }
}
