package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.ModelWork;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerBook;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerGait;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerGesture;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerGrip;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerKey;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerLively;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerPose;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerReach;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerSit;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerStrain;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerTool;
import com.aura.lamplight.ambrosia.stations.api.scene.player.PlayerWalk;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.body.BodyMath;
import com.aura.lamplight.ambrosia.stations.impl.body.StandWay;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStations;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.network.BodyState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class BodyAnimation {
   private static final int RIGHT = 0;
   private static final int LEFT = 1;
   private static final Vector3fc ZERO = new Vector3f();
   private static final float CLEAR_PACE = 22.0F;
   private static final float SIT_PACE = 0.7F;
   private static final float STRIDE = 4.0F;
   private static final float ROUND_APART = 40.0F;
   private static final float REGOAL = 10.0F;
   private static final float HOME_SLACK = 40.0F;
   private static final float ARRIVED = 0.88F;
   private static final float SIDE_STEP = 22.0F;
   private static final float STEP_SWING = 0.5F;
   private static final float STEP_LEAST = 0.16F;
   private static final float LEG_LENGTH = 0.703125F;
   private static final float ARM_SWING = 0.6F;
   private static final float TIPTOE_LEG = 0.95F;
   private static final float TIPTOE_ARM = 0.9F;
   private static final float TIPTOE_WOBBLE = 0.07F;
   private static final float TOES_TILT = 0.1F;
   private static final float STRAIN_PICK = 0.15F;
   private static final float STRAIN_WOBBLE = 1.2F;
   private static final float STROLL_OVER = 0.25F;
   private static final float STROLL_NEAREST = 50.0F;
   private static final float AWAY_EVEN = 6.0F;
   private static final float AWAY_STEP = 4.0F;
   private static final float AWAY_MOST = 80.0F;
   private static final double AWAY_REACH = 0.8125;
   private static final float SHOULDER_OUT = 6.0F;
   private static final float SHOULDER_TURN = 0.6F;
   private static final float STROLL_FURTHEST = 150.0F;
   private static final float HOP_SECONDS = 0.42F;
   private static final float SIDE_SPREAD = 0.55F;
   private static final float STEP_DIP = 0.6F;
   private static final float WALK_FACING = 0.6F;
   private static final float SIDE_STEPPED = 0.3F;
   private static final float SETTLE_SECONDS = 0.45F;
   private static final float SETTLE_DEPTH = 0.9F;
   private static final float CARRY_UNTIL = 0.55F;
   private static final float RADIUS_STEP = 0.06F;
   private static final float LIVELY_TOP = 1.6F;
   private static final float NEAR_WAY = 0.45F;
   private static final float STEP_HOP = 1.4F;
   private static final float ARM_SWAY = 2.3F;
   private static final float ARM_SWAY_DAMPING = 0.32F;
   private static final float HEAD_BOB = 2.8F;
   private static final float HEAD_BOB_DAMPING = 0.38F;
   private static final float SHIFT_PACE = 0.8F;
   private static final float SHIFT_TILT = 2.5F;
   private static final float SHIFT_LEG = 6.0F;
   private static final float STANCE_FIRST = 6.0F;
   private static final float STANCE_LEAST = 7.0F;
   private static final float STANCE_MOST = 14.0F;
   private static final float STANCE_PACE = 0.55F;
   private static final float GAIT_STANCE = 0.9F;
   private static final int WAY_WORK = 0;
   private static final int WAY_DONE = 1;
   private static final int WAY_STROLL = 2;
   private static final int WAY_BACK = 3;
   private static final int WAY_HOME = 4;
   private static final float WORK_HURRY = 0.35F;
   private static final float FADE_PACE = 7.0F;
   private static final double MODEL_GIRTH = 0.42;
   private static final double MIDDLE_GIRTH = 0.24;
   private static final float ARRIVE_FROM = 0.5F;
   private static final float MAX_HEAD_YAW = (float)Math.toRadians(50.0);
   private static final float MAX_HEAD_PITCH = (float)Math.toRadians(28.0);
   private static final float IDLE_LOOK = 0.45F;
   private static final float LOOK_WITHIN = 9.0F;
   private static final float HIPS_BACK = 1.5F;
   private static final float FULL_LEAN = (float)Math.toRadians(35.0);
   private static final float HANDS_APART = 3.5F;
   private static final float HAND_FREQUENCY = 2.0F;
   private static final float HAND_DAMPING = 1.0F;
   private static final float HAND_TRAVEL = 70.0F;
   private static final float STANCE_IN = 1.6F;
   private static final float STANCE_OUT = 1.0F;
   private static final float ARM_PACE = 1.4F;
   private static final float TORSO_PACE = 1.5F;
   private static final float RISE_UP = 1.0F;
   private static final float RISE_DOWN = 0.45F;
   private static final float RISE_AWAY = 1.3F;
   private static final float WALK_BACK = 1.35F;
   private static final float SITS = 2.0F;
   private static final float LANDS_WITHIN = 0.8F;
   private static final float GESTURE_PACE = 1.2F;
   private static final float INTENT_PACE = 1.3F;
   private static final float ASIDE_PACE = 0.9F;
   private static final float TURN_PACE = 1.25F;
   private static final float WALK_TURNS = 0.14F;
   private static final float STEP_ASIDE = 0.7F;
   private static final float WALK_ALONG = 1.8F;
   private static final float POSE_PACE = 9.0F;
   private static final float FLOW_SETTLES = 4.74F;
   private static final float CARRY_UNDER = 1.2F;
   private static final float LET_GO_DROP = 3.0F;
   private static final float READ_OUT = 1.3F;
   private static final float READ_AWAY = 1.05F;
   private static final float READ_AWAY_QUICK = 0.55F;
   private static final float BOOK_TAKEN = 0.34F;
   private static final float BOOK_SHARED = 0.5F;
   private static final float BOOK_OPENS = 0.76F;
   private static final float READ_APART = 2.9F;
   private static final float READ_HIGH = 5.0F;
   private static final float READ_AHEAD = 8.4F;
   private static final float HEAD_ROOM = 9.5F;
   private static final float POCKET_HAS = 0.42F;
   private static final float MAX_READ_PITCH = (float)Math.toRadians(40.0);
   private static final float ARC_PER_PIXEL = 0.5F;
   private static final float SOLIDS_EVERY = 0.5F;
   private static final double ARM_GIRTH = 0.087890625;
   private static final float GRIP_NEAR = 1.5F;
   private static final float GRIP_CLOSES = 0.12F;
   private static final float GRIP_CATCHES = 0.3F;
   private static final float GRIP_WITHIN = 6.0F;
   private final AbstractClientPlayer player;
   private final ClientStation station;
   private BodyState state = BodyState.NONE;
   private boolean started;
   private boolean gone;
   private boolean finished;
   private boolean decided;
   private boolean placedAt;
   private float airFor;
   private Vec3 spot;
   private List<Vec3> corners = List.of();
   private float legYaw;
   private float roundAt = Float.NaN;
   private float roundGoal = Float.NaN;
   private float roundFrom;
   private float roundSpan;
   private float roundT = 1.0F;
   private float roundSeconds = 1.0F;
   private float roundHeading;
   private float roundTurn;
   private float homeAngle = Float.NaN;
   private Vec3 roundOffset = Vec3.ZERO;
   private float stepPhase;
   private float stepSwing;
   private float stepDip;
   private float settled = Float.MAX_VALUE;
   private float roundRadius;
   private float radiusFrom;
   private float radiusTo;
   private float roundLength;
   private final LivelyWay way = new LivelyWay();
   private boolean onWay;
   private PlayerGait stepGait;
   private float roundMoved;
   private float walkedUp;
   private float stepVary = 1.0F;
   private boolean hopStep;
   private int stepCount;
   private float armSway;
   private float armSwayRate;
   private float headBob;
   private float headBobRate;
   private float shiftIn = 2.5F;
   private float shiftGoal;
   private final BodyMath.Soft shifting = new BodyMath.Soft();
   private float flow;
   private final BodyAnimation.Values poseRate = new BodyAnimation.Values();
   private final BodyAnimation.Values unbeaten = new BodyAnimation.Values();
   private boolean beaten;
   private String beatName = "";
   private float beatAmount;
   private String leavingName = "";
   private float leavingStart;
   private float leavingFor;
   private final BodyMath.Soft gaitShare = new BodyMath.Soft();
   private String stanceNow = "";
   private String stanceBefore = "";
   private float stanceIn = 6.0F;
   private final BodyMath.Soft stanceShare = new BodyMath.Soft();
   private float glanceLeft;
   private Vec3 glanceAt = Vec3.ZERO;
   private final ArrayDeque<ModelWork> works = new ArrayDeque<>();
   private ModelWork work;
   private boolean touched;
   private final Quaternionf[] clearing = new Quaternionf[]{new Quaternionf(), new Quaternionf()};
   private float clearedAt = Float.NaN;
   private boolean touchDue;
   private float workPace = 1.0F;
   private float shotPace = 1.0F;
   private float sinceWork = Float.MAX_VALUE;
   private boolean stepBackDue;
   private boolean sitting;
   private boolean seatDue;
   private boolean gettingUp;
   private boolean standingUp;
   private float getUpStart;
   private float getUpFor;
   private float seatAtGetUp;
   private float seatAmount;
   private String sitPose = "";
   private String lastSit = "";
   private int sat;
   private final BodyMath.Soft seat = new BodyMath.Soft();
   private boolean restDue;
   private float sinceDone = Float.MAX_VALUE;
   private boolean doneDue;
   private boolean afterWork;
   private int strollBeat = -1;
   private float avoidAngle = Float.NaN;
   private boolean doneShot;
   private String lastDone = "";
   private boolean backing;
   private boolean newWork;
   private final Vector3f workTarget = new Vector3f();
   private String waitingShot = "";
   private boolean workHeld;
   private float fade = 1.0F;
   private Vec3 start = Vec3.ZERO;
   private static final float OTHERS_OUT = 0.25F;
   private float walkLength;
   private float walk;
   private float walkRate;
   private float swing;
   private float stride;
   private Vec3 carried = Vec3.ZERO;
   private float inherited;
   private boolean turnsToStation;
   private boolean fits = true;
   private final BodyMath.Soft aside = new BodyMath.Soft();
   private float asideGoal;
   private float asideAsked = Float.NaN;
   private float faceYaw;
   private float turnedBackFor;
   private float weight;
   private final BodyMath.Soft stance = new BodyMath.Soft();
   private Vec3 offset = Vec3.ZERO;
   private Vec3 groundOffset = Vec3.ZERO;
   private float yaw;
   private final BodyMath.Soft facing = new BodyMath.Soft();
   private boolean engaged;
   private float lean;
   private float twist;
   private float tilt;
   private final BodyMath.Soft leaning = new BodyMath.Soft();
   private final BodyMath.Soft twisting = new BodyMath.Soft();
   private final BodyMath.Soft tilting = new BodyMath.Soft();
   private final BodyAnimation.Values asked = new BodyAnimation.Values();
   private final BodyAnimation.Values pose = new BodyAnimation.Values();
   private boolean posed;
   private final BodyAnimation.Values blend = new BodyAnimation.Values();
   private final BodyAnimation.Values keyFrom = new BodyAnimation.Values();
   private final BodyAnimation.Values keyTo = new BodyAnimation.Values();
   private final BodySpring[] hands = new BodySpring[]{new BodySpring(), new BodySpring()};
   private final Vector3f[] lead = new Vector3f[]{new Vector3f(), new Vector3f()};
   private final Vector3f[] palm = new Vector3f[]{new Vector3f(), new Vector3f()};
   private final float[] closed = new float[2];
   private final Vector3f aimed = new Vector3f();
   private final float[] armWeight = new float[2];
   private final BodyMath.Soft[] armEase = new BodyMath.Soft[]{new BodyMath.Soft(), new BodyMath.Soft()};
   private final float[] armStretch = new float[]{1.0F, 1.0F};
   private final Quaternionf[] armTurn = new Quaternionf[]{new Quaternionf(), new Quaternionf()};
   private final Vector3f[] armJoint = new Vector3f[]{new Vector3f(), new Vector3f()};
   private final Vector3f handAt = new Vector3f();
   private final Vector3f neck = new Vector3f();
   private final Vector3f headAt = new Vector3f();
   private float pocket;
   private float pocketTime;
   private final Vector3f pocketAt = new Vector3f();
   private final BodySpring look = new BodySpring();
   private float headYaw;
   private float headPitch;
   private float lookWeight;
   private final BodyMath.Soft intent = new BodyMath.Soft();
   private float hipsBack;
   private float rise;
   private float heldRise;
   private boolean onStool;
   private float tiptoe;
   private int tiptoeArm = 0;
   private boolean strained;
   private float onBothToes;
   private float strainTilt;
   private float settling;
   private final BodyMath.Soft rising = new BodyMath.Soft();
   private final BodyMath.Standing standing = new BodyMath.Standing();
   private final List<AABB> solids = new ArrayList<>();
   private float solidsAt = Float.NEGATIVE_INFINITY;
   private Item carriedItem = Items.AIR;
   private ItemStack carriedStack = ItemStack.EMPTY;
   private final BodyMath.Soft inFist = new BodyMath.Soft();
   private boolean carriedInScene;
   private boolean carriedTool;
   private final BodyMath.Soft toolSwing = new BodyMath.Soft();
   private final Quaternionf[] applied = new Quaternionf[]{new Quaternionf(), new Quaternionf()};
   private float read;
   private final Vector3f bookAt = new Vector3f();
   private float bookSize;
   private float bookOpen;
   private float bookTilt;
   private float clock;
   private String shotName = "";
   private float shotStart;
   private String heldName = "";
   private float heldWeight;
   private final BodyMath.Soft heldEase = new BodyMath.Soft();
   private final BodyMath.Reach reach = new BodyMath.Reach();
   private final BodyMath.Reach flat = new BodyMath.Reach();
   private final Matrix3f torso = new Matrix3f();
   private final Vector3f hip = new Vector3f();
   private final Vector3f grounded = new Vector3f();

   BodyAnimation(AbstractClientPlayer player, ClientStation station) {
      this.player = player;
      this.station = station;
   }

   public AbstractClientPlayer player() {
      return this.player;
   }

   public ClientStation station() {
      return this.station;
   }

   public float weight() {
      return this.weight;
   }

   public Vec3 offset() {
      return this.offset;
   }

   public Vec3 groundOffset() {
      return this.groundOffset;
   }

   public float airborne() {
      return (float)Math.max(0.0, this.offset.y - this.groundOffset.y) + Math.max(0.0F, this.rise) * this.weight * 0.05859375F;
   }

   public float yaw() {
      return this.yaw;
   }

   public boolean turns() {
      return this.turnsToStation && this.engaged;
   }

   public boolean shows() {
      return this.engaged || this.weight > 0.001F || this.walk > 0.0F || this.stride > 0.01F;
   }

   float others() {
      return 1.0F - Math.max(this.weight, BodyMath.smoothstep(0.0F, 0.25F, this.walk));
   }

   boolean isFinished() {
      return this.finished;
   }

   boolean isLeaving() {
      return this.gone || !this.state.active();
   }

   void leave() {
      this.gone = true;
   }

   void queue(ModelWork next) {
      this.works.add(next);
   }

   boolean cancel(ModelWork piece) {
      Iterator<ModelWork> waiting = this.works.iterator();

      while (waiting.hasNext()) {
         if (waiting.next() == piece) {
            waiting.remove();
            finish(piece, null);
            return true;
         }
      }

      if (this.work == piece && !this.touched) {
         this.work = null;
         this.touchDue = false;
         if (this.waitingShot.equals(piece.gesture())) {
            this.waitingShot = "";
         }

         if (this.shotName.equals(piece.gesture()) || this.strained) {
            this.shotName = "";
         }

         this.strained = false;
         finish(piece, null);
         if (this.works.isEmpty()) {
            PlayerWalk walk = this.options().walk();
            this.afterWork = true;
            this.restDue = walk.stays() && walk.rests() && walk.beside() != 0.0F;
            this.sinceDone = 0.0F;
         }

         return true;
      } else {
         return false;
      }
   }

   void dropWork() {
      if (this.work != null && !this.touched) {
         finish(this.work, null);
      }

      this.work = null;
      this.touched = false;
      this.touchDue = false;

      while (!this.works.isEmpty()) {
         finish(this.works.poll(), null);
      }
   }

   private static void finish(ModelWork piece, Vec3 hand) {
      try {
         piece.done().accept(hand);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.warn("A station's work for the player's model failed", e);
      }
   }

   private void startWork(boolean stay, PlayerOptions options) {
      if (this.work == null && !this.works.isEmpty() && stay && !(this.walk < 1.0F)) {
         this.work = this.works.poll();
         this.strained = false;
         this.touched = false;
         this.touchDue = false;
         this.workPace = 1.0F + 0.35F * Math.min(this.works.size(), 3);
         this.workTarget.set(this.work.point());
         this.workHeld = true;
         this.afterWork = false;
         if (rounds(options) && this.spot != null && options.walk().follow()) {
            this.newWork = true;
            this.waitingShot = this.work.gesture();
            this.shotName = "";
         } else {
            this.shotName = this.work.gesture();
            this.shotStart = this.clock;
            this.shotPace = this.workPace;
         }
      }
   }

   void carryOn(BodyAnimation from) {
      this.carried = from.offset;
      this.rise = from.rise;
      this.heldRise = from.heldRise;
      this.rising.snap(from.heldRise);
      this.standing.reach(from.standing.height(), true, 0.0F);

      for (int arm = 0; arm < 2; arm++) {
         if (from.hands[arm].isPlaced()) {
            this.hands[arm].snap(from.hands[arm].value());
            this.lead[arm].set(from.lead[arm]);
            this.palm[arm].set(from.palm[arm]);
         }

         this.armWeight[arm] = from.armWeight[arm];
         this.armEase[arm].snap(from.armWeight[arm]);
      }

      this.weight = from.weight;
      this.stance.snap(from.weight);
      this.inherited = from.weight;
      if (from.engaged) {
         this.engaged = true;
         this.yaw = from.yaw;
         this.facing.snap(from.yaw);
      }

      if (from.posed) {
         this.posed = true;
         this.pose.copy(from.pose);
         this.lean = from.lean;
         this.twist = from.twist;
         this.tilt = from.tilt;
         this.leaning.snap(this.lean);
         this.twisting.snap(this.twist);
         this.tilting.snap(this.tilt);
      }

      this.intent.snap(from.intent.isSet() ? from.intent.value() : 0.45F);
      this.read = from.read;
      this.stride = from.stride;
      this.swing = from.swing;
   }

   void setState(BodyState next) {
      if (!this.started) {
         this.started = next.active();
      } else if (next.active() && next.beat() != this.state.beat() && !next.shot().isEmpty() && this.work == null && this.works.isEmpty() && !this.doneShot) {
         this.shotName = next.shot();
         this.shotStart = this.clock;
         if (next.reaching()) {
            this.newWork = true;
            this.workTarget.set(next.target());
         } else if (this.options().gesture(this.shotName).filter(gesture -> gesture.stroll() > 0.0F).isPresent()) {
            this.strollBeat = next.beat();
         }
      }

      if (next.active() && !next.held().isEmpty() && !next.held().equals(this.heldName)) {
         this.heldName = next.held();
      }

      this.state = next;
   }

   public BodyState bodyState() {
      return this.state;
   }

   private PlayerReach reachOptions() {
      return this.options().reach();
   }

   private PlayerOptions options() {
      return this.station.scene() == null ? PlayerOptions.DEFAULT : this.station.scene().definition().player();
   }

   public boolean hidesHeld() {
      return this.weight > 0.5F && !this.station.isHeld() && this.options().hideHeld();
   }

   public ItemStack carried() {
      boolean forWork = this.work != null && !this.touched && !this.work.item().isEmpty();
      return !(this.weight <= 0.5F) && (!this.player.isLocalPlayer() || forWork || this.reachOptions().tool().holdItems()) && !(this.inFist.value() < 0.03F)
         ? this.carriedStack
         : ItemStack.EMPTY;
   }

   public void holdCarried(PoseStack poseStack) {
      float held = Clamp.clamp(this.inFist.value(), 0.0F, 1.0F);
      PlayerTool tool = this.reachOptions().tool();
      boolean asTool = this.carriedTool && tool.enabled();
      if (!(held >= 0.999F) || asTool) {
         int working = this.workingArm(this.options());
         Vector3f at = BodyMath.toModel(this.palm[working], new Vector3f()).div(16.0F);
         poseStack.translate(at.x, at.y + (1.0F - held) * 3.0F / 16.0F, at.z);
         float size = held;
         if (asTool) {
            Quaternionf want = BodyMath.modelRotation(this.toolSwing.value() * (float) (Math.PI / 180.0), 0.0F, 0.0F, new Quaternionf());
            poseStack.mulPose(want.mul(new Quaternionf(this.applied[working]).invert()));
            size *= tool.scale();
         }

         poseStack.scale(size, size, size);
         poseStack.translate(-at.x, -at.y, -at.z);
      }
   }

   public boolean holdsItems() {
      return this.weight > 0.5F && this.reachOptions().tool().holdItems();
   }

   private void carry(float dt, boolean stay) {
      ItemStack forWork = stay && this.work != null && !this.touched ? this.work.item() : ItemStack.EMPTY;
      Item item = !forWork.isEmpty() ? forWork.getItem() : (stay && this.state.active() && !this.carriedInScene ? this.state.carried() : Items.AIR);
      if (this.pocket > 0.0F && stay) {
         if (item != Items.AIR && this.pocketTime < 0.42F) {
            item = Items.AIR;
         } else if (item == Items.AIR && this.carriedItem != Items.AIR && this.pocketTime < 0.42F) {
            item = this.carriedItem;
         }
      }

      if (item != Items.AIR) {
         this.carriedTool = forWork.isEmpty() && this.state.tool();
      }

      if (item != Items.AIR && item != this.carriedItem) {
         this.carriedItem = item;
         this.carriedStack = forWork.isEmpty() ? new ItemStack(item) : forWork.copyWithCount(1);
         if (this.inFist.value() > 0.5F) {
            this.inFist.snap(1.0F);
         }
      }

      this.inFist.update(item == Items.AIR ? 0.0F : 1.0F, dt, item == Items.AIR ? 2.2F : 3.0F);
      if (item == Items.AIR && this.inFist.value() < 0.03F) {
         this.carriedItem = Items.AIR;
         this.carriedStack = ItemStack.EMPTY;
      }
   }

   public float bookSize() {
      return this.bookSize * Clamp.clamp((this.weight - 0.4F) / 0.4F, 0.0F, 1.0F);
   }

   public Vector3fc bookAt() {
      return this.bookAt;
   }

   public float bookOpen() {
      return this.bookOpen;
   }

   public float bookTilt() {
      return this.bookTilt;
   }

   public Identifier bookTexture() {
      return this.options().book().texture();
   }

   public String trace() {
      return String.format(
            Locale.ROOT,
            "w=%.3f walk=%.3f off=%.3f,%.3f,%.3f yaw=%.1f lean=%.1f twist=%.1f rise=%.2f R=%.2f,%.2f,%.2f/%.2f L=%.2f,%.2f,%.2f/%.2f read=%.2f fist=%.2f stride=%.2f",
            this.weight,
            this.walk,
            this.offset.x,
            this.offset.y,
            this.offset.z,
            this.yaw,
            this.lean * (180.0F / (float)Math.PI),
            this.twist * (180.0F / (float)Math.PI),
            this.rise,
            this.palm[0].x,
            this.palm[0].y,
            this.palm[0].z,
            this.armWeight[0],
            this.palm[1].x,
            this.palm[1].y,
            this.palm[1].z,
            this.armWeight[1],
            this.read,
            this.inFist.value(),
            this.stride
         )
         + (
            Float.isNaN(this.roundAt)
               ? ""
               : String.format(Locale.ROOT, " round=%.0f>%.0f home=%.0f t=%.2f fade=%.2f", this.roundAt, this.roundGoal, this.homeAngle, this.roundT, this.fade)
         );
   }

   public float clock() {
      return this.clock;
   }

   boolean occupied() {
      return this.roundT < 1.0F
         || !this.waitingShot.isEmpty()
         || !this.shotName.isEmpty()
         || this.work != null
         || !this.works.isEmpty()
         || this.doneDue
         || this.doneShot
         || this.restDue
         || this.strollBeat >= 0
         || this.sitting
         || this.gettingUp;
   }

   public float stool() {
      return this.onStool ? this.rise * this.weight : 0.0F;
   }

   public float risen() {
      return this.rise * this.weight;
   }

   public Vec3 headShift() {
      if (this.weight <= 0.001F) {
         return Vec3.ZERO;
      }

      float yawRad = this.yaw * (float) (Math.PI / 180.0);
      float sin = Mth.sin(yawRad);
      float cos = Mth.cos(yawRad);
      float x = this.neck.x * this.weight * 0.05859375F;
      float y = (this.neck.y - 12.0F - 12.0F) * this.weight * 0.05859375F;
      float z = this.neck.z * this.weight * 0.05859375F;
      return new Vec3(x * cos - z * sin, y, x * sin + z * cos);
   }

   public float seated() {
      return Math.max(0.0F, -this.pose.offset.y) * this.weight;
   }

   public boolean fits() {
      return this.fits;
   }

   private boolean fits(PlayerOptions options, Vec3 real) {
      Vector3fc looked = this.station.scene().definition().camera().target();
      Vec3 work = this.station.toWorldSteady(looked.x(), looked.y(), looked.z());
      if (this.spot == null && horizontal(work.subtract(real)) > 1.2890625) {
         return false;
      }

      Vec3 feet = this.spot != null ? this.spot : real;
      float shoulder = 22.0F + options.pose(options.idle()).orElse(PlayerPose.STAND).offset().y();
      return BodyMath.inReach((float)(work.y - feet.y) / 0.05859375F, shoulder, options.reach().maxStretch(), options.reach().rise());
   }

   public HumanoidArm workingSide() {
      return this.workingArm(this.options()) == 0 ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
   }

   public float armAtWork(boolean right) {
      return this.armWeight[right ? 0 : 1] * (1.0F - BodyMath.smoothstep(0.0F, 0.25F, this.read));
   }

   private static int side(int arm) {
      return arm == 1 ? 1 : -1;
   }

   private int workingArm(PlayerOptions options) {
      if (!this.station.isHeld()) {
         boolean mainRight = this.player.getMainArm() == HumanoidArm.RIGHT;

         return switch (options.reach().arm()) {
            case MAIN -> mainRight ? 0 : 1;
            case OFF -> mainRight ? 1 : 0;
            case RIGHT -> 0;
            case LEFT -> 1;
         };
      } else {
         Optional<InteractionHand> holding = this.station.heldHand();
         boolean mainHolds = holding.isEmpty() || holding.get() == InteractionHand.MAIN_HAND;
         boolean rightHolds = this.player.getMainArm() == HumanoidArm.RIGHT == mainHolds;
         return rightHolds ? 1 : 0;
      }
   }

   private boolean mirrored(PlayerOptions options) {
      PlayerReach.Arm arm = options.reach().arm();
      boolean mainRight = this.player.getMainArm() == HumanoidArm.RIGHT;
      return arm == PlayerReach.Arm.MAIN && !mainRight || arm == PlayerReach.Arm.OFF && mainRight;
   }

   void update(float dt, float partialTick) {
      this.clock += dt;
      PlayerOptions options = this.options();
      boolean seated = this.player.isPassenger();
      boolean upright = this.player.isAlive()
         && !this.player.isRemoved()
         && !this.player.isSleeping()
         && !this.player.isFallFlying()
         && !this.player.isSpectator()
         && (seated || this.player.getPose() == Pose.STANDING);
      boolean stay = this.started
         && this.state.active()
         && !this.gone
         && upright
         && options.animation()
         && this.station.scene() != null
         && !BodyCompat.yields(this.player);
      Vec3 real = this.player.getPosition(partialTick);
      boolean held = this.station.isHeld();
      this.turnsToStation = !held && !seated;
      this.airFor = stay && !this.player.onGround() && !seated && !held ? this.airFor + dt : 0.0F;
      if (!this.decided && stay && this.airFor < 0.8F) {
         this.decided = this.airFor <= 0.0F;
      } else if (!this.decided && stay) {
         this.decided = true;
      }

      if (this.decided && !this.placedAt && stay) {
         this.placedAt = true;
         this.start = real.add(this.carried);
         StandWay.Way way = !seated && !held && options.walk().enabled()
            ? StandSpot.find(this.station, this.station.scene().definition().camera(), options, this.player, real, side(this.workingArm(options)))
            : null;
         this.spot = way == null ? null : way.end();
         this.corners = way == null ? List.of() : way.corners();
         this.walkLength = this.spot == null ? 0.0F : (this.corners.isEmpty() ? (float)horizontal(this.spot.subtract(this.start)) : (float)way.length());
         this.fits = options.fit() == PlayerOptions.Fit.ANY || seated || held || this.fits(options, real);
         if (this.inherited > 0.0F && (this.spot == null ? this.carried.lengthSqr() < 0.01 : this.walkLength < 0.1F)) {
            this.walk = 1.0F;
         }
      }

      stay = stay && this.fits && this.decided;
      if (!stay && (this.decided || this.gone) && (this.work != null || !this.works.isEmpty())) {
         this.dropWork();
      }

      if (this.spot != null && horizontal(this.spot.subtract(real)) > options.walk().maxDistance() + 1.5) {
         stay = false;
      }

      this.startWork(stay, options);
      PlayerLively lively = rounds(options) ? options.walk().lively().orElse(null) : null;
      this.stepGait = lively == null ? null : (this.onWay ? this.way.gait() : PlayerGait.WALK);
      this.follow(dt, stay, options);
      this.walk(dt, stay, real, options);
      if (rounds(options)) {
         this.step(dt, this.roundMoved + this.walkedUp);
      }

      this.fade(dt, stay, options);
      float aim = stay ? BodyMath.smoothstep(0.5F, 1.0F, this.walk) : 0.0F;
      this.weight = Clamp.clamp(this.stance.update(aim, dt, stay ? 1.6F : 1.0F), 0.0F, 1.0F);
      this.face(dt, partialTick, stay, real);
      if (!stay && this.walk <= 0.0F && this.weight < 0.01F && !this.engaged) {
         this.weight = 0.0F;
         this.stance.snap(0.0F);
         this.offset = Vec3.ZERO;
         this.groundOffset = Vec3.ZERO;
         this.stride = 0.0F;
         this.read = 0.0F;
         this.bookSize = 0.0F;
         this.finished = this.gone || !this.state.active();
      } else {
         this.makeRoom(dt, stay);
         boolean mirror = this.mirrored(options);
         this.flow = lively == null ? 0.0F : lively.flow();
         this.beatAmount = 0.0F;
         this.asked.set(options.pose(options.idle()).orElse(PlayerPose.STAND), mirror);
         if (lively != null && !lively.stances().isEmpty()) {
            this.stance(dt, stay, lively, options, mirror);
         }

         if (this.gettingUp) {
            float up = Clamp.clamp((this.clock - this.getUpStart) / Math.max(this.getUpFor, 0.01F), 0.0F, 1.0F);
            boolean keyed = !this.shotName.isEmpty() && this.shotName.equals(options.walk().sit().map(PlayerSit::getUp).orElse(""));
            this.seatAmount = this.seatAtGetUp * (1.0F - (keyed ? BodyMath.smoothstep(0.3F, 0.6F, up) : BodyMath.smoothstep(0.0F, 1.0F, up)));
            this.seat.snap(this.seatAmount);
         } else {
            this.seatAmount = Clamp.clamp(this.seat.update(this.sitting ? 1.0F : 0.0F, dt, 0.7F), 0.0F, 1.0F);
         }

         Vector3f gestureOffset = this.gestures(dt, stay, options, mirror);
         if (lively != null) {
            this.livelyStance(dt, stay, lively, options, mirror);
         }

         PlayerReach reachOptions = options.reach();
         int working = this.workingArm(options);
         PlayerBook book = options.book();
         boolean reads = stay && this.state.reading() && this.weight > 0.5F && book.enabled() && !held;
         this.read = Clamp.clamp(this.read + dt / (reads ? 1.3F : (stay && this.state.reaching() ? -0.55F : -1.05F)), 0.0F, 1.0F);
         boolean atBook = reads || this.read > 0.289F;
         if (this.read > 0.0F) {
            options.pose(book.pose()).ifPresent(reading -> this.asked.lerp(this.blend.set(reading, mirror), BodyMath.smoothstep(0.15F, 0.8F, this.read)));
         }

         if (!this.posed) {
            this.posed = true;
            this.pose.copy(this.asked);
            this.poseRate.zero();
         } else if (this.flow > 0.0F) {
            if (this.beaten) {
               this.pose.copy(this.unbeaten);
            }

            this.pose.flow(this.asked, this.poseRate, dt, 4.74F / this.flow);
            this.beaten = this.beatAmount > 0.0F;
            if (this.beaten) {
               this.unbeaten.copy(this.pose);
               float amount = this.beatAmount;
               options.pose(this.beatName).ifPresent(beatPose -> this.pose.lerp(this.blend.set(beatPose, mirror), amount));
            }
         } else {
            this.pose.follow(this.asked, 1.0F - (float)Math.exp(-dt * 9.0F));
         }

         float yawRad = this.yaw * (float) (Math.PI / 180.0);
         float sin = Mth.sin(yawRad);
         float cos = Mth.cos(yawRad);
         float shift = this.weight * 0.05859375F;
         float dipShift = this.stepGait != null ? 0.05859375F : shift;
         float up = this.pose.offset.y * shift - this.stepDip * dipShift;
         Vec3 root = real.add(this.offset)
            .add((-this.pose.offset.x * cos - this.pose.offset.z * sin) * shift, up, (-this.pose.offset.x * sin + this.pose.offset.z * cos) * shift);
         this.offset = root.subtract(real);
         this.groundOffset = this.offset.subtract(0.0, up, 0.0);
         this.hipsBack = 1.5F * Clamp.clamp(this.lean / FULL_LEAN, 0.0F, 1.0F) * this.weight;
         this.grounded.set(0.0F, 12.0F, -this.hipsBack);
         this.hip.set(this.grounded).add(0.0F, this.rise, 0.0F);
         boolean live = ClientStations.get().isLive(this.station);
         ClientStation.RemoteHolding carriedThing = live && !this.player.isLocalPlayer() ? this.station.remoteHolding(this.player.getUUID()) : null;
         boolean toolInFist = this.state.tool() && this.reachOptions().tool().enabled() && stay && this.weight > 0.5F;
         boolean heldInFist = toolInFist || this.holdsItems() && stay;
         if (carriedThing != null) {
            carriedThing.setInHand(heldInFist);
         }

         this.carriedInScene = carriedThing != null && !carriedThing.item().isEmpty() && !heldInFist;
         float toolWanted = reachOptions.tool().tilt() + Clamp.clamp(-gestureOffset.y * reachOptions.tool().swing(), -50.0F, 50.0F);
         this.carry(dt, stay && this.weight > 0.5F);
         boolean reaching = stay && (this.state.reaching() || this.workHeld && !this.afterWork) && this.weight > 0.5F && !atBook;
         if (this.gettingUp || this.seatAmount > 0.05F) {
            reaching = false;
         }

         Vector3fc worked = (Vector3fc)(!this.workHeld || this.work == null && this.state.reaching() && this.waitingShot.isEmpty()
            ? this.state.target()
            : this.workTarget);
         boolean holding = reaching && this.state.holds() && this.work == null;
         NodeInstance gripped = holding && live ? this.station.scene().node(this.state.grip()) : null;
         PlayerGrip grip = gripped != null && gripped.isVisible() ? options.grip(this.state.grip()).orElse(PlayerGrip.ORIGIN) : null;
         Vector3f target = new Vector3f();
         Vector3f seen = null;
         Vector3f steady = null;
         Vector3f second = null;
         boolean onThing = false;
         if (grip != null) {
            toBody(this.onNode(gripped, grip.at()), root, sin, cos, target);
            onThing = true;
            if (grip.other().isPresent()) {
               second = toBody(this.onNode(gripped, grip.other().get()), root, sin, cos, new Vector3f());
            }
         } else if (holding) {
            toBody(this.station.toWorld(this.state.target().x(), this.state.target().y(), this.state.target().z()), root, sin, cos, target);
         } else if (reaching && this.carriedInScene && this.work == null) {
            Vector3fc at = carriedThing.position();
            toBody(this.station.toWorld(at.x(), at.y() - 1.2F, at.z()), root, sin, cos, target);
            onThing = true;
         } else if (reaching) {
            float lift = this.state.carried() != Items.AIR ? -1.2F : reachOptions.lift();
            toBody(
               this.station.toWorld(worked.x() + gestureOffset.x, worked.y() + lift + gestureOffset.y, worked.z() + gestureOffset.z), root, sin, cos, target
            );
            steady = toBody(this.station.toWorld(worked.x(), worked.y() + lift, worked.z()), root, sin, cos, new Vector3f());
            if (this.workHeld && this.roundT < 1.0F) {
               seen = new Vector3f(target);
               float out = BodyMath.smoothstep(0.55F, 0.95F, this.roundT);
               Vector3f before = new Vector3f(side(working) * 2.5F, this.hip.y + 5.5F, this.hip.z + 4.0F);
               target.set(new Vector3f(before).lerp(target, out));
               steady.set(before.lerp(steady, out));
            }
         }

         BodyState.Hands tracked = this.state.hands();
         if (tracked.mainOn() && stay && this.weight > 0.5F && !atBook) {
            toBody(this.station.toWorld(tracked.main().x(), tracked.main().y(), tracked.main().z()), root, sin, cos, target);
            steady = new Vector3f(target);
            reaching = true;
            holding = false;
            onThing = true;
            second = tracked.offOn()
               ? toBody(this.station.toWorld(tracked.off().x(), tracked.off().y(), tracked.off().z()), root, sin, cos, new Vector3f())
               : null;
         }

         boolean both = reaching && !holding && !onThing && this.bothHands(options);
         float baseLean = this.pose.body.x * (float) (Math.PI / 180.0);
         float baseTwist = this.pose.body.y * (float) (Math.PI / 180.0);
         float baseTilt = this.pose.body.z * (float) (Math.PI / 180.0);
         float pace = reachOptions.speed();
         Vector3f goal = new Vector3f();
         Vector3f rest = new Vector3f();

         for (int arm = 0; arm < 2; arm++) {
            int side = side(arm);
            this.restPoint(arm, baseLean, baseTwist, baseTilt, rest);
            Optional<Vector3fc> restAt = arm == 0 ? reachOptions.restRight() : reachOptions.restLeft();
            boolean onGrip = false;
            float wanted;
            if (atBook && arm == working) {
               if (this.read < 0.34F) {
                  goal.set(side * 4.0F, this.hip.y + 1.5F, this.hip.z - 3.5F);
               } else {
                  goal.set(side * 2.9F, this.hip.y + 5.0F, this.hip.z + 8.4F);
               }

               wanted = 1.0F;
            } else if (atBook && this.read >= 0.5F) {
               goal.set(side * 2.9F, this.hip.y + 5.0F, this.hip.z + 8.4F);
               wanted = 1.0F;
            } else if (arm == working && this.pocket > 0.0F && !atBook) {
               goal.set(reaching ? target : rest).lerp(this.pocketAt.set(side * 4.6F, this.hip.y - 1.0F, this.hip.z - 0.5F), this.pocket);
               wanted = 1.0F;
            } else if (reaching && arm != working && second != null) {
               goal.set(second);
               onGrip = true;
               wanted = 1.0F;
            } else if (!reaching || arm != working && !both) {
               if (restAt.isPresent() && stay && this.weight > 0.5F && !atBook) {
                  toBody(this.station.toWorld(restAt.get().x(), restAt.get().y(), restAt.get().z()), root, sin, cos, goal);
                  wanted = 1.0F;
               } else {
                  goal.set(rest);
                  wanted = 0.0F;
               }
            } else {
               goal.set(target);
               onGrip = onThing && arm == working;
               if (!onGrip && this.neck.lengthSquared() > 0.0F) {
                  BodyMath.clearOfHead(goal, this.headAt.set(this.neck).add(0.0F, 4.0F, 0.0F), 9.5F);
               }

               if (both) {
                  goal.x += side * 3.5F;
                  if (arm != working) {
                     goal.y = goal.y - 2.0F * (gestureOffset.y - this.heldMove(options).y);
                  }
               }

               wanted = 1.0F;
            }

            if (!this.hands[arm].isPlaced()) {
               this.hands[arm].snap(rest);
               this.palm[arm].set(rest);
               this.lead[arm].set(rest);
            }

            if (arm == working) {
               this.aimed.set(steady != null && !both ? steady : goal);
            }

            if (onGrip && this.closed[arm] >= 1.0F) {
               this.hands[arm].snap(goal);
               this.palm[arm].set(goal);
               this.lead[arm].set(goal);
            } else {
               if (!onGrip && this.closed[arm] > 0.0F) {
                  this.hands[arm].snap(this.palm[arm]);
                  this.lead[arm].set(this.palm[arm]);
                  this.closed[arm] = 0.0F;
               }

               Vector3fc now = this.hands[arm].value();
               float away = (float)Math.sqrt(Mth.square(goal.x - now.x()) + Mth.square(goal.z - now.z()));
               float lifted = Math.min(reachOptions.arc(), away * 0.5F) * this.weight * (atBook ? 0.0F : 1.0F);
               goal.y += lifted;
               float gap = this.lead[arm].distance(goal);
               float step = 70.0F * pace * dt;
               if (gap <= step) {
                  this.lead[arm].set(goal);
               } else {
                  this.lead[arm].lerp(goal, step / gap);
               }

               this.hands[arm].update(this.lead[arm], dt, 2.0F * pace, 1.0F);
               goal.y -= lifted;
               if (onGrip) {
                  float off = this.hands[arm].value().distance(goal);
                  if (off < 1.5F) {
                     this.closed[arm] = Math.min(1.0F, this.closed[arm] + dt / 0.12F);
                  } else if (off < 6.0F || this.closed[arm] > 0.0F) {
                     this.closed[arm] = Math.min(1.0F, this.closed[arm] + dt / 0.3F);
                  }
               }

               this.palm[arm].set(this.hands[arm].value()).lerp(goal, BodyMath.smoothstep(0.0F, 1.0F, this.closed[arm]));
            }

            this.armWeight[arm] = Clamp.clamp(this.armEase[arm].update(wanted, dt, 1.4F * pace), 0.0F, 1.0F);
         }

         float maxLean = held ? 0.0F : (seated ? Math.min(reachOptions.lean(), 18.0F) : reachOptions.lean()) * (float) (Math.PI / 180.0);
         float maxTwist = held ? 0.0F : reachOptions.twist() * (float) (Math.PI / 180.0);
         float maxRise = !held && !seated && !(this.pose.offset.y <= -2.0F) ? reachOptions.rise() : 0.0F;
         float works = this.armWeight[working];
         BodyMath.Obstacle obstacle = !held && !(works < 0.02F) ? this.solids(root, sin, cos) : null;
         if (reaching && maxRise > 0.0F && reachOptions.tiptoe() > 0.0F) {
            BodyMath.solve(
               this.aimed,
               side(working),
               this.grounded,
               baseLean,
               baseTwist,
               baseTilt,
               maxLean,
               maxTwist,
               reachOptions.minStretch(),
               reachOptions.maxStretch(),
               0.0F,
               obstacle,
               this.flat
            );
            if (this.flat.reached) {
               maxRise = 0.0F;
               this.standing.reset();
            } else {
               String straining = reachOptions.strain().map(PlayerStrain::gesture).orElse("");
               if (!straining.isEmpty()
                  && this.work != null
                  && !this.touched
                  && !this.strained
                  && this.shotName.equals(this.work.gesture())
                  && this.clock - this.shotStart < 0.15F
                  && options.gesture(straining).isPresent()) {
                  this.shotName = straining;
                  this.strained = true;
               }
            }
         }

         if (reaching && maxRise > 0.0F) {
            BodyMath.solve(
               this.aimed,
               side(working),
               this.grounded,
               baseLean,
               baseTwist,
               baseTilt,
               maxLean,
               maxTwist,
               reachOptions.minStretch(),
               reachOptions.maxStretch(),
               maxRise,
               obstacle,
               this.reach
            );
            float over = this.aimed.y + this.pose.offset.y * this.weight;
            this.standing.reach(over < 12.0F ? 0.0F : this.reach.rise, holding || onThing || this.heldWeight > 0.5F, dt);
         } else if (maxRise <= 0.0F) {
            this.standing.reset();
         }

         float height = this.standing.height() * this.weight;
         float toes = reachOptions.tiptoe();
         this.onStool = reachOptions.stool() && (toes <= 0.0F || height > toes + reachOptions.hop() + 0.05F);
         boolean onToes = toes > 0.0F && !this.onStool;
         float hold = onToes ? (reaching ? Math.min(height, toes) : 0.0F) : height;
         PlayerStrain strain = onToes && reaching ? reachOptions.strain().orElse(null) : null;
         float sinceTouch = strain == null ? Float.NaN : this.sinceTouch(options);
         if (!Float.isNaN(sinceTouch)) {
            hold *= BodyMath.smoothstep(-strain.toes(), -strain.toes() + 0.3F, sinceTouch) * (1.0F - BodyMath.smoothstep(0.4F, 0.75F, sinceTouch));
         }

         this.heldRise = Math.max(0.0F, this.rising.update(hold, dt, hold > this.heldRise ? 1.0F : (stay ? 0.45F : 1.3F)));
         float hopShare = Float.isNaN(sinceTouch) ? this.hopCurve(options) : strainHop(strain, sinceTouch);
         float hop = onToes && reaching ? Math.min(Math.max(0.0F, height - toes), reachOptions.hop()) * hopShare : 0.0F;
         float onToesShare = onToes ? Clamp.clamp(this.heldRise / Math.min(toes, 1.0F), 0.0F, 1.0F) : 0.0F;
         this.tiptoe = onToesShare;
         this.tiptoeArm = working;
         this.rise = this.heldRise + hop;
         float tiltGoal = 0.0F;
         float settleGoal = 0.0F;
         if (!Float.isNaN(sinceTouch)) {
            this.tiptoe = onToesShare * BodyMath.smoothstep(-strain.lift(), -strain.lift() + 0.22F, sinceTouch);
            float wanted = toes + 0.5F * Math.min(Math.max(0.0F, height - toes), reachOptions.hop());
            float stretched = Clamp.clamp(this.rise / Math.max(wanted, 0.5F), 0.0F, 1.0F);
            tiltGoal = -side(working) * (strain.tilt() * stretched + 1.2F * this.tiptoe * Mth.sin(this.clock * 6.3F)) * (float) (Math.PI / 180.0);
            if (height > 0.05F) {
               settleGoal = sinceTouch > 0.55F && sinceTouch < 1.25F ? Mth.sin((float) Math.PI * (sinceTouch - 0.55F) / 0.7F) : 0.0F;
            }
         }

         this.onBothToes = onToesShare;
         this.strainTilt = Mth.lerp(Math.min(1.0F, dt * 10.0F), this.strainTilt, tiltGoal);
         this.settling = !(settleGoal > this.settling) && !Float.isNaN(sinceTouch)
            ? settleGoal
            : Mth.lerp(Math.min(1.0F, dt * 8.0F), this.settling, settleGoal);
         this.hip.set(this.grounded).add(0.0F, this.rise, 0.0F);
         BodyMath.solve(
            this.palm[working],
            side(working),
            this.hip,
            baseLean,
            baseTwist,
            baseTilt,
            maxLean,
            maxTwist,
            reachOptions.minStretch(),
            reachOptions.maxStretch(),
            0.0F,
            obstacle,
            this.reach
         );
         this.toolSwing
            .update(this.carriedTool ? BodyMath.toolPitch(toolWanted, this.palm[working], 11.0F * reachOptions.tool().scale(), obstacle) : toolWanted, dt, 6.0F);
         float breath = options.breath();
         float breathing = Mth.sin(this.clock * (float) (Math.PI * 5.0 / 9.0)) * 0.7F * (float) (Math.PI / 180.0) * breath;
         this.lean = this.leaning.update(Mth.lerp(works, baseLean, this.reach.lean), dt, 1.5F);
         this.twist = this.twisting.update(Mth.lerp(works, baseTwist, this.reach.twist), dt, 1.5F);
         this.tilt = this.tilting.update(baseTilt, dt, 1.5F);
         if (this.stepGait != null) {
            this.tilt = this.tilt + this.stepGait.sway() * (float) (Math.PI / 180.0) * this.walking() * Mth.sin(this.stepPhase);
            this.followThrough(dt);
         }

         this.tilt = this.tilt + this.strainTilt;
         float leanNow = this.lean + breathing + this.settling * reachOptions.strain().map(PlayerStrain::settle).orElse(0.0F) * (float) (Math.PI / 180.0);
         BodyMath.torso(leanNow, this.twist, this.tilt, this.torso);
         BodyMath.onTorso(this.torso, this.hip, 0.0F, 12.0F, this.neck);

         for (int arm = 0; arm < 2; arm++) {
            int side = side(arm);
            BodyMath.aim(this.palm[arm], side, this.hip, leanNow, this.twist, this.tilt, reachOptions.minStretch(), reachOptions.maxStretch(), this.reach);
            BodyMath.armRotation(this.reach.direction, this.armTurn[arm]);
            this.armStretch[arm] = Mth.lerp(this.armWeight[arm], 1.0F, this.reach.stretch);
            BodyMath.onTorso(this.torso, this.hip, side * 5.0F, 10.0F, this.armJoint[arm]);
            if (arm == working) {
               this.handAt.set(this.reach.direction).mul(9.5F * this.armStretch[arm]).add(this.reach.shoulder);
            }
         }

         if (this.touchDue) {
            this.touchDue = false;
            this.touched = true;
            this.inFist.snap(0.0F);
            this.carriedItem = Items.AIR;
            this.carriedStack = ItemStack.EMPTY;
            finish(this.work, fromBody(this.handAt, root, sin, cos));
         }

         if (this.work != null && this.touched && this.shotName.isEmpty() && this.waitingShot.isEmpty()) {
            this.work = null;
            if (this.works.isEmpty()) {
               this.afterWork = true;
               this.doneDue = true;
               this.stepBackDue = options.walk().stepBack() > 0.0F;
               this.restDue = options.walk().stays() && options.walk().rests() && options.walk().beside() != 0.0F;
               this.sinceDone = 0.0F;
            }
         }

         if (this.doneDue
            && this.work == null
            && this.works.isEmpty()
            && !this.stepBackDue
            && !this.restDue
            && this.roundT >= 1.0F
            && this.shotName.isEmpty()
            && this.waitingShot.isEmpty()) {
            this.doneDue = false;
            String done = BodyAnimator.choose(options.on().get("done"), this.lastDone, ThreadLocalRandom.current());
            if (!done.isEmpty() && options.gesture(done).filter(gesture -> !gesture.hold()).isPresent()) {
               this.lastDone = done;
               this.shotName = done;
               this.shotStart = this.clock;
               this.shotPace = 1.0F;
               this.doneShot = true;
            }
         }

         if (this.doneShot && this.shotName.isEmpty()) {
            this.doneShot = false;
         }

         if (this.read > 0.0F) {
            this.bookAt.set(this.palm[working]).add(-side(working) * 0.6F, 1.6F, 0.6F);
            Vector3f between = new Vector3f(this.palm[working]).add(this.palm[1 - working]).mul(0.5F).add(0.0F, 2.2F, 1.4F);
            this.bookAt.lerp(between, BodyMath.smoothstep(0.5F, 0.92F, this.read));
            this.bookSize = BodyMath.smoothstep(0.28F, 0.44F, this.read) * book.size();
            this.bookOpen = BodyMath.smoothstep(0.76F, 1.0F, this.read);
            this.bookTilt = Mth.lerp(BodyMath.smoothstep(0.34F, 0.9F, this.read), 15.0F, 56.0F);
         } else {
            this.bookSize = 0.0F;
         }

         this.look(dt, reaching, seen != null ? seen : target, root, sin, cos, options, breath);
      }
   }

   private BodyMath.Obstacle solids(Vec3 root, float sin, float cos) {
      if (this.clock - this.solidsAt > 0.5F) {
         this.solidsAt = this.clock;
         this.solids.clear();
         MutableBlockPos at = new MutableBlockPos();
         BlockPos pos = this.station.pos();

         for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
               for (int dz = -1; dz <= 1; dz++) {
                  at.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                  BlockState blockState = this.station.level().getBlockState(at);
                  if (!blockState.isAir()) {
                     for (AABB box : blockState.getCollisionShape(this.station.level(), at).toAabbs()) {
                        this.solids.add(box.move(at).inflate(0.087890625));
                     }
                  }
               }
            }
         }
      }

      return this.solids.isEmpty() ? null : (from, to) -> {
         double fromX = root.x + (from.x() * cos - from.z() * sin) * 0.05859375F;
         double fromY = root.y + from.y() * 0.05859375F;
         double fromZ = root.z + (from.x() * sin + from.z() * cos) * 0.05859375F;
         double toX = root.x + (to.x() * cos - to.z() * sin) * 0.05859375F;
         double toY = root.y + to.y() * 0.05859375F;
         double toZ = root.z + (to.x() * sin + to.z() * cos) * 0.05859375F;
         float inside = 0.0F;

         for (AABB boxx : this.solids) {
            inside += BodyMath.insideBox(fromX, fromY, fromZ, toX, toY, toZ, boxx.minX, boxx.minY, boxx.minZ, boxx.maxX, boxx.maxY, boxx.maxZ);
         }

         return inside / 0.05859375F;
      };
   }

   private void walk(float dt, boolean stay, Vec3 real, PlayerOptions options) {
      float way = this.spot == null ? 0.0F : (stay ? this.walkLength : Math.max(this.walkLength, (float)horizontal(this.spot.subtract(real))));
      float seconds = BodyMath.walkSeconds(way, options.walk().speed());
      float pace = stay ? 1.0F : (this.rise * this.weight > 0.75F ? 0.0F : -1.35F);
      float before = BodyMath.walkEase(this.walk);
      this.walkRate = this.walkRate + (pace / seconds - this.walkRate) * (1.0F - (float)Math.exp(-dt / 0.14F));
      this.walk = Clamp.clamp(this.walk + this.walkRate * dt, 0.0F, 1.0F);
      float eased = BodyMath.walkEase(this.walk);
      float travelled = Math.abs(eased - before) * way;
      this.swing += travelled * 4.0F;
      float speed = dt > 1.0E-5F ? travelled / dt : 0.0F;
      this.stride = this.stride + (Clamp.clamp(speed / 4.3F, 0.0F, 1.0F) - this.stride) * (1.0F - (float)Math.exp(-dt * 8.0F));
      this.offset = (this.spot == null ? Vec3.ZERO : this.along(real, eased)).add(this.carried.scale(1.0F - eased)).add(this.roundOffset.scale(eased));
      if (this.walk >= 1.0F) {
         this.carried = Vec3.ZERO;
      }

      this.walkedUp = 0.0F;
      if (this.stepGait != null) {
         this.stride = 0.0F;
         this.walkedUp = travelled;
         if (travelled > 1.0E-5F && this.roundT >= 1.0F) {
            this.roundHeading = this.walkRate >= 0.0F ? this.legYaw : this.legYaw + 180.0F;
         }
      }
   }

   private static boolean rounds(PlayerOptions options) {
      return options.walk().follow() || options.walk().round() > 0.0F;
   }

   public float fade() {
      return this.fade;
   }

   private static float angle(double x, double z) {
      return (float)Math.toDegrees(Math.atan2(z, x));
   }

   private void follow(float dt, boolean stay, PlayerOptions options) {
      PlayerWalk walkOptions = options.walk();
      this.roundTurn = 0.0F;
      this.roundMoved = 0.0F;
      this.standingUp = false;
      if (!stay) {
         this.sitting = false;
         this.gettingUp = false;
         this.seatDue = false;
      }

      if (rounds(options) && this.spot != null && this.station.scene() != null) {
         Vec3 centre = this.station.toWorldSteady(8.0F, 0.0F, 8.0F);
         double radius = Math.hypot(this.spot.x - centre.x, this.spot.z - centre.z);
         if (radius < 0.2) {
            this.roundOffset = Vec3.ZERO;
         } else {
            float base = angle(this.spot.x - centre.x, this.spot.z - centre.z);
            if (Float.isNaN(this.roundAt)) {
               this.roundAt = base;
               this.roundGoal = base;
               this.homeAngle = base;
               this.roundRadius = (float)radius;
               this.radiusFrom = this.roundRadius;
               this.radiusTo = this.roundRadius;
            }

            if (stay && this.walk >= 1.0F) {
               this.sinceWork = this.newWork ? 0.0F : Math.min(this.sinceWork + dt, 1000000.0F);
               this.sinceDone = Math.min(this.sinceDone + dt, 1000000.0F);
               if (this.sitting && !this.gettingUp && (this.newWork || this.work != null || !this.works.isEmpty())) {
                  this.gettingUp = true;
                  this.getUpStart = this.clock;
                  this.seatAtGetUp = this.seatAmount;
                  String up = walkOptions.sit().map(PlayerSit::getUp).orElse("");
                  PlayerGesture rising = up.isEmpty() ? null : options.gesture(up).filter(gesture -> !gesture.hold()).orElse(null);
                  this.getUpFor = rising == null ? 0.8F : rising.seconds();
                  if (rising != null) {
                     this.shotName = up;
                     this.shotStart = this.clock;
                     this.shotPace = 1.0F;
                  }
               }

               this.standingUp = this.gettingUp && this.clock - this.getUpStart < this.getUpFor;
               if (this.gettingUp && !this.standingUp) {
                  this.gettingUp = false;
                  this.sitting = false;
                  if (this.shotName.equals(walkOptions.sit().map(PlayerSit::getUp).orElse(""))) {
                     this.shotName = "";
                  }
               }

               Vec3 view = this.viewPoint();
               float viewAngle = angle(view.x - centre.x, view.z - centre.z);
               boolean stays = walkOptions.stays();
               boolean moving = walkOptions.follow() && this.newWork && (!stays || this.work != null) && !this.standingUp;
               if (this.player.isLocalPlayer() && walkOptions.beside() != 0.0F && !stays) {
                  float wanted = viewAngle + walkOptions.beside();
                  if (Math.abs(Mth.wrapDegrees(wanted - this.homeAngle)) > 40.0F) {
                     this.homeAngle = wanted;
                  }
               }

               float goal = this.roundGoal;
               double goalRadius = this.radiusTo;
               boolean rests = false;
               boolean strolls = false;
               int kind = 4;
               if (moving) {
                  kind = 0;
                  this.backing = false;
                  this.stepBackDue = false;
                  this.restDue = false;
                  this.seatDue = false;
                  Vec3 thing = this.station.toWorld(this.workTarget.x(), this.workTarget.y(), this.workTarget.z());
                  float workAngle = angle(thing.x - centre.x, thing.z - centre.z);
                  float from = Mth.wrapDegrees(this.roundAt - workAngle);
                  float side = from < 0.0F ? -1.0F : 1.0F;
                  goalRadius = this.work != null && this.work.distance() > 0.0F ? this.work.distance() / 16.0 : radius;
                  float past = walkOptions.aside();
                  if (walkOptions.away()) {
                     float fromView = Mth.wrapDegrees(workAngle - viewAngle);
                     if (Math.abs(fromView) > 6.0F) {
                        side = Math.signum(fromView);
                     }

                     double eye = Math.hypot(view.x - centre.x, view.z - centre.z);
                     float edge = eye > goalRadius ? (float)Math.toDegrees(Math.acos(goalRadius / eye)) : 90.0F;

                     while (past < 80.0F) {
                        if (!covers(view, thing, this.onRound(centre, workAngle + side * past, goalRadius), 0.42)) {
                           float next = workAngle + side * (past + 4.0F);
                           Vec3 there = this.onRound(centre, next, goalRadius);
                           if (Math.abs(Mth.wrapDegrees(next - viewAngle)) > edge || Math.hypot(there.x - thing.x, there.z - thing.z) > 0.8125) {
                              break;
                           }
                        }

                        past += 4.0F;
                     }
                  }

                  goal = this.clearOfOthers(workAngle + side * past);
               } else if (stays && this.stepBackDue) {
                  kind = 3;
                  this.stepBackDue = false;
                  this.backing = true;
                  goalRadius = Math.max(this.radiusTo, Math.min(radius, this.radiusTo + walkOptions.stepBack() / 16.0));
               } else if (stays && this.restDue && this.roundT >= 1.0F && this.sinceDone >= walkOptions.linger()) {
                  this.restDue = false;
                  this.backing = false;
                  rests = true;
                  kind = 1;
                  float besideRest = walkOptions.sit().map(PlayerSit::beside).filter(degrees -> degrees > 0.0F).orElse(walkOptions.beside());
                  float one = viewAngle + besideRest;
                  float other = viewAngle - besideRest;
                  goal = Math.abs(Mth.wrapDegrees(one - this.roundAt)) <= Math.abs(Mth.wrapDegrees(other - this.roundAt)) ? one : other;
                  goalRadius = radius + walkOptions.sit().map(PlayerSit::out).orElse(0.0F).floatValue() / 16.0;
                  this.seatDue = walkOptions.sit().isPresent();
               } else if (stays
                  && this.strollBeat >= 0
                  && this.roundT >= 1.0F
                  && this.work == null
                  && this.works.isEmpty()
                  && !this.restDue
                  && !this.stepBackDue) {
                  float stroll = this.shotName.isEmpty() ? 0.0F : options.gesture(this.shotName).map(PlayerGesture::stroll).orElse(0.0F);
                  if (stroll > 0.0F) {
                     long seed = this.player.getUUID().getLeastSignificantBits() * 31L + this.strollBeat;
                     seed = (seed ^ seed >>> 33) * -49064778989728563L;
                     seed = (seed ^ seed >>> 33) * -4265267296055464877L;
                     Random random = new Random(seed ^ seed >>> 33);
                     float side = Mth.wrapDegrees(this.roundAt - viewAngle) < 0.0F ? -1.0F : 1.0F;
                     if (random.nextFloat() < 0.25F) {
                        side = -side;
                     }

                     float near = Math.max(Math.abs(walkOptions.beside()), 50.0F);
                     float off = near + random.nextFloat() * stroll;
                     goal = viewAngle + side * Clamp.clamp(off, near, Math.max(near, 150.0F));
                     goalRadius = radius;
                     float wider = walkOptions.lively().map(PlayerLively::wander).orElse(0.0F);
                     goalRadius += (0.3F + 0.7F * random.nextFloat()) * wider / 16.0F;
                     strolls = true;
                     kind = 2;
                     this.avoidAngle = viewAngle;
                     this.waitingShot = this.shotName;
                     this.shotName = "";
                  }

                  this.strollBeat = -1;
               } else if (!stays && (!walkOptions.follow() || this.sinceWork > walkOptions.linger())) {
                  this.backing = false;
                  goal = this.homeAngle;
                  goalRadius = radius;
               }

               if (!stays || moving || rests || strolls) {
                  goal = this.clearOfOthers(goal);
               }

               boolean started = this.newWork && !this.standingUp;
               this.newWork = this.newWork && this.standingUp;
               boolean regoal = Math.abs(Mth.wrapDegrees(goal - this.roundGoal)) > 10.0F || Math.abs(goalRadius - this.radiusTo) > 0.06F;
               boolean moves = Math.abs(Mth.wrapDegrees(goal - this.roundAt)) > 10.0F || Math.abs(goalRadius - this.roundRadius) > 0.06F;
               if (regoal || started && moves && (!stays || moving)) {
                  this.setOff(goal, goalRadius, walkOptions, kind);
                  if (started && this.roundLength > 0.38397244F * radius && !this.shotName.isEmpty()) {
                     this.waitingShot = this.shotName;
                     this.shotName = "";
                  }
               }

               this.avoidAngle = Float.NaN;
               if (started) {
                  this.workHeld = true;
                  this.afterWork = this.work == null && this.works.isEmpty() && this.afterWork;
               }

               if (this.seatDue
                  && this.roundT >= 1.0F
                  && this.work == null
                  && this.works.isEmpty()
                  && this.shotName.isEmpty()
                  && this.waitingShot.isEmpty()
                  && !this.doneDue
                  && !this.restDue
                  && !this.stepBackDue) {
                  this.seatDue = false;
                  this.sitting = true;
                  this.sat++;
                  String pose = BodyAnimator.choose(walkOptions.sit().map(PlayerSit::poses).orElse(""), this.lastSit, this.seeded(this.sat));
                  this.sitPose = pose;
                  this.lastSit = pose;
               }
            } else {
               this.newWork = false;
            }

            float travelled = 0.0F;
            if (this.roundT < 1.0F) {
               double fromX = Mth.cos(this.roundAt * (float) (Math.PI / 180.0)) * this.roundRadius;
               double fromZ = Mth.sin(this.roundAt * (float) (Math.PI / 180.0)) * this.roundRadius;
               if (this.onWay) {
                  boolean wasPausing = this.way.pausing();
                  this.way.advance(dt);
                  this.roundT = this.way.done() ? 1.0F : Math.min(this.way.share(), 0.999F);
                  this.roundAt = this.way.angle();
                  this.roundRadius = this.way.radius();
                  if (this.way.pausing() && !wasPausing) {
                     this.glanceAt = this.topOfStation();
                     this.glanceLeft = 1.6F;
                  }
               } else {
                  this.roundT = Math.min(1.0F, this.roundT + dt / this.roundSeconds);
                  float eased = BodyMath.walkEase(this.roundT);
                  this.roundAt = this.roundFrom + this.roundSpan * eased;
                  this.roundRadius = Mth.lerp(eased, this.radiusFrom, this.radiusTo);
               }

               double toX = Mth.cos(this.roundAt * (float) (Math.PI / 180.0)) * this.roundRadius;
               double toZ = Mth.sin(this.roundAt * (float) (Math.PI / 180.0)) * this.roundRadius;
               travelled = (float)Math.hypot(toX - fromX, toZ - fromZ);
               if (travelled > 1.0E-4F) {
                  this.roundHeading = yawTo(new Vec3(fromX, 0.0, fromZ), new Vec3(toX, 0.0, toZ));
               }

               float turns = !this.backing && (!this.onWay || !this.way.gait().side()) ? BodyMath.smoothstep(0.3F, 0.6F, this.roundLength) : 0.0F;
               this.roundTurn = turns * BodyMath.smoothstep(0.0F, 0.12F, this.roundT) * (1.0F - BodyMath.smoothstep(0.82F, 1.0F, this.roundT));
               if (this.roundT >= 1.0F) {
                  this.settled = 0.0F;
                  if (this.onWay) {
                     this.headBobRate += 1.6F;
                  }
               }
            }

            this.roundMoved = travelled;
            if (!this.waitingShot.isEmpty() && (this.roundT >= 0.88F || !stay) && !this.standingUp) {
               this.shotName = stay ? this.waitingShot : "";
               this.shotStart = this.clock;
               this.shotPace = this.work != null ? this.workPace : 1.0F;
               this.waitingShot = "";
            }

            if (this.workHeld
               && this.waitingShot.isEmpty()
               && this.shotName.isEmpty()
               && this.roundT >= 1.0F
               && this.work == null
               && this.works.isEmpty()
               && !this.restDue
               && !this.stepBackDue
               && !this.doneDue
               && !this.doneShot) {
               this.workHeld = false;
               this.afterWork = false;
            }

            float rad = this.roundAt * (float) (Math.PI / 180.0);
            this.roundOffset = new Vec3(centre.x + Mth.cos(rad) * this.roundRadius - this.spot.x, 0.0, centre.z + Mth.sin(rad) * this.roundRadius - this.spot.z);
         }
      } else {
         this.roundOffset = Vec3.ZERO;
         this.workHeld = false;
      }
   }

   private void setOff(float goal, double goalRadius, PlayerWalk walkOptions, int kind) {
      this.roundGoal = goal;
      float span = this.way(goal);
      this.roundFrom = this.roundAt;
      this.roundSpan = span;
      this.radiusFrom = this.roundRadius;
      this.radiusTo = (float)goalRadius;
      float round = Math.abs(span) * (float) (Math.PI / 180.0) * (this.radiusFrom + this.radiusTo) * 0.5F;
      this.roundLength = (float)Math.hypot(round, this.radiusTo - this.radiusFrom);
      this.roundT = this.roundLength < 0.02F ? 1.0F : 0.0F;
      this.roundSeconds = BodyMath.walkSeconds(this.roundLength, walkOptions.speed()) / (this.work != null ? this.workPace : 1.0F);
      this.onWay = false;
      if (walkOptions.lively().isPresent() && this.roundT < 1.0F) {
         this.planWay(walkOptions, walkOptions.lively().get(), span, kind);
      }
   }

   private void planWay(PlayerWalk walkOptions, PlayerLively lively, float span, int kind) {
      long seed = this.player.getUUID().getLeastSignificantBits() * 31L + Float.floatToIntBits(this.roundGoal) * 17L + Float.floatToIntBits(this.radiusTo);
      seed = (seed ^ seed >>> 33) * -49064778989728563L;
      seed = (seed ^ seed >>> 33) * -4265267296055464877L;
      Random random = new Random(seed ^ seed >>> 33);
      boolean near = this.roundLength < 0.45F;

      String list = switch (kind) {
         case 1 -> near ? lively.near() : lively.done();
         case 2 -> lively.stroll();
         case 3 -> lively.back();
         default -> near ? lively.near() : lively.work();
      };
      PlayerGait gait = lively.gait(BodyAnimator.choose(list, "", random)).orElse(PlayerGait.WALK);
      float most = lively.wander() / 16.0F * Clamp.clamp(this.roundLength / 1.2F, 0.0F, 1.0F);
      float bend = (random.nextFloat() * 2.0F - 1.0F) * most;
      if (kind == 2) {
         bend = Math.abs(bend) * 0.7F + most * 0.3F;
      } else if (bend < 0.0F) {
         bend *= 0.35F;
      }

      if (kind == 3 || near) {
         bend = 0.0F;
      }

      float top = gait.speed() * 1.6F * walkOptions.speed() / PlayerWalk.DEFAULT.speed() * (this.work != null ? this.workPace : 1.0F);
      float wait = kind == 0 && this.way.speed() < 0.05F ? lively.notice() : 0.0F;
      this.way.plan(this.roundAt, span, this.radiusFrom, this.radiusTo, bend, gait, Math.max(top, 0.1F), wait);
      if (kind == 2 && this.way.length() > 0.8F && random.nextFloat() < lively.pause()) {
         this.way.pauseHalfWay(0.9F + random.nextFloat() * 0.7F);
      }

      this.roundLength = this.way.length();
      this.onWay = true;
   }

   private Vec3 topOfStation() {
      Vector3fc looked = (Vector3fc)(this.station.scene() == null ? new Vector3f(8.0F, 8.0F, 8.0F) : this.station.scene().definition().camera().target());
      return this.station.toWorldSteady(looked.x(), looked.y() + 16.0F, looked.z());
   }

   private float way(float goal) {
      float span = Mth.wrapDegrees(goal - this.roundAt);
      float other = span - (span < 0.0F ? -360.0F : 360.0F);
      boolean before = !Float.isNaN(this.avoidAngle) && passes(this.roundAt, span, this.avoidAngle);
      this.avoidAngle = Float.NaN;
      return (this.blocked(this.roundAt, span) || before) && !this.blocked(this.roundAt, other) ? other : span;
   }

   private static boolean passes(float from, float span, float at) {
      float into = Mth.wrapDegrees(at - from) * Math.signum(span);
      if (into < 0.0F) {
         into += 360.0F;
      }

      return into > 0.0F && into < Math.abs(span);
   }

   private void step(float dt, float travelled) {
      float speed = dt > 1.0E-5F ? travelled / dt : 0.0F;
      float wanted = travelled > 0.0F ? Clamp.clamp(0.2F + 0.16F * speed, 0.2F, 0.5F) : 0.0F;
      if (this.stepGait != null && travelled > 0.0F) {
         float top = this.onWay ? this.way.top() : 1.6F;
         wanted = this.stepGait.swing() * (float) (Math.PI / 180.0) * this.stepVary * (0.35F + 0.65F * Clamp.clamp(speed / top, 0.0F, 1.0F));
      }

      this.stepSwing = this.stepSwing + (wanted - this.stepSwing) * (1.0F - (float)Math.exp(-dt * (wanted > this.stepSwing ? 10.0F : 4.0F)));
      if (travelled > 0.0F) {
         float length = 1.40625F * Mth.sin(Math.max(this.stepSwing, 0.16F));
         float before = this.stepPhase;
         this.stepPhase += travelled * (float) Math.PI / length;
         if (Mth.floor(before / Math.PI) != Mth.floor(this.stepPhase / Math.PI)) {
            this.nextStep();
         }
      } else if (this.stepSwing > 0.01F) {
         float half = (float) Math.PI;
         float next = (float)Math.ceil(this.stepPhase / half) * half;
         this.stepPhase = Math.min(next, this.stepPhase + dt * half / 0.22F);
      } else {
         this.stepSwing = 0.0F;
      }

      this.stepPhase %= (float) (Math.PI * 4);
      float legs = this.legSwing();
      this.stepDip = 7.2000003F * (1.0F - Mth.cos(legs));
      if (this.stepGait != null) {
         float walking = this.walking();
         float into = this.stepPhase % (float) Math.PI / (float) Math.PI;
         float passing = Mth.cos(this.stepPhase);
         this.stepDip = this.stepGait.dip() * 12.0F * (1.0F - Mth.cos(legs))
            - this.stepGait.bounce() * walking * passing * passing
            - (this.hopStep ? 1.4F * Mth.sin((float) Math.PI * into) * walking : 0.0F)
            - this.stepGait.toes() * walking;
      }

      this.settled = Math.min(this.settled + dt, 1000000.0F);
      if (this.settled < 0.45F) {
         this.stepDip = this.stepDip + 0.9F * Mth.sin((float) Math.PI * this.settled / 0.45F);
      }
   }

   private void stance(float dt, boolean stay, PlayerLively lively, PlayerOptions options, boolean mirror) {
      boolean free = stay && this.work == null && this.works.isEmpty() && this.shotName.isEmpty() && this.roundT >= 1.0F;
      if (free) {
         this.stanceIn -= dt;
      }

      if (this.stanceIn <= 0.0F) {
         Random random = ThreadLocalRandom.current();
         this.stanceIn = 7.0F + random.nextFloat() * 7.0F;
         String next = BodyAnimator.choose(lively.stances(), "", random);
         if (!next.isEmpty() && !next.equals(this.stanceNow)) {
            this.stanceBefore = this.stanceNow;
            this.stanceNow = next;
            this.stanceShare.snap(0.0F);
         }
      }

      if (!this.stanceNow.isEmpty()) {
         float share = Clamp.clamp(this.stanceShare.update(1.0F, dt, 0.55F), 0.0F, 1.0F);
         if (!this.stanceBefore.isEmpty()) {
            options.pose(this.stanceBefore).ifPresent(before -> this.asked.set(before, mirror));
         }

         options.pose(this.stanceNow).ifPresent(now -> this.asked.lerp(this.blend.set(now, mirror), share));
      }
   }

   private void nextStep() {
      this.stepCount++;
      Random random = ThreadLocalRandom.current();
      this.stepVary = 0.88F + random.nextFloat() * 0.24F;
      this.hopStep = this.stepGait != null && this.stepGait.hops() > 0.0F && this.stepCount > 1 && random.nextFloat() < this.stepGait.hops();
   }

   private float walking() {
      return this.stepGait == null ? 0.0F : Clamp.clamp(this.stepSwing / Math.max(this.stepGait.swing() * (float) (Math.PI / 180.0), 0.01F), 0.0F, 1.0F);
   }

   private void followThrough(float dt) {
      float h = Math.min(dt, 0.05F);
      float across = Mth.wrapDegrees(this.roundHeading - this.yaw) * (float) (Math.PI / 180.0);
      float armGoal = this.legSwing() * Mth.cos(across) * this.stepGait.arms();
      float headGoal = this.stepGait.head() * (float) (Math.PI / 180.0) * this.walking() * Mth.sin(2.0F * this.stepPhase);
      float arm = 14.451326F;
      this.armSwayRate = this.armSwayRate + (-arm * arm * (this.armSway - armGoal) - 0.64F * arm * this.armSwayRate) * h;
      this.armSway = this.armSway + this.armSwayRate * h;
      float head = 17.592918F;
      this.headBobRate = this.headBobRate + (-head * head * (this.headBob - headGoal) - 0.76F * head * this.headBobRate) * h;
      this.headBob = this.headBob + this.headBobRate * h;
   }

   private void livelyStance(float dt, boolean stay, PlayerLively lively, PlayerOptions options, boolean mirror) {
      float walking = this.walking();
      float share = Clamp.clamp(this.gaitShare.update(walking > 0.15F ? 1.0F : 0.0F, dt, 0.9F), 0.0F, 1.0F);
      if (this.stepGait != null && share > 0.001F) {
         this.stepGait.pose().flatMap(options::pose).ifPresent(gaitPose -> this.asked.lerp(this.blend.set(gaitPose, mirror), share));
         this.asked.body.x = this.asked.body.x + this.stepGait.lean() * share * (this.backing ? -0.4F : 1.0F);
      }

      this.glanceLeft = Math.max(0.0F, this.glanceLeft - dt);
      boolean standing = stay
         && this.walk >= 1.0F
         && this.roundT >= 1.0F
         && walking < 0.05F
         && this.work == null
         && this.works.isEmpty()
         && this.shotName.isEmpty()
         && this.waitingShot.isEmpty()
         && this.heldName.isEmpty();
      if (!(lively.shift() <= 0.0F)) {
         if (standing) {
            this.shiftIn -= dt;
            if (this.shiftIn <= 0.0F) {
               Random random = ThreadLocalRandom.current();
               this.shiftGoal = this.shiftGoal > 0.0F ? -1.0F : 1.0F;
               this.shiftIn = lively.shift() * (0.7F + 0.6F * random.nextFloat());
               if (random.nextFloat() < lively.glance() && this.station.scene() != null) {
                  float what = random.nextFloat();
                  if (what < 0.4F) {
                     this.glanceAt = this.topOfStation();
                  } else if (what < 0.7F) {
                     this.glanceAt = this.viewPoint();
                  } else {
                     this.glanceAt = this.station
                        .toWorldSteady(
                           8.0F + (random.nextFloat() - 0.5F) * 24.0F, 10.0F + random.nextFloat() * 14.0F, 8.0F + (random.nextFloat() - 0.5F) * 24.0F
                        );
                  }

                  this.glanceLeft = 1.3F + random.nextFloat() * 0.9F;
               }
            }
         }

         float weightOn = this.shifting.update(standing ? this.shiftGoal : 0.0F, dt, 0.8F);
         this.asked.body.z += 2.5F * weightOn;
         this.asked.head.z -= 2.0F * weightOn;
         float onFeet = 1.0F - this.seatAmount;
         if (weightOn > 0.0F) {
            this.asked.leftLeg.x += 6.0F * weightOn * onFeet;
         } else {
            this.asked.rightLeg.x -= 6.0F * weightOn * onFeet;
         }

         this.asked.offset.y = this.asked.offset.y - 0.25F * Math.abs(weightOn) * onFeet;
      }
   }

   private float legSwing() {
      return this.stepSwing * Mth.sin(this.stepPhase);
   }

   private float hopCurve(PlayerOptions options) {
      PlayerGesture shot = this.shotName.isEmpty() ? null : options.gesture(this.shotName).orElse(null);
      if (shot != null && !shot.hold() && !shot.pocket()) {
         float seconds = shot.seconds() / this.shotPace;
         float u = (this.clock - this.shotStart - shot.touch() * seconds) / 0.42F + 0.5F;
         return !(u <= 0.0F) && !(u >= 1.0F) ? Mth.sin((float) Math.PI * u) : 0.0F;
      } else {
         return 0.0F;
      }
   }

   private float sinceTouch(PlayerOptions options) {
      if (this.work != null && !this.shotName.isEmpty() && (this.strained || this.shotName.equals(this.work.gesture()))) {
         PlayerGesture shot = options.gesture(this.shotName).orElse(null);
         if (shot != null && !shot.hold() && !shot.pocket()) {
            float seconds = shot.seconds() / this.shotPace;
            return this.clock - this.shotStart - shot.touch() * seconds;
         } else {
            return Float.NaN;
         }
      } else {
         return Float.NaN;
      }
   }

   private static float strainHop(PlayerStrain strain, float t) {
      float lift = strain.lift();
      float first = strain.first() * BodyMath.smoothstep(-0.95F * lift, -0.6F * lift, t) * (1.0F - BodyMath.smoothstep(-0.5F * lift, -0.25F * lift, t));
      float second = BodyMath.smoothstep(-0.28F, -0.02F, t) * (1.0F - BodyMath.smoothstep(0.14F, 0.46F, t));
      return Math.max(first, second);
   }

   private Random seeded(long beat) {
      long seed = this.player.getUUID().getLeastSignificantBits() * 31L + beat;
      seed = (seed ^ seed >>> 33) * -49064778989728563L;
      seed = (seed ^ seed >>> 33) * -4265267296055464877L;
      return new Random(seed ^ seed >>> 33);
   }

   private float clearOfOthers(float goal) {
      List<BodyAnimation> others = BodyAnimator.get().at(this.station);

      for (int pass = 0; pass < 3; pass++) {
         boolean moved = false;

         for (BodyAnimation other : others) {
            if (other != this && !Float.isNaN(other.roundAt)) {
               for (float at : new float[]{other.roundAt, other.roundGoal}) {
                  float d = Mth.wrapDegrees(goal - at);
                  if (!Float.isNaN(at) && Math.abs(d) < 40.0F) {
                     float sign = d != 0.0F ? Math.signum(d) : (this.player.getUUID().compareTo(other.player.getUUID()) < 0 ? -1.0F : 1.0F);
                     goal = at + sign * 40.0F;
                     moved = true;
                  }
               }
            }
         }

         if (!moved) {
            break;
         }
      }

      return goal;
   }

   private boolean blocked(float from, float span) {
      for (BodyAnimation other : BodyAnimator.get().at(this.station)) {
         if (other != this && !Float.isNaN(other.roundAt)) {
            float into = Mth.wrapDegrees(other.roundAt - from) * Math.signum(span);
            if (into < 0.0F) {
               into += 360.0F;
            }

            if (into > 20.0F && into < Math.abs(span) - 10.0F) {
               return true;
            }
         }
      }

      return false;
   }

   private Vec3 viewPoint() {
      if (this.player.isLocalPlayer()) {
         Vec3 eye = BodyAnimator.get().localEye(this.station);
         if (eye != null) {
            return eye;
         }
      }

      Vector3fc camera = this.station.scene().definition().camera().position();
      return this.station.toWorldSteady(camera.x(), camera.y(), camera.z());
   }

   private void fade(float dt, boolean stay, PlayerOptions options) {
      float wanted = 1.0F;
      if (options.fade() < 1.0F && stay && this.weight > 0.3F) {
         Vec3 eye = BodyAnimator.get().localEye(this.station);
         Vec3 at = eye == null ? null : BodyAnimator.get().localLooked(this.station);
         Vec3 feet = this.player.position().add(this.offset);
         Vector3fc middle = this.station.scene().definition().camera().target();
         if (eye != null
            && at != null
            && (
               covers(eye, at, feet, 0.42)
                  || this.work == null && this.works.isEmpty() && covers(eye, this.station.toWorldSteady(middle.x(), middle.y(), middle.z()), feet, 0.24)
            )) {
            wanted = options.fade();
         }
      }

      this.fade = this.fade + (wanted - this.fade) * (1.0F - (float)Math.exp(-dt * 7.0F));
   }

   private Vec3 onRound(Vec3 centre, float degrees, double radius) {
      float rad = degrees * (float) (Math.PI / 180.0);
      return new Vec3(centre.x + Mth.cos(rad) * radius, this.spot.y, centre.z + Mth.sin(rad) * radius);
   }

   private static boolean covers(Vec3 eye, Vec3 at, Vec3 feet, double girth) {
      for (int i = 1; i < 20; i++) {
         Vec3 p = eye.lerp(at, i / 20.0);
         if (p.distanceToSqr(at) < 0.0625) {
            break;
         }

         double dx = p.x - feet.x;
         double dz = p.z - feet.z;
         if (dx * dx + dz * dz < girth * girth && p.y > feet.y - 0.1 && p.y < feet.y + 2.0) {
            return true;
         }
      }

      return false;
   }

   private Vec3 along(Vec3 real, float share) {
      if (this.corners.isEmpty()) {
         this.legYaw = yawTo(this.start, this.spot);
         return this.spot.subtract(real).scale(share);
      }

      double total = 0.0;
      Vec3 from = real;

      for (int i = 0; i <= this.corners.size(); i++) {
         Vec3 to = i < this.corners.size() ? this.corners.get(i) : this.spot;
         total += horizontal(to.subtract(from));
         from = to;
      }

      double left = total * share;
      from = real;

      for (int i = 0; i <= this.corners.size(); i++) {
         Vec3 to = i < this.corners.size() ? this.corners.get(i) : this.spot;
         double leg = horizontal(to.subtract(from));
         if (left <= leg || i == this.corners.size()) {
            if (leg > 0.001) {
               this.legYaw = yawTo(from, to);
            }

            return from.add(to.subtract(from).scale(leg < 1.0E-6 ? 1.0 : Math.min(1.0, left / leg))).subtract(real);
         }

         left -= leg;
         from = to;
      }

      return this.spot.subtract(real);
   }

   private void makeRoom(float dt, boolean stay) {
      float wanted = stay && this.spot != null && this.station.type().seats().isEmpty() && !rounds(this.options()) ? BodyAnimator.get().aside(this) : 0.0F;
      if (wanted != this.asideAsked) {
         this.asideAsked = wanted;
         float yawRad = this.faceYaw * (float) (Math.PI / 180.0);
         this.asideGoal = wanted != 0.0F
               && (
                  this.spot == null
                     || !StandSpot.hasRoom(
                        this.station.level(), this.player, this.spot.x + Mth.cos(yawRad) * wanted, this.spot.y, this.spot.z + Mth.sin(yawRad) * wanted
                     )
               )
            ? 0.0F
            : wanted;
      }

      float stepped = this.aside.update(this.asideGoal, dt, 0.9F);
      if (Math.abs(stepped) > 0.001F) {
         float yawRad = this.faceYaw * (float) (Math.PI / 180.0);
         float share = BodyMath.walkEase(this.walk);
         this.offset = this.offset.add(Mth.cos(yawRad) * stepped * share, 0.0, Mth.sin(yawRad) * stepped * share);
      }
   }

   private void face(float dt, float partialTick, boolean stay, Vec3 real) {
      float realYaw = Mth.rotLerp(partialTick, this.player.yBodyRotO, this.player.yBodyRot);
      boolean away = this.walk > 0.0F || this.weight > 0.001F;
      if (this.turnsToStation && (away || this.engaged)) {
         Vector3fc looked = (Vector3fc)(this.station.scene() == null ? new Vector3f(8.0F, 8.0F, 8.0F) : this.station.scene().definition().camera().target());
         Vec3 focus = this.station.toWorldSteady(looked.x(), looked.y(), looked.z());
         if (this.workHeld && rounds(this.options())) {
            focus = this.station.toWorldSteady(this.workTarget.x(), this.workTarget.y(), this.workTarget.z());
         }

         Vec3 standing = this.spot != null ? this.spot.add(this.roundOffset) : real;
         this.faceYaw = horizontal(focus.subtract(standing)) < 0.15 ? realYaw : yawTo(standing, focus);
         if (this.workHeld && rounds(this.options()) && this.options().walk().lively().isPresent()) {
            double far = horizontal(focus.subtract(standing)) * 16.0;
            if (far > 1.0) {
               float turn = (float)Math.toDegrees(Math.asin(Math.min(1.0, 6.0 / far))) * 0.6F;
               this.faceYaw = this.faceYaw + (this.workingArm(this.options()) == 0 ? -turn : turn);
            }
         }

         PlayerSit sit = this.seatAmount > 0.001F ? this.options().walk().sit().orElse(null) : null;
         if (sit != null && sit.face() > 0.0F) {
            float toView = Mth.wrapDegrees(yawTo(standing, this.viewPoint()) - this.faceYaw);
            this.faceYaw = this.faceYaw + Clamp.clamp(toView, -sit.face(), sit.face()) * this.seatAmount;
         }

         float goal = Mth.rotLerp(BodyMath.smoothstep(0.0F, 1.0F, this.walk), realYaw, this.faceYaw);
         if (this.roundTurn > 0.0F) {
            goal = Mth.rotLerp(this.roundTurn, goal, this.roundHeading);
         }

         float along = this.spot != null && stay ? BodyMath.smoothstep(0.7F, 1.8F, this.walkLength) : 0.0F;
         if (along > 0.0F) {
            float heading = this.legYaw;
            float setOff = Mth.rotLerp(BodyMath.smoothstep(0.0F, 0.3F, this.walk), realYaw, heading);
            float turning = Mth.rotLerp(BodyMath.smoothstep(0.6F, 1.0F, this.walk), setOff, this.faceYaw);
            goal = Mth.rotLerp(along, goal, turning);
         }

         if (!this.engaged) {
            this.engaged = true;
            this.facing.snap(realYaw);
         }

         this.yaw = this.facing.updateDegrees(goal, dt, 1.25F);
         this.turnedBackFor = away ? 0.0F : this.turnedBackFor + dt;
         if (!away && (Math.abs(Mth.wrapDegrees(this.yaw - realYaw)) < 1.5F || this.turnedBackFor > 1.2F)) {
            this.engaged = false;
         }
      } else {
         this.yaw = realYaw;
         this.facing.snap(realYaw);
         this.engaged = this.turnsToStation ? false : away;
         this.turnedBackFor = 0.0F;
      }
   }

   private Vector3f gestures(float dt, boolean stay, PlayerOptions options, boolean mirror) {
      Vector3f moved = new Vector3f();
      if (this.seatAmount > 0.001F && !this.sitPose.isEmpty()) {
         options.pose(this.sitPose).ifPresent(sitting -> this.asked.lerp(this.blend.set(sitting, mirror), this.seatAmount));
      }

      PlayerGesture shot = this.shotName.isEmpty() ? null : options.gesture(this.shotName).orElse(null);
      float shotWeight = 0.0F;
      this.pocket = 0.0F;
      boolean ofWork = this.work != null && !this.shotName.isEmpty() && (this.shotName.equals(this.work.gesture()) || this.strained);
      if (ofWork && shot == null && !this.touched) {
         this.touchDue = true;
         this.shotName = "";
      }

      if (shot != null) {
         float t = (this.clock - this.shotStart) / (shot.seconds() / this.shotPace);
         if (ofWork && !this.touched && t >= shot.touch()) {
            this.touchDue = true;
         }

         if (t >= 1.0F) {
            String next = shot.then().filter(name -> !ofWork && options.gesture(name).filter(g -> !g.hold()).isPresent()).orElse("");
            if (this.flow > 0.0F && !next.isEmpty() && shot.keys().isEmpty() && shot.pose().isPresent()) {
               this.leavingName = shot.pose().get();
               this.leavingStart = this.clock;
               this.leavingFor = this.easeSeconds(options.gesture(next).get(), 1.0F);
            }

            this.shotName = next;
            this.shotStart = this.clock;
            this.shotPace = 1.0F;
            shot = next.isEmpty() ? null : options.gesture(next).orElse(null);
            t = 0.0F;
         }

         if (shot == null) {
            shotWeight = 0.0F;
         } else if (shot.pocket()) {
            this.pocket = stay ? BodyMath.strokeEnvelope(t) : 0.0F;
            this.pocketTime = t;
         } else if (!shot.keys().isEmpty()) {
            shotWeight = 0.0F;
            this.keyed(shot.keys(), t, moved, options, mirror);
         } else {
            float ease = shot.ease() > 0.0F ? Math.min(0.5F, shot.ease() * this.shotPace / shot.seconds()) : 0.0F;
            boolean passes = false;
            if (this.flow > 0.0F) {
               ease = this.easeSeconds(shot, this.shotPace) * this.shotPace / shot.seconds();
               passes = !ofWork && shot.then().flatMap(options::gesture).filter(g -> !g.hold()).isPresent();
            }

            shotWeight = ease > 0.0F
               ? BodyMath.smoothstep(0.0F, ease, t) * (passes ? 1.0F : 1.0F - BodyMath.smoothstep(1.0F - ease, 1.0F, t))
               : BodyMath.strokeEnvelope(t);
            float swell = Mth.sin((float) Math.PI * t);
            float phase = (this.clock - this.shotStart) / shot.period() * (float) (Math.PI * 2);
            moved.add(shot.move().x() * shotWeight, shot.move().y() * shotWeight, shot.move().z() * shotWeight);
            moved.add(Mth.cos(phase) * shot.circle() * swell, Mth.sin(phase) * shot.bob() * swell, Mth.sin(phase) * shot.circle() * swell);
         }
      }

      PlayerGesture lasting = this.heldName.isEmpty() ? null : options.gesture(this.heldName).orElse(null);
      boolean on = stay && lasting != null && this.state.held().equals(this.heldName);
      this.heldWeight = Clamp.clamp(this.heldEase.update(on ? 1.0F : 0.0F, dt, 1.2F), 0.0F, 1.0F);
      if (lasting == null || !on && this.heldWeight < 0.01F) {
         this.heldWeight = 0.0F;
         this.heldEase.snap(0.0F);
         if (!on) {
            this.heldName = "";
         }
      } else {
         float phase = this.clock / lasting.period() * (float) (Math.PI * 2);
         moved.add(lasting.move().x() * this.heldWeight, lasting.move().y() * this.heldWeight, lasting.move().z() * this.heldWeight);
         moved.add(
            Mth.cos(phase) * lasting.circle() * this.heldWeight,
            Mth.sin(phase) * lasting.bob() * this.heldWeight,
            Mth.sin(phase) * lasting.circle() * this.heldWeight
         );
      }

      if (!this.leavingName.isEmpty()) {
         float left = 1.0F - BodyMath.smoothstep(0.0F, Math.max(this.leavingFor, 0.01F), this.clock - this.leavingStart);
         if (!(left <= 0.0F) && !(this.flow <= 0.0F)) {
            options.pose(this.leavingName).ifPresent(leaving -> this.asked.lerp(this.blend.set(leaving, mirror), left));
         } else {
            this.leavingName = "";
         }
      }

      PlayerGesture posing = lasting != null && this.heldWeight > 0.0F && lasting.pose().isPresent() ? lasting : shot;
      if (posing != null && posing.pose().isPresent()) {
         float amount = posing == lasting ? this.heldWeight : Clamp.clamp(shotWeight, 0.0F, 1.0F);
         options.pose(posing.pose().get()).ifPresent(gesturePose -> this.asked.lerp(this.blend.set(gesturePose, mirror), amount));
      }

      if (shot != null && shotWeight > 0.0F && shot.beats() > 0 && shot.beatPose().isPresent()) {
         float t = (this.clock - this.shotStart) / (shot.seconds() / this.shotPace);
         float beat = Clamp.clamp(shotWeight, 0.0F, 1.0F) * (0.5F - 0.5F * Mth.cos(t * shot.beats() * (float) (Math.PI * 2)));
         if (this.flow > 0.0F) {
            this.beatName = shot.beatPose().get();
            this.beatAmount = beat;
         } else {
            options.pose(shot.beatPose().get()).ifPresent(beatPose -> this.asked.lerp(this.blend.set(beatPose, mirror), beat));
         }
      }

      return moved;
   }

   private float easeSeconds(PlayerGesture gesture, float pace) {
      float seconds = gesture.seconds() / pace;
      return Math.min(seconds * 0.5F, Math.max(gesture.ease() / pace, this.flow * 1.2F));
   }

   private void keyed(List<PlayerKey> keys, float t, Vector3f moved, PlayerOptions options, boolean mirror) {
      PlayerKey before = null;
      PlayerKey after = null;

      for (PlayerKey key : keys) {
         if (!(key.at() <= t)) {
            after = key;
            break;
         }

         before = key;
      }

      float from = before == null ? 0.0F : before.at();
      float to = after == null ? 1.0F : after.at();
      float share = to - from <= 1.0E-5F ? 1.0F : (t - from) / (to - from);
      float eased = after == null ? BodyMath.smoothstep(0.0F, 1.0F, share) : after.eased(share);
      Vector3fc fromMove = before == null ? ZERO : before.move();
      Vector3fc toMove = after == null ? ZERO : after.move();
      moved.add(Mth.lerp(eased, fromMove.x(), toMove.x()), Mth.lerp(eased, fromMove.y(), toMove.y()), Mth.lerp(eased, fromMove.z(), toMove.z()));
      this.keyPose(before, options, mirror, this.keyFrom);
      this.keyPose(after, options, mirror, this.keyTo);
      this.keyFrom.lerp(this.keyTo, eased);
      this.asked.copy(this.keyFrom);
   }

   private void keyPose(PlayerKey key, PlayerOptions options, boolean mirror, BodyAnimation.Values dest) {
      Optional<PlayerPose> keyed = key == null ? Optional.empty() : key.pose().flatMap(options::pose);
      if (keyed.isPresent()) {
         dest.set(keyed.get(), mirror);
      } else {
         dest.copy(this.asked);
      }
   }

   private Vector3f heldMove(PlayerOptions options) {
      PlayerGesture lasting = this.heldName.isEmpty() ? null : options.gesture(this.heldName).orElse(null);
      return lasting == null ? new Vector3f() : new Vector3f(lasting.move()).mul(this.heldWeight);
   }

   private boolean bothHands(PlayerOptions options) {
      PlayerGesture lasting = this.heldName.isEmpty() ? null : options.gesture(this.heldName).orElse(null);
      if (lasting != null && lasting.bothHands() && this.heldWeight > 0.05F) {
         return true;
      }

      PlayerGesture shot = this.shotName.isEmpty() ? null : options.gesture(this.shotName).orElse(null);
      return shot != null && shot.bothHands();
   }

   private void restPoint(int arm, float baseLean, float baseTwist, float baseTilt, Vector3f dest) {
      int side = side(arm);
      Vector3f direction = new Vector3f(0.0F, -1.0F, 0.0F);
      float holds = arm == 0 ? this.pose.rightHeld : this.pose.leftHeld;
      if (holds > 0.001F) {
         Vector3f model = BodyMath.poseArm(arm == 0 ? this.pose.rightArm : this.pose.leftArm, side, new Vector3f());
         direction.lerp(BodyMath.armDirection(model.x, model.y, model.z, new Vector3f()), holds).normalize();
      }

      BodyMath.shoulder(BodyMath.torso(baseLean, baseTwist, baseTilt, this.torso), this.hip, side, dest).add(direction.mul(9.5F));
   }

   private void look(float dt, boolean reaching, Vector3f target, Vec3 root, float sin, float cos, PlayerOptions options, float breath) {
      Vector3f eyes = new Vector3f(this.neck).add(0.0F, 4.0F, 0.0F);
      Vector3f at = new Vector3f();
      float intoBook = BodyMath.smoothstep(0.5F, 1.0F, this.read);
      if (intoBook > 0.0F) {
         at.set(this.bookAt);
      } else {
         Vector3fc looked = (Vector3fc)(this.station.scene() == null ? new Vector3f(8.0F, 8.0F, 8.0F) : this.station.scene().definition().camera().target());
         toBody(this.station.toWorld(looked.x(), looked.y(), looked.z()), root, sin, cos, at);
         if (reaching) {
            Vector3f off = new Vector3f(target).sub(at);
            float far = off.length();
            at.add(far > 9.0F ? off.mul(9.0F / far) : off);
         }
      }

      boolean glancing = !reaching && intoBook <= 0.0F && this.glanceLeft > 0.0F;
      if (glancing) {
         toBody(this.glanceAt, root, sin, cos, at);
      }

      this.look.update(at, dt, 1.9F, 1.0F);
      float[] angles = BodyMath.lookAt(eyes, this.look.value(), MAX_HEAD_YAW, Mth.lerp(intoBook, MAX_HEAD_PITCH, MAX_READ_PITCH));
      float interest = this.intent.update(!reaching && !(intoBook > 0.0F) ? (glancing ? 0.9F : 0.45F) : 1.0F, dt, 1.3F);
      angles[0] *= interest;
      angles[1] *= interest;
      float drift = 0.02617994F * breath;
      this.headYaw = angles[0] + (Mth.sin(this.clock * 0.53F) + Mth.sin(this.clock * 0.31F + 1.3F)) * 0.5F * drift;
      this.headPitch = angles[1] + Mth.sin(this.clock * 0.41F + 0.7F) * 0.6F * drift;
      this.lookWeight = options.look();
   }

   private Vec3 onNode(NodeInstance node, Vector3fc point) {
      Vector3f scene = node.toScene(point.x(), point.y(), point.z());
      return this.station.toWorld(scene.x, scene.y, scene.z);
   }

   private static float ease(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static double horizontal(Vec3 vector) {
      return Math.sqrt(vector.x * vector.x + vector.z * vector.z);
   }

   private static float yawTo(Vec3 from, Vec3 to) {
      return (float)Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
   }

   private static Vec3 fromBody(Vector3fc body, Vec3 root, float sin, float cos) {
      double x = body.x() * 0.05859375F;
      double z = body.z() * 0.05859375F;
      return new Vec3(root.x + x * cos - z * sin, root.y + body.y() * 0.05859375F, root.z + x * sin + z * cos);
   }

   private static Vector3f toBody(Vec3 world, Vec3 root, float sin, float cos, Vector3f dest) {
      double dx = world.x - root.x;
      double dy = world.y - root.y;
      double dz = world.z - root.z;
      return dest.set((float)(dx * cos + dz * sin) / 0.05859375F, (float)dy / 0.05859375F, (float)(-dx * sin + dz * cos) / 0.05859375F);
   }

   public void apply(HumanoidModel<?> model) {
      float a = this.weight;
      if (this.stride > 0.01F) {
         float step = Mth.cos(this.swing * 0.6662F) * 1.4F * this.stride;
         model.rightLeg.xRot += step;
         model.leftLeg.xRot -= step;
         model.rightArm.xRot -= step * 0.5F * (1.0F - a);
         model.leftArm.xRot += step * 0.5F * (1.0F - a);
      }

      boolean lively = this.stepGait != null;
      if (lively && this.stepSwing > 0.001F) {
         this.livelyLegs(model);
      }

      if (a <= 0.001F) {
         if (lively) {
            this.livelyArms(model, 0.0F);
         }
      } else {
         leg(model.rightLeg, this.pose.rightLeg, -1, a);
         leg(model.leftLeg, this.pose.leftLeg, 1, a);
         if (this.stride > 0.01F) {
            float step = Mth.cos(this.swing * 0.6662F) * 1.4F * this.stride * a;
            model.rightLeg.xRot += step;
            model.leftLeg.xRot -= step;
         }

         float legs = this.stepSwing > 0.001F && !lively ? this.legSwing() * a : 0.0F;
         float across = Mth.wrapDegrees(this.roundHeading - this.yaw) * (float) (Math.PI / 180.0);
         float ahead = Mth.cos(across);
         if (legs != 0.0F) {
            model.rightLeg.xRot += legs * ahead;
            model.leftLeg.xRot -= legs * ahead;
            float spread = Math.abs(legs * Mth.sin(across)) * 0.55F;
            model.rightLeg.zRot += spread;
            model.leftLeg.zRot -= spread;
         }

         model.rightLeg.y = model.rightLeg.y - this.rise * a;
         model.leftLeg.y = model.leftLeg.y - this.rise * a;
         if (this.seatAmount > 0.001F || this.gettingUp) {
            float hips = 12.0F + (this.pose.offset.y + this.rise) * a;
            footOnGround(model.rightLeg, hips);
            footOnGround(model.leftLeg, hips);
         }

         if (this.onBothToes > 0.001F && this.reachOptions().strain().isPresent()) {
            model.rightLeg.xRot = model.rightLeg.xRot + 0.1F * this.onBothToes * a;
            model.leftLeg.xRot = model.leftLeg.xRot + 0.1F * this.onBothToes * a;
         }

         if (this.settling > 0.001F) {
            model.rightLeg.zRot = model.rightLeg.zRot + 0.08F * this.settling * a;
            model.leftLeg.zRot = model.leftLeg.zRot - 0.08F * this.settling * a;
         }

         if (this.tiptoe > 0.001F) {
            float wobble = Mth.sin(this.clock * 5.3F) * 0.07F;
            ModelPart up = this.tiptoeArm == 0 ? model.leftLeg : model.rightLeg;
            up.xRot = up.xRot + (0.95F + wobble) * this.tiptoe * a;
            up.zRot = up.zRot + (this.tiptoeArm == 0 ? -0.12F : 0.12F) * this.tiptoe * a;
         }

         if (this.hipsBack > 0.01F) {
            float tilt = (float)Math.asin(Math.min(this.hipsBack / 12.0F, 1.0F));
            model.rightLeg.z = model.rightLeg.z + this.hipsBack;
            model.leftLeg.z = model.leftLeg.z + this.hipsBack;
            model.rightLeg.xRot -= tilt;
            model.leftLeg.xRot -= tilt;
         }

         Vector3f at = BodyMath.toModel(this.neck, new Vector3f());
         place(model.body, at, a);
         model.body.xRot = Mth.lerp(a, model.body.xRot, this.lean);
         model.body.yRot = Mth.lerp(a, model.body.yRot, this.twist);
         model.body.zRot = Mth.lerp(a, model.body.zRot, -this.tilt);
         place(model.head, at, a);
         float looks = a * this.lookWeight;
         model.head.yRot = Mth.lerp(looks, model.head.yRot, this.headYaw) + this.pose.head.y * (float) (Math.PI / 180.0) * a;
         model.head.xRot = Mth.lerp(looks, model.head.xRot, this.headPitch) + this.pose.head.x * (float) (Math.PI / 180.0) * a;
         model.head.zRot = Mth.lerp(a, model.head.zRot, -this.pose.head.z * (float) (Math.PI / 180.0));
         this.arm(model.rightArm, 0, a);
         this.arm(model.leftArm, 1, a);
         if (this.tiptoe > 0.001F) {
            int other = 1 - this.tiptoeArm;
            ModelPart free = other == 0 ? model.rightArm : model.leftArm;
            float out = (0.9F + Mth.sin(this.clock * 4.1F) * 0.07F) * this.tiptoe * a * (1.0F - this.armWeight[other]);
            free.zRot += other == 0 ? out : -out;
         }

         if (legs != 0.0F) {
            model.rightArm.xRot = model.rightArm.xRot - legs * ahead * 0.6F * (1.0F - this.armWeight[0]);
            model.leftArm.xRot = model.leftArm.xRot + legs * ahead * 0.6F * (1.0F - this.armWeight[1]);
         }

         if (lively) {
            this.livelyArms(model, a);
         }

         this.keepArmsClear(model);
      }
   }

   private void keepArmsClear(HumanoidModel<?> model) {
      Quaternionf torso = BodyMath.modelRotation(model.body.xRot, model.body.yRot, model.body.zRot, new Quaternionf());
      Quaternionf head = BodyMath.modelRotation(model.head.xRot, model.head.yRot, model.head.zRot, new Quaternionf());
      Vector3f torsoAt = new Vector3f(model.body.x, model.body.y, model.body.z);
      Vector3f headAt = new Vector3f(model.head.x, model.head.y, model.head.z);
      float since = Float.isNaN(this.clearedAt) ? Float.POSITIVE_INFINITY : this.clock - this.clearedAt;
      this.clearedAt = this.clock;
      float follow = since <= 0.0F ? 0.0F : 1.0F - (float)Math.exp(-since * 22.0F);
      this.clearArm(model.rightArm, 0, torso, torsoAt, head, headAt, follow);
      this.clearArm(model.leftArm, 1, torso, torsoAt, head, headAt, follow);
   }

   private void clearArm(ModelPart part, int arm, Quaternionf torso, Vector3f torsoAt, Quaternionf head, Vector3f headAt, float follow) {
      Quaternionf posed = BodyMath.modelRotation(part.xRot, part.yRot, part.zRot, new Quaternionf());
      Quaternionf turn = new Quaternionf(posed);
      Quaternionf wanted = new Quaternionf();
      if (BodyMath.clearArm(turn, new Vector3f(part.x, part.y, part.z), side(arm), 9.5F * part.yScale, torso, torsoAt, head, headAt)) {
         turn.mul(new Quaternionf(posed).conjugate(), wanted);
      }

      if (follow > 0.0F) {
         this.clearing[arm].slerp(wanted, follow).normalize();
      }

      if (!(Math.abs(this.clearing[arm].w) > 0.99999F)) {
         turn.set(this.clearing[arm]).mul(posed);
         Vector3f angles = BodyMath.modelAngles(turn, new Vector3f());
         part.xRot = angles.x;
         part.yRot = angles.y;
         part.zRot = angles.z;
         this.applied[arm].set(turn);
      }
   }

   private void livelyLegs(HumanoidModel<?> model) {
      float legs = this.legSwing();
      float across = Mth.wrapDegrees(this.roundHeading - this.yaw) * (float) (Math.PI / 180.0);
      float ahead = Mth.cos(across);
      model.rightLeg.xRot += legs * ahead;
      model.leftLeg.xRot -= legs * ahead;
      float spread = Math.abs(legs * Mth.sin(across)) * 0.55F;
      model.rightLeg.zRot += spread;
      model.leftLeg.zRot -= spread;
   }

   private void livelyArms(HumanoidModel<?> model, float a) {
      model.rightArm.xRot = model.rightArm.xRot - this.armSway * (1.0F - this.armWeight[0] * a);
      model.leftArm.xRot = model.leftArm.xRot + this.armSway * (1.0F - this.armWeight[1] * a);
      model.head.xRot = model.head.xRot + this.headBob;
   }

   public void applyArms(HumanoidModel<?> model) {
      this.arm(model.rightArm, 0, 1.0F);
      this.arm(model.leftArm, 1, 1.0F);
   }

   private void arm(ModelPart part, int arm, float a) {
      place(part, BodyMath.toModel(this.armJoint[arm], new Vector3f()), a);
      Quaternionf turn = BodyMath.modelRotation(part.xRot, part.yRot, part.zRot, new Quaternionf());
      float holds = arm == 0 ? this.pose.rightHeld : this.pose.leftHeld;
      if (holds > 0.001F) {
         Vector3f angles = BodyMath.poseArm(arm == 0 ? this.pose.rightArm : this.pose.leftArm, side(arm), new Vector3f());
         turn.slerp(BodyMath.modelRotation(angles.x, angles.y, angles.z, new Quaternionf()), a * holds);
      }

      turn.slerp(this.armTurn[arm], this.armWeight[arm] * a);
      this.applied[arm].set(turn);
      Vector3f angles = BodyMath.modelAngles(turn, new Vector3f());
      part.xRot = angles.x;
      part.yRot = angles.y;
      part.zRot = angles.z;
      part.yScale = Mth.lerp(a, 1.0F, this.armStretch[arm]);
   }

   private static void footOnGround(ModelPart leg, float hips) {
      float forward = -leg.xRot;
      if (!(forward < 0.0F) && !(lowest(forward) <= hips)) {
         float low = Math.max(forward, 0.166F);
         float high = (float) (Math.PI / 2);
         if (lowest(high) > hips) {
            leg.xRot = -high;
         } else {
            for (int i = 0; i < 12; i++) {
               float mid = (low + high) * 0.5F;
               if (lowest(mid) > hips) {
                  low = mid;
               } else {
                  high = mid;
               }
            }

            leg.xRot = -high;
         }
      }
   }

   private static float lowest(float forward) {
      return 12.0F * Mth.cos(forward) + 2.0F * Mth.sin(forward);
   }

   private static void leg(ModelPart part, Vector3f degrees, int side, float a) {
      part.xRot = part.xRot - degrees.x * (float) (Math.PI / 180.0) * a;
      part.zRot = part.zRot - side * degrees.y * (float) (Math.PI / 180.0) * a;
      part.yRot = part.yRot - side * degrees.z * (float) (Math.PI / 180.0) * a;
   }

   private static void place(ModelPart part, Vector3f at, float a) {
      part.x = Mth.lerp(a, part.x, at.x);
      part.y = Mth.lerp(a, part.y, at.y);
      part.z = Mth.lerp(a, part.z, at.z);
   }

   private static final class Values {
      final Vector3f head = new Vector3f();
      final Vector3f body = new Vector3f();
      final Vector3f rightArm = new Vector3f();
      final Vector3f leftArm = new Vector3f();
      float rightHeld;
      float leftHeld;
      final Vector3f rightLeg = new Vector3f();
      final Vector3f leftLeg = new Vector3f();
      final Vector3f offset = new Vector3f();

      BodyAnimation.Values set(PlayerPose from, boolean mirror) {
         this.head.set(from.head());
         this.body.set(from.body());
         this.offset.set(from.offset());
         Optional<Vector3fc> right = mirror ? from.leftArm() : from.rightArm();
         Optional<Vector3fc> left = mirror ? from.rightArm() : from.leftArm();
         this.rightHeld = right.isPresent() ? 1.0F : 0.0F;
         this.leftHeld = left.isPresent() ? 1.0F : 0.0F;
         this.rightArm.set(right.orElse(BodyAnimation.ZERO));
         this.leftArm.set(left.orElse(BodyAnimation.ZERO));
         this.rightLeg.set(mirror ? from.leftLeg() : from.rightLeg());
         this.leftLeg.set(mirror ? from.rightLeg() : from.leftLeg());
         if (mirror) {
            this.head.mul(1.0F, -1.0F, -1.0F);
            this.body.mul(1.0F, -1.0F, -1.0F);
            this.offset.mul(-1.0F, 1.0F, 1.0F);
         }

         return this;
      }

      void copy(BodyAnimation.Values from) {
         this.head.set(from.head);
         this.body.set(from.body);
         this.offset.set(from.offset);
         this.rightArm.set(from.rightArm);
         this.leftArm.set(from.leftArm);
         this.rightHeld = from.rightHeld;
         this.leftHeld = from.leftHeld;
         this.rightLeg.set(from.rightLeg);
         this.leftLeg.set(from.leftLeg);
      }

      void lerp(BodyAnimation.Values other, float amount) {
         this.head.lerp(other.head, amount);
         this.body.lerp(other.body, amount);
         this.offset.lerp(other.offset, amount);
         this.rightLeg.lerp(other.rightLeg, amount);
         this.leftLeg.lerp(other.leftLeg, amount);
         this.rightHeld = lerpArm(this.rightArm, this.rightHeld, other.rightArm, other.rightHeld, amount);
         this.leftHeld = lerpArm(this.leftArm, this.leftHeld, other.leftArm, other.leftHeld, amount);
      }

      private static float lerpArm(Vector3f arm, float held, Vector3f other, float otherHeld, float amount) {
         if (otherHeld <= 0.0F) {
            return held;
         } else if (held <= 0.0F) {
            arm.set(other);
            return otherHeld * amount;
         } else {
            arm.lerp(other, amount);
            return Mth.lerp(amount, held, otherHeld);
         }
      }

      void zero() {
         this.head.zero();
         this.body.zero();
         this.offset.zero();
         this.rightArm.zero();
         this.leftArm.zero();
         this.rightHeld = 0.0F;
         this.leftHeld = 0.0F;
         this.rightLeg.zero();
         this.leftLeg.zero();
      }

      void flow(BodyAnimation.Values goal, BodyAnimation.Values rate, float dt, float omega) {
         float decay = (float)Math.exp(-omega * dt);
         spring(this.head, rate.head, goal.head, dt, omega, decay);
         spring(this.body, rate.body, goal.body, dt, omega, decay);
         spring(this.offset, rate.offset, goal.offset, dt, omega, decay);
         spring(this.rightLeg, rate.rightLeg, goal.rightLeg, dt, omega, decay);
         spring(this.leftLeg, rate.leftLeg, goal.leftLeg, dt, omega, decay);
         this.rightHeld = flowArm(this.rightArm, this.rightHeld, rate, true, goal.rightArm, goal.rightHeld, dt, omega, decay);
         this.leftHeld = flowArm(this.leftArm, this.leftHeld, rate, false, goal.leftArm, goal.leftHeld, dt, omega, decay);
      }

      private static float flowArm(
         Vector3f arm, float held, BodyAnimation.Values rate, boolean right, Vector3f goal, float goalHeld, float dt, float omega, float decay
      ) {
         Vector3f armRate = right ? rate.rightArm : rate.leftArm;
         if (goalHeld > 0.0F) {
            if (held <= 0.001F) {
               arm.set(goal);
               armRate.zero();
            } else {
               spring(arm, armRate, goal, dt, omega, decay);
            }
         }

         float from = held - goalHeld;
         float speed = right ? rate.rightHeld : rate.leftHeld;
         float drift = (speed + omega * from) * dt;
         speed = (speed - omega * drift) * decay;
         if (right) {
            rate.rightHeld = speed;
         } else {
            rate.leftHeld = speed;
         }

         return Clamp.clamp(goalHeld + (from + drift) * decay, 0.0F, 1.0F);
      }

      private static void spring(Vector3f value, Vector3f speed, Vector3fc goal, float dt, float omega, float decay) {
         float fromX = value.x - goal.x();
         float fromY = value.y - goal.y();
         float fromZ = value.z - goal.z();
         float driftX = (speed.x + omega * fromX) * dt;
         float driftY = (speed.y + omega * fromY) * dt;
         float driftZ = (speed.z + omega * fromZ) * dt;
         value.set(goal.x() + (fromX + driftX) * decay, goal.y() + (fromY + driftY) * decay, goal.z() + (fromZ + driftZ) * decay);
         speed.set((speed.x - omega * driftX) * decay, (speed.y - omega * driftY) * decay, (speed.z - omega * driftZ) * decay);
      }

      void follow(BodyAnimation.Values goal, float share) {
         this.head.lerp(goal.head, share);
         this.body.lerp(goal.body, share);
         this.offset.lerp(goal.offset, share);
         this.rightLeg.lerp(goal.rightLeg, share);
         this.leftLeg.lerp(goal.leftLeg, share);
         this.rightHeld = followArm(this.rightArm, this.rightHeld, goal.rightArm, goal.rightHeld, share);
         this.leftHeld = followArm(this.leftArm, this.leftHeld, goal.leftArm, goal.leftHeld, share);
      }

      private static float followArm(Vector3f arm, float held, Vector3f goal, float goalHeld, float share) {
         if (goalHeld > 0.0F) {
            if (held <= 0.001F) {
               arm.set(goal);
            } else {
               arm.lerp(goal, share);
            }
         }

         return Mth.lerp(share, held, goalHeld);
      }
   }
}
