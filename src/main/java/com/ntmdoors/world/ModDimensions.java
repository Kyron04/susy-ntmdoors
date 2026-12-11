// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;

import net.minecraft.world.DimensionType;
import net.minecraftforge.common.DimensionManager;

/**
 * Registers the Stasis pocket dimension.
 *
 * <p>The id is deliberately high and fixed. Dimension ids are stored in the save, so changing
 * this number would orphan every existing Stasis world. It is high enough to stay out of the
 * range normally used by vanilla and most small mods; a pack that already uses it must change
 * this constant before the first world is created.</p>
 */
public final class ModDimensions {

    public static final int STASIS_ID = 1000;

    public static DimensionType STASIS_TYPE;

    private ModDimensions() {
    }

    public static void register() {
        if (STASIS_TYPE != null) return;
        STASIS_TYPE = DimensionType.register("Stasis", "_stasis", STASIS_ID,
                WorldProviderStasis.class, false);
        DimensionManager.registerDimension(STASIS_ID, STASIS_TYPE);
        NTMDoors.LOGGER.info("Registered Stasis dimension {}", STASIS_ID);
    }
}
