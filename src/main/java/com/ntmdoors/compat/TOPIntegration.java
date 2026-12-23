// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.compat;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.armor.ShroudArmorEnergy;
import com.ntmdoors.block.BlockEnergyGate;
import com.ntmdoors.config.EnergyConfig;
import com.ntmdoors.energy.EnergyDevice;
import com.ntmdoors.energy.EnergyDevices;
import com.ntmdoors.tile.TileEntityArmorCage;
import com.ntmdoors.tile.TileEntityEnergyGate;

import mcjty.theoneprobe.api.IProbeConfig;
import mcjty.theoneprobe.api.IProbeConfigProvider;
import mcjty.theoneprobe.api.IProbeHitData;
import mcjty.theoneprobe.api.IProbeHitEntityData;
import mcjty.theoneprobe.api.IProbeInfo;
import mcjty.theoneprobe.api.IProbeInfoProvider;
import mcjty.theoneprobe.api.IProgressStyle;
import mcjty.theoneprobe.api.ITheOneProbe;
import mcjty.theoneprobe.api.NumberFormat;
import mcjty.theoneprobe.api.ProbeMode;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;

import java.util.function.Function;

import javax.annotation.Nullable;

/**
 * Optional The One Probe integration, registered through TOP's IMC callback from
 * CommonProxy.preInit. No class in this file is loaded unless TOP is present.
 *
 * <p>Shows an EU buffer bar for the Energy Gate (unless GregTech's own EU provider already shows
 * it), Emancipation Grills, Compact Cognitive Dampeners, and Armor Cages/Wall Mounts. Armor Cages
 * also list the energy bar of each Security Shroud piece mounted on their interior stand.</p>
 */
public final class TOPIntegration {

    private static final String PROVIDER_ID = "ntmdoors:energy";
    private static final int ENERGY_BAR_FILLED = 0xFF35C8FF;
    private static final int ENERGY_BAR_ALTERNATE = 0xFF2AA6D6;
    private static final int ENERGY_BAR_BORDER = 0xFF0A2433;

    /** IMC callback invoked by The One Probe. */
    public static final class GetTheOneProbe implements Function<ITheOneProbe, Void> {
        @Override
        public Void apply(@Nullable ITheOneProbe probe) {
            if (probe != null) {
                probe.registerProvider(new EnergyProvider());
                probe.registerProbeConfigProvider(new EnergyConfigProvider());
                NTMDoors.LOGGER.info("Registered The One Probe energy provider");
            }
            return null;
        }
    }

    private static final class EnergyProvider implements IProbeInfoProvider {

        @Override
        public String getID() {
            return PROVIDER_ID;
        }

        @Override
        public void addProbeInfo(ProbeMode mode, IProbeInfo info, EntityPlayer player,
                                 World world, IBlockState state, IProbeHitData data) {
            if (!EnergyConfig.enabled()) return;
            BlockPos pos = data.getPos();

            if (state.getBlock() instanceof BlockEnergyGate) {
                TileEntity te = world.getTileEntity(pos);
                if (!(te instanceof TileEntityEnergyGate)) return;
                // GregTech's TOP provider displays the same gate EU buffer from IEnergyContainer.
                if (Loader.isModLoaded("gregtech")) return;
                TileEntityEnergyGate gate = (TileEntityEnergyGate) te;
                addEnergyBar(info, gate.getEnergyStored(), gate.getEnergyCapacity(), null);
                return;
            }

            TileEntity core = EnergyDevices.findCore(world, pos);
            if (!(core instanceof EnergyDevice)) return;
            EnergyDevice device = (EnergyDevice) core;
            addEnergyBar(info, device.getStoredEnergy(), device.getEnergyCapacity(), null);
            if (core instanceof TileEntityArmorCage) {
                addStandArmorBars(info, (TileEntityArmorCage) core);
            }
        }
    }

    /** Suppresses TOP's generic RF bar on the Energy Gate so only the unified EU bar is shown. */
    private static final class EnergyConfigProvider implements IProbeConfigProvider {

        @Override
        public void getProbeConfig(IProbeConfig config, EntityPlayer player, World world,
                                   Entity entity, IProbeHitEntityData data) {
        }

        @Override
        public void getProbeConfig(IProbeConfig config, EntityPlayer player, World world,
                                   IBlockState state, IProbeHitData data) {
            if (state.getBlock() instanceof BlockEnergyGate) {
                config.setRFMode(0);
            }
        }
    }

    private static void addStandArmorBars(IProbeInfo info, TileEntityArmorCage cage) {
        addStandArmorBar(info, cage, EntityEquipmentSlot.HEAD, "Helmet");
        addStandArmorBar(info, cage, EntityEquipmentSlot.CHEST, "Chestplate");
        addStandArmorBar(info, cage, EntityEquipmentSlot.LEGS, "Leggings");
        addStandArmorBar(info, cage, EntityEquipmentSlot.FEET, "Boots");
    }

    private static void addStandArmorBar(IProbeInfo info, TileEntityArmorCage cage,
                                         EntityEquipmentSlot slot, String label) {
        ItemStack stack = cage.getStandArmor(slot);
        if (!ShroudArmorEnergy.isShroudPiece(stack)) return;
        addEnergyBar(info, ShroudArmorEnergy.getStored(stack),
                ShroudArmorEnergy.getCapacity(stack), label + ": ");
    }

    private static void addEnergyBar(IProbeInfo info, long stored, long capacity,
                                     @Nullable String prefix) {
        if (capacity <= 0L) return;
        long shownStored = Math.max(0L, Math.min(stored, capacity));
        IProgressStyle style = info.defaultProgressStyle()
                .filledColor(ENERGY_BAR_FILLED)
                .alternateFilledColor(ENERGY_BAR_ALTERNATE)
                .borderColor(ENERGY_BAR_BORDER)
                .numberFormat(NumberFormat.COMMAS)
                .suffix(" EU");
        if (prefix != null && !prefix.isEmpty()) style.prefix(prefix);
        info.progress(shownStored, capacity, style);
    }

    private TOPIntegration() {
    }
}
