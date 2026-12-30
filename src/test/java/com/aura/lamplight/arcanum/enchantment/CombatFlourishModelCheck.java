package com.aura.lamplight.arcanum.enchantment;

public final class CombatFlourishModelCheck {
    private static int checks = 0;

    public static void main(String[] args) {
        near(BlightModel.healingMultiplier(0), 1.0F, "no blight");
        near(BlightModel.healingMultiplier(1), 0.7F, "blight I");
        near(BlightModel.healingMultiplier(2), 0.5F, "blight II");
        near(BlightModel.healingMultiplier(20), 0.2F, "blight cap");

        Object boss = new Object();
        Object add = new Object();
        MeasureModel.State<Object> s = null;
        for (int i = 0; i < 8; i++) s = MeasureModel.hit(s, boss, i * 20L, true);
        check(s.stacks() == 5, "stack cap");
        near(MeasureModel.damageMultiplier(s, boss, 140, 1), 0.85F, "measure I");
        near(MeasureModel.damageMultiplier(s, boss, 140, 2), 0.80F, "measure II");
        near(MeasureModel.damageMultiplier(s, boss, 140, 3), 0.75F, "measure III");
        near(MeasureModel.damageMultiplier(s, add, 140, 3), 1.0F, "other attacker");
        near(MeasureModel.damageMultiplier(s, boss, 261, 3), 1.0F, "timed out");

        check(MeasureModel.hit(s, add, 140, true) == s, "sweep keeps primary target");
        check(MeasureModel.hit(s, add, 141, true).stacks() == 1, "switching resets");
        check(MeasureModel.hit(s, boss, 160, false).stacks() == 5, "spam adds nothing but keeps stacks");
        check(MeasureModel.hit(null, boss, 0, false).stacks() == 0, "spam never builds");
        check(MeasureModel.hit(s, boss, 261, true).stacks() == 1, "restarts after timeout");

        RallyModel.Result r = RallyModel.block(null, 20.0F, 0, 1);
        check(!r.rallied(), "rally needs more");
        check(!RallyModel.block(r.state(), 10.0F, 201, 1).rallied(), "charge decays");
        r = RallyModel.block(r.state(), 10.0F, 100, 1);
        check(r.rallied(), "rally at threshold");
        check(!RallyModel.block(r.state(), 100.0F, 399, 1).rallied(), "rally cooldown");
        check(RallyModel.block(r.state(), 30.0F, 400, 1).rallied(), "rally ready again");
        check(RallyModel.block(null, 18.0F, 0, 3).rallied(), "rally III");

        System.out.println("CombatFlourishModelCheck: " + checks + " checks passed");
    }

    private static void near(float actual, float expected, String name) {
        check(Math.abs(actual - expected) < 1.0E-5F, name + ": " + actual);
    }

    private static void check(boolean ok, String name) {
        checks++;
        if (!ok) throw new AssertionError(name);
    }
}
