// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.NTMDoors;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/**
 * Server to client: the Terminal Relay Key was used on a password-protected desk that the player
 * neither owns nor has already authenticated against. Opens the binding password prompt.
 */
public class MessageTerminalBindPrompt implements IMessage {

    private BlockPos pos;

    public MessageTerminalBindPrompt() {
    }

    public MessageTerminalBindPrompt(BlockPos pos) {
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

    public static class Handler implements IMessageHandler<MessageTerminalBindPrompt, IMessage> {

        @Override
        public IMessage onMessage(MessageTerminalBindPrompt message, MessageContext ctx) {
            if (message.pos != null) NTMDoors.proxy.openTerminalBindPasswordGui(message.pos);
            return null;
        }
    }
}
