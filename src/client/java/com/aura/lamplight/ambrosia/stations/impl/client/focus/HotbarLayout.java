package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.StackSource;
import com.aura.lamplight.ambrosia.stations.api.station.Authority;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientRegistry;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class HotbarLayout {
   private static final Identifier HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");
   private static final Identifier HOTBAR_SELECTION = Identifier.withDefaultNamespace("hud/hotbar_selection");
   private static final Identifier OFFHAND_LEFT = Identifier.withDefaultNamespace("hud/hotbar_offhand_left");
   private static final Identifier OFFHAND_RIGHT = Identifier.withDefaultNamespace("hud/hotbar_offhand_right");
   private static final int BAR_WIDTH = 182;
   private static final int BAR_HEIGHT = 22;
   private static final int SLOT_PITCH = 20;
   private static final int COLUMNS = 9;
   private static final int ROW_GAP = 2;
   private static final int HIGHLIGHT = -2130706433;
   private static final int SLOT_FILL = -1676405222;
   private static final int SLOT_RIM = 1442840575;
   private static final int SLOT_HALF = 9;
   private static final int FIRST_MAIN = 9;
   private static final int SCROLL_TRACK = 1090519039;
   private static final int SCROLL_THUMB = -1325400065;
   private static final List<Integer> UPPER = new ArrayList<>();
   private static ClientStation upperFor;
   private static final List<HotbarLayout.Extra> EXTRAS = new ArrayList<>();
   private static int extraRows;
   private static int extraScroll;
   private static int hoveredExtra = -1;
   private static boolean sourceFailed;

   private HotbarLayout() {
   }

   static void update(ClientStation station, Inventory inventory, int rows) {
      update(station, inventory, rows, true);
   }

   static void update(ClientStation station, Inventory inventory, int rows, boolean keepEmpty) {
      Predicate<ItemStack> filter = station.inventoryFilter();
      if (upperFor != station) {
         upperFor = station;
         UPPER.clear();
         extraScroll = 0;
      }

      updateExtras(inventory, filter, rows);

      for (int slot = 9; slot < 36; slot++) {
         ItemStack stack = inventory.getItem(slot);
         if (!stack.isEmpty() && filter.test(stack) && !UPPER.contains(slot)) {
            UPPER.add(slot);
         }
      }

      if (!keepEmpty) {
         UPPER.removeIf(slotx -> inventory.getItem(slotx).isEmpty());
      } else if (UPPER.stream().noneMatch(slotx -> inventory.getItem(slotx).isEmpty())) {
         for (int slot = 9; slot < 36; slot++) {
            if (inventory.getItem(slot).isEmpty() && !UPPER.contains(slot)) {
               UPPER.add(slot);
               break;
            }
         }
      }
   }

   private static void updateExtras(Inventory inventory, Predicate<ItemStack> filter, int rows) {
      EXTRAS.clear();
      extraRows = rows;
      if (rows > 0) {
         for (StackSource source : ClientRegistry.stackSources()) {
            try {
               List<ItemStack> stacks = source.stacks(inventory.player);

               for (int index = 0; index < stacks.size(); index++) {
                  ItemStack stack = stacks.get(index);
                  if (stack != null && !stack.isEmpty() && filter.test(stack)) {
                     EXTRAS.add(new HotbarLayout.Extra(source, index, stack));
                  }
               }
            } catch (RuntimeException failure) {
               if (!sourceFailed) {
                  sourceFailed = true;
                  StationsMod.LOGGER.warn("A mod's stacks beyond the inventory could not be read at a station", failure);
               }
            }
         }

         extraScroll = Math.max(0, Math.min(extraScroll, extraRowCount() - extraRows));
      }
   }

   static void reset() {
      UPPER.clear();
      upperFor = null;
      EXTRAS.clear();
      extraScroll = 0;
      hoveredExtra = -1;
   }

   private static int extraRowCount() {
      return (EXTRAS.size() + 9 - 1) / 9;
   }

   private static int shownExtraRows() {
      return Math.min(extraRows, extraRowCount());
   }

   private static int[] extraCenter(int n) {
      int at = n - extraScroll * 9;
      if (at >= 0 && at < shownExtraRows() * 9) {
         int row = rows() + at / 9;
         return new int[]{width() / 2 - 80 + at % 9 * 20, height() - 11 - (row + 1) * 22 - 4};
      } else {
         return null;
      }
   }

   private static int extraAt(double x, double y) {
      for (int n = extraScroll * 9; n < EXTRAS.size(); n++) {
         int[] at = extraCenter(n);
         if (at == null) {
            break;
         }

         if (x >= at[0] - 10 && x < at[0] + 10 && y >= at[1] - 10 && y < at[1] + 10) {
            return n;
         }
      }

      return -1;
   }

   private static int[] extraArea() {
      int shown = shownExtraRows();
      if (shown == 0) {
         return null;
      }

      int left = width() / 2 - 91;
      int bottom = height() - 22 - rows() * 22 - 4;
      return new int[]{left, bottom - shown * 22, left + 2 + 180 + 4, bottom};
   }

   private static boolean overExtras(double x, double y) {
      int[] area = extraArea();
      return area != null && x >= area[0] && x < area[2] && y >= area[1] && y < area[3];
   }

   static ItemStack hoveredExtraStack() {
      return hoveredExtra >= 0 && hoveredExtra < EXTRAS.size() ? EXTRAS.get(hoveredExtra).stack() : ItemStack.EMPTY;
   }

   static boolean clickExtra(ClientStation station, double x, double y, int button, boolean shift) {
      if (!overExtras(x, y)) {
         return false;
      }

      int n = extraAt(x, y);
      if (n >= 0) {
         HotbarLayout.Extra extra = EXTRAS.get(n);

         try {
            extra.source().click(station, extra.index(), button, shift);
         } catch (RuntimeException failure) {
            StationsMod.LOGGER.warn("A mod's stack beyond the inventory could not be taken at a station", failure);
         }
      }

      return true;
   }

   static boolean scrollExtras(double x, double y, double amount) {
      if (!overExtras(x, y)) {
         return false;
      }

      int step = amount > 0.0 ? -1 : (amount < 0.0 ? 1 : 0);
      extraScroll = Math.max(0, Math.min(extraScroll + step, extraRowCount() - extraRows));
      return true;
   }

   private static int width() {
      return Minecraft.getInstance().getWindow().getGuiScaledWidth();
   }

   private static int height() {
      return Minecraft.getInstance().getWindow().getGuiScaledHeight();
   }

   private static boolean showsOffhand(ClientStation station, Inventory inventory) {
      ItemStack stack = inventory.getItem(40);
      return station.type().authority() == Authority.MENU && !stack.isEmpty() && station.inventoryFilter().test(stack);
   }

   private static boolean offhandLeft() {
      LocalPlayer player = Minecraft.getInstance().player;
      return player == null || player.getMainArm() == HumanoidArm.RIGHT;
   }

   static int[] center(ClientStation station, Inventory inventory, int slot) {
      int middle = width() / 2;
      int bottom = height() - 11;
      if (slot >= 0 && slot < 9) {
         return new int[]{middle - 80 + slot * 20, bottom};
      }

      if (slot == 40) {
         return showsOffhand(station, inventory) ? new int[]{middle + (offhandLeft() ? -109 : 109), bottom} : null;
      }

      int index = UPPER.indexOf(slot);
      if (index < 0) {
         return null;
      }

      int row = index / 9;
      return new int[]{middle - 80 + index % 9 * 20, bottom - (row + 1) * 22 - 2};
   }

   static int slotAt(ClientStation station, Inventory inventory, double x, double y) {
      for (int slot : shown(station, inventory)) {
         int[] at = center(station, inventory, slot);
         if (at != null && x >= at[0] - 10 && x < at[0] + 10 && y >= at[1] - 10 && y < at[1] + 10) {
            return slot;
         }
      }

      return contains(station, inventory, x, y) ? -2 : -1;
   }

   static boolean contains(ClientStation station, Inventory inventory, double x, double y) {
      int left = width() / 2 - 91;
      int top = height() - 22;
      if (x >= left && x < left + 182 && y >= top) {
         return true;
      }

      for (int row = 0; row < rows(); row++) {
         int rowTop = top - (row + 1) * 22 - 2;
         int count = Math.min(9, UPPER.size() - row * 9);
         if (x >= left && x < left + 2 + count * 20 && y >= rowTop && y < rowTop + 22) {
            return true;
         }
      }

      if (overExtras(x, y)) {
         return true;
      }

      int[] off = center(station, inventory, 40);
      return off != null && x >= off[0] - 12 && x < off[0] + 12 && y >= off[1] - 12 && y < off[1] + 12;
   }

   private static int rows() {
      return (UPPER.size() + 9 - 1) / 9;
   }

   private static List<Integer> shown(ClientStation station, Inventory inventory) {
      List<Integer> slots = new ArrayList<>(9 + UPPER.size() + 1);

      for (int slot = 0; slot < 9; slot++) {
         slots.add(slot);
      }

      slots.addAll(UPPER);
      if (showsOffhand(station, inventory)) {
         slots.add(40);
      }

      return slots;
   }

   static void render(GuiGraphicsExtractor graphics, Font font, ClientStation station, Inventory inventory, int hoveredSlot, int mouseX, int mouseY) {
      int left = width() / 2 - 91;
      int top = height() - 22;
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR, left, top, 182, 22);
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SELECTION, left - 1 + inventory.getSelectedSlot() * 20, top - 1, 24, 23);

      for (int slot : UPPER) {
         square(graphics, center(station, inventory, slot));
      }

      renderExtras(graphics, font, mouseX, mouseY);
      if (showsOffhand(station, inventory)) {
         int[] off = center(station, inventory, 40);
         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, offhandLeft() ? OFFHAND_LEFT : OFFHAND_RIGHT, off[0] - (offhandLeft() ? 11 : 18), top - 1, 29, 24);
      }

      for (int slot : shown(station, inventory)) {
         int[] at = center(station, inventory, slot);
         ItemStack stack = inventory.getItem(slot);
         ItemStack spread = FocusInput.get().spreadPreview(new StationAction.Target.Inventory(slot));
         if (!spread.isEmpty()) {
            stack = spread;
         }

         if (!stack.isEmpty()) {
            float scale = FocusInput.get().gains().slotScale(slot);
            graphics.pose().pushMatrix();
            graphics.pose().translate(at[0], at[1]);
            graphics.pose().scale(scale, scale);
            graphics.item(stack, -8, -8);
            graphics.itemDecorations(font, stack, -8, -8);
            graphics.pose().popMatrix();
         }

         if (slot == hoveredSlot || FocusInput.get().isSpreadTarget(new StationAction.Target.Inventory(slot))) {
            highlight(graphics, at);
         }
      }
   }

   private static void renderExtras(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
      hoveredExtra = extraAt(mouseX, mouseY);

      for (int n = extraScroll * 9; n < EXTRAS.size(); n++) {
         int[] at = extraCenter(n);
         if (at == null) {
            break;
         }

         square(graphics, at);
         ItemStack stack = EXTRAS.get(n).stack();
         graphics.item(stack, at[0] - 8, at[1] - 8);
         graphics.itemDecorations(font, stack, at[0] - 8, at[1] - 8);
         if (n == hoveredExtra) {
            highlight(graphics, at);
         }
      }

      int all = extraRowCount();
      int[] area = extraArea();
      if (area != null && all > extraRows) {
         int x = area[2] - 2;
         int height = area[3] - area[1] - 2;
         int thumb = Math.max(4, height * extraRows / all);
         int y = area[1] + 1 + (height - thumb) * extraScroll / Math.max(1, all - extraRows);
         graphics.fill(x, area[1] + 1, x + 1, area[3] - 1, 1090519039);
         graphics.fill(x, y, x + 1, y + thumb, -1325400065);
      }
   }

   private static void square(GuiGraphicsExtractor graphics, int[] at) {
      int x0 = at[0] - 9;
      int y0 = at[1] - 9;
      int x1 = at[0] + 9;
      int y1 = at[1] + 9;
      graphics.fill(x0, y0, x1, y1, -1676405222);
      graphics.fill(x0, y0, x1, y0 + 1, 1442840575);
      graphics.fill(x0, y1 - 1, x1, y1, 1442840575);
      graphics.fill(x0, y0 + 1, x0 + 1, y1 - 1, 1442840575);
      graphics.fill(x1 - 1, y0 + 1, x1, y1 - 1, 1442840575);
   }

   private static void highlight(GuiGraphicsExtractor graphics, int[] at) {
      graphics.fillGradient(at[0] - 8, at[1] - 8, at[0] + 8, at[1] + 8, -2130706433, -2130706433);
   }

   private record Extra(StackSource source, int index, ItemStack stack) {
   }
}
