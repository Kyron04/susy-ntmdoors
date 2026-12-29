// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.block.BlockVentDoor;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.door.DoorLightMap;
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
        }
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side,
                                      float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.isEmpty()) return EnumActionResult.FAIL;

        IBlockState clicked = world.getBlockState(pos);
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

        DoorLightMap lightMap = door.decl.lightOcclusion;
        for (BlockPos off : cells) {
            if (BlockPos.ORIGIN.equals(off)) continue;
            BlockPos p = origin.add(off);
            IBlockState state = dummy;
            if (lightMap != null) {
                int localX = (int) Math.round(Facings.localX(off.getX(), off.getZ(), facing));
                state = state.withProperty(BlockDoorGeneric.OCCLUDES_LIGHT,
                        lightMap.isBlocked(localX, off.getY(), 0F, true));
            }
            world.setBlockState(p, state, 2);
            TileEntity te = world.getTileEntity(p);
            if (te instanceof TileEntityDoorPart) ((TileEntityDoorPart) te).setCorePos(origin);
        }
        if (lightMap != null) {
            core = core.withProperty(BlockDoorGeneric.OCCLUDES_LIGHT,
                    lightMap.isBlocked(0, 0, 0F, true));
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
}
