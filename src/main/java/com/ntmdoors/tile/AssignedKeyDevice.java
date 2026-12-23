// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.util.BiometricIds;
import com.ntmdoors.util.PrivateKeys;

import java.util.List;

/**
 * A device that holds assigned private keys and biometric IDs. The Extraction Relay Key copies
 * its private keys out, and the Creative Relay Key copies both lists without removing them.
 */
public interface AssignedKeyDevice {

    /** The private keys currently assigned to this device. */
    List<PrivateKeys.Key> getAssignedKeys();

    /** The biometric IDs currently assigned to this device, in the shared entry shape. */
    List<BiometricIds.Entry> getAssignedBiometricIds();
}
