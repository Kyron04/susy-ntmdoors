// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.sign.SafetySignText;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Arrays;

/**
 * State for one wall-mounted safety sign: the fixed template and four blank-or-written body lines.
 *
 * <p>NBT stores the template by lower-case id ({@code template}) and the four lines as a string list
 * ({@code lines}). Missing or malformed keys fall back to WARNING with an empty body, so old or
 * partially written data still loads. The body text is not an item property: breaking the sign
 * removes this tile entity and drops a blank sign of the same template.</p>
 */
public class TileEntitySafetySign extends TileEntitySynced {

    private static final String KEY_TEMPLATE = "template";
    private static final String KEY_LINES = "lines";

    private SafetySignTemplate template = SafetySignTemplate.WARNING;
    private final String[] lines = SafetySignText.emptyLines();

    public TileEntitySafetySign() {
    }

    public TileEntitySafetySign(SafetySignTemplate template) {
        this.template = template == null ? SafetySignTemplate.WARNING : template;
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

    public boolean hasText() {
        return SafetySignText.hasText(lines);
    }

    /**
     * Server side: replaces the body with sanitized lines and broadcasts the change to clients.
     * Anyone may edit; this method performs no ownership check.
     */
    public boolean setLines(String[] newLines) {
        if (world == null || world.isRemote) return false;
        String[] clean = SafetySignText.sanitizeLines(newLines);
        if (Arrays.equals(lines, clean)) return false;
        System.arraycopy(clean, 0, lines, 0, lines.length);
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
            for (int i = 0; i < loaded.length && i < list.tagCount(); i++) {
                loaded[i] = SafetySignText.sanitizeLine(list.getStringTagAt(i));
            }
        }
        System.arraycopy(loaded, 0, lines, 0, lines.length);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setString(KEY_TEMPLATE, template.getId());
        NBTTagList list = new NBTTagList();
        for (String line : lines) {
            list.appendTag(new NBTTagString(line));
        }
        compound.setTag(KEY_LINES, list);
        return compound;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos).grow(0.25D);
    }

    /** Keep the plate and its live text visible at long range like the mod's other flat devices. */
    @SideOnly(Side.CLIENT)
    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }
}
