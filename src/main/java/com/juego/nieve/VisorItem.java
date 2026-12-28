package com.juego.nieve;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Lentes de rayo laser, se ponen en la cabeza. */
public class VisorItem extends Item implements Equipable {
    public VisorItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_IRON;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }
}
