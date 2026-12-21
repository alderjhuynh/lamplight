package com.aura.lamplight.ambrosia.stations.impl.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

public record Presence(
   String node, int inventorySlot, ItemStack carried, Vector3f pos, Vector3f rotation, Vector3f tilt, float turn, String pourInto, float flow
) {
   public static final Presence NONE = holding("", -1, ItemStack.EMPTY, new Vector3f(), new Vector3f());
   public static final int CARRIED_SLOT = 99;
   private static final float MAX_COORDINATE = 256.0F;

   public static Presence holding(String node, int inventorySlot, ItemStack carried, Vector3f pos, Vector3f rotation) {
      return new Presence(node, inventorySlot, carried, pos, rotation, new Vector3f(), 0.0F, "", 0.0F);
   }

   public Presence withCarried(ItemStack item) {
      return new Presence(this.node, -1, item, this.pos, this.rotation, this.tilt, this.turn, this.pourInto, this.flow);
   }

   public boolean isEmpty() {
      return this.node.isEmpty() && this.inventorySlot < 0 && this.carried.isEmpty();
   }

   public void write(RegistryFriendlyByteBuf buf) {
      buf.writeUtf(this.node, 64);
      buf.writeVarInt(this.inventorySlot + 1);
      ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, this.carried);
      buf.writeVector3f(this.pos);
      buf.writeVector3f(this.rotation);
      buf.writeVector3f(this.tilt);
      buf.writeFloat(this.turn);
      buf.writeUtf(this.pourInto, 64);
      buf.writeFloat(this.flow);
   }

   public static Presence read(RegistryFriendlyByteBuf buf) {
      return new Presence(
         buf.readUtf(64),
         buf.readVarInt() - 1,
         (ItemStack)ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
         buf.readVector3f(),
         buf.readVector3f(),
         buf.readVector3f(),
         buf.readFloat(),
         buf.readUtf(64),
         buf.readFloat()
      );
   }

   public boolean isPlausible() {
      return finite(this.pos)
         && finite(this.rotation)
         && finite(this.tilt)
         && Float.isFinite(this.turn)
         && this.flow >= 0.0F
         && this.flow <= 1.0F
         && Math.abs(this.pos.x) < 256.0F
         && Math.abs(this.pos.y) < 256.0F
         && Math.abs(this.pos.z) < 256.0F;
   }

   private static boolean finite(Vector3f vector) {
      return Float.isFinite(vector.x) && Float.isFinite(vector.y) && Float.isFinite(vector.z);
   }
}
