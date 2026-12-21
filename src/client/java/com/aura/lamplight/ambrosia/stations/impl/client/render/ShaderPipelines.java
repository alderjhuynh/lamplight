package com.aura.lamplight.ambrosia.stations.impl.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;

final class ShaderPipelines {
   private static final String API = "net.irisshaders.iris.api.v0.IrisApi";
   private static final String PROGRAM = "net.irisshaders.iris.api.v0.IrisProgram";
   private static final MethodHandle ASSIGN = find();

   private ShaderPipelines() {
   }

   static void assign(RenderPipeline pipeline, String program) {
      if (ASSIGN != null) {
         try {
            Class<?> programs = Class.forName("net.irisshaders.iris.api.v0.IrisProgram", false, ShaderPipelines.class.getClassLoader());
            ASSIGN.invoke((RenderPipeline)pipeline, (Object)enumConstant(programs, program));
         } catch (Throwable var3) {
         }
      }
   }

   private static Object enumConstant(Class<?> type, String name) {
      return Enum.valueOf((Class<? extends Enum>) type.asSubclass(Enum.class), name);
   }

   private static MethodHandle find() {
      try {
         ClassLoader loader = ShaderPipelines.class.getClassLoader();
         Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi", false, loader);
         Class<?> program = Class.forName("net.irisshaders.iris.api.v0.IrisProgram", false, loader);
         Lookup lookup = MethodHandles.publicLookup();
         MethodHandle instance = lookup.findStatic(api, "getInstance", MethodType.methodType(api));
         MethodHandle assign = lookup.findVirtual(api, "assignPipeline", MethodType.methodType(void.class, RenderPipeline.class, program));
         return MethodHandles.foldArguments(assign, instance);
      } catch (ReflectiveOperationException | LinkageError e) {
         return null;
      }
   }
}
