package com.aura.lamplight.journeyman.skill;

import com.aura.lamplight.journeyman.Journeyman;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import java.util.HashSet;
import java.util.Set;

public final class SkillAttachments {
	public static final AttachmentType<SkillProgress> PROGRESS = AttachmentRegistry.<SkillProgress>builder()
		.persistent(SkillProgress.CODEC)
		.syncWith(SkillProgress.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.initializer(() -> SkillProgress.EMPTY)
		.buildAndRegister(Journeyman.id("skill_progress"));

	public static final AttachmentType<SkillNodes> NODES = AttachmentRegistry.<SkillNodes>builder()
		.persistent(SkillNodes.CODEC)
		.syncWith(SkillNodes.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.initializer(() -> SkillNodes.EMPTY)
		.buildAndRegister(Journeyman.id("skill_nodes"));

	public static final AttachmentType<Set<String>> DISCOVERED = AttachmentRegistry.<Set<String>>builder()
		.persistent(Codec.STRING.listOf().xmap(list -> (Set<String>) new HashSet<>(list), java.util.ArrayList::new))
		.copyOnDeath()
		.initializer(HashSet::new)
		.buildAndRegister(Journeyman.id("discovered"));

	private SkillAttachments() {
	}

	public static void initialize() {
		Journeyman.LOGGER.info("Registered Journeyman attachments");
	}
}
