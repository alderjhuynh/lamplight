package com.aura.lamplight.harbinger.sandworm;

import com.aura.lamplight.harbinger.boss.BossScaling;
import com.aura.lamplight.harbinger.boss.HarbingerBossEntity;
import com.aura.lamplight.harbinger.boss.HarbingerBosses;
import com.aura.lamplight.harbinger.registry.HarbingerParticles;
import com.aura.lamplight.apostasy.fx.ScreenShakes;
import java.util.ArrayDeque;
import java.util.Iterator;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class SandwormEntity extends HarbingerBossEntity {
	public static final float WIDTH = 3.5F;
	public static final float HEIGHT = 8.5F;
	public static final float HEAD_RISE = 6.5F;
	public static final float BURROW_DEPTH = 5.0F;
	public static final int EMERGE_TICKS = 90;

	public static final int SEGMENT_COUNT = 16;
	public static final double SEGMENT_SPACING = 1.5;
	private static final double TRAIL_STEP = 0.4;
	private static final double TRAIL_LENGTH = SEGMENT_COUNT * SEGMENT_SPACING + 2.0;

	public static final double BASE_HEALTH = 200.0;
	public static final double BASE_ATTACK_DAMAGE = 14.0;

	public static final BossScaling SCALING = new BossScaling(0.25, 0.35, 0.20, 0.05, 6, 5);

	private static final int DEATH_SINK_TICKS = 20;

	private static final EntityDataAccessor<Integer> DATA_EMERGE_TICKS =
			SynchedEntityData.defineId(SandwormEntity.class, EntityDataSerializers.INT);

	private final ArrayDeque<Vec3> trail = new ArrayDeque<>();

	private int clientEmerge = EMERGE_TICKS;
	private int clientEmergeO = EMERGE_TICKS;

	public SandwormEntity(EntityType<? extends SandwormEntity> type, Level level) {
		super(type, level, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
		this.setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MAX_HEALTH, BASE_HEALTH)
				.add(Attributes.ATTACK_DAMAGE, BASE_ATTACK_DAMAGE)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(Attributes.FOLLOW_RANGE, 64.0)
				.add(Attributes.MOVEMENT_SPEED, 0.25);
	}

	@Override
	protected BossScaling scaling() {
		return SCALING;
	}

	@Override
	public Identifier bossId() {
		return HarbingerBosses.SANDWORM.id();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_EMERGE_TICKS, EMERGE_TICKS);
	}

	@Override
	protected void registerGoals() {
		// TODO: everything.
	}

	public SandwormPhase getPhase() {
		return this.isEmerging() ? SandwormPhase.EMERGING : SandwormPhase.ACTIVE;
	}

	public int getAttackCooldownTicks() {
		int cooldown = 80 - 10 * (this.getOmenLevel() - 1) - 4 * (this.getPlayerCount() - 1);
		return Math.max(25, cooldown);
	}

	public int getMaxSimultaneousTargets() {
		return Mth.clamp(1 + (this.getPlayerCount() - 1) / 2, 1, 3);
	}

	public double getBurrowSpeed() {
		return this.getAttributeValue(Attributes.MOVEMENT_SPEED) * (1.0 + 0.1 * (this.getOmenLevel() - 1));
	}
	public boolean performBite(ServerLevel level, LivingEntity target) {
		return target.hurtServer(level, this.damageSources().mobAttack(this), this.getAttackDamage());
	}

	public boolean isEmerging() {
		return this.emergeTicks() < EMERGE_TICKS;
	}

	private int emergeTicks() {
		return this.level().isClientSide() ? this.clientEmerge : this.entityData.get(DATA_EMERGE_TICKS);
	}

	@Override
	protected boolean isSpawnInvulnerable() {
		return this.isEmerging();
	}

	@Override
	protected void onBossSpawned(ServerLevel level, EntitySpawnReason reason) {
		this.entityData.set(DATA_EMERGE_TICKS, 0);
		this.noPhysics = true;
	}

	@Override
	protected float bossBarProgress() {
		return this.isEmerging() ? (float) this.emergeTicks() / EMERGE_TICKS : super.bossBarProgress();
	}

	private void tickEmergence(ServerLevel level) {
		int ticks = this.entityData.get(DATA_EMERGE_TICKS);
		if (ticks >= EMERGE_TICKS) {
			return;
		}
		this.noPhysics = true;
		this.setDeltaMovement(Vec3.ZERO);

		if (ticks == 0) {
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 5.0F, 0.6F);
			burst(level, 140, 0.45);
			ScreenShakes.near(level, this.position(), 48.0, 0.5F, EMERGE_TICKS);
		}
		if (ticks % 12 == 0) {
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 3.0F, 0.5F);
		}
		level.sendParticles(HarbingerParticles.SAND_BURST, this.getX(), this.getY() + 0.1, this.getZ(), 5, 1.3, 0.1, 1.3, 0.08);
		if (ticks % 2 == 0) {
			sendGroundParticles(level, 6, 1.5);
		}

		ticks++;
		this.entityData.set(DATA_EMERGE_TICKS, ticks);
		if (ticks >= EMERGE_TICKS) {
			this.noPhysics = false;
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 5.0F, 0.6F);
			burst(level, 100, 0.55);
			ScreenShakes.near(level, this.position(), 48.0, 0.8F, 25);
		}
	}

	private void burst(ServerLevel level, int count, double speed) {
		level.sendParticles(HarbingerParticles.SAND_BURST, this.getX(), this.getY() + 0.2, this.getZ(), count, 1.6, 0.2, 1.6, speed);
		sendGroundParticles(level, count / 2, 1.8);
	}

	private void sendGroundParticles(ServerLevel level, int count, double spread) {
		BlockState ground = level.getBlockState(this.blockPosition().below());
		if (!ground.isAir()) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), this.getX(), this.getY() + 0.1, this.getZ(), count, spread, 0.15, spread, 0.25);
		}
	}

	public float getHeadLift(float partialTick) {
		float ticks = this.level().isClientSide()
				? Mth.lerp(partialTick, this.clientEmergeO, this.clientEmerge)
				: this.entityData.get(DATA_EMERGE_TICKS);
		float lift = Mth.lerp(emergeEase(ticks / EMERGE_TICKS), -BURROW_DEPTH, HEAD_RISE);
		if (this.deathTime > 0) {
			float sink = Mth.clamp((this.deathTime + partialTick) / DEATH_SINK_TICKS, 0.0F, 1.0F);
			lift = Mth.lerp(sink, lift, -BURROW_DEPTH);
		}
		return lift;
	}

	public float getEmergeProgress(float partialTick) {
		float ticks = this.level().isClientSide()
				? Mth.lerp(partialTick, this.clientEmergeO, this.clientEmerge)
				: this.entityData.get(DATA_EMERGE_TICKS);
		return Mth.clamp(ticks / EMERGE_TICKS, 0.0F, 1.0F);
	}

	private static float emergeEase(float progress) {
		float p = Mth.clamp(progress, 0.0F, 1.0F);
		float inverse = 1.0F - p;
		return 1.0F - inverse * inverse * inverse;
	}

	public Vec3 getHeadPosition(float partialTick) {
		double x = Mth.lerp(partialTick, this.xOld, this.getX());
		double y = Mth.lerp(partialTick, this.yOld, this.getY());
		double z = Mth.lerp(partialTick, this.zOld, this.getZ());
		return new Vec3(x, y + this.getHeadLift(partialTick), z);
	}

	private void recordTrail() {
		Vec3 head = this.getHeadPosition(1.0F);
		Vec3 newest = this.trail.peekFirst();
		if (newest == null) {
			this.trail.addFirst(head);
			for (double depth = TRAIL_STEP; depth <= TRAIL_LENGTH; depth += TRAIL_STEP) {
				this.trail.addLast(head.add(0.0, -depth, 0.0));
			}
			return;
		}
		if (newest.distanceToSqr(head) >= TRAIL_STEP * TRAIL_STEP) {
			this.trail.addFirst(head);
			double length = 0.0;
			Vec3 previous = head;
			Iterator<Vec3> iterator = this.trail.iterator();
			iterator.next();
			while (iterator.hasNext()) {
				Vec3 point = iterator.next();
				if (length > TRAIL_LENGTH + 1.0) {
					iterator.remove();
				} else {
					length += previous.distanceTo(point);
					previous = point;
				}
			}
		}
	}

	public void sampleSegments(Vec3 head, Vec3[] out) {
		Vec3 previous = head;
		double travelled = 0.0;
		double nextAt = SEGMENT_SPACING;
		int index = 0;
		for (Vec3 point : this.trail) {
			if (index >= out.length) {
				break;
			}
			double distance = previous.distanceTo(point);
			while (index < out.length && distance > 1.0E-6 && travelled + distance >= nextAt) {
				out[index++] = previous.lerp(point, (nextAt - travelled) / distance);
				nextAt += SEGMENT_SPACING;
			}
			travelled += distance;
			previous = point;
		}
		while (index < out.length) {
			out[index++] = previous.add(0.0, -(nextAt - travelled), 0.0);
			nextAt += SEGMENT_SPACING;
		}
	}

	@Override
	public void tick() {
		if (this.level().isClientSide()) {
			this.clientEmergeO = this.clientEmerge;
			int target = this.entityData.get(DATA_EMERGE_TICKS);
			if (target < this.clientEmerge || target - this.clientEmerge > 4) {
				this.clientEmerge = target;
				this.clientEmergeO = target;
			} else if (this.clientEmerge < target) {
				this.clientEmerge++;
			}
		} else if (this.isEmerging()) {
			this.noPhysics = true;
		}
		super.tick();
		this.recordTrail();
		if (this.level() instanceof ServerLevel serverLevel) {
			this.tickEmergence(serverLevel);
		}
	}

	@Override
	public boolean canBeCollidedWith(@Nullable Entity other) {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null; // TODO(sound)
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.WARDEN_HURT; // TODO(sound)
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.WARDEN_DEATH; // TODO(sound)
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("EmergeTicks", this.entityData.get(DATA_EMERGE_TICKS));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(DATA_EMERGE_TICKS, Mth.clamp(input.getIntOr("EmergeTicks", EMERGE_TICKS), 0, EMERGE_TICKS));
	}
}
