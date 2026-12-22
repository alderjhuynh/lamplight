package com.aura.lamplight.client.mixin.picturesque.tpcam;

import com.aura.lamplight.picturesque.tpcam.client.Tpcam;
import com.aura.lamplight.picturesque.tpcam.client.renderer.rendertype.TpcamRenderTypes;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin extends LivingEntityRenderer<LivingEntity, LivingEntityRenderState, EntityModel<LivingEntityRenderState>> {
   private AvatarRendererMixin(Context context, EntityModel<LivingEntityRenderState> model, float shadow) {
      super(context, model, shadow);
   }

   protected @Nullable RenderType getRenderType(@NonNull LivingEntityRenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
      Tpcam instance = Tpcam.getInstance();
      return instance.getCameraEntityRenderer().isEntityTransparentPlayer(state)
         ? TpcamRenderTypes.entityTranslucentItemTarget(this.getTextureLocation(state))
         : super.getRenderType(state, isBodyVisible, forceTransparent, appearGlowing);
   }
}
