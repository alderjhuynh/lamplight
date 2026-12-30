package com.aura.lamplight.puppeteer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.NameTagItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class PlayerInteractionAnimations {
    private PlayerInteractionAnimations() {}

    private static final int SLOT_GESTURE_TICKS = 5;

    private static final Map<UUID, Long> LAST_SLOT_GESTURE = new ConcurrentHashMap<>();

    public static void blockUsed(final ServerPlayer player, final InteractionHand hand, final ItemStack held,
            final BlockState before, final BlockState after, final boolean openedMenu) {
        boolean changed = before != after;
        String name;
        if (openedMenu) {
            name = "interact_open";
        } else if (changed && held.getItem() instanceof AxeItem) {
            name = "strip_log";
        } else if (changed && held.getItem() instanceof com.aura.lamplight.armory.ScytheItem) {
            name = "scythe_harvest";
        } else if (changed && held.getItem() instanceof HoeItem) {
            name = "till_soil";
        } else if (changed && held.getItem() instanceof ShovelItem) {
            name = "shovel_path";
        } else if (held.getItem() instanceof BoneMealItem) {
            name = "bonemeal";
        } else if (before.getBlock() instanceof CakeBlock || before.getBlock() instanceof CandleCakeBlock) {
            name = changed ? "eat_cake" : "interact_generic";
        } else if (before.getBlock() instanceof FenceBlock && !(held.getItem() instanceof BlockItem)) {
            name = "tie_rope";
        } else if (before.getBlock() instanceof DoorBlock || before.getBlock() instanceof TrapDoorBlock
                || before.getBlock() instanceof FenceGateBlock) {
            if (!changed) {
                return;
            }
            name = "interact_push";
        } else if (before.getBlock() instanceof ButtonBlock || before.getBlock() instanceof LeverBlock) {
            name = "interact_press";
        } else if (held.getItem() instanceof BlockItem) {
            return;
        } else {
            name = "interact_generic";
        }
        PlayerActionAnimations.play(player, name, hand);
    }

    public static void entityUsed(final ServerPlayer player, final Entity target, final InteractionHand hand,
            final ItemStack held, final boolean wasLeashedToPlayer, final boolean openedMenu) {
        if (target instanceof AbstractVillager) {
            PlayerActionAnimations.play(player, "trade", hand);
            return;
        }
        if (player.getVehicle() == target) {
            return;
        }
        String name;
        if (openedMenu) {
            name = "interact_open";
        } else if (held.getItem() instanceof ShearsItem) {
            name = "shears_use_one_handed";
        } else if ((target instanceof AbstractCow || target instanceof Goat)
                && (held.is(Items.BUCKET) || held.is(Items.BOWL))) {
            name = "milk_animal";
        } else if (held.is(Items.LEAD)) {
            name = "tie_rope";
        } else if (wasLeashedToPlayer) {
            name = "unleash";
        } else if (held.getItem() instanceof DyeItem) {
            name = "dye_entity";
        } else if (held.getItem() instanceof NameTagItem) {
            name = "offer_item";
        } else if (target instanceof Bucketable && held.is(Items.WATER_BUCKET)) {
            name = "bucket_empty_filling_up_one_handed";
        } else if (held.isEmpty()) {
            name = target instanceof LivingEntity ? "pet_entity" : "interact_generic";
        } else if (target instanceof Animal) {
            name = "offer_item";
        } else {
            name = "interact_generic";
        }
        PlayerActionAnimations.play(player, name, hand);
    }

    public static void slotClicked(final ServerPlayer player, final int slot, final ContainerInput input,
            final boolean carrying) {
        String name = switch (input) {
            case THROW -> "drop_item";
            case PICKUP -> slot == -999 ? (carrying ? "drop_item" : null) : "inventory_pickup";
            case QUICK_MOVE -> "inventory_quick_move";
            case SWAP -> "inventory_swap";
            case QUICK_CRAFT, PICKUP_ALL -> "inventory_pickup";
            default -> null;
        };
        if (name == null) {
            return;
        }
        long now = player.level().getGameTime();
        Long last = LAST_SLOT_GESTURE.get(player.getUUID());
        if (last != null && now - last < SLOT_GESTURE_TICKS) {
            return;
        }
        LAST_SLOT_GESTURE.put(player.getUUID(), now);
        PlayerActionAnimations.play(player, name, InteractionHand.MAIN_HAND);
    }
}
