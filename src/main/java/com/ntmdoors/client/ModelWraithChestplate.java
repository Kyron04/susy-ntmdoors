// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Renders the Wraith Chestplate OBJ on the player's body and both arms through the shared
 * chestplate renderer.
 */
@SideOnly(Side.CLIENT)
public final class ModelWraithChestplate extends ModelSecurityShroudChestplate {

    private static final ResourceLocation MODEL = new ResourceLocation(
            NTMDoors.MODID, "models/armor/wraith_chestplate.obj");

    public static final ModelWraithChestplate INSTANCE = new ModelWraithChestplate();

    private ModelWraithChestplate() {
        super(MODEL);
    }
}
