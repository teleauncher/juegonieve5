package com.juego.nieve.client;

import com.juego.nieve.CarritoEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.MinecartModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Dibuja el carrito con el aspecto de una vagoneta. */
public class CarritoRenderer extends EntityRenderer<CarritoEntity> {
    private static final ResourceLocation TEXTURA = new ResourceLocation("textures/entity/minecart.png");
    private final MinecartModel<CarritoEntity> modelo;

    public CarritoRenderer(EntityRendererProvider.Context contexto) {
        super(contexto);
        this.modelo = new MinecartModel<>(contexto.bakeLayer(ModelLayers.MINECART));
    }

    @Override
    public void render(CarritoEntity carrito, float giro, float parcial, PoseStack pose,
                       MultiBufferSource buffer, int luz) {
        pose.pushPose();
        pose.translate(0.0, 0.375, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F - giro));
        pose.scale(-1.0F, -1.0F, 1.0F);
        modelo.renderToBuffer(pose, buffer.getBuffer(modelo.renderType(TEXTURA)), luz,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
        super.render(carrito, giro, parcial, pose, buffer, luz);
    }

    @Override
    public ResourceLocation getTextureLocation(CarritoEntity carrito) {
        return TEXTURA;
    }
}
