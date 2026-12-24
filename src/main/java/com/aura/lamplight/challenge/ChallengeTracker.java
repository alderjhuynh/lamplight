package com.aura.lamplight.challenge;

import com.aura.lamplight.Lamplight;
import com.aura.lamplight.cairn.Bands;
import com.aura.lamplight.harbinger.boss.HarbingerBossEntity;
import com.aura.lamplight.tinkerer.charm.CharmComponent;
import com.aura.lamplight.tinkerer.charm.ModDataComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ChallengeTracker {
	private static final double ARMAGEDDON_RANGE = 50.0;
	private static final double FIGHT_RANGE = 64.0;
	private static final float OWN_DAMAGE_SHARE = 0.5F;
	private static final double FRONTIER_MIN_BASE_HEALTH = 16.0;
	private static final double FALL_HEIGHT = 300.0;
	private static final int LANDING_GRACE_TICKS = 5;
	private static final double TELEPORT_DISTANCE = 32.0;

	private record Fight(float dealt, boolean spoiled) {
		static final Fight NONE = new Fight(0.0F, false);
		static final Codec<Fight> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.FLOAT.fieldOf("dealt").forGetter(Fight::dealt),
				Codec.BOOL.fieldOf("spoiled").forGetter(Fight::spoiled)
		).apply(i, Fight::new));
	}

	private static final AttachmentType<Map<String, Fight>> FIGHTS = AttachmentRegistry.<Map<String, Fight>>builder()
			.persistent(Codec.unboundedMap(Codec.STRING, Fight.CODEC))
			.buildAndRegister(Lamplight.id("challenge_fights"));

	private static final AttachmentType<List<Integer>> SPOILED_RAIDS = AttachmentRegistry.<List<Integer>>builder()
			.persistent(Codec.INT.listOf())
			.buildAndRegister(Lamplight.id("challenge_spoiled_raids"));

	private static final class Fall {
		Vec3 lastPos;
		boolean armed;
		int grace;
		int totems;
	}

	private static final Map<UUID, Fall> FALLS = new HashMap<>();

	private ChallengeTracker() {
	}

	static void init() {
		ServerTickEvents.END_SERVER_TICK.register(ChallengeTracker::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> FALLS.remove(handler.getPlayer().getUUID()));
	}

	private static boolean eligible(ServerPlayer player) {
		return player.isAlive() && !player.isCreative() && !player.isSpectator();
	}

	public static void afterDamage(ServerLevel level, LivingEntity victim, DamageSource source, float lost, boolean killed) {
		Entity attacker = source.getEntity();

		if (victim instanceof ServerPlayer hurt) {
			spoilOnPlayerHurt(level, hurt, attacker);
			return;
		}

		if (attacker instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()) {
			if (victim instanceof Warden) {
				record(victim, player, lost, wearsArmor(player));
			} else if (victim instanceof WitherBoss) {
				record(victim, player, lost, false);
			} else if (isFrontierMob(victim)) {
				boolean bareHanded = source.is(DamageTypes.PLAYER_ATTACK)
						&& source.getDirectEntity() == player
						&& player.getMainHandItem().isEmpty();
				record(victim, player, lost, !bareHanded || wearsArmor(player));
			}
		}

		if (killed) {
			onKill(level, victim, attacker);
		}
	}

	private static void spoilOnPlayerHurt(ServerLevel level, ServerPlayer player, Entity attacker) {
		for (WitherBoss wither : level.getEntitiesOfClass(WitherBoss.class, player.getBoundingBox().inflate(FIGHT_RANGE))) {
			record(wither, player, 0.0F, true);
		}
		if (attacker instanceof WitherBoss wither) {
			record(wither, player, 0.0F, true);
		} else if (attacker instanceof LivingEntity mob && (mob instanceof Warden || isFrontierMob(mob)) && wearsArmor(player)) {
			record(mob, player, 0.0F, true);
		}
	}

	private static void onKill(ServerLevel level, LivingEntity victim, Entity attacker) {
		if (victim instanceof Villager) {
			spoilRaid(level, victim);
		}

		if (victim instanceof WitherBoss && attacker instanceof Warden) {
			for (ServerPlayer nearby : level.players()) {
				if (eligible(nearby) && nearby.distanceToSqr(victim) <= FIGHT_RANGE * FIGHT_RANGE) {
					ChallengeAdvancements.grant(nearby, "friendly_fire");
				}
			}
		}

		if (!(attacker instanceof ServerPlayer player) || !eligible(player)) {
			return;
		}

		boolean boss = victim instanceof WitherBoss || victim instanceof Warden
				|| victim instanceof ElderGuardian || victim instanceof EnderDragon;
		if (boss && player.getHealth() + player.getAbsorptionAmount() <= 2.0F) {
			ChallengeAdvancements.grant(player, "deaths_door");
		}

		if (victim instanceof Warden && !wearsArmor(player) && cleanFight(victim, player)) {
			ChallengeAdvancements.grant(player, "bare_minimum");
		} else if (victim instanceof WitherBoss && cleanFight(victim, player)) {
			ChallengeAdvancements.grant(player, "untouchable");
		} else if (isFrontierMob(victim) && !wearsArmor(player) && cleanFight(victim, player)) {
			ChallengeAdvancements.grant(player, "frontier_justice");
		}
	}

	private static boolean isFrontierMob(LivingEntity entity) {
		return entity instanceof Mob mob
				&& mob instanceof Enemy
				&& !(mob instanceof HarbingerBossEntity)
				&& Bands.hasBand(mob)
				&& Bands.getBand(mob) == Bands.MAX
				&& mob.getAttributeBaseValue(Attributes.MAX_HEALTH) >= FRONTIER_MIN_BASE_HEALTH;
	}

	private static boolean wearsArmor(ServerPlayer player) {
		return !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
				|| !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
				|| !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
				|| !player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
	}

	private static void record(LivingEntity mob, ServerPlayer player, float dealt, boolean spoils) {
		Map<String, Fight> fights = new HashMap<>(mob.getAttachedOrElse(FIGHTS, Map.of()));
		String key = player.getStringUUID();
		Fight old = fights.getOrDefault(key, Fight.NONE);
		fights.put(key, new Fight(old.dealt() + Math.max(0.0F, dealt), old.spoiled() || spoils));
		mob.setAttached(FIGHTS, fights);
	}

	private static boolean cleanFight(LivingEntity mob, ServerPlayer player) {
		Fight fight = mob.getAttachedOrElse(FIGHTS, Map.of()).getOrDefault(player.getStringUUID(), Fight.NONE);
		return !fight.spoiled() && fight.dealt() >= mob.getMaxHealth() * OWN_DAMAGE_SHARE;
	}

	private static void spoilRaid(ServerLevel level, LivingEntity villager) {
		Raid raid = level.getRaidAt(villager.blockPosition());
		if (raid == null) {
			return;
		}
		OptionalInt id = level.getRaids().getId(raid);
		if (id.isPresent()) {
			List<Integer> spoiled = new ArrayList<>(level.getAttachedOrElse(SPOILED_RAIDS, List.of()));
			if (!spoiled.contains(id.getAsInt())) {
				spoiled.add(id.getAsInt());
				level.setAttached(SPOILED_RAIDS, spoiled);
			}
		}
	}

	public static void onRaidWon(ServerPlayer player, Raid raid) {
		ServerLevel level = player.level();
		OptionalInt id = level.getRaids().getId(raid);
		if (!eligible(player) || id.isEmpty() || raid.getRaidOmenLevel() < raid.getMaxRaidOmenLevel()
				|| level.getAttachedOrElse(SPOILED_RAIDS, List.of()).contains(id.getAsInt())) {
			return;
		}
		AABB village = new AABB(raid.getCenter()).inflate(96.0);
		if (!level.getEntitiesOfClass(Villager.class, village, Villager::isAlive).isEmpty()) {
			ChallengeAdvancements.grant(player, "not_a_scratch");
		}
	}

	public static void onCharmMade(ServerPlayer player, ItemStack result) {
		CharmComponent charm = result.get(ModDataComponents.CHARM);
		if (charm == null || !eligible(player)) {
			return;
		}
		AdvancementHolder holder = player.level().getServer().getAdvancements().get(Lamplight.id("challenge/gemologist"));
		if (holder == null) {
			return;
		}
		List<Identifier> materials = new ArrayList<>();
		materials.add(charm.settingItem());
		charm.insets().forEach(inset -> materials.add(inset.item()));
		for (Identifier material : materials) {
			player.getAdvancements().award(holder, material.getPath());
		}
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			tickFall(player);
			if (player.tickCount % 20 == 0 && eligible(player)) {
				checkArmageddon(player);
			}
		}
	}

	private static void checkArmageddon(ServerPlayer player) {
		if (isNear(player, WitherBoss.class) && isNear(player, Warden.class) && isNear(player, ElderGuardian.class)) {
			ChallengeAdvancements.grant(player, "armageddon");
		}
	}

	private static <T extends LivingEntity> boolean isNear(ServerPlayer player, Class<T> type) {
		return !player.level().getEntitiesOfClass(type, player.getBoundingBox().inflate(ARMAGEDDON_RANGE),
				mob -> mob.isAlive() && mob.distanceToSqr(player) <= ARMAGEDDON_RANGE * ARMAGEDDON_RANGE).isEmpty();
	}

	private static void tickFall(ServerPlayer player) {
		if (!eligible(player) || player.isFallFlying() || player.getAbilities().flying) {
			FALLS.remove(player.getUUID());
			return;
		}
		Fall fall = FALLS.computeIfAbsent(player.getUUID(), id -> new Fall());
		int totems = player.getStats().getValue(Stats.ITEM_USED.get(Items.TOTEM_OF_UNDYING));
		if (fall.lastPos != null && fall.lastPos.distanceToSqr(player.position()) > TELEPORT_DISTANCE * TELEPORT_DISTANCE) {
			fall.armed = false;
		}
		fall.lastPos = player.position();

		if (player.fallDistance >= FALL_HEIGHT) {
			if (!fall.armed) {
				fall.armed = true;
				fall.totems = totems;
			}
			fall.grace = LANDING_GRACE_TICKS;
		} else if (fall.armed) {
			boolean landed = player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger()
					|| player.isInPowderSnow || player.getInBlockState().is(Blocks.COBWEB);
			if (landed) {
				fall.armed = false;
				if (totems == fall.totems) {
					ChallengeAdvancements.grant(player, "terminal_velocity");
				}
			} else if (--fall.grace <= 0) {
				fall.armed = false;
			}
		}
	}
}
