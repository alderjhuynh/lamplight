package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationsParticles;
import com.aura.lamplight.ambrosia.stations.api.client.NodeView;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.cookinganims.station.CookingPotStation;
import com.aura.lamplight.ambrosia.cookinganims.station.ScrollPot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

final class PotScroll {
   private static final float HANG_TIME = 0.45F;
   private static final float HANG_FROM = 4.0F;
   private static final float SWAY = 12.0F;
   private static final float BOB = 0.25F;
   private static final float GLOW_RATE = 1.6F;
   private static final float RIM = 9.0F;
   private static final float RIM_HALF = 4.6F;
   private static final float FLAME_HALF = 5.6F;
   private static final float FLAME_SPREAD = 0.7F;
   private static final float FLAME_FROM = 0.2F;
   private static final Vector3f FLAME_UP = new Vector3f(0.0F, 1.6F, 0.0F);
   private static final int FROST = -2099457;
   private static final int SPARK = -4920065;
   private static final int HOLY = -8070;
   private static final Vector3f SLOW_UP = new Vector3f(0.0F, 1.2F, 0.0F);
   private static final Vector3f STILL = new Vector3f();
   private static final float GLUTTONY_BOIL = 1.7F;
   private ItemStack shown = ItemStack.EMPTY;
   private Identifier school;
   private int color = -1;
   private float hangAge = Float.NaN;
   private float time;
   private float glow;
   private float effect;
   private float sparkWait;
   private Item badgeItem;
   private Identifier badgeSchool;

   void ready(StationView view) {
      view.node("badge_scroll").ifPresent(node -> node.setOnTop(true));
      this.shown = view.state().getItem(CookingPotStation.SCROLL_SLOT).copy();
      this.read(view);
      this.hangAge = Float.NaN;
      this.badgeItem = null;
      this.badgeSchool = null;
   }

   private void read(StationView view) {
      ScrollPot pot = ScrollPot.of(view.level().getBlockEntity(view.pos()));
      this.school = pot != null && !this.shown.isEmpty() ? pot.cookinganims$schoolOf(this.shown) : null;
      this.color = 0xFF000000 | (pot != null && this.school != null ? pot.cookinganims$colorOf(this.school) : 16777215);
   }

