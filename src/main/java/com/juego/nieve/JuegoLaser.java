package com.juego.nieve;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Juego "juegos lazer". */
public class JuegoLaser {
    public static final String ETIQUETA = "juegonieve_mob";
    public static final int VIDAS = 3;
    public static final int ARREGLAR = 100;      // al romperse los lentes
    public static final int LEVANTARSE = 20;     // golpe cuando ya no tienes lentes
    private static final int INMUNIDAD = 3 * 20;

    private static class Jugador {
        int vidas = VIDAS;
        float energia = 100.0F;
        boolean rayoLargo;
        boolean roto;
        int pulsaciones;
        int necesarias;
        int inmunidad;
        int espera;
        double x, z;
        boolean reponer;
    }

    private static final Map<UUID, Jugador> JUGADORES = new HashMap<>();

    private static int cuenta;        // ticks que faltan para empezar
    private static final int DURACION = 15 * 60 * 20;
    private static int tiempo;        // ticks que quedan de partida
    private static final Map<UUID, Integer> PUNTOS = new HashMap<>();
    private static final Map<UUID, ServerBossEvent> BARRAS = new HashMap<>();

    public static void entregado(ServerPlayer p) {
        if (participa(p)) {
            int puntos = PUNTOS.merge(p.getUUID(), 1, Integer::sum);
            p.server.getPlayerList().broadcastSystemMessage(Component.literal(
                    "§a" + p.getGameProfile().getName() + " entregó un pedido. Puntos: " + puntos), false);
            barra(p);
        }
    }

    /** Barra superior con el tiempo que queda y los puntos de cada uno. */
    private static void barra(ServerPlayer p) {
        ServerBossEvent barra = BARRAS.computeIfAbsent(p.getUUID(), id -> new ServerBossEvent(
                Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS));
        int segundos = (tiempo + 19) / 20;
        barra.setName(Component.literal(String.format("Tiempo %02d:%02d  |  Puntos: %d",
                segundos / 60, segundos % 60, PUNTOS.getOrDefault(p.getUUID(), 0))));
        barra.setProgress(tiempo / (float) DURACION);
        barra.addPlayer(p);
    }

    /** Quita todo lo que da este juego. */
    private static void limpiarInventario(ServerPlayer p) {
        p.getInventory().clearOrCountMatchingItems(s -> MesaOre.esDelJuego(s)
                        || s.is(JuegoNieve.VISOR_ROTO.get()) || s.is(JuegoNieve.PEDIDO.get()),
                -1, p.inventoryMenu.getCraftSlots());
        p.containerMenu.broadcastChanges();
    }
    private static int[] pedido;      // cantidad de cada material, o null

    public static int[] pedido() {
        return pedido;
    }

    public static void nuevoPedido(ServerLevel nivel) {
        pedido = new int[MesaOre.materiales().size()];
        int total = 1 + nivel.random.nextInt(5);
        for (int i = 0; i < total; i++) {
            pedido[nivel.random.nextInt(pedido.length)]++;
        }
        Red.enviarPedido(pedido);
    }

    public static boolean participa(ServerPlayer p) {
        return JUGADORES.containsKey(p.getUUID());
    }

    public static boolean roto(ServerPlayer p) {
        Jugador j = JUGADORES.get(p.getUUID());
        return j != null && j.roto;
    }

