package com.aura.lamplight.ambrosia.stations.api.state;

import java.util.function.Predicate;
import net.minecraft.resources.Identifier;

public record TankSpec(int capacity, Predicate<Identifier> accepts, int pourRate, boolean keep, TankContents initial) {
   public TankSpec {
      if (capacity < 1) {
         throw new IllegalArgumentException("A tank needs a capacity, got " + capacity);
      }

      if (pourRate < 1) {
         throw new IllegalArgumentException("pourRate must be positive, got " + pourRate);
      }
   }

   public static TankSpec of(int capacity) {
      return new TankSpec(capacity, liquid -> true, 1000, false, TankContents.EMPTY);
   }

   public TankSpec accepts(Predicate<Identifier> value) {
      return new TankSpec(this.capacity, value, this.pourRate, this.keep, this.initial);
   }

   public TankSpec pourRate(int millibucketsPerSecond) {
      return new TankSpec(this.capacity, this.accepts, millibucketsPerSecond, this.keep, this.initial);
   }

   public TankSpec kept() {
      return new TankSpec(this.capacity, this.accepts, this.pourRate, true, this.initial);
   }

   public TankSpec filledWith(Identifier liquid, int amount) {
      return new TankSpec(this.capacity, this.accepts, this.pourRate, this.keep, TankContents.of(liquid, Math.min(amount, this.capacity)));
   }
}
