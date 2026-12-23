package com.aura.lamplight.picturesque.rain.compat;

import java.lang.reflect.Method;
import com.aura.lamplight.picturesque.rain.VersionUtil;
import com.aura.lamplight.picturesque.rain.particle.render.BlendedParticleRenderType;
import com.mojang.blaze3d.pipeline.RenderPipeline;

public class IrisCompat {
   private static final String IRIS_API_CLASS = "net.irisshaders.iris.api.v0.IrisApi";
   private static final String IRIS_PROGRAM_CLASS = "net.irisshaders.iris.api.v0.IrisProgram";
   private static final boolean IRIS_LOADED = VersionUtil.isModLoaded("iris");

   public static boolean shadersEnabled() {
      if (!IRIS_LOADED) {
         return false;
      }

      try {
         Class<?> apiClass = Class.forName(IRIS_API_CLASS);
         Object api = apiClass.getMethod("getInstance").invoke(null);
         return (Boolean)apiClass.getMethod("isShaderPackInUse").invoke(api);
      } catch (Throwable t) {
         return false;
      }
   }

   public static boolean irisLoaded() {
      return IRIS_LOADED;
   }

   public static void registerRenderPipelines() {
      if (!IRIS_LOADED) {
         return;
      }

      try {
         Class<?> apiClass = Class.forName(IRIS_API_CLASS);
         Class<?> programClass = Class.forName(IRIS_PROGRAM_CLASS);
         Object api = apiClass.getMethod("getInstance").invoke(null);
         Object program = null;
         for (Object constant : programClass.getEnumConstants()) {
            if ("PARTICLES_TRANSLUCENT".equals(constant.toString())) {
               program = constant;
               break;
            }
         }
         if (program == null) {
            return;
         }

         Method assignPipeline = apiClass.getMethod("assignPipeline", RenderPipeline.class, programClass);
         assignPipeline.invoke(api, BlendedParticleRenderType.BLENDED_PARTICLE, program);
      } catch (Throwable ignored) {
         var logger = com.aura.lamplight.picturesque.rain.ParticleRain.LOGGER;
         if (logger != null) {
            logger.debug("Iris pipeline assignment unavailable", ignored);
         }
      }
   }
}
