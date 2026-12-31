package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.attribute.FolioAttributes;
import com.aura.lamplight.folio.entity.FireballEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;

public final class SpellPower {
    private SpellPower() {}

    public static float apply(final LivingEntity victim, final DamageSource source, final float amount) {
        if (!(source.getEntity() instanceof Player caster) || caster == victim || !isSpell(source)) {
            return amount;
        }
        AttributeInstance power = caster.getAttribute(
            BuiltInRegistries.ATTRIBUTE.wrapAsHolder(FolioAttributes.SPELL_DAMAGE));
        float scaled = power == null ? amount : (float) (amount * power.getValue());
        return scaled * SpellbookBonuses.schoolPower(caster, SpellbookBonuses.schoolOf(source));
    }

    private static boolean isSpell(final DamageSource source) {
        if (source.getDirectEntity() instanceof FireballEntity) {
            return true;
        }
        if (source.is(DamageTypes.INDIRECT_MAGIC) && source.getDirectEntity() == source.getEntity()) {
            return true;
        }
        return source.typeHolder().unwrapKey()
            .map(key -> key.identifier().getNamespace().equals("lamplight")
                && key.identifier().getPath().startsWith("folio_"))
            .orElse(false);
    }
}
