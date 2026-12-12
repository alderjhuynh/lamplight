package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.skill.SkillManager;
import com.aura.lamplight.journeyman.xp.XpGovernor;
import com.aura.lamplight.journeyman.xp.XpSource;
import com.aura.lamplight.journeyman.xp.XpTable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TamableAnimal.class)
public abstract class TamableAnimalTameMixin {
	@Inject(method = "tame", at = @At("TAIL"))
	private void lamplight$tamingXp(final Player player, final CallbackInfo ci) {
		if (player instanceof ServerPlayer sp) {
			TamableAnimal self = (TamableAnimal) (Object) this;
			SkillManager.award(sp, XpSource.TAMING, XpGovernor.Kind.ACTION, "tame:" + BuiltInRegistries.ENTITY_TYPE.getKey(self.getType()),
				null, XpTable.TAME, 1.0);
		}
	}
}
