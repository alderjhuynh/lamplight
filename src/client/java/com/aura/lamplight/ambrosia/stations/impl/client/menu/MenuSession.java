package com.aura.lamplight.ambrosia.stations.impl.client.menu;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.client.MenuAccess;
import com.aura.lamplight.ambrosia.stations.api.client.MenuRefusal;
import com.aura.lamplight.ambrosia.stations.api.state.SlotRef;
import com.aura.lamplight.ambrosia.stations.api.state.SlotStorage;
import com.aura.lamplight.ambrosia.stations.api.station.MenuBinding;
import com.aura.lamplight.ambrosia.stations.api.station.StationType;
import com.aura.lamplight.ambrosia.stations.impl.action.StationAction;
import com.aura.lamplight.ambrosia.stations.impl.client.ClientStation;
import com.aura.lamplight.ambrosia.stations.impl.client.StationsClientRuntime;
import com.aura.lamplight.ambrosia.stations.impl.client.focus.FocusController;
import com.aura.lamplight.ambrosia.stations.impl.client.hands.HandsSession;
import com.aura.lamplight.ambrosia.stations.impl.menu.MenuClicks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.level.block.state.BlockState;

public final class MenuSession implements MenuAccess {
   private static final MenuSession INSTANCE = new MenuSession();
   private boolean handingOver;
   private MenuSession.Expect expect;
   private MenuSession.Claimed claimed;
   private final Deque<MenuSession.Stale> stale = new ArrayDeque<>();
   private int staleOpen = -1;
   private MenuSession.PendingUse pendingUse;
   private ClientStation station;
   private MenuBinding binding;
   private AbstractContainerMenu menu;
   private boolean shortLogged;
   private boolean serverDone;
   private int openedAt;
   private int ticks;
   private final Deque<Integer> autoMoves = new ArrayDeque<>();
   private int lastAutoTick = -1;
   private final Map<BlockPos, BlockState> otherMenus = new HashMap<>();

   private MenuSession() {
   }

   public static MenuSession get() {
      return INSTANCE;
   }

   public void arm(ClientStation target) {
      if (this.expect != null) {
         this.stale.add(new MenuSession.Stale(this.expect.binding(), this.expect.armedAt()));
      }

      this.expect = new MenuSession.Expect(target, target.type().menuBinding(), this.ticks);
      this.claimed = null;
      this.autoMoves.clear();
   }

   public void claimed(StationType type, BlockPos pos) {
      this.claimed = new MenuSession.Claimed(type, pos.immutable(), type.menuBinding(), this.ticks);
   }

   public void useNext(ClientStation target, Runnable use) {
      this.pendingUse = null;
      if (this.expect == null && this.stale.isEmpty()) {
         this.arm(target);
         use.run();
      } else {
         this.pendingUse = new MenuSession.PendingUse(target, use);
      }
   }

   private void sendPendingUse() {
      if (this.pendingUse != null && this.expect == null && this.stale.isEmpty()) {
         MenuSession.PendingUse next = this.pendingUse;
         this.pendingUse = null;
         this.arm(next.station());
         next.use().run();
      }
   }

   public boolean isOpenAt(ClientStation target) {
      return this.station == target && this.menu != null;
   }

