// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.util.Names;

import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Item form for the Energy Gate, with a blue menu name. The block accepts EU, FE and RF on any
 * face and wirelessly powers devices linked with an Energy Relay Key while energy is enabled.
 */
public class ItemBlockEnergyGate extends ItemBlock {

    public ItemBlockEnergyGate(Block block) {
        super(block);
        setCreativeTab(NTMDoors.TAB);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return TextFormatting.BLUE + Names.translationOr(getTranslationKey(stack) + ".name",
                "Energy Gate");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World worldIn, List<String> tooltip,
                               ITooltipFlag flagIn) {
        Names.addDescription(tooltip,
                "Wirelessly powers linked devices.",
                "Accepts EU, FE and RF on every face.",
                "Does not output energy to cables or pipes.",
                "Sneak + Right Click with an Energy Relay Key",
                "to link powered devices.");
    }
}
