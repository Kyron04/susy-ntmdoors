// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.network;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.hlblocks.CycleHandler;
import com.ntmdoors.hlblocks.CycleMessage;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** Simple networking channel used by the keycard items. */
public final class ModNetwork {

    public static final SimpleNetworkWrapper INSTANCE =
            NetworkRegistry.INSTANCE.newSimpleChannel(NTMDoors.MODID + "_main");

    public static void register() {
        INSTANCE.registerMessage(MessageRelayKeyName.Handler.class, MessageRelayKeyName.class, 0, Side.SERVER);
        INSTANCE.registerMessage(MessageScannerCode.Handler.class, MessageScannerCode.class, 1, Side.SERVER);
        INSTANCE.registerMessage(MessageScannerCodeResult.Handler.class, MessageScannerCodeResult.class, 2,
                Side.CLIENT);
        INSTANCE.registerMessage(MessageScannerKey.Handler.class, MessageScannerKey.class, 3, Side.SERVER);
        INSTANCE.registerMessage(MessageProgrammerPage.Handler.class, MessageProgrammerPage.class, 4,
                Side.SERVER);
        INSTANCE.registerMessage(MessageScannerOption.Handler.class, MessageScannerOption.class, 5,
                Side.SERVER);
        INSTANCE.registerMessage(MessageDocumentsFolderPages.Handler.class,
                MessageDocumentsFolderPages.class, 6, Side.SERVER);
        INSTANCE.registerMessage(MessageSafeCode.Handler.class, MessageSafeCode.class, 7, Side.SERVER);
        INSTANCE.registerMessage(MessageSafeResult.Handler.class, MessageSafeResult.class, 8,
                Side.CLIENT);
        INSTANCE.registerMessage(MessageSafeOption.Handler.class, MessageSafeOption.class, 9,
                Side.SERVER);
        INSTANCE.registerMessage(MessageSafePage.Handler.class, MessageSafePage.class, 10,
                Side.SERVER);
        INSTANCE.registerMessage(MessageKeypadCode.Handler.class, MessageKeypadCode.class, 11,
                Side.SERVER);
        INSTANCE.registerMessage(MessageKeypadOption.Handler.class, MessageKeypadOption.class, 12,
                Side.SERVER);
        INSTANCE.registerMessage(MessageKeypadSecurityCode.Handler.class,
                MessageKeypadSecurityCode.class, 13, Side.SERVER);
        INSTANCE.registerMessage(MessageKeypadSecurityCodeResult.Handler.class,
                MessageKeypadSecurityCodeResult.class, 14, Side.CLIENT);
        INSTANCE.registerMessage(MessageGateOption.Handler.class, MessageGateOption.class, 15,
                Side.SERVER);
        INSTANCE.registerMessage(MessageSpeakerOption.Handler.class, MessageSpeakerOption.class, 16,
                Side.SERVER);
        INSTANCE.registerMessage(CycleHandler.class, CycleMessage.class, 17, Side.SERVER);
        INSTANCE.registerMessage(MessageSensorKey.Handler.class, MessageSensorKey.class, 18, Side.SERVER);
        INSTANCE.registerMessage(MessageSensorOption.Handler.class, MessageSensorOption.class, 19,
                Side.SERVER);
        INSTANCE.registerMessage(MessageSensorArea.Handler.class, MessageSensorArea.class, 20,
                Side.SERVER);
        INSTANCE.registerMessage(MessageMonitorAction.Handler.class, MessageMonitorAction.class, 21,
                Side.SERVER);
        INSTANCE.registerMessage(MessageMonitorState.Handler.class, MessageMonitorState.class, 22,
                Side.CLIENT);
        INSTANCE.registerMessage(MessageMonitorDevices.Handler.class, MessageMonitorDevices.class, 23,
                Side.CLIENT);
        INSTANCE.registerMessage(MessageTerminalBind.Handler.class, MessageTerminalBind.class, 24,
                Side.SERVER);
        INSTANCE.registerMessage(MessageMonitorDoorScanner.Handler.class,
                MessageMonitorDoorScanner.class, 25, Side.SERVER);
        INSTANCE.registerMessage(MessageMonitorDoorScannerResult.Handler.class,
                MessageMonitorDoorScannerResult.class, 26, Side.CLIENT);
        INSTANCE.registerMessage(MessageMonitorNetRequest.Handler.class,
                MessageMonitorNetRequest.class, 27, Side.SERVER);
        INSTANCE.registerMessage(MessageMonitorNets.Handler.class,
                MessageMonitorNets.class, 28, Side.CLIENT);
        INSTANCE.registerMessage(MessageMonitorKeyResult.Handler.class,
                MessageMonitorKeyResult.class, 29, Side.CLIENT);
        INSTANCE.registerMessage(MessageMonitorDisplay.Handler.class,
                MessageMonitorDisplay.class, 30, Side.SERVER);
        INSTANCE.registerMessage(MessageMonitorWallpaper.Handler.class,
                MessageMonitorWallpaper.class, 31, Side.SERVER);
        INSTANCE.registerMessage(MessageNotepadAction.Handler.class,
                MessageNotepadAction.class, 32, Side.SERVER);
        INSTANCE.registerMessage(MessageNotepadData.Handler.class,
                MessageNotepadData.class, 33, Side.CLIENT);
        INSTANCE.registerMessage(MessageMonitorBackupOpen.Handler.class,
                MessageMonitorBackupOpen.class, 34, Side.SERVER);
        INSTANCE.registerMessage(MessageWeaponsKeyMode.Handler.class,
                MessageWeaponsKeyMode.class, 35, Side.SERVER);
        INSTANCE.registerMessage(MessageSpatialDisrupterActivate.Handler.class,
                MessageSpatialDisrupterActivate.class, 36, Side.SERVER);
        INSTANCE.registerMessage(MessageRelayKeyType.Handler.class,
                MessageRelayKeyType.class, 37, Side.SERVER);
        INSTANCE.registerMessage(MessageBreakerPrompt.Handler.class,
                MessageBreakerPrompt.class, 38, Side.CLIENT);
        INSTANCE.registerMessage(MessageBreakerBreak.Handler.class,
                MessageBreakerBreak.class, 39, Side.SERVER);
        INSTANCE.registerMessage(MessageGrillKey.Handler.class,
                MessageGrillKey.class, 40, Side.SERVER);
        INSTANCE.registerMessage(MessageGrillAccess.Handler.class,
                MessageGrillAccess.class, 41, Side.SERVER);
        INSTANCE.registerMessage(MessageGrillAccessResult.Handler.class,
                MessageGrillAccessResult.class, 42, Side.CLIENT);
        INSTANCE.registerMessage(MessageGrillOption.Handler.class,
                MessageGrillOption.class, 43, Side.SERVER);
        INSTANCE.registerMessage(MessageGrillFilter.Handler.class,
                MessageGrillFilter.class, 44, Side.SERVER);
        INSTANCE.registerMessage(MessageGrillBindStart.Handler.class,
                MessageGrillBindStart.class, 45, Side.SERVER);
        INSTANCE.registerMessage(MessageGrillBindStartResult.Handler.class,
                MessageGrillBindStartResult.class, 46, Side.CLIENT);
        INSTANCE.registerMessage(MessageDampenerOpen.Handler.class,
                MessageDampenerOpen.class, 47, Side.CLIENT);
        INSTANCE.registerMessage(MessageDampenerKey.Handler.class,
                MessageDampenerKey.class, 48, Side.SERVER);
        INSTANCE.registerMessage(MessageDampenerOption.Handler.class,
                MessageDampenerOption.class, 49, Side.SERVER);
        INSTANCE.registerMessage(MessageDampenerArea.Handler.class,
                MessageDampenerArea.class, 50, Side.SERVER);
        INSTANCE.registerMessage(MessageStasisFade.Handler.class,
                MessageStasisFade.class, 51, Side.CLIENT);
        INSTANCE.registerMessage(MessageExtractionLoop.Handler.class,
                MessageExtractionLoop.class, 52, Side.CLIENT);
        INSTANCE.registerMessage(MessageTerminalBindAuth.Handler.class,
                MessageTerminalBindAuth.class, 53, Side.SERVER);
        INSTANCE.registerMessage(MessageTerminalBindPrompt.Handler.class,
                MessageTerminalBindPrompt.class, 54, Side.CLIENT);
        INSTANCE.registerMessage(MessageTerminalBindAuthResult.Handler.class,
                MessageTerminalBindAuthResult.class, 55, Side.CLIENT);
        INSTANCE.registerMessage(MessageSafetySignOpen.Handler.class,
                MessageSafetySignOpen.class, 56, Side.CLIENT);
        INSTANCE.registerMessage(MessageSafetySignText.Handler.class,
                MessageSafetySignText.class, 57, Side.SERVER);
    }

    private ModNetwork() {
    }
}
