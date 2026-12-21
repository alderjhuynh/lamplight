package com.aura.lamplight.ambrosia.stations.impl.client;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.StationsParticles;
import com.aura.lamplight.ambrosia.stations.api.client.EffectHandler;
import com.aura.lamplight.ambrosia.stations.api.client.HandFeel;
import com.aura.lamplight.ambrosia.stations.api.client.MenuAccess;
import com.aura.lamplight.ambrosia.stations.api.client.MenuRefusal;
import com.aura.lamplight.ambrosia.stations.api.client.NodeView;
import com.aura.lamplight.ambrosia.stations.api.client.ParticleStyle;
import com.aura.lamplight.ambrosia.stations.api.client.ScreenOverlay;
import com.aura.lamplight.ambrosia.stations.api.client.StationBehavior;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.stations.api.client.TrackedHand;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.EmitterDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.SceneDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.TankBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.stations.api.scene.entity.EntityGesture;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectStep;
import com.aura.lamplight.ambrosia.stations.api.scene.fx.Reaction;
import com.aura.lamplight.ambrosia.stations.api.state.HeldStations;
import com.aura.lamplight.ambrosia.stations.api.state.StationHost;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.api.state.TankSpec;
import com.aura.lamplight.ambrosia.stations.api.station.Authority;
import com.aura.lamplight.ambrosia.stations.api.station.StationContext;
import com.aura.lamplight.ambrosia.stations.api.station.StationLogic;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.Clamp;
import com.aura.lamplight.ambrosia.stations.impl.EntityFrame;
import com.aura.lamplight.ambrosia.stations.impl.HeldFrame;
import com.aura.lamplight.ambrosia.stations.impl.HeldSlotStorage;
import com.aura.lamplight.ambrosia.stations.impl.Listeners;
import com.aura.lamplight.ambrosia.stations.impl.SubLevels;
import com.aura.lamplight.ambrosia.stations.impl.action.ActionHandler;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.body.BodyAnimator;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityCues;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityPoses;
import com.aura.lamplight.ambrosia.stations.impl.client.entity.EntityUse;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusInput;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusScreen;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.UiSounds;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.EffectPlayer;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.FxLibrary;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.PourStreams;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.Reactions;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.SceneParticles;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.StationLoop;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandProps;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.Hands;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandsSession;
import com.aura.lamplight.ambrosia.stations.impl.client.menu.MenuSession;
import com.aura.lamplight.ambrosia.stations.impl.client.render.BufferSubmits;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SceneDraw;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.SceneLibrary;
import com.aura.lamplight.ambrosia.stations.impl.network.Packets;
import com.aura.lamplight.ambrosia.stations.impl.network.Presence;
import com.aura.lamplight.ambrosia.stations.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.lwjgl.glfw.GLFW;

public final class ClientStation implements StationView, StationContext {
   private final StationType type;
   private final ClientLevel level;
   private final BlockPos pos;
   private Direction facing;
   private float turn;
   private float lift;
   private final StationState state;
   private final Vector3f cameraMove = new Vector3f();
   private float cameraMirror = Float.NaN;
   private final boolean hostState;
   private final StationLogic logic;
   private final StationLogic idleLogic;
   private StationBehavior behavior;
   private SceneInstance scene;
   private Boolean drawsHeld;
   private Reactions reactions = Reactions.NONE;
   private final Map<UUID, ClientStation.RemoteHolding> remote = new HashMap<>();
   private final SceneParticles particles = new SceneParticles();
   private final PourStreams pourStreams = new PourStreams();
   private final Map<String, StationLoop> loops = new HashMap<>();
   private static final Set<Identifier> WARNED_PARTICLES = ConcurrentHashMap.newKeySet();
   private static final float LONGEST_FRAME = 0.1F;
   private final Matrix4f toWorldMatrix = new Matrix4f();
   private float age;
   private float unseen;
   private boolean focused;
   private boolean openedByUse;
   private Predicate<ItemStack> inventoryFilter;
   private boolean carriedHidden;
   private boolean inSession;
   private String seat;
   private Component caption;
   private long captionStart;
   private long captionEnd;
   private HeldFrame held;
   private EntityFrame entityFrame;
   private final Matrix4f steadyMatrix = new Matrix4f();
   private static final float HELD_RISE = 0.45F;
   private static final double HAND_FOV = 70.0;
   private static final float HAND_ASIDE = 0.56F;
   private static final float HAND_DOWN = -0.52F;
   private static final float HAND_AHEAD = -0.72F;
   private float stepLeft = (float)Math.random() * 0.05F;
   private static final float REST_STEP = 0.5F;
   private boolean resting;
   private float restKept = (float)Math.random() * 0.5F;

   ClientStation(StationType type, ClientLevel level, BlockPos pos, Direction facing) {
      this(type, level, pos, facing, null, null);
   }

   ClientStation(StationType type, ClientLevel level, BlockPos pos, HeldFrame frame) {
      this(type, level, pos, frame.facing(), frame, null);
   }

   ClientStation(StationType type, ClientLevel level, BlockPos pos, EntityFrame frame) {
      this(type, level, pos, frame.facing(), null, frame);
   }

   private ClientStation(StationType type, ClientLevel level, BlockPos pos, Direction facing, HeldFrame frame, EntityFrame entityFrame) {
      this.type = type;
      this.level = level;
      this.pos = pos.immutable();
      this.facing = facing;
      this.held = frame;
      this.entityFrame = entityFrame;
      if (frame != null) {
         this.turn = frame.turn();
      }

      if (entityFrame != null) {
         this.turn = entityFrame.turn();
      }

      StationState shared = null;
      if (entityFrame != null && level.getEntity(entityFrame.entity()) instanceof StationHost host && host.stationState().schema() == type.schema()) {
         shared = host.stationState();
      } else if (frame == null && entityFrame == null && level.getBlockEntity(pos) instanceof StationHost host && host.stationState().schema() == type.schema()
         )
       {
         shared = host.stationState();
      }

      this.hostState = shared != null;
      this.state = shared != null ? shared : new StationState(type.schema());
      if (frame != null) {
         HeldStations.load(this.heldStack(), this.state, level.registryAccess());
         HeldSlotStorage.bind(type, this.state, this::heldStack);
      }

      this.logic = type.authority() == Authority.CLIENT ? Listeners.wrap(type.id(), type.logic().create(this)) : StationLogic.NONE;
      this.idleLogic = type.authority() == Authority.SERVER && type.idleLogic() ? this.startIdleLogic() : StationLogic.NONE;
      this.rebuildScene();
      this.behavior = this.createBehavior();
      this.sceneReady();
   }

