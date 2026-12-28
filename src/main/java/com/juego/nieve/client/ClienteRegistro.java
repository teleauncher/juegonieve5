package com.juego.nieve.client;

import com.juego.nieve.EstadoCliente;
import com.juego.nieve.Juego;
import com.juego.nieve.JuegoNieve;
import com.juego.nieve.Red;
import net.minecraft.Util;
import com.juego.nieve.JuegoLaser;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = JuegoNieve.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClienteRegistro {

    @SubscribeEvent
    public static void dibujantes(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(JuegoNieve.CARRITO.get(), CarritoRenderer::new);
        e.registerEntityRenderer(JuegoNieve.MOB_LASER.get(), MobLaserRenderer::new);
        e.registerBlockEntityRenderer(JuegoNieve.MESA_DATOS.get(), MesaRenderer::new);
        e.registerBlockEntityRenderer(JuegoNieve.ENTREGA_DATOS.get(), PantallaRenderer::new);
    }

    @SubscribeEvent
    public static void pantalla(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("estado", ClienteRegistro::dibujar);
    }

    @SubscribeEvent
    public static void preparar(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            ItemProperties.register(JuegoNieve.ARCO_NIEVE.get(), new ResourceLocation("pull"),
                    (stack, level, usuario, semilla) -> usuario == null || usuario.getUseItem() != stack ? 0.0F
                            : (stack.getUseDuration() - usuario.getUseItemRemainingTicks()) / 20.0F);
            ItemProperties.register(JuegoNieve.ARCO_NIEVE.get(), new ResourceLocation("pulling"),
                    (stack, level, usuario, semilla) -> usuario != null && usuario.isUsingItem()
                            && usuario.getUseItem() == stack ? 1.0F : 0.0F);
        });
    }

    private static long ultimaPulsacion;
    private static final ResourceLocation GRIETAS_1 =
            new ResourceLocation(JuegoNieve.ID, "textures/gui/grietas_1.png");
    private static final ResourceLocation GRIETAS_2 =
            new ResourceLocation(JuegoNieve.ID, "textures/gui/grietas_2.png");
    private static final ResourceLocation ESCARCHA =
            new ResourceLocation("textures/misc/powder_snow_outline.png");

    private static void dibujarLaser(Minecraft mc, GuiGraphics g, int ancho, int alto, Red.Laser l) {
        if (l.vidas() > 0) {
            // Degradado rojo alrededor de la pantalla (solo con los lentes puestos)
            for (int i = 0; i < 20; i++) {
                int color = ((20 - i) * 6 << 24) | 0xFF0000;
                int d = i * 2;
                g.fill(d, d, ancho - d, d + 2, color);
                g.fill(d, alto - d - 2, ancho - d, alto - d, color);
                g.fill(d, d + 2, d + 2, alto - d - 2, color);
                g.fill(ancho - d - 2, d + 2, ancho - d, alto - d - 2, color);
            }
        }
        if (l.vidas() > 0 && l.vidas() < JuegoLaser.VIDAS) {
            // Lentes agrietados: mas grietas cuantas menos vidas
            RenderSystem.enableBlend();
            g.blit(l.vidas() == 2 ? GRIETAS_1 : GRIETAS_2, 0, 0, -90, 0.0F, 0.0F, ancho, alto, ancho, alto);
        }
        if (l.roto()) {
            g.fill(0, 0, ancho, alto, 0x668800CC);
            g.drawCenteredString(mc.font, "Pulsa ESPACIO: " + l.progreso() + "/" + JuegoLaser.ARREGLAR,
                    ancho / 2, alto / 2 - 30, 0xFFFFFF);
        }
        int arriba = alto / 2 - 50;
        // Vidas: barra vertical a la izquierda dividida en 3
        g.fill(10, arriba, 22, arriba + 100, 0xFF000000);
        for (int i = 0; i < JuegoLaser.VIDAS; i++) {
            int base = arriba + 99 - i * 33;
            g.fill(11, base - 31, 21, base, i < l.vidas() ? 0xFF33DD55 : 0xFF333333);
        }
        // Energia: barra vertical a la derecha con porcentaje
        g.fill(ancho - 22, arriba, ancho - 10, arriba + 102, 0xFF000000);
        g.fill(ancho - 21, arriba + 101 - l.energia(), ancho - 11, arriba + 101, 0xFFFF0000);
        String texto = l.energia() + "%";
        g.drawString(mc.font, texto, ancho - 16 - mc.font.width(texto) / 2, arriba + 106, 0xFFFFFF);
    }

    private static void dibujar(ForgeGui gui, GuiGraphics g, float parcial, int ancho, int alto) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        Red.Laser laser = EstadoCliente.laser(mc.player.getUUID());
        if (laser != null) {
            dibujarLaser(mc, g, ancho, alto, laser);
        }
        Red.Estado e = EstadoCliente.de(mc.player.getUUID());
        if (e == null) {
            return;
        }
        if (e.fuego()) {
            if (e.calor() < 60) {
                // Escarcha de la nieve en polvo: mas fuerte cuanto menos calor
                RenderSystem.enableBlend();
                g.setColor(1.0F, 1.0F, 1.0F, Math.min(1.0F, (60 - e.calor()) / 50.0F));
                g.blit(ESCARCHA, 0, 0, -90, 0.0F, 0.0F, ancho, alto, ancho, alto);
                g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
            if (e.congelado()) {
                g.fill(0, 0, ancho, alto, 0x5566CCFF);
            }
            g.drawString(mc.font, "Calor: " + e.calor() + "%", 10, 10, 0xFFFFFF);
            g.fill(10, 22, 112, 30, 0xFF000000);
            int color = e.calor() > 30 ? 0xFFFF8800 : 0xFF33AAFF;
            g.fill(11, 23, 11 + e.calor(), 29, color);
        }
        if (e.carreras()) {
            dibujarEspacio(mc, g, ancho, alto);
        }
    }

    /** Tecla blanca que se hunde al pulsar espacio. */
    private static void dibujarEspacio(Minecraft mc, GuiGraphics g, int ancho, int alto) {
        if (mc.options.keyJump.isDown()) {
            ultimaPulsacion = Util.getMillis();
        }
        boolean hundida = Util.getMillis() - ultimaPulsacion < 80;
        int x = ancho / 2 - 60;
        int y = alto - 80;
        int baja = hundida ? 4 : 0;
        g.fill(x, y + 4, x + 120, y + 24, 0xFF555555);                 // base de la tecla
        g.fill(x, y + baja, x + 120, y + baja + 20, 0xFF888888);       // borde
        g.fill(x + 1, y + baja + 1, x + 119, y + baja + 19, hundida ? 0xFFD0D0D0 : 0xFFFFFFFF);
        g.drawString(mc.font, "ESPACIO", x + 60 - mc.font.width("ESPACIO") / 2, y + baja + 6, 0x333333, false);
    }
}
