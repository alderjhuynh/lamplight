package com.aura.lamplight.arcanum.server;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import com.aura.lamplight.armory.RapierCombat;
import com.aura.lamplight.mixin.arcanum.PlayerAttackStrengthAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@SuppressWarnings("all")
public final class ArsenalHandler {
    private ArsenalHandler() {}

    private static final String TAG_RAIN = "lamplight_arrow_rain";
    public static final String TAG_MULTISHOT = "lamplight_multishot";
    private static final String TAG_TAILWIND = "lamplight_tailwind";
    private static final Map<UUID, long[]> MULTISHOT_VOLLEY = new HashMap<>();
    private static final int DRAWCUT_MAX_LEVEL = 2;
    private static final Identifier ABLATIVE_CAP_ID = Identifier.fromNamespaceAndPath("lamplight", "ablative_cap");
    private static final Identifier OVERDRAW_SLOW_ID = Identifier.fromNamespaceAndPath("lamplight", "overdraw_slow");
    private static final Identifier STAGGER_JUMP_ID = Identifier.fromNamespaceAndPath("lamplight", "stagger_jump");
    private static final int BOW_FULL_DRAW_TICKS = 20;
    private static final int OVERDRAW_RAMP_TICKS = 30;
    private static final int BASH_ITEM_COOLDOWN_TICKS = 40;
    private static final int PILE_DRIVER_COOLDOWN_TICKS = 400;
    private static final int SIDESTEP_COOLDOWN_TICKS = 30;
    private static final int PERFECT_GUARD_ATTEMPT_TICKS = 24;
    private static final float STORED_BLOW_PARAPET_BONUS = 0.2F;
    private static final int FLAME_STREAM_BASE_TICKS = 20;
    private static final int FLAME_STREAM_TICKS_PER_LEVEL = 10;
    private static final int FLAME_STREAM_PULSE_TICKS = 5;
    private static final int GUNSLINGER_BASE_TICKS = 30;
    private static final int GUNSLINGER_TICKS_PER_QUICK_CHARGE = 8;

