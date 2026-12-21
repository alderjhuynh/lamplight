package com.aura.lamplight.ambrosia.stations.impl.client.scene;

import com.aura.lamplight.ambrosia.stations.api.client.Floater;
import com.aura.lamplight.ambrosia.stations.api.client.MeshShape;
import com.aura.lamplight.ambrosia.stations.api.client.NodePainter;
import com.aura.lamplight.ambrosia.stations.api.client.NodeView;
import com.aura.lamplight.ambrosia.stations.api.scene.Box;
import com.aura.lamplight.ambrosia.stations.api.scene.ControlBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.MassLook;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.TankBinding;
import com.aura.lamplight.ambrosia.stations.api.scene.Transform;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import com.aura.lamplight.ambrosia.stations.api.state.TankContents;
import com.aura.lamplight.ambrosia.stations.api.state.TankSpec;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Easing;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Spring;
import com.aura.lamplight.ambrosia.stations.impl.client.anim.Tween;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.LiquidPieces;
import com.aura.lamplight.ambrosia.stations.impl.client.fx.LiquidSim;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.Mesh;
import com.aura.lamplight.ambrosia.stations.impl.client.mesh.MeshLibrary;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class NodeInstance implements NodeView {
   private static final float HOVER_HALF_LIFE = 0.06F;
   private static final float TILT_HALF_LIFE = 0.05F;
   private final SceneInstance scene;
   private final NodeDefinition definition;
   private final NodeInstance parent;
   private final List<NodeInstance> children = new ArrayList<>();
   private final Box collider;
   private final Tween offset = new Tween(0.0F, 0.0F, 0.0F);
   private final Tween rotation = new Tween(0.0F, 0.0F, 0.0F);
   private final Tween scale = new Tween(1.0F, 1.0F, 1.0F);
   private final Matrix4f matrix = new Matrix4f();
   private final Matrix4f restMatrix = new Matrix4f();
   private final Matrix4f pickMatrix = new Matrix4f();
   private final Quaternionf scratchRotation = new Quaternionf();
   private boolean visible;
   private boolean enabled = true;
   private Boolean outlined;
   private boolean onTop;
   private boolean outlineSeenOnly;
   private int tint;
   private Visual visualOverride;
   private Component tooltipOverride;
   private ItemStack tooltipItem = ItemStack.EMPTY;
   private List<ItemStack> ghostItems;
   private final Vector3f spinSpeed = new Vector3f();
   private final Vector3f spinAngle = new Vector3f();
   private float shakeAmplitude;
   private float shakeTime;
   private float shakeLeft;
   private final Vector3f shakeOffset = new Vector3f();
   private boolean hovered;
   private float hoverAmount;
   private float controlFraction;
   private float controlTarget;
   private boolean controlSnapped;
   private Spring carry;
   private final Vector3f carryTarget = new Vector3f();
   private final Vector3f lean = new Vector3f();
   private boolean held;
   private boolean returning;
   private boolean emitting;
   private float emitRate = Float.NaN;
   private float agitation;
   private float emitDebt;
   private int lightLevel;
   private float flareLevel;
   private float flareTime;
   private float flareLeft;
   private float emitLeft;
   private final LiquidSim liquid;
   private TankContents shownLiquid;
   private float shownFraction;
   private MeshShape shape;
   private Identifier shapeTexture;
   private boolean shapeGlows;
   private NodePainter painter;
   private LiquidPieces floating;
   private PlacedItem placed;
   private static final float HAND_HALF_LIFE = 0.012F;
   private Quaternionf handTurn;
   private float standSize = 1.0F;
   private static final Quaternionfc UPRIGHT = new Quaternionf();
   private Quaternionf leftTurn;
   private boolean pointedAt;
   private final Vector3f tiltAxis = new Vector3f(1.0F, 0.0F, 0.0F);
   private float tiltWanted;
   private float tilt;
   private float turnWanted;
   private float turn;
   static final float REST = 0.001F;

   NodeInstance(SceneInstance scene, NodeDefinition definition, NodeInstance parent) {
      this.scene = scene;
      this.definition = definition;
      this.parent = parent;
      this.visible = !definition.hidden();
      this.tint = definition.visual().map(Visual::tint).orElse(-1);
      this.collider = definition.pickable() ? definition.collider().orElseGet(() -> DefaultColliders.of(definition)) : null;
      this.emitting = definition.emitter().map(emitter -> emitter.enabled()).orElse(false);
      this.lightLevel = definition.light().map(light -> light.level()).orElse(0);
      this.liquid = definition.tank().isPresent() ? new LiquidSim() : null;
      definition.tank().ifPresent(binding -> binding.mass().ifPresent(look -> this.liquid.setMass(look, binding.round())));

      for (NodeDefinition child : definition.children()) {
         this.children.add(new NodeInstance(scene, child, this));
      }
   }

   @Override
   public String id() {
      return this.definition.id();
   }

   @Override
   public NodeDefinition definition() {
      return this.definition;
   }

   public NodeInstance parent() {
      return this.parent;
   }

   public List<NodeInstance> children() {
      return this.children;
   }

   public Box collider() {
      return this.placed != null ? this.placed.collider() : this.collider;
   }

   void setPlaced(PlacedItem value) {
      this.placed = value;
   }

   public PlacedItem placed() {
      return this.placed;
   }

   @Override
   public boolean isVisible() {
      return this.visible && (this.parent == null || this.parent.isVisible());
   }

   @Override
   public void setVisible(boolean value) {
      if (this.visible != value) {
         this.scene.stir();
      }

      this.visible = value;
   }

   @Override
   public void moveTo(float x, float y, float z, float seconds) {
      if (this.offset.start(x, y, z, seconds)) {
         this.stir();
      }
   }

   @Override
   public void hopTo(float x, float y, float z, float height, float seconds) {
      if (this.offset.start(x, y, z, seconds, height)) {
         this.stir();
      }
   }

   @Override
   public boolean isMoving() {
      return this.offset.isRunning();
   }

   @Override
   public void setEnabled(boolean value) {
      this.enabled = value;
   }

   @Override
   public boolean isEnabled() {
      return this.enabled;
   }

   @Override
   public void setOutlined(boolean value) {
      this.outlined = value;
   }

   @Override
   public void setOnTop(boolean value) {
      this.onTop = value;
   }

   @Override
   public void setOutlineSeenOnly(boolean value) {
      this.outlineSeenOnly = value;
   }

   public boolean isOutlineSeenOnly() {
      return this.outlineSeenOnly;
   }

   public boolean isOnTop() {
      return this.onTop;
   }

   public boolean isOutlined() {
      return Boolean.TRUE.equals(this.outlined);
   }

   public boolean isOutlineByCode() {
      return this.outlined != null;
   }

   float preciseHit(Vector3f origin, Vector3f direction, float boxHit) {
      Visual shown = this.visual().orElse(null);
      Mesh mesh = shown == null ? null : shown.mesh().map(MeshLibrary.INSTANCE::mesh).orElse(null);
      return mesh == null ? boxHit : mesh.intersect(new Vector3f(origin).add(shown.anchor()), direction);
   }

   @Override
   public void rotateTo(float x, float y, float z, float seconds) {
      if (this.rotation.start(x, y, z, seconds)) {
         this.stir();
      }
   }

   @Override
   public void scaleTo(float factor, float seconds) {
      if (this.scale.start(factor, factor, factor, seconds)) {
         this.stir();
      }
   }

   @Override
   public void spin(float x, float y, float z) {
      if (this.spinSpeed.x != x || this.spinSpeed.y != y || this.spinSpeed.z != z) {
         this.stir();
      }

      this.spinSpeed.set(x, y, z);
   }

   @Override
   public void shake(float pixels, float seconds) {
      this.shakeAmplitude = Math.max(0.0F, pixels);
      this.shakeTime = Math.max(0.01F, seconds);
      this.shakeLeft = this.shakeTime;
      this.stir();
   }

   @Override
   public void setVisual(Visual visual) {
      this.visualOverride = visual;
      this.scene.forgetShown();
      this.tint = (visual != null ? Optional.of(visual) : this.definition.visual()).map(Visual::tint).orElse(-1);
   }

   @Override
   public Optional<Visual> visual() {
      return this.visualOverride != null ? Optional.of(this.visualOverride) : this.definition.visual();
   }

   @Override
   public void setTooltip(Component text) {
      this.tooltipOverride = text;
   }

   @Override
   public void setTooltipItem(ItemStack stack) {
      this.tooltipItem = stack == null ? ItemStack.EMPTY : stack;
   }

   @Override
   public void setGhostItems(List<ItemStack> stacks) {
      this.ghostItems = stacks == null ? null : List.copyOf(stacks);
   }

   public List<ItemStack> ghostItems() {
      return this.ghostItems;
   }

   public ItemStack tooltipItem() {
      return this.tooltipItem;
   }

   public Component tooltipOverride() {
      return this.tooltipOverride;
   }

   public Component tooltip() {
      return this.tooltipOverride != null ? this.tooltipOverride : this.definition.tooltip().<Component>map(Component::translatable).orElse(null);
   }

   @Override
   public Matrix4fc sceneMatrix() {
      return new Matrix4f(this.matrix);
   }

   @Override
   public void setTint(int argb) {
      this.tint = argb;
   }

   public int tint() {
      return this.tint;
   }

   @Override
   public void setLiquidColor(int argb) {
      if (this.liquid != null) {
         this.liquid.setColorOverride(argb);
      }
   }

   @Override
   public void setAgitation(float amount) {
      this.agitation = Math.max(0.0F, Math.min(1.0F, amount));
   }

   public float agitation() {
      return this.agitation;
   }

   @Override
   public void setEmitRate(float perSecond) {
      this.emitRate = Math.max(0.0F, Math.min(200.0F, perSecond));
   }

   public float emitRate() {
      return Float.isNaN(this.emitRate) ? this.definition.emitter().map(e -> e.rate()).orElse(0.0F) : this.emitRate;
   }

   @Override
   public void setEmitting(boolean value) {
      if (this.emitting != value) {
         this.stir();
      }

      this.emitting = value;
   }

   public boolean isEmitting() {
      return (this.emitting || this.emitLeft > 0.0F) && this.definition.emitter().isPresent();
   }

   public void emitFor(float seconds) {
      this.emitLeft = Math.max(this.emitLeft, seconds);
      this.stir();
   }

   public void flare(int level, float seconds) {
      this.flareLevel = Math.max(0, Math.min(15, level));
      this.flareTime = Math.max(0.05F, seconds);
      this.flareLeft = this.flareTime;
      this.stir();
   }

   public int emitDue(float dt, float rate) {
      this.emitDebt += dt * rate;
      int due = (int)this.emitDebt;
      this.emitDebt -= due;
      return due;
   }

   @Override
   public void setShape(MeshShape value, Identifier texture) {
      this.setShape(value, texture, false);
   }

   @Override
   public void setShape(MeshShape value, Identifier texture, boolean glowing) {
      this.shape = value;
      this.scene.forgetShown();
      this.shapeTexture = texture;
      this.shapeGlows = glowing;
   }

   @Override
   public void setPainter(NodePainter value) {
      this.painter = value;
      this.scene.forgetShown();
   }

   public NodePainter painter() {
      return this.painter;
   }

   public boolean shapeGlows() {
      return this.shapeGlows;
   }

   @Override
   public void setFloating(List<Floater> floaters, int count) {
      if (this.liquid != null) {
         this.pieces().set(floaters, count);
      }
   }

   @Override
   public void leaveWake(float x, float z) {
      if (this.liquid != null) {
         Box inner = this.definition.tank().get().inner();
         this.liquid
            .leaveWake(
               (x - inner.from().x()) / Math.max(0.01F, inner.to().x() - inner.from().x()),
               (z - inner.from().z()) / Math.max(0.01F, inner.to().z() - inner.from().z())
            );
      }
   }

   @Override
   public void leaveWake(float x, float z, float width, float strength) {
      if (this.liquid != null) {
         Box inner = this.definition.tank().get().inner();
         float spanX = Math.max(0.01F, inner.to().x() - inner.from().x());
         this.liquid
            .leaveWake(
               (x - inner.from().x()) / spanX,
               (z - inner.from().z()) / Math.max(0.01F, inner.to().z() - inner.from().z()),
               width / spanX,
               Math.max(0.0F, Math.min(1.0F, strength))
            );
      }
   }

   @Override
   public void setWakeLook(float seconds, float contrast) {
      if (this.liquid != null) {
         this.liquid.setWakeLook(seconds, Math.max(0.0F, Math.min(1.0F, contrast)));
      }
   }

   @Override
   public void setMass(MassLook look) {
      if (this.liquid != null) {
         TankBinding binding = this.definition.tank().get();
         this.liquid.setMass(look != null ? look : binding.mass().orElse(null), binding.round());
      }
   }

   @Override
   public void setThickness(float amount) {
      if (this.liquid != null) {
         this.liquid.setThickness(amount);
      }
   }

   @Override
   public void mound(float x, float z, float radius, float height) {
      if (this.liquid != null) {
         Box inner = this.definition.tank().get().inner();
         float spanX = Math.max(0.01F, inner.to().x() - inner.from().x());
         this.liquid.mound((x - inner.from().x()) / spanX, (z - inner.from().z()) / Math.max(0.01F, inner.to().z() - inner.from().z()), radius / spanX, height);
      }
   }

   @Override
   public void setFloatingWake(float strength) {
      if (this.liquid != null) {
         this.pieces().setWake(Math.max(0.0F, Math.min(1.0F, strength)));
      }
   }

   @Override
   public void setEdgeBoil(float amount) {
      if (this.liquid != null) {
         this.liquid.setEdgeBoil(amount);
      }
   }

   @Override
   public void setMottle(float amount) {
      if (this.liquid != null) {
         this.liquid.setMottle(amount);
      }
   }

   @Override
   public void holdLevel(float seconds, float over) {
      if (this.liquid != null) {
         this.liquid.holdLevel(seconds, over);
      }
   }

   @Override
   public void showLiquid(Identifier id, float fraction) {
      if (this.liquid != null) {
         if (id == null) {
            this.shownLiquid = null;
         } else if (this.shownLiquid == null || !id.equals(this.shownLiquid.main())) {
            this.shownLiquid = TankContents.of(id, 1);
            this.liquid.restart();
         }

         this.shownFraction = Math.max(0.0F, Math.min(1.0F, fraction));
      }
   }

   @Override
   public void setFoam(float coverage, int argb) {
      if (this.liquid != null) {
         this.liquid.setFoam(coverage, argb);
      }
   }

   @Override
   public void setFloatingObstacles(float... xzRadius) {
      if (this.liquid != null) {
         this.pieces().setObstacles(xzRadius);
      }
   }

   @Override
   public void setFloatingClearance(float share) {
      if (this.liquid != null) {
         this.pieces().setClearance(share);
      }
   }

   @Override
   public void setCurrent(float radiansPerSecond) {
      if (this.liquid != null) {
         this.pieces().setCurrent(radiansPerSecond);
         this.liquid.setCurrent(radiansPerSecond);
      }
   }

   private LiquidPieces pieces() {
      if (this.floating == null) {
         this.floating = new LiquidPieces();
      }

      return this.floating;
   }

   public LiquidPieces floating() {
      return this.floating;
   }

   public MeshShape shape() {
      return this.shape;
   }

   public Identifier shapeTexture() {
      return this.shapeTexture;
   }

   @Override
   public void setLight(int level) {
      if (this.lightLevel != Math.max(0, Math.min(15, level))) {
         this.scene.forgetShown();
      }

      this.lightLevel = Math.max(0, Math.min(15, level));
   }

   public int lightLevel() {
      return this.flareLeft <= 0.0F ? this.lightLevel : Math.max(this.lightLevel, Math.round(this.flareLevel * this.flareLeft / this.flareTime));
   }

   public LiquidSim liquid() {
      return this.liquid;
   }

   @Override
   public void ripple(float x, float z, float strength) {
      if (this.liquid != null) {
         Box inner = this.definition.tank().get().inner();
         float u = (x - inner.from().x()) / Math.max(0.01F, inner.to().x() - inner.from().x());
         float v = 1.0F - (z - inner.from().z()) / Math.max(0.01F, inner.to().z() - inner.from().z());
         this.liquid.impulse(Math.max(0.0F, Math.min(1.0F, u)), Math.max(0.0F, Math.min(1.0F, v)), strength);
      }
   }

   public void setTilt(Vector3fc axis, float degrees, float turnDegrees) {
      if (degrees > 0.0F) {
         this.tiltAxis.set(axis).normalize();
      }

      if (this.tiltWanted != degrees || this.turnWanted != turnDegrees) {
         this.stir();
      }

      this.tiltWanted = degrees;
      this.turnWanted = turnDegrees;
   }

   public float tilt() {
      return this.tilt;
   }

   public Vector3fc tiltAxis() {
      return this.tiltAxis;
   }

   public float turn() {
      return this.turn;
   }

   public NodeInstance pourer() {
      if (this.definition.tank().map(tank -> tank.spout().isPresent()).orElse(false)) {
         return this;
      }

      for (NodeInstance child : this.children) {
         NodeInstance found = child.pourer();
         if (found != null) {
            return found;
         }
      }

      return null;
   }

   @Override
   public Vec3 worldPosition() {
      Vector3f origin = this.matrix.transformPosition(new Vector3f());
      return this.scene.station().toWorld(origin.x, origin.y, origin.z);
   }

   @Override
   public boolean isHovered() {
      return this.hovered;
   }

   public void setHovered(boolean value) {
      if (this.hovered != value) {
         this.stir();
      }

      this.hovered = value;
   }

   public float hoverAmount() {
      return this.hoverAmount;
   }

   @Override
   public boolean isHeld() {
      return this.held;
   }

   public boolean isCarried() {
      return this.carry != null;
   }

   @Override
   public Vector3f toScene(float x, float y, float z) {
      return this.matrix.transformPosition(new Vector3f(x, y, z));
   }

   public Matrix4f matrix() {
      return this.matrix;
   }

   public Matrix4f restMatrix() {
      return this.restMatrix;
   }

   public SceneInstance scene() {
      return this.scene;
   }

   public Matrix4f jointBase(Matrix4f dest) {
      Transform transform = this.definition.transform();
      Vector3fc pos = transform.pos();
      dest.identity().translate(pos.x(), pos.y(), pos.z());
      this.rotateBy(dest, transform.rotation());
      Vector3fc base = transform.scale();
      Vector3fc extra = this.scale.value();
      dest.scale(base.x() * extra.x(), base.y() * extra.y(), base.z() * extra.z());
      if (this.parent != null) {
         this.parent.matrix.mul(dest, dest);
      }

      return dest;
   }

   public Matrix4f pickMatrix() {
      return this.pickMatrix;
   }

   public void setControlTarget(float fraction) {
      if (this.controlTarget != fraction) {
         this.stir();
      }

      this.controlTarget = fraction;
      if (!this.controlSnapped) {
         this.controlFraction = fraction;
         this.controlSnapped = true;
      }
   }

   public void pulse() {
      this.controlFraction = 1.0F;
   }

   public Vector3f homePosition() {
      Matrix4f home = new Matrix4f();
      this.computeLocal(home, false, false, false);
      if (this.parent != null) {
         this.parent.matrix.mul(home, home);
      }

      return home.getTranslation(new Vector3f());
   }

   public void grab(Vector3fc target) {
      if (this.carry == null) {
         this.carry = new Spring(0.05F);
         this.carry.snap(this.homePosition());
      }

      this.carry.setHalfLife(0.05F);
      this.carryTarget.set(target);
      this.held = true;
      this.returning = false;
      this.stir();
   }

   public void carryTo(Vector3fc target) {
      this.carryTarget.set(target);
      this.stir();
   }

   public void grabByHand(Vector3fc target) {
      this.leftTurn = null;
      this.grab(target);
      this.carry.setHalfLife(0.012F);
      if (this.handTurn == null) {
         this.handTurn = new Quaternionf();
      }
   }

   public void leaveAt(Vector3fc place) {
      if (this.carry != null) {
         this.held = false;
         this.returning = false;
         this.carry.setHalfLife(0.07F);
         this.carryTarget.set(place);
         this.leftTurn = null;
         if (this.handTurn != null && this.handTurn.transform(new Vector3f(0.0F, 1.0F, 0.0F)).y > 0.9F) {
            Vector3f ahead = this.handTurn.transform(new Vector3f(0.0F, 0.0F, 1.0F));
            this.leftTurn = new Quaternionf().rotationY((float)Math.atan2(ahead.x, ahead.z));
         }

         this.stir();
      }
   }

   public Quaternionf handTurn() {
      return this.handTurn == null ? new Quaternionf() : new Quaternionf(this.handTurn);
   }

   public void standAt(Vector3fc place, Quaternionfc turn) {
      this.standAt(place, turn, 1.0F);
   }

   public void standAt(Vector3fc place, Quaternionfc turn, float size) {
      this.standSize = size;
      if (this.carry == null) {
         this.carry = new Spring(0.05F);
         this.carry.snap(place);
      }

      this.carry.setHalfLife(0.07F);
      this.carryTarget.set(place);
      this.held = false;
      this.returning = false;
      this.leftTurn = null;
      this.handTurn = new Quaternionf(turn).mul(Transform.toQuaternion(this.definition.transform().rotation(), new Quaternionf()).invert());
      this.stir();
   }

   public Quaternionf standTurn() {
      return this.handTurn().mul(Transform.toQuaternion(this.definition.transform().rotation(), new Quaternionf()));
   }

   public float standSize() {
      return this.standSize;
   }

   public void leaveAsIs() {
      if (this.carry != null) {
         this.held = false;
         this.returning = false;
         this.leftTurn = null;
         this.carryTarget.set(this.carry.value());
         this.stir();
      }
   }

   public boolean isByHand() {
      return this.handTurn != null;
   }

   public boolean isLeftOut() {
      return this.carry != null && !this.held && !this.returning && this.handTurn != null;
   }

   public void goHome() {
      if (this.carry != null && !this.held) {
         this.carry.setHalfLife(0.12F);
         this.returning = true;
         this.stir();
      }
   }

   @Override
   public void setPointedAt(boolean value) {
      this.pointedAt = value;
   }

   public boolean isPointedAt() {
      return this.pointedAt;
   }

   public void setHandTurn(Quaternionfc turn) {
      if (this.handTurn != null) {
         this.handTurn.set(turn);
         this.stir();
      }
   }

   public void release(boolean stay) {
      this.held = false;
      this.handTurn = null;
      if (this.carry != null) {
         if (stay) {
            Vector3f home = this.homePosition();
            Vector3f at = new Vector3f(this.carry.value());
            this.offset.start(this.offset.value().x() + at.x - home.x, this.offset.value().y() + at.y - home.y, this.offset.value().z() + at.z - home.z, 0.0F);
            this.offset.start(this.offset.value().x(), this.offset.value().y() - (at.y - home.y), this.offset.value().z(), 0.12F);
            this.carry = null;
            this.stir();
            this.lean.zero();
         } else {
            this.carry.setHalfLife(0.09F);
            this.returning = true;
            this.stir();
         }
      }
   }

   public void showRemoteCarry(Vector3fc position) {
      if (position == null) {
         if (this.carry != null && !this.held) {
            this.carry.setHalfLife(0.09F);
            this.returning = true;
            this.stir();
         }
      } else {
         if (this.carry == null) {
            this.carry = new Spring(0.08F);
            this.carry.snap(this.homePosition());
         }

         this.carry.setHalfLife(0.08F);
         this.carryTarget.set(position);
         this.returning = false;
         this.stir();
      }
   }

   public Vector3fc lean() {
      return this.lean;
   }

   public Vector3fc carryPosition() {
      return (Vector3fc)(this.carry != null ? this.carry.value() : this.homePosition());
   }

   boolean isAtRest() {
      if (!this.isVisible()) {
         return true;
      }

      if (this.flareLeft > 0.0F
         || this.isEmitting()
         || this.liquid != null
         || this.carry != null
         || this.returning
         || Math.abs(this.hoverAmount - (this.hovered ? 1.0F : 0.0F)) > 0.001F) {
         return false;
      }

      if (this.placed != null) {
         return this.placed.isAtRest();
      }

      if (!this.offset.isRunning()
         && !this.rotation.isRunning()
         && !this.scale.isRunning()
         && !(this.shakeLeft > 0.0F)
         && this.spinSpeed.x == 0.0F
         && this.spinSpeed.y == 0.0F
         && this.spinSpeed.z == 0.0F
         && !(Math.abs(this.tilt - this.tiltWanted) > 0.001F)
         && !(Math.abs(this.turn - this.turnWanted) > 0.001F)) {
         if (this.definition.control().isPresent()) {
            boolean button = this.definition.control().get().type() == ControlBinding.Type.BUTTON;
            if (Math.abs(this.controlFraction - (button ? 0.0F : this.controlTarget)) > 0.001F) {
               return false;
            }
         }

         for (NodeInstance child : this.children) {
            if (!child.isAtRest()) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private void stir() {
      if (this.isVisible()) {
         this.scene.stir();
      }
   }

   void update(float dt) {
      if (this.flareLeft > 0.0F) {
         this.flareLeft = Math.max(0.0F, this.flareLeft - dt);
      }

      if (this.emitLeft > 0.0F) {
         this.emitLeft = Math.max(0.0F, this.emitLeft - dt);
      }

      if (this.placed != null) {
         this.hoverAmount = Easing.approach(this.hoverAmount, this.hovered ? 1.0F : 0.0F, 0.06F, dt);
         this.placed.update(dt, this.hoverAmount, this.matrix, this.pickMatrix);
      } else {
         this.offset.update(dt);
         this.rotation.update(dt);
         this.scale.update(dt);
         if (this.spinSpeed.x != 0.0F || this.spinSpeed.y != 0.0F || this.spinSpeed.z != 0.0F) {
            this.spinAngle.add(this.spinSpeed.x * dt, this.spinSpeed.y * dt, this.spinSpeed.z * dt);
            this.spinAngle.set(this.spinAngle.x % 360.0F, this.spinAngle.y % 360.0F, this.spinAngle.z % 360.0F);
         }

         if (this.shakeLeft > 0.0F) {
            this.shakeLeft = Math.max(0.0F, this.shakeLeft - dt);
            float amount = this.shakeAmplitude * this.shakeLeft / this.shakeTime;
            this.shakeOffset
               .set(((float)Math.random() * 2.0F - 1.0F) * amount, ((float)Math.random() * 2.0F - 1.0F) * amount, ((float)Math.random() * 2.0F - 1.0F) * amount);
         } else {
            this.shakeOffset.zero();
         }

         this.hoverAmount = Easing.approach(this.hoverAmount, this.hovered ? 1.0F : 0.0F, 0.06F, dt);
         boolean button = this.definition.control().map(c -> c.type() == ControlBinding.Type.BUTTON).orElse(false);
         float smoothing = this.definition.control().map(ControlBinding::smoothing).orElse(0.05F);
         this.controlFraction = Easing.approach(this.controlFraction, button ? 0.0F : this.controlTarget, button ? 0.08F : smoothing, dt);
         if (this.carry != null) {
            Vector3fc target = this.returning ? this.homePosition() : this.carryTarget;
            Vector3fc position = this.carry.update(target, dt);
            float sway = this.definition.grabbable().map(g -> g.sway()).orElse(1.0F);
            Vector3fc velocity = this.carry.velocity();
            if (this.handTurn != null) {
               sway = 0.0F;
            }

            float leanX = Math.max(-25.0F, Math.min(25.0F, -velocity.z() * 0.35F * sway));
            float leanZ = Math.max(-25.0F, Math.min(25.0F, velocity.x() * 0.35F * sway));
            this.lean.set(Easing.approach(this.lean.x, leanX, 0.05F, dt), 0.0F, Easing.approach(this.lean.z, leanZ, 0.05F, dt));
            if (!this.held && !this.returning && this.handTurn != null && this.leftTurn != null) {
               this.handTurn.slerp(this.leftTurn, 1.0F - (float)Math.exp(-dt * 14.0F));
            }

            if (this.returning && this.handTurn != null) {
               this.handTurn.slerp(UPRIGHT, 1.0F - (float)Math.exp(-dt * 9.0F));
            }

            if (this.returning && position.distanceSquared(target) < 0.0025F && this.carry.velocity().lengthSquared() < 0.01F) {
               this.carry = null;
               this.returning = false;
               this.handTurn = null;
               this.lean.zero();
            }
         }

         this.tilt = Easing.approach(this.tilt, this.tiltWanted, 0.05F, dt);
         this.turn = Easing.approach(this.turn, this.turnWanted, 0.1F, dt);
         if (this.carry != null) {
            Vector3fc position = this.carry.value();
            Transform transform = this.definition.transform();
            if (this.handTurn != null) {
               this.matrix.identity().translate(position.x(), position.y(), position.z());
               this.matrix.rotate(this.handTurn);
               this.matrix.rotate(Transform.toQuaternion(transform.rotation(), this.scratchRotation));
            } else {
               this.matrix.identity().translate(position.x() + this.shakeOffset.x, position.y() + this.shakeOffset.y, position.z() + this.shakeOffset.z);
               this.matrix.rotate(Transform.toQuaternion(this.rotation.value(), this.scratchRotation));
               if (this.tilt > 0.01F) {
                  this.matrix.rotate((float)Math.toRadians(this.tilt), this.tiltAxis.x, this.tiltAxis.y, this.tiltAxis.z);
               }

               this.matrix.rotate(this.scratchRotation.rotationXYZ((float)Math.toRadians(this.lean.x), 0.0F, (float)Math.toRadians(this.lean.z)));
               this.matrix.rotate(Transform.toQuaternion(transform.rotation(), this.scratchRotation));
               if (Math.abs(this.turn) > 0.01F) {
                  this.matrix.rotateY((float)Math.toRadians(this.turn));
               }

               this.matrix.rotate(Transform.toQuaternion(this.spinAngle, this.scratchRotation));
            }

            Vector3fc base = transform.scale();
            Vector3fc extra = this.scale.value();
            float size = this.handTurn != null ? this.standSize : 1.0F;
            this.matrix.scale(base.x() * extra.x() * size, base.y() * extra.y() * size, base.z() * extra.z() * size);
         } else {
            this.computeLocal(this.matrix, true, true, true);
            this.computeLocal(this.pickMatrix, true, true, false);
            if (this.parent != null) {
               this.parent.matrix.mul(this.matrix, this.matrix);
               this.parent.pickMatrix.mul(this.pickMatrix, this.pickMatrix);
            }
         }

         if (this.carry != null) {
            this.pickMatrix.set(this.matrix);
         }

         if (this.definition.control().isPresent()) {
            this.computeLocal(this.restMatrix, true, false, true);
            if (this.parent != null) {
               this.parent.matrix.mul(this.restMatrix, this.restMatrix);
            }
         }

         if (this.liquid != null) {
            this.updateLiquid(dt);
         }

         for (NodeInstance child : this.children) {
            child.update(dt);
         }
      }
   }

   private void updateLiquid(float dt) {
      TankBinding binding = this.definition.tank().get();
      if (this.shownLiquid != null) {
         this.liquid.update(dt, this.matrix, binding.inner(), this.shownLiquid, this.shownFraction, this.agitation);
         if (this.floating != null) {
            this.floating.setHeld(this.liquid.thickness());
            this.floating.update(dt);
         }
      } else {
         TankSpec spec = this.scene.station().type().schema().tanks().get(binding.tank());
         if (spec != null) {
            this.liquid.update(dt, this.matrix, binding.inner(), this.scene.station().state().getTank(binding.tank()), spec.capacity(), this.agitation);
            if (this.floating != null) {
               this.floating.setHeld(this.liquid.thickness());
               this.floating.update(dt);
            }
         }
      }
   }

   private void computeLocal(Matrix4f dest, boolean live, boolean control, boolean lift) {
      Transform transform = this.definition.transform();
      Vector3fc pos = transform.pos();
      Vector3fc move = this.offset.value();
      dest.identity().translate(pos.x() + move.x(), pos.y() + move.y(), pos.z() + move.z());
      if (live) {
         dest.translate(this.shakeOffset);
      }

      if (live && lift && this.hoverAmount > 0.001F && this.definition.isInteractive() && this.definition.control().isEmpty()) {
         dest.translate(0.0F, 0.6F * this.hoverAmount, 0.0F);
      }

      this.rotateBy(dest, transform.rotation());
      this.rotateBy(dest, this.rotation.value());
      if (live) {
         this.rotateBy(dest, this.spinAngle);
      }

      Vector3fc base = transform.scale();
      Vector3fc extra = this.scale.value();
      dest.scale(base.x() * extra.x(), base.y() * extra.y(), base.z() * extra.z());
      if (live && control) {
         this.definition.control().ifPresent(binding -> this.applyControl(dest, binding));
      }
   }

   private void rotateBy(Matrix4f dest, Vector3fc degrees) {
      if (degrees.x() != 0.0F || degrees.y() != 0.0F || degrees.z() != 0.0F) {
         dest.rotate(Transform.toQuaternion(degrees, this.scratchRotation));
      }
   }

   private void applyControl(Matrix4f dest, ControlBinding control) {
      float movement = control.movement(this.controlFraction);
      Vector3fc axis = control.axis();
      if (control.type().rotates()) {
         Vector3fc pivot = control.pivot();
         dest.translate(pivot.x(), pivot.y(), pivot.z());
         dest.rotate((float)Math.toRadians(movement), axis.x(), axis.y(), axis.z());
         dest.translate(-pivot.x(), -pivot.y(), -pivot.z());
      } else {
         dest.translate(axis.x() * movement, axis.y() * movement, axis.z() * movement);
      }
   }

   @Override
   public String toString() {
      return "Node[" + this.definition.id() + "]";
   }
}
