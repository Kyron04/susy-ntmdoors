// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.NTMDoors;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/** Server to client: whether the monitor password submitted for a binding session was accepted. */
public class MessageTerminalBindAuthResult implements IMessage {

    private BlockPos pos;
    private boolean accepted;

    public MessageTerminalBindAuthResult() {
    }

    public MessageTerminalBindAuthResult(BlockPos pos, boolean accepted) {
        this.pos = pos;
        this.accepted = accepted;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = NetworkUtil.readPos(buf);
        accepted = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkUtil.writePos(buf, pos);
        buf.writeBoolean(accepted);
    }

    public static class Handler implements IMessageHandler<MessageTerminalBindAuthResult, IMessage> {

        @Override
        public IMessage onMessage(MessageTerminalBindAuthResult message, MessageContext ctx) {
            if (message.pos != null) {
                NTMDoors.proxy.handleTerminalBindAuthResult(message.pos, message.accepted);
            }
            return null;
        }
    }
}
