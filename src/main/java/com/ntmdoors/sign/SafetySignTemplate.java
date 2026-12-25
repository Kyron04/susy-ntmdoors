// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.sign;

import net.minecraft.util.IStringSerializable;

import java.util.Locale;

/**
 * The seven ISO/ANSI-style safety sign templates. Each template owns its fixed header word and
 * colour scheme; the body is reserved for player text. Palette values follow ISO 3864-2/3864-4 and
 * ANSI Z535 hazard-level colours, with darker header strips for contrast.
 */
public enum SafetySignTemplate implements IStringSerializable {

    WARNING("warning", "Warning Sign", 0x2B2B2B, 0xF2A36F, 0xD05D29, 0x161616),
    CAUTION("caution", "Caution Sign", 0x2B2B2B, 0xF3AD1E, 0xF3AD1E, 0x1B1B1B),
    DANGER("danger", "Danger Sign", 0x6E1818, 0xF2F2F2, 0x9B2423, 0xF2F2F2),
    NOTICE("notice", "Notice Sign", 0x163E5E, 0xEBEEEC, 0x215E8F, 0xEBEEEC),
    MANDATORY("mandatory", "Mandatory Sign", 0xEBEEEC, 0x215E8F, 0x215E8F, 0xEBEEEC),
    EMERGENCY("emergency", "Emergency Sign", 0x1F5A3D, 0xEBEEEC, 0x31865C, 0xEBEEEC),
    PROHIBITED("prohibited", "Prohibited Sign", 0x9B2423, 0xEBEEEC, 0xEBEEEC, 0x2B2B2B);

    private final String id;
    private final String englishName;
    private final int headerColor;
    private final int labelColor;
    private final int bodyColor;
    private final int textColor;

    SafetySignTemplate(String id, String englishName, int headerColor, int labelColor,
                       int bodyColor, int textColor) {
        this.id = id;
        this.englishName = englishName;
        this.headerColor = headerColor;
        this.labelColor = labelColor;
        this.bodyColor = bodyColor;
        this.textColor = textColor;
    }

    /** Lower-case id used by blockstate values, NBT, textures and translation keys. */
    public String getId() {
        return id;
    }

    /** Fixed header word, written in the header strip. */
    public String getLabel() {
        return name();
    }

    /** Fallback English item name used when no language file is loaded. */
    public String getEnglishName() {
        return englishName;
    }

    /** Translation key for this template's item form, without the trailing {@code .name}. */
    public String getTranslationKey() {
        return "tile.ntmdoors.safety_sign." + id;
    }

    /** Header strip background colour as {@code 0xRRGGBB}. */
    public int getHeaderColor() {
        return headerColor;
    }

    /** Header word colour as {@code 0xRRGGBB}. */
    public int getLabelColor() {
        return labelColor;
    }

    /** Printed body colour as {@code 0xRRGGBB}. */
    public int getBodyColor() {
        return bodyColor;
    }

    /** Player text colour as {@code 0xRRGGBB}. */
    public int getTextColor() {
        return textColor;
    }

    @Override
    public String getName() {
        return id;
    }

    /** Maps item metadata or a packet ordinal to a template, clamping out-of-range values. */
    public static SafetySignTemplate byMeta(int meta) {
        SafetySignTemplate[] values = values();
        int index = Math.max(0, Math.min(values.length - 1, meta));
        return values[index];
    }

    /** Reads a template id from NBT; unknown or missing ids fall back to WARNING. */
    public static SafetySignTemplate byId(String id) {
        if (id != null) {
            String lower = id.toLowerCase(Locale.ROOT);
            for (SafetySignTemplate template : values()) {
                if (template.id.equals(lower)) return template;
            }
        }
        return WARNING;
    }
}
