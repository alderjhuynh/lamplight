package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.aura.lamplight.folio.effect.FolioDamageTypes;
import com.aura.lamplight.folio.server.BloodBonds;
import com.aura.lamplight.folio.server.SpellKit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class MarionetteSpell extends Spell {
    private static final String DOLL_TAG = "lamplight.voodoo_doll";
    private static final float DOLL_SCALE = 0.6F;
    private static final int LIFETIME_TICKS = 20 * 20;
    private static final int THREAD_REFRESH_TICKS = 4;

    private static final class Puppet {
        final ServerLevel level;
        final Player caster;
        final LivingEntity target;
        final Mannequin doll;
        final float share;
        final double range;
        boolean destroyed;

        Puppet(final ServerLevel level, final Player caster, final LivingEntity target, final Mannequin doll,
               final float share, final double range) {
            this.level = level;
            this.caster = caster;
            this.target = target;
            this.doll = doll;
            this.share = share;
            this.range = range;
        }

        boolean inRange() {
            return target.distanceTo(doll) <= range && caster.distanceTo(doll) <= range;
        }
    }

    private static final Map<UUID, Puppet> BY_CASTER = new HashMap<>();
    private static final Map<UUID, Puppet> BY_DOLL = new HashMap<>();

    MarionetteSpell() {
        super(Folio.id("marionette"), Component.translatable("spell.lamplight.marionette"),
            SpellSchool.BLOOD, 32, 0, 20 * 45, true);
    }

    @Override public int maxLevel() { return 5; }
    @Override public int defaultLevel() { return 3; }
    @Override public CastPose pose() { return CastPose.SIGIL; }
    @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(range(level)); }
    static float share(final int level) { return (float) tierD(level, 0.20, 0.25, 0.30, 0.35, 0.40); }
    static float dollHealth(final int level) { return (float) tierD(level, 20.0, 24.0, 30.0, 36.0, 40.0); }
    static double range(final int level) { return tierD(level, 16.0, 20.0, 24.0, 28.0, 32.0); }

    public static boolean isDoll(final Entity entity) {
        return entity instanceof Mannequin && entity.entityTags().contains(DOLL_TAG);
    }

    @Override
    public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
        int spellLevel = levelOf(sourceItem);
        LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
        if (target == null || isDoll(target)) {
            SpellKit.fail(caster, "marionette.no_target");
            return;
        }
        Mannequin doll = createDoll(level, caster, target, dollHealth(spellLevel));
        if (doll == null) {
            SpellKit.fail(caster, "marionette.no_room");
            return;
        }
        Puppet old = BY_CASTER.get(caster.getUUID());
        if (old != null) {
            unravel(old);
        }
        Puppet puppet = new Puppet(level, caster, target, doll, share(spellLevel), range(spellLevel));
        BY_CASTER.put(caster.getUUID(), puppet);
        BY_DOLL.put(doll.getUUID(), puppet);
        level.addFreshEntity(doll);
        summonEffects(puppet);

        int[] age = {0};
        SpellKit.every(0, () -> tick(puppet, ++age[0]));
    }

    private static @Nullable Mannequin createDoll(final ServerLevel level, final Player caster, final LivingEntity target,
                                                  final float health) {
        Mannequin doll = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (doll == null) {
            return null;
        }
        CompoundTag data = new CompoundTag();
        if (target instanceof Player player) {
            ResolvableProfile.CODEC.encodeStart(NbtOps.INSTANCE, player.getProfile()).result()
                .ifPresent(profile -> data.put("profile", profile));
        }
        data.putBoolean("hide_description", true);
        doll.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));

        doll.addTag(DOLL_TAG);
        doll.setCustomName(Component.translatable("entity.lamplight.voodoo_doll", target.getDisplayName()));
        doll.setCustomNameVisible(true);
        doll.setSilent(true);
        base(doll, Attributes.SCALE, DOLL_SCALE);
        base(doll, Attributes.MAX_HEALTH, health);
        base(doll, Attributes.KNOCKBACK_RESISTANCE, 1.0D);
        doll.setHealth(health);
        doll.setItemSlot(EquipmentSlot.HEAD, likeness(target));

        Vec3 look = Vec3.directionFromRotation(0.0F, caster.getYRot());
        float facing = caster.getYRot() + 180.0F;
        doll.snapTo(caster.getX() + look.x * 1.8D, caster.getY(), caster.getZ() + look.z * 1.8D, facing, 0.0F);
        if (!level.noCollision(doll)) {
            doll.snapTo(caster.getX(), caster.getY(), caster.getZ(), facing, 0.0F);
        }
        doll.setYHeadRot(facing);
        doll.setYBodyRot(facing);
        return level.noCollision(doll) ? doll : null;
    }

    private static void base(final Mannequin doll, final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                             final double value) {
        AttributeInstance instance = doll.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private static ItemStack likeness(final LivingEntity target) {
        if (target instanceof Player) {
            return ItemStack.EMPTY;
        }
        EntityType<?> type = target.getType();
        if (type == EntityTypes.ZOMBIE) {
            return new ItemStack(Items.ZOMBIE_HEAD);
        }
        if (type == EntityTypes.SKELETON) {
            return new ItemStack(Items.SKELETON_SKULL);
        }
        if (type == EntityTypes.WITHER_SKELETON) {
            return new ItemStack(Items.WITHER_SKELETON_SKULL);
        }
        if (type == EntityTypes.CREEPER) {
            return new ItemStack(Items.CREEPER_HEAD);
        }
        if (type == EntityTypes.PIGLIN) {
            return new ItemStack(Items.PIGLIN_HEAD);
        }
        return ItemStack.EMPTY;
    }

    private static boolean tick(final Puppet puppet, final int age) {
        if (BY_CASTER.get(puppet.caster.getUUID()) != puppet) {
            return false;
        }
        ServerLevel level = puppet.level;
        Mannequin doll = puppet.doll;
        if (puppet.destroyed || !doll.isAlive()) {
            destroy(puppet);
            return false;
        }
        if (age >= LIFETIME_TICKS || doll.isRemoved() || !present(level, puppet.caster) || !present(level, puppet.target)) {
            unravel(puppet);
            return false;
        }
        boolean linked = puppet.inRange();
        if (linked && age % THREAD_REFRESH_TICKS == 0) {
            BloodBondFx.thread(level, doll, puppet.target, BloodBondFx.FAINT);
        }
        if (age % 10 == 0) {
            level.sendParticles(linked ? ParticleTypes.WITCH : ParticleTypes.SMOKE,
                doll.getX(), doll.getY(1.0D), doll.getZ(), linked ? 3 : 5, 0.2D, 0.1D, 0.2D, 0.0D);
        }
        if (age % 40 == 0 && linked) {
            SpellKit.sound(level, doll, SoundEvents.WARDEN_HEARTBEAT, 0.5F, 1.6F);
        }
        return true;
    }

    private static boolean present(final ServerLevel level, final LivingEntity entity) {
        return entity.isAlive() && !entity.isRemoved() && entity.level() == level;
    }

    private static void onHealthLost(final ServerLevel level, final LivingEntity hurt, final DamageSource source, final float lost) {
        Puppet puppet = BY_DOLL.get(hurt.getUUID());
        if (puppet == null || puppet.doll != hurt) {
            return;
        }
        stuffing(level, puppet.doll, 6);
        SpellKit.sound(level, hurt, SoundEvents.WOOL_HIT, 1.2F, 0.7F);
        if (hurt.getHealth() <= 0.0F) {
            puppet.destroyed = true;
            puppet.doll.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        }
        if (source.getEntity() != puppet.caster || !BloodBonds.canCarry(source) || !present(level, puppet.target)) {
            return;
        }
        if (!puppet.inRange()) {
            if (puppet.caster instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable("message.lamplight.spell.marionette.out_of_range")
                    .withStyle(ChatFormatting.GRAY), true);
            }
            return;
        }
        BloodBonds.transfer(level, puppet.caster, puppet.target, FolioDamageTypes.VOODOO, lost * puppet.share);
        BloodBondFx.thread(level, puppet.doll, puppet.target, BloodBondFx.PULSE);
        BloodBondFx.pins(level, puppet.target, 3);
        BloodBondFx.pins(level, puppet.doll, 1);
        BloodBondFx.splash(level, puppet.target, 6);
        SpellKit.sound(level, puppet.target, SoundEvents.TRIDENT_HIT, 0.8F, 1.8F);
        SpellKit.sound(level, puppet.target, SoundEvents.SOUL_ESCAPE.value(), 0.8F, 1.4F);
    }

    private static void summonEffects(final Puppet puppet) {
        ServerLevel level = puppet.level;
        Mannequin doll = puppet.doll;
        BloodBondFx.circle(level, doll.position(), 1.2D, BloodBondFx.BLOOD_DUST);
        BloodBondFx.circle(level, doll.position(), 0.7D, BloodBondFx.DARK_DUST);
        BloodBondFx.thread(level, doll, puppet.target, BloodBondFx.FAINT);
        BloodBondFx.pins(level, doll, 6);
        BloodBondFx.mark(level, puppet.target);
        stuffing(level, doll, 16);
        SpellKit.sound(level, doll, SoundEvents.EVOKER_CAST_SPELL, 0.8F, 1.3F);
        SpellKit.sound(level, doll, SoundEvents.WOOL_PLACE, 1.4F, 0.6F);
        SpellKit.sound(level, puppet.target, SoundEvents.WARDEN_HEARTBEAT, 1.2F, 0.7F);
        if (puppet.target instanceof ServerPlayer victim) {
            victim.sendSystemMessage(Component.translatable("message.lamplight.spell.marionette.hexed")
                .withStyle(ChatFormatting.DARK_RED), true);
        }
    }

    private static void stuffing(final ServerLevel level, final Mannequin doll, final int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WOOL.brown().defaultBlockState()),
            doll.getX(), doll.getY(0.5D), doll.getZ(), count, 0.15D, 0.25D, 0.15D, 0.05D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WOOL.white().defaultBlockState()),
            doll.getX(), doll.getY(0.5D), doll.getZ(), count / 2, 0.15D, 0.25D, 0.15D, 0.05D);
    }

    private static void destroy(final Puppet puppet) {
        ServerLevel level = puppet.level;
        Mannequin doll = puppet.doll;
        stuffing(level, doll, 40);
        BloodBondFx.splash(level, doll, 12);
        BloodBondFx.snapThread(level, doll, puppet.target);
        SpellKit.sound(level, doll, SoundEvents.WOOL_BREAK, 1.6F, 0.6F);
        SpellKit.sound(level, doll, SoundEvents.LEAD_BREAK, 1.2F, 0.6F);
        remove(puppet, "destroyed");
    }

    private static void unravel(final Puppet puppet) {
        ServerLevel level = puppet.level;
        Mannequin doll = puppet.doll;
        level.sendParticles(ParticleTypes.LARGE_SMOKE, doll.getX(), doll.getY(0.5D), doll.getZ(),
            12, 0.15D, 0.3D, 0.15D, 0.01D);
        BloodBondFx.snapThread(level, doll, puppet.target);
        SpellKit.sound(level, doll, SoundEvents.TRIPWIRE_DETACH, 1.0F, 0.6F);
        remove(puppet, "unraveled");
    }

    private static void remove(final Puppet puppet, final String message) {
        BY_CASTER.remove(puppet.caster.getUUID(), puppet);
        BY_DOLL.remove(puppet.doll.getUUID(), puppet);
        puppet.doll.discard();
        if (puppet.caster instanceof ServerPlayer player && !player.hasDisconnected()) {
            player.sendSystemMessage(Component.translatable("message.lamplight.spell.marionette." + message)
                .withStyle(ChatFormatting.GRAY), true);
        }
    }

    static void registerHooks() {
        DamageEffectHooks.registerHealthLoss(MarionetteSpell::onHealthLost);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (isDoll(entity) && !BY_DOLL.containsKey(entity.getUUID())) {
                SpellKit.later(0, entity::discard);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            BY_CASTER.clear();
            BY_DOLL.clear();
        });
    }
}
