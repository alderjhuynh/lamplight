package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.config.Config;
import java.util.function.Function;
import net.minecraft.client.model.animal.bee.BeeStingerModel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BeeStingerModel.class)
class BeeStingerModelMixin {
   @ModifyArg(
      method = "<init>",
      at = @At(value = "INVOKE", target = "net/minecraft/client/model/Model.<init>(Lnet/minecraft/client/model/geom/ModelPart;Ljava/util/function/Function;)V"),
      index = 1
   )
   private static Function<Identifier, RenderType> init(Function<Identifier, RenderType> renderType) {
      return Config.CLIENT.getPlayerConfig().isPlayerTransparencyEnabled() ? RenderTypes::armorTranslucent : renderType;
   }
}
