package com.juego.nieve.client;

import com.juego.nieve.EstadoCliente;
import com.juego.nieve.MesaEntrega;
import com.juego.nieve.MesaEntregaDatos;
import com.juego.nieve.MesaOre;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.client.model.data.ModelData;

/** Pantalla de 3 x 2 bloques con el pedido actual. */
public class PantallaRenderer implements BlockEntityRenderer<MesaEntregaDatos> {
    private static final int LUZ = 0xF000F0; // siempre iluminada
    private static final String[] NOMBRES = {"Diamante", "Oro", "Esmeralda", "Redstone", "Lapislázuli", "Cobre"};

    public PantallaRenderer(BlockEntityRendererProvider.Context contexto) {
    }

    @Override
    public void render(MesaEntregaDatos mesa, float parcial, PoseStack pose, MultiBufferSource buffer,
                       int luz, int capa) {
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-mesa.getBlockState().getValue(MesaEntrega.MIRA).toYRot()));
        panel(pose, buffer, Blocks.GRAY_CONCRETE, -1.6F, 0.95F, -0.52F, 3.2F, 2.1F);
        panel(pose, buffer, Blocks.BLACK_CONCRETE, -1.5F, 1.0F, -0.5F, 3.0F, 2.0F);

        int[] pedido = EstadoCliente.pedido;
        if (pedido.length == 0) {
            texto(pose, buffer, "Esperando pedido...", 0.0F, 2.1F, 0xAAAAAA);
        } else {
            texto(pose, buffer, "PEDIDO", 0.0F, 2.85F, 0xFFDD33);
            float y = 2.4F;
            for (int i = 0; i < pedido.length; i++) {
                if (pedido[i] == 0) {
                    continue;
                }
                pose.pushPose();
                pose.translate(-0.75, y, -0.38);
                pose.scale(0.28F, 0.28F, 0.28F);
                Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(MesaOre.materiales().get(i)),
                        ItemDisplayContext.FIXED, LUZ, capa, pose, buffer, mesa.getLevel(), i);
                pose.popPose();
                texto(pose, buffer, pedido[i] + " x " + NOMBRES[i], 0.25F, y + 0.07F, 0xFFFFFF);
                y -= 0.3F;
            }
        }
        pose.popPose();
    }

    private void panel(PoseStack pose, MultiBufferSource buffer, Block bloque,
                       float x, float y, float z, float ancho, float alto) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(ancho, alto, 0.1F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(bloque.defaultBlockState(), pose, buffer,
                LUZ, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        pose.popPose();
    }

    private void texto(PoseStack pose, MultiBufferSource buffer, String t, float x, float y, int color) {
        Font letra = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(x, y, -0.39);
        pose.scale(0.018F, -0.018F, 0.018F);
        letra.drawInBatch(t, -letra.width(t) / 2.0F, 0.0F, color, false, pose.last().pose(), buffer,
                Font.DisplayMode.NORMAL, 0, LUZ);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(MesaEntregaDatos mesa) {
        return true;
    }
}
