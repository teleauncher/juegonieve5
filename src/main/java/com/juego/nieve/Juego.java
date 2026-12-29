package com.juego.nieve;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Juego "hielo y fuego": arco de nieve, calor y congelacion. */
public class Juego {
    public static final int PULSACIONES = 20;
    private static final float ENFRIAR = 100.0F / (60 * 20); // de 100 a 0 en 1 minuto
    private static final float CALENTAR = 5.0F / 20;         // +5% por segundo
    private static final int INMUNIDAD = 5 * 20;

    public static class Jugador {
        float calor = 100.0F;
        boolean congelado;
        boolean porFrio;
        boolean fogata;
        int pulsaciones;
        int inmunidad;
        double x, z;
    }

    private static final Map<UUID, Jugador> JUGADORES = new HashMap<>();

    public static Jugador de(ServerPlayer p) {
        return JUGADORES.get(p.getUUID());
    }

    private static int ronda; // aumenta cada vez que se inicia el juego

    public static int ronda() {
        return ronda;
    }

    public static boolean activo() {
        return !JUGADORES.isEmpty();
    }

    public static int iniciar(MinecraftServer server) {
        terminar(server);
        ronda++;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator()) {
                continue;
            }
            Jugador j = new Jugador();
            JUGADORES.put(p.getUUID(), j);
            ItemStack arco = new ItemStack(JuegoNieve.ARCO_NIEVE.get());
            if (!p.getInventory().contains(arco)) {
                p.getInventory().add(arco);
            }
            enviar(p, j);
            p.sendSystemMessage(Component.literal("¡Empieza Hielo y Fuego!"));
        }
        return JUGADORES.size();
    }

    public static void terminar(MinecraftServer server) {
        Map<UUID, Jugador> antes = new HashMap<>(JUGADORES);
        JUGADORES.clear();
        for (UUID id : antes.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                p.clearFire();
            }
            Red.enviarATodos(new Red.Estado(id, false, 0, false, 0, Carreras.participa(id)));
        }
        Fogatas.limpiar();
    }

    public static void quitarObjetos(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.stopUsingItem();
            p.getInventory().clearOrCountMatchingItems(
                    s -> s.is(JuegoNieve.ARCO_NIEVE.get()) || s.is(ItemTags.COALS) || s.is(Items.COAL_BLOCK),
                    -1, p.inventoryMenu.getCraftSlots());
            p.containerMenu.broadcastChanges();
        }
    }

    public static void olvidar() {
        JUGADORES.clear();
    }

    public static void alMorir(ServerPlayer p) {
        Jugador j = de(p);
        if (j != null) {
            j.congelado = false;
            j.calor = 100.0F;
            j.pulsaciones = 0;
            j.inmunidad = 0;
            enviar(p, j);
        }
    }

    public static void enviar(ServerPlayer p, Jugador j) {
        Red.enviarATodos(new Red.Estado(p.getUUID(), true, (int) Math.ceil(j.calor),
                j.congelado, j.porFrio && j.congelado ? -1 : j.pulsaciones, Carreras.participa(p.getUUID())));
    }

    public static void congelar(ServerPlayer p, boolean porFrio) {
        Jugador j = de(p);
        if (j == null || j.congelado || j.inmunidad > 0) {
            return;
        }
        j.congelado = true;
        j.porFrio = porFrio;
        j.pulsaciones = 0;
        p.stopRiding();
        p.stopUsingItem();
        j.x = p.getX();
        j.z = p.getZ();
        sonido(p, true);
        enviar(p, j);
    }

    public static void forcejear(ServerPlayer p) {
        Jugador j = de(p);
        if (j == null || !j.congelado || j.porFrio) {
            return;
        }
        j.pulsaciones++;
        if (j.pulsaciones >= PULSACIONES) {
            j.congelado = false;
            j.pulsaciones = 0;
            j.inmunidad = INMUNIDAD;
            sonido(p, false);
        }
        enviar(p, j);
    }

    private static void sonido(ServerPlayer p, boolean congelar) {
        p.level().playSound(null, p.blockPosition(),
                congelar ? SoundEvents.PLAYER_HURT_FREEZE : SoundEvents.GLASS_BREAK,
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void tick(ServerPlayer p) {
        Jugador j = de(p);
        if (j == null || !p.isAlive() || p.isSpectator()) {
            return;
        }
        if (j.inmunidad > 0) {
            j.inmunidad--;
            // Llamas solo visuales (el dano por fuego se cancela en Eventos)
            p.setRemainingFireTicks(5);
            if (j.inmunidad == 0) {
                p.clearFire();
            }
        }
        if (p.tickCount % 10 == 0) {
            j.fogata = Fogatas.hayCerca(p);
        }
        if (j.congelado) {
            double dx = p.getX() - j.x;
            double dz = p.getZ() - j.z;
            if (dx * dx + dz * dz > 0.04) {
                p.connection.teleport(j.x, p.getY(), j.z, p.getYRot(), p.getXRot());
            }
        } else {
            if (j.fogata) {
                j.calor = Math.min(100.0F, j.calor + CALENTAR);
            } else {
                j.calor = Math.max(0.0F, j.calor - ENFRIAR);
            }
            if (j.calor <= 0.0F) {
                congelar(p, true);
            }
        }
        if (p.tickCount % 5 == 0) {
            enviar(p, j);
        }
    }
}
