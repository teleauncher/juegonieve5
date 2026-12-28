package com.juego.nieve;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Guarda hasta 10 materiales puestos sobre una mesa. */
public class MesaDatos extends BlockEntity {
    public final NonNullList<ItemStack> items = NonNullList.withSize(10, ItemStack.EMPTY);

    public MesaDatos(BlockPos pos, BlockState estado) {
        super(JuegoNieve.MESA_DATOS.get(), pos, estado);
    }

    public void cambiado() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public void load(CompoundTag datos) {
        super.load(datos);
        items.clear();
        ContainerHelper.loadAllItems(datos, items);
    }

    @Override
    protected void saveAdditional(CompoundTag datos) {
        super.saveAdditional(datos);
        ContainerHelper.saveAllItems(datos, items);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
