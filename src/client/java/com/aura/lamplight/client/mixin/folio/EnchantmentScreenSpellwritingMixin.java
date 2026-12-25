package com.aura.lamplight.client.mixin.folio;

import com.aura.lamplight.folio.client.SpellwritingTabs;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.spellwriting.SpellwritingMenu;
import com.aura.lamplight.folio.spellwriting.SpellwritingModePayload;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenSpellwritingMixin extends AbstractContainerScreen<EnchantmentMenu> {
    protected EnchantmentScreenSpellwritingMixin(final EnchantmentMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title);
    }

    @Unique
    private boolean lamplight$spellwriting() {
        return this.menu instanceof SpellwritingMenu table && table.lamplight$isSpellwriting();
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void lamplight$clickTab(final MouseButtonEvent event, final boolean doubleClick,
                                    final CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != 0 || !(this.menu instanceof SpellwritingMenu table)) {
            return;
        }
        int action = SpellwritingTabs.hit(event.x(), event.y(), this.leftPos, this.topPos);
        if (action == SpellwritingTabs.ACTION_NONE) {
            return;
        }
        boolean wantSpellwriting = action == SpellwritingTabs.ACTION_SPELLWRITING;
        if (wantSpellwriting != table.lamplight$isSpellwriting()) {
            ClientPlayNetworking.send(new SpellwritingModePayload(wantSpellwriting));
        }
        cir.setReturnValue(true);
    }

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void lamplight$drawTabs(final GuiGraphicsExtractor gfx, final int mouseX, final int mouseY, final float delta,
                                    final CallbackInfo ci) {
        if (this.menu instanceof SpellwritingMenu table) {
            SpellwritingTabs.extract(gfx, this.font, this.leftPos, this.topPos, table.lamplight$isSpellwriting(), mouseX, mouseY);
        }
    }

    @Override
    protected void extractLabels(final GuiGraphicsExtractor graphics, final int xm, final int ym) {
        if (!this.lamplight$spellwriting()) {
            super.extractLabels(graphics, xm, ym);
            return;
        }
        graphics.text(this.font, Component.translatable("container.lamplight.spellwriting"), this.titleLabelX, this.titleLabelY,
            -12566464, false);
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -12566464, false);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setComponentTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V"))
    private void lamplight$skipEnchantClue(final GuiGraphicsExtractor graphics, final Font font, final List<Component> texts,
                                           final int mx, final int my, final Operation<Void> original) {
        if (!this.lamplight$spellwriting()) {
            original.call(graphics, font, texts, mx, my);
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void lamplight$spellClue(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a,
                                     final CallbackInfo ci) {
        if (!this.lamplight$spellwriting()) {
            return;
        }
        boolean infinite = this.minecraft.player.hasInfiniteMaterials();
        ItemStack currency = this.menu.getSlot(1).getItem();
        int shards = currency.is(Items.AMETHYST_SHARD) ? currency.getCount() : 0;

        for (int i = 0; i < 3; i++) {
            int minLevel = this.menu.costs[i];
            int school = this.menu.enchantClue[i];
            int level = this.menu.levelClue[i];
            if (minLevel <= 0 || school < 0 || school >= SpellSchool.values().length || level <= 0
                    || !this.isHovering(60, 14 + 19 * i, 108, 17, mouseX, mouseY)) {
                continue;
            }

            int cost = i + 1;
            List<Component> texts = new ArrayList<>();
            texts.add(Component.translatable("container.enchant.clue",
                Component.translatable("container.lamplight.spellwriting.clue",
                    SpellSchool.values()[school].displayName(), level)).withStyle(ChatFormatting.WHITE));
            if (!infinite) {
                texts.add(CommonComponents.EMPTY);
                if (this.minecraft.player.experienceLevel < minLevel) {
                    texts.add(Component.translatable("container.enchant.level.requirement", minLevel).withStyle(ChatFormatting.RED));
                } else {
                    MutableComponent shardCost = cost == 1
                        ? Component.translatable("container.lamplight.spellwriting.amethyst.one")
                        : Component.translatable("container.lamplight.spellwriting.amethyst.many", cost);
                    texts.add(shardCost.withStyle(shards >= cost ? ChatFormatting.GRAY : ChatFormatting.RED));
                    MutableComponent levelCost = cost == 1
                        ? Component.translatable("container.enchant.level.one")
                        : Component.translatable("container.enchant.level.many", cost);
                    texts.add(levelCost.withStyle(ChatFormatting.GRAY));
                }
            }
            graphics.setComponentTooltipForNextFrame(this.font, texts, mouseX, mouseY);
            break;
        }
    }
}
