package com.aura.lamplight.folio.spell;

import com.aura.lamplight.folio.Folio;
import com.aura.lamplight.folio.effect.DamageEffectHooks;
import com.aura.lamplight.folio.effect.FolioEffects;
import com.aura.lamplight.folio.effect.ProjectileBlockers;
import com.aura.lamplight.folio.effect.SchoolEffects;
import com.aura.lamplight.folio.effect.SchoolStatus;
import com.aura.lamplight.folio.fx.Fx;
import com.aura.lamplight.folio.fx.SpellOutline;
import com.aura.lamplight.folio.fx.FxSprite;
import com.aura.lamplight.folio.fx.HullFx;
import com.aura.lamplight.folio.server.SpellCombat;
import com.aura.lamplight.folio.server.SpellKit;
import com.aura.lamplight.folio.server.TimedBuffs;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

public final class ArcaneSpells {
    private ArcaneSpells() {}

    public static final Spell HEX_MARK = Spells.register(new HexMark());
    public static final Spell ECHO_EDGE = Spells.register(new EchoEdge());
    public static final Spell WAYMARK = Spells.register(new Waymark());
    public static final Spell NULLIFY = Spells.register(new Nullify());
    public static final Spell RECALL = Spells.register(new Recall());
    public static final Spell PHASEWALK = Spells.register(new PhasewalkSpell());
    public static final Spell ASTRAL_PROJECTION = Spells.register(new AstralProjectionSpell());
    public static final Spell SEVERING_STEP = Spells.register(new SeveringStepSpell());

