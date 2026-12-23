// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.config.SecurityShroudConfig;

import net.minecraft.entity.Entity;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

/**
 * The Wraith Chestplate. It shares the Security Shroud's configured durability and chestplate
 * protection as a plain armor scaffold, without Security Shroud tooltips, item-list enrollment,
 * or effects. Its worn model is the default armor placeholder until a custom chestplate model is
 * added.
 */
public class ItemWraithChestplate extends ItemArmor {

    public ItemWraithChestplate() {
        super(SecurityShroudArmor.MATERIAL, 1, EntityEquipmentSlot.CHEST);
        setMaxDamage(SecurityShroudConfig.durability());
        setRegistryName(NTMDoors.MODID, "wraith_chestplate");
        setTranslationKey(NTMDoors.MODID + ".wraith_chestplate");
        setCreativeTab(NTMDoors.TAB);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot, String type) {
        return type == null
                ? NTMDoors.MODID + ":textures/models/armor/wraith_chestplate_layer_1.png"
                : null;
    }
}
