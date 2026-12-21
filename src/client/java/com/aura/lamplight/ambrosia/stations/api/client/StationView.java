package com.aura.lamplight.ambrosia.stations.api.client;

import com.aura.lamplight.ambrosia.stations.api.scene.fx.EffectStep;
import com.aura.lamplight.ambrosia.stations.api.state.StationState;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusScreen;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public interface StationView {
   StationType type();

   Level level();

   BlockPos pos();

   Direction facing();

   default float turn() {
      return 0.0F;
   }

   default Optional<InteractionHand> heldHand() {
      return Optional.empty();
   }

   default ItemStack heldStack() {
      return ItemStack.EMPTY;
   }

   default Optional<Entity> entity() {
      return Optional.empty();
   }

   StationState state();

   boolean isFocused();

   boolean isInUse();

   default boolean isBlockHidden() {
      return this.isInUse();
   }

   Optional<String> seat();

   float age();

   Optional<NodeView> node(String var1);

   Vec3 toWorld(float var1, float var2, float var3);

   void sendAction(String var1, CompoundTag var2);

   @Experimental
   default void shareEffect(Identifier effect, String node, CompoundTag data) {
   }

   default boolean playEntityGesture(String gesture) {
      return false;
   }

   default void stopEntityGesture() {
   }

   default Optional<String> entityGesture() {
      return Optional.empty();
   }

   default void playEntityStep(EffectStep step) {
   }

   default boolean useEntity(Predicate<ItemStack> stack) {
      return false;
   }

   default boolean isShiftDown() {
      return FocusScreen.shiftDown();
   }

   void spawnParticles(Identifier var1, String var2, int var3, int var4);

   void spawnParticles(Identifier var1, Vector3fc var2, Vector3fc var3, float var4, int var5, int var6);

   void spawnInLiquid(Identifier var1, String var2, int var3, int var4, Vector3fc var5);

   void spawnOnLiquid(Identifier var1, String var2, int var3, int var4, Vector3fc var5);

   void spawnAtLiquidEdge(Identifier var1, String var2, int var3, int var4, float var5);

   default void pourStream(String key, Vector3fc from, Vector3fc to, int color, float flow, String liquidNode) {
   }

   Optional<Vector3f> cursorOn(float var1);

   Optional<Vector3f> screenOn(float var1, float var2, float var3);

   Optional<Vector3f> pointerOn(String var1, float var2);

   void setInventoryOpen(boolean var1);

   boolean isInventoryOpen();

   void setInventoryFilter(Predicate<ItemStack> var1);

   default void setSurfaceTransform(int surface, Matrix4fc transform) {
   }

   default void setPlacingVisible(boolean visible) {
   }

   default void setPlacingReachable(boolean reachable) {
   }

   default void setSurfaceVisible(int surface, boolean visible) {
   }

   default boolean hasRoomFor(ItemStack stack) {
      return false;
   }

   void setCarriedHidden(boolean var1);

   void holdStroke();

   boolean openedByUse();

   void takeFromInventory(int var1);

   void putAwayCarried();

   boolean glance(String var1);

   void glanceBack();

   Optional<String> currentGlance();

   default void moveCamera(float x, float y, float z) {
   }

   default void mirrorCamera(float plane) {
   }

   default void setLift(float pixels) {
   }

   default float lift() {
      return 0.0F;
   }

   default float cameraMirror() {
      return Float.NaN;
   }

   default Vector3fc cameraMove() {
      return new Vector3f();
   }

   void showCaption(Component var1, float var2);

   void showOverlay(ScreenOverlay var1);

   void loopSound(String var1, SoundEvent var2, float var3, float var4);

   void playSound(SoundEvent var1, String var2, float var3, float var4);

   default MenuAccess menu() {
      return null;
   }

   default boolean playGesture(String gesture) {
      return false;
   }

   default void stopGesture() {
   }

   default boolean holdNode(String node) {
      return false;
   }

   default void releaseNode() {
   }

   default void setHandItem(ItemStack tool) {
   }

   default boolean setReading(boolean reading) {
      return false;
   }

   default void pulseHand(float seconds, float strength) {
   }

   default void feelHand(HandFeel feel, float share) {
   }

   default void feelHand(InteractionHand hand, HandFeel feel, float share) {
   }

   default Optional<TrackedHand> trackedHand() {
      return Optional.empty();
   }

   default Optional<TrackedHand> trackedHand(InteractionHand hand) {
      return Optional.empty();
   }

   default boolean isHeldByHand(String node) {
      return false;
   }

   default ItemStack inFist(InteractionHand hand) {
      return ItemStack.EMPTY;
   }

   default void hideInFist(InteractionHand hand) {
   }

   default int layFromHand(InteractionHand hand, String node, int count) {
      return 0;
   }

   default void takeIntoHand(InteractionHand hand, ItemStack stack) {
   }

   default boolean isPointerHeld() {
      return false;
   }
}
