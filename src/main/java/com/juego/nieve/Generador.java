package com.juego.nieve;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Al iniciar Hielo y Fuego puede hacer aparecer un bloque de carbon encima. */
public class Generador extends BaseEntityBlock {
    public Generador(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState estado) {
        return new GeneradorDatos(pos, estado);
    }

    @Override
    public RenderShape getRenderShape(BlockState estado) {
        return RenderShape.MODEL;
    }

    // Colocado a mitad de partida, espera a la siguiente
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState estado, LivingEntity quien, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof GeneradorDatos datos) {
            datos.ronda = Juego.ronda();
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState estado,
                                                                  BlockEntityType<T> tipo) {
        return level.isClientSide ? null
                : createTickerHelper(tipo, JuegoNieve.GENERADOR_DATOS.get(), GeneradorDatos::tick);
    }
}
