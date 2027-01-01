package com.aura.lamplight.folio.slipstream;

import com.aura.lamplight.arcanum.server.StunHandler;
import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.Frozen;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.server.TimedBuffs;
import com.aura.lamplight.folio.spell.SlipstreamSpell;
import com.aura.lamplight.folio.spell.WindSpells;
import com.aura.lamplight.mixin.arcanum.ArrowBaseDamageAccessor;
import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.aura.lamplight.puppeteer.Puppeteer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class SlipstreamHandler {
    private SlipstreamHandler() {}

    private static final Identifier DRAW_SLOW_ID = Folio.id("windbow_slow");
    private static final Map<UUID, Draw> DRAWS = new HashMap<>();

    private record Draw(long start, Identifier animation) {}

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(SlipstreamStatePayload.TYPE, SlipstreamStatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SlipstreamEventPayload.TYPE, SlipstreamEventPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(WindbowPayload.TYPE, WindbowPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(WindbowPayload.TYPE, (payload, context) ->
            context.server().execute(() -> {
                switch (payload.action()) {
                    case WindbowPayload.DRAW -> draw(context.player());
                    case WindbowPayload.RELEASE -> release(context.player());
                    default -> stopDrawing(context.player());
                }
            }));
        ServerTickEvents.END_SERVER_TICK.register(SlipstreamHandler::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> DRAWS.remove(handler.getPlayer().getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> DRAWS.clear());
    }

    public static boolean boosts(final Projectile projectile) {
        return !(projectile instanceof FireworkRocketEntity) && !(projectile instanceof FishingHook)
            && projectile.getOwner() instanceof ServerPlayer player
            && TimedBuffs.active(player, WindSpells.SLIPSTREAM);
    }

    @SuppressWarnings("unused")
    public static void boost(final ServerLevel level, final Projectile projectile) {
        if (!boosts(projectile)) {
            return;
        }
        TimedBuffs.Buff buff = TimedBuffs.get(projectile.getOwner(), WindSpells.SLIPSTREAM);
        float multiplier = SlipstreamSpell.speedMultiplier(buff.level);
        projectile.setDeltaMovement(projectile.getDeltaMovement().scale(multiplier));
        if (!SlipstreamSpell.FASTER_ARROWS_HIT_HARDER && projectile instanceof AbstractArrow arrow) {
            arrow.setBaseDamage(((ArrowBaseDamageAccessor) arrow).arsenal$getBaseDamage() / multiplier);
        }
    }

    public static void launched(final ServerLevel level, final Projectile projectile) {
        if (projectile.getOwner() instanceof ServerPlayer player) {
            broadcast(player, new SlipstreamEventPayload(projectile.getId(), SlipstreamEventPayload.TRAIL));
            SpellKit.sound(level, projectile.position(), SoundEvents.BREEZE_SHOOT, 0.35F, 1.7F);
        }
    }

    public static void broadcast(final ServerPlayer player, final CustomPacketPayload payload) {
        if (player.connection != null) {
            ServerPlayNetworking.send(player, payload);
        }
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) {
                ServerPlayNetworking.send(watcher, payload);
            }
        }
    }

    public static void sync(final ServerPlayer player) {
        TimedBuffs.Buff buff = TimedBuffs.get(player, WindSpells.SLIPSTREAM);
        long now = player.level().getGameTime();
        Draw draw = DRAWS.get(player.getUUID());
        broadcast(player, new SlipstreamStatePayload(player.getId(),
            buff == null ? 0 : buff.remainingTicks(now), draw == null ? -1 : (int) (now - draw.start)));
    }

    private static boolean canDraw(final ServerPlayer player) {
        return TimedBuffs.active(player, WindSpells.SLIPSTREAM) && Windbow.canDraw(player)
            && !Frozen.is(player) && !StunHandler.isStunned(player)
            && !com.aura.lamplight.arcanum.server.ZephyrState.isActive(player);
    }

    private static void draw(final ServerPlayer player) {
        if (DRAWS.containsKey(player.getUUID()) || !canDraw(player)) {
            return;
        }
        Identifier animation = Puppeteer.id("windbow_draw_" + side(player));
        DRAWS.put(player.getUUID(), new Draw(player.level().getGameTime(), animation));
        PlayerAnimationTracker.hold(player, animation);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(DRAW_SLOW_ID);
            speed.addTransientModifier(new AttributeModifier(
                DRAW_SLOW_ID, -0.5D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        SpellKit.sound(player.level(), player, SoundEvents.BREEZE_INHALE, 0.6F, 1.6F);
        sync(player);
    }

    public static void stopDrawing(final ServerPlayer player) {
        Draw draw = DRAWS.remove(player.getUUID());
        if (draw == null) {
            return;
        }
        PlayerAnimationTracker.release(player, draw.animation);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(DRAW_SLOW_ID);
        }
        sync(player);
    }

    private static void release(final ServerPlayer player) {
        Draw draw = DRAWS.get(player.getUUID());
        if (draw == null) {
            return;
        }
        ServerLevel level = player.level();
        float power = BowItem.getPowerForTime((int) (level.getGameTime() - draw.start));
        boolean fire = power >= 0.1F && canDraw(player);
        stopDrawing(player);
        if (!fire) {
            return;
        }

        ItemStack ammo = Windbow.ammo(player);
        ItemStack loaded = ammo.copyWithCount(1);
        if (!player.hasInfiniteMaterials()) {
            ammo.shrink(1);
            if (ammo.isEmpty()) {
                player.getInventory().removeItem(ammo);
            }
        }
        ArrowItem item = loaded.getItem() instanceof ArrowItem arrowItem ? arrowItem : (ArrowItem) Items.ARROW;
        AbstractArrow arrow = item.createArrow(level, loaded, player, null);
        arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, power * 3.0F, 1.0F);
        arrow.setCritArrow(power >= 1.0F);
        if (player.hasInfiniteMaterials()) {
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        }
        com.aura.lamplight.folio.warlock.Devotion.tagProjectile(arrow, com.aura.lamplight.folio.spell.SpellSchool.WIND);
        Projectile.spawnProjectile(arrow, level, loaded);

        PlayerAnimationTracker.playOnce(player, Puppeteer.id("windbow_release_" + side(player)));
        broadcast(player, new SlipstreamEventPayload(player.getId(), SlipstreamEventPayload.RELEASE));
        SpellKit.sound(level, player, SoundEvents.ARROW_SHOOT, 1.0F,
            1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F);
        SpellKit.sound(level, player, SoundEvents.WIND_CHARGE_THROW, 0.9F, 1.1F + power * 0.4F);
        player.awardStat(Stats.ITEM_USED.get(Items.BOW));
    }

    private static String side(final ServerPlayer player) {
        return player.getMainArm() == HumanoidArm.LEFT ? "left" : "right";
    }

    private static void tick(final MinecraftServer server) {
        for (UUID id : new ArrayList<>(DRAWS.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                DRAWS.remove(id);
            } else if (!canDraw(player)) {
                stopDrawing(player);
            } else if (player.level().getGameTime() - DRAWS.get(id).start == BowItem.MAX_DRAW_DURATION) {
                SpellKit.sound(player.level(), player, SoundEvents.WIND_CHARGE_THROW, 0.5F, 1.9F);
            }
        }
    }
}
