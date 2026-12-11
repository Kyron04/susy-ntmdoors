// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.NTMDoors;

import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/**
 * Server to client: begin a door fade, or reveal the destination after the teleport. The white
 * flag selects the exit door's white fade; the entrance uses black.
 */
public class MessageStasisFade implements IMessage {

    private boolean start;
    private boolean white;

    public MessageStasisFade() {
    }

    public MessageStasisFade(boolean start, boolean white) {
        this.start = start;
        this.white = white;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        start = buf.readBoolean();
        white = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(start);
        buf.writeBoolean(white);
    }

    public static class Handler implements IMessageHandler<MessageStasisFade, IMessage> {

        @Override
        public IMessage onMessage(MessageStasisFade message, MessageContext ctx) {
            if (message.start) {
                NTMDoors.proxy.startStasisFade(message.white);
            } else {
                NTMDoors.proxy.revealStasisFade();
            }
            return null;
        }
    }
}
