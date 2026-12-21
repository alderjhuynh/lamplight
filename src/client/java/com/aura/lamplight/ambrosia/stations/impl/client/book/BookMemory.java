package com.aura.lamplight.ambrosia.stations.impl.client.book;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.client.Minecraft;

public final class BookMemory {
   private static final String FILE = "stations-book.properties";
   private static Properties values;

   private BookMemory() {
   }

   public static synchronized String get(String key) {
      return values().getProperty(key);
   }

   public static synchronized void put(String key, String value) {
      Properties all = values();
      if (value == null ? all.remove(key) != null : !value.equals(all.setProperty(key, value))) {
         Path path = path();

         try {
            Files.createDirectories(path.getParent());

            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
               all.store(writer, "How the player left the Stations books; written by the game.");
            }
         } catch (IOException exception) {
            StationsMod.LOGGER.warn("Could not write {}", path, exception);
         }
      }
   }

   private static Properties values() {
      if (values == null) {
         values = new Properties();
         Path path = path();
         if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
               values.load(reader);
            } catch (IOException | IllegalArgumentException exception) {
               StationsMod.LOGGER.warn("Could not read {}", path, exception);
            }
         }
      }

      return values;
   }

   private static Path path() {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("stations-book.properties");
   }
}
