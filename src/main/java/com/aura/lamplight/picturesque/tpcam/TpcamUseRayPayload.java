package com.aura.lamplight.picturesque.tpcam;

import com.aura.lamplight.Lamplight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record TpcamUseRayPayload(Vec3 from, Vec3 to, boolean collider) implements CustomPacketPayload {

   public static final Type<TpcamUseRayPayload> TYPE = new Type<>(Lamplight.id("tpcam_use_ray"));
   public static final StreamCodec<RegistryFriendlyByteBuf, TpcamUseRayPayload> CODEC = StreamCodec.composite(
      Vec3.STREAM_CODEC, TpcamUseRayPayload::from,
      Vec3.STREAM_CODEC, TpcamUseRayPayload::to,
      ByteBufCodecs.BOOL, TpcamUseRayPayload::collider,
      TpcamUseRayPayload::new
   );

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
