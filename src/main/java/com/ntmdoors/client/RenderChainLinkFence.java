// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockChainLinkFence;
import com.ntmdoors.block.BlockChainLinkFence2x2;
import com.ntmdoors.block.BlockChainLinkFence3x3;
import com.ntmdoors.block.BlockChainLinkFenceWide;
import com.ntmdoors.block.BlockChainLinkFenceWideCorner;
import com.ntmdoors.tile.TileEntityChainLinkFence;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Draws the static chain-link fence OBJ from the anchor cell's render anchor. Column pieces are
 * drawn centred on their lower cell; wide and 2x2 pieces are anchored at the left or lower-left
 * cell and drawn half a block toward their right-hand partner. Every fence kind shares the Chain
 * Link Fence Gate's dark silver noise texture and a single "Fence" OBJ group; the block facing
 * rotates the NORTH-authored model like the doors.
 */
@SideOnly(Side.CLIENT)
public class RenderChainLinkFence extends DeviceRenderer<TileEntityChainLinkFence> {

    public static final ResourceLocation TEXTURE =
            new ResourceLocation(NTMDoors.MODID, "textures/models/doors/chain_link_fence_gate.png");
    public static final String GROUP = "Fence";

    @Override
    protected void renderDevice(TileEntityChainLinkFence te, double x, double y, double z,
                                float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) return;
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        ResourceLocation modelLocation;
        EnumFacing facing;
        float localX = 0F;
        if (state.getBlock() instanceof BlockChainLinkFence) {
            BlockChainLinkFence fence = (BlockChainLinkFence) state.getBlock();
            facing = state.getValue(BlockChainLinkFence.FACING);
            modelLocation = fence.kind().model;
        } else if (state.getBlock() instanceof BlockChainLinkFenceWide) {
            BlockChainLinkFenceWide fence = (BlockChainLinkFenceWide) state.getBlock();
            facing = state.getValue(BlockChainLinkFenceWide.FACING);
            modelLocation = fence.kind().model;
            // The anchor is the viewer's left cell; the panel centre is half a block toward the
            // right-hand partner, along model-local -X.
            localX = -0.5F;
        } else if (state.getBlock() instanceof BlockChainLinkFence2x2) {
            BlockChainLinkFence2x2 fence = (BlockChainLinkFence2x2) state.getBlock();
            facing = state.getValue(BlockChainLinkFence2x2.FACING);
            modelLocation = fence.kind().model;
            localX = -0.5F;
        } else if (state.getBlock() instanceof BlockChainLinkFenceWideCorner) {
            BlockChainLinkFenceWideCorner fence = (BlockChainLinkFenceWideCorner) state.getBlock();
            facing = state.getValue(BlockChainLinkFenceWideCorner.FACING);
            modelLocation = fence.kind().model;
        } else if (state.getBlock() instanceof BlockChainLinkFence3x3) {
            BlockChainLinkFence3x3 fence = (BlockChainLinkFence3x3) state.getBlock();
            facing = state.getValue(BlockChainLinkFence3x3.FACING);
            modelLocation = fence.kind().model;
            // The core is the lower-left cell of a 3x3 panel; the model is centred one block toward
            // the middle/right columns. Corners and 3 by 1 columns are drawn centred on their cell.
            if (fence.kind().isPanel()) localX = -1.0F;
        } else {
            return;
        }
        ObjModel model = ObjModel.get(modelLocation);
        if (model == null) return;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y, z + 0.5);
        GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);
        if (localX != 0F) GlStateManager.translate(localX, 0F, 0F);
        bindTexture(TEXTURE);
        model.draw(GROUP);
        GlStateManager.popMatrix();
    }
}
