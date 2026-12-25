package com.aura.lamplight.puppeteer.trigger;

import com.aura.lamplight.puppeteer.PlayerAnimationTracker;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;

public record LastJumpLegCondition(boolean left) implements TriggerCondition {
    private static final Codec<Boolean> LEG_CODEC = Codec.STRING.comapFlatMap(
        name -> switch (name) {
            case "left" -> DataResult.success(true);
            case "right" -> DataResult.success(false);
            default -> DataResult.error(() -> "Unknown leg: " + name + " (expected left or right)");
        },
        left -> left ? "left" : "right"
    );

    public static final MapCodec<LastJumpLegCondition> MAP_CODEC = RecordCodecBuilder.mapCodec(
        instance -> instance.group(
            LEG_CODEC.fieldOf("leg").forGetter(LastJumpLegCondition::left)
        ).apply(instance, LastJumpLegCondition::new)
    );

    @Override
    public boolean test(final ServerPlayer player) {
        return PlayerAnimationTracker.lastJumpLedLeft(player) == left;
    }

    @Override
    public MapCodec<? extends TriggerCondition> codec() {
        return MAP_CODEC;
    }
}
