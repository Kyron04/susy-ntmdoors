// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.proxy;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.client.GuiDeviceName;
import com.ntmdoors.client.GuiBreakerConfirm;
import com.ntmdoors.client.GuiDocumentsFolder;
import com.ntmdoors.client.GuiEmancipationGrill;
import com.ntmdoors.client.GuiKeycardViewer;
import com.ntmdoors.client.GuiKeypadSecurityCode;
import com.ntmdoors.client.GuiCognitiveDampener;
import com.ntmdoors.client.GuiMonitor;
import com.ntmdoors.client.GuiMotionSensor;
import com.ntmdoors.client.GuiNotepad;
import com.ntmdoors.client.GuiRedstoneGate;
import com.ntmdoors.client.GuiSpatialDisrupter;
import com.ntmdoors.client.GuiWeaponsRelayKey;
import com.ntmdoors.network.MessageMonitorState;
import com.ntmdoors.client.CompactDampenerOverlay;
import com.ntmdoors.client.MotionSensorOverlay;
import com.ntmdoors.client.RenderCompactCognitiveDampenerArea;
import com.ntmdoors.client.RenderMotionSensorArea;
import com.ntmdoors.client.GuiRelayKeyName;
import com.ntmdoors.client.GuiSafetySign;
import com.ntmdoors.client.GuiSafeBiometric;
import com.ntmdoors.client.GuiSafeCode;
import com.ntmdoors.client.GuiScannerCode;
import com.ntmdoors.client.GuiScannerKeys;
import com.ntmdoors.client.GuiSpeaker;
import com.ntmdoors.client.GuiTerminalBindingPassword;
import com.ntmdoors.client.GuiUndefinedRelayKey;
import com.ntmdoors.client.KeyframeAnimation;
import com.ntmdoors.client.ObjModel;
import com.ntmdoors.client.GuiStasisFade;
import com.ntmdoors.client.StasisSkyRenderer;
import com.ntmdoors.block.BlockBarredFence;
import com.ntmdoors.block.BlockChainLinkFence;
import com.ntmdoors.block.BlockChainLinkFence2x2;
import com.ntmdoors.block.BlockChainLinkFence3x3;
import com.ntmdoors.block.BlockChainLinkFenceWide;
import com.ntmdoors.block.BlockChainLinkFenceWideCorner;
import com.ntmdoors.client.RenderArmorCage;
import com.ntmdoors.client.RenderArmorCageItem;
import com.ntmdoors.client.RenderBarredFence;
import com.ntmdoors.client.RenderBarredFenceItem;
import com.ntmdoors.client.RenderChainLinkFence;
import com.ntmdoors.client.RenderChainLinkFenceItem;
import com.ntmdoors.client.RenderDoor;
import com.ntmdoors.client.RenderDoorItem;
import com.ntmdoors.client.RenderDoorKeypad;
import com.ntmdoors.client.RenderRazorWire;
import com.ntmdoors.client.RenderRazorWireItem;
import com.ntmdoors.client.RenderSafetySign;
import com.ntmdoors.client.SignBodyFont;
import com.ntmdoors.client.RenderVentDeco;
import com.ntmdoors.client.RenderVentDecoItem;
import com.ntmdoors.client.ExtractionLoopSound;
import com.ntmdoors.client.RenderEmancipationField;
import com.ntmdoors.client.RenderKeycardProgrammer;
import com.ntmdoors.client.RenderKeycardReverseEngineeringStation;
import com.ntmdoors.client.RenderKeycardScanner;
import com.ntmdoors.client.RenderMonitorDesk;
import com.ntmdoors.door.DoorDecl;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.door.ObjBounds;
import com.ntmdoors.item.ItemDocumentsFolder;
import com.ntmdoors.item.ItemUndefinedRelayKey;
import com.ntmdoors.monitor.MonitorDevice;
import com.ntmdoors.monitor.NotepadDocument;
import com.ntmdoors.monitor.SecurityNetSummary;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.tile.TileEntityArmorCage;
import com.ntmdoors.tile.TileEntityBarredFence;
import com.ntmdoors.tile.TileEntityChainLinkFence;
import com.ntmdoors.tile.TileEntityDoorGeneric;
import com.ntmdoors.tile.TileEntityDoorKeypad;
import com.ntmdoors.tile.TileEntityEmancipationGrill;
import com.ntmdoors.tile.TileEntityKeycardProgrammer;
import com.ntmdoors.tile.TileEntityKeycardReverseEngineeringStation;
import com.ntmdoors.tile.TileEntityKeycardScanner;
import com.ntmdoors.tile.TileEntityMonitorDesk;
import com.ntmdoors.tile.TileEntityMotionSensor;
import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;
import com.ntmdoors.tile.TileEntityRazorWire;
import com.ntmdoors.tile.TileEntitySafetySign;
import com.ntmdoors.tile.TileEntityVentDeco;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ClientProxy extends CommonProxy {

    private final StasisSkyRenderer stasisSkyRenderer = new StasisSkyRenderer();
    private final Map<UUID, ExtractionLoopSound> extractionLoops = new HashMap<>();

    @Override
    public IRenderHandler getStasisSkyRenderer() {
        return stasisSkyRenderer;
    }

    @Override
    public void startStasisFade(boolean white) {
        GuiStasisFade.markPending();
        Minecraft.getMinecraft().addScheduledTask(() -> GuiStasisFade.start(white));
    }

    @Override
    public void revealStasisFade() {
        Minecraft.getMinecraft().addScheduledTask(GuiStasisFade::reveal);
    }

    @Override
    public void startExtractionLoop(UUID owner, BlockPos pos) {
        if (owner == null || pos == null) return;
        Minecraft.getMinecraft().addScheduledTask(() -> {
            stopExtractionLoopNow(owner);
            SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();
            if (handler == null) return;
            ExtractionLoopSound loop = new ExtractionLoopSound(pos);
            extractionLoops.put(owner, loop);
            handler.playSound(loop);
        });
    }

    @Override
    public void stopExtractionLoop(UUID owner) {
        if (owner == null) return;
        Minecraft.getMinecraft().addScheduledTask(() -> stopExtractionLoopNow(owner));
    }

    private void stopExtractionLoopNow(UUID owner) {
        ExtractionLoopSound loop = extractionLoops.remove(owner);
        if (loop == null) return;
        loop.stop();
        SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();
        if (handler != null) handler.stopSound(loop);
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityDoorGeneric.class, new RenderDoor());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityDoorKeypad.class, new RenderDoorKeypad());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityKeycardScanner.class, new RenderKeycardScanner());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityKeycardProgrammer.class, new RenderKeycardProgrammer());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityKeycardReverseEngineeringStation.class,
                new RenderKeycardReverseEngineeringStation());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityMotionSensor.class, new RenderMotionSensorArea());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCompactCognitiveDampener.class,
                new RenderCompactCognitiveDampenerArea());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityMonitorDesk.class, new RenderMonitorDesk());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityEmancipationGrill.class,
                new RenderEmancipationField());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityBarredFence.class,
                new RenderBarredFence());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityChainLinkFence.class,
                new RenderChainLinkFence());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityArmorCage.class,
                new RenderArmorCage());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityVentDeco.class,
                new RenderVentDeco());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityRazorWire.class,
                new RenderRazorWire());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntitySafetySign.class,
                new RenderSafetySign());
    }

    @Override
    public void openRelayKeyNameGui(EnumHand hand) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiRelayKeyName(hand));
    }

    @Override
    public void openUndefinedRelayKeyGui(EnumHand hand) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;
        ItemStack stack = mc.player.getHeldItem(hand);
        if (stack.getItem() instanceof ItemUndefinedRelayKey) {
            mc.displayGuiScreen(new GuiUndefinedRelayKey(hand));
        }
    }

    @Override
    public void openKeycardViewerGui(ItemStack stack) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiKeycardViewer(stack));
    }

    @Override
    public void openBreakerConfirm(BlockPos pos, String label) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> mc.displayGuiScreen(new GuiBreakerConfirm(pos, label)));
    }

    @Override
    public void openScannerCodeGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiScannerCode(pos));
    }

    @Override
    public void openScannerKeysGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiScannerKeys(pos));
    }

    @Override
    public void openRedstoneGateGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiRedstoneGate(pos));
    }

    @Override
    public void openKeypadSecurityCodeGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiKeypadSecurityCode(pos));
    }

    @Override
    public void openDocumentsFolderGui(EnumHand hand) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;
        ItemStack stack = mc.player.getHeldItem(hand);
        if (stack.getItem() instanceof ItemDocumentsFolder) {
            mc.displayGuiScreen(new GuiDocumentsFolder(hand, stack));
        }
    }

    @Override
    public void openSafeCodeGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiSafeCode(pos));
    }

    @Override
    public void openSafeBiometricGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiSafeBiometric(pos));
    }

    @Override
    public void openSpeakerGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiSpeaker(pos));
    }

    @Override
    public void openMotionSensorGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiMotionSensor(pos));
    }

    @Override
    public void openSafetySignGui(BlockPos pos, SafetySignTemplate template, String[] lines,
                                  int textScale, int skinIndex) {
        if (pos == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            // Holding right-click can resend the open packet; keep the screen the player is using.
            if (mc.currentScreen instanceof GuiSafetySign
                    && ((GuiSafetySign) mc.currentScreen).isFor(pos)) {
                return;
            }
            mc.displayGuiScreen(new GuiSafetySign(pos, template, lines, textScale, skinIndex));
        });
    }

    @Override
    public void openCognitiveDampenerGui(BlockPos pos) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            // The server can resend the open packet while the player holds right-click. Reopening
            // the screen resets the mouse to the centre, so keep the existing screen for this
            // dampener. Scheduling also keeps screen changes on the client thread.
            if (mc.currentScreen instanceof GuiCognitiveDampener
                    && ((GuiCognitiveDampener) mc.currentScreen).isFor(pos)) {
                return;
            }
            mc.displayGuiScreen(new GuiCognitiveDampener(pos));
        });
    }

    @Override
    public void openEmancipationGrillGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiEmancipationGrill(pos));
    }

    private void openMonitorGui(BlockPos pos, boolean hasPassword, boolean passwordSkipped,
                                int screenIndex) {
        Minecraft.getMinecraft().displayGuiScreen(
                new GuiMonitor(pos, hasPassword, passwordSkipped, screenIndex));
    }

    @Override
    public void handleMonitorState(BlockPos pos, int result, boolean hasPassword,
                                   boolean passwordSkipped, int screenIndex) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (result == MessageMonitorState.OPEN) {
                openMonitorGui(pos, hasPassword, passwordSkipped, screenIndex);
            } else if (mc.currentScreen instanceof GuiMonitor) {
                ((GuiMonitor) mc.currentScreen).handleServerResult(result, hasPassword);
            }
        });
    }

    @Override
    public void openTerminalBindPasswordGui(BlockPos pos) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> mc.displayGuiScreen(new GuiTerminalBindingPassword(pos)));
    }

    @Override
    public void handleTerminalBindAuthResult(BlockPos pos, boolean accepted) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.currentScreen instanceof GuiTerminalBindingPassword) {
                ((GuiTerminalBindingPassword) mc.currentScreen).handleResult(pos, accepted);
            }
        });
    }

    @Override
    public void handleMonitorDevices(BlockPos pos, int netId, String netName,
                                     String linkedKeyName, int eventMask,
                                     List<MonitorDevice> devices) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.currentScreen instanceof GuiMonitor) {
                ((GuiMonitor) mc.currentScreen).handleDevices(
                        pos, netId, netName, linkedKeyName, eventMask, devices);
            }
        });
    }

    @Override
    public void handleNotepadData(BlockPos pos, int focusId,
                                  List<NotepadDocument> documents, boolean darkMode) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.currentScreen instanceof GuiNotepad) {
                ((GuiNotepad) mc.currentScreen).handleData(pos, focusId, documents, darkMode);
            }
        });
    }

    @Override
    public void handleMonitorNets(BlockPos pos, int createdNetId, List<SecurityNetSummary> nets) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.currentScreen instanceof GuiMonitor) {
                ((GuiMonitor) mc.currentScreen).handleNets(pos, createdNetId, nets);
            }
        });
    }

    @Override
    public void handleMonitorKeyResult(BlockPos pos, int netId, int result, String keyName) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.currentScreen instanceof GuiMonitor) {
                ((GuiMonitor) mc.currentScreen).handleKeyResult(pos, netId, result, keyName);
            }
        });
    }

    @Override
    public void openDeviceNameGui(EnumHand hand, BlockPos pos, String defaultName, String typeName) {
        Minecraft.getMinecraft().displayGuiScreen(
                new GuiDeviceName(hand, pos, defaultName, typeName));
    }

    @Override
    public void openLinkedDeviceGui(MonitorDevice device) {
        if (device == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        switch (device.type) {
            case KEYPAD:
                mc.displayGuiScreen(new GuiKeypadSecurityCode(device.pos));
                break;
            case SCANNER:
                mc.displayGuiScreen(new GuiScannerCode(device.pos));
                break;
            case MOTION_SENSOR:
                mc.displayGuiScreen(new GuiMotionSensor(device.pos));
                break;
            case REDSTONE_GATE:
                mc.displayGuiScreen(new GuiRedstoneGate(device.pos));
                break;
            case SPEAKER:
                mc.displayGuiScreen(new GuiSpeaker(device.pos));
                break;
            case EMANCIPATION_GRILL:
                mc.displayGuiScreen(new GuiEmancipationGrill(device.pos));
                break;
            default:
                break;
        }
    }

    @Override
    public void handleMonitorDoorScannerResult(BlockPos doorPos, BlockPos scannerPos, int result) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (mc.currentScreen instanceof GuiMonitor) {
                ((GuiMonitor) mc.currentScreen).handleDoorScanner(doorPos, scannerPos, result);
            }
        });
    }

    @Override
    public void toggleMotionSensorOverlay(BlockPos pos) {
        MotionSensorOverlay.toggle(pos);
    }

    @Override
    public void toggleCompactDampenerOverlay(BlockPos pos) {
        CompactDampenerOverlay.toggle(pos);
    }

    @Override
    public void openWeaponsRelayKeyGui(EnumHand hand) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiWeaponsRelayKey(hand));
    }

    @Override
    public void openSpatialDisrupterGui(BlockPos pos) {
        Minecraft.getMinecraft().displayGuiScreen(new GuiSpatialDisrupter(pos));
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        // drop cached models / display lists whenever resources reload (F3+T)
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager())
                .registerReloadListener(resourceManager -> {
                    ObjModel.clear();
                    KeyframeAnimation.clear();
                    ObjBounds.clear();
                    RenderDoorItem.clearCache();
                    RenderBarredFenceItem.clearCache();
                    RenderChainLinkFenceItem.clearCache();
                    RenderVentDecoItem.clearCache();
                    RenderRazorWireItem.clearCache();
                    RenderArmorCageItem.clearCache();
                    RenderArmorCage.clearAnimationCache();
                    SignBodyFont.clear();
                    logMissingAssets(resourceManager);
                });
        logMissingAssets(Minecraft.getMinecraft().getResourceManager());
    }

    /** Prints the exact resource paths that are absent, instead of leaving only a purple/black texture in game. */
    private static void logMissingAssets(IResourceManager resources) {
        for (DoorDecl d : DoorDecls.ALL) {
            String owner = "door '" + d.name + "'";
            check(resources, d.model, "model", owner);
            check(resources, d.texture, "texture", owner);
            check(resources, d.keyframeAnim, "keyframe animation", owner);
            for (ResourceLocation partTexture : d.partTextures.values()) {
                check(resources, partTexture, "part texture", owner);
            }
            for (ResourceLocation openPartTexture : d.openPartTextures.values()) {
                check(resources, openPartTexture, "open part texture", owner);
            }
            for (List<ResourceLocation> skins : d.partSkins.values()) {
                for (ResourceLocation skin : skins) check(resources, skin, "part skin", owner);
            }
            for (ResourceLocation skin : d.skins) check(resources, skin, "skin", owner);
        }
        check(resources, RenderDoorKeypad.MODEL, "model", "the keypad");
        check(resources, RenderDoorKeypad.TEX_KEYPAD, "texture", "the keypad");
        check(resources, RenderDoorKeypad.TEX_SUCCESS, "texture", "the keypad");
        check(resources, RenderDoorKeypad.TEX_ERROR, "texture", "the keypad");
        check(resources, RenderKeycardScanner.MODEL, "model", "the keycard scanner");
        check(resources, RenderKeycardScanner.TEXTURE, "texture", "the keycard scanner");
        check(resources, RenderKeycardProgrammer.MODEL, "model", "the keycard programmer");
        check(resources, RenderKeycardProgrammer.TEXTURE, "texture", "the keycard programmer");
        check(resources, RenderKeycardReverseEngineeringStation.MODEL, "model",
                "the keycard reverse engineering station");
        check(resources, RenderKeycardReverseEngineeringStation.TEXTURE, "texture",
                "the keycard reverse engineering station");
        for (BlockBarredFence.Kind kind : BlockBarredFence.Kind.values()) {
            check(resources, kind.model, "model", "the barred fences");
        }
        check(resources, RenderBarredFence.TEXTURE, "texture", "the barred fences");
        for (BlockChainLinkFence.Kind kind : BlockChainLinkFence.Kind.values()) {
            check(resources, kind.model, "model", "the chain-link fences");
        }
        check(resources, RenderChainLinkFence.TEXTURE, "texture", "the chain-link fences");
        for (BlockChainLinkFenceWide.Kind kind : BlockChainLinkFenceWide.Kind.values()) {
            check(resources, kind.model, "model", "the wide chain-link fences");
        }
        for (BlockChainLinkFence2x2.Kind kind : BlockChainLinkFence2x2.Kind.values()) {
            check(resources, kind.model, "model", "the 2x2 chain-link fences");
        }
        for (BlockChainLinkFenceWideCorner.Kind kind : BlockChainLinkFenceWideCorner.Kind.values()) {
            check(resources, kind.model, "model", "the 1 by 2 corner chain-link fences");
        }
        for (BlockChainLinkFence3x3.Kind kind : BlockChainLinkFence3x3.Kind.values()) {
            check(resources, kind.model, "model", "the 3-tall chain-link fences");
        }
        check(resources, RenderArmorCage.CAGE_MODEL, "model", "the armor cage");
        check(resources, RenderArmorCage.WALL_CAGE_MODEL, "model", "the armor cage wall mount");
        check(resources, RenderArmorCage.RAMP_MODEL, "model", "the armor cage ramp");
        for (ResourceLocation texture : RenderArmorCage.TEXTURES) {
            check(resources, texture, "texture", "the armor cage");
        }
        check(resources, RenderVentDeco.MODEL, "model", "the deco vent");
        check(resources, RenderVentDeco.TEX_FRAME, "texture", "the deco vent");
        check(resources, RenderVentDeco.TEX_GRILLE, "texture", "the deco vent");
        check(resources, RenderRazorWire.MODEL, "model", "the razor wire");
        check(resources, RenderRazorWire.TEX_DARK, "texture", "the razor wire");
        check(resources, RenderRazorWire.TEX_STEEL, "texture", "the razor wire");
        check(resources, RenderSafetySign.MODEL, "model", "the safety signs");
        check(resources, RenderSafetySign.POST_TEXTURE, "texture", "the safety signs");
        check(resources, RenderSafetySign.BACK_FULL_TEXTURE, "texture", "the safety signs");
        check(resources, RenderSafetySign.BACK_PLAQUE_TEXTURE, "texture", "the safety signs");
        for (SafetySignTemplate template : SafetySignTemplate.values()) {
            for (int skin = 0; skin < template.getSkinCount(); skin++) {
                check(resources, RenderSafetySign.faceTexture(template, skin), "texture",
                        "the safety signs");
            }
        }
        check(resources, SignBodyFont.TEXTURE, "texture", "the safety sign body font");
        check(resources, SignBodyFont.METRICS, "metrics", "the safety sign body font");
    }

    private static void check(IResourceManager resources, @Nullable ResourceLocation location, String kind, String owner) {
        if (location == null || exists(resources, location)) return;
        NTMDoors.LOGGER.warn("Missing {} for {}: {}", kind, owner, location);
    }

    private static boolean exists(IResourceManager resources, ResourceLocation location) {
        try {
            resources.getResource(location).getInputStream().close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
