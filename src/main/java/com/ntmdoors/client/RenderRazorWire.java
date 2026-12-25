// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockRazorWire;
import com.ntmdoors.tile.TileEntityRazorWire;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Draws the static Razor Wire OBJ: a continuous dark four-turn coil helix, the bright silver
 * two-sided razor clips, the incoming Y support frame and, only when no same-facing wire continues
 * the coil through the outgoing side, the outgoing Y support frame. The block's horizontal facing
 * rotates the NORTH-authored runtime model.
 */
@SideOnly(Side.CLIENT)
public class RenderRazorWire extends DeviceRenderer<TileEntityRazorWire> {

    public static final ResourceLocation MODEL =
            new ResourceLocation(NTMDoors.MODID, "models/doors/razor_wire.obj");
    public static final ResourceLocation TEX_DARK =
            new ResourceLocation(NTMDoors.MODID, "textures/models/doors/razor_wire_dark.png");
    public static final ResourceLocation TEX_STEEL =
            new ResourceLocation(NTMDoors.MODID, "textures/models/doors/razor_wire_steel.png");
    public static final String GROUP_LOOPS = "Coil_Loops";
    public static final String GROUP_DETAIL = "Razor_Detail";
    public static final String GROUP_END = "End_Frame";

    @Override
    protected void renderDevice(TileEntityRazorWire te, double x, double y, double z,
                                float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) return;
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockRazorWire)) return;
        ObjModel model = ObjModel.get(MODEL);
        if (model == null) return;

        EnumFacing facing = state.getValue(BlockRazorWire.FACING);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y, z + 0.5);
        GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);
        bindTexture(TEX_DARK);
        model.draw(GROUP_LOOPS);
        bindTexture(TEX_STEEL);
        model.draw(GROUP_DETAIL);
        if (!BlockRazorWire.hasNextWire(te.getWorld(), te.getPos(), facing)) {
            model.draw(GROUP_END);
        }
        GlStateManager.popMatrix();
    }
}
