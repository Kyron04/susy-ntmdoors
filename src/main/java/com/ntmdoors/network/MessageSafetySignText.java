// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.block.BlockSafetySign;
import com.ntmdoors.sign.SafetySignText;
import com.ntmdoors.tile.TileEntitySafetySign;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/**
 * Client to server: save the body lines and text scale of the safety sign at {@code pos}. Six
 * line slots are sent; the server keeps only the template's two, four or six lines. It checks reach
 * and that the block is still an intact sign, sanitizes the lines again, clamps the scale and
 * syncs the tile entity. There is no ownership, keycard or lock requirement.
 */
public class MessageSafetySignText implements IMessage {

    private BlockPos pos;
    private String[] lines;
    private int textScale;

    public MessageSafetySignText() {
        lines = SafetySignText.emptyLines();
        textScale = SafetySignText.DEFAULT_TEXT_SCALE;
    }

    public MessageSafetySignText(BlockPos pos, String[] lines, int textScale) {
        this.pos = pos;
        this.lines = SafetySignText.sanitizeLines(lines);
        this.textScale = SafetySignText.normalizeTextScale(textScale);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = NetworkUtil.readPos(buf);
        lines = SafetySignText.emptyLines();
        for (int i = 0; i < SafetySignText.MAX_LINE_COUNT; i++) {
            lines[i] = SafetySignText.sanitizeLine(ByteBufUtils.readUTF8String(buf));
        }
        textScale = SafetySignText.normalizeTextScale(buf.readUnsignedByte());
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkUtil.writePos(buf, pos);
        String[] clean = SafetySignText.sanitizeLines(lines);
        for (int i = 0; i < SafetySignText.MAX_LINE_COUNT; i++) {
            ByteBufUtils.writeUTF8String(buf, clean[i]);
        }
        buf.writeByte(SafetySignText.normalizeTextScale(textScale));
    }

    public static class Handler implements IMessageHandler<MessageSafetySignText, IMessage> {

        @Override
        public IMessage onMessage(MessageSafetySignText message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> apply(player, message));
            return null;
        }

        private static void apply(EntityPlayerMP player, MessageSafetySignText message) {
            if (message.pos == null || player.isSpectator()) return;
            if (!NetworkUtil.isWithinReach(player, message.pos)) return;
            if (!(player.world.getBlockState(message.pos).getBlock() instanceof BlockSafetySign)) {
                return;
            }
            TileEntity te = player.world.getTileEntity(message.pos);
            if (!(te instanceof TileEntitySafetySign)) return;
            ((TileEntitySafetySign) te).setContent(message.lines, message.textScale);
        }
    }
}
