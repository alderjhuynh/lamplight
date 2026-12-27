package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.GaleWheelPayload;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GaleWheelSpell extends ChanneledSpell {

    public static final int HIT_INTERVAL = 5;
    private static final int SYNC_INTERVAL = 10;
    private static final int SYNC_LIFETIME = 15;
    private static final int SWIRL_EVERY_HITS = 4;

    private static final Map<UUID, ItemStack> SPINNING = new ConcurrentHashMap<>();

    public GaleWheelSpell() {
        super(Folio.id("gale_wheel"), Component.translatable("spell.lamplight.gale_wheel"),
            SpellSchool.WIND, 12, 0.5D, 20 * 10, false);
    }

    public static void registerHooks() {
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) ->
            !level.isClientSide() && SPINNING.containsKey(player.getUUID())
                ? InteractionResult.FAIL
                : InteractionResult.PASS);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SPINNING.clear());
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.PALM; }
    @Override public int maxChannelTicks(final int level) { return tier(level, 60, 70, 80, 90, 100); }
    @Override public double manaPerTick(final int level) { return tierD(level, 0.6D, 0.55D, 0.5D, 0.45D, 0.4D); }

    public static float damageShare(final int level) {
        return (float) tierD(level, 0.3D, 0.35D, 0.4D, 0.45D, 0.5D);
    }

    @Override
    public int cooldownTicks(final int level, final int activeTicks) {
        return Math.min(cooldownTicks(level), 20 * 3 + activeTicks * 2);
    }

    public static float baseDamage(final Player caster, final ItemStack stack) {
        double[] sums = {0.0D, 0.0D, 1.0D};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (!attribute.equals(Attributes.ATTACK_DAMAGE)) {
                return;
            }
            switch (modifier.operation()) {
                case ADD_VALUE -> sums[0] += modifier.amount();
                case ADD_MULTIPLIED_BASE -> sums[1] += modifier.amount();
                case ADD_MULTIPLIED_TOTAL -> sums[2] *= 1.0D + modifier.amount();
            }
        });
        double flat = caster.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) + sums[0];
        return (float) Math.max(0.0D, flat * (1.0D + sums[1]) * sums[2]);
    }

    @Override
    protected void channelStart(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin, final int spellLevel) {
        if (!(caster instanceof ServerPlayer player)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            SpellKit.fail(player, "gale_wheel.empty_hand");
            return;
        }
        SPINNING.put(player.getUUID(), held.copy());
        sync(player, spellLevel, SYNC_LIFETIME);
        SpellKit.sound(level, player, SoundEvents.WIND_CHARGE_THROW, 0.9F, 0.8F);
        SpellKit.sound(level, player, SoundEvents.BREEZE_JUMP, 0.6F, 1.5F);
    }

    @Override
    protected boolean channelTick(final ServerLevel level, final Player caster, final ItemStack source, final CastOrigin origin,
                                  final int spellLevel, final int heldTicks, final int remaining) {
        if (!(caster instanceof ServerPlayer player)) {
            return false;
        }
        ItemStack started = SPINNING.get(player.getUUID());
        ItemStack held = player.getMainHandItem();
        if (started == null || held.isEmpty() || !ItemStack.isSameItem(started, held) || player.isSleeping()) {
            return false;
        }
        if (heldTicks % SYNC_INTERVAL == 0) {
            sync(player, spellLevel, SYNC_LIFETIME);
        }
        if (heldTicks < GaleWheelGeometry.SPIN_UP_TICKS) {
            return true;
        }
        int sinceSpunUp = heldTicks - GaleWheelGeometry.SPIN_UP_TICKS;
        if (sinceSpunUp % GaleWheelGeometry.SPIN_UP_TICKS == 0) {
            GaleWheelAim aim = GaleWheelAim.of(player, 1.0F);
            SpellKit.sound(level, aim.center(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.45F,
                1.35F + level.getRandom().nextFloat() * 0.2F);
        }
        if (sinceSpunUp % HIT_INTERVAL == 0) {
            hit(level, player, held, spellLevel, sinceSpunUp / HIT_INTERVAL);
        }
        return true;
    }

    private static void hit(final ServerLevel level, final ServerPlayer player, final ItemStack held,
                            final int spellLevel, final int pulse) {
        float damage = baseDamage(player, held) * damageShare(spellLevel);
        GaleWheelAim aim = GaleWheelAim.of(player, 1.0F);
        double radius = GaleWheelGeometry.radius(spellLevel);
        Vec3 c = aim.center();
        Vec3 axis = aim.axis();
        int stacks = pulse % SWIRL_EVERY_HITS == 0 ? 1 : 0;
        for (LivingEntity target : SpellCombat.harmableNear(level, player, c, radius + GaleWheelGeometry.HALF_DEPTH)) {
            AABB box = target.getBoundingBox();
            double x = Mth.clamp(c.x, box.minX, box.maxX) - c.x;
            double y = Mth.clamp(c.y, box.minY, box.maxY) - c.y;
            double z = Mth.clamp(c.z, box.minZ, box.maxZ) - c.z;
            if (!GaleWheelGeometry.inWheel(x, y, z, axis.x, axis.y, axis.z, radius)
                || !SpellCombat.hasLineOfSight(level, player.getEyePosition(), target)) {
                continue;
            }
            if (SpellCombat.damageNoKnockback(level, player, target, SpellSchool.WIND, damage, stacks)) {
                Vec3 at = box.getCenter();
                level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.2D, 0.3D, 0.2D, 0.25D);
                level.sendParticles(ParticleTypes.SMALL_GUST, at.x, at.y, at.z, 1, 0.15D, 0.2D, 0.15D, 0.0D);
                SpellKit.sound(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 0.6F, 1.3F);
            }
        }
    }

    @Override
    protected void channelEnd(final ServerLevel level, final Player caster, final CastOrigin origin, final int spellLevel) {
        if (SPINNING.remove(caster.getUUID()) == null || !(caster instanceof ServerPlayer player)) {
            return;
        }
        sync(player, spellLevel, 0);
        SpellKit.sound(level, player, SoundEvents.BREEZE_LAND, 0.7F, 1.4F);
    }

    private static void sync(final ServerPlayer player, final int spellLevel, final int ticks) {
        GaleWheelPayload payload = new GaleWheelPayload(player.getId(), spellLevel, ticks);
        if (ServerPlayNetworking.canSend(player, GaleWheelPayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
        }
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            if (viewer != player && ServerPlayNetworking.canSend(viewer, GaleWheelPayload.TYPE)) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }
}
