package com.aura.lamplight.patchwork.mousetweak;

import com.aura.lamplight.client.mixin.patchwork.mousetweak.AbstractContainerScreenAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public final class Handler {
    private static Screen openScreen = null;
    private static Slot oldSelectedSlot = null;
    private static boolean canDoLMBDrag = false;
    private static boolean canDoRMBDrag = false;
    private static boolean rmbTweakLeftOriginalSlot = false;

    private Handler() {}

    private static void updateScreen(Screen newScreen) {
        if (newScreen == openScreen) return;
        openScreen = newScreen;
        oldSelectedSlot = null;
        canDoLMBDrag = false;
        canDoRMBDrag = false;
        rmbTweakLeftOriginalSlot = false;
    }

    private static Slot getSlotUnderMouse(AbstractContainerScreen<?> screen, double x, double y) {
        com.aura.lamplight.client.mixin.patchwork.mousetweak.AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
        return accessor.patchwork$invokeGetHoveredSlot(x, y);
    }


    private static void clickSlot(AbstractContainerScreen<?> screen, Slot slot, int button, boolean shift) {
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
        ContainerInput input = shift ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP;
        accessor.patchwork$invokeSlotClicked(slot, slot.index, button, input);
    }

    private static boolean disableRMBDraggingFunctionality(AbstractContainerScreen<?> screen) {
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
        accessor.patchwork$setSkipNextRelease(true);
        if (accessor.patchwork$getIsQuickCrafting() && accessor.patchwork$getQuickCraftingButton() == 1) {
            accessor.patchwork$setIsQuickCrafting(false);
            return true;
        }
        return false;
    }

    private static boolean isCraftingOutput(Slot slot) {
        return slot instanceof ResultSlot || slot instanceof FurnaceResultSlot || slot instanceof MerchantResultSlot;
    }

    private static boolean isIgnored(Slot slot) {
        return false;
    }

    private static boolean areStacksCompatible(ItemStack a, ItemStack b) {
        return a.isEmpty() || b.isEmpty() || (ItemStack.isSameItem(a, b) && ItemStack.isSameItemSameComponents(a, b));
    }

    private static boolean isShiftDown() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() == null) return false;
        return InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT) || InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    private static void rmbTweakMaybeClickSlot(AbstractContainerScreen<?> screen, Slot slot, ItemStack stackOnMouse) {
        if (slot == null) return;
        if (stackOnMouse.isEmpty()) return;
        if (isIgnored(slot)) return;
        if (isCraftingOutput(slot)) return;
        if (!(stackOnMouse.getItem() instanceof BundleItem)) {
            ItemStack slotStack = slot.getItem();
            if (!areStacksCompatible(slotStack, stackOnMouse)) return;
            if (slotStack.getCount() == slot.getMaxStackSize(slotStack)) return;
        }
        clickSlot(screen, slot, 1, false);
    }

    public static boolean onMouseClicked(AbstractContainerScreen<?> screen, double x, double y, int button) {
        updateScreen(screen);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;

        Slot slotUnderMouse = getSlotUnderMouse(screen, x, y);
        oldSelectedSlot = slotUnderMouse;

        ItemStack stackOnMouse = mc.player.containerMenu.getCarried();
        if (button == 0) {
            if (stackOnMouse.isEmpty()) {
                canDoLMBDrag = true;
            }
        } else if (button == 1) {
            if (stackOnMouse.isEmpty()) return false;
            if (!Conf.rmbTweakEnabled()) return false;
            canDoRMBDrag = true;
            rmbTweakLeftOriginalSlot = false;
        }
        return false;
    }

    public static boolean onMouseReleased(AbstractContainerScreen<?> screen, double x, double y, int button) {
        updateScreen(screen);
        if (button == 0) canDoLMBDrag = false;
        else if (button == 1) canDoRMBDrag = false;
        return false;
    }

    public static boolean onMouseDragged(AbstractContainerScreen<?> screen, double x, double y, int button) {
        updateScreen(screen);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;

        Slot selectedSlot = getSlotUnderMouse(screen, x, y);
        if (selectedSlot == oldSelectedSlot) return false;

        ItemStack stackOnMouse = mc.player.containerMenu.getCarried();

        if (canDoRMBDrag && button == 1 && !rmbTweakLeftOriginalSlot) {
            rmbTweakLeftOriginalSlot = true;
            disableRMBDraggingFunctionality(screen);
            rmbTweakMaybeClickSlot(screen, oldSelectedSlot, stackOnMouse);
        }

        oldSelectedSlot = selectedSlot;

        if (selectedSlot == null) return false;
        if (isIgnored(selectedSlot)) return false;

        if (button == 0) {
            if (!canDoLMBDrag) return false;
            ItemStack slotStack = selectedSlot.getItem();
            if (slotStack.isEmpty()) return false;
            boolean shiftIsDown = isShiftDown();

            if (stackOnMouse.isEmpty()) {
                if (!Conf.lmbTweakWithoutItemEnabled() || !shiftIsDown) return false;
                clickSlot(screen, selectedSlot, 0, true);
            } else {
                if (!Conf.lmbTweakWithItemEnabled()) return false;
                if (!areStacksCompatible(slotStack, stackOnMouse)) return false;
                if (shiftIsDown) {
                    clickSlot(screen, selectedSlot, 0, true);
                } else {
                    if (stackOnMouse.getCount() + slotStack.getCount() > stackOnMouse.getMaxStackSize()) return false;
                    clickSlot(screen, selectedSlot, 0, false);
                    if (!isCraftingOutput(selectedSlot)) {
                        clickSlot(screen, selectedSlot, 0, false);
                    }
                }
            }
        } else if (button == 1) {
            if (!canDoRMBDrag) return false;
            rmbTweakMaybeClickSlot(screen, selectedSlot, stackOnMouse);
        }
        return false;
    }
}
