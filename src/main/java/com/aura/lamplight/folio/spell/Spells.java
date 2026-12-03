package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class Spells {
    private Spells() {}

    private static final Map<Identifier, Spell> BY_ID = new LinkedHashMap<>();

    // arcane
    public static final Spell DRAGONBLADE = register(new DragonbladeSpell());
    public static final Spell TELEPORT = register(new TeleportSpell());

    // `ice
    public static final Spell FROST_BOLT = register(new FrostBoltSpell());

    // flame
    public static final Spell FIREBALL = register(new FireballSpell());
    public static final Spell FLAME_STRIKE = register(new FlameStrikeSpell());

    // uhhh whatever
    public static final Spell GRAVITY_WELL = register(new GravityWellSpell());

    // wind
    public static final Spell GALEFIST = register(new GalefistSpell());

    // holy
    public static final Spell HOLY_BOLT = register(new HolyBoltSpell());
    public static final Spell BLESSING = register(new BlessingSpell());
    public static final Spell SHIELD = register(new ShieldSpell());

    private static Spell register(final Spell spell) {
        Spell previous = BY_ID.putIfAbsent(spell.id(), spell);
        if (previous != null) {
            throw new IllegalStateException("Duplicate spell id: " + spell.id());
        }
        return spell;
    }

    public static @Nullable Spell byId(final Identifier id) {
        return BY_ID.get(id);
    }

    public static Collection<Spell> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    public static void initialize() {
        Folio.LOGGER.info("Registered {} spells for {}", BY_ID.size(), Folio.MOD_ID);
    }
}