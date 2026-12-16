// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.NTMDoors;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

import java.util.UUID;

/**
 * Server to client: start or stop the extraction progress loop for one extraction owner. The
 * owner UUID keys simultaneous extractions so stopping one loop never silences another.
 */
public class MessageExtractionLoop implements IMessage {

    private boolean start;
    private UUID owner;
    private BlockPos pos;

    public MessageExtractionLoop() {
    }

    public MessageExtractionLoop(boolean start, UUID owner, BlockPos pos) {
        this.start = start;
        this.owner = owner;
        this.pos = pos;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        start = buf.readBoolean();
        owner = new UUID(buf.readLong(), buf.readLong());
        pos = NetworkUtil.readPos(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(start);
        buf.writeLong(owner.getMostSignificantBits());
        buf.writeLong(owner.getLeastSignificantBits());
        NetworkUtil.writePos(buf, pos);
    }

    public static class Handler implements IMessageHandler<MessageExtractionLoop, IMessage> {

        @Override
        public IMessage onMessage(MessageExtractionLoop message, MessageContext ctx) {
            if (message.owner == null) return null;
            if (message.start && message.pos != null) {
                NTMDoors.proxy.startExtractionLoop(message.owner, message.pos);
            } else {
                NTMDoors.proxy.stopExtractionLoop(message.owner);
            }
            return null;
        }
    }
}
