package com.aura.lamplight.puppeteer.trigger;

import com.aura.lamplight.puppeteer.KitchenAnimations;
import com.aura.lamplight.puppeteer.MovementPoseState;
import com.aura.lamplight.wayfarer.waystone.WaystoneChanneling;
import com.aura.lamplight.folio.effect.Frozen;
import com.aura.lamplight.arcanum.server.StunHandler;
import com.aura.lamplight.arcanum.server.JetServerHandler;
import com.aura.lamplight.arcanum.server.SkimHandler;
import com.aura.lamplight.arcanum.server.WallRunHandler;
import com.aura.lamplight.arcanum.server.FlowGlideHandler;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;

public record PlayerFlagCondition(Flag flag, boolean match) implements TriggerCondition {

    public static final MapCodec<PlayerFlagCondition> MAP_CODEC = RecordCodecBuilder.mapCodec(
        instance -> instance.group(
            Flag.CODEC.fieldOf("flag").forGetter(PlayerFlagCondition::flag),
            Codec.BOOL.optionalFieldOf("match", true).forGetter(PlayerFlagCondition::match)
        ).apply(instance, PlayerFlagCondition::new)
    );

    @Override
    public boolean test(final ServerPlayer player) {
        return flag.test(player) == match;
    }

    @Override
    public MapCodec<? extends TriggerCondition> codec() {
        return MAP_CODEC;
    }

    public enum Flag {
        SPRINTING("sprinting", p -> p.isSprinting()),
        SNEAKING("sneaking", p -> p.isShiftKeyDown() || p.isCrouching()),
        SWIMMING("swimming", p -> p.isSwimming()),
        ON_GROUND("on_ground", p -> p.onGround()),
        IN_WATER("in_water", p -> p.isInWater()),
        SUBMERGED("submerged", p -> p.isUnderWater()),
        FALL_FLYING("fall_flying", p -> p.isFallFlying()),
        CLIMBING("climbing", p -> p.onClimbable()),
        USING_ITEM("using_item", p -> p.isUsingItem()),
        USING_MAIN_HAND("using_main_hand", p -> p.isUsingItem() && p.getUsedItemHand() == InteractionHand.MAIN_HAND),
        USING_OFF_HAND("using_off_hand", p -> p.isUsingItem() && p.getUsedItemHand() == InteractionHand.OFF_HAND),
        PASSENGER("passenger", p -> p.isPassenger()),
        CRAWLING("crawling", p -> !p.isInWater() && p.isVisuallySwimming()),
        FLYING("flying", p -> p.getAbilities().flying),
        FLOW_GLIDING("flow_gliding", p -> FlowGlideHandler.isActivelyGliding(p)),
        ROWING("rowing", p -> paddling(p, 0) && paddling(p, 1)),
        ROWING_LEFT("rowing_left", p -> paddling(p, 0) && !paddling(p, 1)),
        ROWING_RIGHT("rowing_right", p -> paddling(p, 1) && !paddling(p, 0)),
        CHARGING_MOUNT_JUMP("charging_mount_jump",
            p -> p.getVehicle() instanceof PlayerRideableJumping && p.getLastClientInput().jump()),
        SLEEPING("sleeping", p -> p.isSleeping()),
        WALL_RUNNING_LEFT("wall_running_left", p -> WallRunHandler.isRunning(p) && wallOnSide(p, true)),
        WALL_RUNNING_RIGHT("wall_running_right", p -> WallRunHandler.isRunning(p) && !wallOnSide(p, true)),
        SKIMMING("skimming", p -> SkimHandler.isSkimming(p)),
        JET_GLIDING("jet_gliding", p -> JetServerHandler.isGliding(p)),
        SLIDING("sliding", p -> MovementPoseState.isSliding(p)),
        WAVE_DASHING("wave_dashing", p -> MovementPoseState.isWaveDashing(p)),
        WALL_KICKING("wall_kicking", p -> MovementPoseState.isWallKicking(p)),
        STUNNED("stunned", p -> StunHandler.isStunned(p) && !Frozen.is(p)),
        FROZEN("frozen", p -> Frozen.is(p)),
        STIRRING("stirring", p -> KitchenAnimations.isStirring(p)),
        CHANNELING("channeling", p -> WaystoneChanneling.isChanneling(p));

        private static boolean wallOnSide(final ServerPlayer player, final boolean left) {
            double yaw = Math.toRadians(player.getYRot());
            double sign = left ? 0.6 : -0.6;
            return !player.level().noCollision(player,
                player.getBoundingBox().move(Math.cos(yaw) * sign, 0.0, Math.sin(yaw) * sign));
        }

        private static boolean paddling(final ServerPlayer player, final int side) {
            return player.getVehicle() instanceof AbstractBoat boat && boat.getControllingPassenger() == player
                && boat.getPaddleState(side);
        }

        public static final Codec<Flag> CODEC = Codec.STRING.comapFlatMap(
            name -> {
                for (Flag flag : values()) {
                    if (flag.id.equals(name)) {
                        return DataResult.success(flag);
                    }
                }
                return DataResult.error(() -> "Unknown player flag: " + name);
            },
            flag -> flag.id
        );

        private final String id;
        private final Predicate<ServerPlayer> test;

        Flag(final String id, final Predicate<ServerPlayer> test) {
            this.id = id;
            this.test = test;
        }

        boolean test(final ServerPlayer player) {
            return test.test(player);
        }
    }
}
