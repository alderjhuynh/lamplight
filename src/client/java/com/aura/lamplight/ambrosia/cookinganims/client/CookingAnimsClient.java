package com.aura.lamplight.ambrosia.cookinganims.client;

import com.aura.lamplight.ambrosia.stations.api.client.StationsClient;
import com.aura.lamplight.ambrosia.stations.api.client.ParticleStyle;
import com.aura.lamplight.ambrosia.stations.api.client.StationView;
import com.aura.lamplight.ambrosia.cookinganims.CookingAnims;
import com.aura.lamplight.ambrosia.cookinganims.KitchenRecipes;
import com.aura.lamplight.ambrosia.cookinganims.assembly.BoardDishes;
import com.aura.lamplight.ambrosia.cookinganims.station.CookingPotStation;
import com.aura.lamplight.ambrosia.cookinganims.station.CuttingBoardStation;
import com.aura.lamplight.ambrosia.cookinganims.station.SkilletStation;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;

public final class CookingAnimsClient {
   public static final Identifier OIL_POP = CookingAnims.id("oil_pop");
   public static final Identifier FAT = CookingAnims.id("fat");
   public static final Identifier PAN_SMOKE = CookingAnims.id("pan_smoke");
   public static final Identifier SCROLL_FLAME = CookingAnims.id("scroll_flame");
   public static final Identifier HEAT = CookingAnims.id("heat");
   public static final Identifier GRAIN = CookingAnims.id("grain");
   private static final Identifier BUBBLE = Identifier.fromNamespaceAndPath("lamplight", "bubble");

   private CookingAnimsClient() {
   }

   public static void init() {
      StationsClient.registerBehavior(CuttingBoardStation.ID, BoardBehavior::new);
      StationsClient.registerBehavior(SkilletStation.ID, SkilletBehavior::new);
      StationsClient.registerBehavior(CookingPotStation.ID, PotBehavior::new);
      StationsClient.registerBehavior(CookingPotStation.SOUL_ID, PotBehavior::new);
      ClientPlayNetworking.registerGlobalReceiver(com.aura.lamplight.ambrosia.cookinganims.PotDishes.Payload.TYPE,
         (payload, context) -> com.aura.lamplight.ambrosia.cookinganims.PotDishes.receive(payload));
      registerParticles();
      ClientPlayNetworking.registerGlobalReceiver(BoardDishes.Payload.TYPE, (payload, context) -> BoardDishes.receive(payload));
      ClientPlayNetworking.registerGlobalReceiver(KitchenRecipes.Payload.TYPE, (payload, context) -> KitchenRecipes.receive(payload));
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> loggedOut());
   }

   private static void registerParticles() {
      List<Identifier> popping = new ArrayList<>(List.of(BUBBLE, BUBBLE));

      for (int i = 0; i < 5; i++) {
         popping.add(Identifier.fromNamespaceAndPath("lamplight", "bubble_pop_" + i));
      }

      StationsClient.registerParticle(
         OIL_POP, ParticleStyle.builder(popping).color(-419970438).size(0.8F, 1.3F).life(0.25F, 0.5F).drag(1.0F).grow(0.4F).pop().build()
      );
      StationsClient.registerParticle(
         FAT,
         ParticleStyle.builder(new Identifier[]{Identifier.fromNamespaceAndPath("minecraft", "drip_fall")})
            .color(-6232)
            .size(0.3F, 0.45F)
            .life(0.3F, 0.6F)
            .gravity(75.0F)
            .drag(0.05F)
            .stretch()
            .pop()
            .build()
      );
      List<Identifier> steam = new ArrayList<>();

      for (int i = 0; i < 12; i++) {
         steam.add(Identifier.fromNamespaceAndPath("lamplight", "steam_" + i));
      }

      StationsClient.registerParticle(
         PAN_SMOKE,
         ParticleStyle.builder(steam)
            .color(1489553090)
            .size(1.8F, 2.6F)
            .life(1.6F, 2.4F)
            .gravity(-4.0F)
            .drag(0.75F)
            .grow(3.0F)
            .wobble(1.0F)
            .fadeIn(0.3F)
            .build()
      );
      StationsClient.registerParticle(
         HEAT,
         ParticleStyle.builder(frames("heat", 4))
            .color(1224736767)
            .size(3.0F, 4.0F)
            .life(0.8F, 1.3F)
            .gravity(-5.0F)
            .drag(0.6F)
            .grow(0.4F)
            .wobble(0.3F)
            .fadeIn(0.4F)
            .build()
      );
      StationsClient.registerParticle(
         SCROLL_FLAME,
         ParticleStyle.builder(new Identifier[]{Identifier.withDefaultNamespace("flame")})
            .color(-1)
            .size(1.6F, 2.4F)
            .life(0.35F, 0.6F)
            .gravity(-6.0F)
            .drag(0.8F)
            .emissive()
            .grow(0.35F)
            .wobble(0.2F)
            .build()
      );
      StationsClient.registerParticle(
         GRAIN,
         ParticleStyle.builder(new Identifier[]{Identifier.withDefaultNamespace("generic_0")})
            .color(-1)
            .size(0.28F, 0.42F)
            .life(0.35F, 0.6F)
            .gravity(55.0F)
            .drag(0.2F)
            .pop()
            .build()
      );
   }

   private static List<Identifier> frames(String base, int count) {
      List<Identifier> frames = new ArrayList<>();

      for (int i = 0; i < count; i++) {
         frames.add(CookingAnims.id(base + "_" + i));
      }

      return frames;
   }

   public static void loggedOut() {
      com.aura.lamplight.ambrosia.cookinganims.PotDishes.clear();
      BoardDishes.clear();
      KitchenRecipes.clear();
      BoardBook.received(new ListTag());
   }

   public static boolean isShown(BlockPos pos) {
      return StationsClient.station(pos).isPresent();
   }

   public static boolean isSceneDrawn(BlockPos pos) {
      return StationsClient.isSceneDrawn(pos);
   }

   public static boolean isBlockHidden(BlockPos pos) {
      return StationsClient.station(pos).<Boolean>map(StationView::isBlockHidden).orElse(false);
   }
}
