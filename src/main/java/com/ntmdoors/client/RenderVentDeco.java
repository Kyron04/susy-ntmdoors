// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockVentDeco;
import com.ntmdoors.tile.TileEntityVentDeco;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Draws the static Deco Vent OBJ: the hinge-free frame/housing and flat-grey louvred grille.
 * Wall, floor and ceiling mounts use the same cell-centre tip and facing yaw as the Vent door.
 */
@SideOnly(Side.CLIENT)
public class RenderVentDeco extends DeviceRenderer<TileEntityVentDeco> {

    public static final ResourceLocation MODEL =
            new ResourceLocation(NTMDoors.MODID, "models/doors/vent_deco.obj");
    public static final ResourceLocation TEX_FRAME =
            new ResourceLocation(NTMDoors.MODID, "textures/models/doors/vent_frame.png");
    public static final ResourceLocation TEX_GRILLE =
            new ResourceLocation(NTMDoors.MODID, "textures/models/doors/vent.png");
    public static final String GROUP_FRAME = "Vent_Frame";
    public static final String GROUP_GRILLE = "Vent_Grille";

    @Override
    protected void renderDevice(TileEntityVentDeco te, double x, double y, double z,
                                float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) return;
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockVentDeco)) return;
        ObjModel model = ObjModel.get(MODEL);
        if (model == null) return;

        EnumFacing facing = state.getValue(BlockVentDeco.FACING);
        BlockVentDeco.Mount mount = state.getValue(BlockVentDeco.MOUNT);
        GlStateManager.pushMatrix();
        if (mount == BlockVentDeco.Mount.FLOOR || mount == BlockVentDeco.Mount.CEILING) {
            GlStateManager.translate(x + 0.5, y + 0.5, z + 0.5);
            GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);
            GlStateManager.rotate(mount == BlockVentDeco.Mount.FLOOR ? 90F : -90F, 1F, 0F, 0F);
            GlStateManager.translate(0, -0.5, 0);
        } else {
            GlStateManager.translate(x + 0.5, y, z + 0.5);
            GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);
        }
        bindTexture(TEX_FRAME);
        model.draw(GROUP_FRAME);
        bindTexture(TEX_GRILLE);
        model.draw(GROUP_GRILLE);
        GlStateManager.popMatrix();
    }
}
