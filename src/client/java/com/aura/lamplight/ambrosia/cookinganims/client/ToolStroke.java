package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.cookinganims.Clamp;
import com.aura.lamplight.ambrosia.cookinganims.FarmersDelightContent;
import com.aura.lamplight.ambrosia.cookinganims.RecipeParts;
import com.aura.lamplight.ambrosia.cookinganims.station.Cutting;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.aura.lamplight.ambrosia.cookinganims.delight.CuttingBoardRecipe;

enum ToolStroke {
   CUT(null, 0.0F, 0.0F),
   CHOP(ToolStroke.Icon.AXE, 0.19F, 0.42F),
   STRIP(ToolStroke.Icon.AXE, 0.27F, 0.42F),
   SPLIT(ToolStroke.Icon.AXE, 0.28F, 0.62F),
   SMASH(ToolStroke.Icon.PICKAXE, 0.19F, 0.4F),
   DIG(ToolStroke.Icon.SHOVEL, 0.17F, 0.38F),
   PRY(ToolStroke.Icon.HOE, 0.2F, 0.4F),
   SNIP(ToolStroke.Icon.SHEARS, 0.36F, 0.46F);

   static final float SCALE = 0.45F;
   static final int SNIPS = 3;
   static final float SNIP_START = 0.06F;
   static final float SNIP_TIME = 0.1F;
   final ToolStroke.Icon icon;
   final float impact;
   final float length;
   private static final Vector3f FACE = new Vector3f(0.0F, 0.0F, 1.0F);

   ToolStroke(ToolStroke.Icon icon, float impact, float length) {
      this.icon = icon;
      this.impact = impact;
      this.length = length;
   }

   static ToolStroke of(CuttingBoardRecipe recipe) {
      Ingredient tool = Cutting.tool(recipe);
      ItemStack knife = new ItemStack((ItemLike)BuiltInRegistries.ITEM.getValue(FarmersDelightContent.id("iron_knife")));
      ItemStack[] tools = RecipeParts.items(tool);
      if (tools.length != 0 && !tool.test(knife)) {
         for (ItemStack stack : tools) {
            if (stack.is(ItemTags.AXES)) {
               return strips(recipe) ? STRIP : CHOP;
            }

            if (stack.is(ItemTags.PICKAXES)) {
               return SMASH;
            }

            if (stack.is(ItemTags.SHOVELS)) {
               return DIG;
            }

            if (stack.is(ItemTags.HOES)) {
               return PRY;
            }

            if (stack.getItem() instanceof ShearsItem) {
               return SNIP;
            }
         }

         return CUT;
      } else {
         return CUT;
      }
   }

   static ToolStroke of(Level level, ItemStack worked, ItemStack tool, Identifier chosen) {
      if (worked.isEmpty()) {
         return CUT;
      }

      List<CuttingBoardRecipe> found = Cutting.recipesFor(level, worked, chosen);
      Optional<CuttingBoardRecipe> recipe = Cutting.findWith(found, tool);
      if (recipe.isEmpty()) {
         recipe = found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
      }

      return recipe.<ToolStroke>map(ToolStroke::of).orElse(CUT);
   }

   private static boolean strips(CuttingBoardRecipe recipe) {
      return RecipeParts.results(recipe).stream().anyMatch(result -> BuiltInRegistries.ITEM.getKey(result.getItem()).getPath().startsWith("stripped_"));
   }

   ToolStroke.Pose pose(Vector3f target, float age, float snipFrom, float snipTo) {
      return switch (this) {
         case CUT -> new ToolStroke.Pose(target, new Quaternionf());
         case CHOP -> this.chop(target, age);
         case STRIP -> this.strip(target, age);
         case SPLIT -> this.split(target, age);
         case SMASH -> this.smash(target, age);
         case DIG -> this.dig(target, age);
         case PRY -> this.pry(target, age);
         case SNIP -> this.snip(target, age, snipFrom, snipTo);
      };
   }

   private ToolStroke.Pose chop(Vector3f target, float age) {
      Vector3f handle = dir(-0.8F, 0.7F, -0.55F);
      Vector3f edge = dir(0.0F, -1.0F, 0.0F);
      float raise = Float.isNaN(age) ? 0.3F : this.raise(age, 0.3F, 0.95F, 0.13F, 0.24F);
      return this.held(target, handle, plane(handle, edge), edge, raise, 0.0F, new Vector3f());
   }

   private ToolStroke.Pose split(Vector3f target, float age) {
      Vector3f handle = dir(-0.6F, 0.8F, -0.05F);
      Vector3f edge = dir(0.0F, -1.0F, 0.0F);
      float raise = Float.isNaN(age) ? 0.35F : this.raise(age, 0.35F, 1.45F, 0.17F, 0.4F);
      return this.held(target, handle, plane(handle, edge), edge, raise, 0.0F, new Vector3f());
   }

