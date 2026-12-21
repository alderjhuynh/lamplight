package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.api.client.StationsSounds;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.FeedbackOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.SoundCue;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.Vec3;

public final class UiSounds {
   private static final float SOFT = 3.0F;
   private static final float HARD = 40.0F;

   private UiSounds() {
   }

   public static void pickUp(Vec3 at) {
      play(FeedbackOptions.Cue.PICK_UP, null, StationsSounds.PICK_UP, at, 0.5F, 1.1F);
   }

   public static void putDown(Vec3 at) {
      play(FeedbackOptions.Cue.PUT_DOWN, null, StationsSounds.PUT_DOWN, at, 0.5F, 0.95F);
   }

   public static void grab(String node, Vec3 at) {
      play(FeedbackOptions.Cue.GRAB, node, StationsSounds.GRAB, at, 0.5F, 1.3F);
   }

   public static void setDown(String node, Vec3 at) {
      play(FeedbackOptions.Cue.SET_DOWN, node, StationsSounds.SET_DOWN, at, 0.5F, 1.4F);
   }

   public static void toggle(String node, Vec3 at, boolean on) {
      play(FeedbackOptions.Cue.TOGGLE, node, StationsSounds.TOGGLE, at, 0.5F, on ? 0.65F : 0.55F);
   }

   public static void button(String node, Vec3 at) {
      play(FeedbackOptions.Cue.BUTTON, node, StationsSounds.BUTTON, at, 0.5F, 0.9F);
   }

   public static void detent(String node, Vec3 at, float position) {
      play(FeedbackOptions.Cue.DETENT, node, StationsSounds.DETENT, at, 0.4F, 1.6F + position * 0.3F);
   }

   public static void landed(Vec3 at, ItemStack stack, float speed, float mass, boolean flat) {
      float hard = Clamp.clamp((speed - 3.0F) / 37.0F, 0.0F, 1.0F);
      if (stack.getItem() instanceof BlockItem block) {
         SoundType sound = block.getBlock().defaultBlockState().getSoundType();
         play(FeedbackOptions.Cue.LANDING, null, sound.getPlaceSound(), at, 0.25F + 0.2F * hard, sound.getPitch() * 0.8F);
         return;
      }

      if (flat) {
         play(FeedbackOptions.Cue.LANDING, null, StationsSounds.SET_DOWN, at, 0.3F + 0.2F * hard, 1.5F);
      } else {
         float heavy = Clamp.clamp((float)(Math.log(Math.max(mass, 0.3F) / 0.3F) / Math.log(100.0)), 0.0F, 1.0F);
         play(FeedbackOptions.Cue.LANDING, null, StationsSounds.PUT_DOWN, at, 0.35F + 0.25F * hard + 0.1F * heavy, 1.35F - 0.55F * heavy);
      }
   }

   static void pour(String node, Vec3 at, float flow, float fill) {
      play(FeedbackOptions.Cue.POUR, node, StationsSounds.POUR, at, 0.2F + 0.35F * flow, 0.95F + 0.55F * fill);
   }

   private static void play(FeedbackOptions.Cue cue, String node, SoundEvent sound, Vec3 at, float volume, float pitch) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && FocusController.get().options().sounds()) {
         SoundCue wanted = wanted(cue, node);
         if (wanted != null) {
            if (wanted.silent()) {
               return;
            }

            sound = wanted.sound().<SoundEvent>map(SoundEvent::createVariableRangeEvent).orElse(sound);
            volume *= wanted.volume();
            pitch *= wanted.pitch();
         }

         minecraft.getSoundManager().play(new SimpleSoundInstance(sound, SoundSource.BLOCKS, volume, pitch, minecraft.level.getRandom(), at.x, at.y, at.z));
      }
   }

   private static SoundCue wanted(FeedbackOptions.Cue cue, String node) {
      ClientStation station = FocusController.get().station();
      SceneInstance scene = station == null ? null : station.scene();
      if (scene == null) {
         return null;
      }

      if (node != null) {
         NodeInstance instance = scene.node(node);
         SoundCue own = instance == null ? null : instance.definition().feedback().sounds().get(cue);
         if (own != null) {
            return own;
         }
      }

      return scene.definition().feedback().sounds().get(cue);
   }
}
