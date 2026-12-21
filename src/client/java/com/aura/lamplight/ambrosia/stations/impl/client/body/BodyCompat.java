package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.player.AbstractClientPlayer;

public final class BodyCompat {
   private static boolean looked;
   private static Method managerOf;
   private static Method isActive;
   private static Method giveManager;
   private static Constructor<?> newManager;
   private static final Map<AbstractClientPlayer, Object> SILENT = new WeakHashMap<>();

   private BodyCompat() {
   }

   private static void look() {
      if (!looked) {
         looked = true;
         findLibrary();
      }
   }

   static boolean yields(AbstractClientPlayer player) {
      return playsAnimation(player) && giveManager == null || OtherAnimations.takesFromStation(player);
   }

   public static boolean playsAnimation(AbstractClientPlayer player) {
      look();
      if (managerOf != null && managerOf.getDeclaringClass().isInstance(player)) {
         try {
            Object manager = managerOf.invoke(player);
            return manager != null && (Boolean)isActive.invoke(manager);
         } catch (ReflectiveOperationException | RuntimeException e) {
            StationsMod.LOGGER.warn("Could not ask Player Animation Library about a player's animation; it is not asked again", e);
            managerOf = null;
            return false;
         }
      } else {
         return false;
      }
   }

   static void keepOut(AbstractClientPlayer player, Object state, float theirs) {
      look();
      if (giveManager != null && !(theirs >= 0.999F) && giveManager.getDeclaringClass().isInstance(state)) {
         try {
            Object silent = SILENT.get(player);
            if (silent == null) {
               silent = newManager.newInstance(player);
               SILENT.put(player, silent);
            }

            giveManager.invoke(state, silent);
         } catch (ReflectiveOperationException | RuntimeException e) {
            StationsMod.LOGGER.warn("Could not keep Player Animation Library's animations out of a station's model; the model steps back for them instead", e);
            giveManager = null;
         }
      }
   }

   private static void findLibrary() {
      ClassLoader loader = BodyCompat.class.getClassLoader();

      try {
         Method manager = Class.forName("com.zigythebird.playeranim.accessors.IAnimatedAvatar", false, loader).getMethod("playerAnimLib$getAnimManager");
         isActive = manager.getReturnType().getMethod("isActive");
         managerOf = manager;
      } catch (ClassNotFoundException | LinkageError e) {
         managerOf = null;
         return;
      } catch (ReflectiveOperationException | RuntimeException e) {
         StationsMod.LOGGER.warn("Player Animation Library is here but not as expected: its animations and the stations' may mix", e);
         managerOf = null;
         return;
      }

      try {
         Class<?> managerType = managerOf.getReturnType();
         Constructor<?> found = null;

         for (Constructor<?> constructor : managerType.getConstructors()) {
            Class<?>[] taken = constructor.getParameterTypes();
            if (taken.length == 1 && taken[0].isAssignableFrom(AbstractClientPlayer.class)) {
               found = constructor;
               break;
            }
         }

         if (found == null) {
            throw new NoSuchMethodException("no " + managerType.getName() + " made from a player");
         }

         Method give = Class.forName("com.zigythebird.playeranim.accessors.IAvatarAnimationState", false, loader)
            .getMethod("playerAnimLib$setAnimManager", managerType);
         newManager = found;
         giveManager = give;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         StationsMod.LOGGER.warn("Player Animation Library's animations cannot be kept out of a station's model here: the model steps back while one plays", e);
         giveManager = null;
      }
   }
}
