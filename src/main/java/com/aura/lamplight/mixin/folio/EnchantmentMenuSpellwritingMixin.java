package com.aura.lamplight.mixin.folio;

import com.aura.lamplight.folio.spellwriting.SpellwritingInputSlot;
import com.aura.lamplight.folio.spellwriting.SpellwritingMenu;
import com.aura.lamplight.folio.spellwriting.SpellwritingRoller;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives the enchanting table a second mode, "spellwriting", that turns a blank scroll into a random spell scroll.
 *
 * <p>It reuses the enchanting menu's own plumbing: slot 0 holds the item (a blank scroll in this mode), slot 1 holds
 * lapis, {@code costs} are the three required levels, and {@code enchantClue}/{@code levelClue} carry the hint shown when
 * hovering a button. In spellwriting mode those clue arrays hold (school ordinal, spell level) instead of
 * (enchantment id, enchantment level); the client screen mixin knows to read them that way.
 *
 * <p>Low priority number so these cancellable head injections win against the resonance mixin if both would act.
 * (The resonance mixin also steps aside while spellwriting, so correctness doesn't depend on the ordering.)
 */
@Mixin(value = EnchantmentMenu.class, priority = 500)
public abstract class EnchantmentMenuSpellwritingMixin extends AbstractContainerMenu implements SpellwritingMenu {
    @Shadow @Final private Container enchantSlots;
    @Shadow @Final private ContainerLevelAccess access;
    @Shadow @Final private RandomSource random;
    @Shadow @Final private DataSlot enchantmentSeed;
    @Shadow @Final public int[] costs;
    @Shadow @Final public int[] enchantClue;
    @Shadow @Final public int[] levelClue;

    @Unique private DataSlot lamplight$mode;
    @Unique private Player lamplight$owner;

    protected EnchantmentMenuSpellwritingMixin(final MenuType<?> type, final int containerId) {
        super(type, containerId);
    }

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("TAIL"))
    private void lamplight$initSpellwriting(final int containerId, final Inventory inventory, final ContainerLevelAccess access,
                                            final CallbackInfo ci) {
        this.lamplight$owner = inventory.player;
        this.lamplight$mode = this.addDataSlot(DataSlot.standalone());

        Slot vanilla = this.slots.get(0);
        Slot replacement = new SpellwritingInputSlot(this, this.enchantSlots, 0, vanilla.x, vanilla.y);
        replacement.index = vanilla.index;
        this.slots.set(0, replacement);
    }

    @Override
    public boolean lamplight$isSpellwriting() {
        return this.lamplight$mode != null && this.lamplight$mode.get() == 1;
    }

    @Override
    public void lamplight$setSpellwriting(final boolean spellwriting) {
        if (this.lamplight$mode == null || this.lamplight$isSpellwriting() == spellwriting) {
            return;
        }
        this.lamplight$mode.set(spellwriting ? 1 : 0);

        // Anything that can't sit in the slot in the new mode goes back to the player rather than getting stuck.
        ItemStack input = this.enchantSlots.getItem(0);
        if (spellwriting && !input.isEmpty() && !SpellwritingRoller.isBlankScroll(input)) {
            this.enchantSlots.setItem(0, ItemStack.EMPTY);
            this.lamplight$owner.getInventory().placeItemBackInInventory(input);
        }
        this.slotsChanged(this.enchantSlots);
        this.broadcastChanges();
    }

    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void lamplight$spellwritingRefresh(final Container container, final CallbackInfo ci) {
        if (!this.lamplight$isSpellwriting()) {
            return;
        }
        ci.cancel();
        if (container != this.enchantSlots) {
            return;
        }

        ItemStack input = container.getItem(0);
        if (!SpellwritingRoller.isBlankScroll(input)) {
            for (int i = 0; i < 3; i++) {
                this.costs[i] = 0;
                this.enchantClue[i] = -1;
                this.levelClue[i] = -1;
            }
            return;
        }

        this.access.execute((level, pos) -> {
            int shelves = SpellwritingRoller.countShelves(level, pos);
            int seed = this.enchantmentSeed.get();

            this.random.setSeed(seed);
            for (int i = 0; i < 3; i++) {
                this.costs[i] = SpellwritingRoller.cost(this.random, i, shelves);
                this.enchantClue[i] = -1;
                this.levelClue[i] = -1;
                if (this.costs[i] < i + 1) {
                    this.costs[i] = 0;
                }
            }
            for (int i = 0; i < 3; i++) {
                if (this.costs[i] > 0) {
                    SpellwritingRoller.Roll roll = SpellwritingRoller.roll(seed, i, this.costs[i]);
                    if (roll != null) {
                        this.enchantClue[i] = roll.spell().school().ordinal();
                        this.levelClue[i] = roll.level();
                    }
                }
            }
            this.broadcastChanges();
        });
    }

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void lamplight$spellwritingClick(final Player player, final int buttonId, final CallbackInfoReturnable<Boolean> cir) {
        if (this.lamplight$isSpellwriting()) {
            cir.setReturnValue(this.lamplight$write(player, buttonId));
        }
    }

    /**
     * Same gating as vanilla enchanting: button N costs N+1 lapis and N+1 levels, and the player needs at least
     * {@code costs[N]} levels. On the client the {@code access} is NULL so only the checks run (the server does the work).
     */
    @Unique
    private boolean lamplight$write(final Player player, final int buttonId) {
        if (buttonId < 0 || buttonId >= this.costs.length) {
            return false;
        }
        ItemStack scroll = this.enchantSlots.getItem(0);
        ItemStack currency = this.enchantSlots.getItem(1);
        int tier = buttonId + 1;
        boolean infinite = player.hasInfiniteMaterials();

        if ((currency.isEmpty() || currency.getCount() < tier) && !infinite) {
            return false;
        }
        if (this.costs[buttonId] <= 0 || !SpellwritingRoller.isBlankScroll(scroll)
                || ((player.experienceLevel < tier || player.experienceLevel < this.costs[buttonId]) && !infinite)) {
            return false;
        }

        this.access.execute((level, pos) -> {
            SpellwritingRoller.Roll roll = SpellwritingRoller.roll(this.enchantmentSeed.get(), buttonId, this.costs[buttonId]);
            if (roll == null) {
                return;
            }
            ItemStack written = SpellwritingRoller.write(roll);
            if (written.isEmpty()) {
                return;
            }

            // Routed through the player so Journeyman's enchant XP and enchant cost reduction apply, and the seed rerolls.
            player.onEnchantmentPerformed(scroll, tier);
            this.enchantSlots.setItem(0, written);

            currency.consume(tier, player);
            if (currency.isEmpty()) {
                this.enchantSlots.setItem(1, ItemStack.EMPTY);
            }

            this.enchantSlots.setChanged();
            this.enchantmentSeed.set(player.getEnchantmentSeed());
            this.slotsChanged(this.enchantSlots);
            level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F,
                    level.getRandom().nextFloat() * 0.1F + 0.9F);
        });
        return true;
    }
}
