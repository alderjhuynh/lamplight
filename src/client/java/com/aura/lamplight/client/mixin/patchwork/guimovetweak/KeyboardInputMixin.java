package com.aura.lamplight.client.mixin.patchwork.guimovetweak;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void patchwork$moveWhileGuiOpen(CallbackInfo ci) {

        Minecraft client = Minecraft.getInstance();
        Screen screen = client.gui.screen();
        if (screen == null) {
            return;
        }

        // TODO: add basically every screen where you can type things cus this fucks it up... or migrate to serverside which would probably be easier
        boolean earlyReturn = screen instanceof ChatScreen;

        Window window = client.getWindow();
        Options options = client.options;

        boolean forward = !earlyReturn && patchwork$isPhysicallyDown(options.keyUp, window);
        boolean backward = !earlyReturn && patchwork$isPhysicallyDown(options.keyDown, window);
        boolean left = !earlyReturn && patchwork$isPhysicallyDown(options.keyLeft, window);
        boolean right =!earlyReturn &&  patchwork$isPhysicallyDown(options.keyRight, window);
        boolean jump = !earlyReturn && patchwork$isPhysicallyDown(options.keyJump, window);
        boolean sprint = !earlyReturn && patchwork$isPhysicallyDown(options.keySprint, window);

        ClientInputAccessor accessor = (ClientInputAccessor) this;
        boolean shift = accessor.patchwork$getKeyPresses().shift();

        accessor.patchwork$setKeyPresses(new Input(forward, backward, left, right, jump, shift, sprint));

        float forwardImpulse = patchwork$calculateImpulse(forward, backward);
        float leftImpulse = patchwork$calculateImpulse(left, right);
       accessor.patchwork$setMoveVector(new Vec2(leftImpulse, forwardImpulse).normalized());

        ci.cancel();
    }

    private static float patchwork$calculateImpulse(boolean positive, boolean negative) {
        if (positive == negative) {
            return 0.0f;
        }

        return positive ? 1.0f : -1.0f;
    }

    private static boolean patchwork$isPhysicallyDown(KeyMapping keyMapping, Window window) {
        if (keyMapping.isUnbound()) {
            return false;
        }

        InputConstants.Key boundKey = ((KeyMappingAccessor) keyMapping).patchwork$getKey();
        if (boundKey.getType() != InputConstants.Type.KEYSYM) {
            return false;
        }

        return InputConstants.isKeyDown(window, boundKey.getValue());
    }
}