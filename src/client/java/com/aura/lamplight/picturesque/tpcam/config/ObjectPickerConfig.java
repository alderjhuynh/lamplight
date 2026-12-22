package com.aura.lamplight.picturesque.tpcam.config;

import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickOrigin;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickVector;
import com.aura.lamplight.picturesque.tpcam.api.config.IObjectPickerConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityTypes;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.BooleanValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.Builder;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.ConfigValue;
import com.aura.lamplight.picturesque.tpcam.config.ConfigSpec.DoubleValue;

public class ObjectPickerConfig implements IObjectPickerConfig {
   private final DoubleValue customRaytraceDistance;
   private final BooleanValue isCustomRaytraceDistanceEnabled;
   private final ConfigValue<List<? extends String>> unpickableInvisibleEntities;
   private final ConfigValue<PickOrigin> entityPickOrigin;
   private final ConfigValue<PickOrigin> blockPickOrigin;
   private final ConfigValue<PickVector> pickVector;

   protected ObjectPickerConfig(Builder builder) {
      builder.push("object_picker");
      this.customRaytraceDistance = builder.comment("The raytrace distance used for the dynamic crosshair.")
         .translation("lamplight.tpcam.configuration.object_picker.custom_raytrace_distance")
         .defineInRange("custom_raytrace_distance", 400.0, 0.0, Double.MAX_VALUE);
      this.isCustomRaytraceDistanceEnabled = builder.comment("Whether to use the custom raytrace distance used for the dynamic crosshair.")
         .translation("lamplight.tpcam.configuration.object_picker.use_custom_raytrace_distance")
         .define("use_custom_raytrace_distance", true);
      this.unpickableInvisibleEntities = builder.comment(
            "The list of invisible entities to ignore while picking. This config option supports regular expressions. Example: 'minecraft:oak_.*' matches 'minecraft:oak_boat' and 'minecraft:oak_chest_boat'."
         )
         .translation("lamplight.tpcam.configuration.object_picker.unpickable_invisible_entities")
         .defineList("unpickable_invisible_entities", () -> {
            ArrayList<String> entities = new ArrayList<>();
            entities.add(BuiltInRegistries.ENTITY_TYPE.getKey(EntityTypes.ARMOR_STAND).toString());
            entities.add(BuiltInRegistries.ENTITY_TYPE.getKey(EntityTypes.BLOCK_DISPLAY).toString());
            entities.add(BuiltInRegistries.ENTITY_TYPE.getKey(EntityTypes.ITEM_DISPLAY).toString());
            entities.add(BuiltInRegistries.ENTITY_TYPE.getKey(EntityTypes.TEXT_DISPLAY).toString());
            return entities;
         }, String::new, Objects::nonNull);
      builder.push("pick_origin");
      this.entityPickOrigin = builder.comment("The origin where the entity pick starts when using the static crosshair.")
         .translation("lamplight.tpcam.configuration.object_picker.pick_origin.entity_pick_origin")
         .defineEnum("entity_pick_origin", PickOrigin.PLAYER, PickOrigin.values());
      this.blockPickOrigin = builder.comment("The origin where the block pick starts when using the static crosshair.")
         .translation("lamplight.tpcam.configuration.object_picker.pick_origin.block_pick_origin")
         .defineEnum("block_pick_origin", PickOrigin.PLAYER, PickOrigin.values());
      builder.pop();
      builder.push("pick_vector");
      this.pickVector = builder.comment(
            "The vector direction of the raytrace when picking objects. This config option only applies when using the dynamic crosshair."
         )
         .translation("lamplight.tpcam.configuration.object_picker.pick_vector.pick_vector")
         .defineEnum("pick_vector", PickVector.CAMERA, PickVector.values());
      builder.pop();
      builder.pop();
   }

   @Override
   public double getCustomRaytraceDistance() {
      return (Double)this.customRaytraceDistance.get();
   }

   @Override
   public boolean isCustomRaytraceDistanceEnabled() {
      return (Boolean)this.isCustomRaytraceDistanceEnabled.get();
   }

   @Override
   public List<? extends String> getUnpickableInvisibleEntities() {
      return (List<? extends String>)this.unpickableInvisibleEntities.get();
   }

   @Override
   public PickOrigin getEntityPickOrigin() {
      return (PickOrigin)this.entityPickOrigin.get();
   }

   @Override
   public PickOrigin getBlockPickOrigin() {
      return (PickOrigin)this.blockPickOrigin.get();
   }

   @Override
   public PickVector getPickVector() {
      return (PickVector)this.pickVector.get();
   }
}
