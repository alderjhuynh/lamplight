package com.aura.lamplight.mixin.journeyman;

import com.aura.lamplight.journeyman.gear.MobDropGear;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
public abstract class MobDropGearMixin {
	@ModifyVariable(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;",
		at = @At("HEAD"), argsOnly = true)
	private ItemStack lamplight$prepareDeathDrop(final ItemStack stack, final ServerLevel level, final ItemStack original, final Vec3 offset) {
		if ((Object) this instanceof Mob mob && mob.isDeadOrDying()) {
			MobDropGear.prepare(stack, mob.getRandom());
		}
		return stack;
	}
}
