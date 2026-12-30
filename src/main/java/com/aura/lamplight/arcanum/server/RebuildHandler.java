package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@SuppressWarnings("all")
public final class RebuildHandler {
    private RebuildHandler() {}

    private static final ThreadLocal<Boolean> RECURSING = ThreadLocal.withInitial(() -> false);

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(RebuildHandler::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            clearPlayer(handler.getPlayer().getUUID());
            StunHandler.release(handler.getPlayer());
            LamplightGlow.remove(server, handler.getPlayer().getUUID());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(LamplightGlow::removeAll);
    }

    private static final Map<UUID, Integer> PENDING_TUITION = new HashMap<>();

    public static void clearPlayer(UUID uuid) {
        ArsenalHandler.clearPlayer(uuid);

        endBleed(uuid, null);

        STATIC_LAST_VICTIM.remove(uuid);
        STATIC_STREAK.remove(uuid);

        FLURRY_LAST_HIT.remove(uuid);
        FLURRY_STREAK.remove(uuid);

        FIRST_BLOOD_HIT.remove(uuid);

        LAST_MELEE_HIT.remove(uuid);
        FEINT_ARMED.remove(uuid);
        FEINT_CHIME_AT.remove(uuid);
        SWING_SCALE.remove(uuid);

        RIPOSTE_WINDOW.remove(uuid);

        RIPTIDE_AIR.remove(uuid);

        DEADEYE_SHOT.remove(uuid);
        MARKS.remove(uuid);
        CHAIN_LOAD_SHOTS.remove(uuid);
        CHAIN_LOAD_SNAPSHOT.remove(uuid);

        STORM_COIL_HITS.remove(uuid);
        STORM_COIL_CHARGES.remove(uuid);
        RAMPART_STILL.remove(uuid);
        RAMPART_POS.remove(uuid);
        ArmorEffects.clearPlayer(uuid);
        WHIRL_SWEEP.remove(uuid);
        ADRENALINE_COOLDOWN.remove(uuid);
        ADRENALINE_TRIPPED.remove(uuid);
        JOCKEY_LAST_MOUNT.remove(uuid);
    }

    private static final ThreadLocal<Object[]> HURT_HANDLED = new ThreadLocal<>();

    public static void markHurtHandled(LivingEntity victim, DamageSource source) {
        HURT_HANDLED.set(new Object[] {victim, source});
    }

    public static boolean consumeHurtHandled(LivingEntity victim, DamageSource source) {
        Object[] h = HURT_HANDLED.get();
        if (h != null && h[0] == victim && h[1] == source) {
            HURT_HANDLED.remove();
            return true;
        }
        return false;
    }

    public static boolean isRecursing() {
        return RECURSING.get();
    }

    public static boolean directHurt(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        RECURSING.set(true);
        try {
            return victim.hurtServer(level, source, amount);
        } finally {
            RECURSING.set(false);
        }
    }

