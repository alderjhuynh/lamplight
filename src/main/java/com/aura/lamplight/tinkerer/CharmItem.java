package com.aura.lamplight.tinkerer;

import com.aura.lamplight.tinkerer.charm.CharmAttachments;
import com.aura.lamplight.tinkerer.charm.CharmDeckLayout;
import com.aura.lamplight.tinkerer.charm.CharmSlotAttributes;
import com.aura.lamplight.tinkerer.charm.ModDataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Map;

public class CharmItem extends Item {

	private final String slotType;

	public CharmItem(final String slotType, final Properties properties) {
		super(properties);
		this.slotType = slotType;
	}

	public String slotType() {
		return this.slotType;
	}

	/**
	 * Whether this item should receive the generic charm/inset tooltip block.
	 * Items that extend {@link CharmItem} for slot or equip behaviour but are not
	 * actual charms (for example spellbooks) override this to {@code false}.
	 */
	public boolean showsCharmTooltip() {
		return true;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.has(ModDataComponents.CHARM)) {
			return InteractionResult.PASS;
		}
		Identifier targetSlot = firstMatchingSlot(player, stack);
		if (targetSlot == null) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		ItemStack worn = CharmAttachments.charmIn(player, targetSlot);
		CharmAttachments.setCharm(player, targetSlot, stack.copyWithCount(1));
		if (!worn.isEmpty()) {
			player.addItem(worn);
		}
		stack.shrink(1);
		if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
			com.aura.lamplight.puppeteer.PlayerActionAnimations.play(serverPlayer, "charm_equip", hand);
		}
		level.playSound(null, player.blockPosition(), TinkererSounds.CHARM_EQUIP,
				SoundSource.PLAYERS, 1.0F, 1.0F);
		player.containerMenu.broadcastChanges();
		return InteractionResult.CONSUME;
	}

	protected Identifier firstMatchingSlot(final Player player, final ItemStack stack) {
		boolean clientSide = player.level().isClientSide();
		Map<String, Integer> capacities = clientSide
				? CharmDeckLayout.clientCapacities()
				: CharmSlotAttributes.capacities(player);
		Map<String, Integer> acquired = clientSide
				? CharmDeckLayout.clientAcquired()
				: CharmSlotAttributes.acquired(player);
		Identifier fallback = null;
		for (CharmDeckLayout.Well well : CharmDeckLayout.wells(player, capacities, acquired)) {
			if (!well.slug().equals(this.slotType)) {
				continue;
			}
			if (well.def() != null && !CharmAttachments.isUnlocked(player, well.def())) {
				continue;
			}
			if (CharmAttachments.charmIn(player, well.id()).isEmpty()) {
				return well.id();
			}
			if (fallback == null) {
				fallback = well.id();
			}
		}
		return fallback;
	}
}
