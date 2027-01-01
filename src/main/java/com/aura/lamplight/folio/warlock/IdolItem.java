package com.aura.lamplight.folio.warlock;

import com.aura.lamplight.folio.item.SpellbookItem;
import com.aura.lamplight.folio.item.SpellbookTier;
import com.aura.lamplight.folio.spell.Spell;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public class IdolItem extends SpellbookItem {
    private static final SpellbookTier BASE =
        new SpellbookTier(WarlockRules.SPELL_SLOTS, 0.0D, 0.0D, 0.0D, 0.0D, null, 0.0D, 0.0D);

    public IdolItem(final Item.Properties properties) {
        super(BASE, properties);
    }

    @Override
    public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
        if (player instanceof ServerPlayer server) {
            return Communion.start(server) ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(final ItemStack stack, final Item.TooltipContext context, final TooltipDisplay display,
                                final Consumer<Component> builder, final TooltipFlag flag) {
        IdolInfo info = stack.get(WarlockItems.IDOL_INFO);
        if (info == null) {
            builder.accept(Component.translatable("tooltip.lamplight.tarnished_idol").withStyle(ChatFormatting.GRAY));
            return;
        }
        int rank = WarlockRules.rank(info.devotion());
        builder.accept(God.name(info.god()).copy().withColor(God.color(info.god())));
        builder.accept(Component.translatable("tooltip.lamplight.idol.rank",
            Component.translatable("rank.lamplight.warlock." + rank)).withStyle(ChatFormatting.GRAY));
        int next = WarlockRules.nextThreshold(rank);
        builder.accept((next < 0
            ? Component.translatable("tooltip.lamplight.idol.devotion_max", info.devotion())
            : Component.translatable("tooltip.lamplight.idol.devotion", info.devotion(), next))
            .withStyle(ChatFormatting.DARK_GREEN));
        for (int i = 0; i < getSpells(stack).size(); i++) {
            Spell spell = spellAt(stack, i);
            if (spell != null) {
                builder.accept(Component.translatable(i == getSelected(stack)
                        ? "tooltip.lamplight.spellbook.selected" : "tooltip.lamplight.spellbook.page", spell.name())
                    .withStyle(i == getSelected(stack) ? ChatFormatting.BLUE : ChatFormatting.GRAY));
            }
        }
    }
}
