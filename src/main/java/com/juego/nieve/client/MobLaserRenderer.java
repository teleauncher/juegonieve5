package com.juego.nieve.client;

import com.juego.nieve.JuegoNieve;
import com.juego.nieve.MobLaser;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MobLaserRenderer extends HumanoidMobRenderer<MobLaser, HumanoidModel<MobLaser>> {
    private static final ResourceLocation TEXTURA =
            new ResourceLocation(JuegoNieve.ID, "textures/entity/mob_laser.png");

    public MobLaserRenderer(EntityRendererProvider.Context contexto) {
        super(contexto, new HumanoidModel<>(contexto.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(MobLaser mob) {
        return TEXTURA;
    }
}
