package com.juego.nieve;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Copia en la pantalla del jugador de lo que decide el servidor. */
public class EstadoCliente {
    private static final Map<UUID, Red.Estado> ESTADOS = new HashMap<>();

    public static void recibir(Red.Estado e) {
        if (e.fuego() || e.carreras()) {
            ESTADOS.put(e.id(), e);
        } else {
            ESTADOS.remove(e.id());
        }
    }

    public static Red.Estado de(UUID id) {
        return ESTADOS.get(id);
    }

    public static boolean enFuego(UUID id) {
        Red.Estado e = ESTADOS.get(id);
        return e != null && e.fuego();
    }

    public static boolean congelado(UUID id) {
        Red.Estado e = ESTADOS.get(id);
        return e != null && e.congelado();
    }

    private static final Map<UUID, Red.Laser> LASER = new HashMap<>();

    public static void recibir(Red.Laser e) {
        if (e.activo()) {
            LASER.put(e.id(), e);
        } else {
            LASER.remove(e.id());
        }
    }

    public static Red.Laser laser(UUID id) {
        return LASER.get(id);
    }

    public static boolean roto(UUID id) {
        Red.Laser e = LASER.get(id);
        return e != null && e.roto();
    }

    public static int[] pedido = new int[0];

    /** Rayo visible hasta el instante "fin" (milisegundos). */
    public record Visible(Red.Rayo rayo, long fin) {
    }

    public static final List<Visible> RAYOS = new ArrayList<>();

    public static void recibir(Red.Rayo r) {
        RAYOS.add(new Visible(r, System.currentTimeMillis() + (r.fuerte() ? 300 : 100)));
    }

    public static void limpiar() {
        RAYOS.clear();
        pedido = new int[0];
        ESTADOS.clear();
        LASER.clear();
    }
}
