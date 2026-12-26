// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.sign;

import net.minecraft.util.IStringSerializable;

import java.util.Locale;

/**
 * The seven ISO/ANSI-style safety sign templates. Each template owns its fixed header word and
 * colour scheme; the body is reserved for player text. Palette values follow ISO 3864-2/3864-4 and
 * ANSI Z535 hazard-level colours. WARNING uses the black-header/high-visibility-yellow reference,
 * DANGER the white-card/red-oval reference and NOTICE the white-card/bright-blue-header reference;
 * CAUTION, MANDATORY, EMERGENCY and PROHIBITED use the colored rim/keyline layout until refined.
 */
public enum SafetySignTemplate implements IStringSerializable {

    /** Bright yellow rounded plate, black keyline/header, heavy yellow word, dark body text. */
    WARNING("warning", "Warning Sign", 0x0A0A0A, 0xFFE600, 0xFFE600, 0x161616, 136F, 112F),
    CAUTION("caution", "Caution Sign", 0x2B2B2B, 0xF3AD1E, 0xF3AD1E, 0x1B1B1B, 130F, 124F),
    /** White card, black frame/header, white-outlined red oval, bold white word, dark body text. */
    DANGER("danger", "Danger Sign", 0x0A0A0A, 0xFFFFFF, 0xF2F2F2, 0x1B1B1B, 136F, 112F),
    /** White framed card with black inner border, bright blue header band, heavy white word. */
    NOTICE("notice", "Notice Sign", 0x00A3FF, 0xFFFFFF, 0xFAFAFA, 0x161616, 133F, 118F),
    MANDATORY("mandatory", "Mandatory Sign", 0xEBEEEC, 0x215E8F, 0x215E8F, 0xEBEEEC, 130F, 124F),
    EMERGENCY("emergency", "Emergency Sign", 0x1F5A3D, 0xEBEEEC, 0x31865C, 0xEBEEEC, 130F, 124F),
    PROHIBITED("prohibited", "Prohibited Sign", 0x9B2423, 0xEBEEEC, 0xEBEEEC, 0x2B2B2B, 130F, 124F);

    private final String id;
    private final String englishName;
    private final int headerColor;
    private final int labelColor;
    private final int bodyColor;
    private final int textColor;
    /** Body-text vertical centre in 260x200 face texture pixels (header heights differ per design). */
    private final float bodyCenterPixels;
    /** Writable body-panel height in face texture pixels, centred on {@link #bodyCenterPixels}. */
    private final float bodyHeightPixels;

    SafetySignTemplate(String id, String englishName, int headerColor, int labelColor,
                       int bodyColor, int textColor, float bodyCenterPixels,
                       float bodyHeightPixels) {
        this.id = id;
        this.englishName = englishName;
        this.headerColor = headerColor;
        this.labelColor = labelColor;
        this.bodyColor = bodyColor;
        this.textColor = textColor;
        this.bodyCenterPixels = bodyCenterPixels;
        this.bodyHeightPixels = bodyHeightPixels;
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

    /** Face-texture V coordinate (0 top, 1 bottom) of the player text centre for this template. */
    public float getBodyCenterV() {
        return bodyCenterPixels / SafetySignLayout.TEXTURE_HEIGHT;
    }

    /** Writable body-panel height in face pixels, centred on {@link #getBodyCenterV()}. */
    public float getBodyHeightPixels() {
        return bodyHeightPixels;
    }

    /** Model-space Y of the player text centre for this template. */
    public float getTextCenterY() {
        return SafetySignLayout.PLATE_TOP - getBodyCenterV() * SafetySignLayout.PLATE_HEIGHT;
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
