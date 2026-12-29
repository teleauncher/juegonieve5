package com.juego.nieve;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class GeneradorDatos extends BlockEntity {
    private static final float PROBABILIDAD = 0.10F;
    int ronda;

    public GeneradorDatos(BlockPos pos, BlockState estado) {
        super(JuegoNieve.GENERADOR_DATOS.get(), pos, estado);
    }

    public static void tick(Level level, BlockPos pos, BlockState estado, GeneradorDatos datos) {
        if (!Juego.activo() || datos.ronda == Juego.ronda()) {
            return;
        }
        datos.ronda = Juego.ronda();
        BlockPos arriba = pos.above(2);
        if (level.getBlockState(arriba).is(Blocks.COAL_BLOCK)) {
            level.removeBlock(arriba, false); // el de la partida anterior
        }
        if (level.isEmptyBlock(arriba) && level.random.nextFloat() < PROBABILIDAD) {
            level.setBlockAndUpdate(arriba, Blocks.COAL_BLOCK.defaultBlockState());
        }
    }
}
