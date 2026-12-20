package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.fx.EntityFx;
import com.aura.lamplight.folio.particle.GroundWaveParticleOptions;
import com.aura.lamplight.folio.spell.AstralProjectionSpell;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.puppeteer.Puppeteer;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class AstralHandler {
    private AstralHandler() {}

    public static final Identifier ANIMATION = Puppeteer.id("ender_ascension");
    private static final Identifier EYE_SOURCE = com.aura.lamplight.folio.Folio.id("astral_eye");

    private static final String HUSK_TAG = "lamplight_astral_husk";

    private static final int PURPLE = 0xB66DFF;
    private static final int LILAC = 0xF3DEFF;
    private static final int ALARM = 0xFF4A6A;

    private static final double STRAIN_START = 0.70D;
    private static final double MIN_TENSION_SPEED = 0.35D;
    private static final double BLOCK_BASE = 0.55D;
    private static final double BLOCK_HARDNESS_WEIGHT = 0.5D;
    private static final double BLOCK_FLOOR = 0.06D;
    private static final double LURE_RADIUS = 11.0D;
    private static final int MAX_SCOUTED = 40;
    private static final int MAX_GLOWING = 48;
    private static final int EYE_FADE_TICKS = 8;

    private enum Ending { EXPIRED, RECALLED, SNAPPED, BODY_HIT, STRANDED, SILENT }

    private static final class Session {
        final Spell spell;
        final int level;
        final ResourceKey<Level> dimension;
        final Vec3 bodyPos;
        final float bodyYaw;
        final float bodyPitch;
        final double maxRange;
        final float cruise;
        final double sight;
        final int brushStacks;
        final long startTick;
        final int duration;
        final Abilities.Packed priorAbilities;
        final GameType priorMode;
        final boolean priorNoGravity;
        UUID huskId;
        float appliedSpeed;
        final Set<Integer> glowing = new HashSet<>();
        final Set<UUID> scouted = new LinkedHashSet<>();
        final Set<UUID> brushed = new HashSet<>();
        boolean bodyHit;
        float hitDamage;
        @Nullable DamageSource hitSource;
        boolean warnedTime;
        boolean warnedCord;

        Session(final ServerPlayer player, final Spell spell, final int level, final Vec3 bodyPos, final long startTick) {
            this.spell = spell;
            this.level = level;
            this.dimension = player.level().dimension();
            this.bodyPos = bodyPos;
            this.bodyYaw = player.getYRot();
            this.bodyPitch = player.getXRot();
            this.maxRange = AstralProjectionSpell.range(level);
            this.cruise = AstralProjectionSpell.cruiseSpeed(level);
            this.sight = AstralProjectionSpell.sightRadius(level);
            this.brushStacks = AstralProjectionSpell.brushStacks(level);
            this.startTick = startTick;
            this.duration = AstralProjectionSpell.duration(level);
            this.priorAbilities = player.getAbilities().pack();
            this.priorMode = player.gameMode.getGameModeForPlayer();
            this.priorNoGravity = player.isNoGravity();
            this.appliedSpeed = this.cruise;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, UUID> HUSKS = new HashMap<>();

    public static boolean isProjecting(final Player player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static boolean blocksCasting(final ServerPlayer player, final Spell spell) {
        return isProjecting(player) && !spell.id().equals(AstralProjectionSpell.ID);
    }

    public static @Nullable String cannotStart(final ServerPlayer player) {
        if (player.isPassenger() || player.isSleeping() || player.isFallFlying() || player.isSpectator()
            || PhasewalkState.isPhasing(player)) {
            return "astral_projection.cannot";
        }
        return null;
    }

    public static void recall(final ServerPlayer player) {
        end(player, Ending.RECALLED);
    }

    public static void begin(final ServerLevel level, final ServerPlayer player, final Spell spell, final int spellLevel) {
        Vec3 pos = player.position();
        Session session = new Session(player, spell, spellLevel, pos, level.getGameTime());

        Mannequin husk = spawnHusk(level, player, pos, session.bodyYaw);
        if (husk == null) {
            SpellKit.fail(player, "astral_projection.cannot");
            return;
        }
        session.huskId = husk.getUUID();
        SESSIONS.put(player.getUUID(), session);

        Abilities abilities = player.getAbilities();
        abilities.mayfly = true;
        abilities.flying = true;
        abilities.invulnerable = true;
        abilities.setFlyingSpeed(session.cruise);
        player.onUpdateAbilities();
        player.setNoGravity(true);
        AstralState.set(player, true);
        player.setDeltaMovement(0.0D, 0.5D, 0.0D);
        player.hurtMarked = true;

        PlayerAnimationTracker.hold(player, ANIMATION);
        EntityFx.set(player, EntityFx.Kind.ASTRAL_EYE, EYE_SOURCE, 0xFFFFFFFF, session.duration + EYE_FADE_TICKS);

        castEffects(level, pos);

        TimedBuffs.start(player, spell, spellLevel, session.duration, true, new TimedBuffs.Listener() {
            @Override
            public void onTick(final ServerPlayer p, final TimedBuffs.Buff buff) {
                tick(p);
            }

            @Override
            public void onEnd(final ServerPlayer p, final TimedBuffs.Buff buff, final boolean expired) {
                end(p, expired ? Ending.EXPIRED : Ending.SILENT);
            }
        });
    }

    public static void registerHooks() {
        AstralState.init();

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            UUID owner = HUSKS.get(entity.getUUID());
            if (owner == null) {
                return true;
            }
            Session session = SESSIONS.get(owner);
            if (session != null && amount > 0.0F) {
                session.bodyHit = true;
                session.hitDamage += amount;
                if (session.hitSource == null) {
                    session.hitSource = source;
                }
            }
            return false;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !HUSKS.containsKey(entity.getUUID()));

        AttackEntityCallback.EVENT.register((player, world, hand, target, hit) ->
            AstralState.isAstral(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
            AstralState.isAstral(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((player, world, hand, hit) ->
            AstralState.isAstral(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseItemCallback.EVENT.register((player, world, hand) ->
            AstralState.isAstral(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
            AstralState.isAstral(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> !AstralState.isAstral(player));

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Mannequin mannequin && mannequin.entityTags().contains(HUSK_TAG)
                && !HUSKS.containsKey(mannequin.getUUID())) {
                world.getServer().execute(mannequin::discard);
            }
        });
    }

    private static void tick(final ServerPlayer player) {
        Session s = SESSIONS.get(player.getUUID());
        if (s == null) {
            return;
        }
        ServerLevel level = player.level();
        if (s.bodyHit) {
            end(player, Ending.BODY_HIT);
            return;
        }
        if (level.dimension() != s.dimension) {
            end(player, Ending.STRANDED);
            return;
        }

        Entity husk = level.getEntity(s.huskId);
        if (husk == null && level.hasChunkAt(BlockPos.containing(s.bodyPos))) {
            Mannequin replacement = spawnHusk(level, player, s.bodyPos, s.bodyYaw);
            if (replacement == null) {
                end(player, Ending.STRANDED);
                return;
            }
            HUSKS.remove(s.huskId);
            s.huskId = replacement.getUUID();
            husk = replacement;
        }

        Abilities abilities = player.getAbilities();
        if (!abilities.flying || !abilities.mayfly || !abilities.invulnerable) {
            abilities.flying = true;
            abilities.mayfly = true;
            abilities.invulnerable = true;
            player.onUpdateAbilities();
        }
        player.fallDistance = 0.0F;
        if (player.getY() < level.getMinY() + 1.0D) {
            player.teleportTo(player.getX(), level.getMinY() + 1.0D, player.getZ());
            player.setDeltaMovement(player.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D));
        }

        Vec3 here = player.position();
        double tension = here.distanceTo(s.bodyPos) / s.maxRange;
        if (tension >= 1.0D) {
            end(player, Ending.SNAPPED);
            return;
        }

        float hardness = PhasewalkState.maxHardness(level, player.getBoundingBox());
        double terrain = hardness <= 0.0F ? 1.0D
            : Math.max(BLOCK_FLOOR, BLOCK_BASE / (1.0D + hardness * BLOCK_HARDNESS_WEIGHT));
        double drag = tension <= STRAIN_START ? 1.0D
            : Mth.lerp((tension - STRAIN_START) / (1.0D - STRAIN_START), 1.0D, MIN_TENSION_SPEED);
        float target = (float) (s.cruise * terrain * drag);
        if (Math.abs(target - s.appliedSpeed) > 0.0015F) {
            s.appliedSpeed = target;
            abilities.setFlyingSpeed(target);
            player.onUpdateAbilities();
        }

        int age = player.tickCount;
        long now = level.getGameTime();
        int remaining = (int) Math.max(0L, s.startTick + s.duration - now);

        trail(level, player, age);
        if (age % 4 == 0) {
            cord(level, player, s, tension, age);
        }
        if (age % 8 == 0) {
            beacon(level, s);
        }
        if (hardness > 0.0F && age % 6 == 0) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, here.x, here.y + 1.0D, here.z, 3, 0.3D, 0.4D, 0.3D, 0.05D);
            if (age % 12 == 0) {
                SpellKit.sound(level, player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.35F,
                    0.5F + Math.min(0.7F, hardness * 0.04F));
            }
        }
        if (age % 60 == 0) {
            ownSound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.45F, 0.5F);
        }

        if (tension > 0.8D) {
            if (age % 10 == 0) {
                ownSound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, (float) (0.6D + tension));
            }
            if (!s.warnedCord || age % 40 == 0) {
                s.warnedCord = true;
                player.sendSystemMessage(Component.translatable("message.lamplight.spell.astral_projection.strain")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        } else if (tension < 0.7D) {
            s.warnedCord = false;
        }
        if (remaining <= 60 && !s.warnedTime) {
            s.warnedTime = true;
            ownSound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.6F);
        }

        if (age % 3 == 0) {
            wraithBrush(level, player, s);
        }
        if (age % 10 == 0) {
            veilSight(level, player, s, husk);
        }
        if (age % 20 == 0 && husk != null) {
            lure(level, s, husk);
        }
    }

    private static void trail(final ServerLevel level, final ServerPlayer player, final int age) {
        if (age % 2 == 0) {
            level.sendParticles(new DustColorTransitionOptions(PURPLE, LILAC, 1.0F),
                player.getX(), player.getY() + 0.9D, player.getZ(), 3, 0.25D, 0.4D, 0.25D, 0.0D);
        }
        if (age % 6 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(),
                1, 0.3D, 0.4D, 0.3D, 0.01D);
        }
    }

    private static void cord(final ServerLevel level, final ServerPlayer player, final Session s, final double tension, final int age) {
        Vec3 a = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
        Vec3 b = s.bodyPos.add(0.0D, 0.35D, 0.0D);
        Vec3 d = b.subtract(a);
        double length = d.length();
        if (length < 1.0D) {
            return;
        }
        int points = (int) Mth.clamp(length / 1.1D, 4.0D, 36.0D);
        float strain = (float) Mth.clamp((tension - 0.55D) / 0.45D, 0.0D, 1.0D);
        int from = mix(PURPLE, ALARM, strain);
        int to = mix(LILAC, 0xFFB0C0, strain);
        DustColorTransitionOptions mote = new DustColorTransitionOptions(from, to, 0.9F);
        for (int i = 0; i <= points; i++) {
            double f = i / (double) points;
            double sway = Math.sin(f * 9.0D + age * 0.15D) * 0.18D * (1.0D - strain * 0.8D);
            Vec3 at = a.add(d.scale(f)).add(0.0D, sway, 0.0D);
            level.sendParticles(mote, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private static void beacon(final ServerLevel level, final Session s) {
        double lift = level.getRandom().nextDouble() * 2.5D;
        level.sendParticles(ParticleTypes.END_ROD, true, true, s.bodyPos.x, s.bodyPos.y + 0.4D + lift, s.bodyPos.z,
            1, 0.12D, 0.0D, 0.12D, 0.0D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, s.bodyPos.x, s.bodyPos.y + 0.3D, s.bodyPos.z,
            2, 0.35D, 0.1D, 0.35D, 0.03D);
    }

    private static void veilSight(final ServerLevel level, final ServerPlayer player, final Session s, final @Nullable Entity husk) {
        AABB box = player.getBoundingBox().inflate(s.sight);
        double reachSq = s.sight * s.sight;
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, box, e ->
            e != player && e.isAlive() && !(e instanceof ArmorStand) && e != husk && e.distanceToSqr(player) <= reachSq);
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        if (near.size() > MAX_GLOWING) {
            near = near.subList(0, MAX_GLOWING);
        }

        Set<Integer> visible = new HashSet<>();
        List<Entity> targets = new ArrayList<>(near);
        if (husk != null) {
            targets.add(husk);
        }
        for (Entity target : targets) {
            visible.add(target.getId());
            sendGlow(player, target, true);
            if (target instanceof Enemy && s.scouted.size() < MAX_SCOUTED) {
                s.scouted.add(target.getUUID());
            }
        }
        for (int id : new ArrayList<>(s.glowing)) {
            if (!visible.contains(id)) {
                Entity gone = level.getEntity(id);
                if (gone != null) {
                    sendGlow(player, gone, false);
                }
            }
        }
        s.glowing.clear();
        s.glowing.addAll(visible);
    }

    private static void wraithBrush(final ServerLevel level, final ServerPlayer player, final Session s) {
        List<LivingEntity> touched = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(2.0D), e ->
            e instanceof Enemy && e.isAlive() && e != player && !s.brushed.contains(e.getUUID())
                && !SpellCombat.isFriendly(player, e));
        for (LivingEntity target : touched) {
            if (SchoolEffects.grant(SchoolStatus.VOID, target, player, s.brushStacks)) {
                s.brushed.add(target.getUUID());
                level.sendParticles(ParticleTypes.SCULK_SOUL, target.getX(), target.getY() + target.getBbHeight() * 0.6D,
                    target.getZ(), 8, 0.25D, 0.35D, 0.25D, 0.03D);
                SpellKit.sound(level, target, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 0.7F);
                ownSound(player, SoundEvents.ENDERMAN_STARE, 0.25F, 1.8F);
            }
        }
    }

    private static void lure(final ServerLevel level, final Session s, final Entity husk) {
        if (!(husk instanceof LivingEntity vessel)) {
            return;
        }
        AABB box = new AABB(s.bodyPos, s.bodyPos).inflate(LURE_RADIUS);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box, m ->
            m instanceof Enemy && m.isAlive() && m.getTarget() == null && m.hasLineOfSight(husk))) {
            mob.setTarget(vessel);
        }
    }

    private static void end(final ServerPlayer player, final Ending why) {
        Session s = SESSIONS.remove(player.getUUID());
        if (s == null) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        ServerLevel home = server == null ? null : server.getLevel(s.dimension);
        ServerLevel at = player.level();
        Vec3 from = player.position();
        boolean quiet = why == Ending.SILENT;

        revertGlows(player, s, at);
        AstralState.set(player, false);
        Abilities abilities = player.getAbilities();
        abilities.apply(s.priorAbilities);
        if (player.gameMode.getGameModeForPlayer() != s.priorMode) {
            player.gameMode.getGameModeForPlayer().updatePlayerAbilities(abilities);
        }
        player.setNoGravity(s.priorNoGravity);
        player.onUpdateAbilities();
        PlayerAnimationTracker.release(player, ANIMATION);
        if (quiet) {
            EntityFx.clear(player, EntityFx.Kind.ASTRAL_EYE, EYE_SOURCE);
        } else {
            EntityFx.set(player, EntityFx.Kind.ASTRAL_EYE, EYE_SOURCE, 0xFFFFFFFF, EYE_FADE_TICKS);
        }

        HUSKS.remove(s.huskId);
        Entity husk = home == null ? null : home.getEntity(s.huskId);
        if (husk != null) {
            husk.discard();
        }
        TimedBuffs.end(player, s.spell);

        int base = AstralProjectionSpell.cooldown(s.level);
        boolean forced = why == Ending.SNAPPED || why == Ending.BODY_HIT || why == Ending.STRANDED;
        float used = Mth.clamp((player.level().getGameTime() - s.startTick) / (float) s.duration, 0.0F, 1.0F);
        FolioCastHandler.setCooldown(player, s.spell, forced ? base : Math.round(base * (0.35F + 0.65F * used)));

        if (!player.isAlive() || player.isRemoved() || home == null) {
            return;
        }
        player.teleport(new TeleportTransition(home, s.bodyPos, Vec3.ZERO, s.bodyYaw, s.bodyPitch, TeleportTransition.DO_NOTHING));
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        if (quiet) {
            return;
        }

        returnEffects(home, at == home ? from : null, s.bodyPos, forced);

        switch (why) {
            case SNAPPED -> {
                player.sendSystemMessage(Component.translatable("message.lamplight.spell.astral_projection.snapped")
                    .withStyle(ChatFormatting.RED), true);
                whiplash(player);
            }
            case BODY_HIT -> {
                player.sendSystemMessage(Component.translatable("message.lamplight.spell.astral_projection.body_hit")
                    .withStyle(ChatFormatting.RED), true);
                whiplash(player);
                if (s.hitSource != null && s.hitDamage > 0.0F) {
                    player.hurtServer(home, s.hitSource, s.hitDamage);
                }
            }
            case STRANDED -> {
                player.sendSystemMessage(Component.translatable("message.lamplight.spell.astral_projection.stranded")
                    .withStyle(ChatFormatting.RED), true);
                whiplash(player);
            }
            case EXPIRED, RECALLED -> {
                int marked = partingGaze(home, player, s);
                if (marked > 0) {
                    player.sendSystemMessage(Component.translatable("message.lamplight.spell.astral_projection.marked", marked)
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                } else if (why == Ending.EXPIRED) {
                    player.sendSystemMessage(Component.translatable("message.lamplight.spell.astral_projection.expired")
                        .withStyle(ChatFormatting.GRAY), true);
                }
            }
            default -> { }
        }
    }

    private static void whiplash(final ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0, false, false, true));
    }
    private static int partingGaze(final ServerLevel home, final ServerPlayer player, final Session s) {
        int marked = 0;
        for (UUID id : s.scouted) {
            Entity entity = home.getEntity(id);
            if (entity instanceof LivingEntity living && living.isAlive() && living.distanceToSqr(player) <= 64.0D * 64.0D) {
                living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 140, 0, false, false, false));
                marked++;
            }
        }
        return marked;
    }

    private static @Nullable Mannequin spawnHusk(final ServerLevel level, final ServerPlayer player, final Vec3 pos, final float yaw) {
        Mannequin husk = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.COMMAND);
        if (husk == null) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        ResolvableProfile.CODEC.encodeStart(NbtOps.INSTANCE, player.getProfile()).result()
            .ifPresent(profile -> tag.put("profile", profile));
        tag.putString("pose", "sleeping");
        tag.putBoolean("immovable", true);
        tag.putBoolean("hide_description", true);
        tag.putBoolean("NoGravity", true);
        ListTag tags = new ListTag();
        tags.add(StringTag.valueOf(HUSK_TAG));
        tag.put("Tags", tags);
        husk.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        husk.snapTo(pos.x, pos.y, pos.z, yaw, 0.0F);
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            husk.setItemSlot(slot, player.getItemBySlot(slot).copy());
        }
        HUSKS.put(husk.getUUID(), player.getUUID());
        if (!level.addFreshEntity(husk)) {
            HUSKS.remove(husk.getUUID());
            return null;
        }
        return husk;
    }

    private static void groundWave(final ServerLevel level, final Vec3 at, final float size) {
        level.sendParticles(new GroundWaveParticleOptions(size, PURPLE), at.x, at.y + 0.1D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    private static void ring(final ServerLevel level, final Vec3 at, final double radius, final int count, final double speed) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2.0D / count;
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x + cos * radius, at.y + 0.25D, at.z + sin * radius,
                0, cos, 0.04D, sin, speed);
        }
    }

    private static void castEffects(final ServerLevel level, final Vec3 at) {
        groundWave(level, at, 4.0F);
        ring(level, at, 0.6D, 24, 0.35D);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.8D, at.z, 16, 0.25D, 0.6D, 0.25D, 0.05D);
        SpellKit.sound(level, at, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.7F);
        SpellKit.sound(level, at, SoundEvents.ENDERMAN_TELEPORT, 0.7F, 0.5F);
        SpellKit.sound(level, at, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.6F);
        SpellKit.later(7, () -> {
            groundWave(level, at, 7.0F);
            ring(level, at, 1.0D, 32, 0.5D);
            SpellKit.sound(level, at, SoundEvents.ENDER_EYE_LAUNCH, 0.9F, 0.7F);
            SpellKit.sound(level, at, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8F, 1.3F);
        });
    }

    private static void returnEffects(final ServerLevel home, final @Nullable Vec3 from, final Vec3 body, final boolean forced) {
        if (from != null) {
            Vec3 d = body.subtract(from);
            double length = d.length();
            int points = (int) Mth.clamp(length / 0.8D, 2.0D, 48.0D);
            for (int i = 0; i <= points; i++) {
                Vec3 at = from.add(d.scale(i / (double) points)).add(0.0D, 1.0D, 0.0D);
                home.sendParticles(forced ? ParticleTypes.CRIT : ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
        }
        groundWave(home, body, forced ? 6.0F : 5.0F);
        ring(home, body, 0.5D, 28, 0.4D);
        home.sendParticles(ParticleTypes.END_ROD, body.x, body.y + 1.0D, body.z, 20, 0.3D, 0.7D, 0.3D, 0.08D);
        SpellKit.sound(home, body, SoundEvents.ENDERMAN_TELEPORT, 0.8F, forced ? 0.5F : 0.8F);
        SpellKit.sound(home, body, SoundEvents.BEACON_DEACTIVATE, 0.7F, 1.8F);
        if (forced) {
            SpellKit.sound(home, body, SoundEvents.ENDERMAN_SCREAM, 0.5F, 0.5F);
        } else {
            SpellKit.sound(home, body, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.4F);
        }
    }

    private static void sendGlow(final ServerPlayer viewer, final Entity target, final boolean glow) {
        byte flags = 0;
        List<SynchedEntityData.DataValue<?>> current = target.getEntityData().getNonDefaultValues();
        if (current != null) {
            for (SynchedEntityData.DataValue<?> value : current) {
                if (value.id() == 0 && value.value() instanceof Byte b) {
                    flags = b;
                    break;
                }
            }
        }
        if (glow) {
            flags |= 1 << 6;
        }
        List<SynchedEntityData.DataValue<?>> packed = new ArrayList<>();
        packed.add(new SynchedEntityData.DataValue<>(0, EntityDataSerializers.BYTE, flags));
        viewer.connection.send(new ClientboundSetEntityDataPacket(target.getId(), packed));
    }

    private static void revertGlows(final ServerPlayer player, final Session s, final ServerLevel level) {
        for (int id : s.glowing) {
            Entity entity = level.getEntity(id);
            if (entity != null) {
                sendGlow(player, entity, false);
            }
        }
        s.glowing.clear();
    }

    private static void ownSound(final ServerPlayer player, final SoundEvent sound, final float volume, final float pitch) {
        player.connection.send(new ClientboundSoundPacket(Holder.direct(sound), SoundSource.PLAYERS,
            player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    private static int mix(final int a, final int b, final float t) {
        int r = Mth.lerpInt(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
        int g = Mth.lerpInt(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
        int bl = Mth.lerpInt(t, a & 0xFF, b & 0xFF);
        return (r << 16) | (g << 8) | bl;
    }
}
