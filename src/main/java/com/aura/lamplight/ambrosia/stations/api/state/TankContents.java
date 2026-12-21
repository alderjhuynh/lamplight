package com.aura.lamplight.ambrosia.stations.api.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

public final class TankContents {
   public static final TankContents EMPTY = new TankContents(List.of());
   private final List<TankContents.Portion> portions;
   private final int total;

   private TankContents(List<TankContents.Portion> portions) {
      this.portions = Collections.unmodifiableList(portions);
      this.total = portions.stream().mapToInt(TankContents.Portion::amount).sum();
   }

   public static TankContents of(Identifier liquid, int amount) {
      return amount <= 0 ? EMPTY : new TankContents(List.of(new TankContents.Portion(liquid, amount)));
   }

   public List<TankContents.Portion> portions() {
      return this.portions;
   }

   public int amount() {
      return this.total;
   }

   public boolean isEmpty() {
      return this.total <= 0;
   }

   public Identifier main() {
      return this.portions.stream().max(Comparator.comparingInt(TankContents.Portion::amount)).map(TankContents.Portion::liquid).orElse(null);
   }

   public int amountOf(Identifier liquid) {
      return this.portions.stream().filter(portion -> portion.liquid.equals(liquid)).mapToInt(TankContents.Portion::amount).sum();
   }

   public TankContents plus(TankContents other) {
      List<TankContents.Portion> merged = new ArrayList<>(this.portions);

      for (TankContents.Portion portion : other.portions) {
         boolean found = false;

         for (int i = 0; i < merged.size(); i++) {
            if (merged.get(i).liquid.equals(portion.liquid)) {
               merged.set(i, new TankContents.Portion(portion.liquid, merged.get(i).amount + portion.amount));
               found = true;
               break;
            }
         }

         if (!found) {
            merged.add(portion);
         }
      }

      return new TankContents(merged);
   }

   public TankContents take(int amount) {
      if (amount > 0 && !this.isEmpty()) {
         if (amount >= this.total) {
            return this;
         }

         List<TankContents.Portion> taken = new ArrayList<>();
         int left = amount;

         for (int i = 0; i < this.portions.size(); i++) {
            TankContents.Portion portion = this.portions.get(i);
            int share = i == this.portions.size() - 1 ? left : Math.min(left, Math.round((float)portion.amount * amount / this.total));
            share = Math.min(share, portion.amount);
            if (share > 0) {
               taken.add(new TankContents.Portion(portion.liquid, share));
               left -= share;
            }
         }

         return new TankContents(taken);
      } else {
         return EMPTY;
      }
   }

   public TankContents minus(TankContents part) {
      List<TankContents.Portion> left = new ArrayList<>();

      for (TankContents.Portion portion : this.portions) {
         int rest = portion.amount - part.amountOf(portion.liquid);
         if (rest > 0) {
            left.add(new TankContents.Portion(portion.liquid, rest));
         }
      }

      return new TankContents(left);
   }

   public CompoundTag save() {
      ListTag list = new ListTag();

      for (TankContents.Portion portion : this.portions) {
         CompoundTag entry = new CompoundTag();
         entry.putString("Liquid", portion.liquid.toString());
         entry.putInt("Amount", portion.amount);
         list.add(entry);
      }

      CompoundTag tag = new CompoundTag();
      tag.put("Portions", list);
      return tag;
   }

   public static TankContents load(CompoundTag tag) {
      List<TankContents.Portion> portions = new ArrayList<>();
      ListTag list = tag.getListOrEmpty("Portions");

      for (int i = 0; i < list.size(); i++) {
         CompoundTag entry = list.getCompoundOrEmpty(i);
         Identifier liquid = Identifier.tryParse(entry.getStringOr("Liquid", ""));
         int amount = entry.getIntOr("Amount", 0);
         if (liquid != null && amount > 0) {
            portions.add(new TankContents.Portion(liquid, amount));
         }
      }

      return new TankContents(portions);
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeVarInt(this.portions.size());

      for (TankContents.Portion portion : this.portions) {
         buf.writeIdentifier(portion.liquid);
         buf.writeVarInt(portion.amount);
      }
   }

   public static TankContents read(FriendlyByteBuf buf) {
      int count = Math.min(buf.readVarInt(), 64);
      List<TankContents.Portion> portions = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         portions.add(new TankContents.Portion(buf.readIdentifier(), buf.readVarInt()));
      }

      return new TankContents(portions);
   }

   @Override
   public boolean equals(Object other) {
      return other instanceof TankContents contents && contents.portions.equals(this.portions);
   }

   @Override
   public int hashCode() {
      return this.portions.hashCode();
   }

   @Override
   public String toString() {
      return this.portions.toString();
   }

   public record Portion(Identifier liquid, int amount) {
   }
}