   private ToolStroke.Pose smash(Vector3f target, float age) {
      Vector3f handle = dir(-0.75F, 0.75F, -0.6F);
      Vector3f point = dir(0.3F, -1.0F, 0.2F);
      float raise = Float.isNaN(age) ? 0.3F : this.raise(age, 0.3F, 1.05F, 0.14F, 0.22F);
      return this.held(target, handle, plane(handle, point), point, raise, 0.0F, new Vector3f());
   }

   private ToolStroke.Pose strip(Vector3f target, float age) {
      Vector3f handle = dir(-1.0F, 0.6F, 0.0F);
      Vector3f edge = dir(0.0F, -1.0F, 0.0F);
      float travel = target.y - 1.6F;
      float y = 1.0F;
      if (!Float.isNaN(age)) {
         if (age < 0.07F) {
            y = Mth.lerp(ease(age / 0.07F), 1.0F, 0.0F);
         } else if (age < this.impact) {
            y = -travel * ease((age - 0.07F) / (this.impact - 0.07F));
         } else {
            y = Mth.lerp(ease((age - this.impact) / (this.length - this.impact)), -travel, 1.0F);
         }
      }

      return this.held(target, handle, plane(handle, edge), edge, 0.0F, 0.0F, new Vector3f(0.0F, y, 0.0F));
   }

   private ToolStroke.Pose dig(Vector3f target, float age) {
      Vector3f handle = dir(-0.8F, 0.7F, -0.5F);
      Vector3f blade = new Vector3f(handle).negate();
      Vector3f side = new Vector3f(handle).cross(0.0F, 1.0F, 0.0F).normalize();
      float in = -1.5F;
      float lever = 0.0F;
      if (!Float.isNaN(age)) {
         if (age < 0.1F) {
            in = Mth.lerp(ease(age / 0.1F), -1.5F, 2.0F);
         } else if (age < 0.22F) {
            in = 2.0F;
            lever = 0.5F * ease((age - 0.1F) / 0.12F);
         } else {
            float t = ease((age - 0.22F) / (this.length - 0.22F));
            in = Mth.lerp(t, 2.0F, -1.5F);
            lever = 0.5F * (1.0F - t);
         }
      }

      return this.held(new Vector3f(blade).mul(in).add(target), handle, side, blade, 0.0F, lever, new Vector3f());
   }

   private ToolStroke.Pose pry(Vector3f target, float age) {
      Vector3f handle = dir(-1.0F, 0.8F, -0.3F);
      Vector3f blade = dir(0.0F, -1.0F, 0.0F);
      float raise = 0.35F;
      float lever = 0.0F;
      Vector3f offset = new Vector3f();
      if (!Float.isNaN(age)) {
         if (age < 0.08F) {
            raise = Mth.lerp(ease(age / 0.08F), 0.35F, 0.0F);
         } else if (age < 0.24F) {
            float t = ease((age - 0.08F) / 0.16F);
            raise = 0.0F;
            lever = 0.45F * t;
            offset.set(0.0F, 0.5F * t, -0.4F * t);
         } else {
            float t = ease((age - 0.24F) / (this.length - 0.24F));
            raise = 0.35F * t;
            lever = 0.45F * (1.0F - t);
            offset.set(0.0F, 0.5F * (1.0F - t), -0.4F * (1.0F - t));
         }
      }

      return this.held(target, handle, plane(handle, blade), blade, raise, lever, offset);
   }

   private ToolStroke.Pose snip(Vector3f target, float age, float from, float to) {
      float along = 0.0F;
      float bite = 0.0F;
      if (!Float.isNaN(age)) {
         if (age < 0.06F) {
            along = Mth.lerp(ease(age / 0.06F), 0.0F, from);
         } else if (age < this.impact) {
            float snips = (age - 0.06F) / 0.1F;
            int done = Math.min(2, (int)snips);
            float part = snips - done;
            along = Mth.lerp((done + ease(part)) / 3.0F, from, to);
            bite = Mth.sin(part * (float) Math.PI) * 0.3F;
         } else {
            along = Mth.lerp(ease((age - this.impact) / (this.length - this.impact)), to, 0.0F);
         }
      }

      Vector3f handle = dir(-1.0F, 0.15F, 0.0F);
      Vector3f flat = dir(0.0F, 1.0F, -0.35F);
      flat.sub(new Vector3f(handle).mul(handle.dot(flat))).normalize();
      Quaternionf rotation = this.hold(handle, flat, dir(1.0F, 0.0F, 0.0F));
      rotation = new Quaternionf().rotationAxis(bite, flat).mul(rotation);
      return new ToolStroke.Pose(new Vector3f(target).add(along, 0.25F, 0.0F), rotation);
   }

