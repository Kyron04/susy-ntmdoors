// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.monitor.MonitorAccess;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/** Client to server: one toggle on the Cognitive Dampener console. */
public class MessageDampenerOption implements IMessage {

    public static final int ENABLED = 0;
    public static final int MATCH_HOLDER = 1;
    public static final int IGNORE_KEYS = 2;
    public static final int IGNORE_IDS = 3;
    public static final int EFFECT_BLINDNESS = 4;
    public static final int EFFECT_SLOWNESS = 5;
    public static final int EFFECT_MINING_FATIGUE = 6;
    public static final int EFFECT_NAUSEA = 7;
    public static final int EFFECT_WEAKNESS = 8;
    public static final int EFFECT_HUNGER = 9;
    public static final int EFFECT_CHAOS = 10;
    public static final int REDSTONE_ACTIVITIES = 11;
    public static final int OPTION_COUNT = 12;

    private BlockPos pos;
    private int option;
    private boolean value;

    public MessageDampenerOption() {
    }

    public MessageDampenerOption(BlockPos pos, int option, boolean value) {
        this.pos = pos;
        this.option = option;
        this.value = value;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = NetworkUtil.readPos(buf);
        option = buf.readByte();
        value = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkUtil.writePos(buf, pos);
        buf.writeByte(option);
        buf.writeBoolean(value);
    }

    public static class Handler implements IMessageHandler<MessageDampenerOption, IMessage> {

        @Override
        public IMessage onMessage(MessageDampenerOption message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> apply(player, message));
            return null;
        }

        private static void apply(EntityPlayerMP player, MessageDampenerOption message) {
            if (message.pos == null) return;
            if (message.option < 0 || message.option >= OPTION_COUNT) return;
            if (!MonitorAccess.canAccess(player, message.pos)) return;

            TileEntity te = player.world.getTileEntity(message.pos);
            if (!(te instanceof TileEntityCognitiveDampener)) return;
            TileEntityCognitiveDampener dampener = (TileEntityCognitiveDampener) te;
            if (!dampener.hasConsoleAccess(player)) return;

            switch (message.option) {
                case ENABLED:
                    dampener.setEnabled(message.value);
                    break;
                case MATCH_HOLDER:
                    dampener.setMatchHolder(message.value);
                    break;
                case IGNORE_KEYS:
                    dampener.setIgnoreKeys(message.value);
                    break;
                case IGNORE_IDS:
                    dampener.setIgnoreIds(message.value);
                    break;
                case EFFECT_BLINDNESS:
                    dampener.setEffectEnabled(TileEntityCognitiveDampener.EFFECT_BLINDNESS,
                            message.value);
                    break;
                case EFFECT_SLOWNESS:
                    dampener.setEffectEnabled(TileEntityCognitiveDampener.EFFECT_SLOWNESS,
                            message.value);
                    break;
                case EFFECT_MINING_FATIGUE:
                    dampener.setEffectEnabled(TileEntityCognitiveDampener.EFFECT_MINING_FATIGUE,
                            message.value);
                    break;
                case EFFECT_NAUSEA:
                    dampener.setEffectEnabled(TileEntityCognitiveDampener.EFFECT_NAUSEA,
                            message.value);
                    break;
                case EFFECT_WEAKNESS:
                    dampener.setEffectEnabled(TileEntityCognitiveDampener.EFFECT_WEAKNESS,
                            message.value);
                    break;
                case EFFECT_HUNGER:
                    dampener.setEffectEnabled(TileEntityCognitiveDampener.EFFECT_HUNGER,
                            message.value);
                    break;
                case EFFECT_CHAOS:
                    dampener.setEffectEnabled(TileEntityCognitiveDampener.EFFECT_CHAOS,
                            message.value);
                    break;
                case REDSTONE_ACTIVITIES:
                    if (dampener instanceof TileEntityCompactCognitiveDampener) {
                        ((TileEntityCompactCognitiveDampener) dampener)
                                .setRedstoneActivities(message.value);
                    }
                    break;
                default:
                    break;
            }
        }
    }
}
