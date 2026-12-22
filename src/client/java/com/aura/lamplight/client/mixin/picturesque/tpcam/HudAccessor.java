package com.aura.lamplight.client.mixin.picturesque.tpcam;

import net.minecraft.client.gui.Hud;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Hud.class)
public interface HudAccessor {
   @Invoker
   boolean invokeCanRenderCrosshairForSpectator(HitResult var1);
}
