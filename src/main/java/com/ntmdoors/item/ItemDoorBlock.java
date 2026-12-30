// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.block.BlockVentDoor;
import com.ntmdoors.door.DoorDecl;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.tile.TileEntityDoorGeneric;
import com.ntmdoors.tile.TileEntityDoorPart;
import com.ntmdoors.util.Facings;
import com.ntmdoors.util.Names;

import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Places the whole multiblock footprint in one go; the door's front faces the player. */
public class ItemDoorBlock extends ItemBlock {

    private final BlockDoorGeneric door;

    public ItemDoorBlock(BlockDoorGeneric block) {
        super(block);
        this.door = block;
    }

    /** Always use the door's resolved name so the creative menu and JEI never show a raw key. */
    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        if (stack.hasDisplayName()) return stack.getDisplayName();
        return door.getLocalizedName();
    }

    /** Only the gateway and Hidden Door carry descriptions; every other door stays tooltip-free. */
    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        if (door.decl == DoorDecls.SHROUD_GATEWAY) {
            Names.addDescription(tooltip,
                    "The endgame of security.",
                    "Safeguard yourself or your stuff in stasis.",
                    "Match User is active by default with each",
                    "player getting their own share of the void",
                    "",
                    "I will see you up ahead");
        } else if (door.decl == DoorDecls.HIDDEN_DOOR) {
            Names.addDescription(tooltip,
                    "Bye bye paintings! Sneak + Right Click the top/bottom half",
                    "of the door panel with a block of your choice to assign",
                    "a texture to the front panel");
        } else if (door.decl == DoorDecls.VENT) {
            Names.addDescription(tooltip, "Pretty sus");
        } else if (door.decl == DoorDecls.ROLLER_CURTIN) {
            Names.addDescription(tooltip,
                    "3x3 tile door that rolls up into its header.",
                    "Use another Roller Curtin on the outer half-block",
                    "of the left, right or top edge to grow it by one block.",
                    "The handle and slats re-centre and rescale for the new size.",
                    "Screwdriver cycles seven finishes.");
        }
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side,
                                      float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.isEmpty()) return EnumActionResult.FAIL;

        IBlockState clicked = world.getBlockState(pos);
        // Using a Roller Curtin item on an existing Roller Curtin edge grows that door by one block.
        if (door.decl == DoorDecls.ROLLER_CURTIN && clicked.getBlock() instanceof BlockDoorGeneric
                && ((BlockDoorGeneric) clicked.getBlock()).decl == DoorDecls.ROLLER_CURTIN) {
            EnumActionResult grown = tryExtendRollerCurtin(player, world, pos, clicked, hitX, hitY, hitZ, stack);
            if (grown != null) return grown;
        }
        BlockPos origin = clicked.getBlock().isReplaceable(world, pos) ? pos : pos.offset(side);
        EnumFacing facing = player.getHorizontalFacing().getOpposite();
        BlockVentDoor.Mount ventMount = null;
        if (door instanceof BlockVentDoor) {
            if (side.getAxis().isHorizontal()) {
                // A wall vent faces away from the clicked wall face so its back stays flush.
                ventMount = BlockVentDoor.Mount.WALL;
                facing = side;
            } else {
                ventMount = side == EnumFacing.DOWN ? BlockVentDoor.Mount.CEILING
                        : BlockVentDoor.Mount.FLOOR;
            }
        }
        BlockPos[] cells = door.decl.getCells(facing);

        for (BlockPos off : cells) {
            BlockPos p = origin.add(off);
            if (world.isOutsideBuildHeight(p) || !world.isBlockLoaded(p)) return EnumActionResult.FAIL;
            if (!player.canPlayerEdit(p, side, stack)) return EnumActionResult.FAIL;
            if (!world.getBlockState(p).getBlock().isReplaceable(world, p)) return EnumActionResult.FAIL;
        }

        if (world.isRemote) return EnumActionResult.SUCCESS;

        IBlockState dummy = door.getDefaultState()
                .withProperty(BlockDoorGeneric.FACING, facing)
                .withProperty(BlockDoorGeneric.PART, BlockDoorGeneric.Part.DUMMY);
        IBlockState core = door.getDefaultState()
                .withProperty(BlockDoorGeneric.FACING, facing)
                .withProperty(BlockDoorGeneric.PART, BlockDoorGeneric.Part.CORE);
        if (ventMount != null) {
            dummy = dummy.withProperty(BlockVentDoor.MOUNT, ventMount);
            core = core.withProperty(BlockVentDoor.MOUNT, ventMount);
        }

        for (BlockPos off : cells) {
            if (BlockPos.ORIGIN.equals(off)) continue;
            BlockPos p = origin.add(off);
            world.setBlockState(p, dummy, 2);
            TileEntity te = world.getTileEntity(p);
            if (te instanceof TileEntityDoorPart) ((TileEntityDoorPart) te).setCorePos(origin);
        }
        world.setBlockState(origin, core, 2);

        for (BlockPos off : cells) world.notifyNeighborsOfStateChange(origin.add(off), door, true);

        TileEntity te = world.getTileEntity(origin);
        if (te instanceof TileEntityDoorGeneric) {
            TileEntityDoorGeneric doorCore = (TileEntityDoorGeneric) te;
            if (door.isSecurity()) doorCore.setOwner(player);
            doorCore.checkRedstone();
        }

        SoundType st = door.getSoundType(door.getDefaultState(), world, origin, player);
        world.playSound(null, origin, st.getPlaceSound(), SoundCategory.BLOCKS, (st.getVolume() + 1F) / 2F, st.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    /**
     * Using a Roller Curtin item on an existing Roller Curtin door grows that door by one block.
     * The outer half-block bands along the left, right and top edges add a column or row on that
     * side; clicks anywhere else return null so the normal door click (toggle) runs. The frame
     * extends modularly, the pull handle re-centres on the new width and the slats rescale to the
     * new height.
     */
    @Nullable
    private static EnumActionResult tryExtendRollerCurtin(EntityPlayer player, World world, BlockPos pos,
                                                          IBlockState clicked, float hitX, float hitY,
                                                          float hitZ, ItemStack stack) {
        BlockDoorGeneric clickedDoor = (BlockDoorGeneric) clicked.getBlock();
        TileEntityDoorGeneric core = world.isRemote
                ? clickedDoor.getCore(world, pos, clicked)
                : clickedDoor.getOwningCore(world, pos, clicked);
        if (core == null) return null;
        DoorDecl d = core.getDecl();
        if (d == null) return null;
        EnumFacing facing = clicked.getValue(BlockDoorGeneric.FACING);
        double rx = pos.getX() + hitX - (core.getPos().getX() + 0.5D);
        double ry = pos.getY() + hitY - core.getPos().getY();
        double rz = pos.getZ() + hitZ - (core.getPos().getZ() + 0.5D);
        EnumFacing inverse = Facings.inverse(facing);
        double lx = Facings.worldX(rx, rz, inverse);
        double left = d.minX - 0.5D;
        double right = d.maxX + 0.5D;
        double top = d.maxY + 1.0D;
        double edge = 0.5D;
        int dir = 0;
        double best = edge + 1.0E-6D;
        if (lx - left < best) {
            best = lx - left;
            dir = 1;
        }
        if (right - lx < best) {
            best = right - lx;
            dir = 2;
        }
        if (top - ry < best) {
            best = top - ry;
            dir = 3;
        }
        if (dir == 0) return null;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        if (!core.extendCurtain(dir, player, stack)) return EnumActionResult.SUCCESS;
        SoundType st = clickedDoor.getSoundType(clicked, world, pos, player);
        world.playSound(null, pos, st.getPlaceSound(), SoundCategory.BLOCKS,
                (st.getVolume() + 1F) / 2F, st.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
