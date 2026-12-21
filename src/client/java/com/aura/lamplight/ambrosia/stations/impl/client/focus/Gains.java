package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.api.scene.GainOptions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

final class Gains {
   private static final float SETTLE = 0.12F;
   private static final float BUMP_TIME = 0.25F;
   private static final float BUMP = 0.35F;
   private static final float ARC = 26.0F;
   private static final float START_SIZE = 1.4F;
   private static final float FADE = 0.3F;
   private static final int ASIDE_GAP = 6;
   private static final float COUNT_TIME = 1.1F;
   private static final float COUNT_FADE = 0.4F;
   private static final float COUNT_RISE = 7.0F;
   private static final int COUNT_COLOR = 16777215;
   private final ItemStack[] last = new ItemStack[36];
   private ItemStack lastCarried = ItemStack.EMPTY;
   private boolean fresh = true;
   private final List<Gains.Pending> pending = new ArrayList<>();
   private final List<Gains.Flight> flights = new ArrayList<>();
   private final Map<Integer, Float> bumps = new HashMap<>();
   private long lastFrame = Util.getNanos();

   void reset() {
      this.fresh = true;
      this.pending.clear();
   }

   void watch(Inventory inventory, ItemStack carried, float dt, GainOptions options, Vector2f from) {
      if (this.fresh) {
         this.snapshot(inventory, carried);
         this.fresh = false;
      } else {
         for (int slot = 0; slot < this.last.length; slot++) {
            ItemStack before = this.last[slot];
            ItemStack now = inventory.getItem(slot);
            if (!ItemStack.matches(before, now)) {
               if (ItemStack.isSameItem(before, now)) {
                  this.change(now, now.getCount() - before.getCount(), true, slot);
               } else {
                  if (!before.isEmpty()) {
                     this.change(before, -before.getCount(), true, slot);
                  }

                  if (!now.isEmpty()) {
                     this.change(now, now.getCount(), true, slot);
                  }
               }

               this.last[slot] = now.copy();
            }
         }

         if (!ItemStack.matches(this.lastCarried, carried)) {
            if (ItemStack.isSameItem(this.lastCarried, carried)) {
               this.change(carried, carried.getCount() - this.lastCarried.getCount(), false, -1);
            } else {
               if (!this.lastCarried.isEmpty()) {
                  this.change(this.lastCarried, -this.lastCarried.getCount(), false, -1);
               }

               if (!carried.isEmpty()) {
                  this.change(carried, carried.getCount(), false, -1);
               }
            }

            this.lastCarried = carried.copy();
         }

         Iterator<Gains.Pending> it = this.pending.iterator();

         while (it.hasNext()) {
            Gains.Pending change = it.next();
            change.age += dt;
            if (!(change.age < 0.12F)) {
               it.remove();
               int gained = Math.min(change.net, change.toInventory);
               if (gained > 0 && options.enabled()) {
                  int slot = change.slot >= 0 && FocusScreen.isSlotShown(change.slot) ? change.slot : -1;
                  this.flights.add(new Gains.Flight(change.item.copyWithCount(gained), from, slot, options));
               }
            }
         }
      }
   }

   private void change(ItemStack item, int amount, boolean inInventory, int slot) {
      if (amount != 0) {
         Gains.Pending found = null;

         for (Gains.Pending candidate : this.pending) {
            if (ItemStack.isSameItemSameComponents(candidate.item, item)) {
               found = candidate;
               break;
            }
         }

         if (found == null) {
            found = new Gains.Pending(item);
            this.pending.add(found);
         }

         found.net += amount;
         if (inInventory) {
            found.toInventory += amount;
            if (amount > 0) {
               found.slot = slot;
            }
         }

         found.age = 0.0F;
      }
   }

   private void snapshot(Inventory inventory, ItemStack carried) {
      for (int slot = 0; slot < this.last.length; slot++) {
         this.last[slot] = inventory.getItem(slot).copy();
      }

      this.lastCarried = carried.copy();
   }

   float bump(int slot) {
      Float left = this.bumps.get(slot);
      return left == null ? 0.0F : left / 0.25F;
   }

   float slotScale(int slot) {
      float bump = this.bump(slot);
      return 1.0F + 0.35F * Mth.sin(bump * (float) Math.PI);
   }

   void hide() {
      this.flights.clear();
      this.bumps.clear();
      this.lastFrame = Util.getNanos();
   }

