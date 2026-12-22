package com.aura.lamplight.ambrosia.block;

import com.aura.lamplight.ambrosia.AmbrosiaSounds;
import com.aura.lamplight.ambrosia.cookinganims.delight.CookingPotRecipe;
import com.aura.lamplight.ambrosia.cookinganims.platform.Platform;
import com.aura.lamplight.ambrosia.cookinganims.station.KitchenPot;
import com.aura.lamplight.ambrosia.cookinganims.station.PotCooking;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class CookingPotBlockEntity extends BlockEntity implements KitchenPot {
    public static final int SLOTS = 6;
    private static final int MEAL = SLOTS;
    private static final int SERVED = SLOTS + 2;
    public static final int LIQUID_MOST = 4;
    private static final int DISH_MOST = 16;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS + 3, ItemStack.EMPTY);
    private PotFluid base = PotFluid.EMPTY;
    private int liquid;
    private int cookTime;
    private int cookTimeTotal = DEFAULT_TIME;
    private static final int DEFAULT_TIME = com.aura.lamplight.ambrosia.block.CookingPotRecipe.DEFAULT_COOK_TIME;
    private Identifier lastRecipe;
    private final PotCooking cooking = new PotCooking(this);

    public CookingPotBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COOKING_POT, pos, state);
    }

    public boolean canPour(PotFluid pour, ItemStack poured) {
        if (isDish(pour)) {
            ItemStack dish = this.cookinganims$meal();
            return this.liquid == 0 && (dish.isEmpty()
                    || ItemStack.isSameItemSameComponents(dish, dishOf(pour, poured)) && dish.getCount() < DISH_MOST);
        }
        return this.cookinganims$meal().isEmpty() && (this.liquid == 0 || this.base == pour && this.liquid < LIQUID_MOST);
    }

    private static boolean isDish(PotFluid fluid) {
        return fluid != PotFluid.MUSHROOM_STEW && fluid.scoopWith(new ItemStack(Items.BOWL)) != null;
    }

    private static ItemStack dishOf(PotFluid fluid, ItemStack poured) {
        ItemStack dish = CookingPotRecipe.inPot(CookingPotRecipe.servingOf(fluid));
        SuspiciousStewEffects effects = poured.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        if (effects != null) {
            dish.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, effects);
        }
        return dish;
    }

    public void pour(PotFluid pour, ItemStack poured, boolean bucket) {
        if (isDish(pour)) {
            ItemStack dish = this.items.get(MEAL);
            this.items.set(MEAL, dish.isEmpty() ? dishOf(pour, poured) : dish.copyWithCount(dish.getCount() + 1));
        } else {
            this.base = pour;
            this.liquid = bucket ? LIQUID_MOST : this.liquid + 1;
        }
        this.changed();
    }

    public boolean canLadle(ItemStack container) {
        if (!this.cookinganims$meal().isEmpty()) {
            return this.cookinganims$isContainerValid(container);
        }
        return this.liquid > 0 && !container.isEmpty() && this.base.scoopWith(container) != null;
    }

    public ItemStack ladle(ItemStack container) {
        ItemStack serving;
        if (!this.cookinganims$meal().isEmpty()) {
            serving = CookingPotRecipe.outOfPot(this.cookinganims$meal().copyWithCount(1));
            this.items.get(MEAL).shrink(1);
        } else {
            serving = CookingPotRecipe.outOfPot(this.base.scoopWith(container));
            if (--this.liquid <= 0) {
                this.base = PotFluid.EMPTY;
            }
        }
        this.changed();
        return serving;
    }

    public boolean isEmpty() {
        return this.items.subList(0, SLOTS).stream().allMatch(ItemStack::isEmpty);
    }

    public ItemStack popIngredient() {
        for (int i = SLOTS - 1; i >= 0; i--) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty()) {
                this.items.set(i, ItemStack.EMPTY);
                this.changed();
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CookingPotBlockEntity pot) {
        if (level.isClientSide()) {
            return;
        }
        pot.cooking.watchFood(level.getGameTime());
        Optional<RecipeHolder<CookingPotRecipe>> recipe = pot.activeRecipe(level);
        if (recipe.isEmpty()) {
            pot.cookTime = 0;
            return;
        }
        pot.process(recipe.get());
        pot.cooking.afterCooking();
    }

    private Optional<RecipeHolder<CookingPotRecipe>> activeRecipe(Level level) {
        if (!this.cookinganims$isHeated() || this.liquid <= 0 || this.isEmpty()) {
            return Optional.empty();
        }
        ItemStack dish = this.cookinganims$meal();
        return this.cookinganims$findRecipe(level, KitchenPot.ingredients(this))
                .filter(holder -> dish.isEmpty() || ItemStack.isSameItemSameComponents(dish, this.cookinganims$cooked(holder.value()))
                        && dish.getCount() < dish.getMaxStackSize());
    }

    private boolean process(RecipeHolder<CookingPotRecipe> recipe) {
        if (!this.cooking.beforeCooking(recipe)) {
            return false;
        }
        this.cookTimeTotal = this.cooking.timeFor(recipe.value().cookTime());
        if (++this.cookTime < this.cookTimeTotal) {
            return false;
        }
        this.cookTime = 0;
        ItemStack made = this.cookinganims$cooked(recipe.value());
        ItemStack dish = this.items.get(MEAL);
        this.items.set(MEAL, dish.isEmpty() ? made : dish.copyWithCount(dish.getCount() + made.getCount()));
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = this.items.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStackTemplate left = stack.getItem().getCraftingRemainder();
            stack.shrink(1);
            if (left != null) {
                ItemStack remainder = left.create();
                if (!this.cooking.keepLeftover(remainder)) {
                    this.cookinganims$throwOut(remainder);
                }
            }
        }
        if (--this.liquid <= 0) {
            this.base = PotFluid.EMPTY;
        }
        this.level.playSound(null, this.worldPosition, AmbrosiaSounds.COOKING_POT_INSERT, SoundSource.BLOCKS, 1.0F, 1.0F);
        this.changed();
        return true;
    }

    @Override
    public PotCooking cookinganims$cooking() {
        return this.cooking;
    }

    @Override
    public List<RecipeHolder<CookingPotRecipe>> cookinganims$recipes(Level level) {
        List<RecipeHolder<CookingPotRecipe>> all = Platform.INSTANCE.cookingRecipes(level);
        return this.liquid > 0 ? all.stream().filter(holder -> holder.value().base() == this.base).toList() : all;
    }

    @Override
    public Optional<RecipeHolder<CookingPotRecipe>> cookinganims$findRecipe(Level level, List<ItemStack> ingredients) {
        return this.cookinganims$recipes(level).stream()
                .filter(holder -> Platform.INSTANCE.makes(level, holder.value(), ingredients))
                .findFirst();
    }

    @Override
    public int cookinganims$slots() {
        return SLOTS;
    }

    @Override
    public ItemStack cookinganims$getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public void cookinganims$setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        this.changed();
    }

    @Override
    public ItemStack cookinganims$meal() {
        return this.items.get(MEAL);
    }

    @Override
    public boolean cookinganims$isContainerValid(ItemStack container) {
        ItemStack dish = this.cookinganims$meal();
        if (dish.isEmpty() || container.isEmpty()) {
            return false;
        }
        for (PotFluid fluid : PotFluid.values()) {
            if (ItemStack.isSameItem(dish, CookingPotRecipe.servingOf(fluid))) {
                return ItemStack.isSameItem(container, CookingPotRecipe.containerOf(fluid));
            }
        }
        return false;
    }

    @Override
    public boolean cookinganims$servesIn(ItemStack stack) {
        return false;
    }

    @Override
    public ItemStack cookinganims$serve(ItemStack container) {
        if (!this.cookinganims$isContainerValid(container)) {
            return ItemStack.EMPTY;
        }
        ItemStack serving = this.ladle(container);
        container.shrink(1);
        return serving;
    }

    @Override
    public boolean cookinganims$isHeated() {
        return this.getBlockState().getValue(CampfireCookingPotBlock.LIT);
    }

    @Override
    public ContainerData cookinganims$data() {
        return new ContainerData() {
            @Override
            public int get(int id) {
                return id == 0 ? CookingPotBlockEntity.this.cookTime : CookingPotBlockEntity.this.cookTimeTotal;
            }

            @Override
            public void set(int id, int value) {
            }

            @Override
            public int getCount() {
                return 2;
            }
        };
    }

    @Override
    public void cookinganims$awardRecipes(Player player) {
    }

    @Override
    public boolean cookinganims$isInMenu() {
        return false;
    }

    @Override
    public boolean cookinganims$isOurs() {
        return true;
    }

    @Override
    public ItemStack cookinganims$cooked(CookingPotRecipe recipe) {
        ItemStack made = CookingPotRecipe.inPot(recipe.result().create());
        recipe.source().stewEffects().ifPresent(effects -> made.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, effects));
        return made;
    }

    @Override
    public ItemStack cookinganims$resultOf(CookingPotRecipe recipe, RegistryAccess access) {
        return recipe.result().create();
    }

    @Override
    public ItemStack cookinganims$containerOf(CookingPotRecipe recipe, RegistryAccess access) {
        return recipe.container().create();
    }

    @Override
    public String cookinganims$baseKey() {
        return (this.liquid > 0 ? this.base : PotFluid.EMPTY).getSerializedName();
    }

    @Override
    public int cookinganims$servingsLimit() {
        return this.liquid;
    }

    @Override
    public int cookinganims$cookTime() {
        return this.cookTime;
    }

    @Override
    public void cookinganims$setCookTime(int ticks) {
        this.cookTime = ticks;
    }

    @Override
    public int cookinganims$cookTimeTotal() {
        return this.cookTimeTotal;
    }

    @Override
    public void cookinganims$cookFirst(Identifier recipe) {
        if (recipe != null && !recipe.equals(this.lastRecipe)) {
            if (this.lastRecipe != null) {
                this.cookTime = 0;
            }
            this.lastRecipe = recipe;
        }
    }

    @Override
    public boolean cookinganims$cookOnce(RecipeHolder<CookingPotRecipe> recipe) {
        return this.liquid > 0 && !this.isEmpty() && this.process(recipe);
    }

    @Override
    public void cookinganims$throwOut(ItemStack remainder) {
        if (this.level != null) {
            Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0,
                    this.worldPosition.getZ() + 0.5, remainder);
        }
    }

    @Override
    public BlockEntity cookinganims$blockEntity() {
        return this;
    }

    private void changed() {
        this.setChanged();
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        PotFluid shown = this.liquid > 0 ? this.base : PotFluid.EMPTY;
        for (PotFluid fluid : PotFluid.values()) {
            if (!this.items.get(MEAL).isEmpty() && ItemStack.isSameItem(this.items.get(MEAL), CookingPotRecipe.servingOf(fluid))) {
                shown = fluid;
                break;
            }
        }
        BlockState state = this.getBlockState();
        if (state.getValue(CampfireCookingPotBlock.FLUID) != shown) {
            this.level.setBlock(this.worldPosition, state.setValue(CampfireCookingPotBlock.FLUID, shown), Block.UPDATE_ALL);
        }
        this.level.sendBlockUpdated(this.worldPosition, state, this.getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            for (int i = 0; i < this.items.size(); i++) {
                // the dish itself needs a bowl or bottle to be taken, so it is lost with the pot
                if (i != MEAL) {
                    Containers.dropItemStack(this.level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, this.items.get(i));
                }
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output.child("Pot"), this.items);
        output.store("Base", PotFluid.CODEC, this.base);
        output.putInt("Liquid", this.liquid);
        output.putInt("CookProgress", this.cookTime);
        this.cooking.save(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.items.clear();
        input.child("Pot").ifPresent(child -> ContainerHelper.loadAllItems(child, this.items));
        this.base = input.read("Base", PotFluid.CODEC).orElse(PotFluid.EMPTY);
        this.liquid = input.getIntOr("Liquid", 0);
        this.cookTime = input.getIntOr("CookProgress", 0);
        this.cooking.load(input);
        List<ItemStack> old = new ArrayList<>(input.read("Ingredients", ItemStack.CODEC.listOf()).orElse(List.of()));
        for (int i = 0; i < old.size() && i < SLOTS; i++) {
            this.items.set(i, old.get(i));
        }
        PotFluid shown = this.getBlockState().getValue(CampfireCookingPotBlock.FLUID);
        if (input.child("Pot").isEmpty() && shown != PotFluid.EMPTY) {
            if (isDish(shown)) {
                this.items.set(MEAL, CookingPotRecipe.servingOf(shown));
            } else {
                this.base = shown;
                this.liquid = 1;
            }
        }
        ItemStack dish = CookingPotRecipe.inPot(this.items.get(MEAL));
        if (dish.is(Items.SUSPICIOUS_STEW)) {
            input.read("StewEffects", SuspiciousStewEffects.CODEC)
                    .ifPresent(effects -> dish.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, effects));
        }
        this.items.set(MEAL, dish);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
