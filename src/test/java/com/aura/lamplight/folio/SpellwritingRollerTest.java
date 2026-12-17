package com.aura.lamplight.folio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.aura.lamplight.folio.spell.MultiCastSpell;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.spell.SpellType;
import com.aura.lamplight.folio.spellwriting.SpellwritingRoller;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

public final class SpellwritingRollerTest {

    @Test
    void levelStaysInsideTheSpellsRange() {
        for (int max = 1; max <= 6; max++) {
            for (int cost = 1; cost <= SpellwritingRoller.MAX_COST; cost++) {
                for (float roll = 0.0F; roll < 1.0F; roll += 0.05F) {
                    int level = SpellwritingRoller.levelFor(max, cost, roll);
                    assertTrue(level >= 1 && level <= max, "max=" + max + " cost=" + cost + " roll=" + roll + " -> " + level);
                }
            }
        }
    }

    @Test
    void singleLevelSpellsAlwaysRollLevelOne() {
        assertEquals(1, SpellwritingRoller.levelFor(1, SpellwritingRoller.MAX_COST, 0.99F));
    }

    @Test
    void expensiveSlotsFloorAtTheUpperHalfOfTheRange() {
        assertEquals(3, SpellwritingRoller.levelFor(5, 30, 0.0F));
        assertEquals(5, SpellwritingRoller.levelFor(5, 30, 0.999F));
    }

    @Test
    void cheapSlotsRarelyRollHigh() {
        assertEquals(1, SpellwritingRoller.levelFor(5, 1, 0.0F));
        assertTrue(SpellwritingRoller.levelFor(5, 1, 0.5F) <= 3);
    }

    @Test
    void costsMatchTheVanillaFormula() {
        for (int seed = 0; seed < 200; seed++) {
            RandomSource random = RandomSource.create(seed);
            int first = SpellwritingRoller.cost(random, 0, 15);
            int second = SpellwritingRoller.cost(random, 1, 15);
            int third = SpellwritingRoller.cost(random, 2, 15);
            assertTrue(first >= 2 && first <= 10, "slot 1 cost " + first);
            assertTrue(second >= 6 && second <= 21, "slot 2 cost " + second);
            assertEquals(30, third);
        }
    }

    @Test
    void costsAreDeterministicForASeed() {
        RandomSource a = RandomSource.create(1234L);
        RandomSource b = RandomSource.create(1234L);
        for (int slot = 0; slot < 3; slot++) {
            assertEquals(SpellwritingRoller.cost(a, slot, 9), SpellwritingRoller.cost(b, slot, 9));
        }
    }

    @Test
    void multicastSpellsAreRollable() {
        Spell normal = normalSpell("test_normal", SpellSchool.ARCANE);
        Spell arcaneMulti = multicastSpell("test_arcane_multi", SpellSchool.ARCANE);
        Spell bloodMulti = multicastSpell("test_blood_multi", SpellSchool.BLOOD);
        assertEquals(SpellType.MULTICAST, arcaneMulti.type());

        List<List<Spell>> pools = SpellwritingRoller.poolsBySchool(List.of(normal, arcaneMulti, bloodMulti));

        assertEquals(2, pools.size(), "one pool per school");
        assertEquals(List.of(normal, arcaneMulti), pools.get(0));
        assertEquals(List.of(bloodMulti), pools.get(1), "a school with only multi-cast spells is still rollable");
    }

    @Test
    void noSpellsMeansNoPools() {
        assertTrue(SpellwritingRoller.poolsBySchool(List.of()).isEmpty());
    }

    private static Spell normalSpell(final String path, final SpellSchool school) {
        return new Spell(Identifier.fromNamespaceAndPath("lamplight", path), Component.literal(path), school) {
            @Override
            public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {}
        };
    }

    private static Spell multicastSpell(final String path, final SpellSchool school) {
        return new MultiCastSpell(
            Identifier.fromNamespaceAndPath("lamplight", path), Component.literal(path), school, 10, 100, false, 2, 60
        ) {
            @Override
            public void castAt(final ServerLevel level, final Player caster, final ItemStack sourceItem, final int castIndex) {}
        };
    }
}