    private static final TagKey<Item> SPEARS = TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("melee_weapons/spears"));
    private static final float VAULT_MIN_PITCH = 55.0F;
    private static final int VAULT_COOLDOWN_TICKS = 40;
    private static final double VAULT_FORWARD = 0.45D;
    private static final double VAULT_UP = 0.9D;
    private static final double VAULT_TARGET_REACH = 4.0D;

    private record Timed(ResourceKey<Level> dim, long until) {}
    private record Exposed(long until, int lvl) {}
    private record Stored(float amount, long until) {}
    private record Flee(ResourceKey<Level> dim, double fromX, double fromZ, long until) {}
    private record Expiring(ResourceKey<Level> dim, long until) {}
    private record Rebound(ResourceKey<Level> dim, UUID projectile, UUID shooter, UUID defender, int lvl) {}

    private static final class RainVolley {
        final ResourceKey<Level> dim;
        final UUID owner;
        final ItemStack weapon;
        final double x;
        final double y;
        final double z;
        final double radius;
        final double damage;
        int remaining;
        int delay;

        RainVolley(ResourceKey<Level> dim, UUID owner, ItemStack weapon, double x, double y, double z, double radius,
                   double damage, int remaining) {
            this.dim = dim;
            this.owner = owner;
            this.weapon = weapon;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
            this.damage = damage;
            this.remaining = remaining;
        }
    }

    private static final class FlameStream {
        final ResourceKey<Level> dim;
        final UUID owner;
        final Vec3 origin;
        final Vec3 dir;
        final Vec3 side;
        final Vec3 up;
        final double range;
        final double spread;
        final double cos;
        final float igniteSeconds;
        int ticksLeft;

        FlameStream(ResourceKey<Level> dim, UUID owner, Vec3 origin, Vec3 dir, Vec3 side, Vec3 up,
                    double range, double spread, double cos, float igniteSeconds, int ticksLeft) {
            this.dim = dim;
            this.owner = owner;
            this.origin = origin;
            this.dir = dir;
            this.side = side;
            this.up = up;
            this.range = range;
            this.spread = spread;
            this.cos = cos;
            this.igniteSeconds = igniteSeconds;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final long AMBUSH_PLAYER_GRACE_TICKS = 3L * 60L * 20L;
    private static final float AMBUSH_BONUS = 0.5F;
    private static final double AMBUSH_VISIBILITY = 0.02D;

    private static final Map<UUID, Map<UUID, Long>> PLAYER_HITS = new HashMap<>();

    private static final int BELLOWS_DOT_INTERVAL_TICKS = 2;

    private static final class BellowsDot {
        final ResourceKey<Level> dim;
        final UUID owner;
        final UUID target;
        float perPulse;
        int pulsesLeft;
        int tick;

        BellowsDot(ResourceKey<Level> dim, UUID owner, UUID target, float perPulse, int pulsesLeft) {
            this.dim = dim;
            this.owner = owner;
            this.target = target;
            this.perPulse = perPulse;
            this.pulsesLeft = pulsesLeft;
        }
    }

    private static final List<BellowsDot> BELLOWS_DOTS = new ArrayList<>();

    private static final Map<UUID, Long> LAST_COMBAT = new HashMap<>();
    private static final Set<UUID> ABLATIVE_ACTIVE = new HashSet<>();
    private static final Map<UUID, Long> PERFECT_GUARD_CD = new HashMap<>();
    private static final Map<UUID, Long> BASH_CD = new HashMap<>();
    private static final Map<UUID, Long> SIDESTEP_CD = new HashMap<>();
    private static final Map<UUID, Long> SIDESTEP_IFRAMES = new HashMap<>();
    private static final Map<UUID, Long> VAULT_CD = new HashMap<>();
    private static final Map<UUID, Long> VAULT_SAFE_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> QUICKDRAW_CD = new HashMap<>();
    private static final Map<UUID, Long> FLICKER_CD = new HashMap<>();
    private static final Map<UUID, Long> THROUGH_GUARD_UNTIL = new HashMap<>();
    private static final Map<UUID, Integer> LAST_SELECTED_SLOT = new HashMap<>();
    private static final Map<UUID, Stored> STORED_BLOW = new HashMap<>();
    private static final Map<UUID, Exposed> EXPOSED = new HashMap<>();
    private static final Set<UUID> SPLITTER_PENDING = new HashSet<>();
    private static final Map<UUID, Timed> STAGGERED = new HashMap<>();
    private static final Map<UUID, Long> DISARMED = new HashMap<>();
    private static final Map<UUID, Flee> FLEEING = new HashMap<>();
    private static final Map<UUID, Expiring> EXPIRING = new HashMap<>();
    private static final List<Rebound> REBOUNDS = new ArrayList<>();
    private static final Map<UUID, long[]> SKEWER = new HashMap<>();
    private static final Map<UUID, long[]> SWEEP_COUNT = new HashMap<>();
    private static final Map<UUID, Object[]> CROSS_CUT = new HashMap<>();
    private static final Set<UUID> DRAWCUT_PENDING = new HashSet<>();
    private static final Set<UUID> PERFECT_GUARD_FAILED = new HashSet<>();
    private static final Map<UUID, Long> LAST_SHRAPNEL = new HashMap<>();
    private static final Map<UUID, Long> GUNSLINGER_UNTIL = new HashMap<>();
    private static final List<RainVolley> RAINS = new ArrayList<>();
    private static final List<FlameStream> FLAMES = new ArrayList<>();
    private static int clientQuickdrawSlot = -1;
    private static long clientQuickdrawCooldown = 0L;
    private static float clientDrawcutFraction = 0.0F;
    private static final Map<UUID, Float> ATTACK_REFUNDS = new HashMap<>();
    private static final Map<UUID, Integer> BOW_DRAW = new HashMap<>();
    private static final Map<UUID, Integer> HEADSHOT_BLIND = new HashMap<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ArsenalHandler::tickGlobal);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(ArsenalTools::removeAllGlows);
        PlayerBlockBreakEvents.AFTER.register(ArsenalTools::onBlockBroken);
        ArsenalTools.register();
        ServerPlayNetworking.registerGlobalReceiver(ArcanumPackets.SidestepPayload.TYPE, (payload, context) ->
                context.server().execute(() -> sidestep(context.player(), payload.direction())));
    }

    public static void clearPlayer(UUID id) {
        LAST_COMBAT.remove(id);
        CombatFlourishHandler.clearPlayer(id);
        ABLATIVE_ACTIVE.remove(id);
        PERFECT_GUARD_CD.remove(id);
        BASH_CD.remove(id);
        SIDESTEP_CD.remove(id);
        SIDESTEP_IFRAMES.remove(id);
        VAULT_CD.remove(id);
        VAULT_SAFE_UNTIL.remove(id);
        QUICKDRAW_CD.remove(id);
        FLICKER_CD.remove(id);
        THROUGH_GUARD_UNTIL.remove(id);
        LAST_SELECTED_SLOT.remove(id);
        STORED_BLOW.remove(id);
        SKEWER.remove(id);
        SWEEP_COUNT.remove(id);
        CROSS_CUT.remove(id);
        ATTACK_REFUNDS.remove(id);
        BOW_DRAW.remove(id);
        DRAWCUT_PENDING.remove(id);
        PERFECT_GUARD_FAILED.remove(id);
        LAST_SHRAPNEL.remove(id);
        GUNSLINGER_UNTIL.remove(id);
        FLAMES.removeIf(f -> f.owner.equals(id));
        BELLOWS_DOTS.removeIf(d -> d.owner.equals(id));
        PLAYER_HITS.remove(id);
        PLAYER_HITS.values().forEach(m -> m.remove(id));
        ArsenalTools.clearPlayer(id);
        ShieldCooldowns.clearPlayer(id);
    }

    static int lvl(ItemStack stack, ResourceKey<Enchantment> key) {
        return RebuildHandler.lvl(stack, key);
    }

    static int armor(LivingEntity entity, ResourceKey<Enchantment> key) {
        return RebuildHandler.armorLvl(entity, key);
    }

    private static double baseDamage(AbstractArrow arrow) {
        return ((com.aura.lamplight.mixin.arcanum.ArrowBaseDamageAccessor) (Object) arrow).arsenal$getBaseDamage();
    }

    public static void protectFromFall(Player player, long ticks) {
        VAULT_SAFE_UNTIL.put(player.getUUID(), player.level().getGameTime() + ticks);
        player.fallDistance = 0.0F;
    }

    private static boolean isTamed(Entity e) {
        return e instanceof TamableAnimal t && t.isTame();
    }

    private static boolean isAlly(Entity e) {
        return e instanceof Player || isTamed(e);
    }

    static boolean frontal(LivingEntity victim, DamageSource source) {
        Vec3 origin = source.getSourcePosition();
        if (origin == null) {
            return false;
        }
        Vec3 to = new Vec3(origin.x - victim.getX(), 0.0D, origin.z - victim.getZ());
        if (to.lengthSqr() < 1.0E-6D) {
            return true;
        }
        Vec3 facing = Vec3.directionFromRotation(0.0F, victim.getYHeadRot());
        return facing.dot(to.normalize()) > 0.0D;
    }

    public static boolean ambushActive(LivingEntity entity) {
        return entity != null
                && armor(entity, ArcanumEnchantments.STALKER) > 0
                && lvl(entity.getMainHandItem(), ArcanumEnchantments.BACKSTAB) > 0;
    }

    public static double ambushVisibility(LivingEntity entity, double original) {
        if (entity instanceof Player && entity.isDiscrete() && ambushActive(entity)) {
            return Math.min(original, AMBUSH_VISIBILITY);
        }
        return original;
    }

    static boolean recentlyFought(UUID first, UUID second, long now, long window) {
        Long out = PLAYER_HITS.getOrDefault(first, Map.of()).get(second);
        Long in = PLAYER_HITS.getOrDefault(second, Map.of()).get(first);
        return (out != null && now - out <= window) || (in != null && now - in <= window);
    }

    private static boolean ambushOpening(LivingEntity attacker, LivingEntity victim, long now) {
        if (victim instanceof Player) {
            Map<UUID, Long> theirHits = PLAYER_HITS.get(victim.getUUID());
            Long last = theirHits == null ? null : theirHits.get(attacker.getUUID());
            return last == null || now - last >= AMBUSH_PLAYER_GRACE_TICKS;
        }
        return victim instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() != attacker;
    }

    private static boolean behind(LivingEntity attacker, LivingEntity victim) {
        Vec3 to = new Vec3(attacker.getX() - victim.getX(), 0.0D, attacker.getZ() - victim.getZ());
        if (to.lengthSqr() < 1.0E-6D) {
            return true;
        }
        Vec3 facing = Vec3.directionFromRotation(0.0F, victim.getYHeadRot());
        return facing.dot(to.normalize()) < 0.0D;
    }

    private static boolean isCritLike(LivingEntity a) {
        return a.fallDistance > 0.0F && !a.onGround() && !a.onClimbable() && !a.isInWater()
                && !a.hasEffect(MobEffects.BLINDNESS) && !a.isPassenger();
    }

    private static boolean isSmash(LivingEntity attacker, ItemStack weapon) {
        return weapon.is(Items.MACE) && MaceItem.canSmashAttack(attacker);
    }

    private static int hostileCount(ServerLevel level, LivingEntity attacker) {
        return level.getEntitiesOfClass(LivingEntity.class, attacker.getBoundingBox().inflate(6.0D),
                e -> e != attacker && e.isAlive() && e instanceof Enemy).size();
    }

    private static void away(LivingEntity target, Entity from, double power, double lift) {
        Vec3 dir = new Vec3(target.getX() - from.getX(), 0.0D, target.getZ() - from.getZ());
        dir = dir.lengthSqr() < 1.0E-6D ? Vec3.ZERO : dir.normalize();
        target.setDeltaMovement(target.getDeltaMovement().add(dir.x * power, lift, dir.z * power));
        target.hurtMarked = true;
    }

    public static float modifyDamage(ServerLevel level, LivingEntity victim, DamageSource source, float amount) {
        if (amount <= 0.0F) {
            return amount;
        }
        long now = level.getGameTime();
        float a = amount;
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;

        if (attacker != null) {
            ItemStack weapon = source.getWeaponItem();
            if (weapon != null && !weapon.isEmpty()) {
                a = attackerSide(level, attacker, weapon, victim, source, a, now);
            }
        }
        return victimSide(level, victim, source, attacker, a, now);
    }

    private static float attackerSide(ServerLevel level, LivingEntity attacker, ItemStack weapon, LivingEntity victim,
                                      DamageSource source, float a, long now) {
        int l;
        if (source.isDirect()) {
            if ((l = lvl(weapon, ArcanumEnchantments.BACKSTAB)) > 0 && behind(attacker, victim)) {
                a *= 1.0F + 0.20F * l;
            }
            if (lvl(weapon, ArcanumEnchantments.BACKSTAB) > 0 && armor(attacker, ArcanumEnchantments.STALKER) > 0
                    && ambushOpening(attacker, victim, now)) {
                a *= 1.0F + AMBUSH_BONUS;
                level.sendParticles(ParticleTypes.SMOKE, victim.getX(), victim.getY(0.6D), victim.getZ(), 8, 0.25D, 0.35D, 0.25D, 0.02D);
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6D), victim.getZ(), 6, 0.2D, 0.2D, 0.2D, 0.25D);
            }
            if ((l = lvl(weapon, ArcanumEnchantments.DISMOUNT)) > 0 && victim.isPassenger()) {
                a *= 1.0F + 0.25F * l;
            }
            if ((l = lvl(weapon, ArcanumEnchantments.DUELIST)) > 0 && hostileCount(level, attacker) <= 1) {
                a *= 1.0F + 0.15F * l;
            }
            if ((l = lvl(weapon, ArcanumEnchantments.GIANTKILLER)) > 0) {
                float ratio = victim.getMaxHealth() / Math.max(1.0F, attacker.getMaxHealth());
                if (ratio > 1.0F) {
                    a *= 1.0F + Math.min(0.25F * l, 0.08F * l * (ratio - 1.0F));
                }
            }
            if ((l = lvl(weapon, ArcanumEnchantments.PILE_DRIVER)) > 0 && isSmash(attacker, weapon)) {
                a += attacker.fallDistance * 0.6F * l;
                if (attacker instanceof Player smasher) {
                    smasher.getCooldowns().addCooldown(weapon, PILE_DRIVER_COOLDOWN_TICKS);
                }
            }
            if ((l = lvl(weapon, ArcanumEnchantments.SKEWER)) > 0) {
                a *= 1.0F + 0.12F * l * skewerCount(attacker, now);
            }
            if ((l = lvl(weapon, ArcanumEnchantments.STOCCATA)) > 0 && attacker instanceof Player p
                    && RapierCombat.isThrustReady(p)) {
                a *= 1.0F + 0.25F * l;
                if (isCritLike(p) && !p.isSprinting()) {
                    a *= 1.0F + 0.20F * l;
                }
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6D), victim.getZ(), 6, 0.2D, 0.2D, 0.2D, 0.25D);
            }
            if ((l = lvl(weapon, ArcanumEnchantments.SWATH)) > 0) {
                a *= 1.0F + Math.min(0.30F * l, 0.12F * l * sweepCount(level, attacker, victim, now));
            }
            if (lvl(weapon, ArcanumEnchantments.STORED_BLOW) > 0) {
                a += consumeStored(attacker, now);
            }
            if (lvl(weapon, ArcanumEnchantments.SPLITTER) > 0 && victim.getItemBlockingWith() != null) {
                Weapon w = weapon.get(DataComponents.WEAPON);
                if (w != null && w.disableBlockingForSeconds() > 0.0F) {
                    SPLITTER_PENDING.add(victim.getUUID());
                }
            }
        }

        if (source.getDirectEntity() instanceof AbstractArrow arrow) {
            if ((l = lvl(weapon, ArcanumEnchantments.POINTBLANK)) > 0) {
                double dist = attacker.distanceTo(victim);
                float falloff = (float) Mth.clamp(1.0D - (dist - 4.0D) / 16.0D, 0.0D, 1.0D);
                if (falloff > 0.0F) {
                    a *= 1.0F + 0.40F * l * falloff;
                    if (falloff > 0.6F) {
                        level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6D), victim.getZ(), 6, 0.2D, 0.2D, 0.2D, 0.3D);
                        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.PLAYER_ATTACK_CRIT,
                                SoundSource.PLAYERS, 0.6F, 1.4F);
                    }
                }
            }
            if (lvl(weapon, ArcanumEnchantments.TAILWIND) > 0 && arrow.entityTags().contains(TAG_TAILWIND)) {
                a *= 1.6F;
                level.sendParticles(ParticleTypes.CLOUD, victim.getX(), victim.getY(0.6D), victim.getZ(),
                        8, 0.25D, 0.25D, 0.25D, 0.1D);
                level.sendParticles(ParticleTypes.SMALL_GUST, victim.getX(), victim.getY(0.6D), victim.getZ(),
                        3, 0.2D, 0.2D, 0.2D, 0.05D);
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                        SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
            }
            if ((l = lvl(weapon, ArcanumEnchantments.HEADHUNTER)) > 0
                    && arrow.getBoundingBox().getCenter().y >= victim.getEyeY() - 0.35D) {
                a *= 1.0F + 0.55F * l;
                HEADSHOT_BLIND.put(victim.getUUID(), l);
            }
        }
        return a;
    }

    private static float victimSide(ServerLevel level, LivingEntity victim, DamageSource source, LivingEntity attacker,
                                    float a, long now) {
        a = CombatFlourishHandler.modifyIncoming(victim, attacker, a, now);
        Exposed exposed = EXPOSED.get(victim.getUUID());
        if (exposed != null) {
            if (exposed.until() < now) {
                EXPOSED.remove(victim.getUUID());
            } else {
                a *= 1.0F + 0.15F * exposed.lvl();
            }
        }

        if (victim instanceof Player || isTamed(victim)) {
            for (Player guard : level.getEntitiesOfClass(Player.class, victim.getBoundingBox().inflate(6.0D))) {
                if (guard == victim || !guard.isAlive()) continue;
                ItemStack shield = guard.getItemBlockingWith();
                if (shield == null) continue;
                int c = lvl(shield, ArcanumEnchantments.COVER);
                if (c <= 0 || !frontal(guard, source)) continue;
                Vec3 toVictim = new Vec3(victim.getX() - guard.getX(), 0.0D, victim.getZ() - guard.getZ());
                Vec3 look = Vec3.directionFromRotation(0.0F, guard.getYHeadRot());
                if (toVictim.lengthSqr() < 1.0E-6D || look.dot(toVictim.normalize()) > -0.1D) continue;
                a *= 1.0F - 0.18F * c;
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6D), victim.getZ(), 4, 0.25D, 0.25D, 0.25D, 0.1D);
                break;
            }
        }

        if (victim instanceof Player player) {
            int provoke = armor(player, ArcanumEnchantments.PROVOKE);
            if (provoke > 0) {
                int targeting = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16.0D),
                        m -> m.getTarget() == player).size();
                a *= 1.0F - Math.min(0.30F, 0.03F * provoke * targeting);
            }
            int quake = armor(player, ArcanumEnchantments.QUAKE);
            if (quake > 0 && source.is(DamageTypeTags.IS_FALL)) {
                a *= 1.0F - 0.15F * quake;
            }
        }

        ItemStack blocking = victim.getItemBlockingWith();
        if (blocking != null && !source.is(DamageTypeTags.BYPASSES_SHIELD) && frontal(victim, source)) {
            BlocksAttacks ba = blocking.get(DataComponents.BLOCKS_ATTACKS);
            if (ba != null) {
                float blocked = ba.resolveBlockedDamage(source, a, 0.0D);
                if (blocked > 0.0F) {
                    int perfect = lvl(blocking, ArcanumEnchantments.PERFECT_GUARD);
                    if (perfect > 0 && victim instanceof ServerPlayer guardPlayer) {
                        int held = guardPlayer.getTicksUsingItem();
                        if (held > 4 + 2 * perfect && held <= PERFECT_GUARD_ATTEMPT_TICKS) {
                            PERFECT_GUARD_FAILED.add(guardPlayer.getUUID());
                        }
                    }
                    float frac = Math.min(0.95F, blocked / a);
                    float preParapetBlocked = blocked;
                    int parapet = lvl(blocking, ArcanumEnchantments.PARAPET);
                    if (parapet > 0) {
                        float target = Math.min(0.9F, 0.5F + 0.1F * parapet);
                        a *= Math.max(0.0F, (1.0F - target) / Math.max(0.05F, 1.0F - frac));
                    }
                    int storedBlow = lvl(blocking, ArcanumEnchantments.STORED_BLOW);
                    if (storedBlow > 0) {
                        Stored prev = STORED_BLOW.get(victim.getUUID());
                        float base = prev != null && prev.until() >= now ? prev.amount() : 0.0F;
                        float banked = preParapetBlocked * (1.0F + STORED_BLOW_PARAPET_BONUS * parapet);
                        STORED_BLOW.put(victim.getUUID(), new Stored(Math.min(4.0F * storedBlow, base + banked), now + 240L));
                    }
                }
            }
        }
        return a;
    }

    private static int skewerCount(LivingEntity attacker, long now) {
        long[] st = SKEWER.computeIfAbsent(attacker.getUUID(), k -> new long[] {-100L, 0L});
        if (now - st[0] > 4L) {
            st[1] = 0L;
        }
        int count = (int) Math.min(st[1], 5L);
        st[1]++;
        st[0] = now;
        return count;
    }

    private static int sweepCount(ServerLevel level, LivingEntity attacker, LivingEntity victim, long now) {
        long[] cached = SWEEP_COUNT.get(attacker.getUUID());
        if (cached != null && cached[0] == now) {
            return (int) cached[1];
        }
        int count = level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(1.0D, 0.25D, 1.0D),
                e -> e != attacker && e != victim && e.isAlive() && !isAlly(e) && !(e instanceof ArmorStand)).size();
        SWEEP_COUNT.put(attacker.getUUID(), new long[] {now, count});
        return count;
    }

    private static float consumeStored(LivingEntity attacker, long now) {
        Stored stored = STORED_BLOW.remove(attacker.getUUID());
        return stored != null && stored.until() >= now ? stored.amount() : 0.0F;
    }

    public static boolean shouldCancel(ServerLevel level, LivingEntity victim, DamageSource source) {
        long now = level.getGameTime();
        UUID id = victim.getUUID();

        if (source.getEntity() instanceof Mob attacker && !DISARMED.isEmpty()) {
            Long until = DISARMED.get(attacker.getUUID());
            if (until != null) {
                if (until >= now) {
                    return true;
                }
                DISARMED.remove(attacker.getUUID());
            }
        }

        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }

        if (victim instanceof ServerPlayer player) {
            Long iframes = SIDESTEP_IFRAMES.get(id);
            if (iframes != null && iframes >= now) {
                return true;
            }
            Long vault = VAULT_SAFE_UNTIL.get(id);
            if (vault != null && vault >= now && source.is(DamageTypeTags.IS_FALL)) {
                return true;
            }
            if (perfectGuard(level, player, source, now)) {
                return true;
            }
        }
        return rebound(level, victim, source, now);
    }

    private static boolean perfectGuard(ServerLevel level, ServerPlayer player, DamageSource source, long now) {
        if (!player.isUsingItem() || source.is(DamageTypeTags.BYPASSES_SHIELD) || source.getDirectEntity() == null) {
            return false;
        }
        ItemStack use = player.getUseItem();
        int pg = lvl(use, ArcanumEnchantments.PERFECT_GUARD);
        if (pg <= 0 || !use.has(DataComponents.BLOCKS_ATTACKS) || !frontal(player, source)) {
            return false;
        }
        if (player.getTicksUsingItem() > 4 + 2 * pg) {
            return false;
        }
        Long cd = PERFECT_GUARD_CD.get(player.getUUID());
        if (cd != null && cd >= now) {
            return false;
        }
        PERFECT_GUARD_CD.put(player.getUUID(), now + 10L);

        Entity direct = source.getDirectEntity();
        if (direct == source.getEntity() && direct instanceof LivingEntity attacker) {
            attacker.knockback(0.5D + 0.2D * pg, player.getX() - attacker.getX(), player.getZ() - attacker.getZ(), source, 0.0F);
            attacker.hurtMarked = true;
            attacker.stopUsingItem();
            attacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 + 10 * pg, 3, false, true));
            if (attacker instanceof Mob mob) {
                mob.getNavigation().stop();
            }
            if (attacker instanceof Player other) {
                other.resetAttackStrengthTicker();
            }
        }
        Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(0.9D));
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.25D, 0.25D, 0.25D, 0.35D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.2D, 0.2D, 0.2D, 0.4D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.0F, 1.7F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.9F);
        CombatFlourishHandler.onParry(player, source);
        return true;
    }

    private static boolean rebound(ServerLevel level, LivingEntity victim, DamageSource source, long now) {
        ItemStack blocking = victim.getItemBlockingWith();
        if (blocking == null) {
            return false;
        }
        int lvl = lvl(blocking, ArcanumEnchantments.REBOUND);
        if (lvl <= 0 || !(source.getDirectEntity() instanceof Projectile projectile) || !frontal(victim, source)) {
            return false;
        }
        if (projectile instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
            return false;
        }
        Entity shooter = projectile.getOwner();
        if (shooter == null || shooter == victim) {
            return false;
        }
        REBOUNDS.add(new Rebound(level.dimension(), projectile.getUUID(), shooter.getUUID(), victim.getUUID(), lvl));
        if (victim instanceof Player reboundPlayer) {
            reboundPlayer.getCooldowns().addCooldown(blocking, 20);
        }
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.SHIELD_BLOCK.value(),
                SoundSource.PLAYERS, 1.0F, 1.4F);
        return true;
    }

    public static void onHurt(ServerLevel level, LivingEntity victim, DamageSource source, float amount, boolean dealt) {
        if (!dealt) {
            return;
        }
        long now = level.getGameTime();
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;

        if (victim instanceof Player) {
            LAST_COMBAT.put(victim.getUUID(), now);
        }
        if (victim instanceof ServerPlayer ablativePlayer && ABLATIVE_ACTIVE.contains(ablativePlayer.getUUID())
                && armor(ablativePlayer, ArcanumEnchantments.ABLATIVE) <= 0) {
            ablativePlayer.setAbsorptionAmount(0.0F);
            dropAblative(ablativePlayer);
        }
        if (attacker instanceof Player) {
            LAST_COMBAT.put(attacker.getUUID(), now);
            if (victim instanceof Player && attacker != victim) {
                PLAYER_HITS.computeIfAbsent(attacker.getUUID(), k -> new HashMap<>()).put(victim.getUUID(), now);
            }
        }

        if (SPLITTER_PENDING.remove(victim.getUUID()) && attacker != null) {
            ItemStack w = source.getWeaponItem();
            int l = w == null ? 0 : lvl(w, ArcanumEnchantments.SPLITTER);
            if (l > 0) {
                EXPOSED.put(victim.getUUID(), new Exposed(now + 60L + 20L * l, l));
                level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6D), victim.getZ(), 10, 0.3D, 0.4D, 0.3D, 0.2D);
            }
        }

        int blind = HEADSHOT_BLIND.remove(victim.getUUID()) == null ? 0 : 1;
        if (source.getDirectEntity() instanceof AbstractArrow arrow && attacker != null) {
            ItemStack w = source.getWeaponItem();
            int hh = w == null ? 0 : lvl(w, ArcanumEnchantments.HEADHUNTER);
            if (hh > 0 && blind > 0) {
                int duration = 40 + 20 * hh;
                if (lvl(w, ArcanumEnchantments.SMOKE_VEIL) > 0) {
                    duration = duration * 3 / 2;
                    RebuildHandler.smokeCloud(level, attacker, victim.getX(), victim.getY() + 0.5D, victim.getZ());
                }
                victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, duration, 0, false, true));
                level.sendParticles(ParticleTypes.CRIT, arrow.getX(), arrow.getY(), arrow.getZ(), 8, 0.2D, 0.2D, 0.2D, 0.3D);
            }
        }

        if (attacker != null && source.isDirect()) {
            ItemStack weapon = source.getWeaponItem();
            if (weapon != null && !weapon.isEmpty()) {
                meleeAfterHit(level, attacker, weapon, victim, source, now);
            }
        }

    }

    private static void meleeAfterHit(ServerLevel level, LivingEntity attacker, ItemStack weapon, LivingEntity victim,
                                      DamageSource source, long now) {
        int l;
        CombatFlourishHandler.afterMeleeHit(level, attacker, weapon, victim, now);
        boolean smash = isSmash(attacker, weapon);
        if (smash) {
            double fall = attacker.fallDistance;
            float fallfloat = (float) fall;
            if ((l = lvl(weapon, ArcanumEnchantments.AFTERSHOCK)) > 0) {
                aftershock(level, attacker, victim, l);
            }
            if ((l = lvl(weapon, ArcanumEnchantments.STAGGER)) > 0) {
                stagger(level, victim, l, fallfloat, now);
            }
        }

        if ((l = lvl(weapon, ArcanumEnchantments.DISMOUNT)) > 0 && victim.isPassenger()
                && victim.getRandom().nextFloat() < 0.25F * l) {
            victim.stopRiding();
            level.sendParticles(ParticleTypes.CLOUD, victim.getX(), victim.getY(0.5D), victim.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.1D);
        }

        if ((l = lvl(weapon, ArcanumEnchantments.CROSS_CUT)) > 0) {
            crossCut(level, attacker, weapon, victim, l, now);
        }

        if (lvl(weapon, ArcanumEnchantments.DRAWCUT) > 0 && attacker instanceof Player player
                && DRAWCUT_PENDING.remove(player.getUUID())) {
            ATTACK_REFUNDS.put(player.getUUID(), 0.5F * Math.min(lvl(weapon, ArcanumEnchantments.DRAWCUT), DRAWCUT_MAX_LEVEL) / DRAWCUT_MAX_LEVEL);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY(1.0D), player.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.2D);
        }
    }

    private static void aftershock(ServerLevel level, LivingEntity attacker, LivingEntity victim, int lvl) {
        double radius = 3.5D + 2.0D * lvl;
        Vec3 center = victim.position();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(radius, 2.0D, radius),
                t -> t != attacker && t != victim && t.isAlive() && !isAlly(t) && !(t instanceof ArmorStand))) {
            double dist = e.position().distanceTo(center);
            if (dist > radius || dist < 2.5D) {
                continue;
            }
            RebuildHandler.bonusDamage(level, e, attacker, 2.0F + 1.5F * lvl);
            away(e, victim, 0.35D + 0.1D * lvl, 0.45D + 0.12D * lvl);
        }
        for (int ring = 1; ring <= 3; ring++) {
            double r = radius * ring / 3.0D;
            level.sendParticles(ParticleTypes.POOF, center.x, center.y + 0.1D, center.z, 10 + ring * 6, r * 0.5D, 0.05D, r * 0.5D, 0.15D);
        }
        level.playSound(null, center.x, center.y, center.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.0F, 0.9F);
    }

    private static void stagger(ServerLevel level, LivingEntity victim, int lvl, float fall, long now) {
        int ticks = Math.min(80, (int) (20.0F * lvl + Mth.clamp(fall, 0.0F, 20.0F) * 2.0F * lvl));
        victim.setSprinting(false);
        StunHandler.stun(victim, ticks);
    }

    private static void crossCut(ServerLevel level, LivingEntity attacker, ItemStack weapon, LivingEntity victim, int lvl, long now) {
        boolean offhand = weapon == attacker.getOffhandItem();
        Object[] last = CROSS_CUT.get(attacker.getUUID());
        if (last != null && victim.getUUID().equals(last[0]) && !((Boolean) last[1]).equals(offhand)
                && now - (Long) last[2] <= 20L) {
            RebuildHandler.bonusDamage(level, victim, attacker, 1.5F + 1.0F * lvl);
            level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6D), victim.getZ(), 14, 0.3D, 0.3D, 0.3D, 0.35D);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, victim.getX(), victim.getY(0.6D), victim.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            CROSS_CUT.remove(attacker.getUUID());
            return;
        }
        CROSS_CUT.put(attacker.getUUID(), new Object[] {victim.getUUID(), offhand, now});
    }

    public static boolean attackLocked(Player player) {
        if (StunHandler.isStunned(player) || ZephyrState.isActive(player)) {
            return true;
        }
        ItemStack held = player.getMainHandItem();
        return !held.isEmpty() && lvl(held, ArcanumEnchantments.PILE_DRIVER) > 0 && player.getCooldowns().isOnCooldown(held);
    }

    public static void noteAttack(Player player, Entity target) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty() || !(target instanceof LivingEntity) || lvl(held, ArcanumEnchantments.DRAWCUT) <= 0) {
            return;
        }
        boolean crit = player.getAttackStrengthScale(0.5F) > 0.9F && player.fallDistance > 0.0F && !player.onGround()
                && !player.onClimbable() && !player.isInWater() && !player.isMobilityRestricted() && !player.isPassenger()
                && !player.isSprinting();
        if (!crit) {
            return;
        }
        if (player.level().isClientSide()) {
            clientDrawcutFraction = 0.5F * Math.min(lvl(held, ArcanumEnchantments.DRAWCUT), DRAWCUT_MAX_LEVEL) / DRAWCUT_MAX_LEVEL;
        } else {
            DRAWCUT_PENDING.add(player.getUUID());
        }
    }

    public static void tickClient(Player player) {
        if (!player.level().isClientSide() || !player.isLocalPlayer()) {
            return;
        }
        PlayerAttackStrengthAccessor acc = (PlayerAttackStrengthAccessor) (Object) player;
        if (clientDrawcutFraction > 0.0F) {
            int wanted = (int) (player.getCurrentItemAttackStrengthDelay() * clientDrawcutFraction);
            clientDrawcutFraction = 0.0F;
            acc.arsenal$setAttackStrengthTicker(Math.max(acc.arsenal$getAttackStrengthTicker(), wanted));
        }
        int slot = player.getInventory().getSelectedSlot();
        int last = clientQuickdrawSlot;
        clientQuickdrawSlot = slot;
        if (last < 0 || last == slot) {
            return;
        }
        int l = lvl(player.getMainHandItem(), ArcanumEnchantments.QUICKDRAW);
        if (l <= 0) {
            return;
        }
        long now = player.level().getGameTime();
        if (clientQuickdrawCooldown >= now) {
            return;
        }
        clientQuickdrawCooldown = now + (l >= 2 ? 30L : 60L);
        acc.arsenal$setAttackStrengthTicker((int) Math.ceil(player.getCurrentItemAttackStrengthDelay()) + 1);
    }

    public static void onDeath(ServerLevel level, LivingEntity dead, DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity killer)) {
            return;
        }
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || weapon.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        int dread = lvl(weapon, ArcanumEnchantments.DREAD);
        if (dread > 0) {
            double radius = 6.0D + 2.0D * dread;
            for (Mob mob : level.getEntitiesOfClass(Mob.class, dead.getBoundingBox().inflate(radius),
                    m -> m != dead && m != killer && m.isAlive() && m instanceof Enemy)) {
                FLEEING.put(mob.getUUID(), new Flee(level.dimension(), dead.getX(), dead.getZ(), now + 40L + 20L * dread));
                mob.setTarget(null);
            }
            level.sendParticles(ParticleTypes.SMOKE, dead.getX(), dead.getY(0.6D), dead.getZ(), 16, 0.4D, 0.4D, 0.4D, 0.02D);
        }
        if (lvl(weapon, ArcanumEnchantments.REPEATER) > 0 && killer instanceof Player player
                && source.getDirectEntity() instanceof AbstractArrow) {
            repeat(player);
        }
    }

    public static void repeat(Player player) {
        ItemStack crossbow = ItemStack.EMPTY;
        for (ItemStack held : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (held.is(Items.CROSSBOW) && lvl(held, ArcanumEnchantments.REPEATER) > 0) {
                crossbow = held;
                break;
            }
        }
        if (crossbow.isEmpty()
                || !crossbow.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).isEmpty()) {
            return;
        }
        ItemStack ammo = player.getProjectile(crossbow);
        if (ammo.isEmpty()) {
            return;
        }
        ItemStack loaded = ammo.copyWithCount(1);
        boolean freeShot = player.level() instanceof ServerLevel serverLevel
                && EnchantmentHelper.processAmmoUse(serverLevel, crossbow, ammo, 1) <= 0;
        if (freeShot) {
            loaded.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        } else if (!player.getAbilities().instabuild) {
            ammo.shrink(1);
        }
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(List.of(loaded)));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_END.value(),
                SoundSource.PLAYERS, 1.0F, 1.3F);
        openGunslinger(player, crossbow);
    }

    public static boolean gunslingerActive(LivingEntity entity) {
        Long until = GUNSLINGER_UNTIL.get(entity.getUUID());
        return until != null && entity.level().getGameTime() < until;
    }

    private static void openGunslinger(Player player, ItemStack crossbow) {
        int quickCharge = lvl(crossbow, Enchantments.QUICK_CHARGE);
        if (quickCharge <= 0 || lvl(crossbow, ArcanumEnchantments.REPEATER) <= 0) {
            return;
        }
        long now = player.level().getGameTime();
        boolean fresh = !gunslingerActive(player);
        GUNSLINGER_UNTIL.put(player.getUUID(),
                now + GUNSLINGER_BASE_TICKS + GUNSLINGER_TICKS_PER_QUICK_CHARGE * quickCharge);
        if (fresh && player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY(0.9D), player.getZ(),
                    10, 0.3D, 0.4D, 0.3D, 0.15D);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.35F, 1.8F);
        }
    }

    public static void onArrowLaunch(ServerLevel level, AbstractArrow arrow) {
        if (arrow.entityTags().contains(TAG_RAIN)) {
            return;
        }
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null || weapon.isEmpty() || !(arrow.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        int overdraw = lvl(weapon, ArcanumEnchantments.OVERDRAW);
        if (overdraw > 0 && owner instanceof Player) {
            int draw = BOW_DRAW.getOrDefault(owner.getUUID(), 0);
            float extra = Math.max(0, draw - BOW_FULL_DRAW_TICKS);
            if (extra > 0.0F) {
                float frac = Math.min(1.0F, extra / OVERDRAW_RAMP_TICKS);
                arrow.setBaseDamage(baseDamage(arrow) * (1.0D + 0.55D * overdraw * frac));
                if (frac >= 1.0F) {
                    arrow.setCritArrow(true);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, arrow.getX(), arrow.getY(), arrow.getZ(), 14, 0.25D, 0.25D, 0.25D, 0.4D);
                    level.sendParticles(ParticleTypes.CRIT, arrow.getX(), arrow.getY(), arrow.getZ(), 10, 0.2D, 0.2D, 0.2D, 0.4D);
                    level.playSound(null, arrow.getX(), arrow.getY(), arrow.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.9F, 1.5F);
                }
            }
        }
        if (lvl(weapon, ArcanumEnchantments.TAILWIND) > 0 && !owner.onGround() && !owner.isInWater()
                && !owner.isPassenger()) {
            arrow.addTag(TAG_TAILWIND);
        }
        if (lvl(weapon, Enchantments.MULTISHOT) > 0 && weapon.is(Items.CROSSBOW)) {
            multishotArrow(level, arrow, owner);
        }
        int shrapnel = lvl(weapon, ArcanumEnchantments.SHRAPNEL);
        if (shrapnel > 0 && arrow instanceof Arrow && weapon.is(Items.CROSSBOW)) {
            boolean multishot = lvl(weapon, Enchantments.MULTISHOT) > 0;
            shrapnel(level, arrow, owner, weapon, shrapnel, multishot);
        }
    }

    private static void multishotArrow(ServerLevel level, AbstractArrow arrow, LivingEntity owner) {
        arrow.addTag(TAG_MULTISHOT);
        long now = level.getGameTime();
        long[] volley = MULTISHOT_VOLLEY.computeIfAbsent(owner.getUUID(), k -> new long[] {-1L, 0L});
        if (volley[0] != now) {
            volley[0] = now;
            volley[1] = 0L;
            return;
        }
        long index = ++volley[1];
        double degrees = (index % 2 == 1 ? 1.0D : -1.0D) * 3.0D * ((index + 1) / 2);
        Vec3 motion = arrow.getDeltaMovement();
        double speed = motion.length();
        if (speed < 1.0E-6D) {
            return;
        }
        Vec3 n = motion.scale(1.0D / speed);
        double pitch = Math.atan2(n.y, Math.sqrt(n.x * n.x + n.z * n.z)) + Math.toRadians(degrees);
        pitch = Mth.clamp(pitch, -1.5D, 1.5D);
        double yaw = Math.atan2(n.z, n.x);
        arrow.setDeltaMovement(new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch)).scale(speed));
    }

    private static void shrapnel(ServerLevel level, AbstractArrow arrow, LivingEntity owner, ItemStack weapon, int lvl,
                                 boolean synergy) {
        Vec3 motion = arrow.getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-6D) {
            return;
        }
        long now = level.getGameTime();
        Long last = LAST_SHRAPNEL.put(owner.getUUID(), now);
        boolean duplicate = last != null && last == now;
        if (duplicate && synergy) {
            arrow.discard();
            return;
        }
        Vec3 dir = motion.normalize();
        Vec3 side = dir.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 up = side.cross(dir).normalize();
        Vec3 origin = arrow.position();
        RandomSource random = level.getRandom();
        double range = 5.0D + 1.5D * lvl;
        double halfAngle = Math.toRadians(24.0D);
        double spread = Math.tan(halfAngle);
        double cos = Math.cos(halfAngle);

        int streamTicks = FLAME_STREAM_BASE_TICKS + FLAME_STREAM_TICKS_PER_LEVEL * lvl;
        if (!duplicate) {
            float damage = (float) (baseDamage(arrow) * (5.0D + 2.0D * lvl));
            AABB box = new AABB(origin, origin.add(dir.scale(range))).inflate(range * spread + 0.5D);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                    t -> t != owner && t.isAlive() && !isAlly(t) && !(t instanceof ArmorStand))) {
                Vec3 center = e.getBoundingBox().getCenter();
                Vec3 to = center.subtract(origin);
                double dist = to.length();
                if (dist > range + e.getBbWidth() * 0.5D) {
                    continue;
                }
                if (dist > 1.5D && dir.dot(to.scale(1.0D / dist)) < cos) {
                    continue;
                }
                if (level.clip(new ClipContext(origin, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow))
                        .getType() != HitResult.Type.MISS) {
                    continue;
                }
                float falloff = 1.0F - 0.55F * (float) Math.min(1.0D, dist / range);
                RebuildHandler.bonusDamage(level, e, owner, damage * falloff);
                if (synergy) {
                    addBellowsDot(level, owner, e, damage * falloff, streamTicks);
                }
                e.igniteForSeconds(2.0F + lvl);
                away(e, owner, 0.25D + 0.1D * lvl * falloff, 0.1D);
            }
        }

        if (synergy) {
            FLAMES.add(new FlameStream(level.dimension(), owner.getUUID(), origin, dir, side, up, range, spread, cos,
                    1.0F + 0.5F * lvl, streamTicks));
        }

        int flames = 40 + 14 * lvl;
        for (int i = 0; i < flames; i++) {
            double rx;
            double ry;
            do {
                rx = random.nextDouble() * 2.0D - 1.0D;
                ry = random.nextDouble() * 2.0D - 1.0D;
            } while (rx * rx + ry * ry > 1.0D);
            Vec3 d = dir.add(side.scale(rx * spread)).add(up.scale(ry * spread)).normalize();
            double speed = 0.3D + random.nextDouble() * 0.55D;
            level.sendParticles(ParticleTypes.FLAME, origin.x, origin.y, origin.z, 0, d.x, d.y, d.z, speed);
        }
        for (int i = 0; i < 14; i++) {
            double rx = (random.nextDouble() * 2.0D - 1.0D) * 0.6D;
            double ry = (random.nextDouble() * 2.0D - 1.0D) * 0.6D;
            Vec3 d = dir.add(side.scale(rx * spread)).add(up.scale(ry * spread)).normalize();
            level.sendParticles(ParticleTypes.SMOKE, origin.x, origin.y, origin.z, 0, d.x, d.y, d.z, 0.15D + random.nextDouble() * 0.2D);
        }
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.6F, 0.8F);
        arrow.setDeltaMovement(Vec3.ZERO);
        arrow.discard();
    }

    public static void onArrowHitBlock(ServerLevel level, AbstractArrow arrow, BlockPos pos) {
        if (arrow.entityTags().contains(TAG_RAIN)) {
            return;
        }
        ItemStack weapon = arrow.getWeaponItem();
        if (weapon == null || weapon.isEmpty() || !(arrow.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        int rain = lvl(weapon, ArcanumEnchantments.ARROW_RAIN);
        if (rain <= 0) {
            return;
        }
        int count = 8 + 5 * rain;
        double radius = 4.5D + 1.5D * rain;
        RAINS.add(new RainVolley(level.dimension(), owner.getUUID(), weapon.copy(), pos.getX() + 0.5D, pos.getY() + 1.0D,
                pos.getZ() + 0.5D, radius, baseDamage(arrow) * 0.6D, count));
        level.playSound(null, pos, SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    private static boolean solidAt(ServerLevel level, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        return !level.hasChunkAt(p) || !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    private static double rainHeight(ServerLevel level, double x, double baseY, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int y = Mth.floor(baseY);
        int guard = 0;
        while (guard++ < 8 && solidAt(level, bx, y, bz)) {
            y++;
        }
        if (solidAt(level, bx, y, bz)) {
            return Double.NaN;
        }
        int top = y;
        int limit = y + 14;
        while (top < limit && !solidAt(level, bx, top + 1, bz)) {
            top++;
        }
        return top + 0.5D;
    }

    private static void dropRainArrow(ServerLevel level, LivingEntity owner, RainVolley volley) {
        RandomSource random = level.getRandom();
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double dist = volley.radius * Math.sqrt(random.nextDouble());
        double x = volley.x + Math.cos(angle) * dist;
        double z = volley.z + Math.sin(angle) * dist;
        double y = rainHeight(level, x, volley.y, z);
        if (Double.isNaN(y)) {
            return;
        }
        Arrow falling = new Arrow(level, owner, new ItemStack(Items.ARROW), volley.weapon);
        falling.pickup = AbstractArrow.Pickup.DISALLOWED;
        falling.setPos(x, y, z);
        falling.setDeltaMovement(0.0D, -2.4D, 0.0D);
        falling.setBaseDamage(volley.damage);
        falling.addTag(TAG_RAIN);
        level.addFreshEntity(falling);
        EXPIRING.put(falling.getUUID(), new Expiring(level.dimension(), level.getGameTime() + 80L));
        if (random.nextInt(3) == 0) {
            level.playSound(null, x, y, z, SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.35F, 1.4F + random.nextFloat() * 0.4F);
        }
    }

    private static void tickRain(MinecraftServer server) {
        Iterator<RainVolley> it = RAINS.iterator();
        while (it.hasNext()) {
            RainVolley volley = it.next();
            ServerLevel level = server.getLevel(volley.dim);
            if (level == null || !(level.getEntity(volley.owner) instanceof LivingEntity owner) || !owner.isAlive()) {
                it.remove();
                continue;
            }
            if (volley.delay > 0) {
                volley.delay--;
                continue;
            }
            RandomSource random = level.getRandom();
            int burst = random.nextFloat() < 0.35F ? 2 : 1;
            for (int i = 0; i < burst && volley.remaining > 0; i++) {
                dropRainArrow(level, owner, volley);
                volley.remaining--;
            }
            volley.delay = random.nextInt(3);
            if (volley.remaining <= 0) {
                it.remove();
            }
        }
    }

    private static void addBellowsDot(ServerLevel level, LivingEntity owner, LivingEntity target, float totalDamage,
                                      int durationTicks) {
        int pulses = Math.max(1, durationTicks / BELLOWS_DOT_INTERVAL_TICKS);
        for (BellowsDot dot : BELLOWS_DOTS) {
            if (dot.owner.equals(owner.getUUID()) && dot.target.equals(target.getUUID())) {
                float remaining = dot.perPulse * dot.pulsesLeft;
                dot.perPulse = (remaining + totalDamage) / pulses;
                dot.pulsesLeft = pulses;
                return;
            }
        }
        BELLOWS_DOTS.add(new BellowsDot(level.dimension(), owner.getUUID(), target.getUUID(), totalDamage / pulses, pulses));
    }

    private static void tickBellowsDots(MinecraftServer server) {
        if (BELLOWS_DOTS.isEmpty()) {
            return;
        }
        Iterator<BellowsDot> it = BELLOWS_DOTS.iterator();
        while (it.hasNext()) {
            BellowsDot dot = it.next();
            ServerLevel level = server.getLevel(dot.dim);
            if (level == null || !(level.getEntity(dot.target) instanceof LivingEntity target) || !target.isAlive()) {
                it.remove();
                continue;
            }
            if (++dot.tick % BELLOWS_DOT_INTERVAL_TICKS != 0) {
                continue;
            }
            LivingEntity owner = level.getEntity(dot.owner) instanceof LivingEntity living ? living : null;
            RebuildHandler.dotDamage(level, target, owner, dot.perPulse);
            level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY(0.5D), target.getZ(), 1, 0.2D, 0.3D, 0.2D, 0.01D);
            if (--dot.pulsesLeft <= 0) {
                it.remove();
            }
        }
    }

    private static void tickFlames(MinecraftServer server) {
        if (FLAMES.isEmpty()) {
            return;
        }
        Iterator<FlameStream> it = FLAMES.iterator();
        while (it.hasNext()) {
            FlameStream flame = it.next();
            ServerLevel level = server.getLevel(flame.dim);
            if (level == null || --flame.ticksLeft <= 0) {
                it.remove();
                continue;
            }
            RandomSource random = level.getRandom();
            for (int i = 0; i < 6; i++) {
                double rx;
                double ry;
                do {
                    rx = random.nextDouble() * 2.0D - 1.0D;
                    ry = random.nextDouble() * 2.0D - 1.0D;
                } while (rx * rx + ry * ry > 1.0D);
                Vec3 d = flame.dir.add(flame.side.scale(rx * flame.spread)).add(flame.up.scale(ry * flame.spread)).normalize();
                double speed = 0.25D + random.nextDouble() * 0.45D;
                level.sendParticles(ParticleTypes.FLAME, flame.origin.x, flame.origin.y, flame.origin.z,
                        0, d.x, d.y, d.z, speed);
            }
            if (flame.ticksLeft % 3 == 0) {
                for (int i = 0; i < 2; i++) {
                    double rx = (random.nextDouble() * 2.0D - 1.0D) * 0.6D;
                    double ry = (random.nextDouble() * 2.0D - 1.0D) * 0.6D;
                    Vec3 d = flame.dir.add(flame.side.scale(rx * flame.spread)).add(flame.up.scale(ry * flame.spread)).normalize();
                    level.sendParticles(ParticleTypes.SMOKE, flame.origin.x, flame.origin.y, flame.origin.z,
                            0, d.x, d.y, d.z, 0.1D + random.nextDouble() * 0.15D);
                }
            }
            if (flame.ticksLeft % FLAME_STREAM_PULSE_TICKS == 0) {
                igniteFlame(level, flame);
            }
        }
    }

    private static void igniteFlame(ServerLevel level, FlameStream flame) {
        Vec3 origin = flame.origin;
        AABB box = new AABB(origin, origin.add(flame.dir.scale(flame.range))).inflate(flame.range * flame.spread + 0.5D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                t -> t.isAlive() && !isAlly(t) && !(t instanceof ArmorStand))) {
            Vec3 center = e.getBoundingBox().getCenter();
            Vec3 to = center.subtract(origin);
            double dist = to.length();
            if (dist > flame.range + e.getBbWidth() * 0.5D) {
                continue;
            }
            if (dist > 1.5D && flame.dir.dot(to.scale(1.0D / dist)) < flame.cos) {
                continue;
            }
            if (level.clip(new ClipContext(origin, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    CollisionContext.empty())).getType() != HitResult.Type.MISS) {
                continue;
            }
            e.igniteForSeconds(flame.igniteSeconds);
        }
    }

    public static void onRapierParry(ServerPlayer victim, LivingEntity attacker, ItemStack rapier) {
        int l = lvl(rapier, ArcanumEnchantments.DISARM);
        if (l <= 0) {
            return;
        }
        disarmTarget((ServerLevel) victim.level(), attacker, l);
    }

    private static void disarmTarget(ServerLevel level, LivingEntity target, int l) {
        if (target instanceof Player other) {
            ItemStack held = other.getMainHandItem();
            if (!held.isEmpty()) {
                other.getCooldowns().addCooldown(held, 40 + 20 * l);
            }
        } else if (target instanceof Mob mob) {
            DISARMED.put(mob.getUUID(), level.getGameTime() + 40L + 30L * l);
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY(0.7D), target.getZ(),
                10, 0.3D, 0.3D, 0.3D, 0.2D);
    }

    public static boolean tryThroughGuard(ServerLevel level, LivingEntity attacker, LivingEntity victim, ItemStack weapon) {
        if (!(attacker instanceof Player)) {
            return false;
        }
        Long until = THROUGH_GUARD_UNTIL.get(attacker.getUUID());
        if (until == null || level.getGameTime() > until) {
            return false;
        }
        int l = lvl(weapon, ArcanumEnchantments.DISARM);
        if (l <= 0 || lvl(weapon, ArcanumEnchantments.FLECHE) <= 0) {
            return false;
        }
        THROUGH_GUARD_UNTIL.remove(attacker.getUUID());
        disarmTarget(level, victim, l);
        level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.8D), victim.getZ(),
                10, 0.25D, 0.3D, 0.25D, 0.25D);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 0.5F, 1.7F);
        return true;
    }

    public static void onRapierThrust(ServerPlayer player) {
        int l = lvl(player.getMainHandItem(), ArcanumEnchantments.FLECHE);
        if (l <= 0) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-6D) {
            return;
        }
        Vec3 push = flat.normalize().scale(0.9D + 0.35D * l);
        player.setDeltaMovement(player.getDeltaMovement().add(push.x, 0.1D, push.z));
        player.hurtMarked = true;
        ServerLevel level = (ServerLevel) player.level();
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.2D), player.getZ(), 8, 0.2D, 0.1D, 0.2D, 0.05D);
        if (lvl(player.getMainHandItem(), ArcanumEnchantments.DISARM) > 0) {
            THROUGH_GUARD_UNTIL.put(player.getUUID(), level.getGameTime() + 30L);
        }
    }

    public static double stoccataReach(ItemStack rapier) {
        return 0.5D * lvl(rapier, ArcanumEnchantments.STOCCATA);
    }

    public static void onSwing(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!held.is(SPEARS) || player.getXRot() < VAULT_MIN_PITCH || !player.onGround() || player.isPassenger()
                || player.isSpectator()) {
            return;
        }
        long now = player.level().getGameTime();
        Long cd = VAULT_CD.get(player.getUUID());
        if ((cd != null && cd >= now) || player.getCooldowns().isOnCooldown(held)) {
            return;
        }
        if (jabbingTarget(player)) {
            return;
        }
        VAULT_CD.put(player.getUUID(), now + VAULT_COOLDOWN_TICKS);
        com.aura.lamplight.puppeteer.PlayerAnimationTracker.claim(player, com.aura.lamplight.puppeteer.Puppeteer.id("spear_vault"), "attack");
        player.getCooldowns().addCooldown(held, VAULT_COOLDOWN_TICKS);
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-6D ? Vec3.ZERO : flat.normalize().scale(VAULT_FORWARD);
        player.setDeltaMovement(flat.x, VAULT_UP, flat.z);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        
        // ive been watching a lot of gothamchess lately for some reason
        // lowkey i think i should learn chess, at least a little bit

        player.setIgnoreFallDamageFromCurrentImpulse(true, player.position());
        ServerLevel level = (ServerLevel) player.level();
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 10, 0.3D, 0.05D, 0.3D, 0.05D);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    private static boolean jabbingTarget(ServerPlayer player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getLookAngle().scale(VAULT_TARGET_REACH));
        AABB search = new AABB(from, to).inflate(1.0D);
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, search,
                t -> t != player && t.isAlive() && !t.isSpectator() && t.isPickable())) {
            if (e.getBoundingBox().inflate(e.getPickRadius()).clip(from, to).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private static void sidestep(ServerPlayer player, int direction) {
        int l = armor(player, ArcanumEnchantments.SIDESTEP);
        if (l <= 0 || !player.isAlive() || player.isPassenger() || player.isFallFlying() || player.isSpectator()) {
            return;
        }
        long now = player.level().getGameTime();
        Long cd = SIDESTEP_CD.get(player.getUUID());
        ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
        if ((cd != null && cd >= now) || (!legs.isEmpty() && player.getCooldowns().isOnCooldown(legs))) {
            return;
        }
        SIDESTEP_CD.put(player.getUUID(), now + SIDESTEP_COOLDOWN_TICKS);
        com.aura.lamplight.puppeteer.PlayerAnimationTracker.playOnce(player, com.aura.lamplight.puppeteer.Puppeteer.id(direction == 0 ? "sidestep_left" : direction == 1 ? "sidestep_right" : "sidestep_back"));
        if (!legs.isEmpty()) {
            player.getCooldowns().addCooldown(legs, SIDESTEP_COOLDOWN_TICKS);
        }
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0D, Mth.cos(yaw));
        Vec3 left = new Vec3(Mth.cos(yaw), 0.0D, Mth.sin(yaw));
        Vec3 dir = switch (direction) {
            case 0 -> left;
            case 1 -> left.scale(-1.0D);
            default -> forward.scale(-1.0D);
        };
        double power = 0.7D + 0.15D * l;
        player.setDeltaMovement(player.getDeltaMovement().add(dir.x * power, 0.08D, dir.z * power));
        player.hurtMarked = true;
        SIDESTEP_IFRAMES.put(player.getUUID(), now + 6L + 2L * l);
        ServerLevel level = (ServerLevel) player.level();
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.2D), player.getZ(), 8, 0.25D, 0.1D, 0.25D, 0.04D);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 1.5F);
    }

    public static void tick(ServerLevel level, ServerPlayer player) {
        long now = level.getGameTime();
        UUID id = player.getUUID();

        ablative(player, now);
        ShieldCooldowns.enforce(player);

        if (lvl(player.getItemBySlot(EquipmentSlot.HEAD), ArcanumEnchantments.CLEAR_HEAD) > 0) {
            if (player.hasEffect(MobEffects.NAUSEA)) player.removeEffect(MobEffects.NAUSEA);
            if (player.hasEffect(MobEffects.BLINDNESS)) player.removeEffect(MobEffects.BLINDNESS);
        }

        bash(level, player, now);
        overdraw(level, player);
        quickdraw(player, now);

        if (PERFECT_GUARD_FAILED.remove(id)) {
            ItemStack use = player.getUseItem();
            if (player.isUsingItem() && use.has(DataComponents.BLOCKS_ATTACKS)) {
                player.getCooldowns().addCooldown(use, RapierCombat.PARRY_WHIFF_COOLDOWN_TICKS);
                player.stopUsingItem();
                level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY(1.0D), player.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.02D);
            }
        }

        Float refund = ATTACK_REFUNDS.remove(id);
        if (refund != null) {
            PlayerAttackStrengthAccessor acc = (PlayerAttackStrengthAccessor) (Object) player;
            int wanted = refund >= 1.0F
                    ? (int) Math.ceil(player.getCurrentItemAttackStrengthDelay()) + 1
                    : (int) (player.getCurrentItemAttackStrengthDelay() * refund);
            acc.arsenal$setAttackStrengthTicker(Math.max(acc.arsenal$getAttackStrengthTicker(), wanted));
        }

        if (now % 10L == 0L) {
            provoke(level, player);
        }

        ArsenalTools.tickPlayer(level, player, now);
    }

    private static void dropAblative(ServerPlayer player) {
        ABLATIVE_ACTIVE.remove(player.getUUID());
        AttributeInstance maxAbsorption = player.getAttribute(Attributes.MAX_ABSORPTION);
        if (maxAbsorption != null && maxAbsorption.hasModifier(ABLATIVE_CAP_ID)) {
            maxAbsorption.removeModifier(ABLATIVE_CAP_ID);
        }
    }

    private static void ablative(ServerPlayer player, long now) {
        int l = armor(player, ArcanumEnchantments.ABLATIVE);
        UUID id = player.getUUID();
        AttributeInstance maxAbsorption = player.getAttribute(Attributes.MAX_ABSORPTION);
        if (l <= 0) {
            if (ABLATIVE_ACTIVE.contains(id) && player.getAbsorptionAmount() <= 0.0F) {
                dropAblative(player);
            }
            return;
        }
        float cap = 4.0F * l;
        if (maxAbsorption != null) {
            AttributeModifier current = maxAbsorption.getModifier(ABLATIVE_CAP_ID);
            if (current == null || current.amount() != cap) {
                maxAbsorption.addOrUpdateTransientModifier(new AttributeModifier(ABLATIVE_CAP_ID, cap,
                        AttributeModifier.Operation.ADD_VALUE));
            }
        }
        ABLATIVE_ACTIVE.add(id);
        long last = LAST_COMBAT.getOrDefault(id, -1000L);
        if (now - last >= 100L && now % 20L == 0L && player.getAbsorptionAmount() < cap) {
            player.setAbsorptionAmount(Math.min(cap, player.getAbsorptionAmount() + 1.0F));
        }
    }

    private static void bash(ServerLevel level, ServerPlayer player, long now) {
        if (!player.isSprinting()) {
            return;
        }
        ItemStack shield = player.getItemBlockingWith();
        if (shield == null) {
            return;
        }
        int l = lvl(shield, ArcanumEnchantments.BASH);
        if (l <= 0) {
            return;
        }
        Long cd = BASH_CD.get(player.getUUID());
        if ((cd != null && cd >= now) || player.getCooldowns().isOnCooldown(shield)) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-6D) {
            return;
        }
        flat = flat.normalize();
        AABB box = player.getBoundingBox().inflate(0.35D).move(flat.x * 0.9D, 0.0D, flat.z * 0.9D);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                t -> t != player && t.isAlive() && !isAlly(t) && !(t instanceof ArmorStand))) {
            BASH_CD.put(player.getUUID(), now + BASH_ITEM_COOLDOWN_TICKS);
            DamageSource src = level.damageSources().playerAttack(player);
            RebuildHandler.bonusDamage(level, target, player, 2.0F + 1.0F * l);
            target.knockback(0.9D + 0.3D * l, player.getX() - target.getX(), player.getZ() - target.getZ(), src, 0.0F);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 + 10 * l, 6, false, true));
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
            }
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6D), target.getZ(), 12, 0.3D, 0.3D, 0.3D, 0.3D);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.0F, 0.7F);
            player.getCooldowns().addCooldown(shield, BASH_ITEM_COOLDOWN_TICKS);
            player.stopUsingItem();
            break;
        }
    }

    private static void overdraw(ServerLevel level, ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        ItemStack use = player.isUsingItem() ? player.getUseItem() : ItemStack.EMPTY;
        int l = use.is(Items.BOW) ? lvl(use, ArcanumEnchantments.OVERDRAW) : 0;
        if (l > 0) {
            int ticks = player.getTicksUsingItem();
            BOW_DRAW.put(player.getUUID(), ticks);
            if (ticks >= BOW_FULL_DRAW_TICKS) {
                AttributeModifier current = speed.getModifier(OVERDRAW_SLOW_ID);
                double amount = -0.12D * l;
                if (current == null || current.amount() != amount) {
                    speed.addOrUpdateTransientModifier(new AttributeModifier(OVERDRAW_SLOW_ID, amount,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
                int maxTicks = BOW_FULL_DRAW_TICKS + OVERDRAW_RAMP_TICKS;
                Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.7D));
                if (ticks == maxTicks) {
                    level.sendParticles(ParticleTypes.CRIT, hand.x, hand.y, hand.z, 14, 0.25D, 0.25D, 0.25D, 0.3D);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, 12, 0.3D, 0.3D, 0.3D, 0.4D);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.PLAYERS, 1.0F, 1.9F);
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_HIT_PLAYER,
                            SoundSource.PLAYERS, 0.6F, 1.6F);
                } else if (ticks > maxTicks && ticks % 4 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, 2, 0.2D, 0.2D, 0.2D, 0.1D);
                }
                return;
            }
        }
        if (speed.hasModifier(OVERDRAW_SLOW_ID)) {
            speed.removeModifier(OVERDRAW_SLOW_ID);
        }
    }

    private static void quickdraw(ServerPlayer player, long now) {
        UUID id = player.getUUID();
        int slot = player.getInventory().getSelectedSlot();
        Integer last = LAST_SELECTED_SLOT.put(id, slot);
        if (last == null || last == slot) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        int l = lvl(held, ArcanumEnchantments.QUICKDRAW);
        if (l <= 0) {
            return;
        }
        Long cd = QUICKDRAW_CD.get(id);
        if (cd != null && cd >= now) {
            return;
        }
        QUICKDRAW_CD.put(id, now + (l >= 2 ? 30L : 60L));
        PlayerAttackStrengthAccessor acc = (PlayerAttackStrengthAccessor) (Object) player;
        acc.arsenal$setAttackStrengthTicker((int) Math.ceil(player.getCurrentItemAttackStrengthDelay()) + 1);
    }

    private static final long FLICKER_COOLDOWN_TICKS = 40L;

    public static void flicker(ServerPlayer player, ItemStack weapon) {
        if (lvl(weapon, ArcanumEnchantments.FEINT) <= 0 || lvl(weapon, ArcanumEnchantments.QUICKDRAW) <= 0) {
            return;
        }
        long now = player.level().getGameTime();
        Long cd = FLICKER_CD.get(player.getUUID());
        if (cd != null && cd >= now) {
            return;
        }
        FLICKER_CD.put(player.getUUID(), now + FLICKER_COOLDOWN_TICKS);
        PlayerAttackStrengthAccessor acc = (PlayerAttackStrengthAccessor) (Object) player;
        acc.arsenal$setAttackStrengthTicker((int) Math.ceil(player.getCurrentItemAttackStrengthDelay()) + 1);
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getEyeY() - 0.4D,
                    player.getZ(), 5, 0.25D, 0.2D, 0.25D, 0.2D);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.35F, 2.0F);
        }
    }

    public static void onLanded(LivingEntity entity, double fallDistance) {
        if (!(entity instanceof ServerPlayer player) || player.isSpectator() || fallDistance < 3.0D) {
            return;
        }
        int quake = armor(player, ArcanumEnchantments.QUAKE);
        if (quake <= 0) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        double power = Mth.clamp(fallDistance, 3.0D, 16.0D);
        double radius = 2.5D + quake + power * 0.15D;
        boolean backdraft = armor(player, ArcanumEnchantments.FLAME_WALKER) > 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 1.5D, radius),
                t -> t != player && t.isAlive() && !isAlly(t) && !(t instanceof ArmorStand))) {
            if (e.distanceTo(player) > radius) {
                continue;
            }
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40 + 20 * quake, 2, false, true));
            away(e, player, 0.45D + 0.03D * power, 0.3D);
            if (backdraft) {
                e.igniteForSeconds(3.0F);
            }
        }
        RebuildHandler.slamParticles(level, player.getX(), player.getY(), player.getZ(), power, 1.0D, 0.3D);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.9F, 1.1F);
        if (!backdraft) {
            return;
        }
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, false, true));
        for (int i = 0; i < 12; i++) {
            double a = i * (Math.PI * 2.0D / 12.0D);
            double x = player.getX() + Math.cos(a) * radius * 0.85D;
            double z = player.getZ() + Math.sin(a) * radius * 0.85D;
            BlockPos at = BlockPos.containing(x, player.getY() + 0.2D, z);
            if (!level.getBlockState(at).isAir() || !level.getBlockState(at.below()).isSolidRender()) {
                continue;
            }
            net.minecraft.world.level.block.state.BlockState fire =
                    net.minecraft.world.level.block.BaseFireBlock.getState(level, at);
            if (fire.canSurvive(level, at)) {
                level.setBlockAndUpdate(at, fire);
            }
            level.sendParticles(ParticleTypes.FLAME, x, at.getY() + 0.2D, z, 4, 0.15D, 0.1D, 0.15D, 0.01D);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7F, 0.8F);
    }

    private static void provoke(ServerLevel level, ServerPlayer player) {
        int l = armor(player, ArcanumEnchantments.PROVOKE);
        if (l <= 0) {
            return;
        }
        double radius = 10.0D + 3.0D * l;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius),
                m -> m.isAlive() && m instanceof Enemy)) {
            LivingEntity target = mob.getTarget();
            if (target == player) continue;
            if ((target == null || mob.distanceToSqr(player) < mob.distanceToSqr(target)) && mob.hasLineOfSight(player)
                    && !FLEEING.containsKey(mob.getUUID()) && !DISARMED.containsKey(mob.getUUID())) {
                mob.setTarget(player);
            }
        }
    }

    public static void tickGlobal(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        ArsenalTools.tickGlobal(server);
        StunHandler.tick(server);
        CombatFlourishHandler.tick(now);
        tickRain(server);
        tickFlames(server);
        tickBellowsDots(server);

        if (!REBOUNDS.isEmpty()) {
            for (Rebound r : REBOUNDS) {
                applyRebound(server, r);
            }
            REBOUNDS.clear();
        }

        if (!EXPIRING.isEmpty()) {
            Iterator<Map.Entry<UUID, Expiring>> it = EXPIRING.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Expiring> e = it.next();
                ServerLevel level = server.getLevel(e.getValue().dim());
                if (level == null) {
                    it.remove();
                    continue;
                }
                Entity entity = level.getEntity(e.getKey());
                if (entity == null || entity.isRemoved()) {
                    it.remove();
                } else if (level.getGameTime() >= e.getValue().until()) {
                    entity.discard();
                    it.remove();
                }
            }
        }

        if (!STAGGERED.isEmpty()) {
            Iterator<Map.Entry<UUID, Timed>> it = STAGGERED.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Timed> e = it.next();
                ServerLevel level = server.getLevel(e.getValue().dim());
                Entity entity = level == null ? null : level.getEntity(e.getKey());
                if (entity instanceof LivingEntity living && !living.isRemoved() && level.getGameTime() < e.getValue().until()) {
                    continue;
                }
                if (entity instanceof LivingEntity living) {
                    AttributeInstance jump = living.getAttribute(Attributes.JUMP_STRENGTH);
                    if (jump != null && jump.hasModifier(STAGGER_JUMP_ID)) {
                        jump.removeModifier(STAGGER_JUMP_ID);
                    }
                }
                it.remove();
            }
        }

        if (!FLEEING.isEmpty() && now % 5L == 0L) {
            Iterator<Map.Entry<UUID, Flee>> it = FLEEING.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Flee> e = it.next();
                Flee flee = e.getValue();
                ServerLevel level = server.getLevel(flee.dim());
                Entity entity = level == null ? null : level.getEntity(e.getKey());
                if (!(entity instanceof Mob mob) || mob.isRemoved() || level.getGameTime() > flee.until()) {
                    it.remove();
                    continue;
                }
                mob.setTarget(null);
                Vec3 dir = new Vec3(mob.getX() - flee.fromX(), 0.0D, mob.getZ() - flee.fromZ());
                dir = dir.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : dir.normalize();
                mob.getNavigation().moveTo(mob.getX() + dir.x * 10.0D, mob.getY(), mob.getZ() + dir.z * 10.0D, 1.3D);
            }
        }

        if (!EXPOSED.isEmpty() && now % 40L == 0L) {
            EXPOSED.values().removeIf(x -> x.until() < now);
        }
        if (!SPLITTER_PENDING.isEmpty()) {
            SPLITTER_PENDING.clear();
        }
        if (!HEADSHOT_BLIND.isEmpty()) {
            HEADSHOT_BLIND.clear();
        }
        if (!DRAWCUT_PENDING.isEmpty()) {
            DRAWCUT_PENDING.clear();
        }
    }

    private static void applyRebound(MinecraftServer server, Rebound r) {
        ServerLevel level = server.getLevel(r.dim());
        if (level == null) {
            return;
        }
        Entity projectile = level.getEntity(r.projectile());
        Entity shooter = level.getEntity(r.shooter());
        Entity defender = level.getEntity(r.defender());
        if (!(projectile instanceof Projectile proj) || projectile.isRemoved() || shooter == null || defender == null) {
            return;
        }
        Vec3 aim = shooter.getEyePosition().subtract(proj.position());
        if (aim.lengthSqr() < 1.0E-6D) {
            return;
        }
        proj.setOwner(defender);
        proj.setDeltaMovement(aim.normalize().scale(1.4D + 0.3D * r.lvl()));
        proj.hurtMarked = true;
        proj.needsSync = true;
        level.sendParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 6, 0.15D, 0.15D, 0.15D, 0.2D);
    }
}
