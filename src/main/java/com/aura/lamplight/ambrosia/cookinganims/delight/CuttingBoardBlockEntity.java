package com.aura.lamplight.ambrosia.cookinganims.delight;

import com.aura.lamplight.ambrosia.block.ModBlockEntities;
import com.aura.lamplight.ambrosia.cookinganims.KitchenRecipes;
import com.aura.lamplight.ambrosia.cookinganims.station.CaughtDrops;
import com.aura.lamplight.ambrosia.cookinganims.station.KitchenBoard;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class CuttingBoardBlockEntity extends BlockEntity implements KitchenBoard, Container {
    private final NonNullList<ItemStack> stored = NonNullList.withSize(1, ItemStack.EMPTY);
    private final NonNullList<ItemStack> layers = NonNullList.withSize(9, ItemStack.EMPTY);
    private final Map<Identifier, Identifier> cuts = new HashMap<>();
    private Identifier cutFirst;
    private boolean carving;

    public CuttingBoardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CUTTING_BOARD, pos, state);
    }

    @Override
    public ItemStack cookinganims$stored() {
        return this.stored.get(0);
    }

    @Override
    public void cookinganims$store(ItemStack stack) {
        this.stored.set(0, stack);
        this.changed();
    }

    @Override
    public boolean cookinganims$isCarving() {
        return this.carving;
    }

    @Override
    public void cookinganims$setCarving(boolean carving) {
        this.carving = carving;
    }

    @Override
    public int cookinganims$maxStack() {
        return 64;
    }

    @Override
    public boolean cookinganims$carve(ItemStack tool) {
        if (!this.cookinganims$stored().isEmpty()) {
            return false;
        }
        this.carving = true;
        this.cookinganims$store(tool.copyWithCount(1));
        this.play(SoundEvents.TRIDENT_HIT_GROUND, 0.8F);
        return true;
    }

    @Override
    public boolean cookinganims$cut(ItemStack tool, Player player) {
        ItemStack item = this.cookinganims$stored();
        if (!(this.level instanceof ServerLevel server) || item.isEmpty() || this.carving) {
            return false;
        }
        CuttingBoardRecipe recipe = this.recipeFor(server, item, tool);
        if (recipe == null) {
            return false;
        }
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(
                server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), tool);
        BlockPos pos = this.worldPosition;
        for (ItemStack piece : recipe.roll(server.getRandom(), fortune)) {
            ItemUtils.spawnItemEntity(server, piece, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 0.0, 0.1, 0.0);
        }
        tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        if (!CaughtDrops.isQuiet()) {
            this.play(SoundEvents.PUMPKIN_CARVE, 0.8F);
        }
        item.shrink(1);
        this.cookinganims$store(item.isEmpty() ? ItemStack.EMPTY : item);
        return true;
    }

    private CuttingBoardRecipe recipeFor(ServerLevel server, ItemStack item, ItemStack tool) {
        if (this.cutFirst != null
                && KitchenRecipes.byId(server, this.cutFirst).orElse(null) instanceof net.minecraft.world.item.crafting.RecipeHolder<?> holder
                && holder.value() instanceof CuttingBoardRecipe chosen
                && chosen.getInput().test(item) && chosen.getTool().test(tool)) {
            return chosen;
        }
        return KitchenRecipes.all(server, ModRecipeTypes.CUTTING).stream()
                .map(net.minecraft.world.item.crafting.RecipeHolder::value)
                .filter(r -> r.getInput().test(item) && r.getTool().test(tool))
                .findFirst().orElse(null);
    }

    private void play(SoundEvent sound, float volume) {
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, volume, 1.0F);
        }
    }

    @Override
    public BlockEntity cookinganims$blockEntity() {
        return this;
    }

    @Override
    public Map<Identifier, Identifier> cookinganims$cuts() {
        return this.cuts;
    }

    @Override
    public void cookinganims$cutsChanged() {
        this.setChanged();
    }

    @Override
    public void cookinganims$cutWith(Identifier recipe) {
        this.cutFirst = recipe;
    }

    @Override
    public NonNullList<ItemStack> cookinganims$layers() {
        return this.layers;
    }

    @Override
    public void cookinganims$layersChanged() {
        this.changed();
    }

    private void changed() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output.child("stored"), this.stored);
        ContainerHelper.saveAllItems(output.child("layers"), this.layers);
        output.putBoolean("carving", this.carving);
        CompoundTag saved = new CompoundTag();
        this.cuts.forEach((item, recipe) -> saved.putString(item.toString(), recipe.toString()));
        output.store("cuts", CompoundTag.CODEC, saved);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored.clear();
        this.layers.clear();
        input.child("stored").ifPresent(child -> ContainerHelper.loadAllItems(child, this.stored));
        input.child("layers").ifPresent(child -> ContainerHelper.loadAllItems(child, this.layers));
        this.carving = input.getBooleanOr("carving", false);
        this.cuts.clear();
        CompoundTag saved = input.read("cuts", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        for (String item : saved.keySet()) {
            Identifier key = Identifier.tryParse(item);
            Identifier recipe = Identifier.tryParse(saved.getStringOr(item, ""));
            if (key != null && recipe != null) {
                this.cuts.put(key, recipe);
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null) {
            Containers.dropContents(this.level, pos, this.stored);
            Containers.dropContents(this.level, pos, this.layers);
        }
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return this.stored.get(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.stored.get(0);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !this.carving && this.layers.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return !this.carving;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack taken = ContainerHelper.removeItem(this.stored, 0, count);
        this.changed();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.stored, 0);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.carving = false;
        this.cookinganims$store(stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        this.stored.clear();
        this.layers.clear();
    }
}
