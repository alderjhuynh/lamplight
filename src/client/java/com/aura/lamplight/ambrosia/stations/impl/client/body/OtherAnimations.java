package com.aura.lamplight.ambrosia.stations.impl.client.body;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.platform.Platform;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;

public final class OtherAnimations {
   private static final String[][] WHOLE = new String[][]{
      {"yes_steve_model", "Yes Steve Model", "MB"},
      {"mobends", "Mo' Bends", "MBS"},
      {"animation_overhaul", "Animation Overhaul", "MB"},
      {"touch_n_motion", "Touch'n Motion", "M"}
   };
   private static final String[] AMBIENT = new String[]{"seriousplayeranimations", "cpa"};
   private static final String[] EMF_PLAYER = new String[]{
      "optifine/cem/player.jem", "optifine/cem/player_slim.jem", "emf/cem/player.jem", "emf/cem/player_slim.jem"
   };
   private static final long EMF_RECHECK = 5000L;
   private static boolean looked;
   private static final List<String> wholeFound = new ArrayList<>();
   private static boolean wholeMotion;
   private static boolean wholeBed;
   private static boolean wholeStation;
   private static boolean ambient;
   private static boolean emf;
   private static long emfCheckedAt = Long.MIN_VALUE;
   private static boolean emfPlayer;
   private static Method parCoolOf;
   private static Method parCoolAnimates;
   private static Method quarkEmoteOf;
   private static Method quarkDone;
   private static Method watutStatuses;
   private static Method watutStatusOf;
   private static Method watutScreenOf;
   private static Field watutShows;
   private static Method realCameraActive;
   private static boolean punchy;
   private static final Map<String, Set<String>> asked = new ConcurrentHashMap<>();
   private static volatile List<String> askedFound = List.of();

   private OtherAnimations() {
   }

   public static boolean takesFromMotion(AbstractClientPlayer player) {
      look();
      return wholeMotion || !askedFound.isEmpty() || takesNow(player) || inScreen(player);
   }

   public static boolean takesFromBed(AbstractClientPlayer player) {
      look();
      return wholeBed || !askedFound.isEmpty() || takesNow(player);
   }

   static boolean takesFromStation(AbstractClientPlayer player) {
      look();
      return wholeStation || takesNow(player);
   }

   private static boolean takesNow(AbstractClientPlayer player) {
      return emfPlayerModel() || !ambient && BodyCompat.playsAnimation(player) || parCool(player) || quarkEmote(player);
   }

   public static boolean drawsOwnHands() {
      look();
      return punchy;
   }

   public static boolean movesOwnView() {
      look();
      if (realCameraActive == null) {
         return false;
      }

      try {
         return (Boolean)realCameraActive.invoke(null);
      } catch (ReflectiveOperationException | RuntimeException e) {
         StationsMod.LOGGER.warn("Could not ask Real Camera whether it is on; it is not asked again", e);
         realCameraActive = null;
         return false;
      }
   }

   public static void giveWayTo(String addon, Collection<String> modIds) {
      Set<String> ids = new LinkedHashSet<>();

      for (String id : modIds) {
         String trimmed = id.trim().toLowerCase(Locale.ROOT);
         if (!trimmed.isEmpty()) {
            ids.add(trimmed);
         }
      }

      asked.put(addon, ids);
      Set<String> found = new LinkedHashSet<>();
      asked.values().forEach(each -> each.stream().filter(Platform.INSTANCE::isModLoaded).forEach(found::add));
      askedFound = List.copyOf(found);
   }

   public static List<String> installed() {
      look();
      Set<String> names = new LinkedHashSet<>(wholeFound);
      if (!ambient) {
         add(names, "player_animation_library", "Player Animation Library");
      }

      add(names, "entity_model_features", "Entity Model Features");
      found(names, parCoolOf, "ParCool!");
      found(names, quarkEmoteOf, "Quark");
      found(names, watutStatuses, "What Are They Up To");
      found(names, realCameraActive, "Real Camera");
      if (punchy) {
         names.add("Punchy!");
      }

      names.addAll(askedFound);
      return List.copyOf(names);
   }

   private static void add(Set<String> names, String modId, String name) {
      if (Platform.INSTANCE.isModLoaded(modId)) {
         names.add(name);
      }
   }

   private static void found(Set<String> names, Object probe, String name) {
      if (probe != null) {
         names.add(name);
      }
   }

