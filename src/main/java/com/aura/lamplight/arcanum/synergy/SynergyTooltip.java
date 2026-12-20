package com.aura.lamplight.arcanum.synergy;

import com.aura.lamplight.arcanum.synergy.Synergy.Part;
import com.aura.lamplight.arcanum.synergy.Synergy.Status;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public final class SynergyTooltip {
    private static final int REVEAL_AT = 2;

    private static BooleanSupplier altDown = () -> false;

    private SynergyTooltip() {}

    public static void setAltDownSupplier(BooleanSupplier supplier) {
        altDown = supplier;
    }

    public static @Nullable ChatFormatting nameTint(ItemStack stack, @Nullable Player player, Holder<Enchantment> holder) {
        for (Synergy synergy : Synergies.ALL) {
            if (!isVisible(synergy, stack, player)) continue;
            if (!synergy.evaluate(stack, player).complete()) continue;
            for (Part part : synergy.parts()) {
                if (holder.is(part.enchant())) return ChatFormatting.AQUA;
            }
        }
        return null;
    }

    public static boolean rendersHint(ItemStack stack, @Nullable Player player) {
        if (stack.isEmpty() || stack.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)) return false;
        if (com.aura.lamplight.arcanum.enchantment.ArcanumEnchantmentHelper.getSlotsForItem(stack).isEmpty()) return false;
        for (Synergy synergy : Synergies.ALL) {
            if (isVisible(synergy, stack, player)) return true;
        }
        return false;
    }

    public static void append(ItemStack stack, @Nullable Player player, List<Component> lines) {
        List<Synergy> shown = new ArrayList<>();
        for (Synergy synergy : Synergies.ALL) {
            if (isVisible(synergy, stack, player)) shown.add(synergy);
        }
        if (shown.isEmpty()) return;

        lines.add(Component.empty());
        if (!altDown.getAsBoolean()) {
            for (Synergy synergy : shown) {
                lines.add(headerLine(synergy));
            }
            lines.add(Component.translatable("tooltip.lamplight.synergy.hint").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }

        for (int i = 0; i < shown.size(); i++) {
            if (i > 0) lines.add(Component.empty());
            appendDetails(shown.get(i), stack, player, lines);
        }
    }

    private static boolean isVisible(Synergy synergy, ItemStack stack, @Nullable Player player) {
        return synergy.involves(stack) && synergy.evaluate(stack, player).present() >= REVEAL_AT;
    }

    private static Component headerLine(Synergy synergy) {
        return Component.translatable("tooltip.lamplight.synergy",
                        synergy.displayName().copy().withStyle(ChatFormatting.AQUA))
                .withStyle(ChatFormatting.GRAY);
    }

    private static void appendDetails(Synergy synergy, ItemStack stack, @Nullable Player player, List<Component> lines) {
        Status status = synergy.evaluate(stack, player);
        lines.add(headerLine(synergy));

        Synergy base = synergy.requires();
        if (base != null) {
            lines.add(requirementRow(base.displayName(), "tooltip.lamplight.synergy.is_synergy",
                    base.evaluate(stack, player).complete()));
        }
        for (Part part : synergy.parts()) {
            boolean present = part.wornBy(player) || part.providedBy(stack);
            String where = part.slot() == null ? null : "tooltip.lamplight.synergy.slot." + part.slot().getName();
            lines.add(requirementRow(part.displayName(), where, present));
        }

        if (status.complete() && !synergy.isSingleItem()) {
            lines.add(status.active()
                    ? Component.translatable("tooltip.lamplight.synergy.active").withStyle(ChatFormatting.AQUA)
                    : Component.translatable("tooltip.lamplight.synergy.equip").withStyle(ChatFormatting.GRAY));
        }

        lines.add(Component.empty());
        for (int i = 1; i <= synergy.howLines(); i++) {
            lines.add(Component.translatable("synergy.lamplight." + synergy.id() + ".how." + i)
                    .withStyle(ChatFormatting.GRAY));
        }

        if (synergy.effectLines() > 0) {
            lines.add(Component.empty());
            lines.add(Component.translatable("synergy.lamplight." + synergy.id() + ".when")
                    .withStyle(ChatFormatting.GRAY));
            for (int i = 1; i <= synergy.effectLines(); i++) {
                lines.add(Component.translatable("synergy.lamplight." + synergy.id() + ".fx." + i)
                        .withStyle(ChatFormatting.BLUE));
            }
        }
    }

    private static Component requirementRow(Component name, @Nullable String whereKey, boolean present) {
        MutableComponent row;
        if (present) {
            row = Component.literal("[").withStyle(ChatFormatting.GRAY)
                    .append(bookIcon())
                    .append(Component.literal("] ").withStyle(ChatFormatting.GRAY))
                    .append(name.copy().withStyle(ChatFormatting.AQUA));
        } else {
            row = Component.literal("[] ").withStyle(ChatFormatting.DARK_GRAY)
                    .append(name.copy().withStyle(ChatFormatting.DARK_GRAY));
        }
        if (whereKey != null) {
            row.append(Component.literal(" ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable(whereKey).withStyle(ChatFormatting.DARK_GRAY));
        }
        return row;
    }

    private static Component bookIcon() {
        return Component.literal("").withStyle(style -> style
                .withColor(ChatFormatting.WHITE)
                .withFont(new FontDescription.AtlasSprite(AtlasIds.ITEMS,
                        Identifier.withDefaultNamespace("item/enchanted_book"))));
    }
}
