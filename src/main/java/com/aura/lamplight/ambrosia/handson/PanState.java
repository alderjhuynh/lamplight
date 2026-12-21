package com.aura.lamplight.ambrosia.handson;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class PanState {
    public static final String KEY = "lamplight_pan";
    public static final int MAX_BATCH = 4;

    private ItemStack food = ItemStack.EMPTY;
    private float down;
    private float up;
    private long session;

    public static PanState read(ItemStack pan, HolderLookup.Provider registries) {
        PanState state = new PanState();
        CustomData data = pan.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return state;
        }
        CompoundTag root = data.copyTag().getCompoundOrEmpty(KEY);
        if (root.isEmpty()) {
            return state;
        }
        state.food = root.read("food", ItemStack.CODEC, registries.createSerializationContext(NbtOps.INSTANCE))
                .orElse(ItemStack.EMPTY);
        state.down = root.getFloatOr("down", 0.0F);
        state.up = root.getFloatOr("up", 0.0F);
        state.session = root.getLongOr("session", 0L);
        return state;
    }

    public static boolean isLoaded(ItemStack pan) {
        CustomData data = pan.get(DataComponents.CUSTOM_DATA);
        return data != null && !data.copyTag().getCompoundOrEmpty(KEY).isEmpty();
    }

    public void save(ItemStack pan, HolderLookup.Provider registries) {
        CustomData.update(DataComponents.CUSTOM_DATA, pan, tag -> {
            if (food.isEmpty()) {
                tag.remove(KEY);
                return;
            }
            CompoundTag root = new CompoundTag();
            root.store("food", ItemStack.CODEC, registries.createSerializationContext(NbtOps.INSTANCE), food);
            root.putFloat("down", down);
            root.putFloat("up", up);
            root.putLong("session", session);
            tag.put(KEY, root);
        });
        CustomData left = pan.get(DataComponents.CUSTOM_DATA);
        if (left != null && left.isEmpty()) {
            pan.remove(DataComponents.CUSTOM_DATA);
        }
    }

    public boolean isEmpty() {
        return food.isEmpty();
    }

    public ItemStack food() {
        return food;
    }

    public int batch() {
        return food.getCount();
    }

    public float down() {
        return down;
    }

    public float up() {
        return up;
    }

    public long session() {
        return session;
    }

    public void load(ItemStack food, long session) {
        this.food = food;
        this.session = session;
        this.down = 0.0F;
        this.up = 0.0F;
    }

    public void clear() {
        this.food = ItemStack.EMPTY;
        this.down = 0.0F;
        this.up = 0.0F;
        this.session = 0L;
    }

    public void set(float down, float up) {
        this.down = down;
        this.up = up;
    }

    public static boolean waits(float down, float up) {
        return down >= 1.0F && up < 1.0F;
    }

    public static boolean done(float down, float up) {
        return down >= 1.0F && up >= 1.0F;
    }
}
