package com.aura.lamplight.ambrosia.stations.impl.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record BodyState(
   boolean active,
   boolean reaching,
   Vector3fc target,
   String held,
   String shot,
   int beat,
   Item carried,
   String grip,
   boolean reading,
   boolean tool,
   BodyState.Hands hands
) {
   public static final int FEATURE_HANDS = 4;
   public static final BodyState NONE = new BodyState(false, false, new Vector3f(), "", "", 0);
   public static final int FEATURE = 1;
   private static final int NAME_LENGTH = 48;
   private static final int NODE_LENGTH = 64;
   private static final float STEP = 32.0F;
   private static final float MAX_COORDINATE = 1000.0F;
   private static final long SEND_INTERVAL_MS = 100L;
   private static final long SEND_URGENT_MS = 60L;

   @SuppressWarnings("unused")
   public BodyState {
      Vector3fc var12 = new Vector3f(target);
      hands = hands == null ? BodyState.Hands.NONE : hands;
   }

   public BodyState(
      boolean active, boolean reaching, Vector3fc target, String held, String shot, int beat, Item carried, String grip, boolean reading, boolean tool
   ) {
      this(active, reaching, target, held, shot, beat, carried, grip, reading, tool, BodyState.Hands.NONE);
   }

   public BodyState(boolean active, boolean reaching, Vector3fc target, String held, String shot, int beat, Item carried, String grip, boolean reading) {
      this(active, reaching, target, held, shot, beat, carried, grip, reading, false);
   }

   public BodyState(boolean active, boolean reaching, Vector3fc target, String held, String shot, int beat, Item carried, String grip) {
      this(active, reaching, target, held, shot, beat, carried, grip, false);
   }

   public BodyState(boolean active, boolean reaching, Vector3fc target, String held, String shot, int beat) {
      this(active, reaching, target, held, shot, beat, Items.AIR, "", false);
   }

   public BodyState(boolean active, boolean reaching, Vector3fc target, String held, String shot, int beat, Item carried) {
      this(active, reaching, target, held, shot, beat, carried, "", false);
   }

   public BodyState withCarried(Item item) {
      return new BodyState(this.active, this.reaching, this.target, this.held, this.shot, this.beat, item, this.grip, this.reading, this.tool, this.hands);
   }

   public BodyState withGrip(String node) {
      return new BodyState(this.active, this.reaching, this.target, this.held, this.shot, this.beat, this.carried, node, this.reading, this.tool, this.hands);
   }

   public BodyState withReading(boolean reads) {
      return new BodyState(this.active, this.reaching, this.target, this.held, this.shot, this.beat, this.carried, this.grip, reads, this.tool, this.hands);
   }

   public BodyState withTool(boolean isTool) {
      return new BodyState(this.active, this.reaching, this.target, this.held, this.shot, this.beat, this.carried, this.grip, this.reading, isTool, this.hands);
   }

   public BodyState withHands(BodyState.Hands where) {
      return new BodyState(this.active, this.reaching, this.target, this.held, this.shot, this.beat, this.carried, this.grip, this.reading, this.tool, where);
   }

   public boolean holds() {
      return this.reaching && !this.grip.isEmpty();
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeByte(
         (this.active ? 1 : 0)
            | (this.reaching ? 2 : 0)
            | (this.holds() ? 4 : 0)
            | (this.active && this.reading ? 8 : 0)
            | (this.active && this.tool && this.carried != Items.AIR ? 16 : 0)
            | (this.active && this.hands.any() ? 32 : 0)
      );
      if (this.active) {
         if (this.reaching) {
            buf.writeShort(Math.round(this.target.x() * 32.0F));
            buf.writeShort(Math.round(this.target.y() * 32.0F));
            buf.writeShort(Math.round(this.target.z() * 32.0F));
         }

         buf.writeUtf(this.held, 48);
         buf.writeUtf(this.shot, 48);
         buf.writeByte(this.beat);
         buf.writeVarInt(BuiltInRegistries.ITEM.getId(this.carried));
         if (this.holds()) {
            buf.writeUtf(this.grip, 64);
         }

         if (this.hands.any()) {
            buf.writeByte((this.hands.mainOn() ? 1 : 0) | (this.hands.offOn() ? 2 : 0));
            if (this.hands.mainOn()) {
               point(buf, this.hands.main());
            }

            if (this.hands.offOn()) {
               point(buf, this.hands.off());
            }
         }
      }
   }

   private static void point(FriendlyByteBuf buf, Vector3fc at) {
      buf.writeShort(Math.round(at.x() * 32.0F));
      buf.writeShort(Math.round(at.y() * 32.0F));
      buf.writeShort(Math.round(at.z() * 32.0F));
   }

   private static Vector3f point(FriendlyByteBuf buf) {
      return new Vector3f(buf.readShort() / 32.0F, buf.readShort() / 32.0F, buf.readShort() / 32.0F);
   }

   public static BodyState read(FriendlyByteBuf buf) {
      int flags = buf.readByte();
      if ((flags & 1) == 0) {
         return NONE;
      }

      boolean reaching = (flags & 2) != 0;
      Vector3f target = new Vector3f();
      if (reaching) {
         target.set(buf.readShort() / 32.0F, buf.readShort() / 32.0F, buf.readShort() / 32.0F);
      }

      String held = buf.readUtf(48);
      String shot = buf.readUtf(48);
      int beat = buf.readByte() & 255;
      Item carried = (Item)BuiltInRegistries.ITEM.byId(buf.readVarInt());
      String grip = (flags & 4) != 0 ? buf.readUtf(64) : "";
      BodyState.Hands hands = BodyState.Hands.NONE;
      if ((flags & 32) != 0) {
         int which = buf.readByte();
         Vector3f main = (which & 1) != 0 ? point(buf) : new Vector3f();
         Vector3f off = (which & 2) != 0 ? point(buf) : new Vector3f();
         hands = new BodyState.Hands(main, off, (which & 1) != 0, (which & 2) != 0);
      }

      return new BodyState(true, reaching, target, held, shot, beat, carried, grip, (flags & 8) != 0, (flags & 16) != 0, hands);
   }

   public boolean isPlausible() {
      return Float.isFinite(this.target.x())
         && Float.isFinite(this.target.y())
         && Float.isFinite(this.target.z())
         && Math.abs(this.target.x()) < 1000.0F
         && Math.abs(this.target.y()) < 1000.0F
         && Math.abs(this.target.z()) < 1000.0F
         && this.held.length() <= 48
         && this.shot.length() <= 48
         && this.grip.length() <= 64
         && this.hands.isPlausible();
   }

   public static boolean isDue(BodyState sent, BodyState next, long sinceMs) {
      if (!next.active) {
         return sent.active;
      }

      boolean urgent = !sent.active
         || next.reaching != sent.reaching
         || next.beat != sent.beat
         || !next.held.equals(sent.held)
         || next.carried != sent.carried
         || !next.grip.equals(sent.grip)
         || next.reading != sent.reading
         || next.tool != sent.tool;
      return sinceMs >= (urgent ? 60L : 100L);
   }

   public boolean isNear(BodyState other, float pixels) {
      return this.active == other.active
         && this.reaching == other.reaching
         && this.reading == other.reading
         && this.beat == other.beat
         && this.carried == other.carried
         && this.tool == other.tool
         && this.held.equals(other.held)
         && this.holds() == other.holds()
         && (!this.holds() || this.grip.equals(other.grip))
         && this.shot.equals(other.shot)
         && (!this.reaching || this.target.distanceSquared(other.target) < pixels * pixels)
         && this.hands.isNear(other.hands, pixels);
   }

   public record Hands(Vector3fc main, Vector3fc off, boolean mainOn, boolean offOn) {
      public static final BodyState.Hands NONE = new BodyState.Hands(new Vector3f(), new Vector3f(), false, false);

      @SuppressWarnings("unused")
      public Hands {
         Vector3fc var5 = new Vector3f(main);
         Vector3fc var6 = new Vector3f(off);
      }

      public boolean any() {
         return this.mainOn || this.offOn;
      }

      boolean isNear(BodyState.Hands other, float pixels) {
         return this.mainOn == other.mainOn
            && this.offOn == other.offOn
            && (!this.mainOn || this.main.distanceSquared(other.main) < pixels * pixels)
            && (!this.offOn || this.off.distanceSquared(other.off) < pixels * pixels);
      }

      boolean isPlausible() {
         return finite(this.main) && finite(this.off);
      }

      private static boolean finite(Vector3fc point) {
         return Float.isFinite(point.x())
            && Float.isFinite(point.y())
            && Float.isFinite(point.z())
            && Math.abs(point.x()) < 1000.0F
            && Math.abs(point.y()) < 1000.0F
            && Math.abs(point.z()) < 1000.0F;
      }
   }
}
