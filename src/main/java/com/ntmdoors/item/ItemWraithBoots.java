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
 * The Wraith Boots. They share the Security Shroud's configured durability and boots protection as
 * a plain armor scaffold, without Security Shroud tooltips, item-list enrollment, effects, or the
 * lethal-fall protection. The worn model is the default armor placeholder until a custom boots
 * model is added.
 */
public class ItemWraithBoots extends ItemArmor {

    public ItemWraithBoots() {
        super(SecurityShroudArmor.MATERIAL, 3, EntityEquipmentSlot.FEET);
        setMaxDamage(SecurityShroudConfig.durability());
        setRegistryName(NTMDoors.MODID, "wraith_boots");
        setTranslationKey(NTMDoors.MODID + ".wraith_boots");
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
                ? NTMDoors.MODID + ":textures/models/armor/wraith_boots_layer_1.png"
                : null;
    }
}
