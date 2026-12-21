package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.Optional;
import java.util.regex.Pattern;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record CameraGlance(
   String id,
   Optional<InventoryDrawer.Side> edge,
   float zone,
   float delay,
   Vector3fc position,
   Vector3fc target,
   float fov,
   float time,
   boolean backOnTake,
   float backZone,
   boolean hint,
   int hintColor
) {
   public static final float DEFAULT_ZONE = 0.1F;
   public static final float DEFAULT_DELAY = 0.12F;
   public static final float DEFAULT_TIME = 0.45F;
   public static final float DEFAULT_BACK_ZONE = 0.12F;
   public static final int DEFAULT_HINT_COLOR = -788529153;
   private static final Pattern ID = Pattern.compile("[a-z0-9_]+");
   public static final Codec<CameraGlance> CODEC = StrictCodecs.<CameraGlance>record(
      instance -> instance.group(
            Codec.STRING.comapFlatMap(CameraGlance::checkId, id -> id).fieldOf("id").forGetter(CameraGlance::id),
            StrictCodecs.optional(InventoryDrawer.Side.CODEC, "edge").forGetter(CameraGlance::edge),
            StrictCodecs.optional(Codec.floatRange(0.01F, 0.5F), "zone", 0.1F).forGetter(CameraGlance::zone),
            StrictCodecs.optional(Codec.floatRange(0.0F, 2.0F), "delay", 0.12F).forGetter(CameraGlance::delay),
            StrictCodecs.VEC3.fieldOf("position").forGetter(glance -> new Vector3f(glance.position)),
            StrictCodecs.VEC3.fieldOf("target").forGetter(glance -> new Vector3f(glance.target)),
            StrictCodecs.optional(Codec.floatRange(0.0F, 170.0F), "fov", 0.0F).forGetter(CameraGlance::fov),
            StrictCodecs.optional(Codec.floatRange(0.0F, 10.0F), "time", 0.45F).forGetter(CameraGlance::time),
            StrictCodecs.optional(Codec.BOOL, "back_on_take", true).forGetter(CameraGlance::backOnTake),
            StrictCodecs.optional(Codec.floatRange(0.0F, 0.5F), "back_zone", 0.12F).forGetter(CameraGlance::backZone),
            StrictCodecs.optional(Codec.BOOL, "hint", true).forGetter(CameraGlance::hint),
            StrictCodecs.optional(Visual.COLOR, "hint_color", -788529153).forGetter(CameraGlance::hintColor)
         )
         .apply(instance, CameraGlance::new)
   );

   @SuppressWarnings("unused")
   public CameraGlance {
      Vector3fc var13 = new Vector3f(position);
      Vector3fc var14 = new Vector3f(target);
   }

   private static DataResult<String> checkId(String id) {
      return ID.matcher(id).matches() ? DataResult.success(id) : DataResult.error(() -> "A glance id is [a-z0-9_]+: " + id);
   }

   public static CameraGlance at(String id, InventoryDrawer.Side edge, Vector3fc position, Vector3fc target) {
      return new CameraGlance(id, Optional.of(edge), 0.1F, 0.12F, position, target, 0.0F, 0.45F, true, 0.12F, true, -788529153);
   }

   public static CameraGlance byCode(String id, Vector3fc position, Vector3fc target) {
      return new CameraGlance(id, Optional.empty(), 0.1F, 0.12F, position, target, 0.0F, 0.45F, true, 0.0F, false, -788529153);
   }

   public CameraGlance withFov(float value) {
      return new CameraGlance(
         this.id, this.edge, this.zone, this.delay, this.position, this.target, value, this.time, this.backOnTake, this.backZone, this.hint, this.hintColor
      );
   }

   public CameraGlance withTime(float value) {
      return new CameraGlance(
         this.id, this.edge, this.zone, this.delay, this.position, this.target, this.fov, value, this.backOnTake, this.backZone, this.hint, this.hintColor
      );
   }

   public CameraGlance withZones(float value, float back, float rest) {
      return new CameraGlance(
         this.id, this.edge, value, rest, this.position, this.target, this.fov, this.time, this.backOnTake, back, this.hint, this.hintColor
      );
   }

   public CameraGlance withBackOnTake(boolean value) {
      return new CameraGlance(
         this.id, this.edge, this.zone, this.delay, this.position, this.target, this.fov, this.time, value, this.backZone, this.hint, this.hintColor
      );
   }

   public CameraGlance withHint(boolean value, int color) {
      return new CameraGlance(
         this.id, this.edge, this.zone, this.delay, this.position, this.target, this.fov, this.time, this.backOnTake, this.backZone, value, color
      );
   }
}
