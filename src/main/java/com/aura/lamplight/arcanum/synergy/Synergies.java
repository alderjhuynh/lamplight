package com.aura.lamplight.arcanum.synergy;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.synergy.Synergy.Part;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;

public final class Synergies {
    private Synergies() {}

    public static final Synergy BELLOWS = new Synergy("bellows",
            List.of(
                    Part.onItem(Enchantments.MULTISHOT),
                    Part.onItem(ArcanumEnchantments.SHRAPNEL)),
            null, 2, 3);

    public static final Synergy GUNSLINGER = new Synergy("gunslinger",
            List.of(
                    Part.onItem(Enchantments.QUICK_CHARGE),
                    Part.onItem(ArcanumEnchantments.REPEATER)),
            null, 2, 3);

    public static final Synergy WAVEDASH = new Synergy("wavedash",
            List.of(
                    Part.worn(ArcanumEnchantments.AERODYNAMICS, EquipmentSlot.CHEST),
                    Part.worn(ArcanumEnchantments.DASH, EquipmentSlot.LEGS)),
            null, 2, 1);

    public static final Synergy FLOWSTATE = new Synergy("flowstate",
            List.of(Part.worn(ArcanumEnchantments.DOUBLE_JUMP, EquipmentSlot.FEET)),
            WAVEDASH, 3, 4);

    public static final Synergy GRUDGE = new Synergy("grudge",
            List.of(
                    Part.onItem(ArcanumEnchantments.STORED_BLOW),
                    Part.onItem(ArcanumEnchantments.PARAPET)),
            null, 1, 2);

    public static final List<Synergy> ALL = List.of(BELLOWS, GUNSLINGER, WAVEDASH, FLOWSTATE, GRUDGE);
}
