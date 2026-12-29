package com.juego.nieve;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class GeneradorDatos extends BlockEntity {
    private static final float PROBABILIDAD = 0.10F;
    int ronda;

    public GeneradorDatos(BlockPos pos, BlockState estado) {
        super(JuegoNieve.GENERADOR_DATOS.get(), pos, estado);
    }

    public static void tick(Level level, BlockPos pos, BlockState estado, GeneradorDatos datos) {
        // Primer intento al iniciar y luego cada 5 segundos, mientras dure el juego
        if (!Juego.activo() || (datos.ronda == Juego.ronda() && level.getGameTime() % 100 != 0)) {
            return;
        }
        datos.ronda = Juego.ronda();
        BlockPos arriba = pos.above(2);
        if (level.isEmptyBlock(arriba) && level.random.nextFloat() < PROBABILIDAD) {
            level.setBlockAndUpdate(arriba, JuegoNieve.BLOQUE_CARBON.get().defaultBlockState());
        }
    }
}
