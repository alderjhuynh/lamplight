package com.aura.lamplight.picturesque.tpcam;

import com.aura.lamplight.Lamplight;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record TpcamStatePayload(boolean active, Vec3 rayStart, Vec3 rayEnd, boolean collider, Vec3 entityOrigin)
   implements CustomPacketPayload {

   public static final TpcamStatePayload INACTIVE = new TpcamStatePayload(false, Vec3.ZERO, Vec3.ZERO, false, Vec3.ZERO);
   public static final Type<TpcamStatePayload> TYPE = new Type<>(Lamplight.id("tpcam_state"));
   public static final StreamCodec<RegistryFriendlyByteBuf, TpcamStatePayload> CODEC = StreamCodec.composite(
      ByteBufCodecs.BOOL, TpcamStatePayload::active,
      Vec3.STREAM_CODEC, TpcamStatePayload::rayStart,
      Vec3.STREAM_CODEC, TpcamStatePayload::rayEnd,
      ByteBufCodecs.BOOL, TpcamStatePayload::collider,
      Vec3.STREAM_CODEC, TpcamStatePayload::entityOrigin,
      TpcamStatePayload::new
   );

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
