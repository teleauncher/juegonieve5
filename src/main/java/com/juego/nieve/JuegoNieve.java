package com.juego.nieve;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(JuegoNieve.ID)
public class JuegoNieve {
    public static final String ID = "juegonieve";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<EntityType<?>> ENTIDADES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);

    public static final RegistryObject<EntityType<CarritoEntity>> CARRITO = ENTIDADES.register("carrito",
            () -> EntityType.Builder.<CarritoEntity>of(CarritoEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.7F)
                    .clientTrackingRange(10)
                    .build(ID + ":carrito"));

    public static final RegistryObject<Item> ARCO_NIEVE = ITEMS.register("arco_nieve",
            () -> new ArcoNieveItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CARRITO_ITEM = ITEMS.register("carrito",
            () -> new CarritoItem(new Item.Properties().stacksTo(1)));

    public static final DeferredRegister<Block> BLOQUES =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<BlockEntityType<?>> DATOS_BLOQUE =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    public static final List<RegistryObject<Item>> MESAS = new ArrayList<>();

    public static final RegistryObject<Item> VISOR = ITEMS.register("visor",
            () -> new VisorItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> VISOR_ROTO = ITEMS.register("visor_roto",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> PEDIDO = ITEMS.register("pedido",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<EntityType<MobLaser>> MOB_LASER = ENTIDADES.register("mob_laser",
            () -> EntityType.Builder.<MobLaser>of(MobLaser::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build(ID + ":mob_laser"));

    private static final List<RegistryObject<Block>> MESAS_CON_DATOS = new ArrayList<>();

    static {
        // Tres versiones de cada mesa; todas funcionan igual
        for (String v : new String[] {"", "_2", "_3"}) {
            mesaOre("mesa_diamante" + v, () -> Items.DIAMOND);
            mesaOre("mesa_oro" + v, () -> Items.GOLD_INGOT);
            mesaOre("mesa_esmeralda" + v, () -> Items.EMERALD);
            mesaOre("mesa_redstone" + v, () -> Items.REDSTONE);
            mesaOre("mesa_lapislazuli" + v, () -> Items.LAPIS_LAZULI);
            mesaOre("mesa_cobre" + v, () -> Items.COPPER_INGOT);
            MESAS_CON_DATOS.add(bloque("mesa_deposito" + v, () -> new MesaMateriales(madera(), false)));
            MESAS_CON_DATOS.add(bloque("mesa_fabrica" + v, () -> new MesaMateriales(madera(), true)));
        }
    }

    public static final RegistryObject<Block> MESA_ENTREGA = bloque("mesa_entrega",
            () -> new MesaEntrega(madera()));
    public static final RegistryObject<BlockEntityType<MesaEntregaDatos>> ENTREGA_DATOS =
            DATOS_BLOQUE.register("entrega",
                    () -> BlockEntityType.Builder.of(MesaEntregaDatos::new, MESA_ENTREGA.get()).build(null));
    public static final RegistryObject<Block> GENERADOR = bloque("generador_carbon",
            () -> new Generador(madera()));
    public static final RegistryObject<BlockEntityType<GeneradorDatos>> GENERADOR_DATOS =
            DATOS_BLOQUE.register("generador",
                    () -> BlockEntityType.Builder.of(GeneradorDatos::new, GENERADOR.get()).build(null));
    public static final RegistryObject<Block> BLOQUE_CARBON = bloque("bloque_carbon",
            () -> new BloqueCarbon(BlockBehaviour.Properties.of().strength(0.8F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> BLOQUE_SALTO_ALTO = bloque("bloque_salto_alto",
            () -> new Block(BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> BLOQUE_SALTO = bloque("bloque_salto",
            () -> new Block(BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> BLOQUE_IMPULSO = bloque("bloque_impulso",
            () -> new Block(BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.METAL)));
    public static final RegistryObject<BlockEntityType<MesaDatos>> MESA_DATOS = DATOS_BLOQUE.register("mesa",
            () -> BlockEntityType.Builder.of(MesaDatos::new,
                    MESAS_CON_DATOS.stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    private static BlockBehaviour.Properties madera() {
        return BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.WOOD);
    }

    private static RegistryObject<Block> bloque(String nombre, Supplier<Block> creador) {
        RegistryObject<Block> b = BLOQUES.register(nombre, creador);
        MESAS.add(ITEMS.register(nombre, () -> new BlockItem(b.get(), new Item.Properties())));
        return b;
    }

    private static void mesaOre(String nombre, Supplier<Item> material) {
        bloque(nombre, () -> new MesaOre(madera(), material));
    }

    private void atributos(EntityAttributeCreationEvent e) {
        e.put(MOB_LASER.get(), MobLaser.atributos().build());
    }

    public static final DeferredRegister<SoundEvent> SONIDOS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);
    public static final RegistryObject<SoundEvent> SONIDO_LASER = sonido("laser");
    public static final RegistryObject<SoundEvent> SONIDO_LASER_LARGO = sonido("laser_largo");

    private static RegistryObject<SoundEvent> sonido(String nombre) {
        return SONIDOS.register(nombre,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, nombre)));
    }

    public JuegoNieve() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTIDADES.register(bus);
        BLOQUES.register(bus);
        SONIDOS.register(bus);
        DATOS_BLOQUE.register(bus);
        bus.addListener(this::atributos);
        bus.addListener(this::pestanas);
        Red.registrar();
    }

    private void pestanas(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            e.accept(ARCO_NIEVE);
            e.accept(CARRITO_ITEM);
            for (RegistryObject<Item> mesa : MESAS) {
                e.accept(mesa);
            }
        }
    }
}
