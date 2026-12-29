package com.juego.nieve;

import net.minecraft.commands.Commands;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = JuegoNieve.ID)
public class Eventos {

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("hieloyfuego")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("iniciar").executes(c -> {
                    int n = Juego.iniciar(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Hielo y fuego iniciado: " + n + " jugador(es)."), true);
                    return n;
                }))
                .then(Commands.literal("terminar").executes(c -> {
                    Juego.terminar(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Hielo y fuego terminado."), true);
                    return 1;
                }))
                .then(Commands.literal("quitar").executes(c -> {
                    Juego.quitarObjetos(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Arcos y carbón eliminados."), true);
                    return 1;
                })));

        e.getDispatcher().register(Commands.literal("juegoslazer")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("iniciar").executes(c -> {
                    int n = JuegoLaser.iniciar(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Juegos lazer iniciado: " + n + " jugador(es)."), true);
                    return n;
                }))
                .then(Commands.literal("terminar").executes(c -> {
                    JuegoLaser.terminar(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Juegos lazer terminado."), true);
                    return 1;
                })));

        e.getDispatcher().register(Commands.literal("carreras")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("iniciar").executes(c -> {
                    int n = Carreras.iniciar(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Carreras iniciadas: " + n + " jugador(es)."), true);
                    return n;
                }))
                .then(Commands.literal("terminar").executes(c -> {
                    Carreras.terminar(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Carreras terminadas."), true);
                    return 1;
                }))
                .then(Commands.literal("quitar").executes(c -> {
                    Carreras.quitarCarritos(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Carritos eliminados."), true);
                    return 1;
                })));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p) {
            Juego.tick(p);
            JuegoLaser.tick(p);
        }
    }

    @SubscribeEvent
    public static void impacto(ProjectileImpactEvent e) {
        Projectile bola = e.getProjectile();
        if (!bola.level().isClientSide
                && bola.getPersistentData().getBoolean(ArcoNieveItem.MARCA)
                && e.getRayTraceResult() instanceof EntityHitResult golpe
                && golpe.getEntity() instanceof ServerPlayer objetivo
                && objetivo != bola.getOwner()) {
            Juego.congelar(objetivo, false);
        }
    }

    @SubscribeEvent
    public static void ataque(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Juego.Jugador j = Juego.de(p);
            if (j != null && j.inmunidad > 0 && e.getSource().is(DamageTypes.ON_FIRE)) {
                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void muerte(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Juego.alMorir(p);
            JuegoLaser.alMorir(p);
        }
    }

    // Durante las carreras nadie se baja del carrito
    @SubscribeEvent
    public static void bajar(EntityMountEvent e) {
        if (e.isDismounting() && e.getEntityMounting() instanceof ServerPlayer p && p.isAlive()
                && e.getEntityBeingMounted() instanceof CarritoEntity carrito && !carrito.isRemoved()
                && Carreras.participa(p.getUUID())) {
            e.setCanceled(true);
        }
    }

    // Un jugador congelado no puede atacar ni usar objetos
    private static boolean congelado(Entity entidad) {
        if (entidad instanceof ServerPlayer p) {
            Juego.Jugador j = Juego.de(p);
            return (j != null && j.congelado) || JuegoLaser.roto(p);
        }
        return EstadoCliente.congelado(entidad.getUUID()) || EstadoCliente.roto(entidad.getUUID());
    }

    @SubscribeEvent
    public static void golpear(AttackEntityEvent e) {
        if (congelado(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void usarObjeto(PlayerInteractEvent.RightClickItem e) {
        if (congelado(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void usarBloque(PlayerInteractEvent.RightClickBlock e) {
        if (congelado(e.getEntity())) {
            e.setCanceled(true);
            return;
        }
        Fogatas.clic(e);
    }

    @SubscribeEvent
    public static void romper(PlayerInteractEvent.LeftClickBlock e) {
        if (congelado(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    // Nada se puede colocar encima de una fogata
    @SubscribeEvent
    public static void encimaDeFogata(BlockEvent.EntityPlaceEvent e) {
        if (e.getLevel().getBlockState(e.getPos().below()).getBlock() instanceof CampfireBlock) {
            e.setCanceled(true);
        }
    }

    // Ni los materiales del juego ni los lentes rotos se pueden tirar
    @SubscribeEvent
    public static void tirar(ItemTossEvent e) {
        ItemStack s = e.getEntity().getItem();
        boolean rotos = s.is(JuegoNieve.VISOR_ROTO.get()) && e.getPlayer() instanceof ServerPlayer sp
                && JuegoLaser.participa(sp);
        if (e.getPlayer() instanceof ServerPlayer p && (rotos || MesaOre.esDelJuego(s))
                && p.getInventory().add(s.copy())) {
            e.setCanceled(true);
            p.inventoryMenu.sendAllDataToRemote();
        }
    }

    // Tampoco se pueden recoger mas de 3 del suelo
    @SubscribeEvent
    public static void recoger(EntityItemPickupEvent e) {
        if (MesaOre.esDelJuego(e.getItem().getItem()) && MesaOre.inventarioLleno(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    // El casco no se pierde al morir
    @SubscribeEvent
    public static void soltar(LivingDropsEvent e) {
        e.getDrops().removeIf(d -> MesaOre.esDelJuego(d.getItem()) || d.getItem().is(JuegoNieve.VISOR.get())
                || d.getItem().is(JuegoNieve.VISOR_ROTO.get()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void colocar(BlockEvent.EntityPlaceEvent e) {
        if (Juego.activo() && e.getLevel() instanceof ServerLevel nivel) {
            Fogatas.registrar(nivel, e.getPos());
        }
    }

    @SubscribeEvent
    public static void mundo(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            Fogatas.tick(e.getServer());
            JuegoLaser.generar(e.getServer());
        }
    }

    // Borra carteles antiguos que hayan quedado guardados en el mundo
    @SubscribeEvent
    public static void cargar(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() && (e.getEntity().getTags().contains(Fogatas.ETIQUETA)
                || e.getEntity().getTags().contains(JuegoLaser.ETIQUETA))) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void cerrando(ServerStoppingEvent e) {
        Fogatas.limpiar();
    }

    @SubscribeEvent
    public static void usarEntidad(PlayerInteractEvent.EntityInteract e) {
        if (congelado(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void apagar(ServerStoppedEvent e) {
        Juego.olvidar();
        Carreras.olvidar();
        JuegoLaser.olvidar();
    }
}
