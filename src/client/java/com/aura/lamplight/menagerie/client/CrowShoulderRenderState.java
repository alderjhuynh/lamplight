package com.aura.lamplight.menagerie.client;

public interface CrowShoulderRenderState {
    boolean menagerie$hasCrowOnLeftShoulder();

    boolean menagerie$hasCrowOnRightShoulder();

    boolean menagerie$isCrowOnLeftShoulderBaby();

    boolean menagerie$isCrowOnRightShoulderBaby();

    void menagerie$setCrowOnLeftShoulder(boolean present);

    void menagerie$setCrowOnRightShoulder(boolean present);

    void menagerie$setCrowOnLeftShoulderBaby(boolean baby);

    void menagerie$setCrowOnRightShoulderBaby(boolean baby);
}
