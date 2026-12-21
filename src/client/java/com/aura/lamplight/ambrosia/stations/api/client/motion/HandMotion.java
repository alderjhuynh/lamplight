package com.aura.lamplight.ambrosia.stations.api.client.motion;

import com.aura.lamplight.ambrosia.stations.impl.client.motion.Motions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleFunction;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.ApiStatus.Experimental;

@Experimental
public final class HandMotion {
   private final Identifier clip;
   private final AbstractClientPlayer player;
   private Vec3 target = Vec3.ZERO;
   private Direction face = Direction.NORTH;
   private InteractionHand hand = InteractionHand.MAIN_HAND;
   private float camera = 1.0F;
   private MotionThing thing;
   private final List<HandMotion.Look> looks = new ArrayList<>();
   private HandMotion.Sounds sounds;
   private String drops;
   private BooleanSupplier landed = () -> true;
   private float speed = 1.0F;
   private boolean ownHand = true;
   private boolean body = true;
   private boolean givesWay;
   private float yaw = Float.NaN;
   private DoubleFunction<Vec3> way;
   private BooleanSupplier stays;
   private Runnable after;
   private final Map<String, List<Runnable>> marks = new HashMap<>();

   private HandMotion(Identifier clip, AbstractClientPlayer player) {
      this.clip = Objects.requireNonNull(clip, "clip");
      this.player = Objects.requireNonNull(player, "player");
   }

   public static HandMotion of(Identifier clip, AbstractClientPlayer player) {
      return new HandMotion(clip, player);
   }

   public HandMotion target(Vec3 point, Direction face) {
      this.target = point;
      this.face = face;
      return this;
   }

   public HandMotion hand(InteractionHand hand) {
      this.hand = hand;
      return this;
   }

   public HandMotion camera(float strength) {
      this.camera = strength;
      return this;
   }

   public HandMotion thing(MotionThing thing) {
      this.thing = thing;
      return this;
   }

   public HandMotion look(BlockPos pos, UnaryOperator<BlockState> as, String until) {
      this.looks.add(new HandMotion.Look(pos.immutable(), null, as, until));
      return this;
   }

   public HandMotion look(BlockPos pos, Predicate<BlockState> over, UnaryOperator<BlockState> as, String until) {
      this.looks.add(new HandMotion.Look(pos.immutable(), over, as, until));
      return this;
   }

   public HandMotion moves(DoubleFunction<Vec3> way) {
      this.way = way;
      return this;
   }

   public HandMotion sounds(String until, SoundEvent... events) {
      this.sounds = new HandMotion.Sounds(Set.of(events), until);
      return this;
   }

   public HandMotion drops(String until) {
      this.drops = until;
      return this;
   }

   public HandMotion landed(BooleanSupplier landed) {
      this.landed = landed;
      return this;
   }

   public HandMotion stays(BooleanSupplier more, Runnable after) {
      this.stays = more;
      this.after = after;
      return this;
   }

   public HandMotion on(String mark, Runnable what) {
      this.marks.computeIfAbsent(mark, name -> new ArrayList<>()).add(what);
      return this;
   }

   public HandMotion speed(float speed) {
      this.speed = Math.max(speed, 0.05F);
      return this;
   }

   public HandMotion ownHand(boolean shown) {
      this.ownHand = shown;
      return this;
   }

   public HandMotion body(boolean shown) {
      this.body = shown;
      return this;
   }

   public HandMotion givesWay(boolean yes) {
      this.givesWay = yes;
      return this;
   }

   public HandMotion yaw(float degrees) {
      this.yaw = degrees;
      return this;
   }

   public static boolean isPlaying(AbstractClientPlayer player, Vec3 target) {
      return Motions.get().isPlaying(player, target);
   }

   public boolean play() {
      return Motions.get().play(this);
   }

   public Identifier clip() {
      return this.clip;
   }

   public AbstractClientPlayer player() {
      return this.player;
   }

   public Vec3 target() {
      return this.target;
   }

   public Direction face() {
      return this.face;
   }

   @Nullable
   public DoubleFunction<Vec3> way() {
      return this.way;
   }

   public InteractionHand hand() {
      return this.hand;
   }

   public HumanoidArm arm() {
      return this.hand == InteractionHand.MAIN_HAND ? this.player.getMainArm() : this.player.getMainArm().getOpposite();
   }

   public float camera() {
      return this.camera;
   }

   @Nullable
   public MotionThing thing() {
      return this.thing;
   }

   public List<HandMotion.Look> looks() {
      return this.looks;
   }

   public float speed() {
      return this.speed;
   }

   public boolean ownHand() {
      return this.ownHand;
   }

   public boolean body() {
      return this.body;
   }

   public boolean givesWay() {
      return this.givesWay;
   }

   public float yaw() {
      return Float.isNaN(this.yaw) ? this.player.getYRot() : this.yaw;
   }

   @Nullable
   public HandMotion.Sounds sounds() {
      return this.sounds;
   }

   @Nullable
   public String drops() {
      return this.drops;
   }

   public BooleanSupplier landed() {
      return this.landed;
   }

   @Nullable
   public BooleanSupplier stays() {
      return this.stays;
   }

   @Nullable
   public Runnable after() {
      return this.after;
   }

   public Map<String, List<Runnable>> marks() {
      return this.marks;
   }

   public record Look(BlockPos pos, @Nullable Predicate<BlockState> over, UnaryOperator<BlockState> as, String until) {
   }

   public record Sounds(Set<SoundEvent> events, String until) {
   }
}
