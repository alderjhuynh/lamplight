package com.aura.lamplight.picturesque.rain.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import com.aura.lamplight.picturesque.rain.ParticleRain;
import com.aura.lamplight.picturesque.rain.VersionUtil;

public class RainShieldCompat {
   private static MethodHandle cancelRain;

   public static boolean cancelRain(Level level, BlockPos pos) {
      if (cancelRain != null) {
         try {
            return (boolean)cancelRain.invoke((Level)level, (BlockPos)pos);
         } catch (Throwable throwable) {
            ParticleRain.LOGGER.error("Rain Shield compat failed", throwable);
            cancelRain = null;
         }
      }

      return false;
   }

   static {
      if (VersionUtil.isModLoaded("rainshield")) {
         try {
            cancelRain = MethodHandles.lookup()
               .findStatic(
                  Class.forName("com.mrbysco.rainshield.util.RainShieldData"), "cancelRain", MethodType.methodType(boolean.class, Level.class, BlockPos.class)
               );
         } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException e) {
            ParticleRain.LOGGER.error("Could not load Rain Shield compat", e);
         }
      }
   }
}
