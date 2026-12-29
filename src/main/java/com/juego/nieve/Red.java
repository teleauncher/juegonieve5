package com.juego.nieve;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Mensajes entre el servidor y los jugadores. */
public class Red {
    private static final SimpleChannel CANAL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(JuegoNieve.ID, "main"), () -> "5", "5"::equals, "5"::equals);

    public record Estado(UUID id, boolean fuego, int calor, boolean congelado, int progreso, boolean carreras) {
    }

    public record Escapar() {
    }

    public record Laser(UUID id, boolean activo, int vidas, int energia, boolean roto, int progreso) {
    }

    /** 0 rayo fuerte, 1 empieza rayo largo, 2 termina rayo largo, 3 arreglar lentes. */
    public record Accion(int tipo) {
    }

    public static void enviarAccion(int tipo) {
        CANAL.sendToServer(new Accion(tipo));
    }

    public static void enviarATodos(Laser estado) {
        CANAL.send(PacketDistributor.ALL.noArg(), estado);
    }

    /** Cantidad de cada material que pide el pedido actual (null = no hay). */
    public record Pedido(int[] cantidades) {
    }

    public static void enviarPedido(int[] cantidades) {
        CANAL.send(PacketDistributor.ALL.noArg(), new Pedido(cantidades == null ? new int[0] : cantidades));
    }

    /** Un rayo laser que hay que dibujar. */
    public record Rayo(double x1, double y1, double z1, double x2, double y2, double z2, boolean fuerte) {
    }

    public static void enviarRayo(Rayo rayo) {
        CANAL.send(PacketDistributor.ALL.noArg(), rayo);
    }

    public static void registrar() {
        CANAL.registerMessage(5, Rayo.class, (r, b) -> {
            b.writeDouble(r.x1());
            b.writeDouble(r.y1());
            b.writeDouble(r.z1());
            b.writeDouble(r.x2());
            b.writeDouble(r.y2());
            b.writeDouble(r.z2());
            b.writeBoolean(r.fuerte());
        }, b -> new Rayo(b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(),
                b.readDouble(), b.readBoolean()), (r, c) -> {
            c.get().enqueueWork(() -> EstadoCliente.recibir(r));
            c.get().setPacketHandled(true);
        });
        CANAL.registerMessage(4, Pedido.class, (m, b) -> b.writeVarIntArray(m.cantidades()),
                b -> new Pedido(b.readVarIntArray()), (m, c) -> {
                    c.get().enqueueWork(() -> EstadoCliente.pedido = m.cantidades());
                    c.get().setPacketHandled(true);
                });
        CANAL.registerMessage(2, Laser.class, (e, b) -> {
            b.writeUUID(e.id());
            b.writeBoolean(e.activo());
            b.writeInt(e.vidas());
            b.writeInt(e.energia());
            b.writeBoolean(e.roto());
            b.writeInt(e.progreso());
        }, b -> new Laser(b.readUUID(), b.readBoolean(), b.readInt(), b.readInt(), b.readBoolean(), b.readInt()),
                (e, c) -> {
                    c.get().enqueueWork(() -> EstadoCliente.recibir(e));
                    c.get().setPacketHandled(true);
                });
        CANAL.registerMessage(3, Accion.class, (a, b) -> b.writeInt(a.tipo()), b -> new Accion(b.readInt()),
                (a, c) -> {
                    ServerPlayer p = c.get().getSender();
                    c.get().enqueueWork(() -> {
                        if (p != null) {
                            JuegoLaser.accion(p, a.tipo());
                        }
                    });
                    c.get().setPacketHandled(true);
                });
        CANAL.registerMessage(0, Estado.class, Red::escribir, Red::leer, Red::recibirEstado);
        CANAL.registerMessage(1, Escapar.class, (m, b) -> { }, b -> new Escapar(), Red::recibirEscapar);
    }

    public static void enviarATodos(Estado estado) {
        CANAL.send(PacketDistributor.ALL.noArg(), estado);
    }

    public static void enviarEscapar() {
        CANAL.sendToServer(new Escapar());
    }

    private static void escribir(Estado e, FriendlyByteBuf b) {
        b.writeUUID(e.id());
        b.writeBoolean(e.fuego());
        b.writeInt(e.calor());
        b.writeBoolean(e.congelado());
        b.writeInt(e.progreso());
        b.writeBoolean(e.carreras());
    }

    private static Estado leer(FriendlyByteBuf b) {
        return new Estado(b.readUUID(), b.readBoolean(), b.readInt(), b.readBoolean(), b.readInt(), b.readBoolean());
    }

    private static void recibirEstado(Estado e, Supplier<NetworkEvent.Context> contexto) {
        contexto.get().enqueueWork(() -> EstadoCliente.recibir(e));
        contexto.get().setPacketHandled(true);
    }

    private static void recibirEscapar(Escapar m, Supplier<NetworkEvent.Context> contexto) {
        ServerPlayer player = contexto.get().getSender();
        contexto.get().enqueueWork(() -> {
            if (player != null) {
                Juego.forcejear(player);
            }
        });
        contexto.get().setPacketHandled(true);
    }
}
