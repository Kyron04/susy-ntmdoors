// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.util.PrivateKeys;

import java.util.List;

/** A device that holds assigned private keys which the Extraction Relay Key can copy out. */
public interface AssignedKeyDevice {

    /** The private keys currently assigned to this device. */
    List<PrivateKeys.Key> getAssignedKeys();
}
