// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.potion.PotionAmnestisised;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.util.Names;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Amnestic Pills. A right-click consumes one pill and grants two minutes of dampener immunity.
 * There is no eating animation or use duration; the effect is applied instantly.
 */
public class ItemAmnesticPills extends Item {

    private static final int AMNESTIC_DURATION = 20 * 120;

    public ItemAmnesticPills() {
        setRegistryName(NTMDoors.MODID, "amnestic_pills");
        setTranslationKey(NTMDoors.MODID + ".amnestic_pills");
        setCreativeTab(NTMDoors.TAB);
        setMaxStackSize(16);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote) {
            player.addPotionEffect(new PotionEffect(PotionAmnestisised.INSTANCE, AMNESTIC_DURATION,
                    0, false, false));
            TileEntityCognitiveDampener.clearEffects(player);
            if (!player.isCreative()) stack.shrink(1);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Names.addDescription(tooltip, "Temporarily negates the effects of cognito hazards");
    }
}
