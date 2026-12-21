package com.aura.lamplight.ambrosia.stations.impl.network;

import com.aura.lamplight.ambrosia.stations.impl.EntityFrame;
import com.aura.lamplight.ambrosia.stations.impl.HeldFrame;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;

public final class Packets {
   private static final StreamCodec<ByteBuf, List<Identifier>> IDENTIFIERS = Identifier.STREAM_CODEC.apply(ByteBufCodecs.list());
   public static final int FEATURE_MANY = 8;
   public static final int FEATURE_ENTITY = 16;
   public static final int FEATURE_DROP = 2;

   private Packets() {
   }

   public static Packets.ClientPacket readClient(RegistryFriendlyByteBuf buf) {
      int id = buf.readByte();

      return switch (id) {
         case 0 -> new Packets.Open(buf.readBlockPos());
         case 1 -> new Packets.Close();
         case 2 -> new Packets.Action(buf.readBlockPos(), StationAction.read(buf));
         case 3 -> new Packets.PresenceUpdate(buf.readBlockPos(), Presence.read(buf));
         case 4 -> new Packets.OpenHeld(buf.readBlockPos(), HeldFrame.read(buf));
         case 5 -> new Packets.Hello(buf.readVarInt());
         case 6 -> new Packets.BodyUpdate(buf.readBlockPos(), Direction.from3DDataValue(buf.readByte()), buf.readByte(), BodyState.read(buf));
         case 7 -> new Packets.DropAt(buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble());
         case 8 -> new Packets.Join(buf.readBlockPos());
         case 9 -> new Packets.Leave(buf.readBlockPos());
         case 10 -> new Packets.OpenEntity(buf.readBlockPos(), buf.readIdentifier(), buf.readVarInt());
         case 11 -> new Packets.HoldEntity(buf.readVarInt(), buf.readIdentifier(), buf.readFloat(), buf.readBoolean());
         case 12 -> new Packets.EntityCue(buf.readVarInt(), Objects.requireNonNullElseGet(buf.readNbt(), CompoundTag::new));
         default -> throw new IllegalArgumentException("Unknown client message " + id);
      };
   }

