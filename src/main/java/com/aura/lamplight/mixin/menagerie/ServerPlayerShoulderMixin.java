package com.aura.lamplight.mixin.menagerie;

import com.aura.lamplight.menagerie.crow.CrowShoulderData;
import com.aura.lamplight.menagerie.registry.MenagerieEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerShoulderMixin {
    @Inject(method = "setShoulderEntityLeft", at = @At("TAIL"))
    private void menagerie$syncCrowLeft(CompoundTag tag, CallbackInfo ci) {
        CrowShoulderData data = (CrowShoulderData) this;
        data.menagerie$setCrowOnLeftShoulder(isCrowTag(tag));
        data.menagerie$setCrowOnLeftShoulderBaby(isBabyCrowTag(tag));
    }

    @Inject(method = "setShoulderEntityRight", at = @At("TAIL"))
    private void menagerie$syncCrowRight(CompoundTag tag, CallbackInfo ci) {
        CrowShoulderData data = (CrowShoulderData) this;
        data.menagerie$setCrowOnRightShoulder(isCrowTag(tag));
        data.menagerie$setCrowOnRightShoulderBaby(isBabyCrowTag(tag));
    }

    @Unique
    private static boolean isCrowTag(CompoundTag tag) {
        if (tag.isEmpty()) {
            return false;
        }
        return tag.read("id", EntityType.CODEC).orElse(null) == MenagerieEntities.CROW;
    }

    @Unique
    private static boolean isBabyCrowTag(CompoundTag tag) {
        return isCrowTag(tag) && tag.getIntOr("Age", 0) < 0;
    }
}
