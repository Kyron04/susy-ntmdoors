// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockBarredFence;
import com.ntmdoors.tile.TileEntityBarredFence;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Draws the static two-block-tall barred fence OBJ from the lower cell's render anchor. All three
 * block kinds share the Barred Gate's near-black noise texture and a single "Fence" OBJ group;
 * the block facing rotates the NORTH-authored model exactly like the doors.
 */
@SideOnly(Side.CLIENT)
public class RenderBarredFence extends DeviceRenderer<TileEntityBarredFence> {

    public static final ResourceLocation TEXTURE =
            new ResourceLocation(NTMDoors.MODID, "textures/models/doors/barred_gate.png");
    public static final String GROUP = "Fence";

    @Override
    protected void renderDevice(TileEntityBarredFence te, double x, double y, double z,
                                float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) return;
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockBarredFence)) return;
        BlockBarredFence fence = (BlockBarredFence) state.getBlock();
        EnumFacing facing = state.getValue(BlockBarredFence.FACING);
        ObjModel model = ObjModel.get(fence.kind().model);
        if (model == null) return;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y, z + 0.5);
        GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);
        bindTexture(TEXTURE);
        model.draw(GROUP);
        GlStateManager.popMatrix();
    }
}
