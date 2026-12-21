package com.aura.lamplight.ambrosia.stations.impl.book;

import java.util.Locale;

public final class BookMath {
   public static final float REPEAT_DELAY = 0.35F;
   public static final float REPEAT_RATE = 8.0F;
   public static final float FAST_FROM = 1.5F;
   public static final float FAST_RATE = 16.0F;

   private BookMath() {
   }

   public static int turned(int page, int by, int pages, boolean wrap) {
      if (pages <= 1) {
         return 0;
      }

      int next = page + by;
      return wrap ? Math.floorMod(next, pages) : Math.max(0, Math.min(pages - 1, next));
   }

   public static int turnsDue(float seconds) {
      if (seconds < 0.35F) {
         return 1;
      }

      float slow = Math.min(seconds, 1.5F) - 0.35F;
      float fast = Math.max(0.0F, seconds - 1.5F);
      return 2 + (int)(slow * 8.0F) + (int)(fast * 16.0F);
   }

   public static boolean repeatDue(float seconds, int done) {
      return turnsDue(seconds) > done;
   }

   public static boolean matches(String query, String name, String id) {
      String typed = query.trim().toLowerCase(Locale.ROOT);
      if (typed.isEmpty()) {
         return true;
      }

      String in = name.toLowerCase(Locale.ROOT) + "\n" + id.toLowerCase(Locale.ROOT);

      for (String word : typed.split("\\s+")) {
         if (!in.contains(word)) {
            return false;
         }
      }

      return true;
   }
}