    public static int iniciar(MinecraftServer server) {
        terminar(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator()) {
                continue;
            }
            ItemStack antes = p.getItemBySlot(EquipmentSlot.HEAD);
            if (!antes.isEmpty() && !antes.is(JuegoNieve.VISOR.get())) {
                ItemStack copia = antes.copy();
                if (!p.getInventory().add(copia)) {
                    p.drop(copia, false);
                }
            }
            ponerVisor(p);
            JUGADORES.put(p.getUUID(), new Jugador());
            enviar(p, JUGADORES.get(p.getUUID()));
            p.sendSystemMessage(Component.literal(
                    "¡Juegos lazer! Con la mano vacía: clic izquierdo, rayo fuerte; clic derecho, rayo largo."));
            if (p.level().getDifficulty() == Difficulty.PEACEFUL) {
                p.sendSystemMessage(Component.literal("§cCambia la dificultad: en Pacífico los monstruos no atacan."));
            }
        }
        cuenta = JUGADORES.isEmpty() ? 0 : 10 * 20;
        return JUGADORES.size();
    }

    public static void terminar(MinecraftServer server) {
        if (!JUGADORES.isEmpty() && !PUNTOS.isEmpty()) {
            server.getPlayerList().broadcastSystemMessage(Component.literal("§e--- Puntuación final ---"), false);
            PUNTOS.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).forEach(dato -> {
                ServerPlayer p = server.getPlayerList().getPlayer(dato.getKey());
                if (p != null) {
                    server.getPlayerList().broadcastSystemMessage(Component.literal(
                            p.getGameProfile().getName() + ": " + dato.getValue()), false);
                }
            });
        }
        BARRAS.values().forEach(ServerBossEvent::removeAllPlayers);
        BARRAS.clear();
        PUNTOS.clear();
        tiempo = 0;
        for (UUID id : JUGADORES.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                p.setForcedPose(null);
                p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                limpiarInventario(p);
            }
            Red.enviarATodos(new Red.Laser(id, false, 0, 0, false, 0));
        }
        JUGADORES.clear();
        cuenta = 0;
        pedido = null;
        Red.enviarPedido(null);
        for (ServerLevel nivel : server.getAllLevels()) {
            for (MobLaser mob : nivel.getEntities(JuegoNieve.MOB_LASER.get(), m -> true)) {
                mob.discard();
            }
        }
    }

    public static void olvidar() {
        BARRAS.clear();
        PUNTOS.clear();
        tiempo = 0;
        cuenta = 0;
        pedido = null;
        JUGADORES.clear();
    }

    private static void ponerVisor(ServerPlayer p) {
        ItemStack visor = new ItemStack(JuegoNieve.VISOR.get());
        visor.enchant(Enchantments.BINDING_CURSE, 1); // impide quitarselo
        p.setItemSlot(EquipmentSlot.HEAD, visor);
    }

    private static void enviar(ServerPlayer p, Jugador j) {
        Red.enviarATodos(new Red.Laser(p.getUUID(), true, j.vidas, (int) j.energia, j.roto, j.roto ? j.necesarias - j.pulsaciones : 0));
    }

    public static void accion(ServerPlayer p, int tipo) {
        Jugador j = JUGADORES.get(p.getUUID());
        if (j == null || !p.isAlive()) {
            return;
        }
        if (tipo == 3) {
            if (j.roto && ++j.pulsaciones >= j.necesarias) {
                j.roto = false;
                j.pulsaciones = 0;
                j.inmunidad = INMUNIDAD;
                p.setForcedPose(null);
                sonido(p, SoundEvents.ANVIL_USE);
            }
            enviar(p, j);
            return;
        }
        if (tipo == 2) {
            j.rayoLargo = false;
        } else if (j.vidas <= 0 || p.isSpectator()) {
            return;
        } else if (tipo == 1) {
            j.rayoLargo = true;
        } else if (tipo == 0 && j.energia >= 25.0F && j.espera == 0) {
            j.energia -= 25.0F;
            j.espera = 10;
            MobLaser mob = disparar(p, 32.0, true);
            if (mob != null) {
                mob.kill();
            }
            sonido(p, JuegoNieve.SONIDO_LASER.get());
            enviar(p, j);
        }
    }

    public static void tick(ServerPlayer p) {
        Jugador j = JUGADORES.get(p.getUUID());
        if (j == null) {
            // Quita los lentes a quien los conserve de una partida terminada
            ItemStack cabeza = p.getItemBySlot(EquipmentSlot.HEAD);
            if (cabeza.is(JuegoNieve.VISOR.get()) && cabeza.isEnchanted()) {
                p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            }
            return;
        }
        if (!p.isAlive()) {
            return;
        }
        quitarCopias(p);
        if (j.vidas > 0 && !p.getItemBySlot(EquipmentSlot.HEAD).is(JuegoNieve.VISOR.get())) {
            ponerVisor(p);
        }
        if (j.reponer) {
            j.reponer = false;
            if (j.vidas <= 0 && !p.getInventory().contains(new ItemStack(JuegoNieve.VISOR_ROTO.get()))) {
                darRoto(p);
            }
        }
        if (j.espera > 0) {
            j.espera--;
        }
        if (j.inmunidad > 0) {
            j.inmunidad--;
        }
        if (j.roto) {
            p.setForcedPose(Pose.SWIMMING);
            double dx = p.getX() - j.x;
            double dz = p.getZ() - j.z;
            if (dx * dx + dz * dz > 0.04) {
                p.connection.teleport(j.x, p.getY(), j.z, p.getYRot(), p.getXRot());
            }
        } else if (j.rayoLargo && j.energia > 0 && j.vidas > 0) {
            j.energia = Math.max(0.0F, j.energia - 0.5F); // 10 % por segundo
            if (p.tickCount % 10 == 0) {
                sonido(p, JuegoNieve.SONIDO_LASER_LARGO.get());
            }
            MobLaser mob = disparar(p, 48.0, false);
            if (mob != null) {
                mob.quemar();
            }
        } else if (!j.rayoLargo) {
            j.energia = Math.min(100.0F, j.energia + 0.25F); // recarga 5 % por segundo
        }
        if (p.tickCount % 4 == 0) {
            enviar(p, j);
        }
    }

    /** Dibuja el rayo y devuelve el monstruo alcanzado, si hay alguno. */
    private static MobLaser disparar(ServerPlayer p, double alcance, boolean fuerte) {
        ServerLevel nivel = p.serverLevel();
        Vec3 ojos = p.getEyePosition();
        Vec3 mira = p.getLookAngle();
        Vec3 fin = ojos.add(mira.scale(alcance));
        HitResult pared = nivel.clip(new ClipContext(ojos, fin,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        fin = pared.getLocation();
        EntityHitResult golpe = ProjectileUtil.getEntityHitResult(nivel, p, ojos, fin,
                new AABB(ojos, fin).inflate(1.0), e -> e instanceof MobLaser && e.isAlive());
        if (golpe != null) {
            fin = golpe.getEntity().position().add(0.0, 1.0, 0.0);
        }
        // Sale un poco abajo y a la derecha de los ojos para que se vea en primera persona
        Vec3 derecha = mira.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 inicio = ojos.add(derecha.scale(0.2)).add(0.0, -0.2, 0.0).add(mira.scale(0.4));
        Red.enviarRayo(new Red.Rayo(inicio.x, inicio.y, inicio.z, fin.x, fin.y, fin.z, fuerte));
        return golpe != null ? (MobLaser) golpe.getEntity() : null;
    }

    public static boolean cazable(ServerPlayer p) {
        Jugador j = JUGADORES.get(p.getUUID());
        return j != null && !j.roto; // tambien persiguen a quien no tiene lentes
    }

    public static boolean necesitaArreglo(ServerPlayer p) {
        Jugador j = JUGADORES.get(p.getUUID());
        return j != null && j.vidas <= 0 && !j.roto;
    }

    /** Lentes reparados en la mesa: vuelven las 3 vidas. */
    public static void reparar(ServerPlayer p) {
        Jugador j = JUGADORES.get(p.getUUID());
        j.vidas = VIDAS;
        j.energia = 100.0F;
        j.inmunidad = INMUNIDAD;
        quitarRotos(p);
        ponerVisor(p);
        enviar(p, j);
    }

    public static void alMorir(ServerPlayer p) {
        Jugador j = JUGADORES.get(p.getUUID());
        if (j != null) {
            j.reponer = true;
            j.roto = false;
            j.pulsaciones = 0;
            j.rayoLargo = false;
        }
    }

    private static void darRoto(ServerPlayer p) {
        ItemStack roto = new ItemStack(JuegoNieve.VISOR_ROTO.get());
        if (!p.getInventory().add(roto)) {
            p.drop(roto, false);
        }
    }

    private static void quitarRotos(ServerPlayer p) {
        p.getInventory().clearOrCountMatchingItems(s -> s.is(JuegoNieve.VISOR_ROTO.get()),
                -1, p.inventoryMenu.getCraftSlots());
        p.containerMenu.broadcastChanges();
    }

    /** Los lentes solo pueden estar en la cabeza: borra cualquier copia. */
    private static void quitarCopias(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            boolean cabeza = i == 39;
            if (!cabeza && p.getInventory().getItem(i).is(JuegoNieve.VISOR.get())) {
                p.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        if (p.containerMenu.getCarried().is(JuegoNieve.VISOR.get())) {
            p.containerMenu.setCarried(ItemStack.EMPTY);
        }
    }

    /** Un monstruo golpea a un jugador. */
    public static void golpe(ServerPlayer p) {
        Jugador j = JUGADORES.get(p.getUUID());
        if (j == null || j.roto || j.inmunidad > 0) {
            return;
        }
        j.inmunidad = INMUNIDAD;
        sonido(p, SoundEvents.GLASS_BREAK);
        if (j.vidas <= 0) {
            derribar(p, j, LEVANTARSE);
        } else if (--j.vidas <= 0) {
            derribar(p, j, ARREGLAR);
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            darRoto(p);
        }
        enviar(p, j);
    }

    private static void derribar(ServerPlayer p, Jugador j, int pulsaciones) {
        j.roto = true;
        j.rayoLargo = false;
        j.pulsaciones = 0;
        j.necesarias = pulsaciones;
        p.stopRiding();
        j.x = p.getX();
        j.z = p.getZ();
    }

    private static void sonido(ServerPlayer p, net.minecraft.sounds.SoundEvent sonido) {
        p.level().playSound(null, p.blockPosition(), sonido, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Cada 5 segundos aparece un monstruo cerca de cada jugador (maximo 2 por jugador). */
    public static void generar(MinecraftServer server) {
        if (JUGADORES.isEmpty()) {
            return;
        }
        if (cuenta > 0) {
            if (cuenta % 20 == 0) {
                titulo(server, "§e" + cuenta / 20);
            }
            if (--cuenta == 0) {
                titulo(server, "§a¡YA!");
                nuevoPedido(server.overworld());
                tiempo = DURACION;
            }
            return;
        }
        if (--tiempo <= 0) {
            titulo(server, "§c¡TIEMPO!");
            terminar(server);
            return;
        }
        if (tiempo % 20 == 0) {
            for (UUID id : JUGADORES.keySet()) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p != null) {
                    barra(p);
                }
            }
        }
        if (server.getTickCount() % 20 == 0) {
            Red.enviarPedido(pedido); // para quien se conecte despues
        }
        if (server.getTickCount() % 100 != 0) {
            return;
        }
        for (UUID id : JUGADORES.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null || !p.isAlive()) {
                continue;
            }
            ServerLevel nivel = p.serverLevel();
            if (nivel.getEntities(JuegoNieve.MOB_LASER.get(), m -> true).size() >= JUGADORES.size() * 2) {
                continue;
            }
            BlockPos sitio = buscarSitio(nivel, p.blockPosition());
            if (sitio != null) {
                MobLaser mob = new MobLaser(JuegoNieve.MOB_LASER.get(), nivel);
                mob.moveTo(sitio.getX() + 0.5, sitio.getY(), sitio.getZ() + 0.5, 0.0F, 0.0F);
                mob.setPersistenceRequired();
                mob.addTag(ETIQUETA);
                nivel.addFreshEntity(mob);
            }
        }
    }

    private static void titulo(MinecraftServer server, String texto) {
        for (UUID id : JUGADORES.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(texto)));
                sonido(p, SoundEvents.UI_BUTTON_CLICK.value());
            }
        }
    }

    private static BlockPos buscarSitio(ServerLevel nivel, BlockPos centro) {
        for (int intento = 0; intento < 20; intento++) {
            double angulo = nivel.random.nextDouble() * Math.PI * 2;
            int distancia = 8 + nivel.random.nextInt(8);
            BlockPos base = centro.offset((int) (Math.cos(angulo) * distancia), 0,
                    (int) (Math.sin(angulo) * distancia));
            for (int dy = 3; dy >= -5; dy--) {
                BlockPos pos = base.above(dy);
                if (nivel.isLoaded(pos)
                        && !nivel.getBlockState(pos.below()).getCollisionShape(nivel, pos.below()).isEmpty()
                        && nivel.getBlockState(pos).getCollisionShape(nivel, pos).isEmpty()
                        && nivel.getBlockState(pos.above()).getCollisionShape(nivel, pos.above()).isEmpty()) {
                    return pos;
                }
            }
        }
        return null;
    }
}
