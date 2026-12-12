// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.door.DoorState;
import com.ntmdoors.tile.TileEntityDoorGeneric;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Repeating portal hum anchored to an open Shroud Gateway.
 *
 * <p>The hum is not a movement loop: it starts once the door reaches OPEN and keeps running until
 * the door begins closing. The sound manager removes it automatically when the door unloads or the
 * tile entity becomes invalid.</p>
 */
@SideOnly(Side.CLIENT)
public class ShroudGatewayHumSound extends MovingSound {

    private final TileEntityDoorGeneric door;

    public ShroudGatewayHumSound(TileEntityDoorGeneric door, SoundEvent sound, float volume) {
        super(sound, SoundCategory.BLOCKS);
        this.door = door;
        this.volume = volume;
        this.pitch = 1F;
        this.repeat = true;
        this.repeatDelay = 0;
        this.attenuationType = ISound.AttenuationType.LINEAR;
        updatePosition();
    }

    @Override
    public void update() {
        if (door == null || door.isInvalid() || !door.hasWorld()
                || door.isBreached() || door.getState() != DoorState.OPEN) {
            donePlaying = true;
            return;
        }
        updatePosition();
    }

    private void updatePosition() {
        if (door == null || !door.hasWorld()) return;
        xPosF = door.getPos().getX() + 0.5F;
        yPosF = door.getPos().getY() + 0.5F;
        zPosF = door.getPos().getZ() + 0.5F;
    }
}
