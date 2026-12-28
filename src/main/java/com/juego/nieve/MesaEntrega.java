package com.juego.nieve;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Mesa negra donde se entregan los pedidos; lleva una pantalla detras. */
public class MesaEntrega extends BaseEntityBlock {
    public static final DirectionProperty MIRA = HorizontalDirectionalBlock.FACING;

    public MesaEntrega(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
        estados.add(MIRA);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext contexto) {
        return defaultBlockState().setValue(MIRA, contexto.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState estado) {
        return new MesaEntregaDatos(pos, estado);
    }

    @Override
    public RenderShape getRenderShape(BlockState estado) {
        return RenderShape.MODEL;
    }

    @Override
    public InteractionResult use(BlockState estado, Level level, BlockPos pos, Player p,
                                 InteractionHand mano, BlockHitResult golpe) {
        ItemStack s = p.getItemInHand(mano);
        if (!s.is(JuegoNieve.PEDIDO.get())) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel nivel) {
            int[] actual = JuegoLaser.pedido();
            if (actual == null || !s.hasTag()
                    || !s.getTag().getString("contenido").equals(Arrays.toString(actual))) {
                MesaOre.aviso(p, "Ese no es el pedido de la pantalla");
            } else {
                s.shrink(1);
                nivel.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.0F, 1.0F);
                nivel.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
                        "§a" + p.getGameProfile().getName() + " entregó un pedido"), false);
                JuegoLaser.nuevoPedido(nivel);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
