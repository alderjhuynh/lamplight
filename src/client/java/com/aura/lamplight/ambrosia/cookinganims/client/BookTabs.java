package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

final class BookTabs {
   private static final String FILE = "handson_delight-book.properties";
   private static Properties chosen;

   private BookTabs() {
   }

   static synchronized String get(String book) {
      return values().getProperty(book);
   }

   static synchronized void put(String book, String tab) {
      Properties values = values();
      if (tab == null) {
         values.remove(book);
      } else {
         values.setProperty(book, tab);
      }

      write(values);
   }

   static synchronized float number(String key, float fallback) {
      String value = values().getProperty(key);
      if (value == null) {
         return fallback;
      }

      try {
         float number = Float.parseFloat(value);
         return Float.isFinite(number) ? number : fallback;
      } catch (NumberFormatException exception) {
         return fallback;
      }
   }

   static synchronized void putNumbers(String[] keys, Float[] numbers) {
      Properties values = values();

      for (int i = 0; i < keys.length; i++) {
         if (numbers[i] == null) {
            values.remove(keys[i]);
         } else {
            values.setProperty(keys[i], Float.toString(numbers[i]));
         }
      }

      write(values);
   }

   private static void write(Properties values) {
      Path path = path();

      try {
         Files.createDirectories(path.getParent());

         try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            values.store(writer, "The recipe book: the tab each station's book opens on, its size and place; written by the game.");
         }
      } catch (IOException exception) {
         CookingAnims.LOGGER.warn("Could not write {}", path, exception);
      }
   }

   private static Properties values() {
      if (chosen == null) {
         chosen = new Properties();
         Path path = path();
         if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
               chosen.load(reader);
            } catch (IOException | IllegalArgumentException exception) {
               CookingAnims.LOGGER.warn("Could not read {}", path, exception);
            }
         }
      }

      return chosen;
   }

   private static Path path() {
      return Platform.INSTANCE.configDir().resolve("handson_delight-book.properties");
   }
}
