package com.aura.lamplight.ambrosia.stations.api.station;

import com.aura.lamplight.ambrosia.stations.StationsMod;
import com.aura.lamplight.ambrosia.stations.api.Stations;
import com.aura.lamplight.ambrosia.stations.api.state.SlotStorage;
import com.aura.lamplight.ambrosia.stations.api.state.StationSchema;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class StationType {
   private final Identifier id;
   private final Set<Block> blocks;
   private final List<Supplier<? extends Collection<? extends Block>>> lateBlocks;
   private volatile Set<Block> resolvedLateBlocks;
   private final StationType.Anchor anchor;
   private final List<TagKey<Block>> tags;
   private final Predicate<BlockState> condition;
   private final Authority authority;
   private final StationSchema schema;
   private final Identifier scene;
   private final StationLogic.Factory logic;
   private final StationType.OpenCondition openCondition;
   private final StationType.Orientation orientation;
   private final double reach;
   private final boolean shared;
   private final List<Seat> seats;
   private final boolean hidesBlock;
   private final StationType.Span hidden;
   private final boolean idleLogic;
   private final MenuBinding menu;
   private final Set<Item> heldItems;
   private final List<Supplier<? extends Item>> lateHeldItems;
   private volatile Set<Item> resolvedHeldItems;
   private final List<TagKey<Item>> heldTags;
   private final Predicate<ItemStack> heldCondition;
   private final StationType.HeldOpenCondition heldOpenCondition;
   private final Map<String, Function<ItemStack, SlotStorage>> heldSlots;
   private final boolean leavesWhenHurt;
   private final Set<EntityType<?>> entityTypes;
   private final List<Supplier<? extends EntityType<?>>> lateEntityTypes;
   private volatile Set<EntityType<?>> resolvedEntityTypes;
   private final List<TagKey<EntityType<?>>> entityTags;
   private final List<Predicate<EntityType<?>>> entityKindTests;
   private final Predicate<Entity> entityCondition;
   private final StationType.EntityOpenCondition entityOpenCondition;
   private final boolean holdsEntityStill;
   private final boolean followsEntity;

   private StationType(StationType.Builder builder) {
      this.id = builder.id;
      this.blocks = Set.copyOf(builder.blocks);
      this.lateBlocks = List.copyOf(builder.lateBlocks);
      this.anchor = builder.anchor;
      this.tags = List.copyOf(builder.tags);
      this.condition = builder.condition;
      this.authority = builder.authority;
      this.schema = builder.schema;
      this.scene = builder.scene != null ? builder.scene : builder.id;
      this.logic = builder.logic;
      this.openCondition = builder.openCondition;
      this.orientation = builder.orientation;
      this.reach = builder.reach;
      this.shared = builder.shared;
      this.seats = List.copyOf(builder.seats);
      this.hidesBlock = builder.hidesBlock;
      this.hidden = builder.hidden;
      this.idleLogic = builder.idleLogic;
      this.menu = builder.menu;
      this.heldItems = Set.copyOf(builder.heldItems);
      this.lateHeldItems = List.copyOf(builder.lateHeldItems);
      this.heldTags = List.copyOf(builder.heldTags);
      this.heldCondition = builder.heldCondition;
      this.heldOpenCondition = builder.heldOpenCondition;
      this.heldSlots = Collections.unmodifiableMap(new LinkedHashMap<>(builder.heldSlots));
      this.leavesWhenHurt = builder.leavesWhenHurt;
      this.entityTypes = Set.copyOf(builder.entityTypes);
      this.lateEntityTypes = List.copyOf(builder.lateEntityTypes);
      this.entityTags = List.copyOf(builder.entityTags);
      this.entityKindTests = List.copyOf(builder.entityKindTests);
      this.entityCondition = builder.entityCondition;
      this.entityOpenCondition = builder.entityOpenCondition;
      this.holdsEntityStill = builder.holdsEntityStill;
      this.followsEntity = builder.followsEntity;
   }

   public boolean isEntity() {
      return !this.entityTypes.isEmpty() || !this.lateEntityTypes.isEmpty() || !this.entityTags.isEmpty() || !this.entityKindTests.isEmpty();
   }

   public boolean matchesEntity(Entity entity) {
      if (entity != null && this.isEntity() && entity.isAlive() && !(entity instanceof Player)) {
         EntityType<?> kind = entity.getType();
         boolean listed = this.entityTypes.contains(kind)
            || this.entityTags.stream().anyMatch(kind.builtInRegistryHolder()::is)
            || !this.lateEntityTypes.isEmpty() && this.lateEntityTypes().contains(kind)
            || this.entityKindTests.stream().anyMatch(test -> test.test(kind));
         return listed && this.entityCondition.test(entity);
      } else {
         return false;
      }
   }

   private Set<EntityType<?>> lateEntityTypes() {
      Set<EntityType<?>> resolved = this.resolvedEntityTypes;
      if (resolved != null) {
         return resolved;
      }

      Set<EntityType<?>> found = new LinkedHashSet<>();

      for (Supplier<? extends EntityType<?>> supplier : this.lateEntityTypes) {
         EntityType<?> kind;
         try {
            kind = (EntityType<?>)supplier.get();
         } catch (RuntimeException notYet) {
            return Set.of();
         }

         if (kind == null) {
            return Set.of();
         }

         found.add(kind);
      }

      this.resolvedEntityTypes = Set.copyOf(found);
      return this.resolvedEntityTypes;
   }

   public StationType.EntityOpenCondition entityOpenCondition() {
      return this.entityOpenCondition;
   }

   public boolean holdsEntityStill() {
      return this.holdsEntityStill;
   }

   public boolean followsEntity() {
      return this.followsEntity;
   }

   public Map<String, Function<ItemStack, SlotStorage>> heldSlots() {
      return this.heldSlots;
   }

   public boolean leavesWhenHurt() {
      return this.leavesWhenHurt;
   }

   public boolean isHeld() {
      return !this.heldItems.isEmpty() || !this.lateHeldItems.isEmpty() || !this.heldTags.isEmpty();
   }

   public boolean matchesHeld(ItemStack stack) {
      if (!stack.isEmpty() && this.isHeld()) {
         boolean listed = this.heldItems.contains(stack.getItem())
            || this.heldTags.stream().anyMatch(stack::is)
            || !this.lateHeldItems.isEmpty() && this.lateHeldItems().contains(stack.getItem());
         return listed && this.heldCondition.test(stack);
      } else {
         return false;
      }
   }

   private Set<Item> lateHeldItems() {
      Set<Item> resolved = this.resolvedHeldItems;
      if (resolved != null) {
         return resolved;
      }

      Set<Item> found = new LinkedHashSet<>();

      for (Supplier<? extends Item> supplier : this.lateHeldItems) {
         Item item;
         try {
            item = supplier.get();
         } catch (RuntimeException notYet) {
            return Set.of();
         }

         if (item == null) {
            return Set.of();
         }

         found.add(item);
      }

      this.resolvedHeldItems = Set.copyOf(found);
      return this.resolvedHeldItems;
   }

   public StationType.HeldOpenCondition heldOpenCondition() {
      return this.heldOpenCondition;
   }

   public MenuBinding menuBinding() {
      return this.menu;
   }

   public boolean hidesBlock() {
      return this.hidesBlock;
   }

   public Collection<BlockPos> hiddenBlocks(BlockGetter level, BlockPos pos) {
      if (!this.hidesBlock) {
         return List.of();
      }

      Collection<BlockPos> more = this.hidden.blocks(level, pos);
      if (more.isEmpty()) {
         return List.of(pos);
      }

      Set<BlockPos> all = new LinkedHashSet<>();
      all.add(pos);
      more.forEach(block -> all.add(block.immutable()));
      return all;
   }

   public boolean idleLogic() {
      return this.idleLogic;
   }

   public List<Seat> seats() {
      return this.seats;
   }

   public Optional<Seat> nearestSeat(BlockPos pos, Direction facing, Vec3 player, Predicate<Seat> free) {
      Seat best = null;
      double bestDistance = Double.MAX_VALUE;

      for (Seat seat : this.seats) {
         double distance = seat.worldPosition(pos, facing).distanceToSqr(player);
         if (distance < bestDistance && free.test(seat)) {
            best = seat;
            bestDistance = distance;
         }
      }

      return Optional.ofNullable(best);
   }

   public static StationType.Builder builder(Identifier id) {
      return new StationType.Builder(id);
   }

   public Identifier id() {
      return this.id;
   }

   public Set<Block> blocks() {
      return this.blocks;
   }

   public boolean hasLateBlocks() {
      return !this.lateBlocks.isEmpty();
   }

   public Set<Block> lateBlocks() {
      Set<Block> resolved = this.resolvedLateBlocks;
      if (resolved != null) {
         return resolved;
      }

      Set<Block> found = new LinkedHashSet<>();

      for (Supplier<? extends Collection<? extends Block>> supplier : this.lateBlocks) {
         Collection<? extends Block> some;
         try {
            some = (Collection<? extends Block>)supplier.get();
         } catch (RuntimeException notYet) {
            return Set.of();
         }

         if (some == null) {
            return Set.of();
         }

         for (Block block : some) {
            if (block == null) {
               return Set.of();
            }

            found.add(block);
         }
      }

      this.resolvedLateBlocks = Set.copyOf(found);
      return this.resolvedLateBlocks;
   }

   public StationType.Anchor anchor() {
      return this.anchor;
   }

   public List<TagKey<Block>> tags() {
      return this.tags;
   }

   public boolean matches(BlockState state) {
      boolean listed = this.blocks.contains(state.getBlock())
         || this.tags.stream().anyMatch(state::is)
         || !this.lateBlocks.isEmpty() && this.lateBlocks().contains(state.getBlock());
      return listed && this.condition.test(state);
   }

   public Authority authority() {
      return this.authority;
   }

   public StationSchema schema() {
      return this.schema;
   }

   public Identifier scene() {
      return this.scene;
   }

   public StationLogic.Factory logic() {
      return this.logic;
   }

   public StationType.OpenCondition openCondition() {
      return this.openCondition;
   }

   public StationType.Orientation orientation() {
      return this.orientation;
   }

   public double reach() {
      return this.reach;
   }

   public boolean shared() {
      return this.shared;
   }

   @Override
   public String toString() {
      return "StationType[" + this.id + "]";
   }

   @FunctionalInterface
   public interface Anchor {
      StationType.Anchor SELF = (level, pos, state) -> pos;

      BlockPos resolve(BlockGetter var1, BlockPos var2, BlockState var3);
   }

   public static final class Builder {
      private boolean hidesBlock;
      private StationType.Span hidden = StationType.Span.NONE;
      private boolean idleLogic;
      private final Identifier id;
      private final Set<Block> blocks = new LinkedHashSet<>();
      private final List<Supplier<? extends Collection<? extends Block>>> lateBlocks = new ArrayList<>();
      private StationType.Anchor anchor = StationType.Anchor.SELF;
      private final List<TagKey<Block>> tags = new ArrayList<>();
      private Predicate<BlockState> condition = state -> true;
      private Authority authority = Authority.SERVER;
      private StationSchema schema = StationSchema.EMPTY;
      private Identifier scene;
      private StationLogic.Factory logic = station -> StationLogic.NONE;
      private StationType.OpenCondition openCondition = StationType.OpenCondition.DEFAULT;
      private StationType.Orientation orientation = StationType.Orientation.AUTO;
      private double reach = 6.0;
      private boolean shared = true;
      private final List<Seat> seats = new ArrayList<>();
      private MenuBinding menu;
      private final Set<Item> heldItems = new LinkedHashSet<>();
      private final List<Supplier<? extends Item>> lateHeldItems = new ArrayList<>();
      private final List<TagKey<Item>> heldTags = new ArrayList<>();
      private Predicate<ItemStack> heldCondition = stack -> true;
      private StationType.HeldOpenCondition heldOpenCondition = StationType.HeldOpenCondition.DEFAULT;
      private final Map<String, Function<ItemStack, SlotStorage>> heldSlots = new LinkedHashMap<>();
      private boolean orientationSet;
      private boolean anchorSet;
      private boolean leavesWhenHurt;
      private final Set<EntityType<?>> entityTypes = new LinkedHashSet<>();
      private final List<Supplier<? extends EntityType<?>>> lateEntityTypes = new ArrayList<>();
      private final List<TagKey<EntityType<?>>> entityTags = new ArrayList<>();
      private final List<Predicate<EntityType<?>>> entityKindTests = new ArrayList<>();
      private Predicate<Entity> entityCondition = entity -> true;
      private StationType.EntityOpenCondition entityOpenCondition = StationType.EntityOpenCondition.DEFAULT;
      private boolean holdsEntityStill = true;
      private boolean followsEntity;

      private Builder(Identifier id) {
         this.id = Objects.requireNonNull(id);
      }

      public StationType.Builder blocks(Block... values) {
         this.blocks.addAll(List.of(values));
         return this;
      }

      public StationType.Builder block(Supplier<? extends Block> value) {
         this.lateBlocks.add(() -> {
            Block block = value.get();
            return block == null ? null : List.of(block);
         });
         return this;
      }

      public StationType.Builder blocks(Supplier<? extends Collection<? extends Block>> values) {
         this.lateBlocks.add(Objects.requireNonNull(values));
         return this;
      }

      public StationType.Builder anchor(StationType.Anchor value) {
         this.anchor = Objects.requireNonNull(value);
         this.anchorSet = true;
         return this;
      }

      public StationType.Builder tag(TagKey<Block> tag) {
         this.tags.add(tag);
         return this;
      }

      public StationType.Builder when(Predicate<BlockState> value) {
         this.condition = value;
         return this;
      }

      public StationType.Builder authority(Authority value) {
         this.authority = value;
         return this;
      }

      public StationType.Builder menu(MenuBinding binding) {
         this.menu = Objects.requireNonNull(binding);
         this.authority = Authority.MENU;
         return this;
      }

      public StationType.Builder clientOnly() {
         return this.authority(Authority.CLIENT);
      }

      public StationType.Builder schema(StationSchema value) {
         this.schema = value;
         return this;
      }

      public StationType.Builder scene(Identifier value) {
         this.scene = value;
         return this;
      }

      public StationType.Builder logic(StationLogic.Factory value) {
         this.logic = value;
         return this;
      }

      public StationType.Builder openWhen(StationType.OpenCondition value) {
         this.openCondition = value;
         return this;
      }

      public StationType.Builder orientation(StationType.Orientation value) {
         this.orientation = value;
         this.orientationSet = true;
         return this;
      }

      public StationType.Builder reach(double blocks) {
         this.reach = blocks;
         return this;
      }

      public StationType.Builder exclusive() {
         this.shared = false;
         return this;
      }

      public StationType.Builder hidesBlock() {
         this.hidesBlock = true;
         return this;
      }

      public StationType.Builder hidesBlocks(StationType.Span span) {
         this.hidesBlock = true;
         this.hidden = Objects.requireNonNull(span);
         return this;
      }

      public StationType.Builder idleLogic() {
         this.idleLogic = true;
         return this;
      }

      public StationType.Builder seat(Seat value) {
         if (this.seats.stream().anyMatch(seat -> seat.id().equals(value.id()))) {
            throw new IllegalArgumentException("Station " + this.id + " has two seats named " + value.id());
         }

         this.seats.add(value);
         return this;
      }

      public StationType.Builder heldItems(Item... values) {
         this.heldItems.addAll(List.of(values));
         return this;
      }

      public StationType.Builder heldItem(Supplier<? extends Item> value) {
         this.lateHeldItems.add(Objects.requireNonNull(value));
         return this;
      }

      public StationType.Builder heldTag(TagKey<Item> tag) {
         this.heldTags.add(Objects.requireNonNull(tag));
         return this;
      }

      public StationType.Builder whenHeld(Predicate<ItemStack> value) {
         this.heldCondition = Objects.requireNonNull(value);
         return this;
      }

      public StationType.Builder openWhenHeld(StationType.HeldOpenCondition value) {
         this.heldOpenCondition = Objects.requireNonNull(value);
         return this;
      }

      public StationType.Builder heldSlots(String group, Function<ItemStack, SlotStorage> storage) {
         this.heldSlots.put(Objects.requireNonNull(group), Objects.requireNonNull(storage));
         return this;
      }

      public StationType.Builder leaveWhenHurt() {
         this.leavesWhenHurt = true;
         return this;
      }

      public StationType.Builder entities(EntityType<?>... values) {
         this.entityTypes.addAll(List.of(values));
         return this;
      }

      public StationType.Builder entity(Supplier<? extends EntityType<?>> value) {
         this.lateEntityTypes.add(Objects.requireNonNull(value));
         return this;
      }

      public StationType.Builder entityTag(TagKey<EntityType<?>> tag) {
         this.entityTags.add(Objects.requireNonNull(tag));
         return this;
      }

      public StationType.Builder entitiesWhere(Predicate<EntityType<?>> test) {
         this.entityKindTests.add(Objects.requireNonNull(test));
         return this;
      }

      public StationType.Builder whenEntity(Predicate<Entity> value) {
         this.entityCondition = Objects.requireNonNull(value);
         return this;
      }

      public StationType.Builder openWhenEntity(StationType.EntityOpenCondition value) {
         this.entityOpenCondition = Objects.requireNonNull(value);
         return this;
      }

      public StationType.Builder letEntityMove() {
         this.holdsEntityStill = false;
         return this;
      }

      public StationType.Builder followEntity() {
         this.followsEntity = true;
         return this;
      }

      public StationType build() {
         boolean held = !this.heldItems.isEmpty() || !this.lateHeldItems.isEmpty() || !this.heldTags.isEmpty();
         boolean entity = !this.entityTypes.isEmpty() || !this.lateEntityTypes.isEmpty() || !this.entityTags.isEmpty() || !this.entityKindTests.isEmpty();
         if (held && entity) {
            throw new IllegalStateException("Station " + this.id + " is bound to items and to entities: a station has one of them");
         }

         if (held) {
            this.checkHeld();
         } else if (entity) {
            this.checkEntity();
         } else if (this.blocks.isEmpty() && this.tags.isEmpty() && this.lateBlocks.isEmpty()) {
            throw new IllegalStateException("Station " + this.id + " has no blocks");
         }

         this.checkHeldSlots(held);
         if (this.authority == Authority.CLIENT && this.schema.hasItems()) {
            throw new IllegalStateException(
               "Station " + this.id + " is client-only but has slots or outputs: items can only move between a player and a station through the server"
            );
         }

         if (this.menu != null && this.menu.acceptsMount() && !entity) {
            throw new IllegalStateException(
               "Station " + this.id + " takes a mount's inventory (MenuBinding.mount()) but is not bound to entities: use entities(..)"
            );
         }

         if (this.authority == Authority.MENU) {
            this.checkMenu();
         } else if (this.menu != null) {
            throw new IllegalStateException("Station " + this.id + " has a menu binding but authority " + this.authority);
         }

         return new StationType(this);
      }

      private void checkHeld() {
         String what = this.blocks.isEmpty() && this.tags.isEmpty() && this.lateBlocks.isEmpty()
            ? (
               this.authority != Authority.MENU && this.menu == null
                  ? (
                     this.hidesBlock
                        ? "a hidden block"
                        : (!this.seats.isEmpty() ? "seats" : (this.anchorSet ? "an anchor" : (this.idleLogic ? "idle logic" : null)))
                  )
                  : "a menu"
            )
            : "blocks";
         if (what != null) {
            throw new IllegalStateException("Station " + this.id + " is held (bound to items) and cannot have " + what);
         }

         if (this.orientationSet && this.orientation != StationType.Orientation.PLAYER_FREE) {
            StationsMod.LOGGER.warn("Station {} is held: its orientation is ignored", this.id);
         }

         this.orientation = StationType.Orientation.PLAYER_FREE;
         this.shared = false;
      }

      private void checkEntity() {
         String what = this.blocks.isEmpty() && this.tags.isEmpty() && this.lateBlocks.isEmpty()
            ? (
               this.menu != null && !this.menu.acceptsMount()
                  ? "a menu other than a mount's (MenuBinding.mount())"
                  : (
                     this.hidesBlock
                        ? "a hidden block"
                        : (!this.seats.isEmpty() ? "seats" : (this.anchorSet ? "an anchor" : (this.idleLogic ? "idle logic" : null)))
                  )
            )
            : "blocks";
         if (what != null) {
            throw new IllegalStateException("Station " + this.id + " is bound to entities and cannot have " + what);
         }

         if (this.orientationSet && this.orientation != StationType.Orientation.FIXED) {
            StationsMod.LOGGER.warn("Station {} is bound to entities: its scene turns as the entity's body, the orientation is ignored", this.id);
         }

         this.orientation = StationType.Orientation.FIXED;
      }

      private void checkHeldSlots(boolean held) {
         if (!this.heldSlots.isEmpty()) {
            if (!held) {
               throw new IllegalStateException("Station " + this.id + " binds slots to the held item but is not held: use heldItems(..)");
            }

            this.heldSlots
               .keySet()
               .forEach(
                  name -> {
                     StationSchema.SlotGroup group = this.schema.slotGroups().get(name);
                     if (group == null) {
                        throw new IllegalStateException("Station " + this.id + " binds slot group " + name + " to the held item but has no such group");
                     }

                     if (group.rules().returnOnClose()) {
                        throw new IllegalStateException(
                           "Station "
                              + this.id
                              + ": slot group "
                              + name
                              + " is the held item's own and would give its items back on leaving: make its rules kept()"
                        );
                     }
                  }
               );
         }
      }

      private void checkMenu() {
         if (this.menu == null) {
            throw new IllegalStateException("Station " + this.id + " has authority MENU but no menu binding: use menu(..)");
         }

         this.schema
            .slotGroups()
            .forEach(
               (name, group) -> {
                  int bound = this.menu.groupSize(name);
                  if (bound != group.size()) {
                     throw new IllegalStateException(
                        "Station " + this.id + ": slot group " + name + " has " + group.size() + " slots, its menu binding " + (bound == 0 ? "none" : bound)
                     );
                  }
               }
            );

         for (String output : this.schema.outputs()) {
            if (!this.menu.outputs().containsKey(output)) {
               throw new IllegalStateException("Station " + this.id + ": output " + output + " has no menu slot");
            }
         }
      }

      public StationType register() {
         return Stations.register(this.build());
      }
   }

   @FunctionalInterface
   public interface EntityOpenCondition {
      StationType.EntityOpenCondition DEFAULT = (player, entity) -> !player.isSecondaryUseActive() && !entity.isVehicle();

      boolean test(Player var1, Entity var2);
   }

   @FunctionalInterface
   public interface HeldOpenCondition {
      StationType.HeldOpenCondition DEFAULT = (player, hand, stack) -> !player.isSecondaryUseActive();

      boolean test(Player var1, InteractionHand var2, ItemStack var3);
   }

   @FunctionalInterface
   public interface OpenCondition {
      StationType.OpenCondition DEFAULT = (player, pos, state) -> !player.isSecondaryUseActive()
         || player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();

      boolean test(Player var1, BlockPos var2, BlockState var3);
   }

   public enum Orientation {
      AUTO,
      BLOCK,
      PLAYER,
      PLAYER_FREE,
      FIXED,
      BLOCK_OPPOSITE;

      public Direction resolve(BlockState state, Direction towardsPlayer) {
         Direction fromBlock = blockFacing(state);

         return switch (this) {
            case AUTO -> fromBlock != null ? fromBlock : towardsPlayer;
            case BLOCK -> fromBlock != null ? fromBlock : Direction.NORTH;
            case PLAYER, PLAYER_FREE -> towardsPlayer;
            case FIXED -> Direction.NORTH;
            case BLOCK_OPPOSITE -> fromBlock != null ? fromBlock.getOpposite() : Direction.NORTH;
         };
      }

      private static Direction blockFacing(BlockState state) {
         if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return (Direction)state.getValue(BlockStateProperties.HORIZONTAL_FACING);
         } else if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction facing = (Direction)state.getValue(BlockStateProperties.FACING);
            return facing.getAxis().isHorizontal() ? facing : null;
         } else {
            return null;
         }
      }
   }

   @FunctionalInterface
   public interface Span {
      StationType.Span NONE = (level, pos) -> List.of();

      Collection<BlockPos> blocks(BlockGetter var1, BlockPos var2);
   }
}
