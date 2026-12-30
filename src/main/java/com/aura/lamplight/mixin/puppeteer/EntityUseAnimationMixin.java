package com.aura.lamplight.mixin.puppeteer;

import com.aura.lamplight.puppeteer.PlayerInteractionAnimations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class EntityUseAnimationMixin {
    @Unique private ItemStack puppeteer$held;
    @Unique private boolean puppeteer$leashed;
    @Unique private AbstractContainerMenu puppeteer$menu;

    @Inject(method = "interactOn", at = @At("HEAD"))
    private void puppeteer$rememberInteract(final Entity entity, final InteractionHand hand, final Vec3 location,
            final CallbackInfoReturnable<InteractionResult> cir) {
        Player self = (Player) (Object) this;
        this.puppeteer$held = self.getItemInHand(hand).copy();
        this.puppeteer$leashed = entity instanceof Leashable leashable && leashable.getLeashHolder() == self;
        this.puppeteer$menu = self.containerMenu;
    }

    @Inject(method = "interactOn", at = @At("RETURN"))
    private void puppeteer$animateInteract(final Entity entity, final InteractionHand hand, final Vec3 location,
            final CallbackInfoReturnable<InteractionResult> cir) {
        if ((Object) this instanceof ServerPlayer player && !player.isSpectator()
                && cir.getReturnValue().consumesAction()) {
            PlayerInteractionAnimations.entityUsed(player, entity, hand, this.puppeteer$held,
                    this.puppeteer$leashed, player.containerMenu != this.puppeteer$menu);
        }
    }
}
