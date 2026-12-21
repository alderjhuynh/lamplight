package com.aura.lamplight.ambrosia.stations.api.client.puppet;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class PuppetPose {
   public Vec3 feet = Vec3.ZERO;
   public float air;
   public float yaw;
   public Vec3 crown = Vec3.ZERO;
   public final PuppetPose.Part head = new PuppetPose.Part();
   public final PuppetPose.Part body = new PuppetPose.Part();
   public final PuppetPose.Part rightArm = new PuppetPose.Part();
   public final PuppetPose.Part leftArm = new PuppetPose.Part();
   public final PuppetPose.Part rightLeg = new PuppetPose.Part();
   public final PuppetPose.Part leftLeg = new PuppetPose.Part();
   public float tipForward;
   public float tipRight;
   public float tipAt = 12.0F;
   public float tall = 1.0F;
   public float wide = 1.0F;
   public ItemStack rightHand = ItemStack.EMPTY;
   public ItemStack leftHand = ItemStack.EMPTY;
   public float heldSize = 1.0F;
   public boolean gone;

   public static final class Part {
      public final Vector3f at = new Vector3f();
      public final Vector3f turn = new Vector3f();
      public float length = 1.0F;
   }
}
