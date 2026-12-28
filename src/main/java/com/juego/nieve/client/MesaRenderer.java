package com.juego.nieve.client;

import com.juego.nieve.MesaDatos;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Muestra los materiales encima de la mesa en dos filas de cinco. */
public class MesaRenderer implements BlockEntityRenderer<MesaDatos> {
    public MesaRenderer(BlockEntityRendererProvider.Context contexto) {
    }

    @Override
    public void render(MesaDatos mesa, float parcial, PoseStack pose, MultiBufferSource buffer,
                       int luz, int capa) {
        if (mesa.getLevel() == null) {
            return;
        }
        int luzArriba = LevelRenderer.getLightColor(mesa.getLevel(), mesa.getBlockPos().above());
        for (int i = 0; i < mesa.items.size(); i++) {
            ItemStack s = mesa.items.get(i);
            if (s.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.14 + (i % 5) * 0.18, 1.01 + i * 0.001, 0.3 + (i / 5) * 0.4);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F)); // acostado sobre la mesa
            pose.scale(0.3F, 0.3F, 0.3F);
            Minecraft.getInstance().getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED,
                    luzArriba, capa, pose, buffer, mesa.getLevel(), i);
            pose.popPose();
        }
    }
}
