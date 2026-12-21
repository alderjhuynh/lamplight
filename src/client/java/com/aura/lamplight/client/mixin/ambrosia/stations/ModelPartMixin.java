package com.aura.lamplight.client.mixin.ambrosia.stations;

import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityPoses;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.class)
abstract class ModelPartMixin {
   @Inject(method = "<init>(Ljava/util/List;Ljava/util/Map;)V", at = @At("RETURN"), require = 0)
   private void stations$name(List<Cube> cubes, Map<String, ModelPart> children, CallbackInfo ci) {
      EntityPoses.named(children);
   }
}
