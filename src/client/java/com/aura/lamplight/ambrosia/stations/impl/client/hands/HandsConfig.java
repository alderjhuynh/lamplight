package com.aura.lamplight.ambrosia.stations.impl.client.hands;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import net.minecraft.client.Minecraft;

public final class HandsConfig {
   private static final String FILE = "stations-hands.properties";
   private static final String BOARD = "board";
   private static final String WRIST = "wrist";
   private static final String LEVEL = "board_level";
   private static final String AHEAD = "board_ahead";
   private static final String TILT = "board_tilt";
   private static final String TURN = "board_turn";
   private static final double LEVEL_DEFAULT = 0.55;
   private static final double AHEAD_DEFAULT = 0.22;
   private static final double TILT_DEFAULT = 60.0;
   private static final String ASIDE = "board_aside";
   private static final long LOOK_EVERY = 1000L;
   private static Properties values;
   private static long lookedAt;
   private static long modified = -1L;

   private HandsConfig() {
   }

   public static boolean wristBoard() {
      return "wrist".equals(values().getProperty("board", "body").trim());
   }

   public static double boardLevel() {
      return number("board_level", 0.55, 0.3, 0.9);
   }

   public static double boardAhead() {
      return number("board_ahead", 0.22, 0.2, 0.7);
   }

   public static boolean boardAside() {
      return Boolean.parseBoolean(values().getProperty("board_aside", "false").trim());
   }

   public static double boardTurn() {
      return Math.toRadians(number("board_turn", 0.0, -150.0, 150.0));
   }

   public static synchronized void saveBoard(double level, double ahead, double turnDegrees) {
      Properties now = values();
      String[][] changed = new String[][]{
         {"board_level", String.format(Locale.ROOT, "%.3f", level)},
         {"board_ahead", String.format(Locale.ROOT, "%.3f", ahead)},
         {"board_turn", String.format(Locale.ROOT, "%.1f", turnDegrees)}
      };

      for (String[] value : changed) {
         now.setProperty(value[0], value[1]);
      }

      Path path = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("stations-hands.properties");

      try {
         List<String> lines = Files.exists(path) ? new ArrayList<>(Files.readAllLines(path)) : new ArrayList<>();

         for (String[] value : changed) {
            boolean found = false;

            for (int i = 0; i < lines.size(); i++) {
               String line = lines.get(i).trim();
               if (line.startsWith(value[0] + "=") || line.startsWith(value[0] + " ")) {
                  lines.set(i, value[0] + "=" + value[1]);
                  found = true;
               }
            }

            if (!found) {
               if (value[0].equals("board_turn")) {
                  lines.add("# board_turn: how far round you from straight ahead the board hangs, degrees, to the right; set by its handle.");
               }

               lines.add(value[0] + "=" + value[1]);
            }
         }

         Files.createDirectories(path.getParent());
         Files.write(path, lines);
         modified = Files.getLastModifiedTime(path).toMillis();
      } catch (IOException e) {
         StationsMod.LOGGER.warn("Could not save the inventory board's place to {}", path, e);
      }
   }

   public static double boardTilt() {
      return Math.toRadians(number("board_tilt", 60.0, 0.0, 80.0));
   }

   private static double number(String key, double fallback, double least, double most) {
      String text = values().getProperty(key);
      if (text == null) {
         return fallback;
      }

      try {
         return Math.max(least, Math.min(most, Double.parseDouble(text.trim())));
      } catch (NumberFormatException e) {
         return fallback;
      }
   }

   private static synchronized Properties values() {
      long now = System.currentTimeMillis();
      if (values != null && now - lookedAt < 1000L) {
         return values;
      }

      lookedAt = now;
      Path path = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("stations-hands.properties");

      try {
         if (!Files.exists(path)) {
            Files.createDirectories(path.getParent());

            try (Writer writer = Files.newBufferedWriter(path)) {
               writer.write("# Working stations by hand (VR).\n");
               writer.write("# board: body = the inventory board hangs before you while a station is open and goes with you;\n");
               writer.write("# wrist = turn the palm of the off hand to the face to see it at the wrist, lower it and it goes.\n");
               writer.write("board=body\n");
               writer.write("# The body board's middle: over the floor as a share of your eyes' height (0.55: a little under the navel),\n");
               writer.write("# ahead of the eyes in your own metres, and its tilt back from upright in degrees.\n");
               writer.write("board_level=0.55\n");
               writer.write("board_ahead=0.22\n");
               writer.write("board_tilt=60.0\n");
               writer.write("# board_aside: true = the board swings round you when it hides the part of the station you look at.\n");
               writer.write("board_aside=false\n");
            }
         }

         long changed = Files.getLastModifiedTime(path).toMillis();
         if (values == null || changed != modified) {
            Properties read = new Properties();

            try (Reader reader = Files.newBufferedReader(path)) {
               read.load(reader);
            }

            values = read;
            modified = changed;
         }
      } catch (IOException e) {
         if (values == null) {
            values = new Properties();
         }
      }

      return values;
   }
}
