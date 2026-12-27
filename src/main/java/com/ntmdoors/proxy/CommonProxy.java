// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.proxy;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.compat.ChiselIntegration;
import com.ntmdoors.concrete.ConcreteOreDict;
import com.ntmdoors.door.DoorDecl;
import com.ntmdoors.hlblocks.HLBlocksOreDict;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.gui.GuiHandler;
import com.ntmdoors.monitor.MonitorDevice;
import com.ntmdoors.monitor.NotepadDocument;
import com.ntmdoors.monitor.SecurityNetSummary;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.tile.TileEntityArmorCage;
import com.ntmdoors.tile.TileEntityArmorCagePart;
import com.ntmdoors.tile.TileEntityBarredFence;
import com.ntmdoors.tile.TileEntityChainLinkFence;
import com.ntmdoors.tile.TileEntityChainLinkFencePart;
import com.ntmdoors.tile.TileEntityDoorGeneric;
import com.ntmdoors.tile.TileEntityDoorKeypad;
import com.ntmdoors.tile.TileEntityDoorPart;
import com.ntmdoors.tile.TileEntityEnergyGate;
import com.ntmdoors.tile.TileEntityRazorWire;
import com.ntmdoors.tile.TileEntitySafetySign;
import com.ntmdoors.tile.TileEntityVentDeco;
import com.ntmdoors.tile.TileEntityBiometricSafe;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;
import com.ntmdoors.tile.TileEntityEmancipationGrill;
import com.ntmdoors.tile.TileEntityKeycardProgrammer;
import com.ntmdoors.tile.TileEntityKeycardReverseEngineeringStation;
import com.ntmdoors.tile.TileEntityKeycardScanner;
import com.ntmdoors.tile.TileEntityMonitorDesk;
import com.ntmdoors.tile.TileEntityMotionSensor;
import com.ntmdoors.tile.TileEntityRedstoneGate;
import com.ntmdoors.tile.TileEntitySafe;
import com.ntmdoors.tile.TileEntitySpeaker;
import com.ntmdoors.tile.TileEntitySpatialDisrupter;
import com.ntmdoors.tile.TileEntityThermiteCharge;
import com.ntmdoors.world.ModDimensions;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLInterModComms;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.util.List;
import java.util.UUID;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        ModDimensions.register();
        ModNetwork.register();
        registerTileEntity(TileEntityDoorGeneric.class, "door_core");
        registerTileEntity(TileEntityDoorPart.class, "door_part");
        registerTileEntity(TileEntityDoorKeypad.class, "door_keypad");
        registerTileEntity(TileEntityKeycardScanner.class, "keycard_scanner");
        registerTileEntity(TileEntityKeycardProgrammer.class, "keycard_programmer");
        registerTileEntity(TileEntitySafe.class, "safe");
        registerTileEntity(TileEntityBiometricSafe.class, "biometric_safe");
        registerTileEntity(TileEntityRedstoneGate.class, "redstone_gate");
        registerTileEntity(TileEntitySpeaker.class, "speaker");
        registerTileEntity(TileEntityCognitiveDampener.class, "cognitive_dampener");
        registerTileEntity(TileEntityMotionSensor.class, "motion_sensor");
        registerTileEntity(TileEntityMonitorDesk.class, "monitor_desk");
        registerTileEntity(TileEntitySpatialDisrupter.class, "spatial_disrupter");
        registerTileEntity(TileEntityThermiteCharge.class, "thermite_charge");
        registerTileEntity(TileEntityEmancipationGrill.class, "emancipation_grill");
        // Appended after the existing tile entities so saved registry data keeps its order.
        registerTileEntity(TileEntityCompactCognitiveDampener.class, "compact_cognitive_dampener");
        // The station tile entity follows every older entry for the same reason.
        registerTileEntity(TileEntityKeycardReverseEngineeringStation.class,
                "keycard_reverse_engineering_station");
        // The barred fence render anchor is appended after every existing tile entity.
        registerTileEntity(TileEntityBarredFence.class, "barred_fence");
        // The chain-link fence render anchor follows the barred fence anchor.
        registerTileEntity(TileEntityChainLinkFence.class, "chain_link_fence");
        // Non-core 3 by 3 fence cells follow every earlier tile entity so saved IDs stay put.
        registerTileEntity(TileEntityChainLinkFencePart.class, "chain_link_fence_part");
        // Decorative armor cage render anchor and part cells follow every earlier tile entity.
        registerTileEntity(TileEntityArmorCage.class, "armor_cage");
        registerTileEntity(TileEntityArmorCagePart.class, "armor_cage_part");
        // The Energy Gate tile entity is appended after every earlier entry for compatible IDs.
        registerTileEntity(TileEntityEnergyGate.class, "energy_gate");
        // The static deco vent render anchor is appended last so existing tile entity IDs stay put.
        registerTileEntity(TileEntityVentDeco.class, "vent_deco");
        // The razor wire render anchor follows the deco vent anchor.
        registerTileEntity(TileEntityRazorWire.class, "razor_wire");
        // Safety signs are appended last so every saved tile entity ID stays put.
        registerTileEntity(TileEntitySafetySign.class, "safety_sign");
        // The One Probe is optional; its callback class only loads when TOP processes this IMC.
        if (Loader.isModLoaded("theoneprobe")) {
            FMLInterModComms.sendFunctionMessage("theoneprobe", "getTheOneProbe",
                    "com.ntmdoors.compat.TOPIntegration$GetTheOneProbe");
        }
        // Read the OBJ group bounds used by moving collision boxes now, so the first collision
        // query on a door never has to touch the filesystem.
        for (DoorDecl d : DoorDecls.ALL) d.prepareGeometry();
    }

    private static void registerTileEntity(Class<? extends TileEntity> type, String name) {
        GameRegistry.registerTileEntity(type, new ResourceLocation(NTMDoors.MODID, name));
    }

    public void init(FMLInitializationEvent event) {
        NetworkRegistry.INSTANCE.registerGuiHandler(NTMDoors.INSTANCE, new GuiHandler());
        // Items are registered by now; expose the concrete and HL sets to recipes without Groovy.
        ConcreteOreDict.register();
        HLBlocksOreDict.register();
    }

    public void postInit(FMLPostInitializationEvent event) {
        // Chisel is a required dependency, but the guard keeps a dev run without it from loading
        // the API class before Forge reports the missing mod.
        if (Loader.isModLoaded("chisel")) {
            ChiselIntegration.postInit(event);
        }
    }

    /** Client only: open the Relay Key naming screen. The server never needs to know about it. */
    public void openRelayKeyNameGui(EnumHand hand) {
    }

    /** Client only: open the key-type picker for a held Undefined Relay Key. */
    public void openUndefinedRelayKeyGui(EnumHand hand) {
    }

    /** Client only: open the read-only private-key viewer for a held card. */
    public void openKeycardViewerGui(ItemStack stack) {
    }

    /** Client only: open the Breaker Relay Key confirmation screen. */
    public void openBreakerConfirm(BlockPos pos, String label) {
    }

    /** Client only: open the security code screen for a scanner bound to doors. */
    public void openScannerCodeGui(BlockPos pos) {
    }

    /** Client only: open the scanner console directly, used by the Creative Keycard. */
    public void openScannerKeysGui(BlockPos pos) {
    }

    /** Client only: open the Redstone Gate screen. */
    public void openRedstoneGateGui(BlockPos pos) {
    }

    /** Client only: open the keypad security-code screen. */
    public void openKeypadSecurityCodeGui(BlockPos pos) {
    }

    /** Client only: open the twenty-page editor for a held Documents Folder. */
    public void openDocumentsFolderGui(EnumHand hand) {
    }

    /** Client only: open the Code Safe keypad. */
    public void openSafeCodeGui(BlockPos pos) {
    }

    /** Client only: open the Biometric Safe card-read screen. */
    public void openSafeBiometricGui(BlockPos pos) {
    }

    /** Client only: open the Speaker toggle screen. */
    public void openSpeakerGui(BlockPos pos) {
    }

    /** Client only: open the Motion Sensor console. */
    public void openMotionSensorGui(BlockPos pos) {
    }

    /** Client only: open the safety sign editor with the server's template, lines and scale. */
    public void openSafetySignGui(BlockPos pos, SafetySignTemplate template, String[] lines,
                                  int textScale, int skinIndex) {
    }

    /** Client only: open the Cognitive Dampener console. */
    public void openCognitiveDampenerGui(BlockPos pos) {
    }

    /** Client only: open the Emancipation Grill console. */
    public void openEmancipationGrillGui(BlockPos pos) {
    }

    /** Client only: route a password result back into the open monitor terminal. */
    public void handleMonitorState(BlockPos pos, int result, boolean hasPassword,
                                   boolean passwordSkipped, int screenIndex) {
    }

    /** Client only: open the Terminal Relay Key binding password prompt. */
    public void openTerminalBindPasswordGui(BlockPos pos) {
    }

    /** Client only: deliver the password prompt result to the open binding password screen. */
    public void handleTerminalBindAuthResult(BlockPos pos, boolean accepted) {
    }

    /** Client only: route one Security net's device list into the open terminal. */
    public void handleMonitorDevices(BlockPos pos, int netId, String netName,
                                     String linkedKeyName, int eventMask,
                                     List<MonitorDevice> devices) {
    }

    /** Client only: route the shared notepad state into the open Notepad screen. */
    public void handleNotepadData(BlockPos pos, int focusId,
                                  List<NotepadDocument> documents, boolean darkMode) {
    }

    /** Client only: route the Security net landing rows into the open terminal. */
    public void handleMonitorNets(BlockPos pos, int createdNetId, List<SecurityNetSummary> nets) {
    }

    /** Client only: route a net key bind/unlink/rename result into the open terminal. */
    public void handleMonitorKeyResult(BlockPos pos, int netId, int result, String keyName) {
    }

    /** Client only: open the name prompt for a device being added to a Terminal Relay Key. */
    public void openDeviceNameGui(EnumHand hand, BlockPos pos, String defaultName, String typeName) {
    }

    /** Client only: open a confirmed linked device's screen from the Security list. */
    public void openLinkedDeviceGui(MonitorDevice device) {
    }

    /** Client only: route the scanner lookup for a clicked door back into the Security screen. */
    public void handleMonitorDoorScannerResult(BlockPos doorPos, BlockPos scannerPos, int result) {
    }

    /** Client only: show or hide the blue bound-area projection for one sensor. */
    public void toggleMotionSensorOverlay(BlockPos pos) {
    }

    /** Client only: show or hide the reddish-orange bound-area projection for one compact plate. */
    public void toggleCompactDampenerOverlay(BlockPos pos) {
    }

    /** Client only: open the Weapons Relay Key mode screen. */
    public void openWeaponsRelayKeyGui(EnumHand hand) {
    }

    /** Client only: open the Spatial Disrupter activation screen. */
    public void openSpatialDisrupterGui(BlockPos pos) {
    }

    /** Client only: start the black or white door fade. */
    public void startStasisFade(boolean white) {
    }

    /** Client only: reveal the destination after the teleport finishes. */
    public void revealStasisFade() {
    }

    /** Client only: start the repeating backup-progress loop for one extraction owner. */
    public void startExtractionLoop(UUID owner, BlockPos pos) {
    }

    /** Client only: stop the extraction loop for one extraction owner. */
    public void stopExtractionLoop(UUID owner) {
    }

    /** Client only: the custom black-and-streak sky used by the Stasis dimension. */
    public IRenderHandler getStasisSkyRenderer() {
        return null;
    }
}
