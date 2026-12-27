// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.sign;

import net.minecraft.util.IStringSerializable;

import java.util.Locale;

/**
 * The fifteen safety sign templates. The first seven carry a fixed header word, four body lines
 * and their reference colour schemes. The next seven are headerless colour signs (blue, yellow,
 * orange, green, black, red and white) with a contrasting border, no header word or band, and six
 * body lines filling the inner plate. The last is the two-line Room Identification Plaque: a slim
 * black plate with a white frame and a 150% default text scale. Existing templates keep all their
 * IDs and metadata. Palette values follow ISO 3864-2/3864-4 and ANSI Z535 hazard-level colours.
 */
public enum SafetySignTemplate implements IStringSerializable {

    /** Bright yellow rounded plate, black keyline/header, heavy yellow word, dark body text. */
    WARNING("warning", "Warning Sign", 0x0A0A0A, 0xFFE600, 0xFFE600, 0x161616,
            136F, 112F, 4),
    CAUTION("caution", "Caution Sign", 0x2B2B2B, 0xF3AD1E, 0xF3AD1E, 0x1B1B1B,
            130F, 124F, 4),
    /** White card, black frame/header, white-outlined red oval, bold white word, dark body text. */
    DANGER("danger", "Danger Sign", 0x0A0A0A, 0xFFFFFF, 0xF2F2F2, 0x1B1B1B,
            136F, 112F, 4),
    /** White framed card with black inner border, MANDATORY-blue header band, heavy white word. */
    NOTICE("notice", "Notice Sign", 0x215E8F, 0xFFFFFF, 0xFAFAFA, 0x161616,
            133F, 118F, 4),
    MANDATORY("mandatory", "Mandatory Sign", 0xEBEEEC, 0x215E8F, 0x215E8F, 0xEBEEEC,
            130F, 124F, 4),
    /** Red plate with white/red caution-stripe border, heavy white EMERGENCY word and white text. */
    EMERGENCY("emergency", "Emergency Sign", 0xE31B23, 0xFFFFFF, 0xE31B23, 0xFFFFFF,
            127F, 118F, 4),
    PROHIBITED("prohibited", "Prohibited Sign", 0x9B2423, 0xEBEEEC, 0xEBEEEC, 0x2B2B2B,
            130F, 124F, 4),
    /** Headerless blue plate with a white border, white text and six body lines. */
    BLUE("blue", "Blue Sign", 0xFFFFFF, 0xFFFFFF, 0x215E8F, 0xFFFFFF, 100F, 184F, 6),
    /** Headerless yellow plate with a black border and six body lines. */
    YELLOW("yellow", "Yellow Sign", 0x0A0A0A, 0x161616, 0xFFE600, 0x161616, 100F, 184F, 6),
    /** Headerless orange plate with a black border and six body lines. */
    ORANGE("orange", "Orange Sign", 0x0A0A0A, 0x1B1B1B, 0xF3AD1E, 0x1B1B1B, 100F, 184F, 6),
    /** Headerless green plate with a white border, white text and six body lines. */
    GREEN("green", "Green Sign", 0xFFFFFF, 0xFFFFFF, 0x31865C, 0xFFFFFF, 100F, 184F, 6),
    /** Headerless black plate with a white border, white text and six body lines. */
    BLACK("black", "Black Sign", 0xFFFFFF, 0xFFFFFF, 0x0A0A0A, 0xFFFFFF, 100F, 184F, 6),
    /** Headerless red plate with a white border, white text and six body lines. */
    RED("red", "Red Sign", 0xFFFFFF, 0xFFFFFF, 0x9B2423, 0xFFFFFF, 100F, 184F, 6),
    /** Headerless white plate with a black border, dark text and six body lines. */
    WHITE("white", "White Sign", 0x0A0A0A, 0x161616, 0xFFFFFF, 0x161616, 100F, 184F, 6),
    /**
     * Two-line slim room plaque: a 260x112 black plate with a white frame centered in the face,
     * white text and a 150% default text scale (body field y=52..148, 96 px tall).
     */
    ROOM_PLAQUE("room_plaque", "Room Identification Plaque", 0xFFFFFF, 0xFFFFFF, 0x0A0A0A,
            0xFFFFFF, 100F, 96F, 2);

    /**
     * The room plaque's seven skin palettes: the default look (BLACK) followed by the other
     * headerless colour signs. Each entry supplies its border/keyline, body fill and text colour
     * through the headerless template's existing colour fields.
     */
    private static final SafetySignTemplate[] ROOM_PLAQUE_SKINS = {
            BLACK, BLUE, YELLOW, ORANGE, GREEN, RED, WHITE
    };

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
    /** Number of editable body lines: 4 for header signs, 6 for headerless colour signs. */
    private final int lineCount;

    SafetySignTemplate(String id, String englishName, int headerColor, int labelColor,
                       int bodyColor, int textColor, float bodyCenterPixels,
                       float bodyHeightPixels, int lineCount) {
        this.id = id;
        this.englishName = englishName;
        this.headerColor = headerColor;
        this.labelColor = labelColor;
        this.bodyColor = bodyColor;
        this.textColor = textColor;
        this.bodyCenterPixels = bodyCenterPixels;
        this.bodyHeightPixels = bodyHeightPixels;
        this.lineCount = lineCount;
    }

    /** Lower-case id used by blockstate values, NBT, textures and translation keys. */
    public String getId() {
        return id;
    }

    /** Fixed header word for header-bearing templates; headerless templates never draw it. */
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

    /**
     * Header strip/keyline colour as {@code 0xRRGGBB}; on headerless templates this is the
     * contrasting keyline/border colour around the colour plate.
     */
    public int getHeaderColor() {
        return headerColor;
    }

    /** Header word colour as {@code 0xRRGGBB}; unused by headerless templates. */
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

    /** Number of editable body lines: 4 header, 6 headerless colour, 2 room plaque. */
    public int getLineCount() {
        return lineCount;
    }

    /** Default text scale for a newly placed sign: 150% on the room plaque, 100% otherwise. */
    public int getDefaultTextScale() {
        return this == ROOM_PLAQUE ? 150 : SafetySignText.DEFAULT_TEXT_SCALE;
    }

    /** Number of selectable colour skins: 7 for the room plaque, 1 for every other template. */
    public int getSkinCount() {
        return this == ROOM_PLAQUE ? ROOM_PLAQUE_SKINS.length : 1;
    }

    /** True when the screwdriver can cycle this template's colour skins. */
    public boolean hasSkinVariants() {
        return getSkinCount() > 1;
    }

    /**
     * Palette template for a skin index, wrapped into range. Other templates always return
     * themselves; the room plaque's skins reuse the seven headerless colour templates.
     */
    public SafetySignTemplate getSkin(int skinIndex) {
        if (this != ROOM_PLAQUE) return this;
        return ROOM_PLAQUE_SKINS[normalizeSkin(skinIndex)];
    }

    /** Wraps a stored skin index into {@code 0..getSkinCount()-1}; non-plaque templates return 0. */
    public int normalizeSkin(int skinIndex) {
        int count = getSkinCount();
        return count <= 1 ? 0 : Math.floorMod(skinIndex, count);
    }

    /** Face texture base name (without extension) for a skin index: room_plaque[_<colour>]. */
    public String getFaceTextureId(int skinIndex) {
        int wrapped = normalizeSkin(skinIndex);
        if (this == ROOM_PLAQUE && wrapped > 0) return id + "_" + getSkin(wrapped).getId();
        return id;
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
