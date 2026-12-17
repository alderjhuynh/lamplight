package com.aura.lamplight.folio.client;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.spell.Spell;
import com.aura.lamplight.folio.spell.SpellSchool;
import com.aura.lamplight.folio.spell.Spells;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class SpellbookHud implements HudElement {
    private static final int ICON = 16;
    private static final int SELECTED_ICON = 18;
    private static final int GAP = 2;
    private static final int TEXTURE_SIZE = 16;

    private static final int BARS_LEFT = 91;
    private static final int ARMOR_CLEARANCE = 2;

    private static final Map<SpellSchool, Identifier> COLOR = new EnumMap<>(SpellSchool.class);
    private static final Map<SpellSchool, Identifier> GRAY = new EnumMap<>(SpellSchool.class);

    static {
        for (SpellSchool school : SpellSchool.values()) {
            COLOR.put(school, Folio.id("textures/item/" + school.id() + "_scroll.png"));
            GRAY.put(school, Folio.id("textures/gui/spellbook_hud/" + school.id() + "_scroll_gray.png"));
        }
    }

    private record Entry(Identifier id, Spell spell, boolean selected) {}

    @Override
    public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || player.isSpectator() || !SpellbookClientState.hasSpellbook()) {
            return;
        }

        List<Identifier> ids = SpellbookClientState.spells();
        int selectedIndex = SpellbookClientState.selected();
        List<Entry> entries = new ArrayList<>(ids.size());
        for (int i = 0; i < ids.size(); i++) {
            Spell spell = Spells.byId(ids.get(i));
            if (spell != null) {
                entries.add(new Entry(ids.get(i), spell, i == selectedIndex));
            }
        }
        if (entries.isEmpty()) {
            return;
        }

        int centerY = rowBottom(g, minecraft, player) - SELECTED_ICON / 2;
        int x = g.guiWidth() / 2 - BARS_LEFT;
        for (Entry entry : entries) {
            int size = entry.selected() ? SELECTED_ICON : ICON;
            int y = centerY - size / 2;
            Identifier texture = (entry.selected() ? COLOR : GRAY).get(entry.spell().school());
            g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F,
                size, size, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
            SpellCooldownOverlay.draw(g, entry.id(), x, y, size);
            x += size + GAP;
        }
    }

    private static int rowBottom(final GuiGraphicsExtractor g, final Minecraft minecraft, final LocalPlayer player) {
        if (minecraft.gameMode == null || !minecraft.gameMode.canHurtPlayer()) {
            return g.guiHeight() - 22 - ARMOR_CLEARANCE;
        }
        float maxHealth = Math.max((float) player.getAttributeValue(Attributes.MAX_HEALTH), Mth.ceil(player.getHealth()));
        int absorption = Mth.ceil(player.getAbsorptionAmount());
        int healthRows = Mth.ceil((maxHealth + absorption) / 2.0F / 10.0F);
        int healthRowHeight = Math.max(10 - (healthRows - 2), 3);
        int armorY = g.guiHeight() - 39 - (healthRows - 1) * healthRowHeight - 10;
        return armorY - ARMOR_CLEARANCE;
    }
}
