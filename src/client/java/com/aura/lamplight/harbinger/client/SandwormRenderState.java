package com.aura.lamplight.harbinger.client;

import com.aura.lamplight.harbinger.sandworm.SandwormEntity;
import java.util.Arrays;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.Vec3;

public class SandwormRenderState extends LivingEntityRenderState {
	public float headLift;
	public float emergeProgress = 1.0F;
	public final Vec3[] segmentOffsets = new Vec3[SandwormEntity.SEGMENT_COUNT];
	public final Vec3[] segmentDirections = new Vec3[SandwormEntity.SEGMENT_COUNT];

	public SandwormRenderState() {
		Arrays.fill(this.segmentOffsets, Vec3.ZERO);
		Arrays.fill(this.segmentDirections, new Vec3(0.0, 1.0, 0.0));
	}
}