   private StationLogic startIdleLogic() {
      try {
         StationLogic idle = this.type.logic().create(this);
         idle.tick(this);
         this.state.pollStorages();
         return idle;
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Idle logic of station {} at {} failed to start", new Object[]{this.type.id(), this.pos, e});
         return StationLogic.NONE;
      }
   }

   private StationBehavior createBehavior() {
      StationBehavior own = ClientRegistry.behavior(this.type.id()).map(this::safeCreate).orElse(null);
      List<StationBehavior.Factory> extraFactories = ClientRegistry.extraBehaviors(this.type.id());
      if (extraFactories.isEmpty()) {
         return own != null ? own : new StationBehavior() {};
      }

      List<StationBehavior> all = new ArrayList<>();
      if (own != null) {
         all.add(own);
      }

      for (StationBehavior.Factory factory : extraFactories) {
         all.add(this.safeCreate(factory));
      }

      return new BehaviorChain(this.type.id(), all.toArray(new StationBehavior[0]));
   }

   private StationBehavior safeCreate(StationBehavior.Factory factory) {
      try {
         return factory.create(this);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Behaviour of station {} failed to start", this.type.id(), e);
         return new StationBehavior() {};
      }
   }

   private void sceneReady() {
      if (this.scene != null && this.behavior != null) {
         this.fire(() -> this.behavior.onSceneReady(this));
      }
   }

   void rebuildScene() {
      SceneDefinition definition = SceneLibrary.INSTANCE.scene(this.type.scene());
      if (definition != null) {
         if (this.held != null) {
            definition = definition.withCamera(definition.camera().forHeld());
         }

         this.scene = new SceneInstance(this, definition);
         this.drawsHeld = null;
         this.reactions = Reactions.of(definition);
         this.scene.update(this.state, 0.0F);
         this.sceneReady();
      } else {
         if (this.scene != null || this.age == 0.0F) {
            StationsMod.LOGGER
               .warn(
                  "Station {} has no scene {} (assets/{}/stations/scenes/{}.json)",
                  new Object[]{this.type.id(), this.type.scene(), this.type.scene().getNamespace(), this.type.scene().getPath()}
               );
         }

         this.scene = null;
         this.reactions = Reactions.NONE;
      }
   }

   @Override
   public StationType type() {
      return this.type;
   }

   @Override
   public Level level() {
      return this.level;
   }

   @Override
   public BlockPos pos() {
      return this.pos;
   }

   @Override
   public BlockState blockState() {
      return this.level.getBlockState(this.pos);
   }

   @Override
   public Direction facing() {
      return this.facing;
   }

   void setFacing(Direction value) {
      if (this.held == null && this.entityFrame == null && value != this.facing) {
         this.facing = value;
         this.turn = 0.0F;
      }
   }

   @Override
   public float turn() {
      return this.turn;
   }

   void setTurn(float degrees) {
      this.turn = Math.max(-45.0F, Math.min(45.0F, degrees));
   }

   static float yaw(Direction facing) {
      return switch (facing) {
         case EAST -> 90.0F;
         case SOUTH -> 180.0F;
         case WEST -> 270.0F;
         default -> 0.0F;
      };
   }

   @Override
   public StationState state() {
      return this.state;
   }

   public boolean isHeld() {
      return this.held != null;
   }

   public HeldFrame heldFrame() {
      return this.held;
   }

   void setHeldFrame(HeldFrame frame) {
      if (this.held != null && frame != null) {
         this.held = frame;
         this.facing = frame.facing();
         this.turn = frame.turn();
      }
   }

   public boolean isEntity() {
      return this.entityFrame != null;
   }

   public EntityFrame entityFrame() {
      return this.entityFrame;
   }

