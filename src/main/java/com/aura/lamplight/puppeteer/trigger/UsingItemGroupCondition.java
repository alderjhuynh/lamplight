package com.aura.lamplight.puppeteer.trigger;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;

public record UsingItemGroupCondition(HeldItemGroupCondition.Group group, HumanoidArm arm) implements TriggerCondition {

    private static final Codec<HumanoidArm> ARM_CODEC = Codec.STRING.comapFlatMap(
        name -> switch (name) {
            case "right" -> DataResult.success(HumanoidArm.RIGHT);
            case "left" -> DataResult.success(HumanoidArm.LEFT);
            default -> DataResult.error(() -> "Unknown arm: " + name + " (expected right or left)");
        },
        arm -> arm == HumanoidArm.RIGHT ? "right" : "left"
    );

    public static final MapCodec<UsingItemGroupCondition> MAP_CODEC = RecordCodecBuilder.mapCodec(
        instance -> instance.group(
            HeldItemGroupCondition.Group.CODEC.fieldOf("group").forGetter(UsingItemGroupCondition::group),
            ARM_CODEC.fieldOf("arm").forGetter(UsingItemGroupCondition::arm)
        ).apply(instance, UsingItemGroupCondition::new)
    );

    @Override
    public boolean test(final ServerPlayer player) {
        if (!player.isUsingItem() || !group.matches(player.getUseItem())) {
            return false;
        }
        HumanoidArm used = player.getUsedItemHand() == InteractionHand.MAIN_HAND
            ? player.getMainArm() : player.getMainArm().getOpposite();
        return used == arm;
    }

    @Override
    public MapCodec<? extends TriggerCondition> codec() {
        return MAP_CODEC;
    }
}
