package com.aura.lamplight.arcanum.synergy;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.equipment.Equippable;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class Synergy {

    public record Part(ResourceKey<Enchantment> enchant, @Nullable EquipmentSlot slot, List<EquipmentSlot> altSlots) {
        public Part(ResourceKey<Enchantment> enchant, @Nullable EquipmentSlot slot) {
            this(enchant, slot, List.of());
        }

        public static Part worn(ResourceKey<Enchantment> enchant, EquipmentSlot slot) {
            return new Part(enchant, slot);
        }

        public static Part wornAny(ResourceKey<Enchantment> enchant, EquipmentSlot primary, EquipmentSlot... others) {
            return new Part(enchant, primary, List.of(others));
        }

        public static Part onItem(ResourceKey<Enchantment> enchant) {
            return new Part(enchant, null);
        }

        public Component displayName() {
            return Component.translatable(enchant.identifier().toLanguageKey("enchantment"));
        }

        private boolean acceptsSlot(EquipmentSlot candidate) {
            return candidate == slot || altSlots.contains(candidate);
        }

        boolean wornBy(@Nullable Player player) {
            if (slot == null || player == null) return false;
            if (ArcanumEnchantmentHelper.hasEnchantmentOnStack(player.getItemBySlot(slot), enchant)) return true;
            for (EquipmentSlot alt : altSlots) {
                if (ArcanumEnchantmentHelper.hasEnchantmentOnStack(player.getItemBySlot(alt), enchant)) return true;
            }
            return false;
        }

        boolean providedBy(ItemStack hovered) {
            if (!ArcanumEnchantmentHelper.hasEnchantmentOnStack(hovered, enchant)) return false;
            if (slot == null) return true;
            Equippable equippable = hovered.get(DataComponents.EQUIPPABLE);
            return switch (slot) {
                case HEAD, CHEST, LEGS, FEET -> equippable != null && acceptsSlot(equippable.slot());
                default -> equippable == null;
            };
        }
    }

    private final String id;
    private final List<Part> parts;
    private final @Nullable Synergy requires;
    private final int howLines;
    private final int effectLines;

    Synergy(String id, List<Part> parts, @Nullable Synergy requires, int howLines, int effectLines) {
        this.id = id;
        this.parts = parts;
        this.requires = requires;
        this.howLines = howLines;
        this.effectLines = effectLines;
    }

    public String id() { return id; }
    public List<Part> parts() { return parts; }
    public @Nullable Synergy requires() { return requires; }
    public int howLines() { return howLines; }
    public int effectLines() { return effectLines; }

    public Component displayName() {
        return Component.translatable("synergy.lamplight." + id);
    }

    public boolean involves(ItemStack stack) {
        for (Part part : parts) {
            if (part.providedBy(stack)) return true;
        }
        return requires != null && requires.involves(stack);
    }

    public boolean isSingleItem() {
        return !parts.isEmpty() && parts.getFirst().slot() == null;
    }

    public record Status(int present, boolean complete, boolean active) {
        public static final Status NONE = new Status(0, false, false);
    }

    public Status evaluate(ItemStack hovered, @Nullable Player player) {
        int present = 0;
        boolean complete = true;
        boolean active = true;
        for (Part part : parts) {
            boolean worn = part.wornBy(player);
            boolean here = part.providedBy(hovered);
            if (worn || here) present++; else complete = false;
            if (!(isSingleItem() ? here : worn)) active = false;
        }
        if (requires != null) {
            Status base = requires.evaluate(hovered, player);
            if (base.complete()) present++; else complete = false;
            if (!base.active()) active = false;
        }
        return new Status(present, complete, active);
    }
}
