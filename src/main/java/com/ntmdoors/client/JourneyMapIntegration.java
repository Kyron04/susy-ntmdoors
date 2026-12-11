// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.config.VoidConfig;
import com.ntmdoors.world.ModDimensions;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Hides the JourneyMap minimap while the player is inside Stasis and disables its waypoints for
 * that dimension. JourneyMap is optional, so every call is reflective; when it is not installed
 * this class does nothing. The minimap flag is changed without saving JourneyMap's config, so
 * quitting while inside Stasis cannot leave the minimap permanently disabled.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = NTMDoors.MODID, value = Side.CLIENT)
public final class JourneyMapIntegration {

    private static boolean initialized;
    private static boolean available;
    private static Object uiManager;
    private static Method getMiniMap;
    private static Method getCurrentMinimapProperties;
    private static Field enabledField;
    private static Method booleanGet;
    private static Method booleanSet;
    private static boolean suppressed;
    private static boolean wasEnabled;
    private static boolean waypointsHidden;

    private JourneyMapIntegration() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!initialized) init();
        if (!available) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) {
            restore();
        } else if (mc.player.dimension == ModDimensions.STASIS_ID) {
            suppress();
        } else {
            restore();
        }
    }

    private static void init() {
        initialized = true;
        if (!Loader.isModLoaded("journeymap")) return;
        try {
            Class<?> managerClass = Class.forName("journeymap.client.ui.UIManager");
            uiManager = managerClass.getField("INSTANCE").get(null);
            getMiniMap = managerClass.getMethod("getMiniMap");
            getCurrentMinimapProperties = Class.forName("journeymap.client.ui.minimap.MiniMap")
                    .getMethod("getCurrentMinimapProperties");
            Class<?> propertiesClass = Class.forName("journeymap.client.properties.MiniMapProperties");
            enabledField = propertiesClass.getField("enabled");
            Class<?> booleanFieldClass = Class.forName(
                    "journeymap.common.properties.config.BooleanField");
            booleanGet = booleanFieldClass.getMethod("get");
            booleanSet = booleanFieldClass.getMethod("set", Boolean.class);
            available = true;
        } catch (Throwable t) {
            NTMDoors.LOGGER.warn("JourneyMap minimap integration is unavailable", t);
        }
    }

    private static void suppress() {
        try {
            if (VoidConfig.hideMinimap()) {
                if (!suppressed) {
                    wasEnabled = currentEnabled();
                    suppressed = true;
                }
                if (currentEnabled()) setEnabled(false);
            }
            if (VoidConfig.hideWaypoints() && !waypointsHidden) hideWaypoints();
        } catch (Throwable t) {
            available = false;
            NTMDoors.LOGGER.warn("JourneyMap minimap suppression failed", t);
        }
    }

    private static void restore() {
        if (!suppressed) return;
        try {
            setEnabled(wasEnabled);
        } catch (Throwable t) {
            NTMDoors.LOGGER.warn("JourneyMap minimap restore failed", t);
        } finally {
            suppressed = false;
        }
    }

    private static boolean currentEnabled() throws ReflectiveOperationException {
        Object properties = currentProperties();
        return (Boolean) booleanGet.invoke(enabledField.get(properties));
    }

    private static void setEnabled(boolean enabled) throws ReflectiveOperationException {
        Object properties = currentProperties();
        booleanSet.invoke(enabledField.get(properties), enabled);
    }

    private static Object currentProperties() throws ReflectiveOperationException {
        Object miniMap = getMiniMap.invoke(uiManager);
        return getCurrentMinimapProperties.invoke(miniMap);
    }

    private static void hideWaypoints() {
        try {
            Class<?> apiClass = Class.forName("journeymap.client.api.impl.ClientAPI");
            Object api = apiClass.getField("INSTANCE").get(null);
            Class<?> mapTypeClass = Class.forName(
                    "journeymap.client.api.display.Context$MapType");
            Class<?> uiClass = Class.forName("journeymap.client.api.display.Context$UI");
            Object anyMapType = enumValue(mapTypeClass, "Any");
            Object anyUi = enumValue(uiClass, "Any");
            if (anyMapType == null || anyUi == null) {
                waypointsHidden = true;
                return;
            }
            Method toggleWaypoints = apiClass.getMethod("toggleWaypoints", Integer.class,
                    mapTypeClass, uiClass, boolean.class);
            toggleWaypoints.invoke(api, ModDimensions.STASIS_ID, anyMapType, anyUi, false);
            waypointsHidden = true;
        } catch (Throwable t) {
            // The minimap itself is already hidden; waypoint suppression is best effort.
            waypointsHidden = true;
            NTMDoors.LOGGER.warn("JourneyMap waypoint suppression is unavailable", t);
        }
    }

    private static Object enumValue(Class<?> type, String name) {
        for (Object constant : type.getEnumConstants()) {
            if (((Enum<?>) constant).name().equals(name)) return constant;
        }
        return null;
    }
}
