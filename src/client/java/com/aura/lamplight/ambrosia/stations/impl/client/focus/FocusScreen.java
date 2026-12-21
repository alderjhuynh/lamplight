package com.aura.lamplight.ambrosia.stations.impl.client.focus;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.aura.lamplight.ambrosia.stations.api.client.ScreenOverlay;
import com.aura.lamplight.ambrosia.stations.api.event.SceneEvent;
import com.aura.lamplight.ambrosia.stations.api.scene.CameraGlance;
import com.aura.lamplight.ambrosia.stations.api.scene.CaptionOptions;
import com.aura.lamplight.ambrosia.stations.api.scene.InventoryDrawer;
import com.aura.lamplight.ambrosia.stations.api.scene.NodeDefinition;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.render.SmoothPass;
import com.aura.lamplight.ambrosia.stations.impl.client.scene.NodeInstance;
import com.aura.lamplight.ambrosia.stations.impl.client.vr.VrSupport;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class FocusScreen extends Screen {
   private static final int TOOLTIP_WIDTH = 200;
   private static final int CAPTION_MARGIN = 10;
   private static final Identifier PANEL = Identifier.parse("textures/gui/container/generic_54.png");
   private static final int PANEL_WIDTH = 176;
   private static final int COMPACT_PAD = 3;
   private static final int PITCH = 18;
   private static final int COMPACT_COLUMNS = 9;
   private static final int BORDER = 3;
   private static final int INVENTORY_V = 125;
   private static final int INVENTORY_HEIGHT = 97;
   private static final int PANEL_HEIGHT = 100;
   private static final int MAIN_Y = 18;
   private static final int HOTBAR_Y = 76;
   private static final int BOTTOM_MARGIN = 4;
   private static final int SLOT_HIGHLIGHT = -2130706433;
   private static final int LABEL_COLOR = 4210752;
   private static final int TAB_LENGTH = 26;
   private static final int TAB_DEPTH = 22;
   private static final int MINIMAL_TOP = 13;
   private static final int METER_WIDTH = 3;
   private static final int METER_HEIGHT = 26;
   private static final int HINT_HALF = 7;
   private static final int HINT_INSET = 5;
   private static final float HINT_FAR = 0.35F;
   private static final int OFF_SCREEN = -10000;
   private static final float OVERLAY_Z = 400.0F;
   private static final int NO_PANEL = Integer.MIN_VALUE;
   private static int panelLeft = Integer.MIN_VALUE;
   private static int panelTop = Integer.MIN_VALUE;
   private static int panelWidth = 176;
   private static int panelHeight = 100;
   private static int panelSkip;
   private static final List<Integer> compactSlots = new ArrayList<>();
   private static ClientStation compactFor;
   private long lastFrame = Util.getNanos();
   private final Set<Integer> heldKeys = new HashSet<>();
   @Internal
   public static boolean forceShift;
   @Internal
   public static double[] forcedMouse;
   @Internal
   public static boolean forceControl;
   private static ScreenOverlay overlay;
   private static double lastMouseX = -10000.0;
   private static double lastMouseY = -10000.0;

   public static void showOverlay(ScreenOverlay value) {
      if (overlay != null && overlay != value) {
         overlay.onClosed();
      }

      overlay = value;
   }

   public static boolean isCovered() {
      return covers(lastMouseX, lastMouseY);
   }

   private static boolean covers(double mouseX, double mouseY) {
      return overlay != null && (!overlay.beside() || !isBare() && overlay.contains(mouseX, mouseY));
   }

   private static boolean isBare() {
      return FocusController.get().hidesInterface();
   }

   private static boolean takesKeys() {
      return overlay != null && !overlay.beside();
   }

   static boolean leavesMovementKeys() {
      return Minecraft.getInstance().gui.screen() instanceof FocusScreen && !takesKeys();
   }

   static float movementAxis(boolean sideways) {
      Options options = Minecraft.getInstance().options;
      boolean minus = sideways ? held(options.keyLeft, 80) : held(options.keyDown, 81);
      boolean plus = sideways ? held(options.keyRight, 79) : held(options.keyUp, 82);
      return (plus ? 1.0F : 0.0F) - (minus ? 1.0F : 0.0F);
   }

   private static boolean held(KeyMapping mapping, int arrow) {
      if (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), arrow)) {
         return true;
      }

      Key bound = InputConstants.getKey(mapping.saveString());
      return bound.getType() == Type.KEYSYM && bound.getValue() != InputConstants.UNKNOWN.getValue() && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), bound.getValue());
   }

   public FocusScreen() {
      super(Component.translatable("ambrosia.stations.focus"));
   }

   static boolean isOverWorld(double mouseX, double mouseY) {
      if (isBare()) {
         return true;
      } else {
         return keepsHotbar()
            ? !HotbarLayout.contains(FocusController.get().station(), Minecraft.getInstance().player.getInventory(), mouseX, mouseY)
            : panelTop == Integer.MIN_VALUE || mouseY < panelY() || mouseY >= panelTop + panelHeight || mouseX < panelLeft || mouseX >= panelLeft + panelWidth;
      }
   }

   @Internal
   public static int[] slotCenter(int slot) {
      if (keepsHotbar()) {
         int[] at = HotbarLayout.center(FocusController.get().station(), Minecraft.getInstance().player.getInventory(), slot);
         return at != null ? at : new int[]{-10000, -10000};
      } else {
         InventoryDrawer drawer = drawer();
         if (drawer != null && drawer.compact()) {
            int index = compactSlots.indexOf(slot);
            return index < 0 ? new int[]{-10000, -10000} : new int[]{panelLeft + 3 + index % 9 * 18 + 9, panelTop + 3 + index / 9 * 18 + 9};
         } else {
            int x = panelLeft + 8 + slot % 9 * 18 + 8;
            int y = panelTop + (slot < 9 ? 76 : 18 + (slot / 9 - 1) * 18) + 8;
            return new int[]{x, y};
         }
      }
   }

   public static boolean isSlotShown(int slot) {
      if (isBare()) {
         return false;
      } else if (keepsHotbar()) {
         return slotCenter(slot)[0] != -10000;
      } else {
         return showsInventory() && panelTop != Integer.MIN_VALUE && slotCenter(slot)[0] != -10000 ? drawer() == null || drawerOut() >= 1.0F : false;
      }
   }

   private void renderGains(GuiGraphicsExtractor graphics, FocusInput input) {
      float asideX = this.width / 2.0F;
      float asideY = this.height - 24.0F;
      if (keepsHotbar()) {
         asideX = this.width / 2.0F + 106.0F;
         asideY = this.height - 34.0F;
      } else if (panelTop != Integer.MIN_VALUE && panelWidth > 0 && showsInventory()) {
         asideX = panelLeft + panelWidth + 14.0F;
         asideY = panelTop + panelHeight / 2.0F;
      }

      input.gains().render(graphics, this.font, asideX, asideY);
   }

   private static boolean showsInventory() {
      ClientStation station = FocusController.get().station();
      return drawer() != null
         ? true
         : station != null
            && station.type().schema().hasItems()
            && FocusController.get().options().inventoryPanel()
            && (station.scene() == null || station.scene().inventoryLayout() == null);
   }

   public static ItemStack hoveredStack() {
      LocalPlayer player = Minecraft.getInstance().player;
      ClientStation station = FocusController.get().station();
      if (player != null && station != null && Minecraft.getInstance().gui.screen() instanceof FocusScreen) {
         FocusInput input = FocusInput.get();
         ItemStack extra = keepsHotbar() && !isBare() ? HotbarLayout.hoveredExtraStack() : ItemStack.EMPTY;
         if (!extra.isEmpty()) {
            return extra;
         }

         int slot = input.hoveredInventorySlot();
         if (slot >= 0) {
            return player.getInventory().getItem(slot);
         }

         NodeInstance node = input.hovered();
         return node == null ? ItemStack.EMPTY : itemOf(station, node);
      } else {
         return ItemStack.EMPTY;
      }
   }

   private static boolean keepsHotbar() {
      InventoryDrawer drawer = drawer();
      return drawer != null && drawer.keepsHotbar() && Minecraft.getInstance().player != null;
   }

   private static InventoryDrawer drawer() {
      ClientStation station = FocusController.get().station();
      return station != null && station.scene() != null ? station.scene().definition().inventoryDrawer().orElse(null) : null;
   }

   private static int panelY() {
      return panelTop + panelSkip;
   }

   protected void init() {
      this.layout();
      this.heldKeys.clear();
      Minecraft.getInstance().onTextInputFocusChange(this, true);
      Options options = Minecraft.getInstance().options;
      List<Integer> keys = new ArrayList<>(List.of(80, 79, 82, 81));

      for (KeyMapping mapping : List.of(options.keyLeft, options.keyRight, options.keyUp, options.keyDown)) {
         Key bound = InputConstants.getKey(mapping.saveString());
         if (bound.getType() == Type.KEYSYM && bound.getValue() != InputConstants.UNKNOWN.getValue()) {
            keys.add(bound.getValue());
         }
      }

      for (int key : keys) {
         if (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key)) {
            this.heldKeys.add(key);
         }
      }
   }

   private void layout() {
      InventoryDrawer drawer = drawer();
      panelWidth = 176;
      panelHeight = 100;
      panelSkip = drawer != null && drawer.style() == InventoryDrawer.Style.MINIMAL ? 13 : 0;
      if (drawer != null && drawer.compact()) {
         int shown = keepsEmptySlot(drawer) ? 1 : compactSlots.size();
         int rows = (shown + 9 - 1) / 9;
         panelWidth = shown == 0 ? 0 : Math.min(shown, 9) * 18 + 6;
         panelHeight = shown == 0 ? 0 : rows * 18 + 6;
         panelSkip = 0;
      }

      if (drawer != null) {
         this.layoutDrawer(drawer, drawerOut());
      } else if (showsInventory()) {
         panelLeft = (this.width - 176) / 2;
         panelTop = this.height - 4 - 100;
      } else {
         panelLeft = Integer.MIN_VALUE;
         panelTop = Integer.MIN_VALUE;
      }
   }

   private static boolean keepsEmptySlot(InventoryDrawer drawer) {
      return drawer.compact() && drawer.emptySlot() && compactSlots.isEmpty();
   }

   private static float drawerOut() {
      return Math.min(FocusInput.get().drawer().shown(), FocusController.get().arrival());
   }

   private void layoutDrawer(InventoryDrawer drawer, float out) {
      int visibleHeight = panelHeight - panelSkip;
      int hidden = panelSkip;
      int margin = Math.round(drawer.margin());
      int acrossX = Math.round((this.width - panelWidth) * drawer.align());
      int acrossY = Math.round((this.height - visibleHeight) * drawer.align()) - hidden;
      switch (drawer.side()) {
         case LEFT:
            panelLeft = Math.round(-panelWidth + (panelWidth + margin) * out);
            panelTop = acrossY;
            break;
         case RIGHT:
            panelLeft = Math.round(this.width - (panelWidth + margin) * out);
            panelTop = acrossY;
            break;
         case TOP:
            panelLeft = acrossX;
            panelTop = Math.round(-panelHeight + (visibleHeight + margin) * out);
            break;
         case BOTTOM:
            panelLeft = acrossX;
            panelTop = Math.round(this.height - hidden - (visibleHeight + margin) * out);
      }
   }

   private static int[] tab(InventoryDrawer drawer) {
      int top = panelY();
      int visibleHeight = panelTop + panelHeight - top;

      return switch (drawer.side()) {
         case LEFT -> new int[]{panelLeft + panelWidth, top + (visibleHeight - 26) / 2, 22, 26};
         case RIGHT -> new int[]{panelLeft - 22, top + (visibleHeight - 26) / 2, 22, 26};
         case TOP -> new int[]{panelLeft + (panelWidth - 26) / 2, panelTop + panelHeight, 26, 22};
         case BOTTOM -> new int[]{panelLeft + (panelWidth - 26) / 2, top - 22, 26, 22};
      };
   }

   private static boolean onTab(InventoryDrawer drawer, double mouseX, double mouseY) {
      if (!drawer.alwaysOpen() && !isBare()) {
         int[] tab = tab(drawer);
         return mouseX >= tab[0] && mouseX < tab[0] + tab[2] && mouseY >= tab[1] && mouseY < tab[1] + tab[3];
      } else {
         return false;
      }
   }

   private boolean atDrawer(InventoryDrawer drawer, double mouseX, double mouseY) {
      if (isBare()) {
         return false;
      }

      boolean var10000;
      label43: {
         label42: {
            float zone = drawer.hoverZone();
            if (zone > 0.0F) {
               switch (drawer.side()) {
                  case LEFT:
                     if (mouseX < zone) {
                        break label42;
                     }
                     break;
                  case RIGHT:
                     if (mouseX >= this.width - zone) {
                        break label42;
                     }
                     break;
                  case TOP:
                     if (mouseY < zone) {
                        break label42;
                     }
                     break;
                  case BOTTOM:
                     if (mouseY >= this.height - zone) {
                        break label42;
                     }
                     break;
                  default:
                     throw new MatchException(null, null);
               }
            }

            var10000 = false;
            break label43;
         }

         var10000 = true;
      }

      boolean strip = var10000;
      return strip || onTab(drawer, mouseX, mouseY) || !isOverWorld(mouseX, mouseY);
   }

   private void updateDrawer(InventoryDrawer drawer, double mouseX, double mouseY) {
      long now = Util.getNanos();
      float dt = Math.min((float)(now - this.lastFrame) / 1.0E9F, 0.1F);
      this.lastFrame = now;
      FocusInput input = FocusInput.get();
      boolean wasOpen = input.drawer().isOpen();
      input.drawer().update(drawer, dt, this.atDrawer(drawer, mouseX, mouseY), input.isHoldingObject());
      if (input.drawer().isOpen() != wasOpen) {
         ClientStation station = FocusController.get().station();
         if (station != null) {
            station.onEvent(new SceneEvent.InventoryDrawer(input.drawer().isOpen()));
         }
      }

      this.layoutDrawer(drawer, drawerOut());
   }

   private static void pickCompact(double mouseX, double mouseY) {
      InventoryDrawer drawer = drawer();
      ClientStation station = FocusController.get().station();
      LocalPlayer player = Minecraft.getInstance().player;
      if (drawer != null && drawer.compact() && station != null && player != null) {
         if (compactFor != station) {
            compactFor = station;
            compactSlots.clear();
         }

         Inventory inventory = player.getInventory();
         Predicate<ItemStack> filter = station.inventoryFilter();
         boolean carrying = FocusInput.get().carried() != null || !player.containerMenu.getCarried().isEmpty();
         if (!carrying && isOverWorld(mouseX, mouseY)) {
            compactSlots.removeIf(slotx -> inventory.getItem(slotx).isEmpty() || !filter.test(inventory.getItem(slotx)));
         }

         for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && filter.test(stack) && !compactSlots.contains(slot)) {
               compactSlots.add(slot);
            }
         }

         if (carrying && compactSlots.stream().noneMatch(slotx -> inventory.getItem(slotx).isEmpty())) {
            for (int slot = 0; slot < 36; slot++) {
               if (inventory.getItem(slot).isEmpty()) {
                  compactSlots.add(slot);
                  break;
               }
            }
         }
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int realMouseX, int realMouseY, float partialTick) {
      if (FocusController.get().holdsScreen()) {
         SmoothPass.draw();
         int pointerX = forcedMouse != null ? (int)forcedMouse[0] : realMouseX;
         int pointerY = forcedMouse != null ? (int)forcedMouse[1] : realMouseY;
         lastMouseX = pointerX;
         lastMouseY = pointerY;
         boolean covered = covers(pointerX, pointerY);
         this.renderScreen(graphics, covered ? -10000 : pointerX, covered ? -10000 : pointerY);
         if (overlay != null && (!overlay.beside() || !isBare())) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0F, 0.0F);
            overlay.render(graphics, pointerX, pointerY, partialTick);
            graphics.pose().popMatrix();
         }
      }
   }

   private void renderScreen(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      InventoryDrawer drawer = drawer();
      if (keepsHotbar()) {
         LocalPlayer player = Minecraft.getInstance().player;
         boolean carrying = FocusInput.get().carried() != null || !player.containerMenu.getCarried().isEmpty();
         HotbarLayout.update(FocusController.get().station(), player.getInventory(), drawer.extraRows(), drawer.emptySlot() || carrying);
         panelLeft = Integer.MIN_VALUE;
         panelTop = Integer.MIN_VALUE;
      } else {
         pickCompact(mouseX, mouseY);
         this.layout();
         if (drawer != null) {
            this.updateDrawer(drawer, mouseX, mouseY);
         }
      }

      FocusInput input = FocusInput.get();
      int hoveredSlot = slotAt(mouseX, mouseY);
      input.mouseMoved(mouseX, mouseY, hoveredSlot);
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         if (isBare()) {
            input.gains().hide();
            this.renderCarried(graphics, input, mouseX, mouseY, true);
         } else {
            this.renderGlanceHints(graphics, input, mouseX, mouseY);
            if (drawer != null) {
               this.renderDrawer(graphics, drawer, player.getInventory(), hoveredSlot, mouseX, mouseY);
            } else if (panelTop != Integer.MIN_VALUE) {
               this.renderPanel(graphics, player.getInventory(), hoveredSlot);
            }

            this.renderGains(graphics, input);
            this.renderMeter(graphics, input, mouseX, mouseY);
            this.renderCaption(graphics);
            if (!this.renderCarried(graphics, input, mouseX, mouseY, false) && !input.isBusy()) {
               if (drawer != null && onTab(drawer, mouseX, mouseY)) {
                  graphics.setTooltipForNextFrame(this.font, Component.translatable("container.inventory"), mouseX, mouseY);
               } else {
                  ItemStack extra = keepsHotbar() ? HotbarLayout.hoveredExtraStack() : ItemStack.EMPTY;
                  if (!extra.isEmpty()) {
                     graphics.setTooltipForNextFrame(this.font, extra, mouseX, mouseY);
                  } else {
                     int inventorySlot = hoveredSlot >= 0 ? hoveredSlot : input.hoveredInventorySlot();
                     if (inventorySlot >= 0) {
                        ItemStack stack = player.getInventory().getItem(inventorySlot);
                        if (!stack.isEmpty()) {
                           graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
                        }
                     } else {
                        NodeInstance node = input.hovered();
                        ClientStation station = FocusController.get().station();
                        if (node != null && station != null) {
                           ItemStack shown = itemOf(station, node);
                           Component text = node.tooltip();
                           if (!shown.isEmpty()) {
                              graphics.setTooltipForNextFrame(this.font, shown, mouseX, mouseY);
                           } else if (text != null && !text.getString().isEmpty()) {
                              graphics.setTooltipForNextFrame(this.font, this.font.split(text, 200), mouseX, mouseY);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean renderCarried(GuiGraphicsExtractor graphics, FocusInput input, int mouseX, int mouseY, boolean bare) {
      FocusInput.Carried carried = input.carried();
      if (carried == null) {
         return false;
      }

      boolean preview = carried.preview() != null;
      if (preview ? !bare : !carried.inWorld()) {
         graphics.pose().pushMatrix();
         graphics.pose().translate(0.0F, 0.0F);
         if (preview) {
            graphics.itemDecorations(this.font, carried.stack(), mouseX - 8, mouseY - 8);
         } else {
            graphics.item(carried.stack(), mouseX - 8, mouseY - 8);
            if (!bare) {
               int left = input.spreadLeft();
               graphics.itemDecorations(
                  this.font, carried.stack(), mouseX - 8, mouseY - 8, left >= 0 ? (left == 0 ? ChatFormatting.YELLOW + "0" : String.valueOf(left)) : null
               );
            }
         }

         graphics.pose().popMatrix();
         return true;
      } else {
         return true;
      }
   }

   private void renderCaption(GuiGraphicsExtractor graphics) {
      ClientStation station = FocusController.get().station();
      Component text = station == null ? null : station.caption();
      if (text != null && station.scene() != null) {
         CaptionOptions look = station.scene().definition().captions();
         int alpha = Math.round(station.captionAlpha() * 255.0F);
         if (alpha >= 8) {
            int textWidth = this.font.width(text);
            int x = (this.width - textWidth) / 2;
            int y = look.edge() == CaptionOptions.Edge.TOP ? 10 : this.height - 10 - 9;
            int background = (look.background() >>> 24) * alpha / 255;
            if (background > 0) {
               graphics.fill(x - 6, y - 4, x + textWidth + 6, y + 9 + 3, background << 24 | look.background() & 16777215);
            }

            graphics.text(this.font, text, x, y, (look.color() >>> 24) * alpha / 255 << 24 | look.color() & 16777215, true);
         }
      }
   }

   private void renderGlanceHints(GuiGraphicsExtractor graphics, FocusInput input, int mouseX, int mouseY) {
      ClientStation station = FocusController.get().station();
      if (station != null && station.scene() != null && FocusController.get().isInteractive() && !input.isHoldingObject()) {
         float u = (float)mouseX / this.width;
         float v = (float)mouseY / this.height;
         Glance look = input.look();
         CameraGlance current = look.current();
         float away = look.amount();

         for (CameraGlance glance : station.scene().definition().camera().glances()) {
            if (glance.hint() && !glance.edge().isEmpty()) {
               if (current == null) {
                  this.renderHint(graphics, glance.hintColor(), glance.edge().get(), glance.zone(), 1.0F - away, 0.35F, u, v);
               } else if (current == glance && glance.backZone() > 0.0F) {
                  this.renderHint(graphics, glance.hintColor(), Glance.opposite(glance.edge().get()), glance.backZone(), away, 0.35F, u, v);
               }
            }
         }

         if (input.mayGoOver()) {
            for (Neighbors.Neighbor neighbor : input.neighbors().found().values()) {
               if (neighbor.rules().hint() && neighbor.pointer()) {
                  this.renderHint(graphics, neighbor.rules().hintColor(), neighbor.edge(), neighbor.rules().zone(), 1.0F - away, 0.0F, u, v);
               }
            }
         }
      }
   }

   private void renderHint(GuiGraphicsExtractor graphics, int hintColor, InventoryDrawer.Side edge, float zone, float shown, float faint, float u, float v) {
      float near = 1.0F - Math.min(1.0F, Math.max(0.0F, (Glance.distance(edge, u, v) - zone) / 0.3F));
      float strength = shown * (faint + (1.0F - faint) * near);
      int alpha = Math.round((hintColor >>> 24) * strength);
      if (alpha >= 4) {
         int color = alpha << 24 | hintColor & 16777215;
         boolean horizontal = edge == InventoryDrawer.Side.TOP || edge == InventoryDrawer.Side.BOTTOM;
         int length = horizontal ? this.width : this.height;
         int across = horizontal ? this.height : this.width;
         boolean far = edge == InventoryDrawer.Side.BOTTOM || edge == InventoryDrawer.Side.RIGHT;

         for (int i = -7; i <= 7; i++) {
            int depth = 5 + Math.abs(i) / 2;
            int from = far ? across - depth - 2 : depth;
            int along = length / 2 + i;
            if (horizontal) {
               graphics.fill(along, from, along + 1, from + 2, color);
            } else {
               graphics.fill(from, along, from + 2, along + 1, color);
            }
         }
      }
   }

   private void renderDrawer(GuiGraphicsExtractor graphics, InventoryDrawer drawer, Inventory inventory, int hoveredSlot, int mouseX, int mouseY) {
      graphics.pose().pushMatrix();
      graphics.pose().translate(0.0F, 0.0F);
      if (keepsHotbar()) {
         HotbarLayout.render(graphics, this.font, FocusController.get().station(), inventory, hoveredSlot, mouseX, mouseY);
         graphics.pose().popMatrix();
      } else {
         if (drawerOut() > 0.0F) {
            if (drawer.style() != InventoryDrawer.Style.MINIMAL && !drawer.compact()) {
               this.renderPanel(graphics, inventory, hoveredSlot);
            } else {
               this.renderMinimal(graphics, drawer, inventory, hoveredSlot);
            }
         }

         this.renderTab(graphics, drawer, mouseX, mouseY);
         graphics.pose().popMatrix();
      }
   }

   private void renderTab(GuiGraphicsExtractor graphics, InventoryDrawer drawer, int mouseX, int mouseY) {
      if (!drawer.alwaysOpen()) {
         int[] tab = tab(drawer);
         boolean lit = onTab(drawer, mouseX, mouseY) || FocusInput.get().drawer().isPinned();
         boolean minimal = drawer.style() == InventoryDrawer.Style.MINIMAL;
         int background = minimal ? drawer.background() : -3750202;
         graphics.fill(tab[0], tab[1], tab[0] + tab[2], tab[1] + tab[3], background);
         if (minimal) {
            if (lit) {
               graphics.fill(tab[0], tab[1], tab[0] + tab[2], tab[1] + tab[3], 822083583);
            }
         } else {
            graphics.fill(tab[0], tab[1], tab[0] + tab[2], tab[1] + 1, -1);
            graphics.fill(tab[0], tab[1], tab[0] + 1, tab[1] + tab[3], -1);
            graphics.fill(tab[0], tab[1] + tab[3] - 1, tab[0] + tab[2], tab[1] + tab[3], -11184811);
            graphics.fill(tab[0] + tab[2] - 1, tab[1], tab[0] + tab[2], tab[1] + tab[3], -11184811);
            if (lit) {
               graphics.fill(tab[0] + 1, tab[1] + 1, tab[0] + tab[2] - 1, tab[1] + tab[3] - 1, 1090519039);
            }
         }

         int x = tab[0] + (tab[2] - 16) / 2;
         int y = tab[1] + (tab[3] - 16) / 2;
         if (drawer.iconTexture().isPresent()) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, drawer.iconTexture().get(), x, y, 0.0F, 0.0F, 16, 16, 16, 16);
         } else {
            graphics.item(new ItemStack(drawer.icon()), x, y);
         }
      }
   }

   private void renderMinimal(GuiGraphicsExtractor graphics, InventoryDrawer drawer, Inventory inventory, int hoveredSlot) {
      graphics.fill(panelLeft, panelY(), panelLeft + panelWidth, panelTop + panelHeight, drawer.background());

      for (int slot = 0; slot < 36; slot++) {
         int[] center = slotCenter(slot);
         if (center[0] != -10000) {
            graphics.fill(center[0] - 8, center[1] - 8, center[0] + 8, center[1] + 8, drawer.slotColor());
         }
      }

      if (keepsEmptySlot(drawer)) {
         int x = panelLeft + 3 + 9;
         int y = panelTop + 3 + 9;
         graphics.fill(x - 8, y - 8, x + 8, y + 8, drawer.slotColor());
      }

      this.renderSlots(graphics, inventory, hoveredSlot);
   }

   private void renderMeter(GuiGraphicsExtractor graphics, FocusInput input, int mouseX, int mouseY) {
      FocusInput.Meter meter = input.pourMeter();
      if (meter != null) {
         int x = mouseX + 12;
         int y = mouseY - 13;
         int fill = Math.round(meter.fill() * 26.0F);
         graphics.fill(x - 1, y - 1, x + 3 + 1, y + 26 + 1, -1610612736);
         graphics.fill(x, y + 26 - fill, x + 3, y + 26, 0xFF000000 | meter.color());
      }
   }

   private void renderPanel(GuiGraphicsExtractor graphics, Inventory inventory, int hoveredSlot) {
      graphics.blit(RenderPipelines.GUI_TEXTURED, PANEL, panelLeft, panelTop, 0.0F, 0.0F, 176, 3, 256, 256);
      graphics.blit(RenderPipelines.GUI_TEXTURED, PANEL, panelLeft, panelTop + 3, 0.0F, 125.0F, 176, 97, 256, 256);
      graphics.text(this.font, Component.translatable("container.inventory"), panelLeft + 8, panelTop + 3 + 3, 4210752, false);
      this.renderSlots(graphics, inventory, hoveredSlot);
   }

   private void renderSlots(GuiGraphicsExtractor graphics, Inventory inventory, int hoveredSlot) {
      for (int slot = 0; slot < 36; slot++) {
         int[] center = slotCenter(slot);
         if (center[0] != -10000) {
            int x = center[0] - 8;
            int y = center[1] - 8;
            ItemStack stack = inventory.getItem(slot);
            ItemStack spread = FocusInput.get().spreadPreview(new StationAction.Target.Inventory(slot));
            if (!spread.isEmpty()) {
               stack = spread;
            }

            if (!stack.isEmpty()) {
               float scale = FocusInput.get().gains().slotScale(slot);
               graphics.pose().pushMatrix();
               graphics.pose().translate(center[0], center[1]);
               graphics.pose().scale(scale, scale);
               graphics.item(stack, -8, -8);
               graphics.itemDecorations(this.font, stack, -8, -8);
               graphics.pose().popMatrix();
            }

            if (slot == hoveredSlot || FocusInput.get().isSpreadTarget(new StationAction.Target.Inventory(slot))) {
               graphics.fillGradient(x, y, x + 16, y + 16, -2130706433, -2130706433);
            }
         }
      }
   }

   private static ItemStack itemOf(ClientStation station, NodeInstance instance) {
      NodeDefinition node = instance.definition();
      if (node.slot().isPresent()) {
         return station.state().getItem(node.slot().get().slot());
      } else {
         return node.output().isPresent() ? station.state().getOutput(node.output().get().output()) : instance.tooltipItem();
      }
   }

   private static int slotAt(double mouseX, double mouseY) {
      if (isBare()) {
         return -1;
      }

      if (keepsHotbar()) {
         return HotbarLayout.slotAt(FocusController.get().station(), Minecraft.getInstance().player.getInventory(), mouseX, mouseY);
      }

      InventoryDrawer drawer = drawer();
      if (drawer != null && onTab(drawer, mouseX, mouseY)) {
         return -2;
      }

      if (isOverWorld(mouseX, mouseY)) {
         return -1;
      }

      for (int slot = 0; slot < 36; slot++) {
         int[] center = slotCenter(slot);
         if (mouseX >= center[0] - 9 && mouseX < center[0] + 9 && mouseY >= center[1] - 9 && mouseY < center[1] + 9) {
            return slot;
         }
      }

      return -2;
   }

   static boolean shift() {
      return forceShift || Minecraft.getInstance().hasShiftDown();
   }

   public static boolean shiftDown() {
      return shift();
   }

   static boolean control() {
      return forceControl || Minecraft.getInstance().hasControlDown();
   }

   static int containerButton(MouseButtonEvent event) {
      return event.button();
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mouseX = event.x();
      double mouseY = event.y();
      int button = containerButton(event);
      if (covers(mouseX, mouseY)) {
         if (!overlay.mouseClicked(mouseX, mouseY, button) && !overlay.beside()) {
            showOverlay(null);
         }

         return true;
      } else {
         InventoryDrawer drawer = drawer();
         if (drawer != null && onTab(drawer, mouseX, mouseY) && !FocusInput.get().isBusy()) {
            FocusInput.get().drawer().togglePin();
            return true;
         }

         if ((button == 0 || button == 1)
            && keepsHotbar()
            && !isBare()
            && !FocusInput.get().isBusy()
            && HotbarLayout.clickExtra(FocusController.get().station(), mouseX, mouseY, button, shift())) {
            return true;
         }

         if (button != 0 && button != 1) {
            FocusInput.get().mouseMoved(mouseX, mouseY, slotAt(mouseX, mouseY));
            FocusInput.get().menuPick(event);
         } else {
            FocusInput.get().press(mouseX, mouseY, button, shift(), slotAt(mouseX, mouseY));
         }

         return true;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      FocusInput.get().drag(event.x(), event.y(), slotAt(event.x(), event.y()));
      return true;
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      FocusInput.get().release(event.x(), event.y(), containerButton(event), slotAt(event.x(), event.y()));
      return true;
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double amount) {
      if (covers(mouseX, mouseY)) {
         overlay.mouseScrolled(mouseX, mouseY, amount);
         return true;
      }

      if (keepsHotbar() && !isBare() && HotbarLayout.scrollExtras(mouseX, mouseY, amount)) {
         return true;
      }

      FocusInput.get().scroll(mouseX, mouseY, amount);
      return true;
   }

   public void mouseMoved(double mouseX, double mouseY) {
      lastMouseX = mouseX;
      lastMouseY = mouseY;
      if (covers(mouseX, mouseY)) {
         FocusInput.get().mouseMoved(-10000.0, -10000.0, -1);
      } else {
         FocusInput.get().mouseMoved(mouseX, mouseY, slotAt(mouseX, mouseY));
      }
   }

   public boolean keyPressed(KeyEvent event) {
      int keyCode = event.key();
      boolean inventoryKey = Minecraft.getInstance().options.keyInventory.matches(event);
      if (!takesKeys() || keyCode != InputConstants.KEY_ESCAPE && !inventoryKey) {
         ClientStation keyed = FocusController.get().station();
         if (!takesKeys() && keyed != null && keyed.key(keyCode, event.scancode(), event.modifiers())) {
            return true;
         } else if (Minecraft.getInstance().options.keyToggleGui.matches(event) && !takesKeys()) {
            return !this.heldKeys.add(keyCode) || FocusController.get().toggleInterface();
         } else if (inventoryKey) {
            this.onClose();
            return true;
         } else if (FocusInput.get().menuKey(event, event.hasControlDown())) {
            return true;
         } else if (keyCode == InputConstants.KEY_TAB && FocusInput.get().toggleInventory()) {
            return true;
         } else {
            InventoryDrawer.Side edge = edgeOf(event);
            if (edge != null && FocusController.get().orbitTakesKeys()) {
               return true;
            } else if (edge != null && !this.heldKeys.add(keyCode)) {
               return true;
            } else if (edge != null && FocusInput.get().goOverByKey(edge)) {
               return true;
            } else if (keyCode == InputConstants.KEY_ESCAPE && drawer() != null && FocusInput.get().drawer().isPinned()) {
               FocusInput.get().drawer().setPinned(false);
               return true;
            } else {
               return super.keyPressed(event);
            }
         }
      } else {
         showOverlay(null);
         return true;
      }
   }

   public boolean charTyped(CharacterEvent event) {
      ClientStation keyed = FocusController.get().station();
      return !takesKeys() && keyed != null && Character.isBmpCodePoint(event.codepoint()) && keyed.typed((char)event.codepoint(), 0)
         ? true
         : super.charTyped(event);
   }

   private static InventoryDrawer.Side edgeOf(KeyEvent event) {
      int keyCode = event.key();
      Options options = Minecraft.getInstance().options;
      if (keyCode == InputConstants.KEY_LEFT || options.keyLeft.matches(event)) {
         return InventoryDrawer.Side.LEFT;
      } else if (keyCode == InputConstants.KEY_RIGHT || options.keyRight.matches(event)) {
         return InventoryDrawer.Side.RIGHT;
      } else if (keyCode == InputConstants.KEY_UP || options.keyUp.matches(event)) {
         return InventoryDrawer.Side.TOP;
      } else {
         return keyCode != InputConstants.KEY_DOWN && !options.keyDown.matches(event) ? null : InventoryDrawer.Side.BOTTOM;
      }
   }

   public void tick() {
      super.tick();
      if (Minecraft.getInstance().options.keyInventory.consumeClick()) {
         while (Minecraft.getInstance().options.keyInventory.consumeClick()) {
         }

         if (takesKeys()) {
            showOverlay(null);
         } else {
            this.onClose();
         }
      }
   }

   public void onClose() {
      if (FocusController.get().holdsScreen()) {
         FocusController.get().requestExit();
      } else {
         Minecraft.getInstance().gui.setScreen(null);
      }
   }

   public boolean keyReleased(KeyEvent event) {
      this.heldKeys.remove(event.key());
      return super.keyReleased(event);
   }

   public void removed() {
      Minecraft.getInstance().onTextInputFocusChange(this, false);
      SmoothPass.release();
      showOverlay(null);
      VrSupport.textInput(false);
      panelLeft = Integer.MIN_VALUE;
      panelTop = Integer.MIN_VALUE;
   }
}
