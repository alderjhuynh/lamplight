package com.aura.lamplight.journeyman.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public final class SkillProgressTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static CompoundTag encode(final SkillProgress progress) {
		Tag tag = SkillProgress.CODEC.encodeStart(NbtOps.INSTANCE, progress).getOrThrow();
		return (CompoundTag) tag;
	}

	@Test
	void legacyTagsLoadWithDefaults() {
		CompoundTag tag = new CompoundTag();
		tag.putDouble("xp", 120.0);
		tag.putInt("int", 2);
		SkillProgress progress = SkillProgress.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
		assertEquals(120.0, progress.xp());
		assertEquals(2, progress.intelligence());
		assertEquals(0, progress.bonusAbilityPoints());
		assertFalse(progress.coreRefunded());
	}

	@Test
	void roundTripKeepsBonusPointsAndRefundFlag() {
		SkillProgress progress = new SkillProgress(10.0, 1, 2, 3, 4, 7, true);
		SkillProgress back = SkillProgress.CODEC.parse(NbtOps.INSTANCE, encode(progress)).getOrThrow();
		assertEquals(progress, back);
	}
}
