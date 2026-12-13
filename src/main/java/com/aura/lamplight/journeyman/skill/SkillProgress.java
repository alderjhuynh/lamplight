package com.aura.lamplight.journeyman.skill;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record SkillProgress(double xp, int intelligence, int strength, int constitution, int dexterity,
                            int bonusAbilityPoints, boolean coreRefunded) {
	public static final SkillProgress EMPTY = new SkillProgress(0.0, 0, 0, 0, 0, 0, false);

	public static final Codec<SkillProgress> CODEC = CompoundTag.CODEC.xmap(SkillProgress::fromTag, SkillProgress::toTag);
	public static final StreamCodec<io.netty.buffer.ByteBuf, SkillProgress> STREAM_CODEC =
		ByteBufCodecs.COMPOUND_TAG.map(SkillProgress::fromTag, SkillProgress::toTag);

	public int points(final Attr attr) {
		return switch (attr) {
			case INTELLIGENCE -> intelligence;
			case STRENGTH -> strength;
			case CONSTITUTION -> constitution;
			case DEXTERITY -> dexterity;
		};
	}

	public SkillProgress withPoints(final Attr attr, final int value) {
		return switch (attr) {
			case INTELLIGENCE -> new SkillProgress(xp, value, strength, constitution, dexterity, bonusAbilityPoints, coreRefunded);
			case STRENGTH -> new SkillProgress(xp, intelligence, value, constitution, dexterity, bonusAbilityPoints, coreRefunded);
			case CONSTITUTION -> new SkillProgress(xp, intelligence, strength, value, dexterity, bonusAbilityPoints, coreRefunded);
			case DEXTERITY -> new SkillProgress(xp, intelligence, strength, constitution, value, bonusAbilityPoints, coreRefunded);
		};
	}

	public SkillProgress withXp(final double value) {
		return new SkillProgress(value, intelligence, strength, constitution, dexterity, bonusAbilityPoints, coreRefunded);
	}

	public SkillProgress withBonusAbilityPoints(final int value) {
		return new SkillProgress(xp, intelligence, strength, constitution, dexterity, Math.max(0, value), coreRefunded);
	}

	public SkillProgress markCoreRefunded() {
		return new SkillProgress(xp, intelligence, strength, constitution, dexterity, bonusAbilityPoints, true);
	}

	public int spentPoints() {
		return intelligence + strength + constitution + dexterity;
	}

	public SkillProgress resetAttributes() {
		return new SkillProgress(xp, 0, 0, 0, 0, bonusAbilityPoints, coreRefunded);
	}

	private static SkillProgress fromTag(final CompoundTag tag) {
		return new SkillProgress(
			Math.max(0.0, tag.getDoubleOr("xp", 0.0)),
			Math.max(0, tag.getIntOr("int", 0)),
			Math.max(0, tag.getIntOr("str", 0)),
			Math.max(0, tag.getIntOr("con", 0)),
			Math.max(0, tag.getIntOr("dex", 0)),
			Math.max(0, tag.getIntOr("bonus_ability", 0)),
			tag.getBooleanOr("core_refunded", false));
	}

	private static CompoundTag toTag(final SkillProgress p) {
		CompoundTag tag = new CompoundTag();
		tag.putDouble("xp", p.xp);
		tag.putInt("int", p.intelligence);
		tag.putInt("str", p.strength);
		tag.putInt("con", p.constitution);
		tag.putInt("dex", p.dexterity);
		tag.putInt("bonus_ability", p.bonusAbilityPoints);
		tag.putBoolean("core_refunded", p.coreRefunded);
		return tag;
	}
}
