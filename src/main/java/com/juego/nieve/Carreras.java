package com.juego.nieve;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Juego de carreras: solo carritos, sin calor ni congelacion. */
public class Carreras {
    private static final Set<UUID> JUGADORES = new HashSet<>();

    public static boolean participa(UUID id) {
        return JUGADORES.contains(id);
    }

    public static int iniciar(MinecraftServer server) {
        terminar(server);
        quitarCarritos(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator()) {
                continue;
            }
            JUGADORES.add(p.getUUID());
            CarritoEntity carrito = new CarritoEntity(JuegoNieve.CARRITO.get(), p.serverLevel());
            carrito.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0F);
            p.serverLevel().addFreshEntity(carrito);
            p.stopRiding();
            p.startRiding(carrito, true);
            enviar(p);
            p.sendSystemMessage(Component.literal("¡Empiezan las carreras!"));
        }
        return JUGADORES.size();
    }

    public static void terminar(MinecraftServer server) {
        Set<UUID> antes = new HashSet<>(JUGADORES);
        JUGADORES.clear();
        for (UUID id : antes) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                enviar(p);
            } else {
                Red.enviarATodos(new Red.Estado(id, false, 0, false, 0, false));
            }
        }
    }

    public static void quitarCarritos(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.getInventory().clearOrCountMatchingItems(s -> s.is(JuegoNieve.CARRITO_ITEM.get()),
                    -1, p.inventoryMenu.getCraftSlots());
            p.containerMenu.broadcastChanges();
        }
        // Tambien los carritos colocados (en las zonas cargadas del mundo)
        for (ServerLevel nivel : server.getAllLevels()) {
            for (CarritoEntity carrito : nivel.getEntities(JuegoNieve.CARRITO.get(), c -> true)) {
                carrito.ejectPassengers();
                carrito.discard();
            }
        }
    }

    public static void olvidar() {
        JUGADORES.clear();
    }

    private static void enviar(ServerPlayer p) {
        Juego.Jugador j = Juego.de(p);
        if (j != null) {
            Juego.enviar(p, j);
        } else {
            Red.enviarATodos(new Red.Estado(p.getUUID(), false, 0, false, 0, participa(p.getUUID())));
        }
    }
}
