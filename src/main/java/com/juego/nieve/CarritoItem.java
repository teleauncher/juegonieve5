package com.juego.nieve;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Objeto que coloca el carrito en el suelo. */
public class CarritoItem extends Item {
    public CarritoItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult useOn(UseOnContext contexto) {
        Level level = contexto.getLevel();
        if (!level.isClientSide) {
            BlockPos pos = contexto.getClickedPos().relative(contexto.getClickedFace());
            CarritoEntity carrito = new CarritoEntity(JuegoNieve.CARRITO.get(), level);
            carrito.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, contexto.getRotation(), 0.0F);
            level.addFreshEntity(carrito);
            contexto.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
