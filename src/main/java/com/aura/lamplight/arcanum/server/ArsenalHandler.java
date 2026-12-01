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
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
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
public final class ArsenalHandler {
    private ArsenalHandler() {}

    private static final String TAG_PELLET = "lamplight_shrapnel";
    private static final String TAG_RAIN = "lamplight_arrow_rain";
    private static final Identifier OVERDRAW_SLOW_ID = Identifier.fromNamespaceAndPath("lamplight", "overdraw_slow");
    private static final Identifier STAGGER_JUMP_ID = Identifier.fromNamespaceAndPath("lamplight", "stagger_jump");
    private static final int BOW_FULL_DRAW_TICKS = 20;

    private record Timed(ResourceKey<Level> dim, long until) {}
    private record Exposed(long until, int lvl) {}
    private record Stored(float amount, long until) {}
    private record Flee(ResourceKey<Level> dim, double fromX, double fromZ, long until) {}
    private record Expiring(ResourceKey<Level> dim, long until) {}
    private record Rebound(ResourceKey<Level> dim, UUID projectile, UUID shooter, UUID defender, int lvl) {}

    private static final Map<UUID, Long> LAST_COMBAT = new HashMap<>();
    private static final Set<UUID> ABLATIVE_ACTIVE = new HashSet<>();
    private static final Map<UUID, Long> PERFECT_GUARD_CD = new HashMap<>();
    private static final Map<UUID, Long> BASH_CD = new HashMap<>();
    private static final Map<UUID, Long> SIDESTEP_CD = new HashMap<>();
    private static final Map<UUID, Long> SIDESTEP_IFRAMES = new HashMap<>();
    private static final Map<UUID, Long> VAULT_CD = new HashMap<>();
    private static final Map<UUID, Long> VAULT_SAFE_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> QUICKDRAW_CD = new HashMap<>();
    private static final Map<UUID, Integer> LAST_SELECTED_SLOT = new HashMap<>();
    private static final Map<UUID, Stored> STORED_BLOW = new HashMap<>();
    private static final Map<UUID, Integer> REBUKE_ARMED = new HashMap<>();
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
    private static final Map<UUID, Object[]> DRAWN = new HashMap<>();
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
        ABLATIVE_ACTIVE.remove(id);
        PERFECT_GUARD_CD.remove(id);
        BASH_CD.remove(id);
        SIDESTEP_CD.remove(id);
        SIDESTEP_IFRAMES.remove(id);
        VAULT_CD.remove(id);
        VAULT_SAFE_UNTIL.remove(id);
        QUICKDRAW_CD.remove(id);
        LAST_SELECTED_SLOT.remove(id);
        STORED_BLOW.remove(id);
        REBUKE_ARMED.remove(id);
        SKEWER.remove(id);
        SWEEP_COUNT.remove(id);
        CROSS_CUT.remove(id);
        ATTACK_REFUNDS.remove(id);
        BOW_DRAW.remove(id);
        ArsenalTools.clearPlayer(id);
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
            }
            if ((l = lvl(weapon, ArcanumEnchantments.SKEWER)) > 0) {
                a *= 1.0F + 0.12F * l * skewerCount(attacker, now);
            }
            if ((l = lvl(weapon, ArcanumEnchantments.STOCCATA)) > 0 && attacker instanceof Player p
                    && RapierCombat.isThrustReady(p) && isCritLike(p)) {
                a *= 1.0F + 0.20F * l;
            }
            if ((l = lvl(weapon, ArcanumEnchantments.SWATH)) > 0) {
                a *= 1.0F + Math.min(0.12F * l, 0.04F * l * sweepCount(level, attacker, victim, now));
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
                float dist = (float) attacker.distanceTo(victim);
                a *= 1.0F + 0.18F * l * Math.max(0.0F, 1.0F - dist / 14.0F);
            }
            if ((l = lvl(weapon, ArcanumEnchantments.HEADHUNTER)) > 0
                    && arrow.getBoundingBox().getCenter().y >= victim.getEyeY() - 0.35D) {
                a *= 1.0F + 0.20F * l;
                HEADSHOT_BLIND.put(victim.getUUID(), l);
            }
        }
        return a;
    }

    private static float victimSide(ServerLevel level, LivingEntity victim, DamageSource source, LivingEntity attacker,
                                    float a, long now) {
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
                    float frac = Math.min(0.95F, blocked / a);
                    int parapet = lvl(blocking, ArcanumEnchantments.PARAPET);
                    if (parapet > 0) {
                        float target = Math.min(0.9F, 0.5F + 0.1F * parapet);
                        a *= Math.max(0.0F, (1.0F - target) / Math.max(0.05F, 1.0F - frac));
                        blocked = a * frac;
                    }
                    int storedBlow = lvl(blocking, ArcanumEnchantments.STORED_BLOW);
                    if (storedBlow > 0) {
                        Stored prev = STORED_BLOW.get(victim.getUUID());
                        float base = prev != null && prev.until() >= now ? prev.amount() : 0.0F;
                        STORED_BLOW.put(victim.getUUID(), new Stored(Math.min(4.0F * storedBlow, base + blocked), now + 240L));
                    }
                    int rebuke = lvl(blocking, ArcanumEnchantments.REBUKE);
                    if (rebuke > 0) {
                        REBUKE_ARMED.put(victim.getUUID(), rebuke);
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
        if (attacker instanceof Player) {
            LAST_COMBAT.put(attacker.getUUID(), now);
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
                victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40 + 20 * hh, 0, false, true));
                level.sendParticles(ParticleTypes.CRIT, arrow.getX(), arrow.getY(), arrow.getZ(), 8, 0.2D, 0.2D, 0.2D, 0.3D);
            }
        }

        if (attacker != null && source.isDirect()) {
            ItemStack weapon = source.getWeaponItem();
            if (weapon != null && !weapon.isEmpty()) {
                meleeAfterHit(level, attacker, weapon, victim, source, now);
            }
        }

        if (victim instanceof Player player && source.is(DamageTypeTags.IS_FALL)) {
            int quake = armor(player, ArcanumEnchantments.QUAKE);
            if (quake > 0) {
                double radius = 2.5D + quake;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 1.0D, radius),
                        t -> t != player && t.isAlive() && !isAlly(t))) {
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40 + 20 * quake, 2, false, true));
                    away(e, player, 0.45D, 0.3D);
                }
                level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY(0.1D), player.getZ(), 24, radius * 0.4D, 0.1D, radius * 0.4D, 0.05D);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.8F, 1.1F);
            }
        }
    }

    private static void meleeAfterHit(ServerLevel level, LivingEntity attacker, ItemStack weapon, LivingEntity victim,
                                      DamageSource source, long now) {
        int l;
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
            if ((l = lvl(weapon, ArcanumEnchantments.PILE_DRIVER)) > 0 && attacker instanceof Player p) {
                p.getCooldowns().addCooldown(weapon, 60 + 40 * l);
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

        if ((l = lvl(weapon, ArcanumEnchantments.DRAWCUT)) > 0 && attacker instanceof Player player) {
            drawcut(player, victim, l, now);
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
        int ticks = (int) (30.0F * lvl + Mth.clamp(fall, 0.0F, 20.0F) * 6.0F * lvl);
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 1 + lvl, false, true));
        victim.setSprinting(false);
        AttributeInstance jump = victim.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.addOrUpdateTransientModifier(new AttributeModifier(STAGGER_JUMP_ID, -1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            STAGGERED.put(victim.getUUID(), new Timed(level.dimension(), now + ticks));
        }
        if (victim instanceof Mob mob) {
            mob.getNavigation().stop();
        }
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

    private static void drawcut(Player player, LivingEntity victim, int lvl, long now) {
        Object[] drawn = DRAWN.get(victim.getUUID());
        if (drawn != null && player.getUUID().equals(drawn[0]) && (Long) drawn[1] >= now) {
            DRAWN.remove(victim.getUUID());
            ATTACK_REFUNDS.put(player.getUUID(), Math.min(0.95F, 0.1F + 0.3F * lvl));
            return;
        }
        if (isCritLike(player)) {
            DRAWN.put(victim.getUUID(), new Object[] {player.getUUID(), now + 60L});
        }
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

    private static void repeat(Player player) {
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
        if (!player.getAbilities().instabuild) {
            ammo.shrink(1);
        }
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(List.of(loaded)));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_END.value(),
                SoundSource.PLAYERS, 1.0F, 1.3F);
    }

    public static void onArrowLaunch(ServerLevel level, AbstractArrow arrow) {
        if (arrow.entityTags().contains(TAG_PELLET) || arrow.entityTags().contains(TAG_RAIN)) {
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
                arrow.setBaseDamage(baseDamage(arrow) * (1.0D + 0.25D * overdraw * Math.min(1.0F, extra / 30.0F)));
            }
        }
        int shrapnel = lvl(weapon, ArcanumEnchantments.SHRAPNEL);
        if (shrapnel > 0 && arrow instanceof Arrow && weapon.is(Items.CROSSBOW)) {
            shrapnel(level, arrow, owner, weapon, shrapnel);
        }
    }

    private static void shrapnel(ServerLevel level, AbstractArrow arrow, LivingEntity owner, ItemStack weapon, int lvl) {
        Vec3 motion = arrow.getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-6D) {
            return;
        }
        Vec3 dir = motion.normalize();
        Vec3 side = dir.cross(new Vec3(0.0D, 1.0D, 0.0D));
        side = side.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
        Vec3 up = side.cross(dir).normalize();
        int pellets = 5 + 2 * lvl;
        double damage = baseDamage(arrow) * 0.45D;
        long expire = level.getGameTime() + 10L;
        for (int i = 0; i < pellets; i++) {
            double spread = 0.16D;
            Vec3 d = dir.add(side.scale((arrow.getRandom().nextDouble() - 0.5D) * 2.0D * spread))
                    .add(up.scale((arrow.getRandom().nextDouble() - 0.5D) * 2.0D * spread)).normalize();
            Arrow pellet = new Arrow(level, owner, new ItemStack(Items.ARROW), weapon);
            pellet.pickup = AbstractArrow.Pickup.DISALLOWED;
            pellet.setPos(arrow.getX(), arrow.getY(), arrow.getZ());
            pellet.setDeltaMovement(d.scale(1.6D));
            pellet.setBaseDamage(damage);
            pellet.igniteForTicks(100);
            pellet.addTag(TAG_PELLET);
            level.addFreshEntity(pellet);
            EXPIRING.put(pellet.getUUID(), new Expiring(level.dimension(), expire));
        }
        level.sendParticles(ParticleTypes.FLAME, arrow.getX(), arrow.getY(), arrow.getZ(), 12, 0.2D, 0.2D, 0.2D, 0.08D);
        level.playSound(null, arrow.getX(), arrow.getY(), arrow.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
        arrow.setDeltaMovement(Vec3.ZERO);
        arrow.discard();
    }

    public static void onArrowHitBlock(ServerLevel level, AbstractArrow arrow, BlockPos pos) {
        if (arrow.entityTags().contains(TAG_PELLET) || arrow.entityTags().contains(TAG_RAIN)) {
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
        int count = 2 + 2 * rain;
        long expire = level.getGameTime() + 100L;
        for (int i = 0; i < count; i++) {
            Arrow falling = new Arrow(level, owner, new ItemStack(Items.ARROW), weapon);
            falling.pickup = AbstractArrow.Pickup.DISALLOWED;
            double ox = (arrow.getRandom().nextDouble() - 0.5D) * 3.0D;
            double oz = (arrow.getRandom().nextDouble() - 0.5D) * 3.0D;
            falling.setPos(pos.getX() + 0.5D + ox, pos.getY() + 11.0D + arrow.getRandom().nextDouble() * 3.0D, pos.getZ() + 0.5D + oz);
            falling.setDeltaMovement(0.0D, -2.4D, 0.0D);
            falling.setBaseDamage(baseDamage(arrow) * 0.6D);
            falling.addTag(TAG_RAIN);
            level.addFreshEntity(falling);
            EXPIRING.put(falling.getUUID(), new Expiring(level.dimension(), expire));
        }
        level.playSound(null, pos, SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.6F, 1.6F);
    }

    public static void onRapierParry(ServerPlayer victim, LivingEntity attacker, ItemStack rapier) {
        int l = lvl(rapier, ArcanumEnchantments.DISARM);
        if (l <= 0) {
            return;
        }
        ServerLevel level = (ServerLevel) victim.level();
        if (attacker instanceof Player other) {
            ItemStack held = other.getMainHandItem();
            if (!held.isEmpty()) {
                other.getCooldowns().addCooldown(held, 40 + 20 * l);
            }
        } else if (attacker instanceof Mob mob) {
            DISARMED.put(mob.getUUID(), level.getGameTime() + 40L + 30L * l);
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, attacker.getX(), attacker.getY(0.7D), attacker.getZ(), 10, 0.3D, 0.3D, 0.3D, 0.2D);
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
    }

    public static double stoccataReach(ItemStack rapier) {
        return 0.5D * lvl(rapier, ArcanumEnchantments.STOCCATA);
    }

    public static void onSwing(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        int l = lvl(held, ArcanumEnchantments.VAULT);
        if (l <= 0 || player.getXRot() < 55.0F || !player.onGround() || player.isPassenger()) {
            return;
        }
        long now = player.level().getGameTime();
        Long cd = VAULT_CD.get(player.getUUID());
        if (cd != null && cd >= now) {
            return;
        }
        VAULT_CD.put(player.getUUID(), now + 50L - 10L * l);
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-6D ? Vec3.ZERO : flat.normalize().scale(0.35D + 0.1D * l);
        player.setDeltaMovement(flat.x, 0.75D + 0.15D * l, flat.z);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        VAULT_SAFE_UNTIL.put(player.getUUID(), now + 90L);
        ServerLevel level = (ServerLevel) player.level();
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 10, 0.3D, 0.05D, 0.3D, 0.05D);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    private static void sidestep(ServerPlayer player, int direction) {
        int l = armor(player, ArcanumEnchantments.SIDESTEP);
        if (l <= 0 || !player.isAlive() || player.isPassenger() || player.isFallFlying() || player.isSpectator()) {
            return;
        }
        long now = player.level().getGameTime();
        Long cd = SIDESTEP_CD.get(player.getUUID());
        if (cd != null && cd >= now) {
            return;
        }
        SIDESTEP_CD.put(player.getUUID(), now + 30L);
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

        if (lvl(player.getItemBySlot(EquipmentSlot.HEAD), ArcanumEnchantments.CLEAR_HEAD) > 0) {
            if (player.hasEffect(MobEffects.NAUSEA)) player.removeEffect(MobEffects.NAUSEA);
            if (player.hasEffect(MobEffects.BLINDNESS)) player.removeEffect(MobEffects.BLINDNESS);
        }

        bash(level, player, now);
        rebuke(level, player);
        overdraw(player);
        quickdraw(player, now);

        Float refund = ATTACK_REFUNDS.remove(id);
        if (refund != null) {
            PlayerAttackStrengthAccessor acc = (PlayerAttackStrengthAccessor) (Object) player;
            int wanted = (int) (player.getCurrentItemAttackStrengthDelay() * refund);
            acc.arsenal$setAttackStrengthTicker(Math.max(acc.arsenal$getAttackStrengthTicker(), wanted));
        }

        if (now % 10L == 0L) {
            provoke(level, player);
        }

        ArsenalTools.tickPlayer(level, player, now);
    }

    private static void ablative(ServerPlayer player, long now) {
        int l = armor(player, ArcanumEnchantments.ABLATIVE);
        UUID id = player.getUUID();
        if (l <= 0) {
            if (ABLATIVE_ACTIVE.remove(id) && !player.hasEffect(MobEffects.ABSORPTION)) {
                player.setAbsorptionAmount(0.0F);
            }
            return;
        }
        ABLATIVE_ACTIVE.add(id);
        long last = LAST_COMBAT.getOrDefault(id, -1000L);
        float cap = 2.0F * l;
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
        if (cd != null && cd >= now) {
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
            BASH_CD.put(player.getUUID(), now + 40L);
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
            break;
        }
    }

    private static void rebuke(ServerLevel level, ServerPlayer player) {
        Integer armed = REBUKE_ARMED.get(player.getUUID());
        if (armed == null || player.getItemBlockingWith() != null) {
            return;
        }
        REBUKE_ARMED.remove(player.getUUID());
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        if (flat.lengthSqr() < 1.0E-6D) {
            return;
        }
        flat = flat.normalize();
        double reach = 3.0D + armed;
        AABB box = player.getBoundingBox().inflate(1.0D).move(flat.x * reach * 0.5D, 0.0D, flat.z * reach * 0.5D)
                .inflate(reach * 0.5D, 0.5D, reach * 0.5D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                t -> t != player && t.isAlive() && !isAlly(t) && !(t instanceof ArmorStand))) {
            Vec3 to = new Vec3(e.getX() - player.getX(), 0.0D, e.getZ() - player.getZ());
            if (to.lengthSqr() < 1.0E-6D || flat.dot(to.normalize()) < 0.3D) continue;
            away(e, player, 0.7D + 0.3D * armed, 0.2D);
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40 * armed, 1, false, true));
        }
        level.sendParticles(ParticleTypes.POOF, player.getX() + flat.x, player.getY(0.6D), player.getZ() + flat.z, 14, 0.4D, 0.3D, 0.4D, 0.1D);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    private static void overdraw(ServerPlayer player) {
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
