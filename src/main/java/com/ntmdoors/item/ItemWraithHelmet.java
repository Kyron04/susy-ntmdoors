// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.client.ModelWraithHelmet;
import com.ntmdoors.config.SecurityShroudConfig;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.IRarity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The Wraith Helmet. It shares the Security Shroud's configured durability and helmet protection
 * as a plain armor scaffold, without Security Shroud tooltips, item-list enrollment, or effects.
 */
public class ItemWraithHelmet extends ItemArmor {

    public ItemWraithHelmet() {
        super(SecurityShroudArmor.MATERIAL, 0, EntityEquipmentSlot.HEAD);
        setMaxDamage(SecurityShroudConfig.durability());
        setRegistryName(NTMDoors.MODID, "wraith_helmet");
        setTranslationKey(NTMDoors.MODID + ".wraith_helmet");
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
                ? NTMDoors.MODID + ":textures/models/armor/wraith_layer_1.png"
                : null;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public ModelBiped getArmorModel(EntityLivingBase entityLiving, ItemStack itemStack,
                                    EntityEquipmentSlot armorSlot, ModelBiped defaultModel) {
        return ModelWraithHelmet.INSTANCE;
    }
}
