// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.armor;

import com.ntmdoors.config.EnergyConfig;
import com.ntmdoors.config.SecurityShroudConfig;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * Per-piece Security Shroud energy buffers, draining rules and tooltip bar. Buffers live on each
 * item stack in the {@code ntmdoorsEnergy} NBT key, so they follow the armor into cages and survive
 * relogs. While the master energy config is disabled these methods are inert and all original
 * Shroud behavior applies unchanged.
 */
public final class ShroudArmorEnergy {

    public static final String NBT_ENERGY = "ntmdoorsEnergy";

    /** True when the stack is one of the configured Security Shroud armor pieces. */
    public static boolean isShroudPiece(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (SecurityShroudLogic.isConfiguredHelmet(stack)
                || SecurityShroudLogic.isConfiguredChestplate(stack)
                || SecurityShroudLogic.isConfiguredLeggings(stack)
                || SecurityShroudLogic.isConfiguredBoots(stack));
    }

    public static long getCapacity(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0L;
        if (SecurityShroudLogic.isConfiguredHelmet(stack)) {
            return EnergyConfig.shroudHelmetBuffer();
        }
        if (SecurityShroudLogic.isConfiguredChestplate(stack)) {
            return EnergyConfig.shroudChestplateBuffer();
        }
        if (SecurityShroudLogic.isConfiguredLeggings(stack)) {
            return EnergyConfig.shroudLeggingsBuffer();
        }
        if (SecurityShroudLogic.isConfiguredBoots(stack)) {
            return EnergyConfig.shroudBootsBuffer();
        }
        return 0L;
    }

    public static long getUsage(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0L;
        if (SecurityShroudLogic.isConfiguredHelmet(stack)) return EnergyConfig.shroudHelmetUsage();
        if (SecurityShroudLogic.isConfiguredChestplate(stack)) {
            return EnergyConfig.shroudChestplateUsage();
        }
        if (SecurityShroudLogic.isConfiguredLeggings(stack)) {
            return EnergyConfig.shroudLeggingsUsage();
        }
        if (SecurityShroudLogic.isConfiguredBoots(stack)) return EnergyConfig.shroudBootsUsage();
        return 0L;
    }

    public static long getStored(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0L;
        long raw = Math.max(0L, rawStored(stack));
        long capacity = getCapacity(stack);
        return capacity > 0L ? Math.min(raw, capacity) : raw;
    }

    private static long rawStored(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(NBT_ENERGY)) return 0L;
        return tag.getLong(NBT_ENERGY);
    }

    private static void setStored(ItemStack stack, long value) {
        if (stack == null || stack.isEmpty()) return;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setLong(NBT_ENERGY, Math.max(0L, value));
    }

    /**
     * True when the piece can power its abilities. With energy disabled every configured piece
     * works as before; with energy enabled the piece needs energy left in its buffer.
     */
    public static boolean hasEnergy(@Nullable ItemStack stack) {
        if (!EnergyConfig.enabled()) return true;
        return isShroudPiece(stack) && getStored(stack) > 0L;
    }

    /** Charges one armor piece up to its buffer limit. */
    public static long receive(@Nullable ItemStack stack, long maxReceive, boolean simulate) {
        if (!EnergyConfig.enabled() || stack == null || stack.isEmpty() || maxReceive <= 0L) {
            return 0L;
        }
        long capacity = getCapacity(stack);
        if (capacity <= 0L) return 0L;
        long stored = getStored(stack);
        long accepted = Math.min(maxReceive, Math.max(0L, capacity - stored));
        if (accepted > 0L && !simulate) setStored(stack, stored + accepted);
        return accepted;
    }

    /**
     * Spends up to {@code amount} EU. Any positive charge lets the ability run and the remainder
     * is drained to zero; once empty further attempts return false. Disabled energy always returns
     * true without touching NBT.
     */
    public static boolean consume(@Nullable ItemStack stack, long amount) {
        if (!EnergyConfig.enabled()) return true;
        if (!isShroudPiece(stack)) return false;
        long stored = getStored(stack);
        if (stored <= 0L) return false;
        long cost = Math.max(1L, amount);
        setStored(stack, Math.max(0L, stored - cost));
        return true;
    }

    /**
     * Server side: drains worn pieces for the abilities that are active this tick, then drains the
     * full set Unity effect from all four pieces. Chestplate only drains while Unity is active and
     * boots only drain when their fall protection actually triggers.
     */
    public static void tick(EntityLivingBase entity) {
        if (!EnergyConfig.enabled() || !SecurityShroudConfig.enabled()) return;
        if (entity == null || entity.world == null || entity.world.isRemote) return;

        ItemStack helmet = entity.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        if (SecurityShroudLogic.isConfiguredHelmet(helmet)
                && SecurityShroudConfig.hideNameTags() && getStored(helmet) > 0L) {
            consume(helmet, EnergyConfig.shroudHelmetUsage());
        }

        ItemStack leggings = entity.getItemStackFromSlot(EntityEquipmentSlot.LEGS);
        if (SecurityShroudLogic.isConfiguredLeggings(leggings)
                && SecurityShroudConfig.movementSpeedBonus() != 0.0F
                && getStored(leggings) > 0L) {
            consume(leggings, EnergyConfig.shroudLeggingsUsage());
        }

        if (!SecurityShroudConfig.unityEnabled()
                || (!SecurityShroudConfig.ignoreMotionSensors()
                && !SecurityShroudConfig.ignoreEmancipationGrills())) {
            return;
        }
        // hasFullSet rechecks that every piece still has energy after the individual drains.
        if (!SecurityShroudLogic.hasFullSet(entity)) return;
        drainUnityPiece(entity, EntityEquipmentSlot.HEAD);
        drainUnityPiece(entity, EntityEquipmentSlot.CHEST);
        drainUnityPiece(entity, EntityEquipmentSlot.LEGS);
        drainUnityPiece(entity, EntityEquipmentSlot.FEET);
    }

    private static void drainUnityPiece(EntityLivingBase entity, EntityEquipmentSlot slot) {
        ItemStack stack = SecurityShroudLogic.findConfiguredStack(entity, slot, true);
        if (stack != null) consume(stack, getUsage(stack));
    }

    /** Appends the tooltip energy amount while energy is enabled and the stack is Shroud armor. */
    public static void addTooltipLine(@Nullable ItemStack stack, @Nullable List<String> tooltip) {
        if (!EnergyConfig.enabled() || tooltip == null || !isShroudPiece(stack)) return;
        long capacity = getCapacity(stack);
        if (capacity <= 0L) return;
        long stored = getStored(stack);
        tooltip.add(TextFormatting.AQUA + "Energy: " + TextFormatting.WHITE
                + String.format(Locale.ROOT, "%,d", stored)
                + TextFormatting.GRAY + " / " + String.format(Locale.ROOT, "%,d", capacity)
                + " EU");
    }

    private ShroudArmorEnergy() {
    }
}
