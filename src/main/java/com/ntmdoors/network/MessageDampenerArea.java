// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.monitor.MonitorAccess;
import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/**
 * Client to server: the complete 5x5 footprint depth map from the compact dampener's Bound Area
 * page. The server validates every depth and that the centre cell still contains the plate, and
 * requires the same console access as the other dampener packets.
 */
public class MessageDampenerArea implements IMessage {

    private BlockPos pos;
    private boolean clear;
    private byte[] depths =
            new byte[TileEntityCompactCognitiveDampener.GRID_SIZE
                    * TileEntityCompactCognitiveDampener.GRID_SIZE];

    public MessageDampenerArea() {
    }

    public MessageDampenerArea(BlockPos pos, boolean clear, byte[] depths) {
        this.pos = pos;
        this.clear = clear;
        this.depths = depths == null ? new byte[0] : depths;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = NetworkUtil.readPos(buf);
        clear = buf.readBoolean();
        int length = buf.readUnsignedByte();
        depths = new byte[length];
        buf.readBytes(depths);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkUtil.writePos(buf, pos);
        buf.writeBoolean(clear);
        buf.writeByte(depths.length);
        buf.writeBytes(depths);
    }

    public static class Handler implements IMessageHandler<MessageDampenerArea, IMessage> {

        @Override
        public IMessage onMessage(MessageDampenerArea message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> apply(player, message));
            return null;
        }

        private static void apply(EntityPlayerMP player, MessageDampenerArea message) {
            if (message.pos == null) return;
            if (!MonitorAccess.canAccess(player, message.pos)) return;

            TileEntity te = player.world.getTileEntity(message.pos);
            if (!(te instanceof TileEntityCompactCognitiveDampener)) return;
            TileEntityCompactCognitiveDampener dampener = (TileEntityCompactCognitiveDampener) te;
            if (!dampener.hasConsoleAccess(player)) return;

            if (message.clear) {
                if (dampener.clearArea()) {
                    player.sendStatusMessage(new TextComponentTranslation(
                            "ntmdoors.msg.dampener_area_cleared"), true);
                }
                return;
            }

            if (!dampener.setAreaDepths(message.depths)) {
                player.sendStatusMessage(new TextComponentTranslation(
                        "ntmdoors.msg.dampener_area_invalid"), true);
            }
        }
    }
}
