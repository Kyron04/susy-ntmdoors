// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.util.ModSounds;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Extraction countdown loop. It uses the same repeating bell, half-volume level and linear
 * attenuation as the Keycard Programmer's backup progress sound, and stops when the server sends
 * the completion or cancellation packet.
 */
@SideOnly(Side.CLIENT)
public class ExtractionLoopSound extends MovingSound {

    /** Keeps the countdown at the backup loop's half of the 0.8 result-chime volume. */
    private static final float VOLUME = 0.4F;

    private boolean stopped;

    public ExtractionLoopSound(BlockPos pos) {
        super(ModSounds.SCANNER_BELL1, SoundCategory.BLOCKS);
        this.volume = VOLUME;
        this.pitch = 1F;
        this.repeat = true;
        this.repeatDelay = 0;
        this.attenuationType = ISound.AttenuationType.LINEAR;
        this.xPosF = pos.getX() + 0.5F;
        this.yPosF = pos.getY() + 0.5F;
        this.zPosF = pos.getZ() + 0.5F;
    }

    public void stop() {
        stopped = true;
    }

    @Override
    public void update() {
        if (stopped) donePlaying = true;
    }
}
