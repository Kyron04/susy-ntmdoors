// SPDX-License-Identifier: LGPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.armor.SecurityShroudLogic;
import com.ntmdoors.util.ModSounds;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side controller for the Cognitive Dampener.
 *
 * <p>The dampener's area is the chunk column it occupies. While a player is inside, the six
 * cognito-hazard effects are refreshed once per second with a ten-second duration, so they fade
 * after the player leaves. Creative and spectator players receive the warning and sound but no
 * effects. A full Security Shroud set bypasses the effects and plays the neural-protection
 * confirmation instead.</p>
 *
 * <p>Only the lowest-position dampener in a chunk runs the scan, so several dampeners in one
 * chunk cannot stack the effects or repeat the entry feedback.</p>
 */
public class TileEntityCognitiveDampener extends TileEntity implements ITickable {

    /** Once per second is enough for a persistent effect and keeps the packet rate low. */
    private static final int SCAN_INTERVAL = 20;
    /** Ten seconds: the effects linger for this long after leaving the chunk. */
    private static final int EFFECT_DURATION = 20 * 10;
    /**
     * Highest amplifier that survives the 1.12 effect NBT byte without becoming negative on load.
     * The displayed level is amplifier + 1.
     */
    private static final int MAX_EFFECT_AMPLIFIER = 127;
    /** One second after the impact before the Shroud confirmation chime. */
    private static final int GRANTED_SOUND_DELAY = 20;
    private static final float IMPACT_VOLUME = 1.0F;
    private static final float GRANTED_VOLUME = 0.8F;

    private int scanTicks;
    /** Players currently inside the chunk, used for entry feedback only. */
    private final Set<UUID> playersInside = new HashSet<>();
    /** Players waiting for the delayed Shroud confirmation chime. */
    private final Map<UUID, Integer> pendingGrantedSounds = new HashMap<>();

    @Override
    public void update() {
        if (world == null || world.isRemote) return;
        tickPendingSounds();
        if (++scanTicks < SCAN_INTERVAL) return;
        scanTicks = 0;
        if (!isChunkController()) return;
        scanPlayers();
    }

    /** The lowest-position dampener in a chunk owns the scan for that chunk. */
    private boolean isChunkController() {
        for (TileEntity tile : world.getChunk(pos).getTileEntityMap().values()) {
            if (!(tile instanceof TileEntityCognitiveDampener)) continue;
            if (tile.getPos().toLong() < pos.toLong()) return false;
        }
        return true;
    }

    private void scanPlayers() {
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        Set<UUID> present = new HashSet<>();

        for (EntityPlayer player : world.playerEntities) {
            if (!player.isEntityAlive() || player.isDead) continue;
            if (player.chunkCoordX != chunkX || player.chunkCoordZ != chunkZ) continue;

            UUID id = player.getUniqueID();
            present.add(id);
            if (playersInside.add(id)) onEnter(player);
            applyEffects(player);
        }

        playersInside.retainAll(present);
    }

    private void onEnter(EntityPlayer player) {
        if (SecurityShroudLogic.hasFullSet(player)) {
            sendMessage(player, "ntmdoors.msg.cognito_hazard_protected", TextFormatting.AQUA);
            playImpact(player);
            pendingGrantedSounds.put(player.getUniqueID(), GRANTED_SOUND_DELAY);
            return;
        }
        if (player.isCreative()) {
            sendMessage(player, "ntmdoors.msg.cognito_hazard_creative", TextFormatting.YELLOW);
            playImpact(player);
            return;
        }
        if (player.isSpectator()) {
            sendMessage(player, "ntmdoors.msg.cognito_hazard_spectator", TextFormatting.GRAY);
            playImpact(player);
            return;
        }
        sendMessage(player, "ntmdoors.msg.cognito_hazard", TextFormatting.RED);
        playImpact(player);
    }

    private void applyEffects(EntityPlayer player) {
        if (player.isCreative() || player.isSpectator()) return;
        if (SecurityShroudLogic.hasFullSet(player)) return;

        addEffect(player, MobEffects.BLINDNESS);
        addEffect(player, MobEffects.SLOWNESS);
        addEffect(player, MobEffects.MINING_FATIGUE);
        addEffect(player, MobEffects.NAUSEA);
        addEffect(player, MobEffects.WEAKNESS);
        addEffect(player, MobEffects.HUNGER);
    }

    private static void addEffect(EntityPlayer player, Potion potion) {
        player.addPotionEffect(new PotionEffect(potion, EFFECT_DURATION, MAX_EFFECT_AMPLIFIER,
                false, false));
    }

    private void playImpact(EntityPlayer player) {
        world.playSound(null, player.posX, player.posY, player.posZ,
                ModSounds.COGNITIVE_DAMPENER_IMPACT, SoundCategory.BLOCKS, IMPACT_VOLUME, 1.0F);
    }

    private void tickPendingSounds() {
        if (pendingGrantedSounds.isEmpty()) return;
        Iterator<Map.Entry<UUID, Integer>> iterator = pendingGrantedSounds.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            int ticks = entry.getValue() - 1;
            if (ticks > 0) {
                entry.setValue(ticks);
                continue;
            }
            iterator.remove();
            EntityPlayer player = world.getPlayerEntityByUUID(entry.getKey());
            if (player == null || !isInChunk(player)) continue;
            world.playSound(null, player.posX, player.posY, player.posZ,
                    ModSounds.SCANNER_BUTTON3, SoundCategory.PLAYERS, GRANTED_VOLUME, 1.2F);
        }
    }

    private boolean isInChunk(EntityPlayer player) {
        return player.chunkCoordX == (pos.getX() >> 4) && player.chunkCoordZ == (pos.getZ() >> 4);
    }

    private static void sendMessage(EntityPlayer player, String key, TextFormatting color) {
        TextComponentTranslation message = new TextComponentTranslation(key);
        message.getStyle().setColor(color);
        player.sendStatusMessage(message, true);
    }

    /** A facing change must not recreate the controller and replay every entry message. */
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }
}
