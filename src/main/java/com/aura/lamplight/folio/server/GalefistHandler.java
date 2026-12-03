package com.aura.lamplight.folio.server;

import com.aura.lamplight.folio.particle.GalefistParticleOptions;
import com.aura.lamplight.folio.sound.FolioSounds;
import com.aura.lamplight.folio.spell.GalefistGeometry;
import com.aura.lamplight.folio.spell.GalefistGeometry.Cube;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GalefistHandler {
    private GalefistHandler() {}

    private static final List<Active> ACTIVE = new ArrayList<>();

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(GalefistHandler::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> ACTIVE.clear());
    }

    public static void fire(final ServerLevel level, final Player caster) {
        Vec3 eye = caster.getEyePosition();
        float yaw = caster.getYRot();
        float pitch = caster.getXRot();
        Cube cube = GalefistGeometry.cube(eye.x, eye.y, eye.z, yaw, pitch);

        level.sendParticles(new GalefistParticleOptions(yaw, pitch),
            true, false, cube.cx(), cube.cy(), cube.cz(), 1, 0.0D, 0.0D, 0.0D, 0.0D);

        Active active = new Active(level.dimension(), cube, caster.getId());
        if (touches(level, active)) {
            playImpact(level, cube);
            return;
        }
        ACTIVE.add(active);
    }

    private static void tick(final MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            return;
        }

        Iterator<Active> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            Active active = iterator.next();
            ServerLevel level = server.getLevel(active.dimension);
            if (level == null || ++active.age >= GalefistGeometry.LIFETIME_TICKS) {
                iterator.remove();
                continue;
            }
            if (touches(level, active)) {
                playImpact(level, active.cube);
                iterator.remove();
            }
        }
    }

    private static void playImpact(final ServerLevel level, final Cube cube) {
        level.playSound(null, cube.cx(), cube.cy(), cube.cz(), FolioSounds.GALEFIST_IMPACT,
            SoundSource.PLAYERS, 1.0F, 0.9F + level.getRandom().nextFloat() * 0.2F);
    }

    private static boolean touches(final ServerLevel level, final Active active) {
        Cube cube = active.cube;
        double[] b = cube.bounds();

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = floor(b[0]); x <= floor(b[3]); x++) {
            for (int y = floor(b[1]); y <= floor(b[4]); y++) {
                for (int z = floor(b[2]); z <= floor(b[5]); z++) {
                    pos.set(x, y, z);
                    if (!level.hasChunkAt(pos) || level.getBlockState(pos).isAir()) {
                        continue;
                    }
                    if (cube.intersects(x, y, z, x + 1.0D, y + 1.0D, z + 1.0D)) {
                        return true;
                    }
                }
            }
        }

        AABB area = new AABB(b[0], b[1], b[2], b[3], b[4], b[5]);
        return !level.getEntities((Entity) null, area, entity -> {
            if (entity.getId() == active.casterId || entity.isSpectator()) {
                return false;
            }
            AABB box = entity.getBoundingBox();
            return cube.intersects(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
        }).isEmpty();
    }

    private static int floor(final double value) {
        return (int) Math.floor(value);
    }

    private static final class Active {
        final ResourceKey<Level> dimension;
        final Cube cube;
        final int casterId;
        int age;

        Active(final ResourceKey<Level> dimension, final Cube cube, final int casterId) {
            this.dimension = dimension;
            this.cube = cube;
            this.casterId = casterId;
        }
    }
}
