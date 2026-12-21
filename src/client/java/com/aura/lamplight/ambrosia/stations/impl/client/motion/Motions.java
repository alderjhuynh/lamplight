package com.aura.lamplight.ambrosia.stations.impl.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.SceneBuffers;
import com.aura.lamplight.ambrosia.stations.api.client.motion.HandMotion;
import com.aura.lamplight.ambrosia.stations.api.client.motion.WorldHooks;
import com.aura.lamplight.ambrosia.stations.impl.body.BodyMath;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.body.OtherAnimations;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.Hands;
import com.aura.lamplight.ambrosia.stations.impl.client.render.ShaderShadows;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class Motions {
   private static final Motions INSTANCE = new Motions();
   private static final float COMES_UP = 0.45F;
   private static final int SOUND_WAITS = 2;
   private static final double SAME_PLACE = 1.2;
   private static final double DROPS_WITHIN = 1.6;
   private static final float DROP_FLIES = 0.4F;
   private static final double DROP_ARC = 0.18;
   private static final long USED_LATELY = 1000000000L;
   private static final double AIMS_BY = 0.3;
   private static final double REACHES = 6.0;
   private static final int SWUNG = 4;
   private static final int CLAIM_WAITS = 3;
   private final List<PlayingMotion> playing = new ArrayList<>();
   private final List<Motions.Use> uses = new ArrayList<>();
   private final List<Motions.Change> changes = new ArrayList<>();
   private final List<Motions.Event> events = new ArrayList<>();
   private final Map<SoundEvent, BooleanSupplier> soundsHeld = new HashMap<>();
   private final List<Motions.HeldSound> sounds = new ArrayList<>();
   private final float[] camera = new float[5];
   private final Map<Entity, Motions.Drop> drops = new HashMap<>();
   private ClientLevel level;
   private long lastFrame;
   private double fov = 70.0;
   private MotionView view;
   private final Map<AbstractClientPlayer, MotionBody> bodies = new HashMap<>();
   private final Map<Object, MotionBody> drawn = new WeakHashMap<>();
   private final long[] back = new long[2];
   private boolean replaying;
   private boolean punchyAsked;
   private int frameNo;
   private final int[] handPass = new int[]{-10, -10};
   private BlockPos lastUse;
   private InteractionHand lastHand;
   private long lastUseTime;
   private final List<Motions.Unclaimed> unclaimed = new ArrayList<>();
   private boolean late;

   private Motions() {
   }

   public static Motions get() {
      return INSTANCE;
   }

   public void addUse(Block block, WorldHooks.BlockUse listener) {
      this.addUse(state -> state.is(block), listener);
   }

   public void addUse(Predicate<BlockState> which, WorldHooks.BlockUse listener) {
      this.uses.add(new Motions.Use(which, listener));
   }

   public void addChange(Block block, WorldHooks.BlockChange listener) {
      this.addChange((before, now) -> before.is(block) && now.is(block), listener);
   }

   public void addChange(BiPredicate<BlockState, BlockState> which, WorldHooks.BlockChange listener) {
      this.changes.add(new Motions.Change(which, listener));
   }

   public void addPlayerChange(BiPredicate<BlockState, BlockState> which, WorldHooks.PlayerChange listener) {
      this.addChange(which, (level, pos, before, now) -> {
         BlockPos at = pos.immutable();
         this.byPlayer(level, at, (player, hand) -> listener.changed(player, hand, at, before, now));
      });
   }

   public void addEvent(Predicate<BlockState> which, WorldHooks.BlockEvent listener) {
      this.events.add(new Motions.Event(which, listener));
   }

   public void byPlayer(ClientLevel level, BlockPos pos, BiConsumer<AbstractClientPlayer, InteractionHand> listener) {
      Motions.Unclaimed change = new Motions.Unclaimed(level, pos.immutable(), listener);
      if (!this.claim(change)) {
         this.unclaimed.add(change);
      }
   }

   private boolean claim(Motions.Unclaimed change) {
      LocalPlayer self = Minecraft.getInstance().player;
      InteractionHand own = this.usedLately(change.pos);
      if (own != null && self != null) {
         change.listener.accept(self, own);
         return true;
      }

      AABB box = new AABB(change.pos).inflate(0.3);

      for (AbstractClientPlayer player : change.level.players()) {
         if (player != self && !player.isSpectator() && player.swinging && player.swingingArm != null && !(player.swingTime > 4)) {
            Vec3 eyes = player.getEyePosition();
            if (box.contains(eyes) || box.clip(eyes, eyes.add(player.getLookAngle().scale(6.0))).isPresent()) {
               change.listener.accept(player, player.swingingArm);
               return true;
            }
         }
      }

      return false;
   }

   public void addSounds(BooleanSupplier when, SoundEvent... events) {
      for (SoundEvent event : events) {
         this.soundsHeld.merge(event, when, (one, other) -> () -> one.getAsBoolean() || other.getAsBoolean());
      }
   }

   public void using(InteractionHand hand, BlockPos pos) {
      this.lastUse = pos.immutable();
      this.lastHand = hand;
      this.lastUseTime = Util.getNanos();
   }

   public InteractionHand usedLately(BlockPos pos) {
      return pos.equals(this.lastUse) && Util.getNanos() - this.lastUseTime < 1000000000L ? this.lastHand : null;
   }

   public void onUse(LocalPlayer player, InteractionHand hand, BlockHitResult hit, InteractionResult result, boolean claimed) {
      if ((!this.uses.isEmpty() || !this.changes.isEmpty()) && result != null && result.consumesAction() && !player.isSpectator()) {
         this.using(hand, hit.getBlockPos());
         if (!claimed) {
            BlockState state = player.level().getBlockState(hit.getBlockPos());

            for (Motions.Use use : this.uses) {
               if (use.which().test(state)) {
                  use.listener().used(player, hand, hit, state);
               }
            }
         }
      }
   }

   public void onChange(ClientLevel level, BlockPos pos, BlockState before, BlockState now) {
      if (before != now) {
         for (Motions.Change change : this.changes) {
            if (change.which().test(before, now)) {
               change.listener().changed(level, pos, before, now);
            }
         }
      }
   }

   public boolean onSound(ClientLevel level, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {
      if (this.replaying) {
         return false;
      }

      BooleanSupplier when = this.soundsHeld.get(sound.value());
      boolean waits = when != null && when.getAsBoolean();
      if (!waits && this.playing.isEmpty()) {
         return false;
      }

      Motions.HeldSound held = new Motions.HeldSound(
         level,
         new Vec3(x, y, z),
         (SoundEvent)sound.value(),
         () -> level.playSeededSound(Minecraft.getInstance().player, x, y, z, sound, source, volume, pitch, seed)
      );
      held.block = source == SoundSource.BLOCKS;
      this.claim(held);
      if (held.motion == null && !waits) {
         return false;
      }

      this.sounds.add(held);
      return true;
   }

   public boolean onLevelEvent(ClientLevel level, BlockPos pos, Runnable play) {
      if (!this.replaying && !this.playing.isEmpty() && level != null) {
         Vec3 at = Vec3.atCenterOf(pos);

         for (PlayingMotion each : this.playing) {
            if (each.holdsEvents() && each.motion().target().distanceToSqr(at) <= 1.44) {
               Motions.HeldSound held = new Motions.HeldSound(level, at, null, play);
               held.motion = each;
               this.sounds.add(held);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public boolean onBlockEvent(ClientLevel level, BlockPos pos, Block block, int type, int data) {
      if (!this.replaying && level != null) {
         if (!this.events.isEmpty()) {
            BlockState state = level.getBlockState(pos);

            for (Motions.Event each : this.events) {
               if (state.is(block) && each.which().test(state)) {
                  each.listener().happened(level, pos, state, type, data);
               }
            }
         }

         for (PlayingMotion each : this.playing) {
            if (each.holdsBlockEvent(pos)) {
               Motions.HeldSound held = new Motions.HeldSound(level, Vec3.atCenterOf(pos), null, () -> level.blockEvent(pos, block, type, data));
               held.motion = each;
               this.sounds.add(held);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public boolean hides(Entity entity) {
      if (Beds.get().hides(entity)) {
         return true;
      }

      if (!this.playing.isEmpty() && entity instanceof ItemEntity) {
         Motions.Drop drop = this.drops.get(entity);
         if (drop == null) {
            for (PlayingMotion each : this.playing) {
               if (each.holdsDrop(entity.tickCount) && each.motion().target().distanceToSqr(entity.position()) <= 2.5600000000000005) {
                  drop = new Motions.Drop(each);
                  this.drops.put(entity, drop);
                  break;
               }
            }
         }

         return drop != null && drop.out == 0L;
      } else {
         return false;
      }
   }

   private Vec3 dropOffset(Entity entity) {
      Motions.Drop drop = this.drops.get(entity);
      if (drop != null && drop.out != 0L) {
         float on = Math.min((float)(this.lastFrame - drop.out) / 1.0E9F / 0.4F, 1.0F);
         Vec3 from = drop.motion.motion().target().subtract(entity.getPosition(partialTick()));
         double left = (1.0 - on) * (1.0 - on);
         return from.scale(left).add(0.0, Math.sin(on * Math.PI) * 0.18, 0.0);
      } else {
         return null;
      }
   }

   private void stepDrops(long now) {
      if (!this.drops.isEmpty()) {
         this.drops.entrySet().removeIf(each -> {
            Motions.Drop drop = each.getValue();
            if (drop.out == 0L && (!this.playing.contains(drop.motion) || drop.motion.has(drop.motion.motion().drops()))) {
               drop.out = now;
            }

            return each.getKey().isRemoved() || drop.out != 0L && (float)(now - drop.out) > 4.0E8F;
         });
      }
   }

   private void claim(Motions.HeldSound held) {
      for (PlayingMotion each : this.playing) {
         if (each.holds(held.event, held.block)
            && (each.motion().target().distanceToSqr(held.at) <= 1.44 || each.names(held.event) && each.player().position().distanceToSqr(held.at) <= 1.44)) {
            each.soundTaken = true;
            held.motion = each;
            return;
         }
      }
   }

   private void playSounds(boolean tick) {
      Iterator<Motions.HeldSound> it = this.sounds.iterator();

      while (it.hasNext()) {
         Motions.HeldSound held = it.next();
         if (held.motion == null) {
            this.claim(held);
         }

         if (held.motion != null ? held.due(this.playing) : tick && ++held.ticks > 2) {
            it.remove();
            this.replaying = true;

            try {
               held.play.run();
            } finally {
               this.replaying = false;
            }
         }
      }
   }

   public boolean play(HandMotion motion) {
      if (!this.punchyAsked) {
         this.punchyAsked = true;
      }

      MotionClip clip = MotionLibrary.clip(motion.clip());
      AbstractClientPlayer player = motion.player();
      if (clip == null) {
         StationsMod.LOGGER.warn("No motion {}", motion.clip());
         return false;
      }

      if (free(player) && (player != Minecraft.getInstance().player || !busyElsewhere())) {
         boolean seen = PlayingMotion.firstPerson(player) ? showsOwnHand(motion) && this.isHandDrawn(motion.hand()) : motion.body();
         PlayingMotion next = new PlayingMotion(motion, clip, seen && !this.late);

         for (PlayingMotion each : this.playing) {
            if (each.player() == player && each.arm() == next.arm() && each.hasHand()) {
               boolean home = each.isHome();
               each.takenOver();
               if (!home) {
                  next.startFrom(each.fist());
               }
            }
         }

         this.playing.add(next);
         return true;
      } else {
         return false;
      }
   }

   public boolean isPlaying(Entity player, Vec3 target) {
      for (PlayingMotion each : this.playing) {
         if (each.player() == player && each.motion().target().distanceToSqr(target) < 1.0E-4) {
            return true;
         }
      }

      return false;
   }

   private static boolean busyElsewhere() {
      Minecraft minecraft = Minecraft.getInstance();
      return minecraft.player.isUsingItem() || minecraft.gui.screen() == null && minecraft.options.keyAttack.isDown();
   }

   private boolean isHandDrawn(InteractionHand hand) {
      return this.frameNo - this.handPass[hand.ordinal()] <= 2;
   }

   int frameNo() {
      return this.frameNo;
   }

   private boolean seesArm(PlayingMotion motion) {
      return showsOwnHand(motion.motion()) && this.isHandDrawn(motion.motion().hand());
   }

   private static boolean free(AbstractClientPlayer player) {
      return !player.isRemoved() && !player.isSpectator() && !player.isDeadOrDying() && BodyAnimator.get().of(player) == null
         ? player != Minecraft.getInstance().player || !FocusController.get().isActive() && !Hands.isVr()
         : false;
   }

   public void frame() {
      long now = Util.getNanos();
      float dt = Math.min((float)(now - this.lastFrame) / 1.0E9F, 0.1F);
      this.lastFrame = now;
      Minecraft minecraft = Minecraft.getInstance();
      this.frameNo++;
      if (minecraft.level != this.level) {
         this.level = minecraft.level;
         this.playing.forEach(PlayingMotion::stop);
         this.playing.clear();
         this.bodies.clear();
         this.drawn.clear();
         this.sounds.clear();
         this.drops.clear();
         this.unclaimed.clear();
      }

      if (!minecraft.isPaused()) {
         Iterator<PlayingMotion> it = this.playing.iterator();

         while (it.hasNext()) {
            PlayingMotion each = it.next();
            boolean had = each.hasHand();
            if (had && each.player() == minecraft.player && busyElsewhere()) {
               each.takenOver();
            }

            boolean over = !free(each.player()) || each.step(dt);
            if (had && (over || !each.hasHand()) && each.player() == minecraft.player && each.motion().ownHand() && !each.endsBare()) {
               this.back[each.motion().hand().ordinal()] = now;
            }

            if (over) {
               each.stop();
               it.remove();
            }
         }
      }

      for (PlayingMotion each : List.copyOf(this.playing)) {
         if (each.stayedUntilNow() && each.motion().after() != null) {
            each.motion().after().run();
         }
      }

      Beds.get().frame(minecraft.isPaused() ? 0.0F : dt);
      this.playSounds(false);
      this.stepDrops(now);
      if (!minecraft.isPaused()) {
         for (PlayingMotion each : this.playing) {
            if (each.hasHand() && each.motion().body()) {
               this.bodies.computeIfAbsent(each.player(), player -> new MotionBody(player, each));
            }
         }

         this.bodies.values().removeIf(body -> !free(body.player()) || body.step(this.forBody(body.player()), dt));
      }
   }

   public void tick() {
      this.playSounds(true);
      if (!this.unclaimed.isEmpty()) {
         this.late = true;
         this.unclaimed.removeIf(change -> change.level != Minecraft.getInstance().level || this.claim(change) || ++change.ticks >= 3);
         this.late = false;
      }
   }

   public void setFov(double degrees) {
      this.fov = degrees;
   }

   public float[] camera(float yaw, float pitch, Vec3 eye) {
      Arrays.fill(this.camera, 0.0F);
      boolean any = false;

      for (PlayingMotion each : this.playing) {
         if (PlayingMotion.firstPerson(each.player()) && this.seesArm(each)) {
            each.addCamera(this.camera, yaw, pitch, eye);
            any = true;
         }
      }

      return any ? this.camera : null;
   }

   public float roll() {
      return this.playing.isEmpty() ? 0.0F : this.camera[2];
   }

   static float partialTick() {
      return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
   }

   public void render(SceneBuffers buffers, PoseStack pose, Camera from) {
      if (!this.playing.isEmpty() && !ShaderShadows.isDrawing()) {
         this.view = new MotionView(from, this.fov);
         float partialTick = partialTick();

         for (PlayingMotion each : this.playing) {
            boolean own = PlayingMotion.firstPerson(each.player());
            if (own && !this.seesArm(each)) {
               MotionBody body = this.bodies.get(each.player());
               if (body == null || !body.isPosed() || !each.motion().ownHand()) {
                  continue;
               }

               own = false;
            }

            if (own) {
               each.moveFist(this.view);
            }

            each.drawThing(pose, buffers, this.view, own, this.bodies.get(each.player()), partialTick);
         }
      }
   }

   private PlayingMotion withHand(Entity player, HumanoidArm arm) {
      for (int i = this.playing.size() - 1; i >= 0; i--) {
         PlayingMotion each = this.playing.get(i);
         if (each.player() == player && each.hasHand() && (arm == null || each.arm() == arm)) {
            return each;
         }
      }

      return null;
   }

   private PlayingMotion forBody(AbstractClientPlayer player) {
      PlayingMotion motion = this.withHand(player, null);
      return motion != null && motion.motion().body() && (!motion.motion().givesWay() || !OtherAnimations.takesFromMotion(player)) ? motion : null;
   }

   private PlayingMotion forHand(AbstractClientPlayer player, InteractionHand hand) {
      PlayingMotion motion = this.playing.isEmpty() ? null : this.withHand(player, arm(player, hand));
      return motion != null && showsOwnHand(motion.motion()) ? motion : null;
   }

   private static boolean showsOwnHand(HandMotion motion) {
      return motion.ownHand() && (!motion.givesWay() || !OtherAnimations.drawsOwnHands());
   }

   private static HumanoidArm arm(AbstractClientPlayer player, InteractionHand hand) {
      return hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
   }

   public boolean drawOwnHand(AbstractClientPlayer player, InteractionHand hand, ItemStack stack, PoseStack pose, SubmitNodeCollector collector, int light) {
      this.handPass[hand.ordinal()] = this.frameNo;
      PlayingMotion motion = this.forHand(player, hand);
      if (motion == null) {
         return false;
      }

      motion.seen(stack);
      if (motion.stowed() < 1.0F) {
         return false;
      }

      if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof AvatarRenderer<?> renderer) {
         motion.drawArm(pose, collector, light, renderer);
      }

      return true;
   }

   public boolean busy(LocalPlayer player, InteractionHand hand) {
      return player != null && this.forHand(player, hand) != null;
   }

   public boolean lowers(LocalPlayer player, InteractionHand hand) {
      PlayingMotion motion = player == null ? null : this.forHand(player, hand);
      return motion != null && !motion.endsBare();
   }

   public float stowed(AbstractClientPlayer player, InteractionHand hand, float equipped) {
      PlayingMotion motion = this.forHand(player, hand);
      if (motion != null) {
         return motion.stowed();
      }

      float since = (float)(Util.getNanos() - this.back[hand.ordinal()]) / 1.0E9F;
      return this.back[hand.ordinal()] != 0L && !(since >= 0.45F) ? Math.max(equipped, 1.0F - BodyMath.smoothstep(0.0F, 0.45F, since)) : equipped;
   }

   private MotionBody body(Entity entity) {
      return !this.bodies.isEmpty() && entity instanceof AbstractClientPlayer player ? this.bodies.get(player) : null;
   }

   public void extracted(Entity entity, EntityRenderState state) {
      if (state != null) {
         Beds.get().extracted(entity, state);
         if (state instanceof ArmedEntityRenderState armed && this.moves(entity)) {
            armed.attackTime = 0.0F;
         }

         if (!this.bodies.isEmpty() || !this.drops.isEmpty()) {
            Vec3 offset = BodyAnimator.get().offset(entity) == null ? this.offset(entity) : null;
            if (offset != null) {
               state.x = state.x + offset.x;
               state.y = state.y + offset.y;
               state.z = state.z + offset.z;
            }

            MotionBody body = this.body(entity);
            if (body != null) {
               this.drawn.put(state, body);
               if (state instanceof ArmedEntityRenderState armed && held(body, body.arm()) < 0.02F) {
                  if (body.arm() == HumanoidArm.RIGHT) {
                     armed.rightHandItemState.clear();
                     armed.rightHandItemStack = ItemStack.EMPTY;
                  } else {
                     armed.leftHandItemState.clear();
                     armed.leftHandItemStack = ItemStack.EMPTY;
                  }
               }
            }
         }
      }
   }

   private Vec3 offset(Entity entity) {
      if (!this.drops.isEmpty() && entity instanceof ItemEntity) {
         return this.dropOffset(entity);
      }

      MotionBody body = this.body(entity);
      return body != null && body.isPosed() && !PlayingMotion.firstPerson(body.player()) ? body.step(partialTick()) : null;
   }

   public float held(Object state, HumanoidArm arm) {
      MotionBody body = this.drawn.isEmpty() ? null : this.drawn.get(state);
      return body == null ? 1.0F : held(body, arm);
   }

   private static float held(MotionBody body, HumanoidArm arm) {
      return body.isPosed() && body.arm() == arm ? body.held() : 1.0F;
   }

   public boolean stillsSwing(AbstractClientPlayer player) {
      if (Beds.get().stills(player)) {
         return true;
      }

      for (PlayingMotion each : this.playing) {
         if (each.player() == player && each.hasHand() && each.motion().ownHand()) {
            return true;
         }
      }

      return false;
   }

   private boolean moves(Entity entity) {
      return Beds.get().stills(entity) || !this.playing.isEmpty() && entity instanceof AbstractClientPlayer player && this.forBody(player) != null;
   }

   public void pose(HumanoidModel<?> model, Object state) {
      MotionBody body = this.drawn.isEmpty() ? null : this.drawn.get(state);
      if (body != null) {
         body.apply(model, partialTick());
      }

      Beds.get().pose(model, state);
   }

   private record Change(BiPredicate<BlockState, BlockState> which, WorldHooks.BlockChange listener) {
   }

   private static final class Drop {
      final PlayingMotion motion;
      long out;

      Drop(PlayingMotion motion) {
         this.motion = motion;
      }
   }

   private record Event(Predicate<BlockState> which, WorldHooks.BlockEvent listener) {
   }

   private static final class HeldSound {
      final ClientLevel level;
      final Vec3 at;
      final SoundEvent event;
      final Runnable play;
      PlayingMotion motion;
      boolean block;
      int ticks;

      HeldSound(ClientLevel level, Vec3 at, SoundEvent event, Runnable play) {
         this.level = level;
         this.at = at;
         this.event = event;
         this.play = play;
      }

      boolean due(List<PlayingMotion> playing) {
         return !playing.contains(this.motion) || this.motion.has(this.motion.motion().sounds().until());
      }
   }

   private static final class Unclaimed {
      final ClientLevel level;
      final BlockPos pos;
      final BiConsumer<AbstractClientPlayer, InteractionHand> listener;
      int ticks;

      Unclaimed(ClientLevel level, BlockPos pos, BiConsumer<AbstractClientPlayer, InteractionHand> listener) {
         this.level = level;
         this.pos = pos;
         this.listener = listener;
      }
   }

   private record Use(Predicate<BlockState> which, WorldHooks.BlockUse listener) {
   }
}