   private EntityFrame shownFrame() {
      if (!this.type.followsEntity()) {
         return this.entityFrame;
      }

      Entity entity = this.level.getEntity(this.entityFrame.entity());
      return entity == null
         ? this.entityFrame
         : this.entityFrame
            .following(entity, this.pos, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), !this.type.holdsEntityStill());
   }

   void setEntityFrame(EntityFrame frame) {
      if (this.entityFrame != null && frame != null) {
         this.entityFrame = frame;
         this.facing = frame.facing();
         this.turn = frame.turn();
      }
   }

   @Override
   public Optional<Entity> entity() {
      return this.entityFrame == null ? Optional.empty() : Optional.ofNullable(this.level.getEntity(this.entityFrame.entity()));
   }

   public InteractionHand handInScene(Entity entity) {
      if (this.held != null && this.scene != null && entity.getId() == this.held.holder()) {
         if (this.drawsHeld == null) {
            boolean[] found = new boolean[1];
            this.scene.definition().forEachNode(node -> found[0] |= node.visual().filter(Visual::held).isPresent());
            this.drawsHeld = found[0];
         }

         return this.drawsHeld ? this.held.hand() : null;
      } else {
         return null;
      }
   }

   @Override
   public Optional<InteractionHand> heldHand() {
      return this.held == null ? Optional.empty() : Optional.of(this.held.hand());
   }

   @Override
   public ItemStack heldStack() {
      if (this.held == null) {
         return ItemStack.EMPTY;
      } else {
         return this.level.getEntity(this.held.holder()) instanceof Player holder ? holder.getItemInHand(this.held.hand()) : ItemStack.EMPTY;
      }
   }

   public int lockedSlot() {
      Player player = Minecraft.getInstance().player;
      return this.held != null && player != null && player.getId() == this.held.holder() ? HeldFrame.inventorySlot(player, this.held.hand()) : -1;
   }

   @Override
   public Collection<? extends Player> users() {
      Player player = Minecraft.getInstance().player;
      return this.focused && player != null ? List.of(player) : List.of();
   }

   @Override
   public boolean isFocused() {
      return this.focused;
   }

   @Override
   public boolean isInUse() {
      return this.isInSession();
   }

   @Override
   public boolean isBlockHidden() {
      if (!this.type.hidesBlock() || this.held != null || this.entityFrame != null) {
         return false;
      }

      if (HiddenBlocks.isStoodIn(this.pos)) {
         return true;
      }

      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         for (BlockPos other : this.type.hiddenBlocks(level, this.pos)) {
            if (HiddenBlocks.isStoodIn(other)) {
               return true;
            }
         }
      }

      return false;
   }

   @Override
   public float age() {
      return this.age;
   }

   @Override
   public Optional<String> seat() {
      return Optional.ofNullable(this.seat);
   }

   @Override
   public Optional<String> seatOf(Player player) {
      return player == Minecraft.getInstance().player ? this.seat() : Optional.empty();
   }

   public void setSeat(String value) {
      this.seat = value != null && !value.isEmpty() ? value : null;
   }

   @Override
   public void showCaption(Component text, float seconds) {
      long now = Util.getMillis();
      if (text == null || !text.equals(this.caption)) {
         this.captionStart = now;
      }

      this.caption = text;
      this.captionEnd = seconds > 0.0F ? now + (long)(seconds * 1000.0F) : Long.MAX_VALUE;
   }

   public Component caption() {
      return this.caption != null && Util.getMillis() < this.captionEnd ? this.caption : null;
   }

   public float captionAlpha() {
      long now = Util.getMillis();
      float in = (float)(now - this.captionStart) / 200.0F;
      float out = this.captionEnd == Long.MAX_VALUE ? 1.0F : (float)(this.captionEnd - now) / 300.0F;
      return Clamp.clamp(Math.min(in, out), 0.0F, 1.0F);
   }

   @Override
   public Optional<NodeView> node(String id) {
      return this.scene == null ? Optional.empty() : Optional.ofNullable(this.scene.node(id));
   }

   @Override
   public Vec3 toWorld(float x, float y, float z) {
      return SubLevels.toWorld(this.level, this.pos, this.toLevel(x, y, z), true);
   }

   public Vec3 toLevel(float x, float y, float z) {
      Vector3f point = this.stationToWorld(this.toWorldMatrix).transformPosition(new Vector3f(x, y, z));
      return new Vec3((double)this.pos.getX() + point.x, (double)this.pos.getY() + point.y, (double)this.pos.getZ() + point.z);
   }

   public Matrix4d blockToWorld(Matrix4d dest) {
      return SubLevels.blockToWorld(this.level, this.pos, true, dest);
   }

   public Vec3 center() {
      return SubLevels.center(this.level, this.pos, true);
   }

   public Vec3 toWorldSteady(float x, float y, float z) {
      if (this.held == null) {
         return this.toWorld(x, y, z);
      }

      Vector3f point = this.held.stationToKey(this.steadyMatrix).transformPosition(new Vector3f(x, y, z));
      return new Vec3(this.pos.getX() + point.x, this.pos.getY() + point.y, this.pos.getZ() + point.z);
   }

   private float heldRise() {
      FocusController focus = FocusController.get();
      if (focus.station() != this) {
         return 0.0F;
      }

      float left = 1.0F - focus.arrival();
      return left <= 0.0F ? 0.0F : 0.45F * left * left;
   }

   private boolean fromHand(Matrix4f dest) {
      FocusController focus = FocusController.get();
      FocusController.HandHome home = focus.heldHome(this);
      if (home == null) {
         return false;
      } else {
         float left = 1.0F - focus.arrival();
         if (left <= 0.0F) {
            return true;
         } else {
            Matrix4f flight = this.handFlight(home, dest);
            if (flight == null) {
               float rise = this.heldRise();
               dest.translateLocal(0.0F, -rise, 0.0F);
               return true;
            } else {
               Vector3fc target = focus.rig().target();
               Vector3f middle = dest.transformPosition(new Vector3f(target.x(), target.y(), target.z()));
               Vector3f moved = flight.transformPosition(new Vector3f(middle));
               Matrix3f linear = flight.get3x3(new Matrix3f());
               Quaternionf turn = linear.getNormalizedRotation(new Quaternionf());
               Vector3f size = linear.getScale(new Vector3f());
               Matrix3f fitted = new Matrix3f().rotation(turn).scale(size);
               Matrix3f rest = fitted.invert(new Matrix3f()).mul(linear);
               Matrix3f eased = new Matrix3f()
                  .rotation(new Quaternionf().slerp(turn, left))
                  .scale(1.0F + (size.x - 1.0F) * left, 1.0F + (size.y - 1.0F) * left, 1.0F + (size.z - 1.0F) * left)
                  .mul(new Matrix3f().lerp(rest, left));
               dest.translateLocal(-middle.x, -middle.y, -middle.z)
                  .mulLocal(new Matrix4f().set(eased))
                  .translateLocal(middle.x + (moved.x - middle.x) * left, middle.y + (moved.y - middle.y) * left, middle.z + (moved.z - middle.z) * left);
               return true;
            }
         }
      }
   }

   private Matrix4f handFlight(FocusController.HandHome home, Matrix4f rest) {
      ItemStack stack = this.heldStack();
      if (this.scene != null && !stack.isEmpty()) {
         NodeInstance node = null;

         for (NodeInstance candidate : this.scene.nodes()) {
            if (candidate.definition().visual().map(Visual::held).orElse(false)) {
               node = candidate;
               break;
            }
         }

         if (node == null) {
            return null;
         } else {
            Visual visual = node.definition().visual().get();
            Minecraft minecraft = Minecraft.getInstance();
            Matrix4f shown = this.itemPose(stack, visual.itemDisplay(), minecraft);
            Matrix4f held = this.itemPose(
               stack, home.right() ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, minecraft
            );
            if (shown != null && held != null) {
               Vector3fc anchor = visual.anchor();
               Matrix4f atRest = new Matrix4f(rest)
                  .mul(node.matrix())
                  .translate(8.0F - anchor.x(), 8.0F - anchor.y(), 8.0F - anchor.z())
                  .scale(16.0F)
                  .mul(shown);
               float widen = (float)(Math.tan(Math.toRadians(home.fov()) / 2.0) / Math.tan(Math.toRadians(70.0) / 2.0));
               Matrix4f inHand = new Matrix4f()
                  .translation((float)(home.eye().x - this.pos.getX()), (float)(home.eye().y - this.pos.getY()), (float)(home.eye().z - this.pos.getZ()))
                  .rotateY((float)Math.toRadians(-(home.yaw() + 180.0F)))
                  .rotateX((float)Math.toRadians(-home.pitch()))
                  .scale(widen, widen, 1.0F)
                  .translate(home.right() ? 0.56F : -0.56F, -0.52F, -0.72F)
                  .mul(held);
               return inHand.mul(atRest.invert());
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   private Matrix4f itemPose(ItemStack stack, ItemDisplayContext context, Minecraft minecraft) {
      Matrix4f[] first = new Matrix4f[1];
      BufferSubmits.itemPoses(SceneDraw.itemState(stack, context, this.level, 0), pose -> {
         if (first[0] == null) {
            first[0] = new Matrix4f(pose);
         }
      });
      return first[0];
   }

   @Override
   public void sendAction(String action, CompoundTag data) {
      if (this.focused) {
         this.perform(new StationAction.Custom(action, data.copy()));
      }
   }

   @Override
   public void spawnParticles(Identifier particle, String node, int count, int color) {
      ParticleStyle style = style(particle);
      if (style != null) {
         Vector3f at = new Vector3f(8.0F, this.scene == null ? 16.0F : this.scene.definition().workPlane(), 8.0F);
         if (node != null && this.scene != null && this.scene.node(node) != null) {
            this.scene.node(node).matrix().getTranslation(at);
         }

         Vector3f velocity = new Vector3f(0.0F, style.gravity() > 20.0F ? 16.0F : 2.0F, 0.0F);
         this.particles.spawn(style, at, velocity, 0.4F, count, color);
      }
   }

   @Override
   public void spawnParticles(Identifier particle, Vector3fc at, Vector3fc velocity, float spread, int count, int color) {
      ParticleStyle style = style(particle);
      if (style != null) {
         this.particles.spawn(style, at, velocity, spread, count, color);
      }
   }

   private static ParticleStyle style(Identifier particle) {
      ParticleStyle style = ClientRegistry.particle(particle);
      if (style == null && WARNED_PARTICLES.add(particle)) {
         StationsMod.LOGGER.warn("Unknown scene particle {}: register it with StationsClient.registerParticle", particle);
      }

      return style;
   }

   public SceneParticles particles() {
      return this.particles;
   }

   @Override
   public void pourStream(String key, Vector3fc from, Vector3fc to, int color, float flow, String liquidNode) {
      if (this.scene != null) {
         this.pourStreams.feed(key, from, to, color, liquidNode == null ? null : this.scene.node(liquidNode), flow);
      }
   }

   public PourStreams pourStreams() {
      return this.pourStreams;
   }

   @Override
   public void setInventoryFilter(Predicate<ItemStack> filter) {
      this.inventoryFilter = filter;
   }

   @Override
   public void setPlacingVisible(boolean visible) {
      if (this.scene != null) {
         this.scene.setPlacingVisible(visible);
      }
   }

   @Override
   public void setPlacingReachable(boolean reachable) {
      if (this.scene != null) {
         this.scene.setPlacingReachable(reachable);
      }
   }

   @Override
   public boolean hasRoomFor(ItemStack stack) {
      return this.scene != null && this.scene.hasRoomFor(stack);
   }

   @Override
   public void setSurfaceVisible(int surface, boolean visible) {
      if (this.scene != null) {
         this.scene.setSurfaceVisible(surface, visible);
      }
   }

   @Override
   public void setSurfaceTransform(int surface, Matrix4fc transform) {
      if (this.scene != null) {
         this.scene.setSurfaceTransform(surface, transform);
      }
   }

   @Override
   public void setCarriedHidden(boolean hidden) {
      this.carriedHidden = hidden;
   }

   @Override
   public void holdStroke() {
      if (this.focused) {
         FocusInput.get().holdStroke(this);
      }
   }

   @Override
   public boolean openedByUse() {
      return this.focused && this.openedByUse;
   }

   public void setOpenedByUse(boolean value) {
      this.openedByUse = value;
   }

   @Override
   public void takeFromInventory(int slot) {
      if (this.focused && slot >= 0 && slot < 36 && slot != this.lockedSlot()) {
         this.perform(new StationAction.Click(new StationAction.Target.Inventory(slot), 0, StationAction.ClickKind.PICKUP));
      }
   }

   @Override
   public void putAwayCarried() {
      Player player = Minecraft.getInstance().player;
      if (this.focused
         && player != null
         && !player.containerMenu.getCarried().isEmpty()
         && this.perform(new StationAction.Click(new StationAction.Target.Inventory(0), 1, StationAction.ClickKind.PUT_AWAY))) {
         UiSounds.putDown(this.center());
      }
   }

   @Override
   public boolean playGesture(String gesture) {
      return BodyAnimator.get().playGesture(this, gesture);
   }

   @Override
   public void stopGesture() {
      BodyAnimator.get().stopGesture(this);
   }

   @Override
   public boolean holdNode(String node) {
      return BodyAnimator.get().holdNode(this, node);
   }

   @Override
   public void releaseNode() {
      BodyAnimator.get().releaseNode(this);
   }

   @Override
   public void setHandItem(ItemStack tool) {
      BodyAnimator.get().setHandItem(this, tool);
   }

   @Override
   public boolean setReading(boolean reading) {
      return BodyAnimator.get().setReading(this, reading);
   }

   @Override
   public MenuAccess menu() {
      return MenuSession.get().accessFor(this);
   }

   public void menuOpened() {
      this.fire(() -> this.behavior.onMenuOpened(this));
   }

   public void menuRefused(MenuRefusal why) {
      this.fire(() -> this.behavior.onMenuRefused(this, why));
   }

   public boolean isCarriedHidden() {
      return this.carriedHidden && this.focused;
   }

   public Predicate<ItemStack> inventoryFilter() {
      Predicate<ItemStack> filter = this.inventoryFilter == null ? stack -> true : this.inventoryFilter;
      if (this.held == null) {
         return filter;
      }

      ItemStack self = this.heldStack();
      return stack -> stack != self && filter.test(stack);
   }

   @Override
   public void setInventoryOpen(boolean open) {
      if (this.focused) {
         FocusInput.get().setInventoryOpen(open);
      }
   }

   @Override
   public boolean isInventoryOpen() {
      return this.focused && FocusInput.get().isInventoryOpen();
   }

   @Override
   public boolean glance(String id) {
      return this.focused && FocusInput.get().glance(id);
   }

   @Override
   public void moveCamera(float x, float y, float z) {
      this.cameraMove.set(x, y, z);
   }

   @Override
   public Vector3fc cameraMove() {
      return this.cameraMove;
   }

   @Override
   public void mirrorCamera(float plane) {
      this.cameraMirror = plane;
   }

   @Override
   public void setLift(float pixels) {
      this.lift = pixels;
   }

   @Override
   public float lift() {
      return this.lift;
   }

   @Override
   public float cameraMirror() {
      return this.cameraMirror;
   }

   @Override
   public void glanceBack() {
      if (this.focused) {
         FocusInput.get().glanceBack();
      }
   }

   @Override
   public Optional<String> currentGlance() {
      return this.focused ? Optional.ofNullable(FocusInput.get().currentGlance()) : Optional.empty();
   }

   @Override
   public void showOverlay(ScreenOverlay overlay) {
      if (this.focused) {
         FocusScreen.showOverlay(overlay);
      }
   }

   @Override
   public void loopSound(String name, SoundEvent sound, float volume, float pitch) {
      StationLoop loop = this.loops.get(name);
      if (loop == null || loop.isStopped()) {
         if (volume <= 0.0F) {
            return;
         }

         Vec3 at = this.center();
         loop = new StationLoop(sound, at.x, at.y, at.z, pitch, () -> ClientStations.get().at(this.pos) == this);
         this.loops.put(name, loop);
         Minecraft.getInstance().getSoundManager().play(loop);
      }

      loop.want(volume, pitch);
   }

   @Override
   public void playSound(SoundEvent sound, String node, float volume, float pitch) {
      if (!Minecraft.getInstance().isPaused()) {
         Vec3 at = node == null ? this.center() : this.node(node).map(NodeView::worldPosition).orElseGet(this::center);
         Minecraft.getInstance()
            .getSoundManager()
            .play(new SimpleSoundInstance(sound, SoundSource.BLOCKS, volume, pitch, this.level.getRandom(), at.x, at.y, at.z));
      }
   }

   @Override
   public void effect(Identifier effect, String node, CompoundTag data) {
      String at = node != null && !node.isEmpty() ? node : null;
      this.playEffect(effect, at, data);
      Listeners.effect(this.logic, this, effect, at, data);
   }

   public SceneInstance scene() {
      return this.scene;
   }

   public StationBehavior behavior() {
      return this.behavior;
   }

   public boolean isInSession() {
      return this.inSession || this.focused;
   }

   boolean holdsBlock() {
      if (this.behavior != null && this.scene != null && this.held == null && this.entityFrame == null) {
         try {
            return this.behavior.holdsBlock(this);
         } catch (RuntimeException e) {
            StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
            return false;
         }
      } else {
         return false;
      }
   }

   void setInSession(boolean value) {
      this.inSession = value;
   }

   boolean hasHostState() {
      return this.hostState;
   }

   boolean isIdleVisible() {
      return this.held == null
         && this.entityFrame == null
         && this.scene != null
         && this.scene.definition().idleVisible()
         && this.level.getBlockEntity(this.pos) != null;
   }

   public boolean stillThere() {
      if (this.entityFrame == null) {
         return this.held != null ? this.isShown() : this.type.matches(this.level.getBlockState(this.pos));
      } else {
         return this.isShown() && this.entityFrame.holds(this.level.getEntity(this.entityFrame.entity()), this.pos, this.type.followsEntity());
      }
   }

   public boolean isShown() {
      return this.held == null && this.entityFrame == null || this.isInSession() || FocusController.get().station() == this;
   }

   public void setFocusedInternal(boolean value) {
      if (value != this.focused) {
         this.focused = value;
         if (!value) {
            this.carriedHidden = false;
            this.inSession = false;
         }

         Player player = Minecraft.getInstance().player;
         if (value) {
            if (this.type.authority() == Authority.CLIENT && player != null) {
               this.logic.updateOutputs(this);
               this.logic.onOpen(this, player);
            }

            this.fire(() -> this.behavior.onOpen(this));
         } else {
            if (this.type.authority() == Authority.CLIENT && player != null) {
               this.logic.onClose(this, player);
            }

            this.fire(() -> this.behavior.onClose(this));
         }
      }
   }

   public Matrix4f stationToWorld(Matrix4f dest) {
      if (this.held != null) {
         this.held.stationToKey(dest);
         if (this.fromHand(dest)) {
            return dest;
         }

         float rise = this.heldRise();
         if (rise != 0.0F) {
            dest.translateLocal(0.0F, -rise, 0.0F);
         }

         return dest;
      } else {
         if (this.entityFrame != null) {
            return this.shownFrame().stationToKey(dest).translateLocal(0.0F, this.lift / 16.0F, 0.0F);
         }

         float yaw = yaw(this.facing) + this.turn;
         return dest.identity().translate(0.5F, this.lift / 16.0F, 0.5F).rotateY((float)Math.toRadians(-yaw)).translate(-0.5F, 0.0F, -0.5F).scale(0.0625F);
      }
   }

   public boolean perform(StationAction action) {
      Player player = Minecraft.getInstance().player;
      if (player == null) {
         return false;
      }

      BodyAnimator.get().onAction(this, action, player.containerMenu.getCarried().isEmpty());
      if (this.type.authority() == Authority.CLIENT) {
         return !ActionHandler.movesItems(action) && ActionHandler.apply(this, this.logic, player, action);
      }

      if (this.type.authority() == Authority.MENU) {
         return MenuSession.get().perform(this, action);
      }

      if (player.containerMenu != player.inventoryMenu && ActionHandler.movesItems(action) && Hands.isActive()) {
         HandsSession.menusGiveWay();
      }

      boolean done = true;
      if (action instanceof StationAction.Click click && click.target() instanceof StationAction.Target.Output output) {
         done = !this.state.getOutput(output.output()).isEmpty();
      } else if (action instanceof StationAction.Click click && click.kind() == StationAction.ClickKind.PUT_AWAY) {
         done = !player.containerMenu.getCarried().isEmpty();
      } else if (!(action instanceof StationAction.Custom) && !(action instanceof StationAction.Press)) {
         done = ActionHandler.apply(this, StationLogic.NONE, player, action);
      }

      ClientPlatform.INSTANCE.sendToServer(new Packets.Action(this.pos, action));
      return done;
   }

   void tick() {
      if (this.type.authority() == Authority.CLIENT && this.focused) {
         this.fire(() -> this.logic.tick(this));
      }

      if (this.idleLogic != StationLogic.NONE && !this.isInSession()) {
         this.fire(() -> {
            this.idleLogic.tick(this);
            this.state.pollStorages();
         });
      }

      this.fire(() -> this.behavior.tick(this));
   }

   public void frameUnseen(float dt, float step) {
      this.unseen += dt;
      this.stepLeft -= dt;
      if (this.stepLeft <= 0.0F) {
         this.stepLeft = step * (0.75F + 0.5F * (float)Math.random());
         this.frame(0.0F);
      }
   }

   public void frame(float frameTime) {
      float dt = Math.min(frameTime + this.unseen, 0.1F);
      this.unseen = 0.0F;
      this.age += dt;
      StationState.Changes changes = this.state.takeChanges();
      if (!changes.isEmpty()) {
         this.fire(() -> this.behavior.onStateChanged(this, changes));
      }

      this.fire(() -> this.behavior.frame(this, dt));

      for (ClientStation.RemoteHolding holding : this.remote.values()) {
         holding.update(dt);
      }

      if (this.scene != null) {
         boolean rests = !this.scene.takeStirred() && this.resting && changes.isEmpty() && this.mayRest();
         if (rests && (this.restKept += dt) < 0.5F) {
            this.particles.update(dt);
            return;
         }

         this.restKept = rests ? this.restKept - 0.5F : (float)Math.random() * 0.5F;
         this.scene.update(this.state, dt);
         this.emit(dt);
         this.feedRemoteStreams();
         this.pourStreams.update(dt, this, this.scene.definition().pouring());
         this.scene.takeStirred();
         this.resting = this.mayRest() && this.scene.isAtRest();
      }

      this.particles.update(dt);
   }

   public boolean isResting() {
      return this.resting && this.scene != null && this.mayRest();
   }

   private boolean mayRest() {
      return !this.inSession
         && !this.focused
         && this.held == null
         && this.remote.isEmpty()
         && this.particles.isEmpty()
         && this.pourStreams.isEmpty()
         && FocusController.get().station() != this;
   }

   private void feedRemoteStreams() {
      for (ClientStation.RemoteHolding holding : this.remote.values()) {
         NodeInstance held = holding.node == null ? null : this.scene.node(holding.node);
         NodeInstance source = held == null ? null : held.pourer();
         NodeInstance target = holding.pourInto.isEmpty() ? null : this.scene.node(holding.pourInto);
         if (source != null && target != null && target.liquid() != null && holding.flow > 0.0F) {
            this.pourStreams.feed(source, target, holding.flow);
         }
      }
   }

   private void emit(float dt) {
      this.burnPlaced(dt);

      for (NodeInstance node : this.scene.nodes()) {
         if (node.isEmitting() && node.isVisible()) {
            EmitterDefinition emitter = node.definition().emitter().get();
            int due = node.emitDue(dt, node.emitRate());
            if (due > 0) {
               ParticleStyle style = style(emitter.particle());
               if (style != null) {
                  if (emitter.inLiquid()) {
                     this.emitInLiquid(node, emitter, style, due);
                  } else {
                     Vector3f at = node.matrix().transformPosition(new Vector3f(emitter.offset()));
                     Vector3f velocity = new Vector3f(emitter.velocity());
                     float speed = velocity.length();
                     if (speed > 0.0F) {
                        node.matrix().transformDirection(velocity).normalize().mul(speed);
                     }

                     this.particles.spawn(style, at, velocity, emitter.spread(), due, emitter.color().orElse(0), emitter.scale());
                  }
               }
            }
         }
      }
   }

   private void burnPlaced(float dt) {
      ParticleStyle flame = style(StationsParticles.FLAME);

      for (NodeInstance node : this.scene.placedNodes()) {
         if (flame != null && node.placed().burns(dt)) {
            this.particles.spawn(flame, node.placed().flamePosition(), new Vector3f(0.0F, 0.15F, 0.0F), 0.05F, 1, 0, 1.3F);
         }
      }
   }

   @Override
   public void spawnInLiquid(Identifier particle, String node, int count, int color, Vector3fc velocity) {
      ParticleStyle style = style(particle);
      NodeInstance instance = this.scene != null && node != null ? this.scene.node(node) : null;
      if (style != null && instance != null) {
         this.inLiquid(instance, style, count, color, velocity, 1.0F);
      }
   }

   @Override
   public void spawnOnLiquid(Identifier particle, String node, int count, int color, Vector3fc velocity) {
      ParticleStyle style = style(particle);
      NodeInstance instance = this.scene != null && node != null ? this.scene.node(node) : null;
      TankBinding binding = instance == null ? null : instance.definition().tank().orElse(null);
      if (style != null && binding != null && !this.state.getTank(binding.tank()).isEmpty()) {
         this.particles.spawnOnLiquid(style, instance.matrix(), binding.inner(), surfaceOf(instance, binding), velocity, count, color, 1.0F);
      }
   }

   @Override
   public void spawnAtLiquidEdge(Identifier particle, String node, int count, int color, float scale) {
      ParticleStyle style = style(particle);
      NodeInstance instance = this.scene != null && node != null ? this.scene.node(node) : null;
      TankBinding binding = instance == null ? null : instance.definition().tank().orElse(null);
      if (style != null && binding != null && !this.state.getTank(binding.tank()).isEmpty()) {
         this.particles.spawnAtEdge(style, instance.matrix(), binding.inner(), surfaceOf(instance, binding), count, color, scale, instance.liquid());
      }
   }

   private static float surfaceOf(NodeInstance node, TankBinding binding) {
      Box inner = binding.inner();
      return inner.from().y() + (inner.to().y() - inner.from().y()) * node.liquid().fraction();
   }

   @Override
   public boolean isPointerHeld() {
      if (HandsSession.isAt(this)) {
         return HandsSession.isPointerHeld();
      }

      return GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
   }

   @Override
   public void pulseHand(float seconds, float strength) {
      HandsSession.pulseWorking(this, seconds, strength);
   }

   @Override
   public void feelHand(HandFeel feel, float share) {
      HandsSession.feelWorking(this, null, feel, share);
   }

   @Override
   public void feelHand(InteractionHand hand, HandFeel feel, float share) {
      HandsSession.feelWorking(this, hand, feel, share);
   }

   @Override
   public Optional<TrackedHand> trackedHand() {
      return HandsSession.isAt(this) ? HandsSession.mainHand(this) : Optional.empty();
   }

   @Override
   public int layFromHand(InteractionHand hand, String node, int count) {
      return HandsSession.isAt(this) ? HandProps.layFrom(this, hand, node, count) : 0;
   }

   @Override
   public void hideInFist(InteractionHand hand) {
      if (HandsSession.isAt(this)) {
         HandProps.hideAWhile(hand);
      }
   }

   @Override
   public ItemStack inFist(InteractionHand hand) {
      return HandsSession.isAt(this) ? HandProps.heldStack(hand) : ItemStack.EMPTY;
   }

   @Override
   public void takeIntoHand(InteractionHand hand, ItemStack stack) {
      if (HandsSession.isAt(this)) {
         HandProps.expect(hand, stack);
      }
   }

   @Override
   public boolean isHeldByHand(String node) {
      return HandsSession.isAt(this) && HandsSession.holds(this, node);
   }

   @Override
   public Optional<TrackedHand> trackedHand(InteractionHand hand) {
      return HandsSession.isAt(this) ? HandsSession.hand(this, hand) : Optional.empty();
   }

   @Override
   public Optional<Vector3f> cursorOn(float height) {
      if (HandsSession.isAt(this)) {
         return HandsSession.pointOn(this, height);
      } else {
         return this.focused ? FocusInput.get().cursorOn(this, height) : Optional.empty();
      }
   }

   @Override
   public Optional<Vector3f> screenOn(float x, float y, float height) {
      return this.focused ? FocusInput.get().screenOn(this, x, y, height) : Optional.empty();
   }

   @Override
   public Optional<Vector3f> pointerOn(String node, float height) {
      NodeInstance instance = this.scene == null ? null : this.scene.node(node);
      if (instance != null && HandsSession.isAt(this)) {
         return HandsSession.pointOnNode(this, instance, height);
      } else {
         return this.focused && instance != null ? FocusInput.get().pointerOn(this, instance, height) : Optional.empty();
      }
   }

   public boolean inventoryClick(int slot, ItemStack stack, int button, boolean shift) {
      try {
         return this.behavior.onInventoryClick(this, slot, stack, button, shift);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
         return false;
      }
   }

   public boolean key(int keyCode, int scanCode, int modifiers) {
      try {
         return this.behavior.onKey(this, keyCode, scanCode, modifiers);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
         return false;
      }
   }

   public boolean typed(char character, int modifiers) {
      try {
         return this.behavior.onChar(this, character, modifiers);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
         return false;
      }
   }

   public boolean scroll(String node, double amount) {
      try {
         return this.behavior.onScroll(this, node, amount);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
         return false;
      }
   }

   public boolean handGrip(InteractionHand hand, String node) {
      try {
         return this.behavior.onHandGrip(this, hand, node);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
         return false;
      }
   }

   public boolean handWanted(InteractionHand hand) {
      try {
         return this.behavior.wantsHand(this, hand);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
         return false;
      }
   }

   public boolean handLetGo(InteractionHand hand, ItemStack stack) {
      try {
         return this.behavior.onHandLetGo(this, hand, stack);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
         return false;
      }
   }

   public boolean itemClick(String node, ItemStack stack, int button, boolean shift) {
      try {
         return this.behavior.onItemClick(this, node, stack, button, shift);
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
         return false;
      }
   }

   private void emitInLiquid(NodeInstance node, EmitterDefinition emitter, ParticleStyle style, int due) {
      this.inLiquid(node, style, due, emitter.color().orElse(0), emitter.velocity(), emitter.scale());
   }

   private void inLiquid(NodeInstance node, ParticleStyle style, int count, int color, Vector3fc velocity, float scale) {
      TankBinding binding = node.definition().tank().orElse(null);
      TankSpec spec = binding == null ? null : this.type.schema().tanks().get(binding.tank());
      if (spec != null) {
         TankContents contents = this.state.getTank(binding.tank());
         if (!contents.isEmpty()) {
            this.particles.spawnInLiquid(style, node.matrix(), binding.inner(), surfaceOf(node, binding), velocity, count, color, scale, node.liquid());
         }
      }
   }

   public void onEvent(SceneEvent event) {
      BodyAnimator.get().onEvent(this, event);
      if (!this.reactions.isEmpty()) {
         this.fire(() -> this.reactions.handle(this, event));
      }

      this.fire(() -> this.behavior.onEvent(this, event));
   }

   public void onEvent(SceneEvent event, Reaction.On on, String node, String nodeSlot, String other, String otherSlot, float speed, Vector3fc point) {
      if (this.reactions.wants(on)) {
         this.fire(() -> this.reactions.fire(this, on, node, nodeSlot, other, otherSlot, speed, point));
      }

      this.fire(() -> this.behavior.onEvent(this, event));
   }

   public Reactions reactions() {
      return this.reactions;
   }

   void playEffect(Identifier effect, String node, CompoundTag data) {
      this.playLook(effect, node, data);
      this.fire(() -> this.behavior.onEffect(this, effect, node, data));
   }

   @Override
   public void shareEffect(Identifier effect, String node, CompoundTag data) {
      this.playLook(effect, node, data);
      if (this.focused && this.type.authority() == Authority.SERVER) {
         ClientPlatform.INSTANCE.sendToServer(new Packets.Action(this.pos, new StationAction.Effect(effect, node == null ? "" : node, data)));
      } else if (this.focused && this.entityFrame != null) {
         EffectDefinition file = FxLibrary.effect(effect);
         if (file != null) {
            EntityCues.share(this, file);
         }
      }
   }

   @Override
   public boolean playEntityGesture(String gesture) {
      Entity entity = this.entity().orElse(null);
      if (entity != null && this.scene != null) {
         Optional<EntityGesture> found = this.scene.definition().entity().gesture(gesture);
         if (found.isEmpty()) {
            return false;
         }

         EntityPoses.get().play(entity, gesture, found.get());
         EntityCues.share(this, new EffectStep.Gesture(gesture));
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void stopEntityGesture() {
      this.entity().ifPresent(entity -> {
         EntityPoses.get().stop(entity);
         EntityCues.share(this, new EffectStep.Gesture("stop"));
      });
   }

   @Override
   public Optional<String> entityGesture() {
      return this.entity().map(entity -> EntityPoses.get().playingOn(entity));
   }

   @Override
   public void playEntityStep(EffectStep step) {
      if (EntityCues.isEntityStep(step)) {
         EntityCues.play(this, step);
         EntityCues.share(this, step);
      }
   }

   @Override
   public boolean useEntity(Predicate<ItemStack> stack) {
      return this.focused && this.entity().map(entity -> EntityUse.use(entity, stack)).orElse(false);
   }

   public void playLook(Identifier effect, String node, CompoundTag data) {
      EffectDefinition file = FxLibrary.effect(effect);
      if (file != null) {
         this.fire(() -> EffectPlayer.play(this, file, node, data));
      } else {
         Optional<EffectHandler> handler = ClientRegistry.effect(effect);
         if (handler.isPresent()) {
            this.fire(() -> handler.get().play(this, node, data));
         } else if (FxLibrary.particle(effect) != null) {
            this.spawnParticles(effect, node, data.getIntOr("count", 12), data.getIntOr("color", 0));
         }
      }
   }

   public void playSteps(EffectDefinition steps, String node, CompoundTag data) {
      this.fire(() -> EffectPlayer.play(this, steps, node, data));
   }

   void setRemote(UUID player, Presence presence) {
      ClientStation.RemoteHolding previous = this.remote.remove(player);
      if (previous != null && previous.node != null && this.scene != null && (presence.isEmpty() || !previous.node.equals(presence.node()))) {
         NodeInstance node = this.scene.node(previous.node);
         if (node != null) {
            node.showRemoteCarry(null);
            node.setTilt(new Vector3f(1.0F, 0.0F, 0.0F), 0.0F, 0.0F);
         }
      }

      if (!presence.isEmpty()) {
         ClientStation.RemoteHolding holding = previous != null && previous.matches(presence) ? previous : new ClientStation.RemoteHolding(presence);
         holding.target.set(presence.pos());
         holding.rotation.set(presence.rotation());
         holding.pourInto = presence.pourInto();
         holding.flow = presence.flow();
         this.remote.put(player, holding);
         if (holding.node != null && this.scene != null) {
            NodeInstance node = this.scene.node(holding.node);
            if (node != null && !node.isHeld()) {
               node.showRemoteCarry(presence.pos());
               node.setTilt(presence.tilt(), presence.tilt().length(), presence.turn());
            }
         }
      }
   }

   public Collection<ClientStation.RemoteHolding> remoteHoldings() {
      return this.remote.values();
   }

   public ClientStation.RemoteHolding remoteHolding(UUID player) {
      return this.remote.get(player);
   }

   void clearRemote() {
      BodyAnimator.get().forget(this.pos);

      for (UUID player : List.copyOf(this.remote.keySet())) {
         this.setRemote(player, Presence.NONE);
      }
   }

   private void fire(Runnable callback) {
      try {
         callback.run();
      } catch (RuntimeException e) {
         StationsMod.LOGGER.error("Client code of station {} at {} failed", new Object[]{this.type.id(), this.pos, e});
      }
   }

   public static final class RemoteHolding {
      private final String node;
      private final ItemStack item;
      private final Vector3f target = new Vector3f();
      private final Vector3f rotation = new Vector3f();
      private final Vector3f shown = new Vector3f();
      private boolean placed;
      private String pourInto = "";
      private float flow;
      private boolean inHand;

      RemoteHolding(Presence presence) {
         this.node = presence.node().isEmpty() ? null : presence.node();
         this.item = presence.carried();
      }

      boolean matches(Presence presence) {
         return (this.node == null ? presence.node().isEmpty() : this.node.equals(presence.node())) && ItemStack.matches(this.item, presence.carried());
      }

      void update(float dt) {
         if (!this.placed) {
            this.shown.set(this.target);
            this.placed = true;
         }

         float k = 1.0F - (float)Math.pow(0.5, dt / 0.06F);
         this.shown.lerp(this.target, k);
      }

      public ItemStack item() {
         return this.item;
      }

      public boolean inHand() {
         return this.inHand;
      }

      public void setInHand(boolean value) {
         this.inHand = value;
      }

      public Vector3fc position() {
         return this.shown;
      }

      public Vector3fc rotation() {
         return this.rotation;
      }
   }
}
