package com.aura.lamplight.picturesque.tpcam.api.config;

import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickOrigin;
import com.aura.lamplight.picturesque.tpcam.api.client.world.phys.PickVector;
import java.util.List;

public interface IObjectPickerConfig {
   double getCustomRaytraceDistance();

   boolean isCustomRaytraceDistanceEnabled();

   List<? extends String> getUnpickableInvisibleEntities();

   PickOrigin getEntityPickOrigin();

   PickOrigin getBlockPickOrigin();

   PickVector getPickVector();
}
