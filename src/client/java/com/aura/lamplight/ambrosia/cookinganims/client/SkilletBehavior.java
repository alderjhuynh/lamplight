package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationsParticles;
import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.client.NodeView;
import com.aura.lamplight.ambrosia.stations.api.client.StationBehavior;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.client.TrackedHand;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent.Click;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent.Stroke;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.state.StationState.Changes;
import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.FarmersDelightContent;
import com.aura.lamplight.ambrosia.cookinganims.ItemNbt;
import com.aura.lamplight.ambrosia.cookinganims.station.SkilletCooking;
import com.aura.lamplight.ambrosia.cookinganims.station.SkilletStation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import com.aura.lamplight.ambrosia.cookinganims.delight.SkilletBlock;
import com.aura.lamplight.ambrosia.cookinganims.delight.SkilletBlockEntity;

public final class SkilletBehavior implements StationBehavior {
   private static final int PIECES = 4;
   private static final float PILE = 0.6F;
   private static final int SEARED = -4683940;
   private static final float SEAR = 0.7F;
   private static final float TILT = 11.0F;
   private static final float JERK_UP = 1.2F;
   private static final float JERK_BACK = 0.9F;
   private static final float JERK_TIME = 0.07F;
   private static final float SETTLE_TIME = 0.2F;
   private static final float FLIGHT = 0.32F;
   private static final float FLIGHT_STRONG = 0.12F;
   private static final float HEIGHT = 4.5F;
   private static final float HEIGHT_STRONG = 6.0F;
   private static final float STAGGER = 0.03F;
   private static final float CLICK = 0.35F;
   private static final float FLICK = 30.0F;
   private static final float HARDEST = 110.0F;
   private static final float LAND_TIME = 0.2F;
   private static final float LAND_FROM = 4.0F;
   private static final float PIECE_STAGGER = 0.14F;
   private static final float PLAYER_LAND_TIME = 0.32F;
   private static final float AWAY_TIME = 0.3F;
   private static final float AWAY_Z = 12.0F;
   private static final float SEETHE_RATE = 14.0F;
   private static final float SPIT_RATE = 5.0F;
   private static final float VAPOUR_RATE = 1.6F;
   private static final float SMOKE_RATE = 6.0F;
   private static final float SHIMMER_RATE = 1.2F;
   private static final float SHIMMER_EMPTY_RATE = 2.4F;
   private static final float FLOOR = 1.05F;
   private static final float HAND_TAKES = 2.0F;
   private static final float RIM_OUT = 6.2F;
   private static final float RIM_TOP = 2.4F;
   private static final float CRACK_FROM = 6.0F;
   private static final float EGG_SIZE = 3.4F;
   private static final float EDGE = 0.5F;
   private static final float WAITING_SIZZLE = 1.3F;
   private static final float FRY_VOICE = 1.0F;
   private static final float WAITING_POP = 1.4F;
   private static final float POP_HOP = 0.6F;
   private static final float POP_TIME = 0.18F;
   private static final float GLIDE = 0.16F;
   private static final float READY_SWELL = 0.05F;
   private static final float READY_BEAT = 1.3F;
   private static final int READY_GLINTS = 2;
   private static final float WISP_RATE = 1.4F;
   private final SkilletBook pages = new SkilletBook();
   private final RecipeBook book = new RecipeBook(this.pages);
   private final Map<Item, Boolean> usable = new HashMap<>();
   private final RandomSource random = RandomSource.create();
   private final PanOil oil = new PanOil();
   private ItemStack shown = ItemStack.EMPTY;
   private ItemStack doneFor;
   private boolean shownDone;
   private int shownPieces;
   private int shownUnders;
   private float shownUp = -1.0F;
   private float tossedUp = Float.NaN;
   private float lookHeldUntil;
   private boolean quiet = true;
   private boolean inUse;
   private float clock;
   private float tossedAt = -10.0F;
   private float takenByHandAt = Float.NaN;
   private float pressedAt = Float.NaN;
   private float lastY;
   private float lastMove;
   private boolean tossedThisPress;
   private float spit;
   private float seethe;
   private float vapour;
   private float shimmer;
   private float smoke;
   private float sizzle;
   private float fryVoice;
   private float waitingPop;
   private boolean wasWaiting;
   private float readySince = Float.NaN;
   private float wisp;
   private final float[] landAge = new float[8];
   private final float[] landX = new float[8];
   private final float[] landY = new float[8];
   private final float[] landZ = new float[8];
   private final float[] landTime = new float[8];
   private final float[] landHop = new float[8];
   private final boolean[] waitingIn = new boolean[8];
   private final KitchenMotions.Crack[] cracking = new KitchenMotions.Crack[4];
   private final List<SkilletBehavior.Step> steps = new ArrayList<>();

   public SkilletBehavior(StationView view) {
      Arrays.fill(this.landAge, Float.NaN);
   }

   public void onSceneReady(StationView view) {
      this.shown = ItemStack.EMPTY;
      this.shownPieces = 0;
      this.shownUnders = 0;
      this.shownUp = -1.0F;
      this.steps.clear();
      this.quiet = true;
      this.inUse = false;
      this.showCopy(view, false);
      view.node("book_open").ifPresent(node -> node.setPainter(this.book));
      view.node("oil").ifPresent(node -> node.setPainter(this.oil));
      this.refresh(view);
   }

