package com.aura.lamplight.ambrosia.stations.impl.client.entity;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.scene.entity.EntityGesture;
import com.aura.lamplight.ambrosia.stations.api.scene.entity.EntityOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectStep;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStations;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.mixin.ambrosia.stations.LivingEntityInvoker;
import com.aura.lamplight.mixin.ambrosia.stations.MobInvoker;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class EntityCues {
   private static final String STEP = "step";
   private static final String GESTURE = "gesture";

   private EntityCues() {
   }

   public static boolean isEntityStep(EffectStep step) {
      return step instanceof EffectStep.EntitySound || step instanceof EffectStep.EntityEvent || step instanceof EffectStep.Gesture;
   }

   public static void play(ClientStation station, EffectStep step) {
      Entity entity = station.entity().orElse(null);
      if (entity != null) {
         EntityOptions options = station.scene() != null ? station.scene().definition().entity() : EntityOptions.DEFAULT;
         play(entity, step, step instanceof EffectStep.Gesture gesture ? options.gesture(gesture.gesture()).orElse(null) : null);
      }
   }

   public static void play(Entity entity, EffectStep step, EntityGesture gesture) {
      if (step instanceof EffectStep.EntitySound sound) {
         sound(entity, sound);
      } else if (step instanceof EffectStep.EntityEvent event) {
         event(entity, event);
      } else if (step instanceof EffectStep.Gesture named) {
         if ("stop".equals(named.gesture())) {
            EntityPoses.get().stop(entity);
         } else if (gesture != null) {
            EntityPoses.get().play(entity, named.gesture(), gesture);
         } else {
            StationsMod.LOGGER.warn("No entity gesture \"{}\"", named.gesture());
         }
      }
   }

   private static void sound(Entity entity, EffectStep.EntitySound step) {
      SoundEvent sound = step.sound().<SoundEvent>map(BuiltInRegistries.SOUND_EVENT::getValue).orElse(null);
      float volume = 1.0F;
      float pitch = 1.0F;
      if (entity instanceof LivingEntity living) {
         LivingEntityInvoker voice = (LivingEntityInvoker)living;
         volume = voice.stations$soundVolume();
         pitch = voice.stations$voicePitch();
         if (sound == null && step.sound().isEmpty()) {
            sound = step.voice() == EffectStep.Voice.HURT
               ? voice.stations$hurtSound(living.damageSources().generic())
               : (living instanceof Mob mob ? ((MobInvoker)mob).stations$ambientSound() : null);
         }
      }

      if (sound != null && !entity.isSilent()) {
         entity.level()
            .playLocalSound(entity.getX(), entity.getY(), entity.getZ(), sound, entity.getSoundSource(), volume * step.volume(), pitch * step.pitch(), false);
      }
   }

   private static void event(Entity entity, EffectStep.EntityEvent step) {
      if (step.id() >= 0) {
         entity.handleEntityEvent((byte)step.id());
      } else {
         switch (step.event()) {
            case "hearts":
               particles(entity, ParticleTypes.HEART, step.count());
               break;
            case "happy":
               particles(entity, ParticleTypes.HAPPY_VILLAGER, step.count());
               break;
            case "angry":
               particles(entity, ParticleTypes.ANGRY_VILLAGER, step.count());
               break;
            case "smoke":
               particles(entity, ParticleTypes.SMOKE, step.count());
               break;
            case "eat":
               if (entity instanceof Sheep) {
                  entity.handleEntityEvent((byte)10);
               }
               break;
            case "shake":
               if (entity instanceof Wolf) {
                  entity.handleEntityEvent((byte)8);
               }
         }
      }
   }

   private static void particles(Entity entity, ParticleOptions particle, int count) {
      RandomSource random = entity.level().getRandom();

      for (int i = 0; i < count; i++) {
         entity.level()
            .addParticle(
               particle,
               entity.getRandomX(1.0),
               entity.getRandomY() + 0.5,
               entity.getRandomZ(1.0),
               random.nextGaussian() * 0.02,
               random.nextGaussian() * 0.02,
               random.nextGaussian() * 0.02
            );
      }
   }

   public static void share(ClientStation station, EffectDefinition effect) {
      for (EffectStep step : effect.steps()) {
         if (isEntityStep(step)) {
            share(station, step);
         }
      }
   }

   public static void share(ClientStation station, EffectStep step) {
      Entity entity = station.entity().orElse(null);
      if (entity != null && station.isFocused()) {
         EntityGesture gesture = null;
         if (step instanceof EffectStep.Gesture named && station.scene() != null) {
            gesture = station.scene().definition().entity().gestures().get(named.gesture());
         }

         share(entity, step, gesture);
      }
   }

   public static void share(Entity entity, EffectStep step, EntityGesture gesture) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null
         && !(minecraft.player.distanceToSqr(entity) > 196.0)
         && ClientPlatform.INSTANCE.serverHasChannel()
         && ClientStations.get().serverHasFeature(16)) {
         CompoundTag cue = new CompoundTag();
         EffectStep.CODEC.encodeStart(NbtOps.INSTANCE, step).result().ifPresent(tag -> cue.put("step", tag));
         if (cue.contains("step")) {
            if (gesture != null) {
               EntityGesture.CODEC.encodeStart(NbtOps.INSTANCE, gesture).result().ifPresent(tag -> cue.put("gesture", tag));
            }

            if (Packets.EntityCue.sizeOf(cue) <= 2048) {
               ClientPlatform.INSTANCE.sendToServer(new Packets.EntityCue(entity.getId(), cue));
            }
         }
      }
   }

   public static void receive(int entityId, CompoundTag cue) {
      Minecraft minecraft = Minecraft.getInstance();
      Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(entityId);
      if (entity != null && cue.contains("step")) {
         EffectStep step = (EffectStep)EffectStep.CODEC.parse(NbtOps.INSTANCE, cue.get("step")).result().orElse(null);
         if (step != null && isEntityStep(step)) {
            EntityGesture gesture = null;
            if (step instanceof EffectStep.Gesture named) {
               gesture = cue.getCompound("gesture").isPresent()
                  ? (EntityGesture)EntityGesture.CODEC.parse(NbtOps.INSTANCE, cue.get("gesture")).result().orElse(null)
                  : EntityGesture.preset(named.gesture()).orElse(null);
            }

            play(entity, step, gesture);
         }
      }
   }
}
