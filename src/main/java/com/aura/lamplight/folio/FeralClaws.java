package com.aura.lamplight.folio;

import com.aura.lamplight.folio.server.TimedBuffs;
import com.aura.lamplight.folio.spell.FeralClawsSpell;
import com.aura.lamplight.folio.spell.NatureSpells;
import java.util.function.ToIntFunction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public final class FeralClaws {
    private FeralClaws() {}

    private static ToIntFunction<Player> clientLevel = player -> 0;

    public static void setClientLevel(final ToIntFunction<Player> lookup) {
        clientLevel = lookup;
    }

    public static int level(final Player player) {
        if (player instanceof ServerPlayer) {
            return TimedBuffs.level(player, NatureSpells.FERAL_CLAWS);
        }
        return player.level().isClientSide() ? clientLevel.applyAsInt(player) : 0;
    }

    public static boolean active(final Player player) {
        return level(player) > 0;
    }

    public static double attackDamage(final Player player) {
        return withClaws(player, Attributes.ATTACK_DAMAGE, FeralClawsSpell.damage(level(player)));
    }

    public static double attackSpeed(final Player player) {
        return withClaws(player, Attributes.ATTACK_SPEED, FeralClawsSpell.attackSpeed(level(player)));
    }

    private static double withClaws(final Player player, final Holder<Attribute> attribute, final double claws) {
        AttributeInstance real = player.getAttribute(attribute);
        if (real == null) {
            return claws;
        }
        AttributeInstance copy = new AttributeInstance(attribute, ignored -> {});
        copy.replaceFrom(real);
        player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (held, modifier) -> {
            if (held.equals(attribute)) {
                copy.removeModifier(modifier.id());
            }
        });
        copy.addOrUpdateTransientModifier(new AttributeModifier(
            Folio.id("feral_claws"), claws - copy.getBaseValue(), AttributeModifier.Operation.ADD_VALUE));
        return copy.getValue();
    }
}
