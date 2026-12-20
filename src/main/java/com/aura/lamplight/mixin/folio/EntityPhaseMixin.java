package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.server.AstralState;
import com.aura.lamplight.folio.server.PhasewalkState;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityPhaseMixin {
    @Inject(method = "collide", at = @At("RETURN"), cancellable = true)
    private void lamplight$phase(final Vec3 movement, final CallbackInfoReturnable<Vec3> cir) {
        Entity self = (Entity) (Object) this;
        if (!PhasewalkState.isPhasing(self)) {
            return;
        }
        Level level = self.level();
        AABB box = self.getBoundingBox();
        double dy = movement.y;
        if (dy != 0.0D && !AstralState.isAstral(self)) {
            List<VoxelShape> colliders = level.getEntityCollisions(self, box.expandTowards(0.0D, dy, 0.0D));
            dy = Entity.collideBoundingBox(self, new Vec3(0.0D, dy, 0.0D), box, level, colliders).y;
        }
        Vec3 phased = new Vec3(movement.x, dy, movement.z);
        AABB destination = box.move(phased);
        if (PhasewalkState.touchesImpassable(level, destination) || !level.getWorldBorder().isWithinBounds(destination)) {
            return;
        }
        cir.setReturnValue(phased);
    }

    @Inject(method = "isInWall", at = @At("HEAD"), cancellable = true)
    private void lamplight$phaseNoSuffocation(final CallbackInfoReturnable<Boolean> cir) {
        if (PhasewalkState.isPhasing((Entity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