    public static void init() {
    }

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    public static void registerHooks() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register(ArcaneSpells::afterDamage);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            MARKS.remove(handler.getPlayer().getUUID());
            NULLIFY_ACTIVE.remove(handler.getPlayer().getUUID());
        });
        ProjectileBlockers.register(Nullify::tryBlock);
        PhasewalkSpell.registerHooks();
        com.aura.lamplight.folio.server.AstralHandler.registerHooks();
    }

    private static Vec3 center(final LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    public static final class HexMark extends Spell {
        public HexMark() {
            super(Folio.id("hex_mark"), Component.translatable("spell.lamplight.hex_mark"),
                SpellSchool.ARCANE, 18, 0, 20 * 10, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SIGIL; }
        @Override public TargetProfile targeting(final int level) { return TargetProfile.harm(32.0D); }
        static int stacks(final int level) { return tier(level, 2, 2, 3, 3, 4); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            int spellLevel = levelOf(sourceItem);
            LivingEntity target = SpellTargeting.resolve(level, caster, targeting(spellLevel));
            if (target == null) {
                SpellKit.fail(caster, "hex_mark.no_target");
                return;
            }
            Fx fx = Fx.on(level);
            Vec3 from = caster.getEyePosition().add(SpellAim.direction(caster, 1.0F).scale(0.8D)).add(0.0D, -0.3D, 0.0D);
            Vec3 to = center(target);
            fx.line(from, to, 0.35D, Fx.Palette.ARCANE.primary(), 0.35F, 8);
            fx.beam(FxSprite.BEAM_SOFT, from, to, Fx.Palette.ARCANE.highlight(), 0.25F, 6);
            fx.flash(from, Fx.Palette.ARCANE.highlight(), 1.3F, 4);

            SchoolEffects.grant(SchoolStatus.VOID, target, caster, stacks(spellLevel));
            Vec3 head = target.position().add(0.0D, target.getBbHeight() + 0.8D, 0.0D);
            fx.burst(to, Fx.Palette.ARCANE.primary(), 1.2F);
            fx.glyph(FxSprite.GLYPH_ARCANE, target.position().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.6F, 24);
            fx.shockwave(target.position().add(0.0D, 0.1D, 0.0D), Fx.Palette.ARCANE.deep(), 2.5F);
            HullFx.cube(level, head, 0.45F, 0xFFFFFF, 0xB66DFF, 26, 18.0F);
            SpellKit.sound(level, to, SoundEvents.ENCHANTMENT_TABLE_USE, 1.2F, 0.6F);
            SpellKit.sound(level, to, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 0.7F);
            SpellKit.sound(level, from, SoundEvents.EVOKER_CAST_SPELL, 0.8F, 1.4F);

            int[] age = {0};
            SpellKit.every(8, () -> {
                if (!target.isAlive() || !target.hasEffect(FolioEffects.VOID) || age[0]++ > 20 * 40 / 8) {
                    return false;
                }
                Vec3 h = target.position().add(0.0D, target.getBbHeight() + 0.7D, 0.0D);
                fx.glyph(FxSprite.GLYPH_ARCANE, h, UP, Fx.Palette.ARCANE.primary(), 0.55F, 12);
                fx.sprite(FxSprite.SPARKLE, h.add(0.0D, 0.15D, 0.0D), Fx.Palette.ARCANE.highlight(), 0.3F, 10, Vec3.ZERO, 0.0F);
                return true;
            });
        }
    }

    private static void afterDamage(final LivingEntity entity, final DamageSource source, final float base, final float taken, final boolean blocked) {
        if (taken <= 0.0F || !(entity.level() instanceof ServerLevel level)
            || !(source.getEntity() instanceof ServerPlayer player) || !DamageEffectHooks.isMelee(source)
            || !TimedBuffs.active(player, ECHO_EDGE)) {
            return;
        }
        int spellLevel = TimedBuffs.level(player, ECHO_EDGE);
        float echo = taken * EchoEdge.share(spellLevel);
        Fx fx = Fx.on(level);
        Vec3 view = player.getViewVector(1.0F);
        fx.slash(FxSprite.SLASH, center(entity), view, (float) (level.getRandom().nextDouble() * Math.PI), Fx.Palette.ARCANE.primary(), 0.8F, 6);
        fx.sparks(center(entity), 4, 0.15D, Fx.Palette.ARCANE.highlight(), 0.08F, 8);
        SpellKit.later(10, () -> {
            if (!entity.isAlive() || !player.isAlive()) {
                return;
            }
            Vec3 c = center(entity);
            SpellCombat.damage(level, player, entity, SpellSchool.ARCANE, echo, 0);
            fx.slash(FxSprite.SLASH, c, view, (float) (level.getRandom().nextDouble() * Math.PI), Fx.Palette.ARCANE.highlight(), 3.4F, 9);
            fx.slash(FxSprite.SLASH, c, view, 0.5F, Fx.Palette.ARCANE.primary(), 2.4F, 11);
            fx.sparks(c, 6, 0.2D, Fx.Palette.ARCANE.primary(), 0.1F, 10);
            fx.flash(c, Fx.Palette.ARCANE.highlight(), 2.2F, 4);
            fx.burst(c, Fx.Palette.ARCANE.primary(), 1.1F);
            fx.ring(FxSprite.RING_THIN, c, view, Fx.Palette.ARCANE.highlight(), 2.2F, 8);
            fx.slash(FxSprite.SLASH, c, view, (float) (Math.PI * 0.5D), Fx.Palette.ARCANE.deep(), 3.0F, 10);
            fx.glyph(FxSprite.GLYPH_ARCANE, entity.position().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.0F, 10);
            SpellKit.sound(level, c, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 0.6F);
            SpellKit.sound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.6F);
        });
    }

    public static final class EchoEdge extends Spell {
        public EchoEdge() {
            super(Folio.id("echo_edge"), Component.translatable("spell.lamplight.echo_edge"),
                SpellSchool.ARCANE, 24, 0, 20 * 24, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SLASH; }
        static int duration(final int level) { return tier(level, 20 * 8, 20 * 10, 20 * 12, 20 * 15, 20 * 20); }
        static float share(final int level) { return (float) tierD(level, 0.40, 0.50, 0.60, 0.70, 0.85); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            if (!(caster instanceof ServerPlayer player)) {
                return;
            }
            int spellLevel = levelOf(sourceItem);
            Fx fx = Fx.on(level);
            Vec3 mid = player.position().add(0.0D, 1.0D, 0.0D);
            fx.flash(mid, Fx.Palette.ARCANE.highlight(), 3.5F, 6);
            fx.glyph(FxSprite.GLYPH_ARCANE, player.position().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.7F, 24);
            fx.ring(FxSprite.RING_THIN, player.position().add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.ARCANE.highlight(), 3.0F, 10);
            SpellKit.sound(level, player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.2F);
            SpellKit.sound(level, player, SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 1.3F);
            TimedBuffs.start(player, this, spellLevel, duration(spellLevel), true, new TimedBuffs.Listener() {
                @Override
                public void onTick(final ServerPlayer p, final TimedBuffs.Buff buff) {
                    if (p.tickCount % 4 == 0) {
                        Vec3 side = p.getViewVector(1.0F).cross(UP).normalize().scale(0.45D);
                        Vec3 at = p.position().add(0.0D, 1.0D, 0.0D).add(side).add(p.getViewVector(1.0F).scale(0.4D));
                        fx.sprite(FxSprite.SPARKLE, at, Fx.Palette.ARCANE.primary(), 0.22F, 9, new Vec3(0.0D, 0.02D, 0.0D), 0.0F);
                    }
                }

                @Override
                public void onEnd(final ServerPlayer p, final TimedBuffs.Buff buff, final boolean expired) {
                    fx.burst(p.position().add(0.0D, 1.0D, 0.0D), Fx.Palette.ARCANE.primary(), 0.6F);
                }
            });
        }
    }

    private record Mark(ResourceKey<Level> dimension, Vec3 pos, float yaw, long expires) {}

    private static final Map<UUID, Mark> MARKS = new HashMap<>();

    public static final class Waymark extends MultiCastSpell {
        public Waymark() {
            super(Folio.id("waymark"), Component.translatable("spell.lamplight.waymark"),
                SpellSchool.ARCANE, 16, 20 * 18, true, 2, 20 * 60);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.SIGIL; }
        static int lifetime(final int level) { return tier(level, 20 * 20, 20 * 30, 20 * 40, 20 * 50, 20 * 60); }

        @Override
        public void castAt(final ServerLevel level, final Player caster, final ItemStack source, final int index) {
            int spellLevel = levelOf(source);
            Fx fx = Fx.on(level);
            if (index == 0) {
                Vec3 pos = caster.position();
                Mark mark = new Mark(level.dimension(), pos, caster.getYRot(), level.getGameTime() + lifetime(spellLevel));
                MARKS.put(caster.getUUID(), mark);
                fx.glyph(FxSprite.GLYPH_ARCANE, pos.add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.6F, 30);
                fx.burst(pos.add(0.0D, 0.5D, 0.0D), Fx.Palette.ARCANE.primary(), 1.0F);
                fx.shockwave(pos.add(0.0D, 0.1D, 0.0D), Fx.Palette.ARCANE.deep(), 2.5F);
                HullFx.pillar(level, pos, 5.0F, 0.12F, 0xFFFFFF, 0xB66DFF, 20, 12.0F);
                SpellKit.sound(level, pos, SoundEvents.ENCHANTMENT_TABLE_USE, 1.2F, 0.8F);
                SpellKit.sound(level, pos, SoundEvents.AMETHYST_BLOCK_PLACE, 1.4F, 0.6F);
                UUID owner = caster.getUUID();
                SpellKit.every(10, () -> {
                    Mark m = MARKS.get(owner);
                    if (m != mark || level.getGameTime() > mark.expires()) {
                        if (m == mark) {
                            MARKS.remove(owner);
                        }
                        return false;
                    }
                    fx.glyph(FxSprite.GLYPH_ARCANE, mark.pos().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.2F, 14);
                    fx.column(mark.pos(), 2.5D, 0.3D, Fx.Palette.ARCANE.primary(), 3);
                    return true;
                });
                return;
            }
            Mark mark = MARKS.get(caster.getUUID());
            if (mark == null || level.getGameTime() > mark.expires() || mark.dimension() != level.dimension()) {
                MARKS.remove(caster.getUUID());
                SpellKit.fail(caster, "waymark.no_mark");
                return;
            }
            Vec3 from = caster.position();
            fx.burst(from.add(0.0D, 1.0D, 0.0D), Fx.Palette.ARCANE.primary(), 1.4F);
            fx.glyph(FxSprite.GLYPH_ARCANE, from.add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.8F, 14);
            HullFx.pillar(level, from, 3.5F, 0.35F, 0xFFFFFF, 0xB66DFF, 10, 30.0F);
            SpellKit.sound(level, from, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.5F);
            if (!caster.randomTeleport(mark.pos().x, mark.pos().y, mark.pos().z, false)) {
                SpellKit.fail(caster, "waymark.blocked");
                return;
            }
            MARKS.remove(caster.getUUID());
            Vec3 to = caster.position();
            fx.burst(to.add(0.0D, 1.0D, 0.0D), Fx.Palette.ARCANE.highlight(), 1.6F);
            fx.shockwave(to.add(0.0D, 0.1D, 0.0D), Fx.Palette.ARCANE.primary(), 3.5F);
            fx.glyph(FxSprite.GLYPH_ARCANE, to.add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 2.0F, 18);
            HullFx.pillar(level, to, 4.0F, 0.4F, 0xFFFFFF, 0xB66DFF, 12, -30.0F);
            SpellKit.sound(level, to, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.8F);
            SpellKit.sound(level, to, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.3F, 1.5F);
        }
    }

    private static final Map<UUID, ServerPlayer> NULLIFY_ACTIVE = new HashMap<>();

    public static final class Nullify extends Spell {
        private static final net.minecraft.resources.Identifier NULLIFY_OUTLINE = Folio.id("nullify");

        public Nullify() {
            super(Folio.id("nullify"), Component.translatable("spell.lamplight.nullify"),
                SpellSchool.ARCANE, 20, 0, 20 * 18, true);
        }

        @Override public int maxLevel() { return 5; }
        @Override public int defaultLevel() { return 3; }
        @Override public CastPose pose() { return CastPose.GUARD; }
        static int window(final int level) { return tier(level, 50, 70, 90, 110, 150); }
        static int voidStacks(final int level) { return tier(level, 2, 3, 3, 4, 5); }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            if (!(caster instanceof ServerPlayer player)) {
                return;
            }
            int spellLevel = levelOf(sourceItem);
            NULLIFY_ACTIVE.put(player.getUUID(), player);
            Fx fx = Fx.on(level);
            fx.flash(player.position().add(0.0D, 1.0D, 0.0D), Fx.Palette.ARCANE.highlight(), 3.0F, 5);
            fx.ring(FxSprite.RING_RUNIC, player.position().add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.8F, 12);
            SpellKit.sound(level, player, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.8F);
            SpellKit.sound(level, player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 0.6F);
            TimedBuffs.start(player, this, spellLevel, window(spellLevel), true, new TimedBuffs.Listener() {
                @Override
                public void onTick(final ServerPlayer p, final TimedBuffs.Buff buff) {
                    SpellOutline.apply(p, NULLIFY_OUTLINE, Fx.Palette.ARCANE.primary() & 0xFFFFFF, 10);
                    if (p.tickCount % 20 == 0) {
                        fx.glyph(FxSprite.RING_RUNIC, p.position().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.6F, 24);
                        fx.ring(FxSprite.RING_SOFT, p.position().add(0.0D, 1.0D, 0.0D), UP, Fx.Palette.ARCANE.deep(), 2.8F, 20);
                    }
                    if (p.tickCount % 4 == 0) {
                        fx.glow(p.position().add(Fx.randomDirection(level.getRandom()).scale(1.4D)).add(0.0D, 1.0D, 0.0D),
                            Fx.Palette.ARCANE.highlight(), 0.2F, 8, Vec3.ZERO);
                    }
                    if (p.tickCount % 2 == 0) {
                        double a = p.tickCount * 0.35D;
                        for (int i = 0; i < 3; i++) {
                            double b = a + i * Math.PI * 2.0D / 3.0D;
                            Vec3 at = p.position().add(Math.cos(b) * 1.1D, 0.3D + Math.sin(a * 0.5D + i) * 0.4D + 0.5D, Math.sin(b) * 1.1D);
                            fx.glow(at, Fx.Palette.ARCANE.primary(), 0.25F, 5, Vec3.ZERO);
                        }
                    }
                }

                @Override
                public void onEnd(final ServerPlayer p, final TimedBuffs.Buff buff, final boolean expired) {
                    NULLIFY_ACTIVE.remove(p.getUUID());
                    SpellOutline.remove(p, NULLIFY_OUTLINE);
                    if (expired) {
                        fx.ring(FxSprite.RING_SOFT, p.position().add(0.0D, 0.1D, 0.0D), UP, Fx.Palette.ARCANE.deep(), 1.8F, 8);
                    }
                }
            });
        }

        static boolean tryBlock(final Projectile projectile) {
            if (NULLIFY_ACTIVE.isEmpty() || !(projectile.level() instanceof ServerLevel level)) {
                return false;
            }
            for (ServerPlayer player : NULLIFY_ACTIVE.values()) {
                if (player.level() != level || !player.isAlive()
                    || !player.getBoundingBox().inflate(1.4D).intersects(projectile.getBoundingBox())) {
                    continue;
                }
                Entity owner = projectile.getOwner();
                if (owner == player || (owner instanceof LivingEntity living && SpellCombat.isFriendly(player, living))) {
                    continue;
                }
                int spellLevel = TimedBuffs.level(player, NULLIFY);
                Fx fx = Fx.on(level);
                Vec3 at = projectile.position();
                fx.burst(at, Fx.Palette.ARCANE.highlight(), 1.3F);
                fx.ring(FxSprite.RING_THIN, at, projectile.getDeltaMovement().lengthSqr() < 1.0E-4D ? UP : projectile.getDeltaMovement().normalize(),
                    Fx.Palette.ARCANE.primary(), 2.4F, 10);
                fx.sparks(at, 14, 0.3D, Fx.Palette.ARCANE.primary(), 0.1F, 12);
                if (owner instanceof LivingEntity source) {
                    SchoolEffects.grant(SchoolStatus.VOID, source, player, voidStacks(spellLevel));
                    fx.beam(at, center(source), Fx.Palette.ARCANE.deep(), 0.2F, 8);
                    fx.glyph(FxSprite.GLYPH_ARCANE, source.position().add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.2F, 16);
                }
                SpellKit.sound(level, at, SoundEvents.AMETHYST_BLOCK_BREAK, 1.2F, 1.8F);
                SpellKit.sound(level, at, SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 1.6F);
                projectile.discard();
                TimedBuffs.end(player, NULLIFY);
                return true;
            }
            return false;
        }
    }

    public static final class Recall extends Spell {
        public static final int CAST_TICKS = 20 * 5;
        public static final int COOLDOWN_TICKS = 20 * 120;

        public Recall() {
            super(Folio.id("recall"), Component.translatable("spell.lamplight.recall"),
                SpellSchool.ARCANE, 25, CAST_TICKS, COOLDOWN_TICKS, true);
        }

        @Override public CastPose pose() { return CastPose.SIGIL; }

        @Override
        public void cast(final ServerLevel level, final Player caster, final ItemStack sourceItem) {
            if (!(caster instanceof ServerPlayer player)) {
                return;
            }
            burst(level, player.position(), 3.5F, 10, 30.0F, 1.4F);

            TeleportTransition destination = player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);
            if (player.teleport(destination) == null) {
                SpellKit.fail(caster, "recall.failed");
                return;
            }

            ServerLevel arrivalLevel = player.level();
            burst(arrivalLevel, player.position(), 4.0F, 12, -30.0F, 0.8F);
            SpellKit.sound(arrivalLevel, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.3F, 1.5F);
        }

        private static void burst(
            final ServerLevel at,
            final Vec3 pos,
            final float pillarHeight,
            final int pillarLife,
            final float pillarSpin,
            final float pitch
        ) {
            Fx fx = Fx.on(at);
            fx.burst(pos.add(0.0D, 1.0D, 0.0D), Fx.Palette.ARCANE.primary(), 1.5F);
            fx.glyph(FxSprite.GLYPH_ARCANE, pos.add(0.0D, 0.06D, 0.0D), UP, Fx.Palette.ARCANE.primary(), 1.9F, 20);
            fx.shockwave(pos.add(0.0D, 0.1D, 0.0D), Fx.Palette.ARCANE.deep(), 3.0F);
            HullFx.pillar(at, pos, pillarHeight, 0.4F, 0xFFFFFF, 0xB66DFF, pillarLife, pillarSpin);
            SpellKit.sound(at, pos, SoundEvents.ENDERMAN_TELEPORT, 1.0F, pitch);
        }
    }
}
