package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.platform.Platform;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;

final class MouseTweaksMode {
   private static boolean read;
   private static boolean rmb;
   private static boolean lmbWithItem;
   private static boolean lmbWithoutItem;

   private MouseTweaksMode() {
   }

   static boolean rmb() {
      read();
      return rmb;
   }

   static boolean lmbWithItem() {
      read();
      return lmbWithItem;
   }

   static boolean lmbWithoutItem() {
      read();
      return lmbWithoutItem;
   }

   private static void read() {
      if (!read) {
         read = true;
         if (Platform.INSTANCE.isModLoaded("mousetweaks")) {
            rmb = true;
            lmbWithItem = true;
            lmbWithoutItem = true;
            Path config = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("MouseTweaks.cfg");

            try {
               for (String line : Files.exists(config) ? Files.readAllLines(config) : List.<String>of()) {
                  String[] pair = line.trim().split("=", 2);
                  if (pair.length == 2) {
                     boolean on = !pair[1].trim().equals("0") && !pair[1].trim().equalsIgnoreCase("false");
                     switch (pair[0].trim()) {
                        case "RMBTweak":
                           rmb = on;
                           break;
                        case "LMBTweakWithItem":
                           lmbWithItem = on;
                           break;
                        case "LMBTweakWithoutItem":
                           lmbWithoutItem = on;
                     }
                  }
               }
            } catch (IOException | RuntimeException var8) {
            }
         }
      }
   }
}
