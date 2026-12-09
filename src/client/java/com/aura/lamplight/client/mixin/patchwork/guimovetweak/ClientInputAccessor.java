package com.aura.lamplight.client.mixin.patchwork.guimovetweak;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientInput.class)
public interface ClientInputAccessor {
    @Accessor("keyPresses")
    Input patchwork$getKeyPresses();

    @Accessor("keyPresses")
    void patchwork$setKeyPresses(Input input);

    @Accessor("moveVector")
    Vec2 patchwork$getMoveVector();

    @Accessor("moveVector")
    void patchwork$setMoveVector(Vec2 moveVector);
}
