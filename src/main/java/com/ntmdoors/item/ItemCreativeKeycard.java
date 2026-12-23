// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockEmancipationGrill;
import com.ntmdoors.network.MessageGrillAccess;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.tile.TileEntityKeycardScanner;
import com.ntmdoors.tile.TileEntityRedstoneGate;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.Names;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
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
 * Debug keycard. It opens every door regardless of locks, security, keypad bindings or redstone,
 * and its name is shown in purple like other mods' creative-only items.
 */
public class ItemCreativeKeycard extends ItemRfidCard {
    public ItemCreativeKeycard() {
        this("creative_keycard");
    }

    /** Lets themed creative cards reuse the full bypass logic with their own registry name. */
    protected ItemCreativeKeycard(String name) {
        super(name);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return TextFormatting.LIGHT_PURPLE + super.getItemStackDisplayName(stack);
    }

    /**
     * The Creative Keycard is the debug key, so it opens the scanner console without a security
     * code or bound doors. Vanilla skips block activation while sneaking, which is why the click is
     * handled by the item.
     */
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.isSneaking()) return EnumActionResult.PASS;

        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockEmancipationGrill) {
            BlockEmancipationGrill grill = (BlockEmancipationGrill) state.getBlock();
            BlockPos corePos = grill.corePos(pos, state);
            if (world.isRemote) {
                ModNetwork.INSTANCE.sendToServer(new MessageGrillAccess(corePos));
            }
            return EnumActionResult.SUCCESS;
        }

        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityCognitiveDampener) {
            if (!world.isRemote) TileEntityCognitiveDampener.openConsole(player, world, pos);
            return EnumActionResult.SUCCESS;
        }
        if (te instanceof TileEntityKeycardScanner) {
            if (world.isRemote) NTMDoors.proxy.openScannerKeysGui(pos);
            return EnumActionResult.SUCCESS;
        }
        if (te instanceof TileEntityRedstoneGate) {
            if (world.isRemote) NTMDoors.proxy.openRedstoneGateGui(pos);
            return EnumActionResult.SUCCESS;
        }
        return EnumActionResult.PASS;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        Names.addDescription(tooltip,
                "Overrides every door, armor cage, scanner and safe",
                "regardless of type or binding state.",
                "Sneak + Right Click a scanner for its console,",
                "a Redstone Gate for its screen, a Cognitive",
                "Dampener for its console, or an Emancipation",
                "Grill for its field console.");
    }

    /** True when either hand holds a Creative Keycard. */
    public static boolean isHeldBy(EntityPlayer player) {
        return HeldItems.holds(player, ItemCreativeKeycard.class);
    }
}