   public boolean onOpenScreen(MenuType<?> type, int containerId) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         return false;
      }

      this.expireStale();
      MenuSession.Stale old = this.stale.peekFirst();
      if (old != null && old.binding().accepts(type)) {
         this.stale.removeFirst();
         if (this.expect != null) {
            this.staleOpen = containerId;
            return true;
         } else {
            player.connection.send(new ServerboundContainerClosePacket(containerId));
            this.staleOpen = -1;
            this.sendPendingUse();
            return true;
         }
      } else {
         MenuSession.Expect wanted = this.expect;
         if (this.menu != null) {
            this.serverDone = true;
         }

         MenuSession.Claimed late = this.claimed;
         this.claimed = null;
         if (wanted == null && late != null && this.ticks - late.at() <= late.binding().openTimeoutTicks() && late.binding().accepts(type)) {
            ClientStation opened = StationsClientRuntime.openClaimed(player, late.type(), late.pos());
            if (opened != null) {
               this.autoMoves.clear();
               wanted = new MenuSession.Expect(opened, late.binding(), this.ticks);
            }
         }

         if (wanted == null) {
            return false;
         }

         this.expect = null;
         this.staleOpen = -1;
         if (!wanted.binding().accepts(type)) {
            BlockPos pos = wanted.station().pos();
            this.otherMenus.put(pos, player.level().getBlockState(pos));
            StationsMod.LOGGER
               .info(
                  "Station {} at {} was answered with menu {}: the block is left to it",
                  new Object[]{wanted.station().type().id(), pos, BuiltInRegistries.MENU.getKey(type)}
               );
            wanted.station().menuRefused(MenuRefusal.OTHER_MENU);
            FocusController.get().stepAside(pos);
            HandsSession.closedByServer(pos);
            return false;
         }

         if (this.menu != null) {
            this.drop();
         }

         this.take(player, type.create(containerId, player.getInventory()), wanted.station(), wanted.binding());
         return true;
      }
   }

   public boolean onMountScreen(Entity entity, AbstractContainerMenu opened) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null || entity == null || opened == null) {
         return false;
      }

      if (this.menu != null) {
         this.serverDone = true;
         if (this.station != null && this.station.isEntity() && this.station.entityFrame().entity() == entity.getId() && HandsSession.station() == this.station
            )
          {
            this.handingOver = true;

            try {
               HandsSession.closedByServer(this.station.pos());
            } finally {
               this.handingOver = false;
            }

            player.connection.send(new ServerboundContainerClosePacket(opened.containerId));
            player.containerMenu = player.inventoryMenu;
            return true;
         } else {
            return false;
         }
      } else {
         ClientStation at = StationsClientRuntime.openMount(player, entity);
         if (at == null) {
            return false;
         }

         this.staleOpen = -1;
         this.take(player, opened, at, at.type().menuBinding());
         return true;
      }
   }

   private void take(LocalPlayer player, AbstractContainerMenu opened, ClientStation at, MenuBinding with) {
      this.menu = opened;
      this.serverDone = false;
      this.shortLogged = false;
      player.containerMenu = this.menu;
      this.station = at;
      this.binding = with;
      this.openedAt = this.ticks;
      this.lastAutoTick = -1;

      for (String group : groups(this.binding)) {
         this.station.state().bindSlots(group, new MenuSession.MenuStorage(this, this.station, group, this.binding.groupSize(group)));
      }

      this.poll();
      FocusController.get().confirm(this.station);
      HandsSession.confirm(this.station);
      this.station.menuOpened();
   }

   public void leave(ClientStation left) {
      if (this.pendingUse != null && this.pendingUse.station() == left) {
         this.pendingUse = null;
      }

      if (this.expect != null && this.expect.station() == left) {
         this.stale.add(new MenuSession.Stale(this.expect.binding(), this.expect.armedAt()));
         this.expect = null;
      }

      if (this.station == left && this.menu != null) {
         LocalPlayer player = Minecraft.getInstance().player;
         if (this.handingOver) {
            this.drop();
         } else {
            if (player != null && !this.serverDone) {
               player.connection.send(new ServerboundContainerClosePacket(this.menu.containerId));
            }

            if (player != null && player.containerMenu == this.menu) {
               this.menu.removed(player);
               player.containerMenu = player.inventoryMenu;
            }

            if (this.serverDone) {
               this.station.menuRefused(MenuRefusal.CLOSED_BY_SERVER);
            }

            this.drop();
         }
      }
   }

   public void onServerClose() {
      if (this.menu != null) {
         this.serverDone = true;
      }
   }

   public boolean beyondMenu(int containerId, int slot) {
      AbstractContainerMenu open = this.takenMenu(containerId);
      if (open != null && slot >= open.slots.size()) {
         this.noteShort(open, slot + 1);
         return true;
      } else {
         return false;
      }
   }

   public boolean fitContents(int containerId, int stateId, List<ItemStack> items, ItemStack carried) {
      AbstractContainerMenu open = this.takenMenu(containerId);
      if (open != null && items.size() > open.slots.size()) {
         this.noteShort(open, items.size());
         open.initializeContents(stateId, items.subList(0, open.slots.size()), carried);
         return true;
      } else {
         return false;
      }
   }

   private AbstractContainerMenu takenMenu(int containerId) {
      LocalPlayer player = Minecraft.getInstance().player;
      return this.menu != null && player != null && player.containerMenu == this.menu && this.menu.containerId == containerId ? this.menu : null;
   }

   private void noteShort(AbstractContainerMenu open, int serverSlots) {
      if (!this.shortLogged) {
         this.shortLogged = true;
         StationsMod.LOGGER
            .info(
               "Station {}: the server's menu has at least {} slots, this one {}; another mod adds slots with the menu's screen, and the extra ones are left out",
               new Object[]{this.station.type().id(), serverSlots, open.slots.size()}
            );
      }
   }

   public boolean answeredElsewhere(BlockPos pos, BlockState state) {
      BlockState then = this.otherMenus.get(pos);
      if (then == null) {
         return false;
      } else if (then != state) {
         this.otherMenus.remove(pos);
         return false;
      } else {
         return true;
      }
   }

   public void reset() {
      this.otherMenus.clear();
      this.expect = null;
      this.claimed = null;
      this.stale.clear();
      this.pendingUse = null;
      this.menu = null;
      this.station = null;
      this.binding = null;
      this.autoMoves.clear();
   }

   private void drop() {
      ClientStation was = this.station;
      this.menu = null;
      this.station = null;
      this.binding = null;
      this.autoMoves.clear();
      if (was != null) {
         was.state().pollStorages();
      }
   }

   public void tick() {
      this.ticks++;
      this.expireStale();
      if (this.expect != null && this.ticks - this.expect.armedAt() > this.expect.binding().openTimeoutTicks()) {
         MenuSession.Expect late = this.expect;
         this.expect = null;
         this.refuse(late.station(), MenuRefusal.TIMEOUT);
      }

      if (this.expect == null && this.staleOpen >= 0) {
         LocalPlayer player = Minecraft.getInstance().player;
         if (player != null && this.menu == null) {
            player.connection.send(new ServerboundContainerClosePacket(this.staleOpen));
         }

         this.staleOpen = -1;
      }

      this.sendPendingUse();
      if (this.menu != null) {
         this.poll();
         if (!this.autoMoves.isEmpty() && this.ticks - this.openedAt >= this.binding.autoDelayTicks() && this.lastAutoTick != this.ticks) {
            this.lastAutoTick = this.ticks;
            int slot = MenuClicks.inventorySlot(this.menu, Minecraft.getInstance().player.getInventory(), this.autoMoves.removeFirst());
            if (slot >= 0) {
               this.send(new MenuClicks.Click(slot, 0, ContainerInput.QUICK_MOVE));
            }
         }
      }
   }

   private void expireStale() {
      Iterator<MenuSession.Stale> iterator = this.stale.iterator();

      while (iterator.hasNext()) {
         MenuSession.Stale old = iterator.next();
         if (this.ticks - old.armedAt() > old.binding().openTimeoutTicks()) {
            iterator.remove();
         }
      }
   }

   private void refuse(ClientStation target, MenuRefusal why) {
      target.menuRefused(why);
      FocusController.get().abort(target.pos());
      HandsSession.closedByServer(target.pos());
   }

   private void poll() {
      if (this.station != null && this.menu != null) {
         this.station.state().pollStorages();

         for (Entry<String, Integer> output : this.binding.outputs().entrySet()) {
            ItemStack now = this.menu.getSlot(output.getValue()).getItem();
            if (!ItemStack.matches(this.station.state().getOutput(output.getKey()), now)) {
               this.station.state().setOutput(output.getKey(), now.copy());
            }
         }
      }
   }

   public boolean mayPlace(ClientStation shownAt, SlotRef ref, ItemStack stack) {
      if (this.menu != null && this.binding != null && shownAt == this.station) {
         int slot = this.binding.menuSlot(this.menu, ref.group(), ref.index());
         return slot >= 0 && slot < this.menu.slots.size() && !MenuClicks.isStationSlot(this.menu, slot)
            ? false
            : slot < 0 || slot >= this.menu.slots.size() || this.menu.getSlot(slot).mayPlace(stack);
      } else {
         return true;
      }
   }

   ItemStack slotItem(ClientStation shownAt, int menuSlot) {
      return this.menu != null && shownAt == this.station && MenuClicks.isStationSlot(this.menu, menuSlot)
         ? this.menu.getSlot(menuSlot).getItem()
         : ItemStack.EMPTY;
   }

   public boolean perform(ClientStation target, StationAction action) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (this.station == target && this.menu != null && player != null && player.containerMenu == this.menu) {
         List<MenuClicks.Click> clicks = MenuClicks.of(this.menu, this.binding, player.getInventory(), action);
         return this.sendAll(clicks);
      } else {
         return false;
      }
   }

   public boolean click(ClientStation target, StationAction.Target where, int button, ContainerInput type) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (this.station == target && this.menu != null && player != null && player.containerMenu == this.menu) {
         int slot = where == null ? -999 : MenuClicks.slotOf(this.menu, this.binding, player.getInventory(), where);
         if (slot < 0 && slot != -999 && where instanceof StationAction.Target.Inventory inventory && inventory.index() == 40) {
            return this.sendAll(this.offhandKey(player, button, type));
         } else {
            return slot < 0 && slot != -999 ? false : this.sendAll(List.of(new MenuClicks.Click(slot, button, type)));
         }
      } else {
         return false;
      }
   }

   public boolean wheel(ClientStation target, StationAction.Target where, double amount) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (this.station == target
         && this.menu != null
         && player != null
         && player.containerMenu == this.menu
         && this.menu.getCarried().isEmpty()
         && amount != 0.0) {
         Inventory inventory = player.getInventory();
         int at = MenuClicks.slotOf(this.menu, this.binding, inventory, where);
         if (at >= 0 && !this.binding.outputs().containsValue(at)) {
            ItemStack here = this.menu.getSlot(at).getItem();
            if (here.isEmpty()) {
               return false;
            }

            boolean inInventory = where instanceof StationAction.Target.Inventory;
            int other = amount < 0.0 ? this.placeFor(here, !inInventory, at, inventory) : this.sourceOf(here, !inInventory, at, inventory);
            if (other < 0) {
               return false;
            }

            int from = amount < 0.0 ? at : other;
            int to = amount < 0.0 ? other : at;
            return this.sendAll(
               List.of(
                  new MenuClicks.Click(from, 0, ContainerInput.PICKUP),
                  new MenuClicks.Click(to, 1, ContainerInput.PICKUP),
                  new MenuClicks.Click(from, 0, ContainerInput.PICKUP)
               )
            );
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private List<Integer> side(boolean inventorySide, Inventory inventory) {
      List<Integer> slots = new ArrayList<>();
      if (inventorySide) {
         for (int i = 0; i < 36; i++) {
            int slot = MenuClicks.inventorySlot(this.menu, inventory, (i + 9) % 36);
            if (slot >= 0) {
               slots.add(slot);
            }
         }
      } else {
         for (String group : groups(this.binding)) {
            for (int i = 0; i < this.binding.groupSize(group); i++) {
               int slot = this.binding.menuSlot(this.menu, group, i);
               if (MenuClicks.isStationSlot(this.menu, slot) && !slots.contains(slot)) {
                  slots.add(slot);
               }
            }
         }
      }

      return slots;
   }

   private int placeFor(ItemStack stack, boolean inventorySide, int not, Inventory inventory) {
      int empty = -1;

      for (int slot : this.side(inventorySide, inventory)) {
         ItemStack there = this.menu.getSlot(slot).getItem();
         if (slot != not && this.menu.getSlot(slot).mayPlace(stack)) {
            if (there.isEmpty()) {
               empty = empty < 0 ? slot : empty;
            } else if (ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < there.getMaxStackSize()) {
               return slot;
            }
         }
      }

      return empty;
   }

   private int sourceOf(ItemStack stack, boolean inventorySide, int not, Inventory inventory) {
      if (stack.getCount() >= stack.getMaxStackSize()) {
         return -1;
      }

      for (int slot : this.side(inventorySide, inventory)) {
         if (slot != not && ItemStack.isSameItemSameComponents(this.menu.getSlot(slot).getItem(), stack)) {
            return slot;
         }
      }

      return -1;
   }

   private List<MenuClicks.Click> offhandKey(LocalPlayer player, int button, ContainerInput type) {
      Inventory inventory = player.getInventory();
      int offhand = 40;
      if (type == ContainerInput.SWAP && button >= 0 && button < 9) {
         int hotbar = MenuClicks.inventorySlot(this.menu, inventory, button);
         return hotbar < 0 ? List.of() : List.of(new MenuClicks.Click(hotbar, offhand, ContainerInput.SWAP));
      } else {
         int free = MenuClicks.freeSlot(this.menu, inventory);
         return type == ContainerInput.THROW && free >= 0
            ? List.of(
               new MenuClicks.Click(free, offhand, ContainerInput.SWAP),
               new MenuClicks.Click(free, button, ContainerInput.THROW),
               new MenuClicks.Click(free, offhand, ContainerInput.SWAP)
            )
            : List.of();
      }
   }

   private boolean sendAll(List<MenuClicks.Click> clicks) {
      if (clicks.isEmpty()) {
         return false;
      }

      String before = this.snapshot();

      for (MenuClicks.Click click : clicks) {
         this.send(click);
      }

      this.poll();
      return !before.equals(this.snapshot());
   }

   private String snapshot() {
      StringBuilder text = new StringBuilder();

      for (int i = 0; i < this.menu.slots.size(); i++) {
         ItemStack stack = this.menu.getSlot(i).getItem();
         text.append(stack.getCount()).append(stack.getItem()).append(';');
      }

      return text.append(this.menu.getCarried().getCount()).append(this.menu.getCarried().getItem()).toString();
   }

   private void send(MenuClicks.Click click) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.gameMode != null && minecraft.player != null && minecraft.player.containerMenu == this.menu) {
         try {
            minecraft.gameMode.handleContainerInput(this.menu.containerId, click.slot(), click.button(), click.type(), minecraft.player);
         } catch (RuntimeException e) {
            StationsMod.LOGGER.error("Menu click {} failed in {}", new Object[]{click, this.menu, e});
         }
      }
   }

   public MenuAccess accessFor(ClientStation target) {
      return this.station == target && this.menu != null ? this : null;
   }

   @Override
   public void showScreen(Function<AbstractContainerMenu, Screen> screen) {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      AbstractContainerMenu kept = this.menu;
      boolean hands = this.station != null && !this.station.isHeld() && HandsSession.station() == this.station;
      if (kept != null && this.station != null && player != null && !this.serverDone && (FocusController.get().station() == this.station || hands)) {
         Screen shown = screen.apply(kept);
         if (shown != null) {
            this.handingOver = true;

            try {
               if (hands) {
                  HandsSession.closedByServer(this.station.pos());
               } else {
                  FocusController.get().requestExit();
               }
            } finally {
               this.handingOver = false;
            }

            player.containerMenu = kept;
            minecraft.gui.setScreen(shown);
         }
      }
   }

   @Override
   public AbstractContainerMenu handle() {
      return this.menu;
   }

   @Override
   public int ticksOpen() {
      return this.menu == null ? 0 : this.ticks - this.openedAt;
   }

   @Override
   public void click(int menuSlot, int button, ContainerInput type) {
      if (this.menu != null) {
         this.sendAll(List.of(new MenuClicks.Click(menuSlot, button, type)));
      }
   }

   @Override
   public void quickMoveFromInventory(int inventorySlot) {
      this.autoMoves.add(inventorySlot);
   }

   @Override
   public void pressButton(int id) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (this.menu != null && player != null && player.containerMenu == this.menu && this.menu.clickMenuButton(player, id)) {
         player.connection.send(new ServerboundContainerButtonClickPacket(this.menu.containerId, id));
      }
   }

   @Override
   public void placeRecipe(RecipeDisplayId recipe, boolean all) {
      Minecraft minecraft = Minecraft.getInstance();
      if (this.menu != null && minecraft.player != null && minecraft.gameMode != null && minecraft.player.containerMenu == this.menu) {
         minecraft.gameMode.handlePlaceRecipe(this.menu.containerId, recipe, all);
      }
   }

   private static List<String> groups(MenuBinding binding) {
      List<String> groups = new ArrayList<>(binding.slots().keySet());
      groups.addAll(binding.mountExtras().keySet());
      return groups;
   }

   private record Claimed(StationType type, BlockPos pos, MenuBinding binding, int at) {
   }

   private record Expect(ClientStation station, MenuBinding binding, int armedAt) {
   }

   private record MenuStorage(MenuSession session, ClientStation shownAt, String group, int size) implements SlotStorage {
      @Override
      public ItemStack get(int index) {
         AbstractContainerMenu open = this.session.menu;
         return open == null ? ItemStack.EMPTY : this.session.slotItem(this.shownAt, this.session.binding.menuSlot(open, this.group, index));
      }

      @Override
      public void set(int index, ItemStack stack) {
      }
   }

   private record PendingUse(ClientStation station, Runnable use) {
   }

   private record Stale(MenuBinding binding, int armedAt) {
   }
}
