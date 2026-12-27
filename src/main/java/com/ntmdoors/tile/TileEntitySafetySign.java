// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.block.BlockSafetySign;
import com.ntmdoors.config.SignConfig;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.sign.SafetySignText;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Arrays;

/**
 * State for one wall-mounted safety sign: the fixed template, four (header signs), six
 * (headerless colour signs) or two (room plaque) blank-or-written body lines and an optional body
 * text scale percentage.
 *
 * <p>NBT stores the template by lower-case id ({@code template}), the body lines as a string list
 * ({@code lines}), the text scale preset as {@code textScale} (the template's default when
 * absent: 150 for the room plaque, 100 otherwise, so old worlds load unchanged) and the room
 * plaque's colour skin as {@code skin} (default 0, missing keys read as 0). Existing header
 * signs write their four lines, headerless signs write six and the room plaque writes two. Missing
 * or malformed keys fall back to WARNING with an empty body, so old or partially written data
 * still loads. The body text and scale are not item properties: breaking the sign removes this
 * tile entity and drops a blank sign of the same template.</p>
 */
public class TileEntitySafetySign extends TileEntitySynced {

    private static final String KEY_TEMPLATE = "template";
    private static final String KEY_LINES = "lines";
    private static final String KEY_TEXT_SCALE = "textScale";
    private static final String KEY_SKIN = "skin";

    private SafetySignTemplate template = SafetySignTemplate.WARNING;
    private final String[] lines = SafetySignText.emptyLines();
    private int textScale = SafetySignText.DEFAULT_TEXT_SCALE;
    private int skinIndex;

    public TileEntitySafetySign() {
    }

    public TileEntitySafetySign(SafetySignTemplate template) {
        this.template = template == null ? SafetySignTemplate.WARNING : template;
        this.textScale = this.template.getDefaultTextScale();
    }

    public SafetySignTemplate getTemplate() {
        return template;
    }

    /** Returns one stored line, or an empty string for an out-of-range index. */
    public String getLine(int index) {
        return index >= 0 && index < lines.length ? lines[index] : "";
    }

    /** Copy of the four current body lines. */
    public String[] getLines() {
        return lines.clone();
    }

    /** Normalized body text scale percentage (100, 115, 130 or 150). */
    public int getTextScale() {
        return textScale;
    }

    /** Active colour skin index, normalized to the template's skin count (0 for non-plaque signs). */
    public int getSkinIndex() {
        return template.normalizeSkin(skinIndex);
    }

    /**
     * Server side: advances the room plaque to its next headerless colour skin and syncs it to
     * clients. Other templates have no alternate skins and return false.
     */
    public boolean cycleSkin() {
        if (template == null || !template.hasSkinVariants()) return false;
        skinIndex = template.normalizeSkin(skinIndex + 1);
        sync();
        return true;
    }

    public boolean hasText() {
        return SafetySignText.hasText(lines);
    }

    /**
     * Server side: replaces the body lines and text scale with sanitized values and broadcasts
     * the change to clients. Anyone may edit; this method performs no ownership check.
     */
    public boolean setContent(String[] newLines, int newScale) {
        if (world == null || world.isRemote) return false;
        String[] clean = SafetySignText.emptyLines();
        String[] requested = SafetySignText.sanitizeLines(newLines, template.getLineCount());
        System.arraycopy(requested, 0, clean, 0, requested.length);
        int cleanScale = SafetySignText.normalizeTextScale(newScale);
        if (Arrays.equals(lines, clean) && textScale == cleanScale) return false;
        System.arraycopy(clean, 0, lines, 0, lines.length);
        textScale = cleanScale;
        sync();
        return true;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        template = SafetySignTemplate.byId(compound.getString(KEY_TEMPLATE));
        String[] loaded = SafetySignText.emptyLines();
        if (compound.hasKey(KEY_LINES, Constants.NBT.TAG_LIST)) {
            NBTTagList list = compound.getTagList(KEY_LINES, Constants.NBT.TAG_STRING);
            int limit = Math.min(template.getLineCount(), loaded.length);
            for (int i = 0; i < limit && i < list.tagCount(); i++) {
                loaded[i] = SafetySignText.sanitizeLine(list.getStringTagAt(i));
            }
        }
        System.arraycopy(loaded, 0, lines, 0, lines.length);
        int storedScale = compound.hasKey(KEY_TEXT_SCALE, Constants.NBT.TAG_INT)
                ? compound.getInteger(KEY_TEXT_SCALE) : template.getDefaultTextScale();
        textScale = SafetySignText.normalizeTextScale(storedScale);
        int storedSkin = compound.hasKey(KEY_SKIN, Constants.NBT.TAG_INT)
                ? compound.getInteger(KEY_SKIN) : 0;
        skinIndex = template.normalizeSkin(storedSkin);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setString(KEY_TEMPLATE, template.getId());
        NBTTagList list = new NBTTagList();
        int count = Math.min(template.getLineCount(), lines.length);
        for (int i = 0; i < count; i++) {
            list.appendTag(new NBTTagString(lines[i]));
        }
        compound.setTag(KEY_LINES, list);
        compound.setInteger(KEY_TEXT_SCALE, textScale);
        compound.setInteger(KEY_SKIN, getSkinIndex());
        return compound;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        if (world != null) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof BlockSafetySign
                    && state.getValue(BlockSafetySign.MOUNT) == BlockSafetySign.Mount.FENCE) {
                // A fence-mounted plate sits up to half a block inside the fence cell.
                return new AxisAlignedBB(pos).grow(1.0D);
            }
        }
        return new AxisAlignedBB(pos).grow(0.25D);
    }

    /**
     * Client render distance for the plate and its live text, in blocks (config option
     * {@code ntmdoors-signs.render.RenderDistance}, default 48, 0 for unlimited). Forge's TESR
     * dispatcher compares this against the camera distance before setting up lightmap, lighting or
     * GL state, so signs beyond the limit cost only that distance check; their stored lines and
     * scale are untouched and reappear when the player returns within range.
     */
    @SideOnly(Side.CLIENT)
    @Override
    public double getMaxRenderDistanceSquared() {
        return SignConfig.renderDistanceSquared();
    }
}