   public static Packets.ServerPacket readServer(RegistryFriendlyByteBuf buf) {
      int id = buf.readByte();

      return switch (id) {
         case 10 -> new Packets.Opened(buf.readBlockPos(), buf.readIdentifier(), (Direction)buf.readEnum(Direction.class), buf.readByteArray(), buf.readUtf());
         case 11 -> new Packets.Denied(buf.readBlockPos());
         case 12 -> new Packets.Closed(buf.readBlockPos());
         case 13 -> new Packets.StateSync(
            buf.readBlockPos(), buf.readIdentifier(), (Direction)buf.readEnum(Direction.class), buf.readBoolean(), buf.readByteArray()
         );
         case 14 -> new Packets.PresenceRelay(buf.readBlockPos(), buf.readUUID(), Presence.read(buf));
         case 15 -> new Packets.Effect(
            buf.readBlockPos(), buf.readIdentifier(), buf.readUtf(64), Objects.requireNonNullElseGet(buf.readNbt(), CompoundTag::new)
         );
         case 16 -> new Packets.Stations((List<Identifier>)IDENTIFIERS.decode(buf));
         case 17 -> new Packets.HeldPlace(buf.readBlockPos(), buf.readIdentifier(), HeldFrame.read(buf));
         case 18 -> new Packets.OfferHeld(buf.readBoolean() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
         case 19 -> new Packets.BodyRelay(buf.readBlockPos(), buf.readUUID(), Direction.from3DDataValue(buf.readByte()), buf.readByte(), BodyState.read(buf));
         case 20 -> new Packets.Features(buf.readVarInt());
         case 21 -> new Packets.EntityPlace(buf.readBlockPos(), buf.readIdentifier(), EntityFrame.read(buf));
         case 22 -> new Packets.OfferEntity(buf.readVarInt(), buf.readIdentifier());
         case 23 -> new Packets.EntityCueRelay(buf.readVarInt(), Objects.requireNonNullElseGet(buf.readNbt(), CompoundTag::new));
         default -> throw new IllegalArgumentException("Unknown server message " + id);
      };
   }

   public record Action(BlockPos pos, StationAction action) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 2;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         this.action.write(buf);
      }
   }

   public record BodyRelay(BlockPos pos, UUID player, Direction facing, int turn, BodyState body) implements Packets.ServerPacket {
      public BodyRelay(BlockPos pos, UUID player, BodyState body) {
         this(pos, player, Direction.NORTH, 0, body);
      }

      @Override
      public int id() {
         return 19;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeUUID(this.player);
         buf.writeByte(this.facing.get3DDataValue());
         buf.writeByte(this.turn);
         this.body.write(buf);
      }
   }

   public record BodyUpdate(BlockPos pos, Direction facing, int turn, BodyState body) implements Packets.ClientPacket {
      public BodyUpdate(BlockPos pos, BodyState body) {
         this(pos, Direction.NORTH, 0, body);
      }

      @Override
      public int id() {
         return 6;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeByte(this.facing.get3DDataValue());
         buf.writeByte(this.turn);
         this.body.write(buf);
      }
   }

   public sealed interface ClientPacket
      extends Packets.Packet
      permits Packets.Open,
      Packets.Close,
      Packets.Action,
      Packets.PresenceUpdate,
      Packets.OpenHeld,
      Packets.Hello,
      Packets.BodyUpdate,
      Packets.DropAt,
      Packets.Join,
      Packets.Leave,
      Packets.OpenEntity,
      Packets.HoldEntity,
      Packets.EntityCue {
   }

   public record Close() implements Packets.ClientPacket {
      @Override
      public int id() {
         return 1;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
      }
   }

   public record Closed(BlockPos pos) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 12;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
      }
   }

   public record Denied(BlockPos pos) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 11;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
      }
   }

   public record DropAt(int slot, int count, double x, double y, double z) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 7;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeVarInt(this.slot);
         buf.writeVarInt(this.count);
         buf.writeDouble(this.x);
         buf.writeDouble(this.y);
         buf.writeDouble(this.z);
      }
   }

   public record Effect(BlockPos pos, Identifier effect, String node, CompoundTag data) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 15;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeIdentifier(this.effect);
         buf.writeUtf(this.node, 64);
         buf.writeNbt(this.data);
      }
   }

   public record EntityCue(int entity, CompoundTag cue) implements Packets.ClientPacket {
      public static final int MAX_BYTES = 2048;

      @Override
      public int id() {
         return 12;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeVarInt(this.entity);
         buf.writeNbt(this.cue);
      }

      public static int sizeOf(CompoundTag cue) {
         FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

         try {
            buf.writeNbt(cue);
            return buf.writerIndex();
         } finally {
            buf.release();
         }
      }
   }

   public record EntityCueRelay(int entity, CompoundTag cue) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 23;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeVarInt(this.entity);
         buf.writeNbt(this.cue);
      }
   }

   public record EntityPlace(BlockPos pos, Identifier type, EntityFrame frame) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 21;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeIdentifier(this.type);
         this.frame.write(buf);
      }
   }

   public record Features(int features) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 20;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeVarInt(this.features);
      }
   }

   public record HeldPlace(BlockPos pos, Identifier type, HeldFrame frame) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 17;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeIdentifier(this.type);
         this.frame.write(buf);
      }
   }

   public record Hello(int features) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 5;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeVarInt(this.features);
      }
   }

   public record HoldEntity(int entity, Identifier type, float bodyYaw, boolean hold) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 11;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeVarInt(this.entity);
         buf.writeIdentifier(this.type);
         buf.writeFloat(this.bodyYaw);
         buf.writeBoolean(this.hold);
      }
   }

   public record Join(BlockPos pos) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 8;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
      }
   }

   public record Leave(BlockPos pos) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 9;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
      }
   }

   public record OfferEntity(int entity, Identifier type) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 22;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeVarInt(this.entity);
         buf.writeIdentifier(this.type);
      }
   }

   public record OfferHeld(InteractionHand hand) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 18;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBoolean(this.hand == InteractionHand.OFF_HAND);
      }
   }

   public record Open(BlockPos pos) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 0;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
      }
   }

   public record OpenEntity(BlockPos pos, Identifier type, int entity) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 10;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeIdentifier(this.type);
         buf.writeVarInt(this.entity);
      }
   }

   public record OpenHeld(BlockPos pos, HeldFrame frame) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 4;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         this.frame.write(buf);
      }
   }

   public record Opened(BlockPos pos, Identifier type, Direction facing, byte[] state, String seat) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 10;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeIdentifier(this.type);
         buf.writeEnum(this.facing);
         buf.writeByteArray(this.state);
         buf.writeUtf(this.seat);
      }
   }

   public sealed interface Packet permits Packets.ClientPacket, Packets.ServerPacket {
      int id();

      void writeBody(RegistryFriendlyByteBuf var1);

      default void write(RegistryFriendlyByteBuf buf) {
         buf.writeByte(this.id());
         this.writeBody(buf);
      }
   }

   public record PresenceRelay(BlockPos pos, UUID player, Presence presence) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 14;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeUUID(this.player);
         this.presence.write(buf);
      }
   }

   public record PresenceUpdate(BlockPos pos, Presence presence) implements Packets.ClientPacket {
      @Override
      public int id() {
         return 3;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         this.presence.write(buf);
      }
   }

   public sealed interface ServerPacket
      extends Packets.Packet
      permits Packets.Opened,
      Packets.Denied,
      Packets.Closed,
      Packets.StateSync,
      Packets.PresenceRelay,
      Packets.Effect,
      Packets.Stations,
      Packets.HeldPlace,
      Packets.OfferHeld,
      Packets.BodyRelay,
      Packets.Features,
      Packets.EntityPlace,
      Packets.OfferEntity,
      Packets.EntityCueRelay {
   }

   public record StateSync(BlockPos pos, Identifier type, Direction facing, boolean full, byte[] data) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 13;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeIdentifier(this.type);
         buf.writeEnum(this.facing);
         buf.writeBoolean(this.full);
         buf.writeByteArray(this.data);
      }
   }

   public record Stations(List<Identifier> types) implements Packets.ServerPacket {
      @Override
      public int id() {
         return 16;
      }

      @Override
      public void writeBody(RegistryFriendlyByteBuf buf) {
         Packets.IDENTIFIERS.encode(buf, this.types);
      }
   }
}
