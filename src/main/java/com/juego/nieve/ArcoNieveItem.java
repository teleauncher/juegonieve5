package com.juego.nieve;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Arco que dispara bolas de nieve. No necesita flechas. */
public class ArcoNieveItem extends BowItem {
    public static final String MARCA = "juegonieve_congela";

    public ArcoNieveItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity usuario, int restante) {
        float fuerza = BowItem.getPowerForTime(getUseDuration(stack) - restante);
        if (level.isClientSide || fuerza < 0.3F) {
            return;
        }
        Snowball bola = new Snowball(level, usuario);
        bola.shootFromRotation(usuario, usuario.getXRot(), usuario.getYRot(), 0.0F, fuerza * 2.5F, 1.0F);
        bola.getPersistentData().putBoolean(MARCA, true);
        level.addFreshEntity(bola);
        level.playSound(null, usuario.getX(), usuario.getY(), usuario.getZ(),
                SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
