package com.juego.nieve;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Mesa que entrega un material. Se pueden llevar 3 como maximo, sin apilarse. */
public class MesaOre extends Block {
    private final Supplier<Item> material;

    public MesaOre(Properties propiedades, Supplier<Item> material) {
        super(propiedades);
        this.material = material;
    }

    public static List<Item> materiales() {
        return List.of(Items.DIAMOND, Items.GOLD_INGOT, Items.EMERALD, Items.REDSTONE,
                Items.LAPIS_LAZULI, Items.COPPER_INGOT);
    }

    public static boolean esMaterial(ItemStack s) {
        return materiales().contains(s.getItem());
    }

    /** Material entregado por las mesas (los normales de Minecraft no cuentan). */
    public static boolean esDelJuego(ItemStack s) {
        return esMaterial(s) && s.hasTag() && s.getTag().contains("juegonieve_uno");
    }

    public static final int MAXIMO = 3;
    private static final Map<UUID, Long> ULTIMO_CLIC = new HashMap<>();

    public static boolean inventarioLleno(Player p) {
        int total = esMaterial(p.containerMenu.getCarried()) ? p.containerMenu.getCarried().getCount() : 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (esMaterial(s)) {
                total += s.getCount();
            }
        }
        return total >= MAXIMO;
    }

    /** Una marca unica en cada material evita que se junten en un mismo espacio. */
    public static ItemStack separado(ItemStack s) {
        s.getOrCreateTag().putUUID("juegonieve_uno", UUID.randomUUID());
        return s;
    }

    /** Falso mientras se mantiene el clic, para agarrar solo uno por pulsacion. */
    public static boolean clicNuevo(Player p) {
        long ahora = p.level().getGameTime();
        Long antes = ULTIMO_CLIC.put(p.getUUID(), ahora);
        return antes == null || Math.abs(ahora - antes) > 6;
    }

    public static void aviso(Player p, String texto) {
        p.displayClientMessage(Component.literal("§c" + texto), true);
    }

    @Override
    public InteractionResult use(BlockState estado, Level level, BlockPos pos, Player p,
                                 InteractionHand mano, BlockHitResult golpe) {
        if (!level.isClientSide) {
            if (!clicNuevo(p)) {
                return InteractionResult.CONSUME;
            }
            if (inventarioLleno(p)) {
                aviso(p, "Ya no puedes agarrar otro, ya tienes 3");
            } else {
                p.getInventory().add(separado(new ItemStack(material.get())));
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
