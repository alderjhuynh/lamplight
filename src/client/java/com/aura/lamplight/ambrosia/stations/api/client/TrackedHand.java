package com.aura.lamplight.ambrosia.stations.api.client;

import net.minecraft.world.item.ItemStack;
import org.joml.Vector3fc;

public record TrackedHand(Vector3fc position, Vector3fc direction, ItemStack stack, boolean closed) {
}
