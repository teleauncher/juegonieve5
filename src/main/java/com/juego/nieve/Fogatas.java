package com.juego.nieve;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Fogatas con tiempo limitado y barra encima. */
public class Fogatas {
    public static final String ETIQUETA = "juegonieve_cartel";
    private static final int DURACION = 10 * 20;
    private static final int POR_CARBON = 20;
    private static final int CARBON_PARA_ENCENDER = 3;

    private static class Fogata {
        int resta = DURACION;
        AreaEffectCloud cartel; // entidad invisible que muestra la barra
    }

    private static final Map<GlobalPos, Fogata> FOGATAS = new HashMap<>();

    private static boolean encendida(BlockState estado) {
        return estado.getBlock() instanceof CampfireBlock && estado.getValue(CampfireBlock.LIT);
    }

    public static void registrar(ServerLevel nivel, BlockPos pos) {
        if (encendida(nivel.getBlockState(pos))) {
            FOGATAS.computeIfAbsent(GlobalPos.of(nivel.dimension(), pos.immutable()), k -> new Fogata());
        }
    }

    /** Hay una fogata encendida a 5 bloques o menos. */
    public static boolean hayCerca(ServerPlayer p) {
        BlockPos centro = p.blockPosition();
        boolean hay = false;
        for (BlockPos pos : BlockPos.betweenClosed(centro.offset(-5, -2, -5), centro.offset(5, 2, 5))) {
            int dx = pos.getX() - centro.getX();
            int dz = pos.getZ() - centro.getZ();
            if (dx * dx + dz * dz <= 25 && encendida(p.level().getBlockState(pos))) {
                registrar(p.serverLevel(), pos);
                hay = true;
            }
        }
        return hay;
    }

    public static void clic(PlayerInteractEvent.RightClickBlock e) {
        Player jugador = e.getEntity();
        boolean enJuego = e.getLevel().isClientSide
                ? EstadoCliente.enFuego(jugador.getUUID())
                : jugador instanceof ServerPlayer sp && Juego.de(sp) != null;
        BlockState estado = e.getLevel().getBlockState(e.getPos());
        if (!enJuego || !(estado.getBlock() instanceof CampfireBlock)) {
            return;
        }
        ItemStack mano = e.getItemStack();
        boolean carbon = mano.is(ItemTags.COALS);
        boolean lit = estado.getValue(CampfireBlock.LIT);
        boolean mechero = !lit && (mano.is(Items.FLINT_AND_STEEL) || mano.is(Items.FIRE_CHARGE));
        if (!carbon && !mechero) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!(e.getLevel() instanceof ServerLevel nivel) || !(jugador instanceof ServerPlayer p)) {
            return;
        }
        if (mechero) {
            p.sendSystemMessage(Component.literal("Solo se enciende con 3 carbones."));
            return;
        }
        BlockPos pos = e.getPos();
        if (lit) {
            registrar(nivel, pos);
            Fogata f = FOGATAS.get(GlobalPos.of(nivel.dimension(), pos));
            if (f.resta > DURACION - POR_CARBON) {
                p.displayClientMessage(Component.literal("§cLa fogata ya está al máximo"), true);
                return;
            }
            f.resta = Math.min(DURACION, f.resta + POR_CARBON);
            gastar(p, mano, 1);
            actualizar(nivel, pos, f);
        } else {
            int total = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.is(ItemTags.COALS)) {
                    total += s.getCount();
                }
            }
            if (total < CARBON_PARA_ENCENDER) {
                p.sendSystemMessage(Component.literal("Necesitas 3 carbones para encenderla."));
                return;
            }
            if (estado.getValue(CampfireBlock.WATERLOGGED)) {
                return;
            }
            gastar(p, mano, CARBON_PARA_ENCENDER);
            nivel.setBlockAndUpdate(pos, estado.setValue(CampfireBlock.LIT, true));
            registrar(nivel, pos);
        }
        nivel.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.2F);
    }

    /** Gasta primero el carbon de la mano y despues el resto del inventario. */
    private static void gastar(ServerPlayer p, ItemStack mano, int cantidad) {
        if (p.getAbilities().instabuild) {
            return;
        }
        int quita = Math.min(cantidad, mano.getCount());
        mano.shrink(quita);
        int falta = cantidad - quita;
        for (int i = 0; falta > 0 && i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(ItemTags.COALS)) {
                int n = Math.min(falta, s.getCount());
                s.shrink(n);
                falta -= n;
            }
        }
        p.containerMenu.broadcastChanges();
    }

    public static void tick(MinecraftServer server) {
        Iterator<Map.Entry<GlobalPos, Fogata>> it = FOGATAS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<GlobalPos, Fogata> entrada = it.next();
            ServerLevel nivel = server.getLevel(entrada.getKey().dimension());
            BlockPos pos = entrada.getKey().pos();
            if (nivel == null || !nivel.isLoaded(pos)) {
                continue;
            }
            Fogata f = entrada.getValue();
            BlockState estado = nivel.getBlockState(pos);
            boolean sigue = encendida(estado);
            if (sigue && --f.resta <= 0) {
                nivel.setBlockAndUpdate(pos, estado.setValue(CampfireBlock.LIT, false));
                nivel.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.0F);
                sigue = false;
            }
            if (!sigue) {
                if (f.cartel != null) {
                    f.cartel.discard();
                }
                it.remove();
            } else if (f.cartel == null || f.cartel.isRemoved() || f.resta % 20 == 0) {
                actualizar(nivel, pos, f);
            }
        }
    }

    private static void actualizar(ServerLevel nivel, BlockPos pos, Fogata f) {
        if (f.cartel == null || f.cartel.isRemoved()) {
            f.cartel = new AreaEffectCloud(nivel, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5);
            f.cartel.setRadius(0.0F);
            f.cartel.setDuration(1_000_000);
            f.cartel.setCustomNameVisible(true);
            f.cartel.addTag(ETIQUETA);
            nivel.addFreshEntity(f.cartel);
        }
        int segundos = (f.resta + 19) / 20;
        int llenas = Math.min(10, segundos);
        f.cartel.setCustomName(Component.literal(
                "§6" + "|".repeat(llenas) + "§8" + "|".repeat(10 - llenas) + " §f" + segundos + "s"));
    }

    public static void limpiar() {
        for (Fogata f : FOGATAS.values()) {
            if (f.cartel != null) {
                f.cartel.discard();
            }
        }
        FOGATAS.clear();
    }
}
