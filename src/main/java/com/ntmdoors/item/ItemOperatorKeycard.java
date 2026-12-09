// SPDX-License-Identifier: LGPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockEmancipationGrill;
import com.ntmdoors.network.MessageGrillAccess;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.tile.TileEntityKeycardScanner;
import com.ntmdoors.tile.TileEntityRedstoneGate;
import com.ntmdoors.util.Biometrics;
import com.ntmdoors.util.Names;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Operator Keycard. A privileged card produced by the Keycard Programmer. It is recognised by the
 * scanner as a card, and sneak right-clicking a scanner that is already bound to doors opens its
 * security code screen, so the card also administers the doors it is assigned to.
 *
 * <p>It shares the RFID card item model and hand display. Its name is orange and its description
 * explains the scanner screen. Its stored private keys are listed in the tooltip, and an owner can
 * use it on an Emancipation Grill to open the grill console.</p>
 */
public class ItemOperatorKeycard extends ItemRfidCard {

    public ItemOperatorKeycard() {
        this("operator_keycard");
    }

    /** Lets the biometric variant reuse every behaviour with its own registry name. */
    protected ItemOperatorKeycard(String name) {
        super(name);
    }

    /**
     * The name colour is per-variant: the plain card is gold, the biometric one is aqua.
     */
    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return nameColour() + super.getItemStackDisplayName(stack);
    }

    protected TextFormatting nameColour() {
        return TextFormatting.GOLD;
    }

    /**
     * Called when the card is used on a block. The scanner screen is the one machine interaction
     * the Operator Keycard owns, so it takes the click before anything else could see it.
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
        if (te instanceof TileEntityRedstoneGate) {
            if (world.isRemote) NTMDoors.proxy.openRedstoneGateGui(pos);
            return EnumActionResult.SUCCESS;
        }
        if (!(te instanceof TileEntityKeycardScanner)) return EnumActionResult.PASS;

        return openScannerScreen(player, world, (TileEntityKeycardScanner) te, hand);
    }

    /**
     * Checks and opens the scanner administration screen. Shared by the direct block click and the
     * crosshair fallback so holder matching and lockout rules cannot drift apart.
     */
    EnumActionResult openScannerScreen(EntityPlayer player, World world,
                                       TileEntityKeycardScanner scanner, EnumHand hand) {
        if (!scanner.hasBoundDoors()) return EnumActionResult.PASS;

        // A biometric operator card is personal: with holder matching on, a stolen card cannot
        // open the admin screen just because the player knows the code. The server re-checks this,
        // so the GUI guard is only about not showing a screen that will be refused.
        ItemStack stack = player.getHeldItem(hand);
        if (scanner.isMatchHolder() && Biometrics.isBound(stack)
                && !Biometrics.isOwnedBy(stack, player)) {
            if (world.isRemote) {
                player.sendStatusMessage(new TextComponentTranslation("ntmdoors.msg.scanner_denied"), true);
            }
            return EnumActionResult.SUCCESS;
        }

        // During a lockout only the biometric operator card may reach the code screen.
        if (scanner.isLockedOut() && !(this instanceof ItemBiometricOperatorKeycard)) {
            if (world.isRemote) {
                player.sendStatusMessage(new TextComponentTranslation(
                        "ntmdoors.msg.scanner_locked_out"), true);
            }
            return EnumActionResult.SUCCESS;
        }

        if (world.isRemote) {
            NTMDoors.proxy.openScannerCodeGui(scanner.getPos());
        }
        return EnumActionResult.SUCCESS;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        Names.addDescription(tooltip,
                "The master keycard of your security network.",
                "Holds several private keys that can be assigned",
                "to scanners bound to doors.",
                "Sneak + Right Click a bound scanner to set",
                "its security code, a Redstone Gate to",
                "open its settings, a Cognitive Dampener",
                "you own to open its console, or an",
                "Emancipation Grill you own for its console.");
        PrivateKeys.addTooltip(tooltip, stack);
        Biometrics.addOwnerIfBound(tooltip, stack);
    }
}
