package com.juego.nieve;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Mesa donde se ponen materiales (maximo 10).
 * Con fabrica = true, manteniendo clic derecho 3 segundos se fabrica el pedido.
 */
public class MesaMateriales extends BaseEntityBlock {
    private static final int TIEMPO = 3 * 20;
    private final boolean fabrica;

    private record Progreso(BlockPos pos, long inicio, long ultimo) {
    }

    private final Map<UUID, Progreso> progresos = new HashMap<>();

    public MesaMateriales(Properties propiedades, boolean fabrica) {
        super(propiedades);
        this.fabrica = fabrica;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState estado) {
        return new MesaDatos(pos, estado);
    }

    @Override
    public RenderShape getRenderShape(BlockState estado) {
        return RenderShape.MODEL;
    }

    @Override
    public InteractionResult use(BlockState estado, Level level, BlockPos pos, Player p,
                                 InteractionHand mano, BlockHitResult golpe) {
        if (mano != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof MesaDatos mesa)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        ItemStack enMano = p.getItemInHand(mano);
        // Se anota todo clic para no retirar lo recien puesto al seguir presionando
        boolean nuevo = MesaOre.clicNuevo(p);
        if (MesaOre.esMaterial(enMano) || enMano.is(JuegoNieve.VISOR_ROTO.get())) {
            poner(level, pos, mesa, p, enMano);
        } else if (enMano.isEmpty()) {
            // Con una receta completa se fabrica; si no, se agarra un material
            if (fabrica && !p.isShiftKeyDown() && recetaCompleta(mesa)) {
                fabricar(level, pos, mesa, p);
            } else if (nuevo) {
                sacar(mesa, p);
            }
        }
        return InteractionResult.CONSUME;
    }

    private void poner(Level level, BlockPos pos, MesaDatos mesa, Player p, ItemStack enMano) {
        for (int i = 0; i < mesa.items.size(); i++) {
            if (mesa.items.get(i).isEmpty()) {
                mesa.items.set(i, enMano.copyWithCount(1));
                enMano.shrink(1);
                mesa.cambiado();
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
                return;
            }
        }
        MesaOre.aviso(p, "La mesa está llena (máximo 10)");
    }

    private void sacar(MesaDatos mesa, Player p) {
        for (int i = mesa.items.size() - 1; i >= 0; i--) {
            if (!mesa.items.get(i).isEmpty()) {
                ItemStack s = mesa.items.get(i);
                if (MesaOre.esMaterial(s)) {
                    if (MesaOre.inventarioLleno(p)) {
                        MesaOre.aviso(p, "Ya no puedes agarrar otro, ya tienes 3");
                        return;
                    }
                    MesaOre.separado(s);
                }
                p.getInventory().add(s);
                mesa.items.set(i, ItemStack.EMPTY);
                mesa.cambiado();
                return;
            }
        }
    }

    private int contar(MesaDatos mesa, Item item) {
        return (int) mesa.items.stream().filter(s -> s.is(item)).count();
    }

    private boolean esPedido(MesaDatos mesa) {
        int[] pedido = JuegoLaser.pedido();
        if (pedido == null) {
            return false;
        }
        int suma = 0;
        for (int i = 0; i < pedido.length; i++) {
            if (contar(mesa, MesaOre.materiales().get(i)) != pedido[i]) {
                return false;
            }
            suma += pedido[i];
        }
        return total(mesa) == suma;
    }

    private boolean esArreglo(MesaDatos mesa) {
        return total(mesa) == 4 && contar(mesa, JuegoNieve.VISOR_ROTO.get()) == 1
                && contar(mesa, Items.GOLD_INGOT) == 2 && contar(mesa, Items.REDSTONE) == 1;
    }

    private int total(MesaDatos mesa) {
        return (int) mesa.items.stream().filter(s -> !s.isEmpty()).count();
    }

    private boolean recetaCompleta(MesaDatos mesa) {
        return esPedido(mesa) || esArreglo(mesa);
    }

    // Recetas: el pedido de la pantalla y el arreglo (lentes rotos + 2 oro + 1 redstone)
    private void fabricar(Level level, BlockPos pos, MesaDatos mesa, Player p) {
        boolean arreglo = esArreglo(mesa);
        if (arreglo && !(p instanceof ServerPlayer sp && JuegoLaser.necesitaArreglo(sp))) {
            MesaOre.aviso(p, "Solo quien tiene los lentes rotos puede arreglarlos");
            return;
        }
        long ahora = level.getGameTime();
        Progreso antes = progresos.get(p.getUUID());
        // Al mantener el clic, el juego repite el uso cada 4 ticks
        long inicio = antes != null && antes.pos().equals(pos) && ahora - antes.ultimo() <= 6
                ? antes.inicio() : ahora;
        if (ahora - inicio < TIEMPO) {
            progresos.put(p.getUUID(), new Progreso(pos.immutable(), inicio, ahora));
            int llenas = (int) ((ahora - inicio) * 10 / TIEMPO);
            p.displayClientMessage(Component.literal(
                    "Fabricando §a" + "|".repeat(llenas) + "§8" + "|".repeat(10 - llenas)), true);
            return;
        }
        progresos.remove(p.getUUID());
        for (int i = 0; i < mesa.items.size(); i++) {
            mesa.items.set(i, ItemStack.EMPTY);
        }
        mesa.cambiado();
        if (arreglo) {
            JuegoLaser.reparar((ServerPlayer) p);
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.2F);
            return;
        }
        ItemStack pedido = new ItemStack(JuegoNieve.PEDIDO.get());
        pedido.getOrCreateTag().putString("contenido", Arrays.toString(JuegoLaser.pedido()));
        if (!p.getInventory().add(pedido)) {
            p.drop(pedido, false);
        }
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.2F);
        p.displayClientMessage(Component.literal("§a¡Pedido fabricado!"), true);
    }

    @Override
    public void onRemove(BlockState estado, Level level, BlockPos pos, BlockState nuevo, boolean movido) {
        if (!estado.is(nuevo.getBlock()) && level.getBlockEntity(pos) instanceof MesaDatos mesa) {
            Containers.dropContents(level, pos, mesa.items);
        }
        super.onRemove(estado, level, pos, nuevo, movido);
    }
}
