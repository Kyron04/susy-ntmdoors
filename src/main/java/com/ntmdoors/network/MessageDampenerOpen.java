// SPDX-License-Identifier: LGPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.NTMDoors;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/** Server to client: open the Cognitive Dampener console for this block. */
public class MessageDampenerOpen implements IMessage {

    private BlockPos pos;

    public MessageDampenerOpen() {
    }

    public MessageDampenerOpen(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = NetworkUtil.readPos(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkUtil.writePos(buf, pos);
    }

    public static class Handler implements IMessageHandler<MessageDampenerOpen, IMessage> {

        @Override
        public IMessage onMessage(MessageDampenerOpen message, MessageContext ctx) {
            if (message.pos != null) {
                NTMDoors.proxy.openCognitiveDampenerGui(message.pos);
            }
            return null;
        }
    }
}
