// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.config.EnergyConfig;
import com.ntmdoors.item.ItemEnergyMonocle;
import com.ntmdoors.tile.TileEntityEnergyGate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the Energy Monocle's wireless-link overlay while the item is held in either hand. Only
 * Energy Gate links are shown, in blue, isolated from the Redstone Monocle overlay. Both ends of
 * a link must be within the same four-chunk limit, and the overlay ignores depth so links show
 * through walls.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = NTMDoors.MODID, value = Side.CLIENT)
public final class EnergyMonocleOverlay {

    private static final float[] ENERGY_LINK = {0.25F, 0.62F, 1.00F, 0.85F};
    private static final int LINK_RANGE_CHUNKS = 4;
    private static final double LINK_RANGE_SQ =
            (LINK_RANGE_CHUNKS * 16.0D) * (LINK_RANGE_CHUNKS * 16.0D);

    private static final class Link {
        final BlockPos from;
        final BlockPos to;

        Link(BlockPos from, BlockPos to) {
            this.from = from;
            this.to = to;
        }
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        if (!EnergyConfig.enabled()) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        if (player == null || mc.world == null) return;
        if (!ItemEnergyMonocle.isHeldBy(player)) return;

        List<Link> links = new ArrayList<>();
        for (TileEntity te : mc.world.loadedTileEntityList) {
            if (!(te instanceof TileEntityEnergyGate)) continue;
            BlockPos gatePos = te.getPos();
            if (!inRange(player, gatePos)) continue;
            for (BlockPos target : ((TileEntityEnergyGate) te).getLinkedDevices()) {
                if (inRange(player, target)) links.add(new Link(gatePos, target));
            }
        }
        if (links.isEmpty()) return;

        RenderManager renderManager = mc.getRenderManager();
        // This event runs after the world is drawn, with lighting and fog already disabled.
        // Do not touch those states: an exception or a missed restore here would leak a global
        // GL state into the next frame and corrupt chunk rendering.
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(-renderManager.viewerPosX, -renderManager.viewerPosY,
                    -renderManager.viewerPosZ);
            GlStateManager.disableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            GlStateManager.disableCull();
            GlStateManager.disableDepth();
            GL11.glLineWidth(2.0F);

            GlStateManager.color(ENERGY_LINK[0], ENERGY_LINK[1], ENERGY_LINK[2], ENERGY_LINK[3]);
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();
            buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION);
            for (Link link : links) {
                buffer.pos(link.from.getX() + 0.5D, link.from.getY() + 0.5D,
                        link.from.getZ() + 0.5D).endVertex();
                buffer.pos(link.to.getX() + 0.5D, link.to.getY() + 0.5D,
                        link.to.getZ() + 0.5D).endVertex();
            }
            tessellator.draw();
        } finally {
            GL11.glLineWidth(1.0F);
            GlStateManager.enableDepth();
            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.popMatrix();
        }
    }

    private static boolean inRange(EntityPlayer player, BlockPos pos) {
        return player.getDistanceSq(pos) <= LINK_RANGE_SQ;
    }

    private EnergyMonocleOverlay() {
    }
}
