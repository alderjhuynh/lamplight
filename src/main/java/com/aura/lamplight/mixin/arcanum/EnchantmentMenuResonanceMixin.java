package com.aura.lamplight.mixin.arcanum;

import com.aura.lamplight.arcanum.enchantment.OverlevelPermit;
import com.aura.lamplight.arcanum.enchantment.ResonanceRoller;
import com.aura.lamplight.arcanum.network.ArcanumPackets;
import com.aura.lamplight.folio.spellwriting.SpellwritingMenu;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuResonanceMixin extends AbstractContainerMenu {
    @Shadow @Final private Container enchantSlots;
    @Shadow @Final private ContainerLevelAccess access;
    @Shadow @Final private RandomSource random;
    @Shadow @Final private DataSlot enchantmentSeed;
    @Shadow @Final public int[] costs;
    @Shadow @Final public int[] enchantClue;
    @Shadow @Final public int[] levelClue;

    @Unique private ResonanceRoller.Result arcanum$result;
    @Unique private Player arcanum$owner;

    protected EnchantmentMenuResonanceMixin(MenuType<?> type, int containerId) {
        super(type, containerId);
    }

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("TAIL"))
    private void arcanum$captureOwner(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        this.arcanum$owner = inventory.player;
    }

    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void arcanum$resonantRefresh(Container container, CallbackInfo ci) {
        if (this instanceof SpellwritingMenu table && table.lamplight$isSpellwriting()) return;
        ci.cancel();
        if (container != this.enchantSlots) return;

        ItemStack item = container.getItem(0);
        if (item.isEmpty() || !item.isEnchantable()) {
            this.arcanum$result = null;
            for (int i = 0; i < 3; i++) {
                this.costs[i] = 0;
                this.enchantClue[i] = -1;
                this.levelClue[i] = -1;
            }
            return;
        }

        this.access.execute((level, pos) -> {
            if (!(level instanceof ServerLevel server)) return;
            ResonanceRoller.Result result = ResonanceRoller.refresh(server, pos, item, this.random,
                    this.enchantmentSeed.get(), this.costs, this.enchantClue, this.levelClue);
            this.arcanum$result = result;
            this.broadcastChanges();

            if (this.arcanum$owner instanceof ServerPlayer sp) {
                List<ArcanumPackets.ResonanceSyncPayload.OptionMeta> metas = new ArrayList<>(3);
                for (ResonanceRoller.Option o : result.options()) {
                    metas.add(new ArcanumPackets.ResonanceSyncPayload.OptionMeta(
                            o.meta().kind().ordinal(), o.meta().enchantId(), o.meta().copies()));
                }
                ServerPlayNetworking.send(sp, new ArcanumPackets.ResonanceSyncPayload(this.containerId,
                        result.enchantSeed(), result.pos(), result.disciplineShelves(), result.capstoneShelves(), metas));
            }
        });
    }
    @Inject(method = "getEnchantmentList", at = @At("HEAD"), cancellable = true)
    private void arcanum$useSnapshot(RegistryAccess registries, ItemStack stack, int slot, int cost,
                                     CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        if (this.arcanum$result != null && slot >= 0 && slot < this.arcanum$result.options().length) {
            cir.setReturnValue(new ArrayList<>(this.arcanum$result.options()[slot].instances()));
        }
    }

    @WrapMethod(method = "clickMenuButton")
    private boolean arcanum$permitOverlevel(Player player, int buttonId, Operation<Boolean> original) {
        if (this instanceof SpellwritingMenu table && table.lamplight$isSpellwriting()) {
            return original.call(player, buttonId);
        }
        if (this.arcanum$result != null && buttonId >= 0 && buttonId < this.arcanum$result.options().length) {
            this.arcanum$result.options()[buttonId].overlevel()
                    .ifPresent(inst -> OverlevelPermit.grant(inst.enchantment(), inst.level()));
        }
        try {
            return original.call(player, buttonId);
        } finally {
            OverlevelPermit.clear();
        }
    }
}
