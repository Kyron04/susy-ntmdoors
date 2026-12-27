// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockSafetySign;
import com.ntmdoors.block.ChainLinkFenceSupport;
import com.ntmdoors.registry.ModContent;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.tile.TileEntitySafetySign;
import com.ntmdoors.util.Names;

import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Item form for the wall-mounted safety sign. One item id carries the fifteen template subtypes
 * as metadata 0-14 (seven header signs, seven headerless colour signs and the room plaque). Placement is
 * wall-style only: the clicked horizontal face becomes the sign's outward direction and the sign
 * cell sits in front of that face. The support may be a solid wall or any static chain-link fence
 * cell (not fence gates); fence-mounted plates sit flush on the fence surface.
 */
public class ItemSafetySign extends ItemBlock {

    private final BlockSafetySign sign;

    public ItemSafetySign(BlockSafetySign block) {
        super(block);
        this.sign = block;
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(NTMDoors.TAB);
    }

    /** A blank sign of the given template, used for creative entries, drops and pick-block. */
    public static ItemStack stackFor(SafetySignTemplate template) {
        SafetySignTemplate safe = template == null ? SafetySignTemplate.WARNING : template;
        return new ItemStack(ModContent.SAFETY_SIGN, 1, safe.ordinal());
    }

    @Override
    public int getMetadata(int damage) {
        return SafetySignTemplate.byMeta(damage).ordinal();
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return SafetySignTemplate.byMeta(stack.getMetadata()).getTranslationKey();
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        if (stack.hasDisplayName()) return stack.getDisplayName();
        SafetySignTemplate template = SafetySignTemplate.byMeta(stack.getMetadata());
        return Names.translationOr(template.getTranslationKey() + ".name", template.getEnglishName());
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) return;
        for (SafetySignTemplate template : SafetySignTemplate.values()) {
            items.add(stackFor(template));
        }
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing side, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.isEmpty()) return EnumActionResult.FAIL;
        // Signs are wall-mounted only; clicking a floor or ceiling is rejected.
        if (side == null || side.getAxis() == EnumFacing.Axis.Y) return EnumActionResult.FAIL;

        IBlockState clicked = world.getBlockState(pos);
        if (clicked.getBlock().isReplaceable(world, pos)) return EnumActionResult.FAIL;
        boolean fenceMount = ChainLinkFenceSupport.isChainLinkFence(clicked);
        if (!fenceMount && !clicked.getBlock().isSideSolid(clicked, world, pos, side)) {
            return EnumActionResult.FAIL;
        }

        BlockPos signPos = pos.offset(side);
        if (world.isOutsideBuildHeight(signPos) || !world.isBlockLoaded(signPos)) {
            return EnumActionResult.FAIL;
        }
        if (!player.canPlayerEdit(signPos, side, stack)) return EnumActionResult.FAIL;
        IBlockState target = world.getBlockState(signPos);
        if (!target.getBlock().isReplaceable(world, signPos)) return EnumActionResult.FAIL;

        if (world.isRemote) return EnumActionResult.SUCCESS;

        SafetySignTemplate template = SafetySignTemplate.byMeta(stack.getMetadata());
        IBlockState placed = sign.getDefaultState()
                .withProperty(BlockSafetySign.FACING, side)
                .withProperty(BlockSafetySign.TEMPLATE, template)
                .withProperty(BlockSafetySign.MOUNT,
                        fenceMount ? BlockSafetySign.Mount.FENCE : BlockSafetySign.Mount.WALL);
        if (!world.setBlockState(signPos, placed, 3)) return EnumActionResult.FAIL;

        TileEntity te = world.getTileEntity(signPos);
        if (te instanceof TileEntitySafetySign) {
            // Send the template-bearing tile entity to clients immediately after placement.
            world.notifyBlockUpdate(signPos, placed, placed, 3);
        }

        SoundType sound = sign.getSoundType(placed, world, signPos, player);
        world.playSound(null, signPos, sound.getPlaceSound(), SoundCategory.BLOCKS,
                (sound.getVolume() + 1F) / 2F, sound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
