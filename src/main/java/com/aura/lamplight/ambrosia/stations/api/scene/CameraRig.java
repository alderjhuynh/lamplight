package com.aura.lamplight.ambrosia.stations.api.scene;

import com.mojang.serialization.Codec;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.StringRepresentable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public record CameraRig(
   Vector3fc position,
   Vector3fc target,
   float fov,
   float transition,
   Optional<CameraShot> inventory,
   List<CameraGlance> glances,
   Map<String, CameraShot> seats,
   CameraNeighbors neighbors,
   float keepWidth,
   float interactiveAt,
   CameraRig.HeldFrom heldFrom,
   Optional<CameraOrbit> orbit,
   Optional<CameraBackdrop> backdrop
) {
   public static final float WIDE = 1.7777778F;
   public static final CameraRig DEFAULT = new CameraRig(
      new Vector3f(8.0F, 36.0F, -12.0F),
      new Vector3f(8.0F, 16.0F, 7.0F),
      0.0F,
      0.4F,
      Optional.empty(),
      List.of(),
      Map.of(),
      CameraNeighbors.DEFAULT,
      1.7777778F,
      1.0F
   );
   public static final CameraRig HELD = new CameraRig(
      new Vector3f(8.0F, 14.0F, -4.0F),
      new Vector3f(8.0F, 6.0F, 8.0F),
      0.0F,
      0.35F,
      Optional.empty(),
      List.of(),
      Map.of(),
      CameraNeighbors.DEFAULT,
      1.7777778F,
      1.0F
   );
   public static final Codec<CameraRig> CODEC = StrictCodecs.<CameraRig>record(
      instance -> instance.group(
            StrictCodecs.optional(StrictCodecs.VEC3, "position", new Vector3f(DEFAULT.position)).forGetter(r -> new Vector3f(r.position)),
            StrictCodecs.optional(StrictCodecs.VEC3, "target", new Vector3f(DEFAULT.target)).forGetter(r -> new Vector3f(r.target)),
            StrictCodecs.optional(Codec.floatRange(0.0F, 170.0F), "fov", DEFAULT.fov).forGetter(CameraRig::fov),
            StrictCodecs.optional(Codec.floatRange(0.0F, 10.0F), "transition", DEFAULT.transition).forGetter(CameraRig::transition),
            StrictCodecs.optional(CameraShot.CODEC, "inventory").forGetter(CameraRig::inventory),
            StrictCodecs.optional(CameraGlance.CODEC.listOf(), "glances", List.of()).forGetter(CameraRig::glances),
            StrictCodecs.optional(Codec.unboundedMap(Codec.STRING, CameraShot.CODEC), "seats", Map.of()).forGetter(CameraRig::seats),
            StrictCodecs.optional(CameraNeighbors.CODEC, "neighbors", CameraNeighbors.DEFAULT).forGetter(CameraRig::neighbors),
            StrictCodecs.optional(Codec.floatRange(0.0F, 10.0F), "keep_width", 1.7777778F).forGetter(CameraRig::keepWidth),
            StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "interactive_at", 1.0F).forGetter(CameraRig::interactiveAt),
            StrictCodecs.optional(CameraRig.HeldFrom.CODEC, "held_from", CameraRig.HeldFrom.HAND).forGetter(CameraRig::heldFrom),
            StrictCodecs.optional(CameraOrbit.CODEC, "orbit").forGetter(CameraRig::orbit),
            StrictCodecs.optional(CameraBackdrop.CODEC, "backdrop").forGetter(CameraRig::backdrop)
         )
         .apply(instance, CameraRig::new)
   );

   @SuppressWarnings("unused")
   public CameraRig {
      Vector3fc var14 = new Vector3f(position);
      Vector3fc var15 = new Vector3f(target);
      glances = List.copyOf(glances);
      seats = Map.copyOf(seats);
   }

   public CameraRig(
      Vector3fc position,
      Vector3fc target,
      float fov,
      float transition,
      Optional<CameraShot> inventory,
      List<CameraGlance> glances,
      Map<String, CameraShot> seats,
      CameraNeighbors neighbors,
      float keepWidth,
      float interactiveAt
   ) {
      this(
         position,
         target,
         fov,
         transition,
         inventory,
         glances,
         seats,
         neighbors,
         keepWidth,
         interactiveAt,
         CameraRig.HeldFrom.HAND,
         Optional.empty(),
         Optional.empty()
      );
   }

   public CameraRig(
      Vector3fc position,
      Vector3fc target,
      float fov,
      float transition,
      Optional<CameraShot> inventory,
      List<CameraGlance> glances,
      Map<String, CameraShot> seats,
      CameraNeighbors neighbors,
      float keepWidth
   ) {
      this(position, target, fov, transition, inventory, glances, seats, neighbors, keepWidth, 1.0F);
   }

   public CameraRig(
      Vector3fc position,
      Vector3fc target,
      float fov,
      float transition,
      Optional<CameraShot> inventory,
      List<CameraGlance> glances,
      Map<String, CameraShot> seats,
      CameraNeighbors neighbors
   ) {
      this(position, target, fov, transition, inventory, glances, seats, neighbors, 1.7777778F);
   }

   public CameraRig(
      Vector3fc position,
      Vector3fc target,
      float fov,
      float transition,
      Optional<CameraShot> inventory,
      List<CameraGlance> glances,
      Map<String, CameraShot> seats
   ) {
      this(position, target, fov, transition, inventory, glances, seats, CameraNeighbors.DEFAULT, 1.7777778F);
   }

   public static CameraRig of(Vector3fc position, Vector3fc target) {
      return new CameraRig(position, target, 0.0F, DEFAULT.transition, Optional.empty(), List.of(), Map.of(), CameraNeighbors.DEFAULT, 1.7777778F, 1.0F);
   }

   public CameraRig forHeld() {
      if (this.position.equals(DEFAULT.position) && this.target.equals(DEFAULT.target)) {
         float time = this.transition == DEFAULT.transition ? HELD.transition : this.transition;
         return new CameraRig(
            HELD.position,
            HELD.target,
            this.fov,
            time,
            this.inventory,
            this.glances,
            this.seats,
            this.neighbors,
            this.keepWidth,
            this.interactiveAt,
            this.heldFrom,
            this.orbit,
            this.backdrop
         );
      } else {
         return this;
      }
   }

   public CameraRig withInventoryShot(CameraShot shot) {
      return new CameraRig(
         this.position,
         this.target,
         this.fov,
         this.transition,
         Optional.of(shot),
         this.glances,
         this.seats,
         this.neighbors,
         this.keepWidth,
         this.interactiveAt,
         this.heldFrom,
         this.orbit,
         this.backdrop
      );
   }

   public CameraRig withGlance(CameraGlance glance) {
      List<CameraGlance> all = new ArrayList<>(this.glances);
      all.add(glance);
      return new CameraRig(
         this.position,
         this.target,
         this.fov,
         this.transition,
         this.inventory,
         all,
         this.seats,
         this.neighbors,
         this.keepWidth,
         this.interactiveAt,
         this.heldFrom,
         this.orbit,
         this.backdrop
      );
   }

   public CameraRig withSeat(String seat, CameraShot shot) {
      Map<String, CameraShot> all = new HashMap<>(this.seats);
      all.put(seat, shot);
      return new CameraRig(
         this.position,
         this.target,
         this.fov,
         this.transition,
         this.inventory,
         this.glances,
         all,
         this.neighbors,
         this.keepWidth,
         this.interactiveAt,
         this.heldFrom,
         this.orbit,
         this.backdrop
      );
   }

   public CameraRig withNeighbors(CameraNeighbors value) {
      return new CameraRig(
         this.position,
         this.target,
         this.fov,
         this.transition,
         this.inventory,
         this.glances,
         this.seats,
         value,
         this.keepWidth,
         this.interactiveAt,
         this.heldFrom,
         this.orbit,
         this.backdrop
      );
   }

   public CameraRig withKeepWidth(float value) {
      return new CameraRig(
         this.position,
         this.target,
         this.fov,
         this.transition,
         this.inventory,
         this.glances,
         this.seats,
         this.neighbors,
         value,
         this.interactiveAt,
         this.heldFrom,
         this.orbit,
         this.backdrop
      );
   }

   public CameraRig withInteractiveAt(float value) {
      return new CameraRig(
         this.position,
         this.target,
         this.fov,
         this.transition,
         this.inventory,
         this.glances,
         this.seats,
         this.neighbors,
         this.keepWidth,
         value,
         this.heldFrom,
         this.orbit,
         this.backdrop
      );
   }

   public CameraRig withHeldFrom(CameraRig.HeldFrom value) {
      return new CameraRig(
         this.position,
         this.target,
         this.fov,
         this.transition,
         this.inventory,
         this.glances,
         this.seats,
         this.neighbors,
         this.keepWidth,
         this.interactiveAt,
         value,
         this.orbit,
         this.backdrop
      );
   }

   public CameraRig withOrbit(CameraOrbit value) {
      return new CameraRig(
         this.position,
         this.target,
         this.fov,
         this.transition,
         this.inventory,
         this.glances,
         this.seats,
         this.neighbors,
         this.keepWidth,
         this.interactiveAt,
         this.heldFrom,
         Optional.of(value),
         this.backdrop
      );
   }

   public CameraRig withBackdrop(CameraBackdrop value) {
      return new CameraRig(
         this.position,
         this.target,
         this.fov,
         this.transition,
         this.inventory,
         this.glances,
         this.seats,
         this.neighbors,
         this.keepWidth,
         this.interactiveAt,
         this.heldFrom,
         this.orbit,
         Optional.of(value)
      );
   }

   public Optional<CameraGlance> glance(String id) {
      return this.glances.stream().filter(glance -> glance.id().equals(id)).findFirst();
   }

   public enum HeldFrom implements StringRepresentable {
      HAND("hand"),
      BELOW("below");

      public static final Codec<CameraRig.HeldFrom> CODEC = StringRepresentable.fromEnum(CameraRig.HeldFrom::values);
      private final String name;

      HeldFrom(String name) {
         this.name = name;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