   void render(GuiGraphicsExtractor graphics, Font font, float asideX, float asideY) {
      long now = Util.getNanos();
      float dt = Math.min((float)(now - this.lastFrame) / 1.0E9F, 0.1F);
      this.lastFrame = now;
      this.bumps.replaceAll((slot, left) -> left - dt);
      this.bumps.values().removeIf(left -> left <= 0.0F);
      int aside = 0;
      Iterator<Gains.Flight> it = this.flights.iterator();

      while (it.hasNext()) {
         Gains.Flight flight = it.next();
         boolean landedBefore = flight.age >= flight.time;
         flight.age += dt;
         float toX;
         float toY;
         if (flight.slot >= 0) {
            int[] center = FocusScreen.slotCenter(flight.slot);
            toX = center[0];
            toY = center[1];
         } else {
            toX = asideX;
            toY = asideY - aside * 22;
            aside++;
         }

         if (flight.age >= flight.time && !landedBefore) {
            this.land(flight);
         }

         float end = flight.time + Math.max(flight.hold, flight.slot >= 0 && flight.count != null ? 1.1F : 0.0F);
         if (flight.age >= end) {
            it.remove();
         } else if (flight.slot >= 0 && flight.age >= flight.time) {
            float shown = (flight.age - flight.time) / 1.1F;
            float alpha = Math.min(1.0F, (1.0F - shown) * 1.1F / 0.4F);
            float rise = 7.0F * (1.0F - (1.0F - shown) * (1.0F - shown));
            if (flight.count != null) {
               drawCount(graphics, font, flight.count, toX - font.width(flight.count) / 2.0F, toY - 17.0F - rise, alpha);
            }
         } else {
            float t = Math.min(1.0F, flight.age / flight.time);
            float eased = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
            float x = Mth.lerp(eased, flight.fromX, toX);
            float y = Mth.lerp(eased, flight.fromY, toY) - 26.0F * Mth.sin(t * (float) Math.PI);
            float size = Mth.lerp(eased, 1.4F, 1.0F);
            float alpha = 1.0F;
            if (flight.slot < 0 && flight.age > flight.time + flight.hold - 0.3F) {
               alpha = Math.max(0.0F, (flight.time + flight.hold - flight.age) / 0.3F);
            }

            draw(graphics, flight.stack, x, y, size, alpha);
            if (flight.slot < 0 && flight.age >= flight.time && flight.count != null) {
               float shown = flight.age - flight.time;
               float countAlpha = Math.min(Math.min(1.0F, shown / 0.12F), alpha);
               drawCount(graphics, font, flight.count, x + 11.0F, y - 4.0F, countAlpha);
            }
         }
      }
   }

   private void land(Gains.Flight flight) {
      if (flight.slot >= 0) {
         this.bumps.put(flight.slot, 0.25F);
      }

      if (flight.sound) {
         float pitch = 1.5F + Minecraft.getInstance().level.getRandom().nextFloat() * 0.3F;
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ITEM_PICKUP, pitch, 0.25F));
      }
   }

   private static void draw(GuiGraphicsExtractor graphics, ItemStack stack, float x, float y, float size, float alpha) {
      if (!(alpha <= 0.02F)) {
         Matrix3x2fStack pose = graphics.pose();
         pose.pushMatrix();
         pose.translate(x, y);
         float scale = size * alpha;
         pose.scale(scale, scale);
         graphics.item(stack, -8, -8);
         pose.popMatrix();
      }
   }

   private static void drawCount(GuiGraphicsExtractor graphics, Font font, String count, float x, float y, float alpha) {
      if (count != null) {
         int a = Math.round(alpha * 255.0F);
         if (a >= 5) {
            Matrix3x2fStack pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(Math.round(x), Math.round(y));
            graphics.text(font, count, 0, 0, a << 24 | 16777215, true);
            pose.popMatrix();
         }
      }
   }

   private static final class Flight {
      private final ItemStack stack;
      private final float fromX;
      private final float fromY;
      private final int slot;
      private final float time;
      private final float hold;
      private final boolean sound;
      private final String count;
      private float age;

      private Flight(ItemStack stack, Vector2f from, int slot, GainOptions options) {
         this.stack = stack;
         this.fromX = from.x;
         this.fromY = from.y;
         this.slot = slot;
         this.time = options.time();
         this.hold = slot < 0 ? options.hold() : 0.0F;
         this.sound = options.sound();
         this.count = options.count() ? "+" + stack.getCount() : null;
      }
   }

   private static final class Pending {
      private final ItemStack item;
      private int net;
      private int toInventory;
      private int slot = -1;
      private float age;

      private Pending(ItemStack item) {
         this.item = item.copyWithCount(1);
      }
   }
}
