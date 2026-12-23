package com.aura.lamplight.ambrosia.handson;

import com.aura.lamplight.ambrosia.food.PanFriedFoods;
import com.aura.lamplight.ambrosia.item.FryingPanItem;
import com.aura.lamplight.picturesque.tpcam.TpcamServer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class PanFrying {
    public static final int SIDE_TICKS = 60;
    public static final int STEP_TICKS = 5;
    public static final int TOSS_COOLDOWN = 8;
    public static final int SERVED_COOLDOWN = 10;
    private static final long STALE_TICKS = 600L;

    private static final Map<Long, Live> SESSIONS = new HashMap<>();

    private PanFrying() {}

    private static final class Live {
        float down;
        float up;
        boolean announced;
        long seen;

        Live(float down, float up, long now) {
            this.down = down;
            this.up = up;
            this.seen = now;
            this.announced = PanState.waits(down, up);
        }
    }

    public static boolean isLoaded(ItemStack pan) {
        return PanState.isLoaded(pan);
    }

    public static BlockPos fireInReach(ServerPlayer player, ServerLevel level) {
        HitResult hit = TpcamServer.clipCurrentRay(player, ClipContext.Fluid.NONE);
        if (hit == null) {
            hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        }
        if (hit.getType() == HitResult.Type.BLOCK && FryingPanItem.isLitCampfire(level, ((BlockHitResult) hit).getBlockPos())) {
            return ((BlockHitResult) hit).getBlockPos();
        }
        return null;
    }

    public static boolean load(ItemStack pan, ServerPlayer player, ServerLevel level, BlockPos fire) {
        ItemStack offhand = player.getOffhandItem();
        if (isLoaded(pan) || !PanFriedFoods.isUncookedFood(level, offhand)) {
            return false;
        }
        int count = Math.min(offhand.getCount(), PanState.MAX_BATCH);
        ItemStack food = offhand.copyWithCount(count);
        if (!player.hasInfiniteMaterials()) {
            offhand.shrink(count);
        }
        PanState state = new PanState();
        long id = level.getRandom().nextLong() | 1L;
        state.load(food, id);
        state.save(pan, level.registryAccess());
        SESSIONS.put(id, new Live(0.0F, 0.0F, level.getGameTime()));
        HandsOn.fx().panLoaded(level, player, fire, food);
        return true;
    }

    public static void tick(ItemStack pan, ServerPlayer player, ServerLevel level) {
        long now = level.getGameTime();
        if (now % STEP_TICKS != 0 || !PanState.isLoaded(pan)) {
            return;
        }
        pruneStale(now);
        PanState state = PanState.read(pan, level.registryAccess());
        if (state.isEmpty()) {
            return;
        }
        Live live = live(state, now);
        BlockPos fire = fireInReach(player, level);
        if (fire == null || PanState.waits(live.down, live.up)) {
            return;
        }
        float amount = STEP_TICKS / (SIDE_TICKS * (float) Math.sqrt(state.batch()));
        live.down = Math.min(1.0F, live.down + amount);
        HandsOnFx fx = HandsOn.fx();
        if (PanState.done(live.down, live.up)) {
            serve(pan, player, level, state);
            return;
        }
        if (PanState.waits(live.down, live.up)) {
            if (!live.announced) {
                live.announced = true;
                state.set(live.down, live.up);
                state.save(pan, level.registryAccess());
                fx.panSideDone(level, player, fire);
            }
            return;
        }
        fx.panFrying(level, player, fire, live.down, live.up, state.batch());
    }

    public static boolean toss(ItemStack pan, ServerPlayer player, ServerLevel level) {
        PanState state = PanState.read(pan, level.registryAccess());
        if (state.isEmpty()) {
            return false;
        }
        Live live = live(state, level.getGameTime());
        float down = live.down;
        live.down = live.up;
        live.up = down;
        live.announced = PanState.waits(live.down, live.up);
        state.set(live.down, live.up);
        state.save(pan, level.registryAccess());
        player.getCooldowns().addCooldown(pan, TOSS_COOLDOWN);
        HandsOn.fx().panTossed(level, player);
        return true;
    }

    public static boolean take(ItemStack pan, ServerPlayer player, ServerLevel level) {
        PanState state = PanState.read(pan, level.registryAccess());
        if (state.isEmpty()) {
            return false;
        }
        ItemStack food = state.food().copy();
        SESSIONS.remove(state.session());
        state.clear();
        state.save(pan, level.registryAccess());
        give(player, food);
        HandsOn.fx().panEmptied(level, player);
        return true;
    }

    private static void serve(ItemStack pan, ServerPlayer player, ServerLevel level, PanState state) {
        Optional<ItemStack> fried = PanFriedFoods.panFry(level, state.food().copyWithCount(1));
        ItemStack raw = state.food().copy();
        SESSIONS.remove(state.session());
        state.clear();
        state.save(pan, level.registryAccess());
        if (fried.isEmpty()) {
            give(player, raw);
            return;
        }
        for (int i = 0; i < raw.getCount(); i++) {
            give(player, fried.get().copy());
        }
        player.getCooldowns().addCooldown(pan, SERVED_COOLDOWN);
        HandsOn.fx().panServed(level, player, fried.get());
    }

    private static Live live(PanState state, long now) {
        Live live = SESSIONS.computeIfAbsent(state.session(), id -> new Live(state.down(), state.up(), now));
        live.seen = now;
        return live;
    }

    private static void pruneStale(long now) {
        if (SESSIONS.size() < 8 && now % (STEP_TICKS * 40L) != 0) {
            return;
        }
        Iterator<Live> it = SESSIONS.values().iterator();
        while (it.hasNext()) {
            if (now - it.next().seen > STALE_TICKS) {
                it.remove();
            }
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
