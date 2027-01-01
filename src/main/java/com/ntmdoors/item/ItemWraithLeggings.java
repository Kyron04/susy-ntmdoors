// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.config.SecurityShroudConfig;

import net.minecraft.entity.Entity;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.IRarity;

/**
 * The Wraith Leggings. They share the Security Shroud's configured durability and leggings
 * protection as a plain armor scaffold, without Security Shroud tooltips, item-list enrollment,
 * effects, or the movement speed bonus. The worn model is the default armor placeholder until a
 * custom leggings model is added.
 */
public class ItemWraithLeggings extends ItemArmor {

    public ItemWraithLeggings() {
        super(SecurityShroudArmor.MATERIAL, 2, EntityEquipmentSlot.LEGS);
        setMaxDamage(SecurityShroudConfig.durability());
        setRegistryName(NTMDoors.MODID, "wraith_leggings");
        setTranslationKey(NTMDoors.MODID + ".wraith_leggings");
        setCreativeTab(NTMDoors.TAB);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return WraithArmor.NAME_COLOUR + super.getItemStackDisplayName(stack);
    }

    @Override
    public IRarity getForgeRarity(ItemStack stack) {
        return WraithArmor.RARITY;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot, String type) {
        return type == null
                ? NTMDoors.MODID + ":textures/models/armor/wraith_leggings_layer_2.png"
                : null;
    }
}
