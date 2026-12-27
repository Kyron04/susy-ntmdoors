// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.sign.SafetySignText;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import io.netty.buffer.ByteBuf;

/**
 * Server to client: open the safety sign editor with the authoritative template, body text and
 * text scale. Six line slots are always sent; the editor and tile entity use only the template's
 * two, four or six lines. Anyone in reach may edit a sign, so the server sends this after a plain
 * right-click.
 */
public class MessageSafetySignOpen implements IMessage {

    private BlockPos pos;
    private int template;
    private String[] lines;
    private int textScale;

    public MessageSafetySignOpen() {
        lines = SafetySignText.emptyLines();
        textScale = SafetySignText.DEFAULT_TEXT_SCALE;
    }

    public MessageSafetySignOpen(BlockPos pos, SafetySignTemplate template, String[] lines,
                                 int textScale) {
        this.pos = pos;
        this.template = template == null ? 0 : template.ordinal();
        this.lines = SafetySignText.sanitizeLines(lines);
        this.textScale = SafetySignText.normalizeTextScale(textScale);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = NetworkUtil.readPos(buf);
        template = buf.readUnsignedByte();
        lines = SafetySignText.emptyLines();
        for (int i = 0; i < SafetySignText.MAX_LINE_COUNT; i++) {
            lines[i] = SafetySignText.sanitizeLine(ByteBufUtils.readUTF8String(buf));
        }
        textScale = SafetySignText.normalizeTextScale(buf.readUnsignedByte());
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkUtil.writePos(buf, pos);
        buf.writeByte(template);
        String[] clean = SafetySignText.sanitizeLines(lines);
        for (int i = 0; i < SafetySignText.MAX_LINE_COUNT; i++) {
            ByteBufUtils.writeUTF8String(buf, clean[i]);
        }
        buf.writeByte(SafetySignText.normalizeTextScale(textScale));
    }

    public static class Handler implements IMessageHandler<MessageSafetySignOpen, IMessage> {

        @Override
        public IMessage onMessage(MessageSafetySignOpen message, MessageContext ctx) {
            if (message.pos != null) {
                NTMDoors.proxy.openSafetySignGui(message.pos,
                        SafetySignTemplate.byMeta(message.template),
                        SafetySignText.sanitizeLines(message.lines), message.textScale);
            }
            return null;
        }
    }
}
