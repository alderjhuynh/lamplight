package com.aura.lamplight.ambrosia.stations.impl.client.fx;

import com.aura.lamplight.ambrosia.stations.api.client.ParticleStyle;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectStep;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientRegistry;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityCues;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class EffectPlayer {
   public static final String OTHER = "other";
   public static final String X = "x";
   public static final String Y = "y";
   public static final String Z = "z";
   public static final String SPEED = "speed";

   private EffectPlayer() {
   }

   public static CompoundTag data(String other, Vector3fc point, float speed) {
      CompoundTag data = new CompoundTag();
      if (other != null) {
         data.putString("other", other);
      }

      if (point != null) {
         data.putFloat("x", point.x());
         data.putFloat("y", point.y());
         data.putFloat("z", point.z());
      }

      if (speed > 0.0F) {
         data.putFloat("speed", speed);
      }

      return data;
   }

   public static void play(ClientStation station, EffectDefinition effect, String node, CompoundTag data) {
      if (station.scene() != null) {
         String other = (String)data.getString("other").orElse(null);
         Vector3f point = data.getFloat("x").isPresent()
            ? new Vector3f(data.getFloatOr("x", 0.0F), data.getFloatOr("y", 0.0F), data.getFloatOr("z", 0.0F))
            : null;
         float speed = data.getFloatOr("speed", 0.0F);

         for (EffectStep step : effect.steps()) {
            String target = target(step, node, other);
            if (step instanceof EffectStep.Particles particles) {
               particles(station, particles, target, point, data);
            } else if (step instanceof EffectStep.Sound sound) {
               sound(station, sound, target, point, speed);
            } else if (step instanceof EffectStep.Light light) {
               NodeInstance instance = node(station, target);
               if (instance != null) {
                  instance.flare(light.level(), light.seconds());
               }
            } else if (step instanceof EffectStep.Shake shake) {
               NodeInstance instance = node(station, target);
               if (instance != null) {
                  instance.shake(shake.pixels(), shake.seconds());
               }
            } else if (step instanceof EffectStep.Emit emit) {
               NodeInstance instance = node(station, target);
               if (instance != null) {
                  instance.emitFor(emit.seconds());
               }
            } else if (step instanceof EffectStep.Ripple ripple) {
               ripple(station, ripple, target, point);
            } else if (EntityCues.isEntityStep(step)) {
               EntityCues.play(station, step);
            }
         }
      }
   }

   private static String target(EffectStep step, String node, String other) {
      EffectStep.At at;
      if (step instanceof EffectStep.Particles particles) {
         at = particles.at();
      } else if (step instanceof EffectStep.Sound sound) {
         at = sound.at();
      } else if (step instanceof EffectStep.Light light) {
         at = light.at();
      } else if (step instanceof EffectStep.Shake shake) {
         at = shake.at();
      } else if (step instanceof EffectStep.Emit emit) {
         at = emit.at();
      } else if (step instanceof EffectStep.Ripple ripple) {
         at = ripple.at();
      } else {
         at = EffectStep.At.NODE;
      }

      return at == EffectStep.At.OTHER && other != null ? other : node;
   }

   private static NodeInstance node(ClientStation station, String id) {
      return id != null && station.scene() != null ? station.scene().node(id) : null;
   }

   private static Vector3f place(ClientStation station, EffectStep.At at, String target, Vector3fc point) {
      if (at == EffectStep.At.POINT && point != null) {
         return new Vector3f(point);
      }

      NodeInstance instance = node(station, target);
      return instance != null ? instance.matrix().getTranslation(new Vector3f()) : new Vector3f(8.0F, station.scene().definition().workPlane(), 8.0F);
   }

   private static void particles(ClientStation station, EffectStep.Particles step, String target, Vector3fc point, CompoundTag data) {
      int color = step.color().orElse(data.getIntOr("color", 0));
      Vector3f velocity = step.velocity().<Vector3f>map(Vector3f::new).orElse(null);
      switch (step.where()) {
         case IN_LIQUID:
            station.spawnInLiquid(step.style(), target, step.count(), color, velocity != null ? velocity : new Vector3f());
            break;
         case ON_LIQUID:
            station.spawnOnLiquid(step.style(), target, step.count(), color, velocity != null ? velocity : new Vector3f(0.0F, 2.0F, 0.0F));
            break;
         case LIQUID_EDGE:
            station.spawnAtLiquidEdge(step.style(), target, step.count(), color, 1.0F);
            break;
         default:
            Vector3f at = place(station, step.at(), target, point).add(step.offset());
            if (velocity == null) {
               ParticleStyle style = ClientRegistry.particle(step.style());
               velocity = new Vector3f(0.0F, style != null && style.gravity() > 20.0F ? 16.0F : 2.0F, 0.0F);
            }

            station.spawnParticles(step.style(), at, velocity, step.spread(), step.count(), color);
      }
   }

   private static void sound(ClientStation station, EffectStep.Sound step, String target, Vector3fc point, float speed) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null) {
         Vector3f at = place(station, step.at(), target, point);
         Vec3 world = station.toWorld(at.x, at.y, at.z);
         float pitch = Math.max(0.1F, step.pitch() * (1.0F + step.pitchBySpeed() * speed / 100.0F));
         minecraft.getSoundManager()
            .play(
               new SimpleSoundInstance(
                  SoundEvent.createVariableRangeEvent(step.sound()),
                  SoundSource.BLOCKS,
                  step.volume(),
                  pitch,
                  minecraft.level.getRandom(),
                  world.x,
                  world.y,
                  world.z
               )
            );
      }
   }

   private static void ripple(ClientStation station, EffectStep.Ripple step, String target, Vector3fc point) {
      NodeInstance instance = node(station, target);
      if (instance != null && !instance.definition().tank().isEmpty()) {
         Box inner = instance.definition().tank().get().inner();
         float x = (inner.from().x() + inner.to().x()) * 0.5F;
         float z = (inner.from().z() + inner.to().z()) * 0.5F;
         if (point != null) {
            Vector3f local = new Matrix4f(instance.matrix()).invert().transformPosition(new Vector3f(point));
            x = local.x;
            z = local.z;
         }

         instance.ripple(x, z, step.strength());
      }
   }
}
