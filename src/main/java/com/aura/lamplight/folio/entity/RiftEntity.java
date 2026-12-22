package com.aura.lamplight.folio.entity;

import com.aura.lamplight.folio.spell.SpellAim;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.spell.RiftSpell;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class RiftEntity extends Entity {

    public static final int MAX_CHARGE_TICKS = 40;
    public static final int COLLAPSE_TICKS = 8;

    public static final int CHARGING = 0;
    public static final int OPEN = 1;
    public static final int COLLAPSING = 2;

    private static final float MIN_SIZE = 0.04F;
    private static final float MAX_SIZE = 0.32F;

    private static final double ANCHOR_DISTANCE = 2.8D;
    private static final double ANCHOR_DROP = 0.35D;
    private static final double FOLLOW_RATE = 0.35D;
    private static final double MAX_FOLLOW_STEP = 1.25D;

    private static final double PULL_ACCEL = 0.055D;
    private static final double MAX_PULL_SPEED = 0.22D;
    private static final double CORE_RADIUS = 0.75D;

    private static final EntityDataAccessor<Float> DATA_CHARGE =
        SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_PHASE =
        SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CASTER =
        SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_PULL_RADIUS =
        SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);

    private @Nullable LivingEntity caster;
    private int spellLevel = 1;
    private int chargeTicks;
    private boolean starved;
    private int openTicks;

    private float shownSize = MIN_SIZE;
    private float previousShownSize = MIN_SIZE;
    private int phaseStart;
    private @Nullable Vec3 shownCenter;
    private @Nullable Vec3 previousShownCenter;

    public RiftEntity(final EntityType<? extends RiftEntity> type, final Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public RiftEntity(final Level level, final LivingEntity caster, final int spellLevel) {
        this(ModEntityTypes.RIFT, level);
        this.caster = caster;
        this.spellLevel = spellLevel;
        this.entityData.set(DATA_CASTER, caster.getId());
        this.moveCenterTo(anchor(caster, 1.0F));
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder data) {
        data.define(DATA_CHARGE, 0.0F);
        data.define(DATA_PHASE, CHARGING);
        data.define(DATA_CASTER, -1);
        data.define(DATA_PULL_RADIUS, 0.0F);
    }

    @Override
    public void onSyncedDataUpdated(final EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_PHASE.equals(accessor)) {
            this.phaseStart = this.tickCount;
        }
    }

    public float charge() {
        return this.entityData.get(DATA_CHARGE);
    }

    public int phase() {
        return this.entityData.get(DATA_PHASE);
    }

    public @Nullable Entity casterEntity() {
        return this.level().getEntity(this.entityData.get(DATA_CASTER));
    }

    public float shownSize(final float partialTick) {
        return Mth.lerp(partialTick, this.previousShownSize, this.shownSize);
    }

    public Vec3 shownCenter(final float partialTick) {
        return this.shownCenter == null ? this.center() : this.previousShownCenter.lerp(this.shownCenter, partialTick);
    }

    public float phaseAge(final float partialTick) {
        return this.tickCount - this.phaseStart + partialTick;
    }

    public boolean isFullyCharged() {
        return this.chargeTicks >= MAX_CHARGE_TICKS;
    }

    public boolean isStarved() {
        return this.starved;
    }

    public void setStarved(final boolean starved) {
        this.starved = starved;
    }

    public void addChargeTick() {
        if (this.chargeTicks < MAX_CHARGE_TICKS) {
            this.chargeTicks++;
            this.entityData.set(DATA_CHARGE, this.chargeTicks / (float) MAX_CHARGE_TICKS);
        }
    }

    public Vec3 center() {
        return this.position().add(0.0D, this.getBbHeight() / 2.0D, 0.0D);
    }

    private void moveCenterTo(final Vec3 center) {
        this.setPos(center.x, center.y - this.getBbHeight() / 2.0D, center.z);
    }

    private static Vec3 follow(final Vec3 current, final Vec3 target) {
        Vec3 step = target.subtract(current).scale(FOLLOW_RATE);
        if (step.lengthSqr() > MAX_FOLLOW_STEP * MAX_FOLLOW_STEP) {
            step = step.normalize().scale(MAX_FOLLOW_STEP);
        }
        return current.add(step);
    }

    private void tickShownCenter() {
        if (this.shownCenter == null) {
            this.shownCenter = this.center();
        }
        this.previousShownCenter = this.shownCenter;
        Entity owner = this.casterEntity();
        if (this.phase() == CHARGING && owner != null
            && (!(owner instanceof Player player) || player.isLocalPlayer())) {
            this.shownCenter = follow(this.shownCenter, anchor(owner, 1.0F));
        } else {
            this.shownCenter = this.shownCenter.lerp(this.center(), 0.5D);
        }
    }

    public static Vec3 anchor(final Entity owner, final float partialTick) {
        Vec3 eye = owner.getEyePosition(partialTick);
        Vec3 wanted = eye.add(SpellAim.direction(owner, partialTick).scale(ANCHOR_DISTANCE)).add(0.0D, -ANCHOR_DROP, 0.0D);
        BlockHitResult hit = owner.level().clip(
            new ClipContext(eye, wanted, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        if (hit.getType() == HitResult.Type.MISS) {
            return wanted;
        }
        Vec3 delta = hit.getLocation().subtract(eye);
        double length = delta.length();
        return length < 1.0E-4D ? eye : eye.add(delta.scale(Math.max(0.3D, length - 0.4D) / length));
    }

    public void open() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        double radius = Spell.tierD(this.spellLevel, 5.0D, 6.0D, 7.0D, 8.0D, 9.0D) * this.power();
        this.entityData.set(DATA_PULL_RADIUS, (float) radius);
        this.entityData.set(DATA_PHASE, OPEN);
        this.sound(level, SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.5F);
        this.sound(level, SoundEvents.END_PORTAL_FRAME_FILL, 1.4F, 0.5F);
    }

    private float power() {
        return 0.5F + 0.5F * this.charge();
    }

    private int lifetime() {
        return Spell.tier(this.spellLevel, 60, 70, 80, 100, 120);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.previousShownSize = this.shownSize;
            float target = Mth.lerp(this.charge(), MIN_SIZE, MAX_SIZE);
            this.shownSize += (target - this.shownSize) * 0.4F;
            this.tickShownCenter();
        }

        if (this.phase() == CHARGING) {
            if (this.level() instanceof ServerLevel) {
                if (this.caster == null || !this.caster.isAlive() || this.caster.level() != this.level()
                    || !RiftSpell.isChargingRiftOf(this.caster, this)) {
                    this.discard();
                    return;
                }
                this.moveCenterTo(follow(this.center(), anchor(this.caster, 1.0F)));
            }
            return;
        }

        this.pull();

        if (this.level() instanceof ServerLevel level) {
            this.openTicks++;
            if (this.openTicks % 20 == 1) {
                this.sound(level, SoundEvents.PORTAL_AMBIENT, 0.5F, 1.6F);
            }
            if (this.phase() == OPEN && this.openTicks >= this.lifetime()) {
                this.entityData.set(DATA_PHASE, COLLAPSING);
                this.sound(level, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.6F, 0.6F);
            } else if (this.openTicks >= this.lifetime() + COLLAPSE_TICKS) {
                this.explode(level);
            }
        }
    }

    private void pull() {
        double radius = this.entityData.get(DATA_PULL_RADIUS);
        Vec3 center = this.center();
        Entity owner = this.casterEntity();
        for (Entity entity : this.level().getEntities(this, new AABB(center, center).inflate(radius), e -> canPull(e, owner))) {
            if (!entity.isLocalInstanceAuthoritative()) {
                continue;
            }
            Vec3 offset = center.subtract(entity.getBoundingBox().getCenter());
            double distance = offset.length();
            if (distance > radius || distance < 1.0E-3D) {
                continue;
            }
            Vec3 toward = offset.scale(1.0D / distance);
            Vec3 velocity = entity.getDeltaMovement();
            if (distance < CORE_RADIUS) {
                velocity = velocity.scale(0.7D);
            }
            double accel = PULL_ACCEL * (0.35D + 0.65D * (1.0D - distance / radius)) * Math.min(1.0D, distance / CORE_RADIUS);
            double room = Math.max(0.0D, MAX_PULL_SPEED - velocity.dot(toward));
            entity.setDeltaMovement(velocity.add(toward.scale(Math.min(accel, room))));
            if (!this.level().isClientSide()) {
                entity.needsSync = true;
            }
        }
    }

    private static boolean canPull(final Entity entity, final @Nullable Entity owner) {
        if (entity instanceof RiftEntity || entity instanceof Marker || entity instanceof Display
            || entity instanceof Interaction || entity instanceof BlockAttachedEntity
            || (entity instanceof ArmorStand stand && stand.isMarker())
            || (entity instanceof Player player && player.getAbilities().flying)
            || entity.isSpectator() || entity.isPassenger()) {
            return false;
        }
        return owner == null || (entity != owner && !entity.hasIndirectPassenger(owner));
    }

    private void explode(final ServerLevel level) {
        Vec3 center = this.center();
        float radius = (float) (Spell.tierD(this.spellLevel, 3.5D, 4.0D, 4.5D, 5.0D, 6.0D) * this.power());
        float damage = (float) Spell.tierD(this.spellLevel, 8.0D, 10.0D, 12.0D, 14.0D, 18.0D) * this.power();
        int stacks = Spell.tier(this.spellLevel, 2, 3, 3, 4, 5);

        for (LivingEntity target : SpellCombat.near(level, center, radius,
            e -> !e.getUUID().equals(this.caster.getUUID()) && SpellCombat.canHarm(this.caster, e) && SpellCombat.hasLineOfSight(level, center, e))) {
            double distance = target.getBoundingBox().getCenter().distanceTo(center);
            float falloff = 1.0F - 0.5F * (float) Mth.clamp(distance / radius, 0.0D, 1.0D);
            SpellCombat.damage(level, this.caster, target, SpellSchool.ARCANE, damage * falloff, stacks);
            SpellCombat.shove(target, center, 0.9D * falloff, 0.35D * falloff);
        }

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, false,
            center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, true, false,
            center.x, center.y, center.z, 80, 0.0D, 0.0D, 0.0D, 0.2D);
        this.sound(level, SoundEvents.GENERIC_EXPLODE.value(), 2.5F, 0.7F);
        this.sound(level, SoundEvents.AMETHYST_BLOCK_BREAK, 2.0F, 0.5F);
        this.discard();
    }

    public void fizzle() {
        if (this.level() instanceof ServerLevel level) {
            Vec3 center = this.center();
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 20, 0.2D, 0.2D, 0.2D, 0.05D);
            this.sound(level, SoundEvents.FIRE_EXTINGUISH, 0.6F, 0.6F);
        }
        this.discard();
    }

    private void sound(final ServerLevel level, final net.minecraft.sounds.SoundEvent sound, final float volume, final float pitch) {
        level.playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(final double distance) {
        return distance < 128.0D * 128.0D;
    }

    @Override
    public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
        return false;
    }

    @Override
    public boolean canUsePortal(final boolean ignorePassenger) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(final ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(final ValueOutput output) {
    }
}
