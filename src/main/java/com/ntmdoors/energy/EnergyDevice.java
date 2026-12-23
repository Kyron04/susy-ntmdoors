// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.energy;

/**
 * A device core that can receive wireless EU from an Energy Gate. Devices keep their own buffer,
 * so energy already delivered stays usable after the gate link is removed or the gate is broken.
 */
public interface EnergyDevice {

    /** Adds up to {@code maxReceive} EU from a linked gate and returns the amount accepted. */
    long receiveEnergyFromGate(long maxReceive, boolean simulate);

    long getStoredEnergy();

    long getEnergyCapacity();
}
