// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.item.ItemTerminalRelayKey;
import com.ntmdoors.monitor.TerminalBindingAuth;
import com.ntmdoors.tile.TileEntityMonitorDesk;
import com.ntmdoors.util.HeldItems;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/**
 * Client to server: the hash entered in the Terminal Relay Key binding password prompt. A correct
 * password authorizes the session and immediately starts the binding on the held key.
 */
public class MessageTerminalBindAuth implements IMessage {

    private BlockPos pos;
    private String passwordHash;

    public MessageTerminalBindAuth() {
    }

    public MessageTerminalBindAuth(BlockPos pos, String passwordHash) {
        this.pos = pos;
        this.passwordHash = passwordHash;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = NetworkUtil.readPos(buf);
        passwordHash = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkUtil.writePos(buf, pos);
        ByteBufUtils.writeUTF8String(buf, passwordHash == null ? "" : passwordHash);
    }

    public static class Handler implements IMessageHandler<MessageTerminalBindAuth, IMessage> {

        @Override
        public IMessage onMessage(MessageTerminalBindAuth message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> apply(player, message));
            return null;
        }

        private static void apply(EntityPlayerMP player, MessageTerminalBindAuth message) {
            if (message.pos == null || !NetworkUtil.isWithinReach(player, message.pos)) {
                result(player, message.pos, false);
                return;
            }
            TileEntityMonitorDesk desk = TileEntityMonitorDesk.at(player.world, message.pos);
            if (desk == null || !desk.hasPassword()) {
                result(player, message.pos, false);
                return;
            }
            if (!desk.checkPasswordHash(message.passwordHash)) {
                result(player, message.pos, false);
                return;
            }
            ItemStack key = HeldItems.find(player, ItemTerminalRelayKey.class);
            if (key.isEmpty()) {
                result(player, message.pos, false);
                return;
            }
            TerminalBindingAuth.authorize(player, message.pos, desk);
            result(player, message.pos, true);
            ItemTerminalRelayKey.startOrConfirm(player, player.world, key, message.pos);
        }

        private static void result(EntityPlayerMP player, BlockPos pos, boolean accepted) {
            if (pos != null) {
                ModNetwork.INSTANCE.sendTo(new MessageTerminalBindAuthResult(pos, accepted), player);
            }
        }
    }
}
