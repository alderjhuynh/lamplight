package com.aura.lamplight.patchwork.mousetweak;

public final class Conf {
    private static final boolean rmbTweak = true;
    private static final boolean lmbTweakWithItem = true;
    private static final boolean lmbTweakWithoutItem = true;

    public static boolean rmbTweakEnabled() {
        return rmbTweak;
    }

    public static boolean lmbTweakWithItemEnabled() {
        return lmbTweakWithItem;
    }

    public static boolean lmbTweakWithoutItemEnabled() {
        return lmbTweakWithoutItem;
    }
}
