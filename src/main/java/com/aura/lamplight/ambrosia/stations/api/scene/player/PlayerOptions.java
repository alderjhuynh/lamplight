package com.aura.lamplight.ambrosia.stations.api.scene.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.aura.lamplight.ambrosia.stations.impl.codec.StrictCodecs;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import net.minecraft.util.StringRepresentable;
import org.joml.Vector3f;

public record PlayerOptions(
   boolean animation,
   PlayerOptions.Self self,
   boolean hideHeld,
   PlayerWalk walk,
   PlayerReach reach,
   String idle,
   float breath,
   float look,
   Map<String, PlayerPose> poses,
   Map<String, PlayerGesture> gestures,
   Map<String, String> on,
   boolean swing,
   Map<String, PlayerGrip> grips,
   PlayerOptions.Fit fit,
   PlayerBook book,
   float fade
) {
   public static final String NONE = "none";
   public static final String CLICK = "click";
   public static final String PRESS = "press";
   public static final String GRAB = "grab";
   public static final String RELEASE = "release";
   public static final String TAKE = "take";
   public static final String PLACE = "place";
   public static final String POUR = "pour";
   public static final String TURN = "turn";
   public static final String STROKE = "stroke";
   public static final String SHAKE = "shake";
   public static final String POCKET_OUT = "pocket_out";
   public static final String POCKET_IN = "pocket_in";
   public static final String IDLE = "idle";
   public static final String DONE = "done";
   public static final List<String> ACTIONS = List.of(
      "click", "press", "grab", "release", "take", "place", "pour", "turn", "stroke", "shake", "pocket_out", "pocket_in", "idle", "done"
   );
   public static final Map<String, PlayerPose> BUILT_IN_POSES = builtInPoses();
   public static final Map<String, PlayerGesture> BUILT_IN_GESTURES = builtInGestures();
   public static final Map<String, String> DEFAULT_ON = defaultOn();
   public static final PlayerOptions DEFAULT = new PlayerOptions(
      true,
      PlayerOptions.Self.HIDDEN,
      true,
      PlayerWalk.DEFAULT,
      PlayerReach.DEFAULT,
      "work",
      1.0F,
      1.0F,
      Map.of(),
      Map.of(),
      Map.of(),
      true,
      Map.of(),
      PlayerOptions.Fit.REQUIRED,
      PlayerBook.DEFAULT,
      1.0F
   );
   public static final PlayerOptions OFF = new PlayerOptions(
      false,
      PlayerOptions.Self.BODY,
      false,
      PlayerWalk.OFF,
      PlayerReach.DEFAULT,
      "stand",
      0.0F,
      0.0F,
      Map.of(),
      Map.of(),
      Map.of(),
      false,
      Map.of(),
      PlayerOptions.Fit.ANY,
      PlayerBook.OFF,
      1.0F
   );
   public static final Codec<PlayerOptions> CODEC = StrictCodecs.<PlayerOptions>record(
         instance -> instance.group(
               StrictCodecs.optional(Codec.BOOL, "animation", DEFAULT.animation).forGetter(PlayerOptions::animation),
               StrictCodecs.optional(PlayerOptions.Self.CODEC, "self", DEFAULT.self).forGetter(PlayerOptions::self),
               StrictCodecs.optional(Codec.BOOL, "hide_held", DEFAULT.hideHeld).forGetter(PlayerOptions::hideHeld),
               StrictCodecs.optional(PlayerWalk.CODEC, "walk", DEFAULT.walk).forGetter(PlayerOptions::walk),
               StrictCodecs.optional(PlayerReach.CODEC, "reach", DEFAULT.reach).forGetter(PlayerOptions::reach),
               StrictCodecs.optional(Codec.STRING, "idle", DEFAULT.idle).forGetter(PlayerOptions::idle),
               StrictCodecs.optional(Codec.floatRange(0.0F, 4.0F), "breath", DEFAULT.breath).forGetter(PlayerOptions::breath),
               StrictCodecs.optional(Codec.floatRange(0.0F, 1.0F), "look", DEFAULT.look).forGetter(PlayerOptions::look),
               StrictCodecs.optional(Codec.unboundedMap(Codec.STRING, PlayerPose.CODEC), "poses", Map.of()).forGetter(PlayerOptions::poses),
               StrictCodecs.optional(Codec.unboundedMap(Codec.STRING, PlayerGesture.CODEC), "gestures", Map.of()).forGetter(PlayerOptions::gestures),
               StrictCodecs.optional(Codec.unboundedMap(Codec.STRING, Codec.STRING), "on", Map.of()).forGetter(PlayerOptions::on),
               StrictCodecs.optional(Codec.BOOL, "swing", DEFAULT.swing).forGetter(PlayerOptions::swing),
               StrictCodecs.optional(Codec.unboundedMap(Codec.STRING, PlayerGrip.CODEC), "grips", Map.of()).forGetter(PlayerOptions::grips),
               StrictCodecs.optional(PlayerOptions.Fit.CODEC, "fit", DEFAULT.fit).forGetter(PlayerOptions::fit),
               StrictCodecs.optional(PlayerBook.CODEC, "book", DEFAULT.book).forGetter(PlayerOptions::book),
               StrictCodecs.optional(Codec.floatRange(0.05F, 1.0F), "fade", DEFAULT.fade).forGetter(PlayerOptions::fade)
            )
            .apply(instance, PlayerOptions::new)
      )
      .comapFlatMap(PlayerOptions::validate, options -> options);

   public PlayerOptions {
      poses = Map.copyOf(poses);
      gestures = Map.copyOf(gestures);
      on = Map.copyOf(on);
      grips = Map.copyOf(grips);
   }

   public PlayerOptions(
      boolean animation,
      PlayerOptions.Self self,
      boolean hideHeld,
      PlayerWalk walk,
      PlayerReach reach,
      String idle,
      float breath,
      float look,
      Map<String, PlayerPose> poses,
      Map<String, PlayerGesture> gestures,
      Map<String, String> on,
      boolean swing
   ) {
      this(animation, self, hideHeld, walk, reach, idle, breath, look, poses, gestures, on, swing, Map.of(), PlayerOptions.Fit.REQUIRED);
   }

   public PlayerOptions(
      boolean animation,
      PlayerOptions.Self self,
      boolean hideHeld,
      PlayerWalk walk,
      PlayerReach reach,
      String idle,
      float breath,
      float look,
      Map<String, PlayerPose> poses,
      Map<String, PlayerGesture> gestures,
      Map<String, String> on,
      boolean swing,
      Map<String, PlayerGrip> grips,
      PlayerOptions.Fit fit
   ) {
      this(animation, self, hideHeld, walk, reach, idle, breath, look, poses, gestures, on, swing, grips, fit, PlayerBook.DEFAULT);
   }

   public PlayerOptions(
      boolean animation,
      PlayerOptions.Self self,
      boolean hideHeld,
      PlayerWalk walk,
      PlayerReach reach,
      String idle,
      float breath,
      float look,
      Map<String, PlayerPose> poses,
      Map<String, PlayerGesture> gestures,
      Map<String, String> on,
      boolean swing,
      Map<String, PlayerGrip> grips,
      PlayerOptions.Fit fit,
      PlayerBook book
   ) {
      this(animation, self, hideHeld, walk, reach, idle, breath, look, poses, gestures, on, swing, grips, fit, book, 1.0F);
   }

   public Optional<PlayerGrip> grip(String node) {
      return node == null ? Optional.empty() : Optional.ofNullable(this.grips.get(node));
   }

   public Optional<PlayerPose> pose(String name) {
      PlayerPose own = this.poses.get(name);
      return own != null ? Optional.of(own) : Optional.ofNullable(BUILT_IN_POSES.get(name));
   }

   public Optional<PlayerGesture> gesture(String name) {
      PlayerGesture own = this.gestures.get(name);
      return own != null ? Optional.of(own) : Optional.ofNullable(BUILT_IN_GESTURES.get(name));
   }

   public Optional<String> gestureFor(String action, String node) {
      String name = node != null && !node.isEmpty() ? this.on.get(action + "@" + node) : null;
      if (name == null) {
         name = this.on.get(action);
      }

      if (name == null) {
         name = DEFAULT_ON.get(action);
      }

      return name != null && !name.equals("none") ? Optional.of(name) : Optional.empty();
   }

   private static DataResult<PlayerOptions> validate(PlayerOptions options) {
      if (options.pose(options.idle).isEmpty()) {
         return DataResult.error(() -> "\"idle\": no pose \"" + options.idle + "\"; there are " + names(options.poses, BUILT_IN_POSES));
      }

      if (options.book.enabled() && options.pose(options.book.pose()).isEmpty()) {
         return DataResult.error(() -> "\"book\": no pose \"" + options.book.pose() + "\"; there are " + names(options.poses, BUILT_IN_POSES));
      }

      for (Entry<String, PlayerGesture> gesture : options.gestures.entrySet()) {
         Optional<String> pose = gesture.getValue().pose();
         if (pose.isPresent() && options.pose(pose.get()).isEmpty()) {
            return DataResult.error(
               () -> "Gesture \"" + gesture.getKey() + "\": no pose \"" + pose.get() + "\"; there are " + names(options.poses, BUILT_IN_POSES)
            );
         }

         for (PlayerKey key : gesture.getValue().keys()) {
            if (key.pose().isPresent() && options.pose(key.pose().get()).isEmpty()) {
               return DataResult.error(
                  () -> "Gesture \""
                     + gesture.getKey()
                     + "\": key at "
                     + key.at()
                     + ": no pose \""
                     + key.pose().get()
                     + "\"; there are "
                     + names(options.poses, BUILT_IN_POSES)
               );
            }
         }

         Optional<String> then = gesture.getValue().then();
         if (then.isPresent() && options.gesture(then.get()).isEmpty()) {
            return DataResult.error(() -> "Gesture \"" + gesture.getKey() + "\": \"then\": no gesture \"" + then.get() + "\"");
         }
      }

      if (options.walk.lively().isPresent()) {
         for (String stance : PlayerLively.names(options.walk.lively().get().stances())) {
            if (options.pose(stance).isEmpty()) {
               return DataResult.error(() -> "\"lively\": stance: no pose \"" + stance + "\"; there are " + names(options.poses, BUILT_IN_POSES));
            }
         }

         for (Entry<String, PlayerGait> gait : options.walk.lively().get().gaits().entrySet()) {
            Optional<String> pose = gait.getValue().pose();
            if (pose.isPresent() && options.pose(pose.get()).isEmpty()) {
               return DataResult.error(
                  () -> "Gait \"" + gait.getKey() + "\": no pose \"" + pose.get() + "\"; there are " + names(options.poses, BUILT_IN_POSES)
               );
            }
         }
      }

      for (Entry<String, String> entry : options.on.entrySet()) {
         String key = entry.getKey();
         int at = key.indexOf(64);
         String action = at < 0 ? key : key.substring(0, at);
         if (!ACTIONS.contains(action)) {
            return DataResult.error(() -> "\"on\": no action \"" + action + "\"; there are " + ACTIONS);
         }

         boolean several = action.equals("idle") || action.equals("done");

         for (String name : several ? entry.getValue().split(",") : new String[]{entry.getValue()}) {
            int star = several ? name.indexOf(42) : -1;
            if (star >= 0) {
               String weight = name.substring(star + 1).trim();

               try {
                  if (Float.parseFloat(weight) < 0.0F) {
                     throw new NumberFormatException();
                  }
               } catch (NumberFormatException e) {
                  return DataResult.error(() -> "\"on\": \"" + weight + "\" is no weight for \"" + key + "\"");
               }
            }

            String gesture = (star < 0 ? name : name.substring(0, star)).trim();
            if (!gesture.equals("none") && options.gesture(gesture).isEmpty()) {
               return DataResult.error(
                  () -> "\"on\": no gesture \"" + gesture + "\" for \"" + key + "\"; there are " + names(options.gestures, BUILT_IN_GESTURES) + " and \"none\""
               );
            }
         }
      }

      return DataResult.success(options);
   }

   private static List<String> names(Map<String, ?> own, Map<String, ?> builtIn) {
      List<String> names = new ArrayList<>(builtIn.keySet());
      own.keySet().stream().filter(name -> !builtIn.containsKey(name)).sorted().forEach(names::add);
      return names;
   }

   private static Map<String, PlayerPose> builtInPoses() {
      Map<String, PlayerPose> poses = new LinkedHashMap<>();
      poses.put("stand", PlayerPose.STAND);
      poses.put("work", PlayerPose.builder().body(5.0F, 0.0F, 0.0F).head(3.0F, 0.0F, 0.0F).leftArm(12.0F, 5.0F, 0.0F).build());
      poses.put("lean", PlayerPose.builder().body(14.0F, 0.0F, 0.0F).head(6.0F, 0.0F, 0.0F).leftArm(42.0F, 8.0F, 0.0F).build());
      poses.put("pour", PlayerPose.builder().body(3.0F, 0.0F, 3.0F).head(6.0F, 0.0F, 9.0F).build());
      poses.put("proud", PlayerPose.builder().body(-3.0F, 0.0F, 0.0F).head(-6.0F, 0.0F, 0.0F).leftArm(-8.0F, 22.0F, 0.0F).build());
      poses.put("read", PlayerPose.builder().body(2.0F, 0.0F, 0.0F).build());
      poses.put(
         "amble", PlayerPose.builder().body(-2.0F, 0.0F, 0.0F).head(-4.0F, 0.0F, 0.0F).rightArm(-24.0F, -6.0F, 0.0F).leftArm(-24.0F, -6.0F, 0.0F).build()
      );
      poses.put("careful", PlayerPose.builder().body(6.0F, 0.0F, 0.0F).head(-4.0F, 0.0F, 0.0F).rightArm(28.0F, 22.0F, 0.0F).leftArm(28.0F, 22.0F, 0.0F).build());
      return Collections.unmodifiableMap(poses);
   }

   private static Map<String, PlayerGesture> builtInGestures() {
      Map<String, PlayerGesture> gestures = new LinkedHashMap<>();
      gestures.put("press", PlayerGesture.once(0.5F, 0.0F, -2.5F, 0.0F));
      gestures.put("take", PlayerGesture.once(0.6F, 0.0F, -2.0F, 0.0F));
      gestures.put("place", new PlayerGesture(0.8F, false, new Vector3f(0.0F, -1.0F, 0.0F), 0.0F, 2.2F, 0.8F, Optional.empty(), false));
      gestures.put("pour", PlayerGesture.held(0.0F, 0.3F, 1.6F).withPose("pour"));
      gestures.put("turn", PlayerGesture.held(1.2F, 0.0F, 0.6F));
      gestures.put("stir", PlayerGesture.held(3.0F, 0.4F, 1.2F).withPose("pour"));
      gestures.put("work", PlayerGesture.held(0.5F, 0.5F, 0.9F));
      gestures.put("chop", PlayerGesture.held(0.0F, 3.0F, 0.35F).withMove(0.0F, 1.5F, 0.0F));
      gestures.put("knead", PlayerGesture.held(0.0F, 1.5F, 0.6F).withBothHands(true).withPose("lean"));
      gestures.put("cut", PlayerGesture.once(0.42F, 0.0F, -4.0F, 0.0F));
      gestures.put("shake", new PlayerGesture(0.4F, false, new Vector3f(), 0.0F, 2.0F, 0.2F, Optional.empty(), false));
      gestures.put("wave", new PlayerGesture(1.2F, false, new Vector3f(0.0F, 6.0F, 0.0F), 2.0F, 0.0F, 0.4F, Optional.empty(), false));
      gestures.put("from_pocket", PlayerGesture.pocket(0.9F));
      gestures.put("to_pocket", PlayerGesture.pocket(1.0F));
      return Collections.unmodifiableMap(gestures);
   }

   private static Map<String, String> defaultOn() {
      Map<String, String> on = new LinkedHashMap<>();
      on.put("click", "press");
      on.put("press", "press");
      on.put("grab", "take");
      on.put("release", "place");
      on.put("take", "take");
      on.put("place", "place");
      on.put("pour", "pour");
      on.put("turn", "turn");
      on.put("stroke", "work");
      on.put("shake", "shake");
      on.put("pocket_out", "from_pocket");
      on.put("pocket_in", "to_pocket");
      return Collections.unmodifiableMap(on);
   }

   public static PlayerOptions.Builder builder() {
      return new PlayerOptions.Builder(DEFAULT);
   }

   public PlayerOptions.Builder toBuilder() {
      return new PlayerOptions.Builder(this);
   }

   public static final class Builder {
      private boolean animation;
      private PlayerOptions.Self self;
      private boolean hideHeld;
      private PlayerWalk walk;
      private PlayerReach reach;
      private String idle;
      private float breath;
      private float look;
      private final Map<String, PlayerPose> poses = new LinkedHashMap<>();
      private final Map<String, PlayerGesture> gestures = new LinkedHashMap<>();
      private final Map<String, String> on = new LinkedHashMap<>();
      private boolean swing;
      private final Map<String, PlayerGrip> grips = new LinkedHashMap<>();
      private PlayerOptions.Fit fit;
      private PlayerBook book;
      private float fade;

      private Builder(PlayerOptions from) {
         this.animation = from.animation;
         this.self = from.self;
         this.hideHeld = from.hideHeld;
         this.walk = from.walk;
         this.reach = from.reach;
         this.idle = from.idle;
         this.breath = from.breath;
         this.look = from.look;
         this.poses.putAll(from.poses);
         this.gestures.putAll(from.gestures);
         this.on.putAll(from.on);
         this.swing = from.swing;
         this.grips.putAll(from.grips);
         this.fit = from.fit;
         this.book = from.book;
         this.fade = from.fade;
      }

      public PlayerOptions.Builder book(PlayerBook value) {
         this.book = value;
         return this;
      }

      public PlayerOptions.Builder fit(PlayerOptions.Fit value) {
         this.fit = value;
         return this;
      }

      public PlayerOptions.Builder grip(String node, PlayerGrip grip) {
         this.grips.put(node, grip);
         return this;
      }

      public PlayerOptions.Builder swing(boolean value) {
         this.swing = value;
         return this;
      }

      public PlayerOptions.Builder animation(boolean value) {
         this.animation = value;
         return this;
      }

      public PlayerOptions.Builder self(PlayerOptions.Self value) {
         this.self = value;
         return this;
      }

      public PlayerOptions.Builder fade(float alpha) {
         this.fade = alpha;
         return this;
      }

      public PlayerOptions.Builder hideHeld(boolean value) {
         this.hideHeld = value;
         return this;
      }

      public PlayerOptions.Builder walk(PlayerWalk value) {
         this.walk = value;
         return this;
      }

      public PlayerOptions.Builder reach(PlayerReach value) {
         this.reach = value;
         return this;
      }

      public PlayerOptions.Builder idle(String pose, float breathAmount) {
         this.idle = pose;
         this.breath = breathAmount;
         return this;
      }

      public PlayerOptions.Builder look(float amount) {
         this.look = amount;
         return this;
      }

      public PlayerOptions.Builder pose(String name, PlayerPose pose) {
         this.poses.put(name, pose);
         return this;
      }

      public PlayerOptions.Builder gesture(String name, PlayerGesture gesture) {
         this.gestures.put(name, gesture);
         return this;
      }

      public PlayerOptions.Builder on(String action, String gesture) {
         this.on.put(action, gesture);
         return this;
      }

      public PlayerOptions.Builder on(String action, String node, String gesture) {
         this.on.put(action + "@" + node, gesture);
         return this;
      }

      public PlayerOptions build() {
         return (PlayerOptions)PlayerOptions.validate(
               new PlayerOptions(
                  this.animation,
                  this.self,
                  this.hideHeld,
                  this.walk,
                  this.reach,
                  this.idle,
                  this.breath,
                  this.look,
                  this.poses,
                  this.gestures,
                  this.on,
                  this.swing,
                  this.grips,
                  this.fit,
                  this.book,
                  this.fade
               )
            )
            .getOrThrow();
      }
   }

   public enum Fit implements StringRepresentable {
      REQUIRED,
      ANY;

      public static final Codec<PlayerOptions.Fit> CODEC = StringRepresentable.fromEnum(PlayerOptions.Fit::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   public enum Self implements StringRepresentable {
      HIDDEN,
      HANDS,
      BODY;

      public static final Codec<PlayerOptions.Self> CODEC = StringRepresentable.fromEnum(PlayerOptions.Self::values);

      public String getSerializedName() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }
}
