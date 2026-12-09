// SPDX-License-Identifier: LGPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.monitor.MonitorAccess;
import com.ntmdoors.item.ItemOperatorKeycard;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.util.Biometrics;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/**
 * Client to server: move one private key or biometric ID between the dampener's assignment list
 * and the Operator Keycard carried by the player.
 */
public class MessageDampenerKey implements IMessage {

    private BlockPos pos;
    private String value;
    private boolean assign;
    private boolean biometric;

    public MessageDampenerKey() {
    }

    public MessageDampenerKey(BlockPos pos, String value, boolean assign, boolean biometric) {
        this.pos = pos;
        this.value = value;
        this.assign = assign;
        this.biometric = biometric;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = NetworkUtil.readPos(buf);
        value = ByteBufUtils.readUTF8String(buf);
        assign = buf.readBoolean();
        biometric = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkUtil.writePos(buf, pos);
        ByteBufUtils.writeUTF8String(buf, value == null ? "" : value);
        buf.writeBoolean(assign);
        buf.writeBoolean(biometric);
    }

    public static class Handler implements IMessageHandler<MessageDampenerKey, IMessage> {

        @Override
        public IMessage onMessage(MessageDampenerKey message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> apply(player, message));
            return null;
        }

        private static void apply(EntityPlayerMP player, MessageDampenerKey message) {
            if (message.pos == null || message.value == null || message.value.isEmpty()) return;
            if (!MonitorAccess.canAccess(player, message.pos)) return;

            TileEntity te = player.world.getTileEntity(message.pos);
            if (!(te instanceof TileEntityCognitiveDampener)) return;
            TileEntityCognitiveDampener dampener = (TileEntityCognitiveDampener) te;
            if (!dampener.hasConsoleAccess(player)) return;

            if (!message.assign) {
                if (message.biometric) dampener.unassignId(message.value);
                else dampener.unassignKey(message.value);
                return;
            }

            ItemStack card = HeldItems.findInInventory(player, ItemOperatorKeycard.class);
            if (card.isEmpty()) return;
            if (message.biometric) {
                assignIdentity(dampener, card, message.value);
                return;
            }
            for (PrivateKeys.Key key : PrivateKeys.get(card)) {
                if (key.serial.equals(message.value)) {
                    dampener.assignKey(key);
                    return;
                }
            }
        }

        /** Only the identity actually carried by the held card can be enrolled. */
        private static void assignIdentity(TileEntityCognitiveDampener dampener, ItemStack card,
                                           String uuid) {
            if (!Biometrics.isBound(card) || !Biometrics.ownerUuid(card).equals(uuid)) return;
            dampener.assignId(new TileEntityCognitiveDampener.BiometricId(
                    uuid, Biometrics.ownerName(card)));
        }
    }
}
