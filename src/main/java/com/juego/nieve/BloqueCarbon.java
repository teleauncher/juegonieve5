package com.juego.nieve;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Carbon del generador: con clic derecho se recoge 1 en cualquier modo de juego. */
public class BloqueCarbon extends Block {
    public BloqueCarbon(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult use(BlockState estado, Level level, BlockPos pos, Player p,
                                 InteractionHand mano, BlockHitResult golpe) {
        if (!level.isClientSide && level.getBlockState(pos).is(this)) {
            level.removeBlock(pos, false);
            ItemStack carbon = new ItemStack(Items.COAL);
            if (!p.getInventory().add(carbon)) {
                p.drop(carbon, false);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
