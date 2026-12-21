package com.aura.lamplight.ambrosia.stations.impl.client.render;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;

public final class ShaderShadows {
   private static final MethodHandle RENDERING_SHADOW_PASS = find("isRenderingShadowPass");
   private static final MethodHandle PACK_IN_USE = find("isShaderPackInUse");

   private ShaderShadows() {
   }

   static boolean drawing() {
      return ask(RENDERING_SHADOW_PASS);
   }

   static boolean packInUse() {
      return ask(PACK_IN_USE);
   }

   public static boolean isDrawing() {
      return drawing();
   }

   public static boolean isPackInUse() {
      return packInUse();
   }

   private static boolean ask(MethodHandle question) {
      if (question == null) {
         return false;
      }

      try {
         return (boolean)question.invoke();
      } catch (Throwable e) {
         return false;
      }
   }

   private static MethodHandle find(String name) {
      try {
         Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", false, ShaderShadows.class.getClassLoader());
         Lookup lookup = MethodHandles.publicLookup();
         MethodHandle instance = lookup.findStatic(api, "getInstance", MethodType.methodType(api));
         MethodHandle shadowPass = lookup.findVirtual(api, name, MethodType.methodType(boolean.class));
         return MethodHandles.foldArguments(shadowPass, instance);
      } catch (ReflectiveOperationException | LinkageError e) {
         return null;
      }
   }
}
