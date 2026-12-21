package com.aura.lamplight.ambrosia.stations.api.state;

import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

public record ItemPose(float x, float y, float z, float lift, Quaternionfc rotation, float scale, int on, float wanted) {
   private static final float MAX_DISTANCE = 256.0F;
   private static final float MIN_SCALE = 0.05F;
   private static final float MAX_SCALE = 16.0F;

   @SuppressWarnings("unused")
   public ItemPose {
      Quaternionfc var9 = new Quaternionf(rotation);
      if (!(wanted > 0.0F)) {
         wanted = scale;
      }
   }

   public ItemPose(float x, float y, float z, float lift, Quaternionfc rotation, float scale, int on) {
      this(x, y, z, lift, rotation, scale, on, scale);
   }

   public ItemPose raised(float pixels) {
      return new ItemPose(this.x, this.y + pixels, this.z, this.lift, this.rotation, this.scale, this.on, this.wanted);
   }

   public ItemPose standingOn(int index) {
      return new ItemPose(this.x, this.y, this.z, this.lift, this.rotation, this.scale, index, this.wanted);
   }

   public ItemPose wanting(float size) {
      return new ItemPose(this.x, this.y, this.z, this.lift, this.rotation, this.scale, this.on, size);
   }

   public float top() {
      return this.y + this.lift * 2.0F;
   }

   public ItemPose sanitized() {
      Quaternionf turn = new Quaternionf(this.rotation);
      return Float.isFinite(this.x)
            && Float.isFinite(this.y)
            && Float.isFinite(this.z)
            && Float.isFinite(this.lift)
            && Float.isFinite(this.scale)
            && turn.isFinite()
            && !(turn.lengthSquared() < 1.0E-4F)
         ? new ItemPose(
            Clamp.clamp(this.x, -256.0F, 256.0F),
            Clamp.clamp(this.y, -256.0F, 256.0F),
            Clamp.clamp(this.z, -256.0F, 256.0F),
            Clamp.clamp(this.lift, 0.0F, 256.0F),
            turn.normalize(),
            Clamp.clamp(this.scale, 0.05F, 16.0F),
            this.on,
            Float.isFinite(this.wanted) ? Clamp.clamp(this.wanted, 0.05F, 16.0F) : this.scale
         )
         : null;
   }

   public CompoundTag save() {
      CompoundTag tag = new CompoundTag();
      tag.putFloat("x", this.x);
      tag.putFloat("y", this.y);
      tag.putFloat("z", this.z);
      tag.putFloat("lift", this.lift);
      tag.putFloat("qx", this.rotation.x());
      tag.putFloat("qy", this.rotation.y());
      tag.putFloat("qz", this.rotation.z());
      tag.putFloat("qw", this.rotation.w());
      tag.putFloat("scale", this.scale);
      tag.putInt("on", this.on);
      if (this.wanted != this.scale) {
         tag.putFloat("wanted", this.wanted);
      }

      return tag;
   }

   public static ItemPose load(CompoundTag tag) {
      return new ItemPose(
            tag.getFloatOr("x", 0.0F),
            tag.getFloatOr("y", 0.0F),
            tag.getFloatOr("z", 0.0F),
            tag.getFloatOr("lift", 0.0F),
            new Quaternionf(tag.getFloatOr("qx", 0.0F), tag.getFloatOr("qy", 0.0F), tag.getFloatOr("qz", 0.0F), tag.getFloatOr("qw", 0.0F)),
            tag.getFloatOr("scale", 0.0F),
            tag.getIntOr("on", 0),
            tag.getFloatOr("wanted", 0.0F)
         )
         .sanitized();
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeFloat(this.x);
      buf.writeFloat(this.y);
      buf.writeFloat(this.z);
      buf.writeFloat(this.lift);
      buf.writeFloat(this.rotation.x());
      buf.writeFloat(this.rotation.y());
      buf.writeFloat(this.rotation.z());
      buf.writeFloat(this.rotation.w());
      buf.writeFloat(this.scale);
      buf.writeVarInt(this.on + 1);
      buf.writeFloat(this.wanted);
   }

   public static ItemPose read(FriendlyByteBuf buf) {
      float x = buf.readFloat();
      float y = buf.readFloat();
      float z = buf.readFloat();
      float lift = buf.readFloat();
      Quaternionf rotation = new Quaternionf(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
      float scale = buf.readFloat();
      int on = buf.readVarInt() - 1;
      return new ItemPose(x, y, z, lift, rotation, scale, on, buf.readFloat());
   }
}
