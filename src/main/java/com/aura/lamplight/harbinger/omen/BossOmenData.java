package com.aura.lamplight.harbinger.omen;

import com.aura.lamplight.harbinger.Harbinger;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

public record BossOmenData(Identifier bossId, BlockPos pos) {
	public static final Codec<BossOmenData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Identifier.CODEC.fieldOf("boss").forGetter(BossOmenData::bossId),
			BlockPos.CODEC.fieldOf("pos").forGetter(BossOmenData::pos)
	).apply(instance, BossOmenData::new));

	public static final AttachmentType<BossOmenData> ATTACHMENT = AttachmentRegistry.<BossOmenData>builder()
			.persistent(CODEC)
			.buildAndRegister(Harbinger.id("boss_omen"));

	public static void init() {
	}
}
