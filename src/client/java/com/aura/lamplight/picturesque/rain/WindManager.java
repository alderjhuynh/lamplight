package com.aura.lamplight.picturesque.rain;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import org.joml.Vector3f;
import com.aura.lamplight.picturesque.rain.compat.WindLinkCompat;
import com.aura.lamplight.picturesque.rain.config.ParticleData;
import com.aura.lamplight.client.mixin.picturesque.rain.access.ParticleAccessor;

public final class WindManager {
   private static final int MAX_TICKS = 6000;
   private static final List<WindManager.Tracked> TRACKED = new ArrayList<>();

   private WindManager() {
   }

   public static void track(Particle particle, ParticleData data) {
      if (!WindLinkCompat.alreadyDrives(particle)) {
         applySpawnWind(particle, data, Minecraft.getInstance().level);
         TRACKED.add(new WindManager.Tracked(particle, data));
      }
   }

   public static void tick(ClientLevel level) {
      if (!TRACKED.isEmpty()) {
         Iterator<WindManager.Tracked> iterator = TRACKED.iterator();

         while (iterator.hasNext()) {
            WindManager.Tracked tracked = iterator.next();
            if (tracked.particle.isAlive() && ++tracked.ticks <= 6000) {
               applyWind(tracked.particle, tracked.data, level);
            } else {
               iterator.remove();
            }
         }
      }
   }

   public static void clear() {
      TRACKED.clear();
   }

   public static float windMultiplier(ClientLevel level, ParticleData data) {
      return level != null && level.isThundering() ? data.stormWindStrength : data.windStrength;
   }

   public static void applyWind(Particle particle, ParticleData data, ClientLevel level) {
      ParticleAccessor p = (ParticleAccessor)particle;
      Vector3f target = windLinkTarget(level, data, p.getX(), p.getY(), p.getZ());
      if (target != null) {
         float couple = WindLinkCompat.couple(data.id);
         if (couple > 0.0F) {
            p.setXd(p.getXd() + (target.x - p.getXd()) * couple);
            p.setZd(p.getZd() + (target.z - p.getZd()) * couple);
            return;
         }
      }

      float multiplier = windMultiplier(level, data);
      if (multiplier != 0.0F) {
         Vector3f wind = ParticleRain.getWind(p.getX(), p.getY(), p.getZ()).mul(multiplier);
         p.setXd(p.getXd() + wind.x);
         p.setZd(p.getZd() + wind.z);
      }
   }

   public static void applySpawnWind(Particle particle, ParticleData data, ClientLevel level) {
      ParticleAccessor p = (ParticleAccessor)particle;
      Vector3f target = windLinkTarget(level, data, p.getX(), p.getY(), p.getZ());
      if (target != null) {
         p.setXd(p.getXd() + target.x);
         p.setZd(p.getZd() + target.z);
      } else {
         float multiplier = windMultiplier(level, data);
         if (multiplier != 0.0F) {
            Vector3f wind = ParticleRain.getWind(p.getX(), p.getY(), p.getZ()).mul(multiplier * 10.0F);
            p.setXd(p.getXd() + wind.x);
            p.setZd(p.getZd() + wind.z);
         }
      }
   }

   private static Vector3f windLinkTarget(ClientLevel level, ParticleData data, double x, double y, double z) {
      if (!WindLinkCompat.isDriving()) {
         return null;
      } else {
         return windMultiplier(level, data) == 0.0F ? null : WindLinkCompat.target(level, x, y, z, data.id);
      }
   }

   private static class Tracked {
      final Particle particle;
      final ParticleData data;
      int ticks;

      Tracked(Particle particle, ParticleData data) {
         this.particle = particle;
         this.data = data;
      }
   }
}
