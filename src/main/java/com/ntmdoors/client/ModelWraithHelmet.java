// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Renders the Wraith Helmet OBJ on the player's head through the shared armor-head renderer. */
@SideOnly(Side.CLIENT)
public final class ModelWraithHelmet extends ModelSecurityShroudHelmet {

    private static final ResourceLocation MODEL = new ResourceLocation(
            NTMDoors.MODID, "models/armor/wraith_helmet.obj");
    private static final String GROUP = "helmet";

    public static final ModelWraithHelmet INSTANCE = new ModelWraithHelmet();

    private ModelWraithHelmet() {
        super(MODEL, GROUP);
    }
}
