package com.aura.lamplight.client.mixin.arcanum;

import com.aura.lamplight.arcanum.client.ResonanceClientState;
import com.aura.lamplight.arcanum.network.ArcanumPackets.ResonanceSyncPayload;
import com.aura.lamplight.folio.spellwriting.SpellwritingMenu;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenResonanceMixin extends AbstractContainerScreen<EnchantmentMenu> {
    protected EnchantmentScreenResonanceMixin(EnchantmentMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setComponentTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V"))
    private void arcanum$resonanceLine(GuiGraphicsExtractor graphics, Font font, List<Component> texts, int mx, int my,
                                       Operation<Void> original) {
        boolean spellwriting = arcanum$spellwriting();
        int slot = arcanum$hoveredSlot(mx, my);
        if (!spellwriting && slot >= 0 && this.menu.levelClue[slot] >= 0) {
            Optional<Holder.Reference<Enchantment>> clue = this.minecraft.level.registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT).get(this.menu.enchantClue[slot]);
            if (clue.isPresent()) {
                Component description = Component.translatable(
                                clue.get().key().identifier().toLanguageKey("enchantment") + ".desc")
                        .withStyle(ChatFormatting.DARK_GRAY);
                texts = new ArrayList<>(texts);
                texts.add(1, description);
            }
        }
        ResonanceSyncPayload sync = spellwriting ? null
                : ResonanceClientState.forMenu(this.menu.containerId, this.menu.getEnchantmentSeed());
        if (sync != null && slot >= 0 && slot < sync.options().size()) {
            Component line = arcanum$line(sync.options().get(slot), slot);
            if (line != null) {
                texts = new ArrayList<>(texts);
                texts.add(1, line);
            }
        }
        original.call(graphics, font, texts, mx, my);
    }

    private int arcanum$hoveredSlot(int mouseX, int mouseY) {
        for (int i = 0; i < 3; i++) {
            if (this.isHovering(60, 14 + 19 * i, 108, 17, mouseX, mouseY)) return i;
        }
        return -1;
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void arcanum$tableLine(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        ResonanceSyncPayload sync = arcanum$spellwriting() ? null
                : ResonanceClientState.forMenu(this.menu.containerId, this.menu.getEnchantmentSeed());
        if (sync == null || sync.disciplineShelves() + sync.capstoneShelves() == 0) return;
        if (!this.isHovering(14, 14, 38, 31, mouseX, mouseY)) return;
        graphics.setComponentTooltipForNextFrame(this.font, List.of(
                Component.translatable("lamplight.resonance.table", sync.disciplineShelves(), sync.capstoneShelves())
                        .withStyle(ChatFormatting.DARK_GRAY)), mouseX, mouseY);
    }

    private boolean arcanum$spellwriting() {
        return this.menu instanceof SpellwritingMenu table && table.lamplight$isSpellwriting();
    }

    private Component arcanum$line(ResonanceSyncPayload.OptionMeta meta, int slot) {
        if (meta.kind() == 0) return null;
        if (meta.kind() == 4) return Component.translatable("lamplight.resonance.grand").withStyle(ChatFormatting.DARK_GRAY);

        Optional<Holder.Reference<Enchantment>> clue = this.minecraft.level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).get(this.menu.enchantClue[slot]);
        if (clue.isEmpty() || !clue.get().key().identifier().toString().equals(meta.enchantId())) return null;

        String key = switch (meta.kind()) {
            case 2 -> "lamplight.resonance.heightened";
            case 3 -> "lamplight.resonance.overflowing";
            default -> "lamplight.resonance.attuned";
        };
        return Component.translatable(key, clue.get().value().description(), meta.copies()).withStyle(ChatFormatting.DARK_GRAY);
    }
}
