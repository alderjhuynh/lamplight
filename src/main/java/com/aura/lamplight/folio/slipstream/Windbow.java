package com.aura.lamplight.folio.slipstream;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Rules both sides agree on for when a wind bow can be drawn. */
public final class Windbow {
    private Windbow() {}

    public static boolean handsFree(final Player player) {
        ItemStack off = player.getOffhandItem();
        return player.getMainHandItem().isEmpty() && (off.isEmpty() || off.is(ItemTags.ARROWS));
    }

    /** The arrow a bow would pick: offhand first, then the inventory. Creative always has one. */
    public static ItemStack ammo(final Player player) {
        return player.getProjectile(new ItemStack(Items.BOW));
    }

    public static boolean canDraw(final Player player) {
        return player.isAlive() && !player.isSpectator() && handsFree(player) && !ammo(player).isEmpty();
    }
}
