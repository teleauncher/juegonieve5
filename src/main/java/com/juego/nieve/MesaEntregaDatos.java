package com.juego.nieve;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class MesaEntregaDatos extends BlockEntity {
    public MesaEntregaDatos(BlockPos pos, BlockState estado) {
        super(JuegoNieve.ENTREGA_DATOS.get(), pos, estado);
    }

    // La pantalla sobresale del bloque: sin esto desapareceria al mirar hacia arriba
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(2.0, 3.0, 2.0);
    }
}
