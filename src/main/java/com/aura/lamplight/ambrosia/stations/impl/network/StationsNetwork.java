package com.aura.lamplight.ambrosia.stations.impl.network;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.impl.server.StationManager;
import io.netty.buffer.Unpooled;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class StationsNetwork {
   public static final String PROTOCOL_VERSION = "4";
   private static volatile Consumer<Packets.ServerPacket> clientHandler = packet -> {};

   private StationsNetwork() {
   }

   public static void setClientHandler(Consumer<Packets.ServerPacket> handler) {
      clientHandler = handler;
   }

   public static void receiveOnServer(ServerPlayer player, Packets.ClientPacket packet) {
      StationManager.get(player.level().getServer()).handle(player, packet);
   }

   public static void receiveOnClient(Packets.ServerPacket packet) {
      clientHandler.accept(packet);
   }

   public static byte[] toBytes(RegistryAccess registries, Consumer<RegistryFriendlyByteBuf> writer) {
      RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);

      try {
         writer.accept(buf);
         byte[] bytes = new byte[buf.readableBytes()];
         buf.readBytes(bytes);
         return bytes;
      } finally {
         buf.release();
      }
   }

   public static RegistryFriendlyByteBuf wrap(byte[] bytes, RegistryAccess registries) {
      return new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bytes), registries);
   }

   private static <P, T> StreamCodec<RegistryFriendlyByteBuf, T> codec(
      Function<RegistryFriendlyByteBuf, P> read, Function<P, T> wrap, Function<T, Packets.Packet> unwrap
   ) {
      return StreamCodec.of((buf, payload) -> unwrap.apply((T)payload).write(buf), buf -> {
         try {
            return wrap.apply(read.apply(buf));
         } catch (RuntimeException e) {
            StationsMod.LOGGER.warn("Dropped a malformed Stations message", e);
            buf.skipBytes(buf.readableBytes());
            return wrap.apply(null);
         }
      });
   }

   public record ToClient(Packets.ServerPacket packet) implements CustomPacketPayload {
      public static final Type<StationsNetwork.ToClient> TYPE = new Type(StationsMod.id("to_client"));
      public static final StreamCodec<RegistryFriendlyByteBuf, StationsNetwork.ToClient> STREAM_CODEC = StationsNetwork.codec(
         Packets::readServer, StationsNetwork.ToClient::new, StationsNetwork.ToClient::packet
      );

      public Type<StationsNetwork.ToClient> type() {
         return TYPE;
      }
   }

   public record ToServer(Packets.ClientPacket packet) implements CustomPacketPayload {
      public static final Type<StationsNetwork.ToServer> TYPE = new Type(StationsMod.id("to_server"));
      public static final StreamCodec<RegistryFriendlyByteBuf, StationsNetwork.ToServer> STREAM_CODEC = StationsNetwork.codec(
         Packets::readClient, StationsNetwork.ToServer::new, StationsNetwork.ToServer::packet
      );

      public Type<StationsNetwork.ToServer> type() {
         return TYPE;
      }
   }
}
