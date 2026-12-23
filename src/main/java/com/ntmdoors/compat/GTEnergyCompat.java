// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.compat;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.config.EnergyConfig;
import com.ntmdoors.tile.TileEntityEnergyGate;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Optional GregTech CEu bridge. No GregTech class is referenced directly, so the mod still loads
 * and runs without GregTech installed. When GregTech is present, the gate exposes its
 * {@code IEnergyContainer} capability through a proxy backed by the gate's own EU buffer, and
 * Armor Cages can charge third-party armor exposing GregTech's {@code IElectricItem} capability.
 */
public final class GTEnergyCompat {

    private static final String CAPABILITIES_CLASS =
            "gregtech.api.capability.GregtechCapabilities";
    private static final String CAPABILITY_FIELD = "CAPABILITY_ENERGY_CONTAINER";
    private static final String ELECTRIC_ITEM_FIELD = "CAPABILITY_ELECTRIC_ITEM";
    private static final String CONTAINER_INTERFACE =
            "gregtech.api.capability.IEnergyContainer";
    private static final String ELECTRIC_ITEM_INTERFACE =
            "gregtech.api.capability.IElectricItem";

    private static boolean unavailable;
    @Nullable
    private static Class<?> capabilitiesClass;
    @Nullable
    private static Field capabilityField;
    @Nullable
    private static Class<?> containerInterface;
    @Nullable
    private static volatile Object capabilityToken;

    private static boolean electricUnavailable;
    private static boolean electricErrorLogged;
    @Nullable
    private static Field electricItemField;
    @Nullable
    private static volatile Object electricItemToken;
    @Nullable
    private static Method electricChargeMethod;
    @Nullable
    private static Method electricMaxChargeMethod;
    @Nullable
    private static Method electricStoredChargeMethod;
    @Nullable
    private static Method electricTierMethod;

    /** True when the capability is GregTech's energy-container capability. */
    public static boolean isEnergyCapability(@Nullable Capability<?> capability) {
        if (capability == null) return false;
        Object token = capabilityToken();
        return token != null && token == capability;
    }

