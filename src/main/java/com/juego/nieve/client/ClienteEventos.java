package com.juego.nieve.client;

import com.juego.nieve.CarritoEntity;
import com.juego.nieve.EstadoCliente;
import com.juego.nieve.JuegoNieve;
import com.juego.nieve.Red;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.client.event.ScreenEvent;
import com.juego.nieve.MesaMateriales;
import com.juego.nieve.MesaOre;
import com.juego.nieve.MesaEntrega;
import java.util.UUID;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = JuegoNieve.ID, value = Dist.CLIENT)
public class ClienteEventos {
    private static boolean atacando;
    private static boolean rayoLargo;

    private static boolean puedeDisparar(Minecraft mc) {
        if (mc.player == null || mc.screen != null || EstadoCliente.laser(mc.player.getUUID()) == null
                || EstadoCliente.laser(mc.player.getUUID()).vidas() <= 0
                || !mc.player.getMainHandItem().isEmpty()) {
            return false;
        }
        // Mirando una mesa o un carrito, el clic se usa para ellos
        if (mc.hitResult instanceof BlockHitResult bloque && mc.level != null) {
            Block b = mc.level.getBlockState(bloque.getBlockPos()).getBlock();
            if (b instanceof MesaOre || b instanceof MesaMateriales || b instanceof MesaEntrega) {
                return false;
            }
        }
        return !(mc.hitResult instanceof EntityHitResult e && e.getEntity() instanceof CarritoEntity);
    }

    @SubscribeEvent
    public static void clics(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!puedeDisparar(mc)) {
            return;
        }
        if (e.isAttack()) {
            if (!atacando) {
                Red.enviarAccion(0);
                atacando = true;
            }
            e.setSwingHand(false);
            e.setCanceled(true);
        } else if (e.isUseItem()) {
            e.setSwingHand(false);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tickCliente(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null) {
            return;
        }
        if (!mc.options.keyAttack.isDown()) {
            atacando = false;
        }
        boolean quiere = mc.options.keyUse.isDown() && puedeDisparar(mc);
        if (quiere != rayoLargo) {
            rayoLargo = quiere;
            Red.enviarAccion(quiere ? 1 : 2);
        }
        UUID id = mc.player.getUUID();
        mc.player.setForcedPose(EstadoCliente.roto(id) ? Pose.SWIMMING : null);
        // Cuenta cada pulsacion de espacio, aunque sean muy rapidas
        while (mc.options.keyJump.consumeClick()) {
            if (EstadoCliente.congelado(id)) {
                Red.enviarEscapar();
            } else if (EstadoCliente.roto(id)) {
                Red.enviarAccion(3);
            } else if (mc.player.getVehicle() instanceof CarritoEntity carrito) {
                carrito.impulsar();
            }
        }
    }

    @SubscribeEvent
    public static void teclas(MovementInputUpdateEvent e) {
        Input input = e.getInput();
        UUID id = e.getEntity().getUUID();
        if (EstadoCliente.congelado(id) || EstadoCliente.roto(id)) {
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        } else {
            if (e.getEntity().getVehicle() instanceof CarritoEntity) {
                input.jumping = false;
            }
            Red.Estado estado = EstadoCliente.de(id);
            if (estado != null && estado.carreras()) {
                input.shiftKeyDown = false; // sin agacharse durante las carreras
            }
        }
    }

    @SubscribeEvent
    public static void bloqueDeHielo(RenderPlayerEvent.Post e) {
        if (!EstadoCliente.congelado(e.getEntity().getUUID())) {
            return;
        }
        PoseStack pose = e.getPoseStack();
        pose.pushPose();
        pose.translate(-0.6, 0.0, -0.6);
        pose.scale(1.2F, 2.1F, 1.2F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.ICE.defaultBlockState(), pose,
                e.getMultiBufferSource(), e.getPackedLight(), OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        pose.popPose();
    }

    // No deja agarrar los lentes puestos (evita que se dupliquen)
    private static boolean sobreLentes(Screen pantalla) {
        if (pantalla instanceof AbstractContainerScreen<?> inventario) {
            Slot casilla = inventario.getSlotUnderMouse();
            return casilla != null && casilla.getItem().is(JuegoNieve.VISOR.get())
                    && casilla.getItem().isEnchanted();
        }
        return false;
    }

    @SubscribeEvent
    public static void raton(ScreenEvent.MouseButtonPressed.Pre e) {
        if (sobreLentes(e.getScreen())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tecla(ScreenEvent.KeyPressed.Pre e) {
        if (e.getKeyCode() != 256 && sobreLentes(e.getScreen())) { // 256 = Escape
            e.setCanceled(true);
        }
    }

    /** Rayos laser: nucleo brillante con un halo rojo, como el haz de un faro. */
    @SubscribeEvent
    public static void rayos(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                || EstadoCliente.RAYOS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long ahora = System.currentTimeMillis();
        EstadoCliente.RAYOS.removeIf(v -> v.fin() < ahora);
        Vec3 camara = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        PoseStack pose = e.getPoseStack();
        for (EstadoCliente.Visible v : EstadoCliente.RAYOS) {
            Red.Rayo r = v.rayo();
            Vec3 inicio = new Vec3(r.x1(), r.y1(), r.z1());
            Vec3 linea = new Vec3(r.x2(), r.y2(), r.z2()).subtract(inicio);
            float largo = (float) linea.length();
            if (largo < 0.1F) {
                continue;
            }
            int alto = Mth.ceil(largo);
            pose.pushPose();
            pose.translate(inicio.x - camara.x, inicio.y - camara.y, inicio.z - camara.z);
            Vec3 dir = linea.normalize();
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F),
                    new Vector3f((float) dir.x, (float) dir.y, (float) dir.z)));
            pose.scale(1.0F, largo / alto, 1.0F);
            pose.translate(-0.5, 0.0, -0.5);
            BeaconRenderer.renderBeaconBeam(pose, buffer, BeaconRenderer.BEAM_LOCATION, e.getPartialTick(),
                    1.0F, mc.level.getGameTime(), 0, alto, new float[] {1.0F, 0.05F, 0.05F},
                    r.fuerte() ? 0.07F : 0.035F, r.fuerte() ? 0.15F : 0.08F);
            pose.popPose();
        }
        buffer.endBatch();
    }

    @SubscribeEvent
    public static void salir(ClientPlayerNetworkEvent.LoggingOut e) {
        EstadoCliente.limpiar();
    }
}
