package com.aura.lamplight.ambrosia.stations.impl.client.entity;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.scene.entity.EntityGesture;
import com.aura.lamplight.ambrosia.stations.api.scene.entity.EntityOptions;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusInput;
import com.aura.lamplight.client.mixin.ambrosia.stations.ModelPartAccessor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class EntityPoses {
   private static final EntityPoses INSTANCE = new EntityPoses();
   private static final float MAX_TURN = 65.0F;
   private static final float MAX_DOWN = 50.0F;
   private static final float MAX_UP = 40.0F;
   private static final float FOLLOW = 7.0F;
   private static final float BLEND = 4.0F;
   private static final Map<ModelPart, String> PART_NAMES = Collections.synchronizedMap(new WeakHashMap<>());
   private final Map<Model<?>, Map<String, ModelPart>> modelParts = new WeakHashMap<>();
   private final Map<Object, EntityPoses.Drawn> drawn = new WeakHashMap<>();
   private final Map<Integer, EntityPoses.Playing> playing = new HashMap<>();
   private final Map<Integer, EntityPoses.Attention> attention = new HashMap<>();
   private final Map<Integer, EntityPoses.Look> looks = new HashMap<>();
   private final Map<Integer, EntityPoses.CodeLook> codeLooks = new HashMap<>();
   private long ticks;
   private Entity drawing;
   private float savedHeadYaw;
   private float savedHeadYawO;
   private float savedPitch;
   private float savedPitchO;
   private boolean headTurned;
   private final Map<ModelPart, PartPose> posed = new IdentityHashMap<>();

   private EntityPoses() {
   }

   public static EntityPoses get() {
      return INSTANCE;
   }

   public static void named(Map<String, ModelPart> children) {
      if (!children.isEmpty()) {
         for (Entry<String, ModelPart> child : children.entrySet()) {
            PART_NAMES.put(child.getValue(), child.getKey());
         }
      }
   }

   public void lookAt(Entity entity, Supplier<Vec3> target, float seconds) {
      this.codeLooks.put(entity.getId(), new EntityPoses.CodeLook(target, this.ticks + Math.max(1L, Math.round(seconds * 20.0F))));
   }

   private float now(float partialTick) {
      return ((float)this.ticks + partialTick) / 20.0F;
   }

   public void play(Entity entity, String name, EntityGesture gesture) {
      this.playing.put(entity.getId(), new EntityPoses.Playing(name, gesture, this.now(0.0F), false, -1.0F));
   }

   public void stop(Entity entity) {
      EntityPoses.Playing current = this.playing.get(entity.getId());
      if (current != null) {
         this.playing.put(entity.getId(), current.stopped(this.now(0.0F)));
      }
   }

   public String playingOn(Entity entity) {
      EntityPoses.Playing current = this.playing.get(entity.getId());
      return current != null && !(current.stopAt >= 0.0F) ? current.name : null;
   }

   public void tick(Collection<ClientStation> stations) {
      this.ticks++;
      this.attention.clear();
      Map<Integer, EntityGesture> idleNow = new HashMap<>();
      Map<Integer, String> idleNames = new HashMap<>();

      for (ClientStation station : stations) {
         if (station.isEntity() && station.isInSession() && station.scene() != null) {
            Entity entity = station.entity().orElse(null);
            if (entity != null) {
               EntityOptions options = station.scene().definition().entity();

               try {
                  Vec3 target = target(station, entity, options.look());
                  if (target != null || options.look() == EntityOptions.Look.AHEAD) {
                     this.attention.put(entity.getId(), new EntityPoses.Attention(options.look(), target));
                  }
               } catch (RuntimeException e) {
                  StationsMod.LOGGER.error("Look of entity station {} failed", station.type().id(), e);
               }

               if (options.idle().isPresent()) {
                  options.gesture(options.idle().get()).ifPresent(gesture -> {
                     idleNow.put(entity.getId(), gesture);
                     idleNames.put(entity.getId(), options.idle().get());
                  });
               }
            }
         }
      }

      if (!this.codeLooks.isEmpty()) {
         Iterator<Entry<Integer, EntityPoses.CodeLook>> looking = this.codeLooks.entrySet().iterator();

         while (looking.hasNext()) {
            Entry<Integer, EntityPoses.CodeLook> entry = looking.next();
            Vec3 target = null;
            if (this.ticks <= entry.getValue().until) {
               try {
                  target = entry.getValue().target.get();
               } catch (RuntimeException e) {
                  StationsMod.LOGGER.error("Entity look asked by code failed", e);
               }
            }

            if (target == null) {
               looking.remove();
            } else {
               this.attention.put(entry.getKey(), new EntityPoses.Attention(EntityOptions.Look.HELD, target));
            }
         }
      }

      float time = this.now(0.0F);
      Iterator<Entry<Integer, EntityPoses.Playing>> iterator = this.playing.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<Integer, EntityPoses.Playing> entry = iterator.next();
         EntityPoses.Playing current = entry.getValue();
         float age = time - current.start;
         boolean over = current.stopAt >= 0.0F ? time - current.stopAt > current.gesture.fade() : !current.gesture.loop() && age > current.gesture.seconds();
         if (over || current.idle && current.stopAt < 0.0F && !idleNow.containsKey(entry.getKey())) {
            if (over) {
               iterator.remove();
            } else {
               entry.setValue(current.stopped(time));
            }
         }
      }

      for (Entry<Integer, EntityGesture> idle : idleNow.entrySet()) {
         if (!this.playing.containsKey(idle.getKey())) {
            this.playing.put(idle.getKey(), new EntityPoses.Playing(idleNames.get(idle.getKey()), idle.getValue(), time, true, -1.0F));
         }
      }

      if (this.looks.size() > this.attention.size()) {
         this.looks.keySet().removeIf(id -> !this.attention.containsKey(id) && this.looks.get(id).weight <= 0.01F);
      }
   }

   public void reset() {
      this.playing.clear();
      this.drawn.clear();
      this.codeLooks.clear();
      this.attention.clear();
      this.looks.clear();
   }

   private static Vec3 target(ClientStation station, Entity entity, EntityOptions.Look look) {
      switch (look) {
         case FREE:
         case AHEAD:
            return null;
         case HELD:
            Vec3 held = heldOut(station);
            if (held != null) {
               return held;
            }
         default:
            Minecraft minecraft = Minecraft.getInstance();
            return station.isFocused() && minecraft.player != null ? minecraft.player.getEyePosition() : BodyAnimator.get().workerEyes(station);
      }
   }

   private static Vec3 heldOut(ClientStation station) {
      Minecraft minecraft = Minecraft.getInstance();
      if (station.isFocused() && minecraft.player != null) {
         boolean carrying = !minecraft.player.containerMenu.getCarried().isEmpty();
         FocusInput.Work work = FocusInput.get().work(station);
         if (work == null || !work.worked() && !carrying) {
            if (carrying) {
               float plane = station.scene().definition().workPlane();
               return FocusInput.get().cursorOn(station, plane).map(at -> station.toWorld(at.x(), at.y(), at.z())).orElse(null);
            } else {
               return null;
            }
         } else {
            return station.toWorld(work.point().x(), work.point().y(), work.point().z());
         }
      } else {
         return BodyAnimator.get().heldOut(station);
      }
   }

   private static boolean idle() {
      return INSTANCE.playing.isEmpty() && INSTANCE.attention.isEmpty() && INSTANCE.looks.isEmpty();
   }

   public void beginDraw(LivingEntity entity, float partialTick) {
      this.drawing = null;
      this.headTurned = false;
      if (!idle()) {
         this.drawing = entity;
         EntityPoses.Attention wanted = this.attention.get(entity.getId());
         EntityPoses.Look look = this.looks.get(entity.getId());
         if (wanted != null || look != null) {
            float ownYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
            float ownPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
            float body = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            long time = System.nanoTime();
            if (look == null) {
               look = new EntityPoses.Look();
               look.yaw = ownYaw;
               look.pitch = ownPitch;
               look.last = time;
               this.looks.put(entity.getId(), look);
            }

            float dt = Math.min((float)(time - look.last) / 1.0E9F, 0.1F);
            look.last = time;
            float targetYaw = body;
            float targetPitch = 0.0F;
            if (wanted != null && wanted.target != null) {
               Vec3 eyes = entity.getEyePosition(partialTick);
               Vec3 to = wanted.target.subtract(eyes);
               double flat = Math.sqrt(to.x * to.x + to.z * to.z);
               targetYaw = (float)(Mth.atan2(to.z, to.x) * 180.0F / (float)Math.PI) - 90.0F;
               targetPitch = (float)(-(Mth.atan2(to.y, flat) * 180.0F / (float)Math.PI));
            }

            targetYaw = body + Clamp.clamp(Mth.wrapDegrees(targetYaw - body), -65.0F, 65.0F);
            targetPitch = Clamp.clamp(targetPitch, -40.0F, 50.0F);
            float follow = 1.0F - (float)Math.exp(-7.0F * dt);
            look.yaw = look.yaw + Mth.wrapDegrees(targetYaw - look.yaw) * follow;
            look.pitch = look.pitch + (targetPitch - look.pitch) * follow;
            float blend = 1.0F - (float)Math.exp(-4.0F * dt);
            look.weight = look.weight + ((wanted != null ? 1.0F : 0.0F) - look.weight) * blend;
            this.savedHeadYaw = entity.yHeadRot;
            this.savedHeadYawO = entity.yHeadRotO;
            this.savedPitch = entity.getXRot();
            this.savedPitchO = entity.xRotO;
            float yaw = ownYaw + Mth.wrapDegrees(look.yaw - ownYaw) * look.weight;
            float pitch = Mth.lerp(look.weight, ownPitch, look.pitch);
            entity.yHeadRot = yaw;
            entity.yHeadRotO = yaw;
            entity.setXRot(pitch);
            entity.xRotO = pitch;
            this.headTurned = true;
         }
      }
   }

   public void extracted(Entity entity, Object state, float partialTick) {
      if (entity == this.drawing) {
         if (this.headTurned) {
            LivingEntity living = (LivingEntity)entity;
            living.yHeadRot = this.savedHeadYaw;
            living.yHeadRotO = this.savedHeadYawO;
            living.setXRot(this.savedPitch);
            living.xRotO = this.savedPitchO;
            this.headTurned = false;
         }

         if (state != null && this.playing.containsKey(entity.getId())) {
            this.drawn.put(state, new EntityPoses.Drawn(entity.getId(), partialTick));
         }

         this.drawing = null;
      }
   }

   public void pose(Object state, Model<?> model) {
      if (!this.playing.isEmpty() && !this.drawn.isEmpty()) {
         EntityPoses.Drawn of = this.drawn.get(state);
         EntityPoses.Playing current = of == null ? null : this.playing.get(of.entity());
         if (current != null) {
            float time = this.now(of.partialTick());
            float age = time - current.start;
            EntityGesture gesture = current.gesture;
            float weight = 1.0F;
            if (gesture.fade() > 0.0F) {
               weight = Math.min(weight, age / gesture.fade());
               if (!gesture.loop()) {
                  weight = Math.min(weight, (gesture.seconds() - age) / gesture.fade());
               }

               if (current.stopAt >= 0.0F) {
                  weight = Math.min(weight, 1.0F - (time - current.stopAt) / gesture.fade());
               }
            } else if (current.stopAt >= 0.0F) {
               weight = 0.0F;
            }

            weight = Clamp.clamp(weight, 0.0F, 1.0F);
            if (!(weight <= 0.0F)) {
               float at = gesture.loop() ? age % gesture.seconds() : Math.min(age, gesture.seconds());
               Map<String, ModelPart> parts = this.parts(model);
               Vector3f value = new Vector3f();

               for (Entry<String, EntityGesture.Track> track : gesture.parts().entrySet()) {
                  ModelPart part = parts.get(track.getKey());
                  if (part != null) {
                     this.posed.putIfAbsent(part, part.storePose());
                     if (!track.getValue().rotate().isEmpty()) {
                        EntityGesture.sample(track.getValue().rotate(), at, value).mul(weight * (float) (Math.PI / 180.0));
                        part.xRot = part.xRot + value.x;
                        part.yRot = part.yRot + value.y;
                        part.zRot = part.zRot + value.z;
                     }

                     if (!track.getValue().move().isEmpty()) {
                        EntityGesture.sample(track.getValue().move(), at, value).mul(weight);
                        part.x = part.x + value.x;
                        part.y = part.y - value.y;
                        part.z = part.z + value.z;
                     }
                  }
               }
            }
         }
      }
   }

   public void endPose() {
      if (!this.posed.isEmpty()) {
         this.posed.forEach(ModelPart::loadPose);
         this.posed.clear();
      }
   }

   private Map<String, ModelPart> parts(Model<?> model) {
      Map<String, ModelPart> parts = this.modelParts.get(model);
      if (parts != null) {
         return parts;
      }

      parts = new HashMap<>();
      List<ModelPart> found = new ArrayList<>();

      for (Class<?> type = model.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
         for (Field field : type.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && ModelPart.class.isAssignableFrom(field.getType())) {
               try {
                  field.setAccessible(true);
                  if (field.get(model) instanceof ModelPart part) {
                     found.add(part);
                  }
               } catch (ReflectiveOperationException | RuntimeException var11) {
               }
            }
         }
      }

      for (ModelPart part : found) {
         collect(part, PART_NAMES.get(part), parts, 0);
      }

      this.modelParts.put(model, parts);
      return parts;
   }

   private static void collect(ModelPart part, String name, Map<String, ModelPart> parts, int depth) {
      if (depth <= 8) {
         if (name != null) {
            parts.putIfAbsent(name, part);
         }

         Map<String, ModelPart> children = ((ModelPartAccessor)(Object)part).stations$children();

         for (Entry<String, ModelPart> child : children.entrySet()) {
            collect(child.getValue(), child.getKey(), parts, depth + 1);
         }
      }
   }

   private record Attention(EntityOptions.Look look, Vec3 target) {
   }

   private record CodeLook(Supplier<Vec3> target, long until) {
   }

   private record Drawn(int entity, float partialTick) {
   }

   private static final class Look {
      float yaw;
      float pitch;
      float weight;
      long last;
   }

   private record Playing(String name, EntityGesture gesture, float start, boolean idle, float stopAt) {
      EntityPoses.Playing stopped(float now) {
         return this.stopAt >= 0.0F ? this : new EntityPoses.Playing(this.name, this.gesture, this.start, this.idle, now);
      }
   }
}
