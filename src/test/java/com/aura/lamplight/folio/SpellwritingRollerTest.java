package com.aura.lamplight.folio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.aura.lamplight.folio.spellwriting.SpellwritingRoller;
import net.minecraft.util.RandomSource;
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
}
