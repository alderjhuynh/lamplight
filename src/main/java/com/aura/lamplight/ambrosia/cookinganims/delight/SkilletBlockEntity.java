package com.aura.lamplight.ambrosia.cookinganims.delight;

import com.aura.lamplight.ambrosia.block.ModBlockEntities;
import com.aura.lamplight.ambrosia.cookinganims.station.Frying;
import com.aura.lamplight.ambrosia.cookinganims.station.FryingPan;
import com.aura.lamplight.ambrosia.cookinganims.station.SkilletCooking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class SkilletBlockEntity extends BlockEntity implements FryingPan {
    private ItemStack stored = ItemStack.EMPTY;
    private final Frying frying = new Frying();

    public SkilletBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FRYING_PAN, pos, state);
    }

    public ItemStack getStoredStack() {
        return this.stored;
    }

    public void setStoredStack(ItemStack stack) {
        this.stored = stack;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    public boolean isHeated() {
        return this.level != null && SkilletBlock.isHeatSource(this.level.getBlockState(this.worldPosition.below()));
    }

    static void tick(Level level, BlockPos pos, BlockState state, SkilletBlockEntity pan) {
        SkilletCooking.check(pan);
        if (!pan.stored.isEmpty() && pan.isHeated()) {
            SkilletCooking.fry(pan, pan.stored);
        }
    }

    @Override
    public Frying cookinganims$frying() {
        return this.frying;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!this.stored.isEmpty()) {
            output.store("stored", ItemStack.CODEC, this.stored);
        }
        CompoundTag saved = new CompoundTag();
        this.frying.save(saved);
        output.store("frying", CompoundTag.CODEC, saved);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = input.read("stored", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.frying.load(input.read("frying", CompoundTag.CODEC).orElseGet(CompoundTag::new));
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
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.stored);
        }
    }
}