   private float raise(float age, float ready, float back, float raised, float hold) {
      if (age < raised) {
         return Mth.lerp(ease(age / raised), ready, back);
      } else if (age < this.impact) {
         float t = (age - raised) / (this.impact - raised);
         return Mth.lerp(t * t, back, 0.0F);
      } else {
         return age < hold ? 0.0F : Mth.lerp(ease((age - hold) / (this.length - hold)), 0.0F, ready);
      }
   }

   private ToolStroke.Pose held(Vector3f target, Vector3f handle, Vector3f plane, Vector3f facing, float raise, float lever, Vector3f offset) {
      Quaternionf rotation = this.hold(handle, plane, facing);
      Vector3f grip = new Vector3f(handle).mul(this.icon.reach()).add(target);
      Vector3f arm = new Vector3f(target).sub(grip);
      Quaternionf swung = turn(plane, arm, raise, true);
      Vector3f reached = swung.transform(new Vector3f(arm));
      Vector3f point = new Vector3f(reached).add(grip);
      Quaternionf levered = turn(plane, reached.negate(), lever, false);
      rotation = levered.mul(swung, new Quaternionf()).mul(rotation);
      return new ToolStroke.Pose(point.add(offset), rotation);
   }

   private Quaternionf hold(Vector3f handle, Vector3f plane, Vector3f facing) {
      Vector3f toGrip = new Vector3f(this.icon.grip).sub(this.icon.point);
      Quaternionf rotation = orient(toGrip, FACE, handle, plane);
      if (rotation.transform(new Vector3f(this.icon.facing)).dot(facing) < 0.0F) {
         rotation = orient(toGrip, FACE, handle, new Vector3f(plane).negate());
      }

      return rotation;
   }

   private static Quaternionf turn(Vector3f axis, Vector3f arm, float angle, boolean up) {
      float rising = new Vector3f(axis).cross(arm).y;
      float sign = rising >= 0.0F == up ? 1.0F : -1.0F;
      return new Quaternionf().rotationAxis(sign * angle, axis);
   }

   private static Vector3f plane(Vector3f handle, Vector3f facing) {
      return new Vector3f(handle).cross(facing).normalize();
   }

   private static Vector3f dir(float x, float y, float z) {
      return new Vector3f(x, y, z).normalize();
   }

   private static Quaternionf orient(Vector3f a, Vector3f b, Vector3f toA, Vector3f toB) {
      Vector3f[] from = frame(a, b);
      Vector3f[] to = frame(toA, toB);
      Matrix3f fromMatrix = new Matrix3f(from[0], from[1], from[2]);
      Matrix3f toMatrix = new Matrix3f(to[0], to[1], to[2]);
      Matrix3f rotation = toMatrix.mul(fromMatrix.transpose());
      return new Quaternionf().setFromNormalized(rotation);
   }

   private static Vector3f[] frame(Vector3f a, Vector3f b) {
      Vector3f x = new Vector3f(a).normalize();
      Vector3f y = new Vector3f(b).sub(new Vector3f(x).mul(x.dot(b))).normalize();
      return new Vector3f[]{x, y, new Vector3f(x).cross(y)};
   }

   private static float ease(float t) {
      float c = Clamp.clamp(t, 0.0F, 1.0F);
      return c * c * (3.0F - 2.0F * c);
   }

   enum Icon {
      AXE(3.0F, 13.5F, 7.0F, 3.5F, -0.8F, -0.6F),
      PICKAXE(3.0F, 13.5F, 6.0F, 2.6F, -0.86F, -0.5F),
      SHOVEL(3.0F, 13.5F, 13.6F, 2.6F, 0.7F, -0.72F),
      HOE(3.0F, 13.5F, 7.2F, 1.8F, -0.91F, -0.41F),
      SHEARS(3.5F, 11.5F, 11.5F, 2.5F, 0.66F, -0.75F);

      final Vector3f grip;
      final Vector3f point;
      final Vector3f facing;

      Icon(float gripU, float gripV, float pointU, float pointV, float facingU, float facingV) {
         this.grip = node(gripU, gripV);
         this.point = node(pointU, pointV);
         this.facing = new Vector3f(-facingU, -facingV, 0.0F).normalize();
      }

      private static Vector3f node(float u, float v) {
         return new Vector3f(8.0F - u, 8.0F - v, 0.0F);
      }

      float reach() {
         return this.grip.distance(this.point) * 0.45F;
      }
   }

   record Pose(Vector3f point, Quaternionf rotation) {
      Vector3f nodePosition(ToolStroke.Icon icon) {
         Vector3f offset = this.rotation.transform(new Vector3f(icon.point)).mul(0.45F);
         return new Vector3f(this.point).sub(offset);
      }

      Vector3f degrees() {
         Vector3f angles = this.rotation.getEulerAnglesYXZ(new Vector3f());
         return angles.mul(180.0F / (float)Math.PI);
      }
   }
}
