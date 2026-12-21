package com.aura.lamplight.ambrosia.stations.api.client;

import com.google.gson.JsonObject;
import com.aura.lamplight.ambrosia.stations.api.scene.MassLook;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.api.scene.Visual;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public interface NodeView {
   String id();

   NodeDefinition definition();

   default JsonObject extra() {
      return this.definition().extra();
   }

   boolean isVisible();

   void setVisible(boolean var1);

   void moveTo(float var1, float var2, float var3, float var4);

   void hopTo(float var1, float var2, float var3, float var4, float var5);

   boolean isMoving();

   default Vector3f toScene(float x, float y, float z) {
      return new Vector3f(x, y, z);
   }

   void setEnabled(boolean var1);

   boolean isEnabled();

   void setOutlined(boolean var1);

   default void setOutlineSeenOnly(boolean seenOnly) {
   }

   default void setOnTop(boolean onTop) {
   }

   void rotateTo(float var1, float var2, float var3, float var4);

   void scaleTo(float var1, float var2);

   void spin(float var1, float var2, float var3);

   void shake(float var1, float var2);

   void setVisual(Visual var1);

   Optional<Visual> visual();

   void setTooltip(Component var1);

   default void setTooltipItem(ItemStack stack) {
   }

   default void setGhostItems(List<ItemStack> stacks) {
   }

   void setTint(int var1);

   void setEmitting(boolean var1);

   void setEmitRate(float var1);

   void setLiquidColor(int var1);

   void setAgitation(float var1);

   void leaveWake(float var1, float var2);

   void leaveWake(float var1, float var2, float var3, float var4);

   void setWakeLook(float var1, float var2);

   void setFloatingWake(float var1);

   void setEdgeBoil(float var1);

   void setMottle(float var1);

   void holdLevel(float var1, float var2);

   void setFoam(float var1, int var2);

   void showLiquid(Identifier var1, float var2);

   void ripple(float var1, float var2, float var3);

   void setFloating(List<Floater> var1, int var2);

   void setFloatingObstacles(float... var1);

   default void setFloatingClearance(float share) {
   }

   void setCurrent(float var1);

   default void setMass(MassLook look) {
   }

   default void setThickness(float amount) {
   }

   default void mound(float x, float z, float radius, float height) {
   }

   void setShape(MeshShape var1, Identifier var2);

   void setPainter(NodePainter var1);

   void setShape(MeshShape var1, Identifier var2, boolean var3);

   void setLight(int var1);

   Vec3 worldPosition();

   Matrix4fc sceneMatrix();

   default Vector3f scenePosition() {
      return this.sceneMatrix().transformPosition(new Vector3f());
   }

   boolean isHovered();

   boolean isHeld();

   default void setPointedAt(boolean value) {
   }
}