   private static void look() {
      if (!looked) {
         looked = true;

         for (String[] mod : WHOLE) {
            if (Platform.INSTANCE.isModLoaded(mod[0])) {
               wholeFound.add(mod[1]);
               wholeMotion = wholeMotion | mod[2].contains("M");
               wholeBed = wholeBed | mod[2].contains("B");
               wholeStation = wholeStation | mod[2].contains("S");
            }
         }

         for (String id : AMBIENT) {
            ambient = ambient | Platform.INSTANCE.isModLoaded(id);
         }

         emf = Platform.INSTANCE.isModLoaded("entity_model_features");
         ClassLoader loader = OtherAnimations.class.getClassLoader();

         try {
            Class<?> animation = Class.forName("com.alrex.parcool.common.capability.Animation", false, loader);
            parCoolOf = animation.getMethod("get", Player.class);
            parCoolAnimates = animation.getMethod("hasAnimator");
         } catch (ClassNotFoundException | LinkageError e) {
            parCoolOf = null;
         } catch (ReflectiveOperationException | RuntimeException e) {
            StationsMod.LOGGER.warn("ParCool! is here but not as expected: its actions and our motions may mix", e);
            parCoolOf = null;
         }

         try {
            Class<?> emotes = Class.forName("org.violetmoon.quark.content.tweaks.client.emote.EmoteHandler", false, loader);
            quarkEmoteOf = emotes.getMethod("getPlayerEmote", Player.class);
            quarkDone = quarkEmoteOf.getReturnType().getMethod("isDone");
         } catch (ClassNotFoundException | LinkageError e) {
            quarkEmoteOf = null;
         } catch (ReflectiveOperationException | RuntimeException e) {
            StationsMod.LOGGER.warn("Quark is here but its emotes not as expected: they and our motions may mix", e);
            quarkEmoteOf = null;
         }

         try {
            Class<?> watut = Class.forName("com.corosus.watut.WatutMod", false, loader);
            Method manager = watut.getMethod("getPlayerStatusManagerClient");
            watutStatusOf = manager.getReturnType().getMethod("getStatus", Player.class);
            watutScreenOf = watutStatusOf.getReturnType().getMethod("getPlayerGuiState");
            watutShows = Class.forName("com.corosus.watut.config.ConfigClient", false, loader).getField("showPlayerAnimations");
            watutStatuses = manager;
         } catch (ClassNotFoundException | LinkageError e) {
            watutStatuses = null;
         } catch (ReflectiveOperationException | RuntimeException e) {
            StationsMod.LOGGER.warn("What Are They Up To is here but not as expected: its poses and our motions may mix", e);
            watutStatuses = null;
         }

         try {
            realCameraActive = Class.forName("com.xtracr.realcamera.RealCameraCore", false, loader).getMethod("isActive");
         } catch (ClassNotFoundException | LinkageError e) {
            realCameraActive = null;
         } catch (ReflectiveOperationException | RuntimeException e) {
            StationsMod.LOGGER.warn("Real Camera is here but not as expected: its view and ours may mix", e);
            realCameraActive = null;
         }

         try {
            Class.forName("punchy.api.PunchyApi", false, loader);
            punchy = true;
         } catch (ClassNotFoundException | LinkageError e) {
            punchy = false;
         }
      }
   }

   private static boolean emfPlayerModel() {
      if (!emf) {
         return false;
      }

      long now = Util.getMillis();
      if (now - emfCheckedAt > 5000L) {
         emfCheckedAt = now;
         ResourceManager resources = Minecraft.getInstance().getResourceManager();
         boolean found = false;

         for (String path : EMF_PLAYER) {
            found |= resources.getResource(Identifier.withDefaultNamespace(path)).isPresent();
         }

         emfPlayer = found;
      }

      return emfPlayer;
   }

   private static boolean parCool(AbstractClientPlayer player) {
      if (parCoolOf == null) {
         return false;
      }

      try {
         Object animation = parCoolOf.invoke(null, player);
         return animation != null && (Boolean)parCoolAnimates.invoke(animation);
      } catch (ReflectiveOperationException | RuntimeException e) {
         StationsMod.LOGGER.warn("Could not ask ParCool! about a player's action; it is not asked again", e);
         parCoolOf = null;
         return false;
      }
   }

   private static boolean quarkEmote(AbstractClientPlayer player) {
      if (quarkEmoteOf == null) {
         return false;
      }

      try {
         Object emote = quarkEmoteOf.invoke(null, player);
         return emote != null && !(Boolean)quarkDone.invoke(emote);
      } catch (ReflectiveOperationException | RuntimeException e) {
         StationsMod.LOGGER.warn("Could not ask Quark about a player's emote; it is not asked again", e);
         quarkEmoteOf = null;
         return false;
      }
   }

   private static boolean inScreen(AbstractClientPlayer player) {
      if (watutStatuses != null && player != Minecraft.getInstance().player) {
         try {
            if (!watutShows.getBoolean(null)) {
               return false;
            }

            Object manager = watutStatuses.invoke(null);
            Object status = manager == null ? null : watutStatusOf.invoke(manager, player);
            return (status == null ? null : watutScreenOf.invoke(status)) instanceof Enum<?> state && !state.name().equals("NONE");
         } catch (ReflectiveOperationException | RuntimeException e) {
            StationsMod.LOGGER.warn("Could not ask What Are They Up To about a player; it is not asked again", e);
            watutStatuses = null;
            return false;
         }
      } else {
         return false;
      }
   }
}