   public void onOpen(StationView view) {
      this.book.opened(view);
      this.usable.clear();
      view.setInventoryFilter(stack -> this.usable.computeIfAbsent(stack.getItem(), item -> SkilletCooking.fries(view.level(), stack)));
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null
         && view.openedByUse()
         && player.inventoryMenu.getCarried().isEmpty()
         && view.level().getBlockEntity(view.pos()) instanceof SkilletBlockEntity skillet
         && SkilletCooking.takes(skillet, player.getMainHandItem())) {
         this.onInventoryShiftClick(view, player.getInventory().getSelectedSlot(), player.getMainHandItem());
      }
   }

   public void onClose(StationView view) {
      this.book.shut(view);
      this.pressedAt = Float.NaN;
   }

   public void onStateChanged(StationView view, Changes changes) {
      this.tossedUp = Float.NaN;
      this.refresh(view);
   }

   public void tick(StationView view) {
      this.refresh(view);

      for (int i = 0; i < 4; i++) {
         view.node("lift_" + i).filter(node -> node.isVisible() && !node.isMoving()).ifPresent(node -> node.setVisible(false));
      }
   }

   private void refresh(StationView view) {
      StationState state = view.state();
      ItemStack inPan = state.getItem(SkilletStation.PAN_SLOT);
      int batch = inPan.isEmpty() ? 0 : Math.max(1, Math.min(inPan.getCount(), 16));
      int pieces = Math.min(batch, 4);
      int unders = Math.min(Math.max(0, batch - 4), 4);
      float up = this.clock < this.lookHeldUntil ? this.shownUp : (Float.isNaN(this.tossedUp) ? state.data().getFloatOr("up", 0.0F) : this.tossedUp);
      boolean sameFood = ItemStack.isSameItemSameComponents(inPan, this.shown)
         || !this.shown.isEmpty() && !inPan.isEmpty() && ItemStack.isSameItemSameComponents(cooked(view, this.shown), inPan);
      if (!sameFood || pieces != this.shownPieces || unders != this.shownUnders || look(up) != look(this.shownUp)) {
         int before = sameFood ? this.shownPieces : 0;
         this.shown = inPan.copy();
         this.shownPieces = pieces;
         this.shownUnders = unders;
         this.shownUp = up;
         float[][] places = new float[pieces][];

         for (int i = 0; i < pieces; i++) {
            places[i] = place(i, pieces);
         }

         if (pieces > 0) {
            this.oil.lay(places, size(pieces));
         }

         for (int i = 0; i < 4; i++) {
            int index = i;
            view.node("piece_" + i).ifPresent(node -> this.drawPiece(view, node, index, index < pieces, false));
            view.node("under_" + i).ifPresent(node -> this.drawPiece(view, node, index, index < unders, true));
         }

         if (!this.quiet) {
            boolean hot = state.data().getBooleanOr("heated", false);
            boolean together = pieces - before > 1 && !FromPlayer.byHand(view);

            for (int i = before; i < pieces; i++) {
               int index = i;
               float delay = (i - before) * 0.14F;
               Vector3f from = together ? FromPlayer.offset(view, 4.0F, i - before, pieces - before) : null;
               Runnable lands = () -> {
                  this.waitingIn[index] = false;
                  this.waitingIn[4 + index] = false;
                  if (index < this.shownPieces) {
                     if (KitchenLooks.isCracked(this.shown) && this.cracks(view, index, from, hot)) {
                        view.node("under_" + index).filter(node -> index < this.shownUnders).ifPresent(node -> {
                           node.setVisible(true);
                           this.land(node, index, true, from);
                        });
                     } else {
                        view.node("piece_" + index).ifPresent(node -> {
                           node.setVisible(true);
                           this.land(node, index, false, from);
                        });
                        view.node("under_" + index).filter(node -> index < this.shownUnders).ifPresent(node -> {
                           node.setVisible(true);
                           this.land(node, index, true, from);
                        });
                        if (hot) {
                           this.after(from == null ? 0.2F : 0.32F, () -> this.hitsTheFat(view));
                        }
                     }
                  }
               };
               if (delay > 0.0F) {
                  this.waitingIn[i] = true;
                  this.waitingIn[4 + i] = true;
                  view.node("piece_" + i).ifPresent(node -> node.setVisible(false));
                  view.node("under_" + i).ifPresent(node -> node.setVisible(false));
                  this.after(delay, lands);
               } else {
                  lands.run();
               }
            }
         }

         this.quiet = false;
      }
   }

   private static int look(float up) {
      return up < 0.0F ? -1 : (up >= 1.0F ? 100 : Mth.floor(up * 12.0F));
   }

   private void drawPiece(StationView view, NodeView node, int index, boolean visible, boolean under) {
      node.setVisible(visible && !this.waitingIn[under ? 4 + index : index]);
      if (visible) {
         ItemStack look = this.shownUp >= 1.0F ? cooked(view, this.shown) : KitchenLooks.opened(this.shown);
         float size = size(this.shownPieces);
         Optional<ItemVoxels.Icon> icon = ItemVoxels.icon(look);
         if (icon.isPresent()) {
            node.setVisual(null);
            node.setShape(ItemVoxels.build(icon.get(), size, List.of(), 0.0F), icon.get().sprite());
         } else {
            node.setShape(null, null);
            node.setVisual(Visual.ofItem(look.getItem()).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
         }

         node.setTint(KitchenLooks.fryingTint(this.shown, cooked(view, this.shown), this.shownUp, -4683940, 0.7F));
         if (!this.landing(index, under) && (!this.tossing() || !node.isMoving())) {
            float[] at = place(index, this.shownPieces);
            node.moveTo(at[0], this.height(under, look), at[1], visible && this.quiet ? 0.0F : 0.16F);
            node.rotateTo(0.0F, yaw(index, under), 0.0F, 0.0F);
         }
      }
   }

   private boolean tossing() {
      return this.clock - this.tossedAt < 0.75F;
   }

   private float height(boolean under, ItemStack look) {
      float lift = !under && this.shownUnders > 0 ? 0.6F : 0.0F;
      return lift + (ItemVoxels.icon(look).isPresent() ? 0.0F : 4.0F);
   }

   private static ItemStack cooked(StationView view, ItemStack raw) {
      return com.aura.lamplight.ambrosia.food.PanFriedFoods.panFry(view.level(), raw).filter(result -> !result.isEmpty()).orElse(raw);
   }

   private static float size(int pieces) {
      return pieces <= 1 ? 9.0F : (pieces == 2 ? 7.5F : 6.5F);
   }

   private static float[] place(int index, int count) {
      index = Math.max(0, Math.min(index, Math.min(count, 4) - 1));

      return switch (count) {
         case 1 -> new float[]{0.0F, 0.0F};
         case 2 -> index == 0 ? new float[]{2.6F, 0.4F} : new float[]{-2.6F, -0.4F};
         case 3 -> new float[][]{{2.8F, 2.2F}, {-2.8F, 2.0F}, {0.2F, -2.8F}}[index];
         default -> new float[][]{{2.9F, 2.9F}, {-2.9F, 2.7F}, {2.7F, -2.9F}, {-2.8F, -2.8F}}[index];
      };
   }

   private static float yaw(int index, boolean under) {
      return (index * 7919 % 41 - 20) * 1.2F + (under ? 35.0F : 0.0F);
   }

   private static int mix(int from, int to, float amount) {
      int color = -16777216;

      for (int shift = 0; shift < 24; shift += 8) {
         int a = from >> shift & 0xFF;
         int b = to >> shift & 0xFF;
         color |= Math.round(a + (b - a) * amount) << shift;
      }

      return color;
   }

   private boolean cracks(StationView view, int index, Vector3f fromPlayer, boolean hot) {
      Optional<NodeView> hand = view.node("hand_" + index);
      Optional<NodeView> spill = view.node("spill_" + index);
      Optional<NodeView> piece = view.node("piece_" + index);
      if (!hand.isEmpty() && !spill.isEmpty() && !piece.isEmpty()) {
         float[] at = place(index, Math.max(1, this.shownPieces));
         float height = 7.05F;
         Vector3f from = fromPlayer != null
            ? new Vector3f(8.0F + at[0] + fromPlayer.x, height, 8.0F + at[1] + fromPlayer.z)
            : (view.isFocused() ? view.cursorOn(height) : Optional.empty()).map(v -> (Vector3f)v).orElse(new Vector3f(8.0F + at[0], height + 2.0F, 8.0F + at[1]));
         Vector3f rim = new Vector3f(14.2F, 2.4F, 8.0F + at[1] * 0.5F);
         int k = index;
         this.waitingIn[k] = true;
         piece.get().setVisible(false);
         if (this.cracking[k] != null) {
            this.cracking[k].stop();
         }

         this.cracking[k] = new KitchenMotions.Crack(
               hand.get(),
               spill.get(),
               this.shown,
               from,
               rim,
               new Vector3f(8.0F + at[0], 0.0F, 8.0F + at[1]),
               () -> 1.05F + this.height(false, this.shown),
               null,
               3.4F,
               size(this.shownPieces),
               false,
               180.0F
            )
            .insideTurn(yaw(index, false))
            .onLanded(() -> {
               this.waitingIn[k] = false;
               if (k < this.shownPieces) {
                  float[] now = place(k, this.shownPieces);
                  piece.get().moveTo(now[0], this.height(false, this.shown), now[1], 0.0F);
                  piece.get().rotateTo(0.0F, yaw(k, false), 0.0F, 0.0F);
                  piece.get().setVisible(true);
               }

               if (hot) {
                  this.hitsTheFat(view);
               }
            });
         return true;
      } else {
         return false;
      }
   }

   private void land(NodeView node, int index, boolean under, Vector3f from) {
      float[] at = place(index, this.shownPieces);
      float y = this.height(under, this.shown);
      int k = under ? 4 + index : index;
      this.landAge[k] = 0.0F;
      this.landX[k] = at[0] + (from == null ? 0.0F : from.x);
      this.landY[k] = y + 4.0F;
      this.landZ[k] = at[1] + (from == null ? 0.0F : from.z);
      this.landTime[k] = from == null ? 0.2F : 0.32F;
      this.landHop[k] = from == null ? 0.8F : 2.0F;
      node.moveTo(this.landX[k], this.landY[k], this.landZ[k], 0.0F);
   }

   private void landings(StationView view, float dt) {
      for (int k = 0; k < this.landAge.length; k++) {
         if (!Float.isNaN(this.landAge[k])) {
            int index = k % 4;
            boolean under = k >= 4;
            this.landAge[k] = this.landAge[k] + dt;
            float t = Math.min(1.0F, this.landAge[k] / this.landTime[k]);
            float[] at = place(index, Math.max(1, this.shownPieces));
            float y = this.height(under, this.shown);
            float eased = t * (2.0F - t);
            float x = Mth.lerp(eased, this.landX[k], at[0]);
            float z = Mth.lerp(eased, this.landZ[k], at[1]);
            float height = Mth.lerp(t, this.landY[k], y) + this.landHop[k] * Mth.sin(t * (float) Math.PI);
            int which = k;
            view.node((under ? "under_" : "piece_") + index).ifPresent(node -> node.moveTo(x, height, z, 0.0F));
            if (t >= 1.0F) {
               this.landAge[which] = Float.NaN;
            }
         }
      }
   }

   private boolean landing(int index, boolean under) {
      return !Float.isNaN(this.landAge[under ? 4 + index : index]);
   }

   public void frame(StationView view, float dt) {
      this.clock += dt;

      for (int i = 0; i < 4; i++) {
         if (this.cracking[i] != null && !this.cracking[i].frame(view, dt)) {
            this.cracking[i] = null;
         }
      }

      if (!this.steps.isEmpty()) {
         List<SkilletBehavior.Step> due = this.steps.stream().filter(step -> step.at() <= this.clock).toList();
         this.steps.removeAll(due);
         due.forEach(step -> step.run().run());
      }

      boolean copy = view.isBlockHidden();
      if (copy != this.inUse) {
         this.inUse = copy;
         this.showCopy(view, copy);
      }

      this.landings(view, dt);
      this.frying(view, dt);
      this.readyGlow(view, dt);
      this.book.frame(view, dt);
   }

   private void showCopy(StationView view, boolean shown) {
      BlockState state = view.level().getBlockState(view.pos());
      boolean stand = state.hasProperty(SkilletBlock.SUPPORT) && (Boolean)state.getValue(SkilletBlock.SUPPORT);
      view.node("pan_body").ifPresent(node -> node.setVisible(shown));
      view.node("handle").ifPresent(node -> node.setVisible(shown));
      view.node("stand").ifPresent(node -> node.setVisible(shown && stand));
   }

   private void frying(StationView view, float dt) {
      CompoundTag data = view.state().data();
      boolean hot = data.getBooleanOr("heated", false);
      boolean food = !this.shown.isEmpty();
      boolean inAir = this.clock - this.tossedAt < 0.51F;
      this.oil.frame(dt, hot && food);
      if (!hot) {
         this.sizzle = 0.0F;
         this.calm(view);
      } else {
         this.shimmer += dt * (food ? 1.2F : 2.4F);

         while (this.shimmer >= 1.0F) {
            this.shimmer--;
            view.spawnParticles(
               CookingAnimsClient.HEAT,
               new Vector3f(8.0F + this.randomly(4.5F), 3.55F + this.random.nextFloat() * 2.0F, 8.0F + this.randomly(4.5F)),
               new Vector3f(0.0F, 3.0F, 0.0F),
               0.3F,
               1,
               0
            );
         }

         if (!food) {
            this.sizzle = 0.0F;
            this.calm(view);
         } else {
            boolean done = this.isShownDone(view);
            float fullness = (0.5F + 0.5F * Math.min(1.0F, this.shownPieces / 4.0F)) * (done ? 0.3F : 1.0F);
            if (!inAir) {
               this.seethe += dt * 14.0F * fullness;

               while (this.seethe >= 1.0F) {
                  this.seethe--;
                  view.spawnParticles(CookingAnimsClient.OIL_POP, this.roundFood(), new Vector3f(0.0F, 0.6F, 0.0F), 0.1F, 1, 0);
               }
            }

            if (done) {
               this.sizzle = 0.0F;
               this.calm(view);
            } else {
               this.spit += dt * 5.0F * fullness;

               while (this.spit >= 1.0F) {
                  this.spit--;
                  float angle = this.random.nextFloat() * (float) (Math.PI * 2);
                  float out = 2.5F + this.random.nextFloat() * 3.5F;
                  view.spawnParticles(
                     CookingAnimsClient.FAT,
                     this.roundFood(),
                     new Vector3f(Mth.cos(angle) * out, 7.0F + this.random.nextFloat() * 6.0F, Mth.sin(angle) * out),
                     0.1F,
                     1,
                     0
                  );
               }

               boolean waits = data.getBooleanOr("by_hand", false)
                  && data.getFloatOr("down", 0.0F) >= 1.0F
                  && data.getFloatOr("up", 0.0F) < 1.0F
                  && Float.isNaN(this.tossedUp);
               if (waits && !this.wasWaiting && !inAir) {
                  this.wantsTurning(view);
               }

               this.wasWaiting = waits;
               this.outlineHandle(view, waits && !inAir);
               if (!waits) {
                  this.sizzle = 0.0F;
                  float down = Clamp.clamp(data.getFloatOr("down", 0.0F), 0.0F, 1.0F);
                  this.fryVoice -= dt;
                  if (this.fryVoice <= 0.0F && !inAir) {
                     this.fryVoice = 1.0F * (1.0F - 0.3F * down);
                     view.playSound(FarmersDelightContent.SKILLET_SIZZLE, "pan", 0.12F + 0.28F * down, 0.85F + 0.3F * down + this.random.nextFloat() * 0.05F);
                  }

                  this.vapour += dt * 1.6F * fullness;

                  while (this.vapour >= 1.0F) {
                     this.vapour--;
                     view.spawnParticles(
                        StationsParticles.STEAM, this.onFood(), new Vector3f(this.randomly(0.4F), 2.2F, this.randomly(0.4F)), 0.4F, 1, 1090519039
                     );
                  }
               } else {
                  this.smoke += dt * 6.0F * fullness;

                  while (this.smoke >= 1.0F) {
                     this.smoke--;
                     view.spawnParticles(
                        CookingAnimsClient.PAN_SMOKE, this.roundFood(), new Vector3f(this.randomly(0.5F), 4.0F, this.randomly(0.5F)), 0.3F, 1, 0
                     );
                  }

                  this.sizzle -= dt;
                  if (this.sizzle <= 0.0F) {
                     this.sizzle = 1.3F;
                     view.playSound(FarmersDelightContent.SKILLET_SIZZLE, "pan", 0.3F, 1.15F + this.random.nextFloat() * 0.1F);
                  }

                  this.waitingPop -= dt;
                  if (this.waitingPop <= 0.0F) {
                     this.waitingPop = 1.4F * (0.8F + 0.4F * this.random.nextFloat());
                     view.playSound(SoundEvents.LAVA_POP, "pan", 0.18F, 1.4F + this.random.nextFloat() * 0.3F);
                  }
               }
            }
         }
      }
   }

   private void wantsTurning(StationView view) {
      this.waitingPop = 1.4F;
      view.playSound(SoundEvents.LAVA_POP, "pan", 0.4F, 1.3F);
      this.after(0.09F, () -> view.playSound(SoundEvents.LAVA_POP, "pan", 0.35F, 1.55F));

      for (int i = 0; i < 8; i++) {
         float angle = this.random.nextFloat() * (float) (Math.PI * 2);
         float out = 3.0F + this.random.nextFloat() * 3.0F;
         view.spawnParticles(
            CookingAnimsClient.FAT,
            this.roundFood(),
            new Vector3f(Mth.cos(angle) * out, 8.0F + this.random.nextFloat() * 5.0F, Mth.sin(angle) * out),
            0.1F,
            1,
            0
         );
      }

      for (int i = 0; i < this.shownPieces; i++) {
         float[] at = place(i, this.shownPieces);

         for (boolean under : new boolean[]{false, true}) {
            int index = i;
            if (!this.landing(index, under) && (!under || index < this.shownUnders)) {
               float y = this.height(under, this.shown);
               view.node((under ? "under_" : "piece_") + i)
                  .filter(node -> !node.isMoving())
                  .ifPresent(node -> this.after(index * 0.04F, () -> node.hopTo(at[0], y, at[1], 0.6F, 0.18F)));
            }
         }
      }
   }

   private boolean isShownDone(StationView view) {
      if (this.shown.isEmpty()) {
         return false;
      }

      if (view.state().data().getBooleanOr("ready", false)) {
         return true;
      }

      if (this.doneFor != this.shown) {
         this.doneFor = this.shown;
         this.shownDone = SkilletCooking.isDone(view.level(), this.shown, false);
      }

      return this.shownDone;
   }

   private void readyGlow(StationView view, float dt) {
      if (!this.shown.isEmpty() && this.shownPieces != 0 && this.isShownDone(view)) {
         if (Float.isNaN(this.readySince)) {
            this.readySince = this.clock;
         }

         float before = (this.clock - dt - this.readySince) / 1.3F;
         float beat = (this.clock - this.readySince) / 1.3F;
         this.swell(view, 1.0F + 0.05F * (0.5F - 0.5F * Mth.cos(beat * (float) (Math.PI * 2))));
         if (Mth.floor(beat - 0.5F) > Mth.floor(before - 0.5F) && !this.tossing()) {
            for (int i = 0; i < 2; i++) {
               view.spawnParticles(StationsParticles.GLINT, this.onFood(), new Vector3f(0.0F, 0.8F, 0.0F), 0.4F, 1, -5728);
            }
         }

         this.wisp += dt * 1.4F;

         while (this.wisp >= 1.0F) {
            this.wisp--;
            view.spawnParticles(StationsParticles.STEAM, this.onFood(), new Vector3f(this.randomly(0.2F), 1.4F, this.randomly(0.2F)), 0.3F, 1, 822083583);
         }
      } else {
         if (!Float.isNaN(this.readySince)) {
            this.readySince = Float.NaN;
            this.swell(view, 1.0F);
         }
      }
   }

   private void swell(StationView view, float factor) {
      for (int i = 0; i < 4; i++) {
         for (boolean under : new boolean[]{false, true}) {
            boolean lying = !this.landing(i, under) && !this.waitingIn[under ? 4 + i : i] && !this.tossing();
            view.node((under ? "under_" : "piece_") + i).ifPresent(node -> node.scaleTo(lying ? factor : 1.0F, 0.0F));
         }
      }
   }

   private void calm(StationView view) {
      this.wasWaiting = false;
      this.outlineHandle(view, false);
   }

   private void outlineHandle(StationView view, boolean waits) {
      view.node("handle").ifPresent(handle -> handle.setOutlined(handle.isHovered() || waits && view.isFocused()));
   }

   private void hitsTheFat(StationView view) {
      if (!this.shown.isEmpty()) {
         for (int i = 0; i < 12; i++) {
            view.spawnParticles(CookingAnimsClient.OIL_POP, this.roundFood(), new Vector3f(0.0F, 0.6F, 0.0F), 0.1F, 1, 0);
         }

         for (int i = 0; i < 6; i++) {
            float angle = this.random.nextFloat() * (float) (Math.PI * 2);
            float out = 3.0F + this.random.nextFloat() * 3.0F;
            view.spawnParticles(
               CookingAnimsClient.FAT,
               this.roundFood(),
               new Vector3f(Mth.cos(angle) * out, 8.0F + this.random.nextFloat() * 5.0F, Mth.sin(angle) * out),
               0.1F,
               1,
               0
            );
         }

         view.spawnParticles(StationsParticles.STEAM, this.onFood(), new Vector3f(0.0F, 3.0F, 0.0F), 1.5F, 3, 1358954495);
      }
   }

   private Vector3f roundFood() {
      int count = Math.max(1, this.shownPieces);
      float[] at = place(this.random.nextInt(count), count);
      float angle = this.random.nextFloat() * (float) (Math.PI * 2);
      float reach = size(this.shownPieces) * 0.5F * (0.85F + 0.3F * this.random.nextFloat());
      return new Vector3f(8.0F + at[0] + Mth.cos(angle) * reach, 1.1999999F, 8.0F + at[1] + Mth.sin(angle) * reach);
   }

   private Vector3f onFood() {
      float[] at = place(this.random.nextInt(Math.max(1, this.shownPieces)), Math.max(1, this.shownPieces));
      float spread = size(this.shownPieces) * 0.35F;
      return new Vector3f(8.0F + at[0] + this.randomly(spread), 1.6F, 8.0F + at[1] + this.randomly(spread));
   }

   private float randomly(float most) {
      return (this.random.nextFloat() * 2.0F - 1.0F) * most;
   }

   public void onEvent(StationView view, SceneEvent event) {
      if (event instanceof Stroke stroke && "handle".equals(stroke.node())) {
         this.stroked(view, stroke);
      } else if (event instanceof Click click && "book_open".equals(click.node())) {
         this.book.click(view, click.button());
      } else if (event instanceof Click click && "food".equals(click.node()) && !this.shown.isEmpty()) {
         if (click.button() != 1 && !this.isShownDone(view)) {
            this.toss(view, 0.4F);
         } else {
            if (this.isShownDone(view)) {
               this.intoTheFist(view);
            }

            view.sendAction("take", new CompoundTag());
         }
      }
   }

   private void intoTheFist(StationView view) {
      ItemStack inPan = view.state().getItem(SkilletStation.PAN_SLOT);
      InteractionHand taking = null;
      float nearest = Float.MAX_VALUE;

      for (InteractionHand hand : InteractionHand.values()) {
         Optional<TrackedHand> tracked = view.trackedHand(hand);
         if (!tracked.isEmpty() && tracked.get().closed()) {
            float distance = tracked.get().position().distanceSquared(8.0F, 2.05F, 8.0F);
            if (distance < nearest) {
               nearest = distance;
               taking = hand;
            }
         }
      }

      if (taking != null && !inPan.isEmpty()) {
         view.takeIntoHand(taking, inPan);
         this.takenByHandAt = this.clock;
      }
   }

   @SuppressWarnings("incomplete-switch")
   private void stroked(StationView view, Stroke stroke) {
      float y = stroke.point().y();
      switch (stroke.phase()) {
         case START:
            this.pressedAt = this.clock;
            this.lastY = y;
            this.lastMove = this.clock;
            this.tossedThisPress = false;
            view.node("pan").ifPresent(pan -> pan.moveTo(0.0F, 0.5F, 0.3F, 0.08F));
            break;
         case MOVE:
            float dt = this.clock - this.lastMove;
            if (dt > 0.0F && !this.tossedThisPress && !Float.isNaN(this.pressedAt)) {
               float speed = (y - this.lastY) / dt;
               if (speed > 30.0F) {
                  this.tossedThisPress = this.toss(view, Clamp.clamp((speed - 30.0F) / 80.0F, 0.0F, 1.0F));
               }
            }

            if (dt > 0.0F) {
               this.lastY = y;
               this.lastMove = this.clock;
            }
            break;
         case END:
            if (!this.tossedThisPress && !Float.isNaN(this.pressedAt) && this.clock - this.pressedAt < 0.35F) {
               this.toss(view, 0.4F);
            } else if (!this.tossedThisPress) {
               view.node("pan").ifPresent(pan -> pan.moveTo(0.0F, 0.0F, 0.0F, 0.12F));
            }

            this.pressedAt = Float.NaN;
      }
   }

   private boolean toss(StationView view, float strength) {
      if (!this.shown.isEmpty() && !(this.clock - this.tossedAt < 0.42F)) {
         CompoundTag how = new CompoundTag();
         how.putFloat("strength", strength);
         view.sendAction("toss", how);
         this.tossed(view, strength);
         view.feelHand(HandFeel.THUD, 0.4F + 0.6F * strength);
         return true;
      } else {
         return false;
      }
   }

   private void tossed(StationView view, float strength) {
      this.tossedAt = this.clock;
      float newUp = view.state().data().getFloatOr("down", 0.0F);
      view.node("pan").ifPresent(pan -> {
         pan.rotateTo(11.0F * (0.7F + 0.3F * strength), 0.0F, 0.0F, 0.07F);
         pan.moveTo(0.0F, 1.2F, 0.9F, 0.07F);
         this.after(0.07F, () -> {
            pan.rotateTo(0.0F, 0.0F, 0.0F, 0.2F);
            pan.moveTo(0.0F, 0.0F, 0.0F, 0.2F);
         });
      });
      float flight = 0.32F + 0.12F * strength;
      float height = 4.5F + 6.0F * strength;
      this.tossedUp = newUp;
      this.lookHeldUntil = this.clock + 0.042000003F + flight / 2.0F;

      for (int i = 0; i < 4; i++) {
         for (boolean under : new boolean[]{false, true}) {
            int index = i;
            Optional<NodeView> node = view.node((under ? "under_" : "piece_") + i).filter(NodeView::isVisible);
            if (!node.isEmpty()) {
               float delay = 0.042000003F + 0.03F * (i + (under ? 2 : 0));
               float rise = height * (0.85F + 0.3F * this.random.nextFloat()) * (under ? 0.8F : 1.0F);
               this.after(delay, () -> this.flip(view, node.get(), index, under, flight, rise, newUp));
            }
         }
      }

      view.playSound(BlockSounds.LANTERN_STEP, "pan", 0.35F, 0.8F + 0.2F * strength);
      this.after(
         0.042000003F + flight,
         () -> {
            view.playSound(FarmersDelightContent.SKILLET_ADD_FOOD, "pan", 0.55F, 0.95F + this.random.nextFloat() * 0.15F);

            for (int ixx = 0; ixx < 10; ixx++) {
               float angle = this.random.nextFloat() * (float) (Math.PI * 2);
               float out = 4.0F + this.random.nextFloat() * 4.0F;
               view.spawnParticles(
                  CookingAnimsClient.FAT,
                  this.roundFood(),
                  new Vector3f(Mth.cos(angle) * out, 8.0F + this.random.nextFloat() * 6.0F, Mth.sin(angle) * out),
                  0.1F,
                  1,
                  0
               );
            }

            for (int ix = 0; ix < 8; ix++) {
               view.spawnParticles(CookingAnimsClient.OIL_POP, this.roundFood(), new Vector3f(0.0F, 0.6F, 0.0F), 0.1F, 1, 0);
            }
         }
      );
   }

   private void flip(StationView view, NodeView node, int index, boolean under, float flight, float rise, float newUp) {
      float[] at = place(index, this.shownPieces);
      float y = this.height(under, this.shown);
      float yaw = yaw(index, under);
      float spin = this.randomly(25.0F);
      node.hopTo(at[0], y, at[1], rise, flight);
      node.rotateTo(90.0F, yaw + spin * 0.5F, 0.0F, flight / 2.0F);
      this.after(flight / 2.0F, () -> {
         if (!under && index == 0) {
            this.lookHeldUntil = 0.0F;
            this.refresh(view);
         }

         node.rotateTo(-90.0F, yaw + spin * 0.5F, 0.0F, 0.0F);
         node.rotateTo(0.0F, yaw, 0.0F, flight / 2.0F);
      });
   }

   private void after(float seconds, Runnable run) {
      this.steps.add(new SkilletBehavior.Step(this.clock + seconds, run));
   }

   public boolean onKey(StationView view, int keyCode, int scanCode, int modifiers) {
      return this.book.key(view, keyCode, modifiers);
   }

   public boolean onChar(StationView view, char character, int modifiers) {
      return this.book.typed(view, character);
   }

   public boolean onScroll(StationView view, String node, double amount) {
      return "book_open".equals(node) && this.book.scroll(amount);
   }

   public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
      if ("book_open".equals(node)) {
         this.book.click(view, button);
         return true;
      }

      if (view.trackedHand().isPresent() && this.isShownDone(view)) {
         return false;
      }

      CompoundTag how = new CompoundTag();
      how.putBoolean("one", button == 1);
      view.sendAction("place", how);
      return true;
   }

   public boolean onInventoryShiftClick(StationView view, int slot, ItemStack stack) {
      if (!stack.isEmpty() && SkilletCooking.fries(view.level(), stack)) {
         CompoundTag how = new CompoundTag();
         how.putInt("from", slot);
         view.sendAction("place", how);
         return true;
      } else {
         return false;
      }
   }

   public void onEffect(StationView view, Identifier effect, String node, CompoundTag data) {
      if (SkilletStation.EFFECT_TOSSED.equals(effect)) {
         if (!view.isFocused() || this.clock - this.tossedAt > 0.6F) {
            this.tossed(view, data.getFloatOr("strength", 0.0F));
         }
      } else if (SkilletStation.EFFECT_UNTOSSED.equals(effect)) {
         this.tossedUp = Float.NaN;
         this.lookHeldUntil = 0.0F;
         this.refresh(view);
      } else if (SkilletStation.EFFECT_PLACED.equals(effect)) {
         if (view.state().data().getBooleanOr("heated", false)) {
            view.playSound(FarmersDelightContent.SKILLET_ADD_FOOD, "pan", 0.8F, 1.0F);
         }

         view.playSound(BlockSounds.LANTERN_PLACE, "pan", 0.5F, 1.0F);
      } else if (SkilletStation.EFFECT_REFUSED.equals(effect)) {
         ItemStack refused = ItemNbt.parse(view.level().registryAccess(), data.getCompound("stack"));
         this.ghost(view, refused, 0).ifPresent(ghost -> {
            ghost.moveTo(0.0F, 6.0F, 0.0F, 0.0F);
            ghost.moveTo(0.0F, 1.5F, 0.0F, 0.09F);
            this.after(0.09F, () -> ghost.hopTo(0.0F, 6.0F, 6.0F, 1.2F, 0.22F));
            this.after(0.31F, () -> ghost.setVisible(false));
         });
         view.playSound(BlockSounds.LANTERN_HIT, "pan", 0.4F, 1.3F);
      } else if (SkilletStation.EFFECT_TAKEN.equals(effect)) {
         if (!Float.isNaN(this.takenByHandAt) && this.clock - this.takenByHandAt < 2.0F) {
            this.emptied(view);
            this.takenByHandAt = Float.NaN;
         } else {
            this.leaves(view, ItemNbt.parse(view.level().registryAccess(), data.getCompound("stack")), true);
         }

         view.playSound(SoundEvents.ITEM_PICKUP, "pan", 0.3F, 1.5F);
      } else if (SkilletStation.EFFECT_FRIED.equals(effect)) {
         if (data.getBooleanOr("in_pan", false)) {
            this.ready(view);
         } else {
            this.leaves(view, ItemNbt.parse(view.level().registryAccess(), data.getCompoundOrEmpty("stack")), data.getBooleanOr("to_cook", false));
         }

         view.playSound(SoundEvents.ITEM_PICKUP, "pan", 0.35F, 1.3F);
      }
   }

   private void ready(StationView view) {
      view.spawnParticles(StationsParticles.STEAM, this.onFood(), new Vector3f(0.0F, 3.0F, 0.0F), 2.0F, 4, 1627389951);
      view.spawnParticles(StationsParticles.GLINT, this.onFood(), new Vector3f(0.0F, 2.0F, 0.0F), 2.5F, 4, -5728);
      view.playSound(FarmersDelightContent.SKILLET_ADD_FOOD, "pan", 0.4F, 0.75F);
      this.after(0.35F, () -> view.playSound(SoundEvents.CAMPFIRE_CRACKLE, "pan", 0.6F, 0.9F));
   }

   private void leaves(StationView view, ItemStack stack, boolean toCook) {
      if (!stack.isEmpty()) {
         int pieces = this.shownPieces;
         float size = size(pieces);

         for (int i = 0; i < Math.max(1, pieces); i++) {
            float[] at = place(i, Math.max(1, pieces));
            float yaw = yaw(i, false);
            float delay = i * 0.04F;
            this.ghost(view, stack, i, size).ifPresent(ghost -> {
               ghost.moveTo(at[0], 0.0F, at[1], 0.0F);
               ghost.rotateTo(0.0F, yaw, 0.0F, 0.0F);
               this.after(delay, () -> {
                  if (toCook) {
                     ghost.hopTo(at[0], 2.5F, at[1], 1.5F, 0.3F);
                     ghost.scaleTo(0.0F, 0.3F);
                  } else {
                     ghost.hopTo(at[0] + 12.0F, 2.0F, at[1], 5.0F, 0.3F);
                  }
               });
               this.after(delay + 0.3F, () -> ghost.setVisible(false));
            });
         }

         this.emptied(view);
      }
   }

   private void emptied(StationView view) {
      for (int i = 0; i < 4; i++) {
         view.node("piece_" + i).ifPresent(node -> node.setVisible(false));
         view.node("under_" + i).ifPresent(node -> node.setVisible(false));
      }

      this.shownPieces = 0;
      this.shownUnders = 0;
      this.shown = ItemStack.EMPTY;
   }

   private Optional<NodeView> ghost(StationView view, ItemStack stack, int index) {
      return this.ghost(view, stack, index, size(1));
   }

   private Optional<NodeView> ghost(StationView view, ItemStack stack, int index, float size) {
      Optional<NodeView> node = view.node("lift_" + index % 4);
      node.ifPresent(it -> {
         Optional<ItemVoxels.Icon> icon = ItemVoxels.icon(stack);
         if (icon.isPresent()) {
            it.setVisual(null);
            it.setShape(ItemVoxels.build(icon.get(), size, List.of(), 0.0F), icon.get().sprite());
         } else {
            it.setShape(null, null);
            it.setVisual(Visual.ofItem(stack.getItem()).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
         }

         it.setTint(-1);
         it.rotateTo(0.0F, 0.0F, 0.0F, 0.0F);
         it.scaleTo(1.0F, 0.0F);
         it.moveTo(0.0F, 0.0F, 0.0F, 0.0F);
         it.setVisible(true);
      });
      return node;
   }

   private record Step(float at, Runnable run) {
   }
}
