package com.aura.lamplight.mixin.apostasy;

import com.aura.lamplight.apostasy.GodAudience;
import com.aura.lamplight.apostasy.NullDimension;
import java.util.UUID;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public class PrivateItemEntityMixin {
	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void apostasy$noStealing(Player player, CallbackInfo ci) {
		ItemEntity self = (ItemEntity) (Object) this;
		if (!NullDimension.is(self)) {
			UUID thrower = NullDimension.privateOwner(self);
			if (thrower != null && !thrower.equals(player.getUUID())
				&& (GodAudience.isIn(thrower) || GodAudience.isIn(player))) {
				ci.cancel();
			}
			return;
		}
		UUID owner = NullDimension.privateOwner(self);
		if (owner != null && !owner.equals(player.getUUID())) {
			ci.cancel();
		}
	}
}
