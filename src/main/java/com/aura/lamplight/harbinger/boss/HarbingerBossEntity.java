package com.aura.lamplight.harbinger.boss;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public abstract class HarbingerBossEntity extends Monster implements HarbingerBoss {
	private static final String TAG_OMEN_LEVEL = "OmenLevel";
	private static final String TAG_PLAYER_COUNT = "PlayerCount";

	private final ServerBossEvent bossEvent;

	private int omenLevel;
	private int playerCount = 1;

	protected HarbingerBossEntity(
			EntityType<? extends HarbingerBossEntity> type,
			Level level,
			BossEvent.BossBarColor barColor,
			BossEvent.BossBarOverlay barOverlay) {
		super(type, level);
		this.bossEvent = new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(), barColor, barOverlay);
	}

	protected abstract BossScaling scaling();

	public void setSpawnScaling(int omenLevel, int playerCount) {
		this.omenLevel = Math.max(1, omenLevel);
		this.playerCount = Math.max(1, playerCount);
	}

	public int getOmenLevel() {
		return Math.max(1, this.omenLevel);
	}

	public int getPlayerCount() {
		return this.playerCount;
	}

	public float getAttackDamage() {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(
			ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData groupData) {
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
		if (this.omenLevel <= 0) {
			this.setSpawnScaling(1, BossScaling.countNearbyPlayers(level.getLevel(), this.position()));
		}
		this.scaling().apply(this, this.omenLevel, this.playerCount);
		this.setHealth(this.getMaxHealth());
		this.setPersistenceRequired();
		this.onBossSpawned(level.getLevel(), spawnReason);
		return result;
	}

	protected void onBossSpawned(ServerLevel level, EntitySpawnReason reason) {
	}

	protected float bossBarProgress() {
		return this.getHealth() / this.getMaxHealth();
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			this.bossEvent.setProgress(Mth.clamp(this.bossBarProgress(), 0.0F, 1.0F));
		}
	}

	@Override
	public void setCustomName(@Nullable Component name) {
		super.setCustomName(name);
		this.bossEvent.setName(this.getDisplayName());
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		this.bossEvent.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bossEvent.removePlayer(player);
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		this.bossEvent.setProgress(0.0F);
	}

	protected boolean isSpawnInvulnerable() {
		return false;
	}

	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		if (this.isSpawnInvulnerable() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return true;
		}
		return super.isInvulnerableTo(level, source);
	}

	@Override
	public boolean ignoreExplosion(Explosion explosion) {
		return this.isSpawnInvulnerable();
	}

	@Override
	public boolean removeWhenFarAway(double distanceSqr) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt(TAG_OMEN_LEVEL, this.omenLevel);
		output.putInt(TAG_PLAYER_COUNT, this.playerCount);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.omenLevel = input.getIntOr(TAG_OMEN_LEVEL, 0);
		this.playerCount = Math.max(1, input.getIntOr(TAG_PLAYER_COUNT, 1));
		if (this.hasCustomName()) {
			this.bossEvent.setName(this.getDisplayName());
		}
	}
}
