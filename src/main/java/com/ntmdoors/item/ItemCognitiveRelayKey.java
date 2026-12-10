// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;
import com.ntmdoors.util.Names;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Cognitive Relay Key. Right-clicking a Compact Cognitive Dampener toggles its reddish-orange bound
 * area projection. Shift + right-clicking any Cognitive Dampener opens the console for its owner
 * and grants full configuration access. The projection is client-side only.
 */
public class ItemCognitiveRelayKey extends Item {

    public ItemCognitiveRelayKey() {
        setRegistryName(NTMDoors.MODID, "cognitive_relay_key");
        setTranslationKey(NTMDoors.MODID + ".cognitive_relay_key");
        setCreativeTab(NTMDoors.TAB);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return TextFormatting.GOLD + super.getItemStackDisplayName(stack);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityCognitiveDampener) {
            if (te instanceof TileEntityCompactCognitiveDampener) {
                if (player.isSneaking()) {
                    if (!world.isRemote) {
                        TileEntityCognitiveDampener.openConsoleWithRelayKey(player, world, pos);
                    }
                } else if (world.isRemote) {
                    NTMDoors.proxy.toggleCompactDampenerOverlay(pos);
                }
            } else if (!world.isRemote) {
                TileEntityCognitiveDampener.openConsoleWithRelayKey(player, world, pos);
            }
            return EnumActionResult.SUCCESS;
        }
        return EnumActionResult.PASS;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Names.addDescription(tooltip,
                "Right click a Compact Cognitive Dampener",
                "to toggle its bound-area projection.",
                "Right click a regular dampener or shift + right",
                "click a compact one to configure its console.",
                "Owner only.");
    }
}
