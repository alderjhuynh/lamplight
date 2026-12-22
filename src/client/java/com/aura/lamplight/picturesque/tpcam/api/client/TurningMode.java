package com.aura.lamplight.picturesque.tpcam.api.client;

import com.google.common.base.Predicates;
import java.util.function.Predicate;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public enum TurningMode {
   ALWAYS(Predicates.alwaysTrue()),
   NEVER(Predicates.alwaysFalse()),
   REQUIRES_TARGET(hitResult -> hitResult != null && hitResult.getType() != Type.MISS);

   private final Predicate<@Nullable HitResult> shouldTurnPredicate;

   TurningMode(Predicate<@Nullable HitResult> shouldTurnPredicate) {
      this.shouldTurnPredicate = shouldTurnPredicate;
   }

   public boolean shouldTurn(@Nullable HitResult hitResult) {
      return this.shouldTurnPredicate.test(hitResult);
   }
}
