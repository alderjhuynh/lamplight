package com.aura.lamplight.ambrosia.stations.impl.action;

import com.aura.lamplight.ambrosia.stations.api.state.ItemPose;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

public sealed interface StationAction
   permits StationAction.Click,
   StationAction.Spread,
   StationAction.SetControl,
   StationAction.Press,
   StationAction.Pour,
   StationAction.Place,
   StationAction.Pose,
   StationAction.Effect,
   StationAction.Custom {
   int MAX_NAME = 64;
   int MAX_SPREAD = 64;

   void write(FriendlyByteBuf var1);

   static StationAction read(FriendlyByteBuf buf) {
      int kind = buf.readByte();

      return switch (kind) {
         case 0 -> new StationAction.Click(StationAction.Target.read(buf), buf.readByte(), (StationAction.ClickKind)buf.readEnum(StationAction.ClickKind.class));
         case 1 -> {
            int count = Math.min(buf.readVarInt(), 64);
            List<StationAction.Target> targets = new ArrayList<>(count);

            for (int i = 0; i < count; i++) {
               targets.add(StationAction.Target.read(buf));
            }

            yield new StationAction.Spread(targets, buf.readByte());
         }
         default -> throw new IllegalArgumentException("Unknown station action " + kind);
         case 4 -> new StationAction.SetControl(buf.readUtf(64), buf.readFloat());
         case 5 -> new StationAction.Press(buf.readUtf(64));
         case 6 -> new StationAction.Custom(buf.readUtf(64), Objects.requireNonNullElseGet(buf.readNbt(), CompoundTag::new));
         case 7 -> new StationAction.Pour(buf.readUtf(64), buf.readUtf(64), buf.readVarInt());
         case 8 -> new StationAction.Place(new SlotRef(buf.readUtf(64), buf.readVarInt()), ItemPose.read(buf), Math.max(0, buf.readVarInt()));
         case 9 -> new StationAction.Pose(new SlotRef(buf.readUtf(64), buf.readVarInt()), ItemPose.read(buf));
         case 10 -> new StationAction.Effect(buf.readIdentifier(), buf.readUtf(64), Objects.requireNonNullElseGet(buf.readNbt(), CompoundTag::new));
      };
   }

   record Click(StationAction.Target target, int button, StationAction.ClickKind kind) implements StationAction {
      @Override
      public void write(FriendlyByteBuf buf) {
         buf.writeByte(0);
         this.target.write(buf);
         buf.writeByte(this.button);
         buf.writeEnum(this.kind);
      }
   }

   enum ClickKind {
      PICKUP,
      QUICK_MOVE,
      PICKUP_ALL,
      PUT_AWAY,
      SPILL;
   }

   record Custom(String action, CompoundTag data) implements StationAction {
      @Override
      public void write(FriendlyByteBuf buf) {
         buf.writeByte(6);
         buf.writeUtf(this.action, 64);
         buf.writeNbt(this.data);
      }
   }

   record Effect(Identifier effect, String node, CompoundTag data) implements StationAction {
      public static final int MAX_DATA = 256;

      @Override
      public void write(FriendlyByteBuf buf) {
         buf.writeByte(10);
         buf.writeIdentifier(this.effect);
         buf.writeUtf(this.node, 64);
         buf.writeNbt(this.data);
      }

      public boolean isSmall() {
         ByteArrayOutputStream bytes = new ByteArrayOutputStream();

         try (DataOutputStream out = new DataOutputStream(bytes)) {
            NbtIo.write(this.data, out);
         } catch (IOException e) {
            return false;
         }

         return bytes.size() <= 256;
      }
   }

   record Place(SlotRef slot, ItemPose pose, int count) implements StationAction {
      public Place(SlotRef slot, ItemPose pose) {
         this(slot, pose, 0);
      }

      @Override
      public void write(FriendlyByteBuf buf) {
         buf.writeByte(8);
         buf.writeUtf(this.slot.group(), 64);
         buf.writeVarInt(this.slot.index());
         this.pose.write(buf);
         buf.writeVarInt(this.count);
      }
   }

   record Pose(SlotRef slot, ItemPose pose) implements StationAction {
      @Override
      public void write(FriendlyByteBuf buf) {
         buf.writeByte(9);
         buf.writeUtf(this.slot.group(), 64);
         buf.writeVarInt(this.slot.index());
         this.pose.write(buf);
      }
   }

   record Pour(String from, String to, int amount) implements StationAction {
      @Override
      public void write(FriendlyByteBuf buf) {
         buf.writeByte(7);
         buf.writeUtf(this.from, 64);
         buf.writeUtf(this.to, 64);
         buf.writeVarInt(this.amount);
      }
   }

   record Press(String control) implements StationAction {
      @Override
      public void write(FriendlyByteBuf buf) {
         buf.writeByte(5);
         buf.writeUtf(this.control, 64);
      }
   }

   record SetControl(String control, float value) implements StationAction {
      @Override
      public void write(FriendlyByteBuf buf) {
         buf.writeByte(4);
         buf.writeUtf(this.control, 64);
         buf.writeFloat(this.value);
      }
   }

   record Spread(List<StationAction.Target> targets, int button) implements StationAction {
      public Spread {
         targets = List.copyOf(targets);
      }

      @Override
      public void write(FriendlyByteBuf buf) {
         buf.writeByte(1);
         buf.writeVarInt(this.targets.size());
         this.targets.forEach(target -> target.write(buf));
         buf.writeByte(this.button);
      }
   }

   sealed interface Target permits StationAction.Target.Station, StationAction.Target.Inventory, StationAction.Target.Output {
      void write(FriendlyByteBuf var1);

      static StationAction.Target read(FriendlyByteBuf buf) {
         int type = buf.readByte();

         return switch (type) {
            case 0 -> new StationAction.Target.Station(new SlotRef(buf.readUtf(64), buf.readVarInt()));
            case 1 -> new StationAction.Target.Inventory(buf.readVarInt());
            case 2 -> new StationAction.Target.Output(buf.readUtf(64));
            default -> throw new IllegalArgumentException("Unknown click target " + type);
         };
      }

      record Inventory(int index) implements StationAction.Target {
         @Override
         public void write(FriendlyByteBuf buf) {
            buf.writeByte(1);
            buf.writeVarInt(this.index);
         }
      }

      record Output(String output) implements StationAction.Target {
         @Override
         public void write(FriendlyByteBuf buf) {
            buf.writeByte(2);
            buf.writeUtf(this.output, 64);
         }
      }

      record Station(SlotRef slot) implements StationAction.Target {
         @Override
         public void write(FriendlyByteBuf buf) {
            buf.writeByte(0);
            buf.writeUtf(this.slot.group(), 64);
            buf.writeVarInt(this.slot.index());
         }
      }
   }
}
