// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.IRarity;

/**
 * Shared display metadata for the Wraith armor set. The four pieces keep their rare-tier item
 * rarity, but their item names and tooltips are drawn in orange (Minecraft gold) to match the
 * orange-and-dark Wraith sprites.
 */
final class WraithArmor {

    /** Orange/gold text colour used for every Wraith armor item name. */
    static final TextFormatting NAME_COLOUR = TextFormatting.GOLD;

    /** Forge rarity carrying the orange name colour for hover text and item components. */
    static final IRarity RARITY = new IRarity() {
        @Override
        public TextFormatting getColor() {
            return NAME_COLOUR;
        }

        @Override
        public String getName() {
            return "WRAITH";
        }
    };

    private WraithArmor() {
    }
}
