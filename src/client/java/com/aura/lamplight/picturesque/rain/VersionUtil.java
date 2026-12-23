package com.aura.lamplight.picturesque.rain;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Color;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.IdentifierException;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor.Brightness;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public class VersionUtil {
   public static void hotbarMessage(Object o) {
      hotbarMessage(Component.literal(String.valueOf(o)));
   }

   public static void hotbarMessage(Component component) {
      Minecraft.getInstance().gui.hud.setOverlayMessage(component, false);
   }

   public static boolean isModLoaded(String modid) {
      return FabricLoader.getInstance().isModLoaded(modid);
   }

   public static Identifier getId(String path) {
      return Identifier.fromNamespaceAndPath("lamplight", path);
   }

   public static Identifier getMcId(String path) {
      return Identifier.withDefaultNamespace(path);
   }

   public static Identifier getId(String namespace, String path) {
      return Identifier.fromNamespaceAndPath(namespace, path);
   }

   public static Identifier parseId(String string) {
      try {
         return Identifier.parse(string);
      } catch (IdentifierException e) {
         return null;
      }
   }

   public static ClipContext getClipContext(Vec3 clipStart, Vec3 clipEnd) {
      return new ClipContext(clipStart, clipEnd, Block.COLLIDER, Fluid.ANY, CollisionContext.empty());
   }

   public static SpriteContents loadSplashSprite(int i) throws IOException {
      Identifier location = getMcId("textures/particle/splash_" + i + ".png");
      Resource resource = Minecraft.getInstance().getResourceManager().getResourceOrThrow(location);
      ResourceMetadata resourceMetadata = resource.metadata();
      NativeImage splashImage = TextureUtil.loadTexture(resource);
      TextureUtil.desaturate(splashImage);
      Optional<AnimationMetadataSection> animationMetadata = resourceMetadata.getSection(AnimationMetadataSection.TYPE);
      FrameSize frameSize;
      if (animationMetadata.isPresent()) {
         frameSize = animationMetadata.get().calculateFrameSize(splashImage.getWidth(), splashImage.getHeight());
      } else {
         frameSize = new FrameSize(splashImage.getWidth(), splashImage.getHeight());
      }

      return new SpriteContents(getId("splash_" + i), frameSize, splashImage);
   }

   public static Precipitation getPrecipitationAt(Level level, Holder<Biome> biome, BlockPos blockPos) {
      return ((Biome)biome.value()).getPrecipitationAt(blockPos, level.getSeaLevel());
   }

   public static Color getMapColor(ClientLevel level, BlockPos blockPos) {
      return new Color(
         level.getBlockState(level.getHeightmapPos(Types.MOTION_BLOCKING, blockPos).below()).getBlock().defaultMapColor().calculateARGBColor(Brightness.NORMAL)
      );
   }

   public static void schedule(Runnable task) {
      Minecraft.getInstance().schedule(task);
   }

   public static <T> Stream<TagKey<T>> getTagIds(Registry<T> registry) {
      return registry.listTagIds();
   }

   public static <T> Registry<T> getRegistry(ResourceKey<Registry<T>> key) {
      return Minecraft.getInstance().level.registryAccess().lookupOrThrow(key);
   }

   public static int getCloudHeight(ClientLevel level, BlockPos pos) {
      return ((Float)level.environmentAttributes().getValue(EnvironmentAttributes.CLOUD_HEIGHT, pos)).intValue();
   }

   public static int getMaxY(Level level) {
      return level.getMaxY();
   }

   public static int getMinY(Level level) {
      return level.getMinY();
   }

   public static TextureAtlasSprite getSprite(Identifier id) {
      return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(id);
   }

   public static SpriteContents newNonAnimatedSpriteContents(String id, FrameSize frameSize, NativeImage sprite) {
      return new SpriteContents(getId(id), frameSize, sprite);
   }

   public static float getFOV() {
      Options options = Minecraft.getInstance().options;
      float fov = ((Integer)options.fov().get()).intValue();
      boolean firstPerson = options.getCameraType().isFirstPerson();
      float effectScale = ((Double)options.fovEffectScale().get()).floatValue();
      return fov * Minecraft.getInstance().player.getFieldOfViewModifier(firstPerson, effectScale);
   }

   public static void openUri(URI uri) {
      Util.getPlatform().openUri(uri);
   }

   public static Vec3 camPos(Camera cam) {
      return cam.position();
   }

   public static Identifier getKeyId(ResourceKey key) {
      return key.identifier();
   }

   public static Color getBiomeFogColor(Level level, BlockPos pos) {
      return new Color(12178427);
   }

   static void addChatMsg(String message) {
      Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal(message));
   }

   public static void registerDebugEntry(String id, Supplier<List<String>> lines) {
      DebugScreenEntries.register(getId(id), (display, level, clientChunk, serverChunk) -> display.addToGroup(getId(id), lines.get()));
   }
}
