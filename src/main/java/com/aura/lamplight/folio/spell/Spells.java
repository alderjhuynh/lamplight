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

    public static final Spell DRAGONBLADE = register(new DragonbladeSpell());
    public static final Spell TELEPORT = register(new TeleportSpell());

    public static final Spell FIREBALL = register(new FireballSpell());
    public static final Spell RIFT = register(new RiftSpell());

    public static final Spell FLAME_STRIKE = register(new FlameStrikeSpell());

    public static final Spell GALEFIST = register(new GalefistSpell());

    public static final Spell SHIELD = register(new ShieldSpell());

    public static <T extends Spell> T register(final T spell) {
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
        IceSpells.init();
        LightningSpells.init();
        NatureSpells.init();
        ArcaneSpells.init();
        FlameSpells.init();
        WindSpells.init();
        HolySpells.init();
        BloodSpells.init();
        Folio.LOGGER.info("Registered {} spells for {}", BY_ID.size(), Folio.MOD_ID);
    }
}