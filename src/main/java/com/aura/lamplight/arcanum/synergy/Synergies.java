package com.aura.lamplight.arcanum.synergy;

import com.aura.lamplight.arcanum.enchantment.ArcanumEnchantments;
import com.aura.lamplight.arcanum.synergy.Synergy.Part;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.List;

public final class Synergies {
    private Synergies() {}

    public static final Synergy BACKDRAFT = new Synergy("backdraft",
            List.of(
                    Part.worn(ArcanumEnchantments.FLAME_WALKER, EquipmentSlot.FEET),
                    Part.worn(ArcanumEnchantments.QUAKE, EquipmentSlot.FEET)),
            null, 2, 3);

    public static final Synergy BELLOWS = new Synergy("bellows",
            List.of(
                    Part.onItem(Enchantments.MULTISHOT),
                    Part.onItem(ArcanumEnchantments.SHRAPNEL)),
            null, 2, 4);

    public static final Synergy BLACKOUT = new Synergy("blackout",
            List.of(
                    Part.onItem(ArcanumEnchantments.HEADHUNTER),
                    Part.onItem(ArcanumEnchantments.SMOKE_VEIL)),
            null, 2, 3);

    public static final Synergy FLICKER = new Synergy("flicker",
            List.of(
                    Part.onItem(ArcanumEnchantments.QUICKDRAW),
                    Part.onItem(ArcanumEnchantments.FEINT)),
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

    public static final Synergy WALLRUN = new Synergy("wallrun",
            List.of(
                    Part.worn(ArcanumEnchantments.DASH, EquipmentSlot.LEGS),
                    Part.wornAny(ArcanumEnchantments.WALL_KICK, EquipmentSlot.LEGS, EquipmentSlot.FEET)),
            null, 3, 4);

    public static final Synergy SKIM = new Synergy("skim",
            List.of(
                    Part.worn(ArcanumEnchantments.DOUBLE_JUMP, EquipmentSlot.FEET),
                    Part.wornAny(ArcanumEnchantments.CURRENT, EquipmentSlot.FEET, EquipmentSlot.LEGS)),
            null, 3, 4);

    public static final Synergy AMBUSH = new Synergy("ambush",
            List.of(
                    Part.worn(ArcanumEnchantments.BACKSTAB, EquipmentSlot.MAINHAND),
                    Part.wornAny(ArcanumEnchantments.STALKER, EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.FEET)),
            null, 2, 4);

    public static final Synergy GRUDGE = new Synergy("grudge",
            List.of(
                    Part.onItem(ArcanumEnchantments.STORED_BLOW),
                    Part.onItem(ArcanumEnchantments.PARAPET)),
            null, 1, 2);

    public static final Synergy FOUNDRY = new Synergy("foundry",
            List.of(
                    Part.onItem(ArcanumEnchantments.LODE),
                    Part.onItem(ArcanumEnchantments.KILN_HANDS)),
            null, 2, 3);

    public static final Synergy LONG_LINE = new Synergy("long_line",
            List.of(
                    Part.onItem(ArcanumEnchantments.LONGCAST),
                    Part.onItem(ArcanumEnchantments.BARBED)),
            null, 2, 2);

    public static final Synergy RIPCORD = new Synergy("ripcord",
            List.of(
                    Part.onItem(ArcanumEnchantments.TETHER),
                    Part.onItem(ArcanumEnchantments.BUZZSAW)),
            null, 2, 3);

    public static final Synergy THROUGH_GUARD = new Synergy("through_guard",
            List.of(
                    Part.onItem(ArcanumEnchantments.FLECHE),
                    Part.onItem(ArcanumEnchantments.DISARM)),
            null, 2, 2);

    public static final List<Synergy> ALL = List.of(BACKDRAFT, BELLOWS, BLACKOUT, FLICKER,
            GUNSLINGER, WAVEDASH, FLOWSTATE, WALLRUN, SKIM, AMBUSH, GRUDGE, FOUNDRY, LONG_LINE, RIPCORD, THROUGH_GUARD);
}
