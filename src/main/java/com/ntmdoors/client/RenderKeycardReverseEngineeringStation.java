// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockKeycardReverseEngineeringStation;
import com.ntmdoors.tile.TileEntityKeycardReverseEngineeringStation;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Renders the Keycard Reverse Engineering Station placeholder with the Keycard Programmer's
 * console model and a black texture. The programmer's screen text, front label and fullbright
 * indicator pass are omitted because this block has no logic yet.
 */
@SideOnly(Side.CLIENT)
public class RenderKeycardReverseEngineeringStation
        extends DeviceRenderer<TileEntityKeycardReverseEngineeringStation> {

    public static final ResourceLocation TEXTURE = new ResourceLocation(NTMDoors.MODID,
            "textures/models/doors/keycard_reverse_engineering_station.png");
    public static final ResourceLocation MODEL = RenderKeycardProgrammer.MODEL;

    private static final String[] GROUPS = {
            "Skirt", "Body", "Screen", "Trim", "Slit", "Buttons", "Vents", "HandPanel",
            "Light", "HandLight"
    };

    @Override
    protected void renderDevice(TileEntityKeycardReverseEngineeringStation te, double x, double y,
                                 double z, float partialTicks, int destroyStage, float alpha) {
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockKeycardReverseEngineeringStation)) return;
        EnumFacing facing = state.getValue(BlockKeycardReverseEngineeringStation.FACING);

        ObjModel model = ObjModel.get(MODEL);
        if (model == null) return;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y, z + 0.5);
        GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);

        GlStateManager.color(1F, 1F, 1F, 1F);
        bindTexture(TEXTURE);
        for (String group : GROUPS) model.draw(group);

        GlStateManager.popMatrix();
    }
}
