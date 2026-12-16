package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.client.fx.EntityFxClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** While a spell outline is on screen, style the entity outline target with the sketch-line post chain. */
@Mixin(LevelRenderer.class)
public abstract class SketchOutlineChainMixin {
    @ModifyArg(method = "render", index = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/ShaderManager;getPostChain(Lnet/minecraft/resources/Identifier;Ljava/util/Set;)Lnet/minecraft/client/renderer/PostChain;"))
    private Identifier lamplight$sketchOutlineChain(final Identifier id) {
        if (id.equals(Identifier.withDefaultNamespace("entity_outline")) && EntityFxClient.sketchOutlineActive()) {
            return Folio.id("sketch_outline");
        }
        return id;
    }
}
