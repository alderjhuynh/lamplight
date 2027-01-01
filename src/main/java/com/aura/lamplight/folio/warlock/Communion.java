package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.apostasy.NullDimension;
import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.server.FolioCastHandler;
import com.aura.lamplight.folio.server.FolioManaHandler;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.journeyman.JourneymanConfig;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;

public final class Communion {
    private Communion() {}

    private static final Identifier POSE = Folio.id("commune");
    private static final String IDOL_TAG = "lamplight.communion";
    private static final double DRIFT_LIMIT_SQR = 0.75D * 0.75D;
    private static final long MIN_VIEW_TICKS = 20L;

    private static final class Session {
        final ServerLevel level;
        final Vec3 origin;
        final Display.ItemDisplay idol;
        int god;
        long viewedAt;

        Session(final ServerLevel level, final Vec3 origin, final Display.ItemDisplay idol, final int god) {
            this.level = level;
            this.origin = origin;
            this.idol = idol;
            this.god = god;
            this.viewedAt = level.getGameTime();
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    public static boolean active(final ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static boolean start(final ServerPlayer player) {
        if (active(player)) {
            return true;
        }
        Component refusal = refusal(player);
        if (refusal != null) {
            player.sendSystemMessage(refusal.copy().withStyle(ChatFormatting.RED), true);
            return false;
        }
        ServerLevel level = player.level();
        float yaw = player.getYRot();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 spot = player.position().add(forward.x * 0.7D, 1.25D, forward.z * 0.7D);

        SpellSchool pact = Warlocks.pact(player);
        int god = pact == null ? 0 : pact.ordinal();
        Display.ItemDisplay idol = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
        idol.setPos(spot.x, spot.y, spot.z);
        idol.setYRot(yaw + 180.0F);
        idol.setItemTransform(ItemDisplayContext.GROUND);
        idol.addTag(IDOL_TAG);
        idol.setItemStack(displayStack(god));

        Session session = new Session(level, player.position(), idol, god);
        SESSIONS.put(player.getUUID(), session);
        level.addFreshEntity(idol);
        PlayerAnimationTracker.hold(player, POSE);

        JourneymanConfig config = JourneymanConfig.get();
        ServerPlayNetworking.send(player, new WarlockPayloads.Open(yaw, spot.x, spot.y, spot.z,
            config.warlockPactCostLevels, config.warlockBreakCostLevels, config.warlockBreakCostShards));
        flourish(session, false);
        return true;
    }

    private static Component refusal(final ServerPlayer player) {
        if (NullDimension.is(player.level())) {
            return Component.translatable("message.lamplight.communion.null");
        }
        if (FolioManaHandler.inCombat(player)) {
            return Component.translatable("message.lamplight.communion.combat");
        }
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || !player.onGround()
            || player.isFallFlying() || FolioCastHandler.isCasting(player)) {
            return Component.translatable("message.lamplight.communion.unsteady");
        }
        return null;
    }

    private static ItemStack displayStack(final int god) {
        ItemStack stack = new ItemStack(WarlockItems.TARNISHED_IDOL);
        stack.set(DataComponents.ITEM_MODEL, Folio.id("bound_idol"));
        stack.set(DataComponents.CUSTOM_MODEL_DATA,
            new CustomModelData(List.of(), List.of(), List.of(), List.of(God.color(SpellSchool.values()[god]))));
        return stack;
    }

    private static void flourish(final Session session, final boolean withSound) {
        SpellSchool school = SpellSchool.values()[session.god];
        Vec3 at = session.idol.position();
        session.level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | God.color(school)),
            at.x, at.y, at.z, 12, 0.18D, 0.18D, 0.18D, 0.0D);
        if (withSound) {
            session.level.playSound(null, at.x, at.y, at.z, God.sound(school), SoundSource.PLAYERS, 0.7F, 1.0F);
        }
    }

    private static void view(final ServerPlayer player, final int god) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || god < 0 || god >= SpellSchool.values().length || god == session.god) {
            return;
        }
        session.god = god;
        session.viewedAt = session.level.getGameTime();
        session.idol.setItemStack(displayStack(god));
        flourish(session, true);
    }

    private static void confirm(final ServerPlayer player, final int god, final boolean breaking) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || god != session.god
            || session.level.getGameTime() - session.viewedAt < MIN_VIEW_TICKS) {
            return;
        }
        session.viewedAt = session.level.getGameTime();
        if (breaking) {
            if (Pacts.breakPact(player)) {
                stop(player);
            }
        } else if (Pacts.pact(player, SpellSchool.values()[god])) {
            flourish(session, true);
        }
    }

    public static void stop(final ServerPlayer player) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session == null) {
            return;
        }
        session.idol.discard();
        PlayerAnimationTracker.release(player, POSE);
        if (!player.hasDisconnected()) {
            ServerPlayNetworking.send(player, new WarlockPayloads.Closed());
        }
    }

    private static void tick(final MinecraftServer server) {
        if (SESSIONS.isEmpty()) {
            return;
        }
        for (UUID id : List.copyOf(SESSIONS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            Session session = SESSIONS.get(id);
            if (player == null) {
                session.idol.discard();
                SESSIONS.remove(id);
                continue;
            }
            if (!player.isAlive() || player.level() != session.level
                || player.position().distanceToSqr(session.origin) > DRIFT_LIMIT_SQR) {
                stop(player);
            } else if (player.tickCount % 10 == 0) {
                flourish(session, false);
            }
        }
    }

    public static void initialize() {
        WarlockPayloads.register();
        ServerTickEvents.END_SERVER_TICK.register(Communion::tick);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof ServerPlayer player) {
                stop(player);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> stop(handler.player));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Display.ItemDisplay && entity.entityTags().contains(IDOL_TAG)
                && SESSIONS.values().stream().noneMatch(session -> session.idol == entity)) {
                com.aura.lamplight.folio.server.SpellKit.later(1, entity::discard);
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(WarlockPayloads.View.TYPE, (payload, context) ->
            context.server().execute(() -> view(context.player(), payload.god())));
        ServerPlayNetworking.registerGlobalReceiver(WarlockPayloads.Confirm.TYPE, (payload, context) ->
            context.server().execute(() -> confirm(context.player(), payload.god(), payload.breaking())));
        ServerPlayNetworking.registerGlobalReceiver(WarlockPayloads.ChooseSpells.TYPE, (payload, context) ->
            context.server().execute(() -> {
                if (active(context.player())) {
                    Pacts.chooseSpells(context.player(), payload.spells());
                }
            }));
        ServerPlayNetworking.registerGlobalReceiver(WarlockPayloads.Leave.TYPE, (payload, context) ->
            context.server().execute(() -> stop(context.player())));
        ServerPlayNetworking.registerGlobalReceiver(WarlockPayloads.DevotionUnlock.TYPE, (payload, context) ->
            context.server().execute(() -> Devotion.unlock(context.player(), payload.node())));
    }
}
