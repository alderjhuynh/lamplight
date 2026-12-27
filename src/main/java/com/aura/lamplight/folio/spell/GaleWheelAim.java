package com.aura.lamplight.folio.spell;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public record GaleWheelAim(Vec3 center, Vec3 axis) {

    public static GaleWheelAim of(final Player caster, final float partialTick) {
        Vec3 axis = SpellAim.direction(caster, partialTick).normalize();
        Vec3 eye = caster.getEyePosition(partialTick).add(0.0D, -GaleWheelGeometry.DROP, 0.0D);
        Vec3 center = eye.add(axis.scale(GaleWheelGeometry.REACH));
        BlockHitResult wall = caster.level().clip(new ClipContext(
            eye, center.add(axis.scale(GaleWheelGeometry.WALL_GAP)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (wall.getType() != HitResult.Type.MISS) {
            double open = Math.max(0.4D, wall.getLocation().distanceTo(eye) - GaleWheelGeometry.WALL_GAP);
            center = eye.add(axis.scale(Math.min(GaleWheelGeometry.REACH, open)));
        }
        return new GaleWheelAim(center, axis);
    }
}