   void refresh(StationView view, boolean quiet) {
      ItemStack now = view.state().getItem(CookingPotStation.SCROLL_SLOT);
      if (!ItemStack.matches(now, this.shown)) {
         this.shown = now.copy();
         this.read(view);
         if (!this.shown.isEmpty() && !quiet) {
            this.hangAge = 0.0F;
            view.playSound((SoundEvent)SoundEvents.BOOK_PAGE_TURN, "scroll", 0.8F, 0.9F);
            view.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, "scroll", 0.25F, 1.4F);
         }
      }
   }

   float boil() {
      return ScrollPot.GLUTTONY.equals(this.school) ? 1.7F : 1.0F;
   }

   boolean click(StationView view, ItemStack stack) {
      ScrollPot pot = ScrollPot.of(view.level().getBlockEntity(view.pos()));
      if (pot != null && pot.cookinganims$isScroll(stack)) {
         view.sendAction("hang", new CompoundTag());
         return true;
      } else {
         return false;
      }
   }

   void opened(StationView view) {
      LocalPlayer player = Minecraft.getInstance().player;
      ScrollPot pot = ScrollPot.of(view.level().getBlockEntity(view.pos()));
      if (player != null && pot != null && view.openedByUse() && player.inventoryMenu.getCarried().isEmpty() && pot.cookinganims$isScroll(player.getMainHandItem())) {
         CompoundTag how = new CompoundTag();
         how.putBoolean("from_hand", true);
         view.sendAction("hang", how);
      }
   }

   void badge(StationView view, boolean shown, Identifier wanted) {
      view.node("badge_scroll").ifPresent(node -> {
         boolean on = shown && wanted != null && Mth.sin(this.time * 6.0F) > 0.0F;
         node.setVisible(on);
         ScrollPot pot = ScrollPot.of(view.level().getBlockEntity(view.pos()));
         if (on && pot != null && (this.badgeItem == null || !wanted.equals(this.badgeSchool))) {
            this.badgeSchool = wanted;
            this.badgeItem = null;
            pot.cookinganims$scrollsOf(wanted).stream().findFirst().ifPresent(scroll -> {
               this.badgeItem = scroll.getItem();
               node.setVisual(Visual.ofItem(this.badgeItem).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
            });
         }
      });
   }

   void frame(StationView view, float dt, boolean heated, boolean cooking, float surface) {
      this.time += dt;
      NodeView node = (NodeView)view.node("scroll").orElse(null);
      if (node != null) {
         float rise = 0.0F;
         float open = 1.0F;
         if (!Float.isNaN(this.hangAge)) {
            this.hangAge += dt;
            float t = Math.min(1.0F, this.hangAge / 0.45F);
            float eased = t * t * (3.0F - 2.0F * t);
            rise = (1.0F - eased) * -4.0F;
            open = Mth.lerp(eased, 0.2F, 1.0F);
            if (t >= 1.0F) {
               this.hangAge = Float.NaN;
               this.ring(view, node);
            }
         }

         node.moveTo(0.0F, rise + Mth.sin(this.time * 1.3F) * 0.25F, 0.0F, 0.0F);
         node.rotateTo(0.0F, Mth.sin(this.time * 0.7F) * 12.0F, 0.0F, 0.0F);
         node.scaleTo(open, 0.0F);
         if (!this.shown.isEmpty() && this.school != null) {
            RandomSource random = view.level().getRandom();
            this.glow += dt * 1.6F;
            if (this.glow >= 1.0F) {
               this.glow--;
               view.spawnParticles(StationsParticles.GLINT, node.scenePosition(), SLOW_UP, 1.6F, 1, this.color);
            }

            this.school(view, dt, heated, cooking, surface, random);
         }
      }
   }

   private void ring(StationView view, NodeView node) {
      view.spawnParticles(StationsParticles.GLINT, node.scenePosition(), SLOW_UP, 2.2F, 6, this.color);
   }

   private void school(StationView view, float dt, boolean heated, boolean cooking, float surface, RandomSource random) {
      if (ScrollPot.FIRE.equals(this.school)) {
         this.effect += dt * (cooking ? 80.0F : 55.0F);

         while (this.effect >= 1.0F) {
            this.effect--;
            Vector3f at = edge(random, 5.6F + random.nextFloat() * 0.7F, 0.2F + random.nextFloat() * 0.4F);
            view.spawnParticles(CookingAnimsClient.SCROLL_FLAME, at, FLAME_UP, 0.15F, 1, 0);
         }
      } else if (ScrollPot.ICE.equals(this.school)) {
         this.effect += dt * 4.0F;

         while (this.effect >= 1.0F) {
            this.effect--;
            Vector3f at = edge(random, 4.6F, 9.15F);
            if (random.nextBoolean()) {
               world(view, ParticleTypes.SNOWFLAKE, at, 0.0);
            } else {
               view.spawnParticles(StationsParticles.GLINT, at, STILL, 0.1F, 2, -2099457);
            }
         }
      } else if (ScrollPot.LIGHTNING.equals(this.school)) {
         this.sparkWait -= dt;
         if (this.sparkWait <= 0.0F) {
            this.sparkWait = 0.5F + random.nextFloat() * 1.1F;
            Vector3f at = new Vector3f(8.0F + (random.nextFloat() - 0.5F) * 6.0F, surface + 0.3F, 8.0F + (random.nextFloat() - 0.5F) * 6.0F);
            view.spawnParticles(StationsParticles.SPARK, at, new Vector3f(0.0F, 3.0F, 0.0F), 0.8F, 3 + random.nextInt(3), -4920065);
            view.playSound(SoundEvents.REDSTONE_TORCH_BURNOUT, "broth", 0.08F, 1.8F + random.nextFloat() * 0.3F);
         }
      } else if (ScrollPot.HOLY.equals(this.school)) {
         this.effect += dt * 3.0F;

         while (this.effect >= 1.0F) {
            this.effect--;
            Vector3f at = new Vector3f(8.0F + (random.nextFloat() - 0.5F) * 6.5F, surface + 0.2F, 8.0F + (random.nextFloat() - 0.5F) * 6.5F);
            view.spawnParticles(StationsParticles.GLINT, at, new Vector3f(0.0F, 2.0F, 0.0F), 0.2F, 1, -8070);
         }
      } else if (!ScrollPot.GLUTTONY.equals(this.school) && heated) {
         this.effect += dt * 1.5F;

         while (this.effect >= 1.0F) {
            this.effect--;
            Vector3f at = new Vector3f(8.0F + (random.nextFloat() - 0.5F) * 6.0F, surface + 0.3F, 8.0F + (random.nextFloat() - 0.5F) * 6.0F);
            view.spawnParticles(StationsParticles.GLINT, at, SLOW_UP, 0.3F, 1, this.color);
         }
      }
   }

   private static void world(StationView view, ParticleOptions particle, Vector3f at, double rise) {
      view.level().addParticle(particle, view.pos().getX() + at.x / 16.0, view.pos().getY() + at.y / 16.0, view.pos().getZ() + at.z / 16.0, 0.0, rise, 0.0);
   }

   private static Vector3f edge(RandomSource random, float half, float y) {
      float along = (random.nextFloat() * 2.0F - 1.0F) * half;
      float side = random.nextBoolean() ? half : -half;
      return random.nextBoolean() ? new Vector3f(8.0F + along, y, 8.0F + side) : new Vector3f(8.0F + side, y, 8.0F + along);
   }
}
