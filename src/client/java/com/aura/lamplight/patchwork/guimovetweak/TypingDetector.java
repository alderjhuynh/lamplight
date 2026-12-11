package com.aura.lamplight.patchwork.guimovetweak;

import com.aura.lamplight.client.mixin.patchwork.guimovetweak.RecipeBookSearchAccessor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;

import java.util.List;

public final class TypingDetector {

    private TypingDetector() {
    }

    public static boolean isTyping(final Screen screen) {
        if (screen == null) {
            return false;
        }
        if (screen instanceof ChatScreen || screen instanceof AbstractSignEditScreen || screen instanceof BookEditScreen) {
            return true;
        }
        return anyTyping(screen.children());
    }

    private static boolean anyTyping(final List<? extends GuiEventListener> listeners) {
        for (final GuiEventListener listener : listeners) {
            if (listener instanceof EditBox box) {
                if (box.canConsumeInput()) {
                    return true;
                }
            } else if (listener instanceof MultiLineEditBox area) {
                if (area.isFocused() && area.visible) {
                    return true;
                }
            } else if (listener instanceof RecipeBookComponent<?> recipeBook) {
                final EditBox search = ((RecipeBookSearchAccessor) recipeBook).patchwork$getSearchBox();
                if (search != null && search.canConsumeInput()) {
                    return true;
                }
            } else if (listener instanceof ContainerEventHandler container && anyTyping(container.children())) {
                return true;
            }
        }
        return false;
    }
}
