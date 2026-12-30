package com.aura.lamplight.puppeteer;

import com.aura.lamplight.armory.BackSlotAttachments;
import com.aura.lamplight.puppeteer.trigger.HeldItemGroupCondition;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

public final class PlayerActionAnimations {
    private PlayerActionAnimations() {}

    private static final int SHEATHE_GRACE_TICKS = 3;

    private record Hands(int slot, boolean holdingBack, long sheathedAt) {}

    private static final Map<UUID, Hands> HANDS = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<Identifier>> ACTIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<Identifier>> DRAWS = new ConcurrentHashMap<>();

    public static void play(final ServerPlayer player, final String name, final InteractionHand hand) {
        if (player.isSpectator() || !player.isAlive() || player.isSleeping()) {
            return;
        }
        cancel(player);
        start(player, ACTIONS, Puppeteer.id(name + "_" + side(player, hand)));
    }

    public static void playWithHead(final ServerPlayer player, final String name, final String headName,
            final InteractionHand hand) {
        if (player.isSpectator() || !player.isAlive() || player.isSleeping()) {
            return;
        }
        cancel(player);
        String side = side(player, hand);
        start(player, ACTIONS, Puppeteer.id(name + "_" + side));
        start(player, ACTIONS, Puppeteer.id(headName + "_" + side));
    }

    /** Stops whatever action or item draw is running. */
    public static void cancel(final ServerPlayer player) {
        stop(player, ACTIONS);
        stop(player, DRAWS);
    }

    static void forget(final UUID uuid) {
        BodyStateAnimations.forget(uuid);
        MovementPoseState.forget(uuid);
        KitchenAnimations.forget(uuid);
        HANDS.remove(uuid);
        ACTIONS.remove(uuid);
        DRAWS.remove(uuid);
    }

    static void tick(final ServerPlayer player) {
        UUID uuid = player.getUUID();
        long now = player.level().getGameTime();
        int slot = player.getInventory().getSelectedSlot();
        boolean holdingBack = BackSlotAttachments.isHolding(player);
        Hands previous = HANDS.get(uuid);
        long sheathedAt = previous == null ? Long.MIN_VALUE / 2 : previous.sheathedAt();

        if (player.isUsingItem()) {
            stop(player, DRAWS);
        }

        if (previous != null && player.isAlive() && !player.isSpectator()) {
            boolean switched = slot != previous.slot();
            if (holdingBack != previous.holdingBack()) {
                if (holdingBack) {
                    play(player, "back_draw", InteractionHand.MAIN_HAND);
                } else if (!BackSlotAttachments.getBackStack(player).isEmpty()) {
                    play(player, switched ? "back_sheathe_quick" : "back_sheathe", InteractionHand.MAIN_HAND);
                    sheathedAt = now;
                }
            } else if (switched && !holdingBack && now - sheathedAt > SHEATHE_GRACE_TICKS) {
                drawSelected(player);
            }
        }
        HANDS.put(uuid, new Hands(slot, holdingBack, sheathedAt));
    }

    private static void drawSelected(final ServerPlayer player) {
        cancel(player);
        if (player.isUsingItem() || player.isSleeping()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        String side = side(player, InteractionHand.MAIN_HAND);
        if (stack.isEmpty()) {
            start(player, DRAWS, Puppeteer.id("default_hand_in_" + side));
        } else if (HeldItemGroupCondition.Group.TORCH.matches(stack)) {
            return;
        } else if (HeldItemGroupCondition.Group.THROWABLE.matches(stack)) {
            start(player, DRAWS, Puppeteer.id("throwable_item_in_" + side));
            start(player, DRAWS, Puppeteer.id("throwable_item_in_waist_movement_" + side));
        } else if (stack.isDamageableItem() || stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON)) {
            start(player, DRAWS, Puppeteer.id("tool_item_in_" + side));
        } else {
            start(player, DRAWS, Puppeteer.id("general_item_in_" + side));
        }
    }

    private static String side(final ServerPlayer player, final InteractionHand hand) {
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        return arm == HumanoidArm.RIGHT ? "right" : "left";
    }

    private static void start(final ServerPlayer player, final Map<UUID, Set<Identifier>> into, final Identifier id) {
        into.computeIfAbsent(player.getUUID(), key -> ConcurrentHashMap.newKeySet()).add(id);
        PlayerAnimationTracker.playOnce(player, id);
    }

    private static void stop(final ServerPlayer player, final Map<UUID, Set<Identifier>> from) {
        Set<Identifier> running = from.remove(player.getUUID());
        if (running != null) {
            running.forEach(id -> PlayerAnimationTracker.release(player, id));
        }
    }
}