    public static int armorLvl(LivingEntity entity, ResourceKey<Enchantment> key) {
        int best = 0;
        for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
                net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
            best = Math.max(best, lvl(entity.getItemBySlot(slot), key));
        }
        return best;
    }

    public static float modifyIncoming(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        if (amount <= 0.0F) return amount;
        float reduced = amount;

        if (armorLvl(victim, ArcanumEnchantments.KILN) > 0 && victim.isOnFire()
                && source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
            reduced *= 0.75F;
        }

        if (victim instanceof Player player) {

            int rampartLvl = armorLvl(player, ArcanumEnchantments.RAMPART);
            if (rampartLvl > 0 && RAMPART_STILL.getOrDefault(player.getUUID(), 0) >= 40) {
                reduced *= 1.0F - 0.08F * rampartLvl;
            }

            if (ArmorEffects.lastStandActive(player)) {
                reduced *= 0.80F;
            }

            if (armorLvl(player, ArcanumEnchantments.STICKY_LANDING) > 0
                    && source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) && reduced < 4.0F) {
                reduced = 0.0F;
            }
        }
        return ArsenalHandler.modifyDamage(level, victim, source, reduced);
    }

    public static int lvl(ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack == null || stack.isEmpty()) return 0;
        ItemEnchantments enchants = ArcanumEnchantmentHelper.getEnchantments(stack);
        for (Holder<Enchantment> holder : enchants.keySet()) {
            if (holder.unwrapKey().map(k -> k.equals(key)).orElse(false)) {
                return enchants.getLevel(holder);
            }
        }
        return 0;
    }

    public static void bonusDamage(ServerLevel level, LivingEntity target, LivingEntity attacker, float amount) {
        strike(level, target, procSource(level, attacker), amount);
    }

    public static DamageSource procSource(ServerLevel level, LivingEntity attacker) {
        return new DamageSource(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                .getOrThrow(ENCHANT_PROC), attacker);
    }

    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> ENCHANT_PROC =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
                    com.aura.lamplight.arcanum.Arcanum.id("enchant_proc"));

    private static void strike(ServerLevel level, LivingEntity target, DamageSource source, float amount) {
        if (RECURSING.get() || target == null || !target.isAlive()) return;
        RECURSING.set(true);
        try {
            target.invulnerableTime = 0;
            target.hurtServer(level, source, amount);
        } finally {
            RECURSING.set(false);
        }
    }

     public static void onHurt(ServerLevel level, LivingEntity victim, DamageSource source, float amount, boolean dealt) {
        if (RECURSING.get() || victim == null || !dealt) return;
        ArsenalHandler.onHurt(level, victim, source, amount, dealt);
        if (source.getEntity() instanceof LivingEntity attacker && attacker != victim) {
            handleAttackSide(level, attacker, source.getWeaponItem(), victim, source, amount);
        }
        handleVictimSide(level, victim, source, amount, dealt);
    }

    public static void onDeath(ServerLevel level, LivingEntity dead, DamageSource source) {
        if (RECURSING.get() || dead == null) return;
        ArsenalHandler.onDeath(level, dead, source);
        handleDeath(level, dead, source);
    }

    private static void tick(MinecraftServer server) {
        finaleTick();
        singeTick();
        rendTick(server);
        marksTick(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() instanceof ServerLevel level) tickPerPlayer(level, player);
        }
    }

    private static LivingEntity findLiving(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof LivingEntity living) return living;
        }
        return null;
    }

    private static final int REND_DURATION = 80;
    private static final Map<UUID, Integer> BLEED = new HashMap<>();
    private static final Map<UUID, ServerBossEvent> BLEED_BARS = new HashMap<>();

    private static void rendTick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Integer>> it = BLEED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            UUID victimId = entry.getKey();
            int ticks = entry.getValue() - 1;
            LivingEntity victim = findLiving(server, victimId);
            if (victim == null) {
                it.remove();
                endBleed(victimId, null);
                continue;
            }
            if (ticks <= 0) {
                bleedPulse(victim);
                it.remove();
                endBleed(victimId, null);
                continue;
            }
            entry.setValue(ticks);
            int elapsed = REND_DURATION - ticks;
            if (elapsed > 0 && elapsed % 40 == 0) {
                bleedPulse(victim);
                ServerBossEvent steppedBar = BLEED_BARS.get(victimId);
                if (steppedBar != null) steppedBar.setProgress(ticks / (float) REND_DURATION);
            }
            if (ticks % 20 == 0 && victim.level() instanceof ServerLevel level) {
                level.sendParticles(DustParticleOptions.REDSTONE, victim.getX(),
                        victim.getY(0.5D), victim.getZ(), 4, 0.25D, 0.3D, 0.25D, 0.0D);
            }
        }
    }

    private static void bleedPulse(LivingEntity victim) {
        if (!(victim.level() instanceof ServerLevel level)) return;
        strike(level, victim, level.damageSources().indirectMagic(victim, victim), 1.0F);
    }

    private static void startBleed(LivingEntity victim) {
        UUID id = victim.getUUID();
        BLEED.put(id, REND_DURATION);
        if (victim instanceof ServerPlayer player && !BLEED_BARS.containsKey(id)) {
            ServerBossEvent bar = new ServerBossEvent(id,
                    Component.translatable("lamplight.rend.title"),
                    net.minecraft.world.BossEvent.BossBarColor.RED, net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
            bar.setProgress(1.0F);
            bar.addPlayer(player);
            BLEED_BARS.put(id, bar);
        }
    }

    private static void endBleed(UUID id, ServerLevel level) {
        BLEED.remove(id);
        ServerBossEvent bar = BLEED_BARS.remove(id);
        if (bar != null) bar.removeAllPlayers();
    }

    private static void undertow(LivingEntity attacker, LivingEntity victim) {
        com.aura.lamplight.armory.ScytheItem.dragHitEntity(victim, attacker, com.aura.lamplight.armory.ScytheItem.CRIT_DRAG_FORCE);
    }

    private static void spite(ServerLevel level, LivingEntity attacker, LivingEntity victim, int lvl) {
        if (attacker.getHealth() >= attacker.getMaxHealth() * 0.5F) return;
        bonusDamage(level, victim, attacker, 1.5F * lvl);
    }

    private static final Map<UUID, Integer> RIPOSTE_WINDOW = new HashMap<>();

    private static void riposte(ServerLevel level, LivingEntity attacker, LivingEntity victim, float amount, int lvl) {
        UUID id = attacker.getUUID();
        Integer marked = RIPOSTE_WINDOW.get(id);
        int now = attacker.tickCount;
        if (marked == null || now - marked > 40) {
            if (marked != null) RIPOSTE_WINDOW.remove(id);
            return;
        }
        RIPOSTE_WINDOW.remove(id);
        bonusDamage(level, victim, attacker, amount * (0.30F * lvl));
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, victim.getX(), victim.getY(1.0D), victim.getZ(),
                10, 0.3D, 0.3D, 0.3D, 0.2D);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.NOTE_BLOCK_HAT.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.2F);
    }

    private static void reap(ServerLevel level, LivingEntity attacker, LivingEntity victim, float amount, int lvl) {
        double dx = victim.getX() - attacker.getX();
        double dz = victim.getZ() - attacker.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.01D) return;
        double px = victim.getX() + dx / len * 1.0D;
        double pz = victim.getZ() + dz / len * 1.0D;
        LivingEntity behind = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class,
                victim.getBoundingBox().inflate(1.5D),
                e -> e != victim && e != attacker && e.isAlive())) {
            double dist = candidate.distanceToSqr(px, victim.getY(0.5D), pz);
            if (dist < best) {
                best = dist;
                behind = candidate;
            }
        }
        if (behind == null) return;
        bonusDamage(level, behind, attacker, amount * 0.5F);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, behind.getX(), behind.getY(0.9D), behind.getZ(),
                1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    private static void splinter(ServerLevel level, LivingEntity attacker, LivingEntity victim) {
        if (!(victim instanceof Player blocker)) return;
        if (!blocker.isBlocking() || !(blocker.getUseItem().getItem() instanceof net.minecraft.world.item.ShieldItem)) return;
        ItemStack shield = blocker.getUseItem();
        blocker.stopUsingItem();
        ShieldCooldowns.extend(blocker, shield, 20);
        StunHandler.stun(blocker, 30);
        level.playSound(null, blocker.getX(), blocker.getY(), blocker.getZ(),
                SoundEvents.SHIELD_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    private static boolean stormbrandDamp(ServerLevel level, LivingEntity attacker, LivingEntity victim) {
        if (attacker.isInWaterOrRain() || victim.isInWaterOrRain()) return true;
        return level.isRainingAt(attacker.blockPosition()) || level.isRainingAt(victim.blockPosition());
    }

    private static final Map<UUID, Integer> RIPTIDE_AIR = new HashMap<>();
    private static final double COMETFALL_RADIUS = 7.0D;

    private static void cometfallTick(ServerLevel level, ServerPlayer player) {
        int cometLvl = lvl(player.getMainHandItem(), ArcanumEnchantments.COMETFALL);
        UUID id = player.getUUID();
        if (cometLvl <= 0) {
            RIPTIDE_AIR.remove(id);
            return;
        }
        Integer air = RIPTIDE_AIR.get(id);
        if (player.isAutoSpinAttack() && air == null) {
            air = 0;
            RIPTIDE_AIR.put(id, 0);
        }
        if (air == null) {
            return;
        }
        if (player.isInWater() || air > 200) {
            RIPTIDE_AIR.remove(id);
            return;
        }
        if (!player.onGround()) {
            RIPTIDE_AIR.put(id, air + 1);
            return;
        }
        RIPTIDE_AIR.remove(id);
        if (air < 5) {
            return;
        }
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(COMETFALL_RADIUS, 2.0D, COMETFALL_RADIUS),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
            double dx = target.getX() - player.getX();
            double dz = target.getZ() - player.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > COMETFALL_RADIUS) {
                continue;
            }
            if (len > 0.01D) {
                target.push(dx / len * 1.0D, 0.4D, dz / len * 1.0D);
                target.hurtMarked = true;
            }
            bonusDamage(level, target, player, 5.0F);
        }
        slamParticles(level, player.getX(), player.getY(), player.getZ(), 4.0D, 1.6D, 1.0D);
        for (double r = 2.0D; r <= COMETFALL_RADIUS; r += 1.75D) {
            int points = (int) (r * 6);
            for (int i = 0; i < points; i++) {
                double a = i * (Math.PI * 2.0D / points);
                level.sendParticles(ParticleTypes.POOF, player.getX() + Math.cos(a) * r, player.getY() + 0.2D,
                        player.getZ() + Math.sin(a) * r, 1, 0.0, 0.05, 0.0, 0.02);
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.MACE_SMASH_GROUND, net.minecraft.sounds.SoundSource.PLAYERS, 1.2F, 0.9F);
    }

    private static final int FEINT_WINDOW_TICKS = 40;
    private static final int FEINT_CHIME_COOLDOWN_TICKS = 8;
    private static final Map<UUID, Integer> LAST_MELEE_HIT = new HashMap<>();
    private static final Map<UUID, Integer> FEINT_ARMED = new HashMap<>();
    private static final Map<UUID, Integer> FEINT_CHIME_AT = new HashMap<>();

    public static void noteAttackAttempt(Player player) {
        LAST_MELEE_HIT.put(player.getUUID(), player.tickCount);
    }

    public static void onSwing(Player player, net.minecraft.world.InteractionHand hand) {
        if (hand != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        UUID id = player.getUUID();
        Integer lastHit = LAST_MELEE_HIT.get(id);
        if (lastHit != null && lastHit == player.tickCount) return;
        if (lvl(player.getMainHandItem(), ArcanumEnchantments.FEINT) <= 0) {
            FEINT_ARMED.remove(id);
            return;
        }
        FEINT_ARMED.put(id, player.tickCount);
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.aura.lamplight.puppeteer.PlayerAnimationTracker.claim(serverPlayer, com.aura.lamplight.puppeteer.Puppeteer.id("feint"), "attack");
        }
        if (player instanceof ServerPlayer sp
                && lvl(player.getMainHandItem(), ArcanumEnchantments.QUICKDRAW) > 0) {
            ArsenalHandler.flicker(sp, player.getMainHandItem());
        }
        if (!(player.level() instanceof ServerLevel level)) return;
        Integer lastChime = FEINT_CHIME_AT.get(id);
        if (lastChime != null && player.tickCount - lastChime < FEINT_CHIME_COOLDOWN_TICKS) return;
        FEINT_CHIME_AT.put(id, player.tickCount);
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.7F);
        level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getEyeY() - 0.3D, player.getZ(),
                6, 0.35D, 0.2D, 0.35D, 0.3D);
    }

    private static void feint(ServerLevel level, LivingEntity attacker, LivingEntity victim, float amount, int lvl) {
        UUID id = attacker.getUUID();
        Integer armed = FEINT_ARMED.remove(id);
        if (armed == null || attacker.tickCount - armed > FEINT_WINDOW_TICKS) {
            return;
        }
        bonusDamage(level, victim, attacker, amount * 0.60F);
        level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(1.0D), victim.getZ(),
                14, 0.3D, 0.3D, 0.3D, 0.35D);
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, victim.getX(), victim.getY(1.0D), victim.getZ(),
                10, 0.3D, 0.3D, 0.3D, 0.2D);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 1.3F);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.NOTE_BLOCK_CHIME.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    private static double heavyFallBonus(double fall) {
        if (fall <= 3.0D) return 2.0D * fall;
        if (fall <= 8.0D) return 6.0D + (fall - 3.0D);
        return 11.0D + 0.5D * (fall - 8.0D);
    }

    static void slamParticles(ServerLevel level, double x, double y, double z, double fall,
                                  double scale, double spread) {
        BlockPos below = BlockPos.containing(x, y - 0.5D, z);
        BlockState ground = level.getBlockState(below);
        if (ground.isAir()) return;

        BlockParticleOption pillar = new BlockParticleOption(ParticleTypes.DUST_PILLAR, ground);
        RandomSource rand = level.getRandom();
        int count = (int) Mth.clamp(60.0D * fall * scale, 30.0D, 400.0D);
        double radius = 1.5D + 0.5D * Math.min(fall * scale, 4.0D);
        double gy = below.getY() + 1.0D;

        for (int i = 0; i < count / 3; i++) {
            level.sendParticles(pillar, x + rand.nextGaussian() * 0.5D, gy, z + rand.nextGaussian() * 0.5D,
                    0, rand.nextGaussian() * 0.2D, rand.nextGaussian() * 0.2D, rand.nextGaussian() * 0.2D, 1.0D);
        }

        for (int i = 0; i < count / 1.5D; i++) {
            level.sendParticles(pillar,
                    x + radius * Math.cos(i) + rand.nextGaussian() * 0.35D, gy,
                    z + radius * Math.sin(i) + rand.nextGaussian() * 0.35D,
                    0, rand.nextGaussian() * 0.05D, rand.nextGaussian() * 0.05D, rand.nextGaussian() * 0.05D, 1.0D);
        }
    }

    private static void heavy(ServerLevel level, LivingEntity attacker, LivingEntity victim, int lvl) {
        double fall = attacker.fallDistance;
        bonusDamage(level, victim, attacker, (float) heavyFallBonus(fall));
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 0, true, false, true));
       slamParticles(level, victim.getX(), victim.getY(), victim.getZ(), fall, 1.0D, 0.3D);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.MACE_SMASH_GROUND, net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    private static final Map<UUID, Integer> FLURRY_LAST_HIT = new HashMap<>();
    private static final Map<UUID, Integer> FLURRY_STREAK = new HashMap<>();

    private static final int FLURRY_MAX_STREAK = 5;
    private static final double FLURRY_SPEED_PER_LEVEL_PER_HIT = 0.10D;

    private static void flurry(LivingEntity attacker, int lvl) {
        UUID id = attacker.getUUID();
        int now = attacker.tickCount;
        Integer last = FLURRY_LAST_HIT.get(id);
        int previous = FLURRY_STREAK.getOrDefault(id, 0);
        int streak = (last != null && now - last <= 60) ? Math.min(FLURRY_MAX_STREAK, previous + 1) : 1;
        boolean activating = streak >= 2 && streak > previous;
        FLURRY_LAST_HIT.put(id, now);
        FLURRY_STREAK.put(id, streak);
        if (activating && attacker.level() instanceof ServerLevel sLevel && attacker instanceof Player player) {
            sLevel.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY(1.2D), player.getZ(),
                    4 + streak * 2, 0.4D, 0.3D, 0.4D, 0.4D);
        }
    }

    private static void flurryTick(ServerLevel level, Player player) {
        UUID id = player.getUUID();
        int lvl = lvl(player.getMainHandItem(), ArcanumEnchantments.FLURRY);
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null) return;
        Identifier modId = com.aura.lamplight.arcanum.Arcanum.id("flurry_attack_speed");
        Integer last = FLURRY_LAST_HIT.get(id);
        int streak = FLURRY_STREAK.getOrDefault(id, 0);
        boolean active = lvl > 0 && streak >= 2 && last != null && player.tickCount - last <= 60;
        if (active) {
            double amount = FLURRY_SPEED_PER_LEVEL_PER_HIT * lvl * Math.min(streak, FLURRY_MAX_STREAK);
            AttributeModifier current = speed.getModifier(modId);
            if (current == null || current.amount() != amount) {
                speed.addOrUpdateTransientModifier(new AttributeModifier(modId, amount,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        } else if (speed.hasModifier(modId)) {
            speed.removeModifier(modId);
        }
    }

    private static final Map<UUID, Set<UUID>> FIRST_BLOOD_HIT = new HashMap<>();

    private static void firstBlood(ServerLevel level, LivingEntity attacker, LivingEntity victim, float amount, int lvl) {
        Set<UUID> hit = FIRST_BLOOD_HIT.computeIfAbsent(attacker.getUUID(), k -> new HashSet<>());
        if (hit.contains(victim.getUUID())) return;
        hit.add(victim.getUUID());
        if (hit.size() > 256) hit.clear();
        bonusDamage(level, victim, attacker, 3.0F * lvl);
    }

    private static void momentum(LivingEntity attacker, LivingEntity victim, int lvl) {
        if (victim.isPassenger()) return;
        double dx = victim.getX() - attacker.getX();
        double dz = victim.getZ() - attacker.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.01D) return;
        double push = 0.7D * lvl;
        victim.push(dx / len * push, 0.2D, dz / len * push);
        victim.hurtMarked = true;
    }

    private static void echo(ServerLevel level, LivingEntity attacker, LivingEntity victim, float amount, int lvl) {
        bonusDamage(level, victim, attacker, amount * 0.5F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, victim.getX(), victim.getY(0.75D), victim.getZ(),
                10, 0.3D, 0.4D, 0.3D, 0.02D);
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, victim.getX(), victim.getY(0.9D), victim.getZ(),
                6, 0.3D, 0.3D, 0.3D, 0.1D);
        victim.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5F, 0.7F);
    }

    private static final Map<UUID, UUID> STATIC_LAST_VICTIM = new HashMap<>();
    private static final Map<UUID, Integer> STATIC_STREAK = new HashMap<>();

    public static void visualBolt(LivingEntity target) {
        visualBoltAt(target.level(), target.position(), target.getYRot());
    }

    public static void visualBoltAt(net.minecraft.world.level.Level level, net.minecraft.world.phys.Vec3 pos, float yRot) {
        LightningBolt bolt = new LightningBolt(net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT, level);
        bolt.setVisualOnly(true);
        bolt.snapTo(pos.x, pos.y, pos.z, yRot, 0.0F);
        level.addFreshEntity(bolt);
    }

    private static void staticCharge(ServerLevel level, LivingEntity attacker, LivingEntity victim, float amount, int lvl) {
        UUID attackerId = attacker.getUUID();
        UUID victimId = victim.getUUID();
        if (!victimId.equals(STATIC_LAST_VICTIM.get(attackerId))) {
            STATIC_LAST_VICTIM.put(attackerId, victimId);
            STATIC_STREAK.put(attackerId, 0);
        }
        int streak = STATIC_STREAK.merge(attackerId, 1, Integer::sum);
        if (streak < 3) return;
        STATIC_STREAK.put(attackerId, 0);

        visualBolt(victim);

        bonusDamageLightning(level, victim, attacker, 2.0F + 2.0F * lvl);
    }

    public static void dotDamage(ServerLevel level, LivingEntity target, LivingEntity attacker, float amount) {
        if (RECURSING.get() || target == null || !target.isAlive() || amount <= 0.0F) return;
        com.aura.lamplight.mixin.folio.LivingEntityLastHurtAccessor acc =
                (com.aura.lamplight.mixin.folio.LivingEntityLastHurtAccessor) (Object) target;
        int prevInvulnerable = target.invulnerableTime;
        float prevLastHurt = acc.folio$getLastHurt();
        Vec3 prevVelocity = target.getDeltaMovement();
        boolean prevMarked = target.hurtMarked;
        RECURSING.set(true);
        try {
            target.invulnerableTime = 0;
            target.hurtServer(level, level.damageSources().indirectMagic(attacker, attacker), amount);
        } finally {
            if (target.isAlive()) {
                target.invulnerableTime = prevInvulnerable;
                acc.folio$setLastHurt(prevLastHurt);
                target.setDeltaMovement(prevVelocity);
                target.hurtMarked = prevMarked;
            }
            RECURSING.set(false);
        }
    }

    private static void bonusDamageLightning(ServerLevel level, LivingEntity target, LivingEntity attacker, float dmg) {
        if (RECURSING.get() || target == null || !target.isAlive()) return;
        RECURSING.set(true);
        try {
            target.invulnerableTime = 0;
            target.hurtServer(level, level.damageSources().lightningBolt(), dmg);
        } finally {
            RECURSING.set(false);
        }
    }

    private static final Set<UUID> WHIRL_SWEEP = new HashSet<>();

    public static void beginAttack(Player player, Entity target) {
        UUID id = player.getUUID();
        WHIRL_SWEEP.remove(id);
        if (player.level().isClientSide() || !(target instanceof LivingEntity)
                || lvl(player.getMainHandItem(), ArcanumEnchantments.WHIRLWIND) <= 0) {
            return;
        }
        double maxSpeed = player.getSpeed() * 2.5D;
        boolean sweeping = player.getAttackStrengthScale(0.5F) > 0.9F
                && player.onGround() && !player.isSprinting()
                && player.getDeltaMovement().horizontalDistanceSqr() < maxSpeed * maxSpeed;
        if (sweeping) {
            WHIRL_SWEEP.add(id);
        }
    }

    public static void endAttack(Player player) {
        WHIRL_SWEEP.remove(player.getUUID());
    }

    private static void whirlwind(ServerLevel level, Player attacker, LivingEntity victim, int lvl) {
        Vec3 away = victim.position().subtract(attacker.position());
        double len = Math.sqrt(away.x * away.x + away.z * away.z);
        if (len > 0.01D) {
            victim.push(away.x / len * 0.5D * lvl, 0.15D, away.z / len * 0.5D * lvl);
            victim.hurtMarked = true;
        }
        for (LivingEntity swept : level.getEntitiesOfClass(LivingEntity.class,
                victim.getBoundingBox().inflate(2.0D, 0.5D, 2.0D),
                e -> e != victim && e != attacker && e.isAlive() && !e.isAlliedTo(attacker)
                        && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand))) {
            whirlwindSweep(level, attacker, swept, lvl);
        }
        double yaw = Math.toRadians(attacker.getYRot());
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, attacker.getX() - Math.sin(yaw) * 1.2D, attacker.getY(0.5D),
                attacker.getZ() + Math.cos(yaw) * 1.2D, 1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, net.minecraft.sounds.SoundSource.PLAYERS, 0.9F, 0.8F);
    }

    private static void handleAttackSide(ServerLevel level, LivingEntity attacker, ItemStack weapon, LivingEntity victim, DamageSource source, float amount) {
        if (!source.isDirect()) {
            if (source.getDirectEntity() instanceof AbstractArrow arrow
                    && source.getEntity() instanceof LivingEntity shooter && shooter != victim) {
                if (shooter instanceof Player coilShooter) stormCoilSpend(level, coilShooter, victim);
                handleRangedHit(level, shooter, arrow, victim, amount);
            }
            return;
        }
        if (attacker instanceof Player) LAST_MELEE_HIT.put(attacker.getUUID(), attacker.tickCount);
        if (attacker instanceof Player whirlAttacker && WHIRL_SWEEP.remove(whirlAttacker.getUUID())) {
            int whirlLvl = lvl(weapon, ArcanumEnchantments.WHIRLWIND);
            if (whirlLvl > 0) whirlwind(level, whirlAttacker, victim, whirlLvl);
        }
        if (attacker instanceof Player coilAttacker) stormCoilSpend(level, coilAttacker, victim);
        int feintLvl = lvl(weapon, ArcanumEnchantments.FEINT);
        if (feintLvl > 0) feint(level, attacker, victim, amount, feintLvl);
        ArsenalHandler.tryThroughGuard(level, attacker, victim, weapon);
        int heavyLvl = lvl(weapon, ArcanumEnchantments.HEAVY);
        if (heavyLvl > 0 && attacker.fallDistance > 0.0F) heavy(level, attacker, victim, heavyLvl);
        int riposteLvl = lvl(weapon, ArcanumEnchantments.RIPOSTE);
        if (riposteLvl > 0) riposte(level, attacker, victim, amount, riposteLvl);
        int reapLvl = lvl(weapon, ArcanumEnchantments.REAP);
        if (reapLvl > 0) reap(level, attacker, victim, amount, reapLvl);
        if (lvl(weapon, ArcanumEnchantments.SPLINTER) > 0) splinter(level, attacker, victim);
        int stormbrandLvl = lvl(weapon, ArcanumEnchantments.STORMBRAND);
        if (stormbrandLvl > 0 && stormbrandDamp(level, attacker, victim)) {
            bonusDamage(level, victim, attacker, 2.0F * stormbrandLvl);
        }
        if (lvl(weapon, ArcanumEnchantments.RHYTHM) > 0) rhythm(level, attacker, victim, amount, lvl(weapon, ArcanumEnchantments.RHYTHM));
        if (lvl(weapon, ArcanumEnchantments.REND) > 0) startBleed(victim);
        int vultureLvl = lvl(weapon, ArcanumEnchantments.VULTURE);
        if (vultureLvl > 0 && victim.getHealth() < victim.getMaxHealth() * 0.5F) {
            bonusDamage(level, victim, attacker, amount * (0.25F * vultureLvl));
        }
        int staticLvl = lvl(weapon, ArcanumEnchantments.STATIC_CHARGE);
        if (staticLvl > 0) staticCharge(level, attacker, victim, amount, staticLvl);
        if (lvl(weapon, ArcanumEnchantments.UNDERTOW) > 0) undertow(attacker, victim);
        int flurryLvl = lvl(weapon, ArcanumEnchantments.FLURRY);
        if (flurryLvl > 0) flurry(attacker, flurryLvl);
        int firstBloodLvl = lvl(weapon, ArcanumEnchantments.FIRST_BLOOD);
        if (firstBloodLvl > 0) firstBlood(level, attacker, victim, amount, firstBloodLvl);
        int momentumLvl = lvl(weapon, ArcanumEnchantments.MOMENTUM);
        if (momentumLvl > 0 && attacker.isSprinting()) momentum(attacker, victim, momentumLvl);
        int echoLvl = lvl(weapon, ArcanumEnchantments.ECHO);
        if (echoLvl > 0 && attacker.getRandom().nextFloat() < 0.05F + 0.10F * echoLvl) {
            echo(level, attacker, victim, amount, echoLvl);
        }
        int spiteLvl = lvl(weapon, ArcanumEnchantments.SPITE);
        if (spiteLvl > 0) spite(level, attacker, victim, spiteLvl);
    }

    private static final Map<UUID, Integer> STORM_COIL_HITS = new HashMap<>();
    private static final Map<UUID, Integer> STORM_COIL_CHARGES = new HashMap<>();
    private static final DustParticleOptions COIL_DUST = new DustParticleOptions(0x55FFFF, 1.0F);

    private static void stormCoilTakeHit(ServerLevel level, Player victim, DamageSource source) {
        UUID id = victim.getUUID();
        int coilLvl = armorLvl(victim, ArcanumEnchantments.STORM_COIL);
        if (coilLvl <= 0) return;
        int hits = STORM_COIL_HITS.merge(id, 1, Integer::sum);
        if (hits >= 4) {
            STORM_COIL_HITS.put(id, 0);
            int maxCharges = 1 + coilLvl;
            int charges = STORM_COIL_CHARGES.getOrDefault(id, 0);
            if (charges < maxCharges) {
                STORM_COIL_CHARGES.put(id, charges + 1);
                victim.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7F, 1.4F);
            }
        }
    }

    private static void stormCoilSpend(ServerLevel level, Player attacker, LivingEntity victim) {
        UUID id = attacker.getUUID();
        int charges = STORM_COIL_CHARGES.getOrDefault(id, 0);
        if (charges <= 0) return;
        STORM_COIL_CHARGES.put(id, 0);
        bonusDamage(level, victim, attacker, 1.5F * charges);

        visualBolt(victim);
        level.sendParticles(COIL_DUST, victim.getX(), victim.getY(1.0D), victim.getZ(),
                10 + charges * 4, 0.3D, 0.3D, 0.3D, 0.05D);
        victim.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F, 0.8F);
    }

    private static void kilnTick(Player player) {
        UUID id = player.getUUID();
        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null) return;
        Identifier modId = com.aura.lamplight.arcanum.Arcanum.id("kiln_burning");
        if (armorLvl(player, ArcanumEnchantments.KILN) > 0 && player.isOnFire()) {
            if (!attack.hasModifier(modId)) {
                attack.addOrUpdateTransientModifier(new AttributeModifier(modId, 3.0D,
                        AttributeModifier.Operation.ADD_VALUE));
            }
        } else if (attack.hasModifier(modId)) {
            attack.removeModifier(modId);
        }
    }

    private static final Map<UUID, Integer> RAMPART_STILL = new HashMap<>();
    private record LastPos(double x, double y, double z) {}
    private static final Map<UUID, LastPos> RAMPART_POS = new HashMap<>();

    private static void rampartTick(Player player) {
        UUID id = player.getUUID();
        LastPos last = RAMPART_POS.get(id);
        LastPos now = new LastPos(player.getX(), player.getY(), player.getZ());
        RAMPART_POS.put(id, now);
        int still = RAMPART_STILL.getOrDefault(id, 0);
        boolean stationary = last != null
                && Math.abs(now.x() - last.x()) < 0.01D
                && Math.abs(now.z() - last.z()) < 0.01D;
        RAMPART_STILL.put(id, stationary ? still + 1 : 0);

        AttributeInstance move = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (move != null) {
            Identifier lastId = com.aura.lamplight.arcanum.Arcanum.id("last_stand_slow");
            if (armorLvl(player, ArcanumEnchantments.LAST_STAND) > 0
                    && player.getHealth() < player.getMaxHealth() * 0.4F) {
                if (!move.hasModifier(lastId)) {
                    move.addOrUpdateTransientModifier(new AttributeModifier(lastId, -0.10D,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (move.hasModifier(lastId)) {
                move.removeModifier(lastId);
            }
        }
    }

    private static double launchSpeedFor(double height) {
        double lo = 0.0D, hi = 4.0D;
        for (int i = 0; i < 24; i++) {
            double mid = (lo + hi) * 0.5D;
            double y = 0.0D, v = mid;
            while (v > 0.0D) {
                y += v;
                v = (v - 0.08D) * 0.98D;
            }
            if (y < height) lo = mid; else hi = mid;
        }
        return hi;
    }

    public static void onFallLanded(LivingEntity self, float fallDistance) {
        if (RECURSING.get() || !(self instanceof ServerPlayer player)) return;
        if (armorLvl(player, ArcanumEnchantments.STICKY_LANDING) <= 0) return;
        if (fallDistance <= 1.5F || player.isShiftKeyDown() || player.isInWater()) return;
        double height = Math.min(fallDistance * 0.5D, 24.0D);
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, launchSpeedFor(height), v.z);
        player.hurtMarked = true;
        if (player.level() instanceof ServerLevel level) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SLIME_JUMP, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
            level.sendParticles(ParticleTypes.ITEM_SLIME, player.getX(), player.getY() + 0.1D, player.getZ(),
                    8, 0.3D, 0.05D, 0.3D, 0.05D);
        }
    }

    private static void magnetismTick(ServerLevel level, ServerPlayer player) {
        int magnetLvl = lvl(player.getMainHandItem(), ArcanumEnchantments.MAGNETISM);
        if (magnetLvl <= 0) return;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(1.0D + magnetLvl))) {
            if (!item.isAlive() || item.hasPickUpDelay()) continue;
            double dx = player.getX() - item.getX();
            double dy = player.getY(0.5D) - item.getY();
            double dz = player.getZ() - item.getZ();
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 0.3D) continue;
            item.push(dx / len * 0.08D, dy / len * 0.05D, dz / len * 0.08D);
        }
    }

    private static void sureFootedTick(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        AttributeInstance friction = player.getAttribute(Attributes.FRICTION_MODIFIER);
        if (friction == null) return;
        Identifier modId = com.aura.lamplight.arcanum.Arcanum.id("sure_footed_grip");
        float blockFriction = level.getBlockState(player.blockPosition().below())
                .getBlock().getFriction();
        boolean onIce = player.onGround() && blockFriction > 0.6F
                && armorLvl(player, ArcanumEnchantments.SURE_FOOTED) > 0;
        if (onIce) {

            double m = 0.4D / Math.max(0.02D, 1.0D - blockFriction) - 1.0D;
            friction.addOrUpdateTransientModifier(new AttributeModifier(modId, Math.min(m, 20.0D),
                    AttributeModifier.Operation.ADD_VALUE));
        } else if (friction.hasModifier(modId)) {
            friction.removeModifier(modId);
        }
    }

    private static final ThreadLocal<BlockState> LAMPLIGHT_BREAK_STATE = new ThreadLocal<>();

    public static void onBlockBreak(ServerPlayer player, BlockPos pos) {
        if (player.level() instanceof ServerLevel level) {
            LAMPLIGHT_BREAK_STATE.set(level.getBlockState(pos));
        }
    }

    private static final ThreadLocal<Boolean> TRENCHING = ThreadLocal.withInitial(() -> false);

    private static void trench(ServerLevel level, ServerPlayer player, BlockPos origin, BlockState broken) {
        if (!broken.is(BlockTags.MINEABLE_WITH_SHOVEL)) return;
        Vec3 look = player.getLookAngle();
        net.minecraft.core.Direction.Axis axis =
                net.minecraft.core.Direction.getApproximateNearest(look.x, look.y, look.z).getAxis();
        List<BlockPos> targets = new ArrayList<>();
        if (axis == net.minecraft.core.Direction.Axis.Y) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dz != 0) targets.add(origin.offset(dx, 0, dz));
                }
            }
        } else {
            net.minecraft.core.Direction side = player.getDirection().getClockWise();
            targets.add(origin.relative(side));
            targets.add(origin.relative(side.getOpposite()));
        }
        float baseHardness = broken.getDestroySpeed(level, origin);
        TRENCHING.set(true);
        try {
            for (BlockPos target : targets) {
                if (!level.hasChunkAt(target)) continue;
                BlockState state = level.getBlockState(target);
                float hardness = state.getDestroySpeed(level, target);
                if (state.isAir() || !state.is(BlockTags.MINEABLE_WITH_SHOVEL) || hardness < 0.0F
                        || hardness > baseHardness + 1.5F || !player.hasCorrectToolForDrops(state)) continue;
                if (player.getMainHandItem().isEmpty()) return;
                player.gameMode.destroyBlock(target);
            }
        } finally {
            TRENCHING.set(false);
        }
    }

    public static void afterBlockBreak(ServerPlayer player, BlockPos pos, boolean destroyed) {
        BlockState broken = LAMPLIGHT_BREAK_STATE.get();
        LAMPLIGHT_BREAK_STATE.remove();
        if (TRENCHING.get()) return;
        if (!destroyed || broken == null || !(player.level() instanceof ServerLevel level)) return;
        ItemStack tool = player.getMainHandItem();

        if (lvl(tool, ArcanumEnchantments.FELLER) > 0 && !player.isShiftKeyDown() && broken.is(BlockTags.LOGS)) {
            BlockPos above = pos.above();
            for (int i = 0; i < 24; i++) {
                if (!level.getBlockState(above).is(broken.getBlock())) break;
                level.destroyBlock(above, true, player, 2);
                above = above.above();
            }
        }

        if (lvl(tool, ArcanumEnchantments.TRENCHER) > 0 && !player.isShiftKeyDown()) {
            trench(level, player, pos, broken);
        }

        if (lvl(tool, ArcanumEnchantments.REPLANTER) > 0
                && broken.getBlock() instanceof net.minecraft.world.level.block.CropBlock crop
                && crop.isMaxAge(broken)) {
            net.minecraft.world.item.Item seed = cropSeed(crop);
            if (seed != null) {
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (!stack.isEmpty() && stack.getItem() == seed) {
                        if (!player.getAbilities().instabuild) stack.shrink(1);
                        level.setBlock(pos, crop.getStateForAge(0), 3);
                        level.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                                SoundEvents.CROP_PLANTED, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
                        break;
                    }
                }
            }
        }
    }

    private static net.minecraft.world.item.Item cropSeed(net.minecraft.world.level.block.CropBlock crop) {
        String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(crop).getPath();
        String seedPath = switch (path) {
            case "wheat" -> "wheat_seeds";
            case "carrots" -> "carrot";
            case "potatoes" -> "potato";
            case "beetroots" -> "beetroot_seeds";
            default -> null;
        };
        if (seedPath == null) return null;
        return net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getOptional(Identifier.withDefaultNamespace(seedPath)).orElse(null);
    }

    private static boolean isOre(BlockState state) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock())
                .getPath().contains("ore");
    }

    public static void onBlockDrop(ServerLevel level, Player player, BlockPos pos, BlockState state,
                                   ItemStack tool, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (RECURSING.get()) return;

        int kiln = lvl(tool, ArcanumEnchantments.KILN_HANDS);
        float chance = ArsenalTools.veinMining() && lvl(tool, ArcanumEnchantments.LODE) > 0 ? 1.0F : 0.70F;
        if (kiln > 0 && isOre(state) && player.getRandom().nextFloat() < chance) {
            ItemStack input = new ItemStack(state.getBlock().asItem());
            ItemStack smelted = level.getServer().getRecipeManager()
                    .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                            new net.minecraft.world.item.crafting.SingleRecipeInput(input), level)
                    .map(holder -> holder.value().assemble(new net.minecraft.world.item.crafting.SingleRecipeInput(input)))
                    .orElse(null);
            if (smelted != null && !smelted.isEmpty()) {
                ci.cancel();
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, smelted));

                level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5D, pos.getY() + 0.7D, pos.getZ() + 0.5D,
                        5, 0.25D, 0.25D, 0.25D, 0.01D);
                level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5D, pos.getY() + 0.9D, pos.getZ() + 0.5D,
                        3, 0.2D, 0.2D, 0.2D, 0.01D);
                level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        SoundEvents.FURNACE_FIRE_CRACKLE, net.minecraft.sounds.SoundSource.BLOCKS, 0.9F, 1.0F);
            }
        }
    }

    public static void afterBlockDrop(ServerLevel level, Player player, BlockPos pos, BlockState state,
                                      ItemStack tool, net.minecraft.world.level.block.entity.BlockEntity blockEntity,
                                      Entity entity) {
        if (RECURSING.get()) return;

        if (lvl(tool, ArcanumEnchantments.GLEANER) > 0
                && (state.is(BlockTags.LEAVES) || state.is(net.minecraft.world.level.block.Blocks.SHORT_GRASS)
                        || state.is(net.minecraft.world.level.block.Blocks.TALL_GRASS))
                && player.getRandom().nextFloat() < 0.25F * lvl(tool, ArcanumEnchantments.GLEANER)) {
            RECURSING.set(true);
            try {
                net.minecraft.world.level.block.Block.dropResources(state, level, pos, blockEntity, entity, tool);
            } finally {
                RECURSING.set(false);
            }
        }
    }

    private static void handleVictimSide(ServerLevel level, LivingEntity victim, DamageSource source, float amount, boolean dealt) {

        if (victim instanceof Player) RIPOSTE_WINDOW.put(victim.getUUID(), victim.tickCount);

        Integer markExpiry = MARKS.get(victim.getUUID());
        if (markExpiry != null && markExpiry >= victim.tickCount) {
            LivingEntity attacker = source.getEntity() instanceof LivingEntity l ? l : victim;
            bonusDamage(level, victim, attacker, amount * 0.20F);
        }

        if (dealt && victim instanceof Player coilVictim) stormCoilTakeHit(level, coilVictim, source);
    }

    private static void handleDeath(ServerLevel level, LivingEntity dead, DamageSource source) {
        if (source.getEntity() instanceof LivingEntity killer) {
            ItemStack weapon = source.getWeaponItem();

            int siphonLvl = lvl(weapon, ArcanumEnchantments.SIPHON);
            if (siphonLvl > 0) killer.heal(1.0F * siphonLvl);

            if (lvl(weapon, ArcanumEnchantments.FANFARE) > 0) {
                killer.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 2, true, true, true));
                killer.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 1, true, true, true));
                level.sendParticles(ParticleTypes.NOTE, killer.getX(), killer.getY(1.0D), killer.getZ(),
                        8, 0.5D, 0.6D, 0.5D, 1.0D);
                level.playSound(null, killer.getX(), killer.getY(), killer.getZ(),
                        SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.5F);
                level.playSound(null, killer.getX(), killer.getY(), killer.getZ(),
                        SoundEvents.NOTE_BLOCK_FLUTE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
            }

            if (lvl(weapon, ArcanumEnchantments.BULWARK) > 0) {
                killer.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 1, true, true, true));
                killer.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1, true, true, true));
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, killer.getX(), killer.getY(1.0D), killer.getZ(),
                        10, 0.5D, 0.6D, 0.5D, 0.2D);
                level.playSound(null, killer.getX(), killer.getY(), killer.getZ(),
                        SoundEvents.SHIELD_BLOCK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.0F);
            }

            if (lvl(weapon, ArcanumEnchantments.FINALE) > 0) finale(level, dead);

            if (lvl(weapon, ArcanumEnchantments.GRAVEDIGGER) > 0
                    && killer.getRandom().nextFloat() < 0.10F) gravedigger(level, dead);

            int tuitionLvl = lvl(weapon, ArcanumEnchantments.TUITION);
            if (tuitionLvl > 0) PENDING_TUITION.put(dead.getUUID(), tuitionLvl);
        }
    }

    private static final Map<UUID, Integer> CHAIN_LOAD_SHOTS = new HashMap<>();
    private static final Map<UUID, Object> CHAIN_LOAD_SNAPSHOT = new HashMap<>();

    public static void onCrossbowUse(Player player, ItemStack stack) {
        if (!CrossbowItem.isCharged(stack)) CHAIN_LOAD_SHOTS.remove(player.getUUID());
    }

    @SuppressWarnings("unchecked")
    public static void onCrossbowReleaseHead(Player player, ItemStack stack) {
        if (lvl(stack, ArcanumEnchantments.CHAIN_LOAD) <= 0 || !CrossbowItem.isCharged(stack)) return;
        Object projectiles = stack.get(DataComponents.CHARGED_PROJECTILES);
        if (projectiles instanceof net.minecraft.world.item.component.ChargedProjectiles charged && !charged.isEmpty()) {
            CHAIN_LOAD_SNAPSHOT.put(player.getUUID(), charged);
        }
    }

    public static void onCrossbowReleaseTail(Player player, ItemStack stack) {
        Object snapshot = CHAIN_LOAD_SNAPSHOT.remove(player.getUUID());
        if (snapshot == null) return;
        if (lvl(stack, ArcanumEnchantments.CHAIN_LOAD) <= 0 || CrossbowItem.isCharged(stack)) return;
        int shots = CHAIN_LOAD_SHOTS.getOrDefault(player.getUUID(), 0);
        if (shots < lvl(stack, ArcanumEnchantments.CHAIN_LOAD)) {
            stack.set(DataComponents.CHARGED_PROJECTILES,
                    (net.minecraft.world.item.component.ChargedProjectiles) snapshot);
            CHAIN_LOAD_SHOTS.put(player.getUUID(), shots + 1);
            if (player.level() instanceof ServerLevel sLevel) {
                sLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.CROSSBOW_LOADING_END.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
            }
        } else {
            CHAIN_LOAD_SHOTS.put(player.getUUID(), 0);
        }
    }

    private static final long DOGFIGHT_TICKS = 100L;
    private static final Map<UUID, Long> DOGFIGHT_UNTIL = new HashMap<>();

    public static void onJetRocket(LivingEntity shooter, ItemStack crossbow) {
        if (lvl(crossbow, ArcanumEnchantments.KITING) <= 0) {
            return;
        }
        DOGFIGHT_UNTIL.put(shooter.getUUID(), shooter.level().getGameTime() + DOGFIGHT_TICKS);
    }

    private static void kitingTick(ServerPlayer player) {
        AttributeInstance move = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (move == null) return;
        Identifier modId = com.aura.lamplight.arcanum.Arcanum.id("kiting_charge");
        ItemStack useStack = player.getUseItem();
        boolean charging = player.isUsingItem()
                && useStack.getItem() instanceof CrossbowItem
                && !CrossbowItem.isCharged(useStack);
        int kitingLvl = lvl(useStack, ArcanumEnchantments.KITING);
        if (kitingLvl > 0 && charging) {
            if (!move.hasModifier(modId)) {
                move.addOrUpdateTransientModifier(new AttributeModifier(modId, 0.75D,
                        AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        } else if (move.hasModifier(modId)) {
            move.removeModifier(modId);
        }

        Long dogfight = DOGFIGHT_UNTIL.get(player.getUUID());
        if (dogfight == null) {
            return;
        }
        long now = player.level().getGameTime();
        if (now > dogfight || player.onGround() || player.isInWater()) {
            DOGFIGHT_UNTIL.remove(player.getUUID());
            return;
        }
        if (!charging) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        if (motion.y < -0.12D) {
            player.setDeltaMovement(motion.x, -0.12D, motion.z);
            player.hurtMarked = true;
        }
        if (player.tickCount % 4 == 0 && player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2D, player.getZ(),
                    2, 0.25D, 0.05D, 0.25D, 0.02D);
        }
    }

    private static final Map<UUID, Set<UUID>> DEADEYE_SHOT = new HashMap<>();
    private static final Map<UUID, Integer> MARKS = new HashMap<>();
    private static final List<SingeFire> SINGE_FIRES = new ArrayList<>();

    private record SingeFire(ServerLevel level, BlockPos pos, long expire) {}

    public static void onArrowLaunch(ServerLevel level, AbstractArrow arrow) {
        ArsenalHandler.onArrowLaunch(level, arrow);
        int steadyLvl = lvl(arrow.getWeaponItem(), ArcanumEnchantments.STEADY_AIM);
        if (steadyLvl > 0) {
            arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1.0D + 0.20D * steadyLvl));
        }
    }

    public static void onArrowHitBlock(ServerLevel level, AbstractArrow arrow, BlockPos pos) {
        if (RECURSING.get()) return;
        ArsenalHandler.onArrowHitBlock(level, arrow, pos);
        LivingEntity shooter = arrow.getOwner() instanceof LivingEntity l ? l : null;
        if (shooter == null) return;
        ItemStack weapon = arrow.getWeaponItem();

        if (lvl(weapon, ArcanumEnchantments.SMOKE_VEIL) > 0) smokeVeil(level, shooter, arrow);

        if (lvl(weapon, ArcanumEnchantments.SINGE) > 0) singe(level, arrow, pos);
    }

    private static void handleRangedHit(ServerLevel level, LivingEntity shooter, AbstractArrow arrow,
                                        LivingEntity victim, float amount) {
        if (RECURSING.get() || !victim.isAlive()) return;
        ItemStack weapon = arrow.getWeaponItem();

        if (lvl(weapon, ArcanumEnchantments.UPDRAFT) > 0 && shooter.getRandom().nextFloat() < 0.25F) {
            updraft(level, victim);
        }

        if (lvl(weapon, ArcanumEnchantments.REPEATER) > 0 && shooter instanceof Player repeaterShooter
                && (ArsenalHandler.gunslingerActive(repeaterShooter) || shooter.getRandom().nextFloat() < 0.5F)) {
            ArsenalHandler.repeat(repeaterShooter);
        }

        int heavyDrawLvl = lvl(weapon, ArcanumEnchantments.HEAVY_DRAW);
        if (heavyDrawLvl > 0 && (arrow.isCritArrow() || weapon.getItem() instanceof CrossbowItem)) {
            bonusDamage(level, victim, shooter, 2.0F * heavyDrawLvl);
        }

        int deadeyeLvl = lvl(weapon, ArcanumEnchantments.DEADEYE);
        if (deadeyeLvl > 0) {
            Set<UUID> shot = DEADEYE_SHOT.computeIfAbsent(shooter.getUUID(), k -> new HashSet<>());
            if (shot.add(victim.getUUID())) {
                bonusDamage(level, victim, shooter, amount * 0.5F);
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(1.0D), victim.getZ(),
                        8, 0.3D, 0.3D, 0.3D, 0.2D);
            }
        }

        if (lvl(weapon, ArcanumEnchantments.RICOCHET) > 0 && shooter.getRandom().nextFloat() < 0.5F) {
            ricochet(level, shooter, victim, amount);
        }

        int knockshotLvl = lvl(weapon, ArcanumEnchantments.KNOCKSHOT);
        if (knockshotLvl > 0) knockshot(level, victim, knockshotLvl);

        if (lvl(weapon, ArcanumEnchantments.MARKED_QUARRY) > 0) {
            boolean alreadyMarked = MARKS.containsKey(victim.getUUID())
                    && MARKS.get(victim.getUUID()) > victim.tickCount;
            MARKS.put(victim.getUUID(), victim.tickCount + 200);
            if (!alreadyMarked && victim.level() instanceof ServerLevel markLevel) {
                markLevel.sendParticles(new DustParticleOptions(0x9B59B6, 1.0F),
                        victim.getX(), victim.getY(1.0D), victim.getZ(),
                        10, 0.25D, 0.4D, 0.25D, 0.02D);
                markLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        victim.getX(), victim.getY(1.2D), victim.getZ(),
                        4, 0.2D, 0.3D, 0.2D, 0.05D);
                victim.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F, 0.7F);
            }
        }
    }

    private static void updraft(ServerLevel level, LivingEntity victim) {
        Vec3 v = victim.getDeltaMovement();
        victim.setDeltaMovement(v.x * 0.3D, Math.max(v.y, 0.0D) + 1.0D, v.z * 0.3D);
        victim.hurtMarked = true;
        level.sendParticles(ParticleTypes.GUST, victim.getX(), victim.getY() + 0.1D, victim.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.CLOUD, victim.getX(), victim.getY() + 0.1D, victim.getZ(),
                14, 0.35D, 0.05D, 0.35D, 0.12D);
        level.sendParticles(ParticleTypes.SMALL_GUST, victim.getX(), victim.getY() + 0.5D, victim.getZ(),
                6, 0.3D, 0.3D, 0.3D, 0.05D);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.WIND_CHARGE_BURST.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.1F);
    }

    private static void ricochet(ServerLevel level, LivingEntity shooter, LivingEntity victim, float amount) {
        LivingEntity next = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class,
                victim.getBoundingBox().inflate(4.0D),
                e -> e != victim && e != shooter && e.isAlive())) {
            double dist = candidate.distanceToSqr(victim);
            if (dist < best) {
                best = dist;
                next = candidate;
            }
        }
        if (next == null) return;
        bonusDamage(level, next, shooter, amount);
        level.sendParticles(ParticleTypes.CRIT, next.getX(), next.getY(0.9D), next.getZ(),
                6, 0.2D, 0.2D, 0.2D, 0.2D);
    }

    private static void knockshot(ServerLevel level, LivingEntity victim, int lvl) {
        List<LivingEntity> around = level.getEntitiesOfClass(LivingEntity.class,
                victim.getBoundingBox().inflate(2.5D), e -> e != victim && e.isAlive());
        for (LivingEntity pushed : around) {
            double dx = pushed.getX() - victim.getX();
            double dz = pushed.getZ() - victim.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 0.01D) continue;
            pushed.push(dx / len * (0.7D * lvl), 0.25D, dz / len * (0.7D * lvl));
            pushed.hurtMarked = true;
        }
        level.sendParticles(ParticleTypes.SMALL_GUST, victim.getX(), victim.getY(0.5D), victim.getZ(),
                6, 0.8D, 0.2D, 0.8D, 0.0D);
    }

    private static void smokeVeil(ServerLevel level, LivingEntity shooter, AbstractArrow arrow) {
        smokeCloud(level, shooter, arrow.getX(), arrow.getY(), arrow.getZ());
    }

    public static void smokeCloud(ServerLevel level, LivingEntity shooter, double x, double y, double z) {
        AreaEffectCloud cloud = new AreaEffectCloud(level, x, y, z);
        cloud.setOwner(shooter);
        cloud.setRadius(2.5F);
        cloud.setWaitTime(0);
        cloud.setRadiusPerTick(0.0F);
        cloud.setDuration(80);
        cloud.setCustomParticle(ParticleTypes.SMOKE);
        cloud.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
        level.addFreshEntity(cloud);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.5D, z,
                12, 0.5D, 0.3D, 0.5D, 0.02D);
    }

    private static void singe(ServerLevel level, AbstractArrow arrow, BlockPos pos) {
        BlockPos above = pos.above();
        if (!level.getBlockState(above).isAir()) return;
        level.setBlockAndUpdate(above, net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState());
        level.sendParticles(ParticleTypes.FLAME, above.getX() + 0.5D, above.getY() + 0.5D, above.getZ() + 0.5D,
                8, 0.3D, 0.3D, 0.3D, 0.01D);
        SINGE_FIRES.add(new SingeFire(level, above, level.getGameTime() + 40L));
    }

    private static void singeTick() {
        Iterator<SingeFire> it = SINGE_FIRES.iterator();
        while (it.hasNext()) {
            SingeFire fire = it.next();
            if (fire.level().getGameTime() < fire.expire()) continue;
            it.remove();
            if (fire.level().getBlockState(fire.pos()).is(net.minecraft.world.level.block.Blocks.FIRE)) {
                fire.level().setBlockAndUpdate(fire.pos(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void marksTick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Integer>> it = MARKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            LivingEntity marked = findLiving(server, entry.getKey());
            if (marked == null || marked.tickCount > entry.getValue()) {
                it.remove();
                continue;
            }
            if (marked.tickCount % 20 == 0 && marked.level() instanceof ServerLevel level) {
                level.sendParticles(new DustParticleOptions(0x9B59B6, 1.0F),
                        marked.getX(), marked.getY(1.0D), marked.getZ(), 3, 0.2D, 0.3D, 0.2D, 0.0D);
            }
        }
    }

    private static void lamplightTick(ServerPlayer player) {
        boolean worn = armorLvl(player, ArcanumEnchantments.LAMPLIGHT) > 0;
        LamplightGlow.update(player, worn);
        if (worn && player.hasEffect(MobEffects.DARKNESS)) player.removeEffect(MobEffects.DARKNESS);
    }

    private static void deepGazeTick(ServerPlayer player) {
        int lvl = armorLvl(player, ArcanumEnchantments.DEEP_GAZE);
        boolean submerged = player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
        if (lvl > 0 && submerged) {
            ArmorEffects.nightVision(player);
        }
    }

    private static final Map<UUID, Integer> ADRENALINE_COOLDOWN = new HashMap<>();
    private static final Map<UUID, Boolean> ADRENALINE_TRIPPED = new HashMap<>();

    private static void adrenalineTick(ServerPlayer player) {
        UUID id = player.getUUID();
        int lvl = armorLvl(player, ArcanumEnchantments.ADRENALINE);
        boolean below = lvl > 0 && player.getHealth() < player.getMaxHealth() * 0.5F;
        boolean tripped = ADRENALINE_TRIPPED.getOrDefault(id, false);
        if (below && !tripped) {
            ADRENALINE_TRIPPED.put(id, true);
            int cooldownUntil = ADRENALINE_COOLDOWN.getOrDefault(id, 0);
            if (player.tickCount >= cooldownUntil) {
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 3, true, true, true));
                player.addEffect(new MobEffectInstance(com.aura.lamplight.panacea.registry.ModEffects.VULNERABILITY,
                        200, 2, true, true, true));
                ADRENALINE_COOLDOWN.put(id, player.tickCount + 600);
                if (player.level() instanceof ServerLevel pLevel) {
                    pLevel.sendParticles(ParticleTypes.ENCHANT,
                            player.getX(), player.getY(1.1D), player.getZ(), 10, 0.3D, 0.3D, 0.3D, 0.4D);
                    pLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.WARDEN_HEARTBEAT, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.6F);
                }
            }
        } else if (!below && tripped) {
            ADRENALINE_TRIPPED.put(id, false);
        }
    }

    private static final Map<UUID, UUID> JOCKEY_LAST_MOUNT = new HashMap<>();

    private static void jockeyTick(ServerPlayer player) {
        UUID id = player.getUUID();
        AttributeInstance mountMove = null;
        AttributeInstance mountJump = null;
        net.minecraft.world.entity.Entity vehicle = player.getVehicle();
        if (vehicle instanceof LivingEntity mount) {
            mountMove = mount.getAttribute(Attributes.MOVEMENT_SPEED);
            mountJump = mount.getAttribute(Attributes.JUMP_STRENGTH);
        }
        Identifier moveId = com.aura.lamplight.arcanum.Arcanum.id("jockey_speed");
        Identifier jumpId = com.aura.lamplight.arcanum.Arcanum.id("jockey_jump");

        UUID lastMount = JOCKEY_LAST_MOUNT.get(id);
        if (lastMount != null && (vehicle == null || !vehicle.getUUID().equals(lastMount))) {
            net.minecraft.world.entity.Entity previous = player.level() instanceof ServerLevel pLevel
                    ? pLevel.getEntity(lastMount) : null;
            if (previous instanceof LivingEntity oldMount) {
                removeTransient(oldMount, Attributes.MOVEMENT_SPEED, moveId);
                removeTransient(oldMount, Attributes.JUMP_STRENGTH, jumpId);
            }
            JOCKEY_LAST_MOUNT.remove(id);
        }
        if (armorLvl(player, ArcanumEnchantments.JOCKEY) <= 0 || mountMove == null) return;
        JOCKEY_LAST_MOUNT.put(id, vehicle.getUUID());
        if (!mountMove.hasModifier(moveId)) {
            mountMove.addOrUpdateTransientModifier(new AttributeModifier(moveId, 0.15D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (mountJump != null && !mountJump.hasModifier(jumpId)) {
            mountJump.addOrUpdateTransientModifier(new AttributeModifier(jumpId, 0.1D,
                    AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void removeTransient(LivingEntity entity, Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, Identifier modId) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null && instance.hasModifier(modId)) instance.removeModifier(modId);
    }

    private static void verdantPulseTick(ServerLevel level, ServerPlayer player) {
        if (player.tickCount % 5 != 0) return;
        if (armorLvl(player, ArcanumEnchantments.VERDANT_PULSE) <= 0) return;

            if (player.getDeltaMovement().horizontalDistanceSqr() < 0.01D) return;
        BlockPos center = player.blockPosition();
        net.minecraft.util.RandomSource random = level.getRandom();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 1, 2))) {
            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
            if (!state.is(BlockTags.CROPS)) continue;

            if (random.nextFloat() < 0.15F) {
                state.randomTick(level, pos, random);
            }
        }
    }

    private static final int FINALE_RING_TICKS = 10;
    private record FlameRing(ServerLevel level, double x, double y, double z, int age) {}
    private static final List<FlameRing> FINALE_RINGS = new ArrayList<>();

    private static void finale(ServerLevel level, LivingEntity dead) {
        double x = dead.getX(), y = dead.getY(0.5D), z = dead.getZ();
        for (LivingEntity neighbor : level.getEntitiesOfClass(LivingEntity.class,
                dead.getBoundingBox().inflate(3.0D),
                e -> e != dead && e.isAlive())) {
            neighbor.igniteForSeconds(8.0F);
        }
        FINALE_RINGS.add(new FlameRing(level, x, y, z, 0));
    }

    private static void finaleTick() {
        if (FINALE_RINGS.isEmpty()) return;

        List<FlameRing> next = new ArrayList<>(FINALE_RINGS.size());
        for (FlameRing ring : FINALE_RINGS) {
            int age = ring.age() + 1;
            if (age > FINALE_RING_TICKS) continue;
            next.add(new FlameRing(ring.level(), ring.x(), ring.y(), ring.z(), age));

            double radius = 0.4D + 2.6D * Math.min(1.0D, age / 12.0D);
            int points = 20;
            for (int i = 0; i < points; i++) {
                double angle = (i / (double) points) * Math.PI * 2.0D + age * 0.2D;
                ring.level().sendParticles(ParticleTypes.FLAME,
                        ring.x() + Math.cos(angle) * radius, ring.y() + 0.1D,
                        ring.z() + Math.sin(angle) * radius,
                        1, 0.0D, 0.02D, 0.0D, 0.0D);
            }
            if (age == 1) {
                ring.level().sendParticles(ParticleTypes.LAVA,
                        ring.x(), ring.y(), ring.z(), 6, 0.4D, 0.2D, 0.4D, 0.0D);
            }
        }
        FINALE_RINGS.clear();
        FINALE_RINGS.addAll(next);
    }

    private static void gravedigger(ServerLevel level, LivingEntity dead) {
        ItemStack head = null;
        if (dead.getType() == net.minecraft.world.entity.EntityTypes.WITHER_SKELETON) {
            head = new ItemStack(net.minecraft.world.item.Items.WITHER_SKELETON_SKULL);
        } else if (dead.getType() == net.minecraft.world.entity.EntityTypes.ZOMBIE) {
            head = new ItemStack(net.minecraft.world.item.Items.ZOMBIE_HEAD);
        } else if (dead.getType() == net.minecraft.world.entity.EntityTypes.SKELETON) {
            head = new ItemStack(net.minecraft.world.item.Items.SKELETON_SKULL);
        } else if (dead.getType() == net.minecraft.world.entity.EntityTypes.CREEPER) {
            head = new ItemStack(net.minecraft.world.item.Items.CREEPER_HEAD);
        } else if (dead.getType() == net.minecraft.world.entity.EntityTypes.PIGLIN) {
            head = new ItemStack(net.minecraft.world.item.Items.PIGLIN_HEAD);
        } else if (dead.getType() == net.minecraft.world.entity.EntityTypes.PIGLIN_BRUTE) {
            head = new ItemStack(net.minecraft.world.item.Items.PIGLIN_HEAD);
        } else if (dead instanceof ServerPlayer player) {
            head = new ItemStack(net.minecraft.world.item.Items.PLAYER_HEAD);
            head.set(net.minecraft.core.component.DataComponents.PROFILE,
                    net.minecraft.world.item.component.ResolvableProfile.createResolved(player.getGameProfile()));
        }
        if (head != null) dead.spawnAtLocation(level, head);
    }

    public static int consumeTuition(UUID deadId) {
        Integer lvl = PENDING_TUITION.remove(deadId);
        return lvl == null ? 0 : lvl;
    }

    private static void tickPerPlayer(ServerLevel level, ServerPlayer player) {
        ArsenalHandler.tick(level, player);

        if (ArcanumEnchantmentHelper.wearsEnchantment(player, ArcanumEnchantments.SPITE)
                && player.getHealth() < player.getMaxHealth() * 0.5F) {
            level.sendParticles(DustParticleOptions.REDSTONE, player.getX(), player.getY(0.75D),
                    player.getZ(), 3, 0.3D, 0.3D, 0.3D, 0.0D);
        }

        flurryTick(level, player);

        cometfallTick(level, player);

        kitingTick(player);

        sureFootedTick(player);

        kilnTick(player);
        rampartTick(player);
        ArmorEffects.tick(level, player);

        int coilCharges = STORM_COIL_CHARGES.getOrDefault(player.getUUID(), 0);
        if (coilCharges > 0 && player.tickCount % 10 == 0) {
            level.sendParticles(COIL_DUST, player.getX(), player.getY(2.2D), player.getZ(),
                    coilCharges * 4, 0.3D, 0.0D, 0.3D, 0.0D);
        }

        lamplightTick(player);
        deepGazeTick(player);
        adrenalineTick(player);
        jockeyTick(player);
        verdantPulseTick(level, player);

        magnetismTick(level, player);
    }

    private static void whirlwindSweep(ServerLevel level, Player attacker, LivingEntity swept, int lvl) {
        if (swept.isPassenger()) return;
        double dx = swept.getX() - attacker.getX();
        double dz = swept.getZ() - attacker.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.01D) return;
        double push = 0.6D * lvl;
        swept.push(dx / len * push, 0.15D, dz / len * push);
        swept.hurtMarked = true;
    }

    private static final Map<UUID, Float> SWING_SCALE = new HashMap<>();

    public static void onSwingScale(Player player, float scale) {
        SWING_SCALE.put(player.getUUID(), scale);
    }

    static boolean fullyCharged(Player player) {
        Float scale = SWING_SCALE.get(player.getUUID());
        return scale != null && scale >= 0.999F;
    }

    private static void rhythm(ServerLevel level, LivingEntity attacker, LivingEntity victim, float amount, int lvl) {
        if (!(attacker instanceof Player player)) return;

        Float scale = SWING_SCALE.get(player.getUUID());
        if (scale == null || scale < 0.999F) return;
        bonusDamage(level, victim, attacker, amount * (0.2F * lvl));
    }
}