    /** Builds the GregTech energy-container proxy for one gate, or null when GregTech is absent. */
    @Nullable
    public static Object createContainer(TileEntityEnergyGate gate) {
        if (gate == null) return null;
        Class<?> iface = containerInterface();
        if (iface == null) return null;
        try {
            return Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[]{iface},
                    new ContainerHandler(gate));
        } catch (IllegalArgumentException ex) {
            NTMDoors.LOGGER.warn("Could not create GregTech energy container proxy", ex);
            return null;
        }
    }

    // ------------------------------------------------------------ item electric capability

    /** Current GT electric-item charge in EU, or 0 when the stack has no such capability. */
    public static long getElectricItemCharge(@Nullable ItemStack stack) {
        Object item = electricItem(stack);
        if (item == null || electricStoredChargeMethod == null) return 0L;
        try {
            Object result = electricStoredChargeMethod.invoke(item);
            return result instanceof Number ? Math.max(0L, ((Number) result).longValue()) : 0L;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            logElectricError("read charge", ex);
            return 0L;
        }
    }

    /** Maximum GT electric-item charge in EU, or 0 when the stack has no such capability. */
    public static long getElectricItemCapacity(@Nullable ItemStack stack) {
        Object item = electricItem(stack);
        if (item == null || electricMaxChargeMethod == null) return 0L;
        try {
            Object result = electricMaxChargeMethod.invoke(item);
            return result instanceof Number ? Math.max(0L, ((Number) result).longValue()) : 0L;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            logElectricError("read capacity", ex);
            return 0L;
        }
    }

    /** True when the item is a chargeable GT electric item with room left. */
    public static boolean electricItemNeedsCharge(@Nullable ItemStack stack) {
        Object item = electricItem(stack);
        if (item == null || electricChargeMethod == null || electricTierMethod == null) return false;
        long capacity = getElectricItemCapacity(stack);
        long stored = getElectricItemCharge(stack);
        if (capacity <= 0L || stored >= capacity) return false;
        try {
            int tier = ((Number) electricTierMethod.invoke(item)).intValue();
            long remaining = capacity - stored;
            Object accepted = electricChargeMethod.invoke(item, remaining, tier, true, true);
            return accepted instanceof Number && ((Number) accepted).longValue() > 0L;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            logElectricError("probe charge", ex);
            return false;
        }
    }

    /**
     * Charges a GT electric item by up to {@code maxAmount} EU. Returns the EU accepted. Uses the
     * item's own tier and ignores its transfer limit so the Armor Cage usage rate controls speed.
     */
    public static long chargeElectricItem(@Nullable ItemStack stack, long maxAmount,
                                          boolean simulate) {
        if (maxAmount <= 0L) return 0L;
        Object item = electricItem(stack);
        if (item == null || electricChargeMethod == null || electricTierMethod == null) return 0L;
        try {
            int tier = ((Number) electricTierMethod.invoke(item)).intValue();
            Object result = electricChargeMethod.invoke(item, maxAmount, tier, true, simulate);
            return result instanceof Number ? Math.max(0L, ((Number) result).longValue()) : 0L;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            logElectricError("charge item", ex);
            return 0L;
        }
    }

    @Nullable
    private static Object electricItem(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        Object token = electricItemToken();
        if (!(token instanceof Capability) || !resolveElectricMethods()) return null;
        try {
            // The token is checked against the capability class from GregTech before casting.
            return stack.getCapability((Capability<?>) token, null);
        } catch (RuntimeException ex) {
            logElectricError("query capability", ex);
            return null;
        }
    }

    private static boolean resolveElectricMethods() {
        if (electricUnavailable) return false;
        if (electricChargeMethod != null && electricMaxChargeMethod != null
                && electricStoredChargeMethod != null && electricTierMethod != null) {
            return true;
        }
        try {
            Class<?> iface = Class.forName(ELECTRIC_ITEM_INTERFACE);
            electricChargeMethod = iface.getMethod("charge", long.class, int.class,
                    boolean.class, boolean.class);
            electricMaxChargeMethod = iface.getMethod("getMaxCharge");
            electricStoredChargeMethod = iface.getMethod("getCharge");
            electricTierMethod = iface.getMethod("getTier");
            return true;
        } catch (ClassNotFoundException ex) {
            electricUnavailable = true;
            return false;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            electricUnavailable = true;
            NTMDoors.LOGGER.warn("Could not resolve GregTech's electric item capability", ex);
            return false;
        }
    }

    private static void logElectricError(String action, Throwable ex) {
        if (electricErrorLogged) return;
        electricErrorLogged = true;
        NTMDoors.LOGGER.warn("Could not {} on a GregTech electric item", action, ex);
    }

    // ------------------------------------------------------------ tile energy capability

    @Nullable
    private static Class<?> capabilitiesClass() {
        if (unavailable) return null;
        if (capabilitiesClass != null) return capabilitiesClass;
        try {
            capabilitiesClass = Class.forName(CAPABILITIES_CLASS);
        } catch (ClassNotFoundException ex) {
            unavailable = true;
            NTMDoors.LOGGER.debug("GregTech is not installed; GT energy capability disabled");
        }
        return capabilitiesClass;
    }

    @Nullable
    private static Object capabilityToken() {
        Object token = capabilityToken;
        if (token != null) return token;
        Class<?> caps = capabilitiesClass();
        if (caps == null) return null;
        try {
            Field field = capabilityField;
            if (field == null) {
                field = caps.getField(CAPABILITY_FIELD);
                capabilityField = field;
            }
            // Forge injects this field when GregTech registers its capability during pre-init.
            token = field.get(null);
            if (token != null) capabilityToken = token;
            return token;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            unavailable = true;
            NTMDoors.LOGGER.warn("Could not resolve GregTech's energy capability", ex);
            return null;
        }
    }

    @Nullable
    private static Object electricItemToken() {
        Object token = electricItemToken;
        if (token != null) return token;
        if (electricUnavailable) return null;
        Class<?> caps = capabilitiesClass();
        if (caps == null) return null;
        try {
            Field field = electricItemField;
            if (field == null) {
                field = caps.getField(ELECTRIC_ITEM_FIELD);
                electricItemField = field;
            }
            token = field.get(null);
            if (token != null) electricItemToken = token;
            return token;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            electricUnavailable = true;
            NTMDoors.LOGGER.warn("Could not resolve GregTech's electric item capability", ex);
            return null;
        }
    }

    @Nullable
    private static Class<?> containerInterface() {
        if (unavailable) return null;
        if (containerInterface != null) return containerInterface;
        try {
            containerInterface = Class.forName(CONTAINER_INTERFACE);
        } catch (ClassNotFoundException ex) {
            unavailable = true;
            NTMDoors.LOGGER.debug("GregTech is not installed; GT energy container disabled");
        }
        return containerInterface;
    }

    private static final class ContainerHandler implements InvocationHandler {
        private final TileEntityEnergyGate gate;

        ContainerHandler(TileEntityEnergyGate gate) {
            this.gate = gate;
        }

        @Override
        @Nullable
        public Object invoke(Object proxy, Method method, @Nullable Object[] args) {
            String name = method.getName();
            if (method.getDeclaringClass() == Object.class) {
                if ("equals".equals(name)) return proxy == (args == null ? null : args[0]);
                if ("hashCode".equals(name)) return System.identityHashCode(proxy);
                if ("toString".equals(name)) return "NTMDoorsEnergyGate[" + gate.getPos() + "]";
            }
            if ("acceptEnergyFromNetwork".equals(name) && args != null && args.length == 3) {
                return gate.gtAcceptEnergyFromNetwork(asLong(args[1]), asLong(args[2]));
            }
            if ("inputsEnergy".equals(name)) return gate.gtInputsEnergy();
            if ("outputsEnergy".equals(name)) return false;
            if ("changeEnergy".equals(name) || "addEnergy".equals(name)) {
                long delta = args != null && args.length == 1 ? asLong(args[0]) : 0L;
                return delta > 0L ? gate.gtAddEnergy(delta) : 0L;
            }
            if ("removeEnergy".equals(name)) return 0L;
            if ("getEnergyStored".equals(name)) return gate.getEnergyStored();
            if ("getEnergyCapacity".equals(name)) return gate.getEnergyCapacity();
            if ("getEnergyCanBeInserted".equals(name)) return gate.getEnergyInsertable();
            if ("getInputVoltage".equals(name)) return gate.getGtInputVoltage();
            if ("getInputAmperage".equals(name)) return 1L;
            if ("getOutputVoltage".equals(name) || "getOutputAmperage".equals(name)) return 0L;
            if ("getInputPerSec".equals(name) || "getOutputPerSec".equals(name)) return 0L;
            if ("isOneProbeHidden".equals(name)) return !EnergyConfig.enabled();

            NTMDoors.LOGGER.warn("Unhandled GregTech energy container method {} on Energy Gate",
                    name);
            Class<?> type = method.getReturnType();
            if (type == boolean.class) return false;
            if (type == int.class) return 0;
            if (type == long.class) return 0L;
            if (type == float.class) return 0.0F;
            if (type == double.class) return 0.0D;
            if (type == short.class) return (short) 0;
            if (type == byte.class) return (byte) 0;
            if (type == char.class) return '\0';
            return null;
        }

        private static long asLong(@Nullable Object value) {
            return value instanceof Number ? ((Number) value).longValue() : 0L;
        }
    }

    private GTEnergyCompat() {
    }
}
