// SPDX-License-Identifier: LGPL-3.0-only
package com.ntmdoors.util;

import net.minecraft.util.ResourceLocation;

/**
 * Namespace/path access that works across Forge and Cleanroom mappings.
 *
 * <p>Forge 14.23.5.2847 with stable_39 exposes {@code getNamespace()} and {@code getPath()},
 * while Cleanroom can remap the same fields to {@code getResourceDomain()} and
 * {@code getResourcePath()}. Parsing the canonical {@code namespace:path} string avoids both
 * method names and keeps the mod loadable in either runtime.</p>
 */
public final class ResourceLocations {

    public static String namespace(ResourceLocation location) {
        String id = location.toString();
        int colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }

    public static String path(ResourceLocation location) {
        String id = location.toString();
        int colon = id.indexOf(':');
        return colon < 0 ? id : id.substring(colon + 1);
    }

    private ResourceLocations() {
    }
}
