// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.gui;

import com.ntmdoors.tile.TileEntityKeycardReverseEngineeringStation;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import java.util.function.Predicate;

/**
 * Container for the Keycard Reverse Engineering Station. The top machine slot takes the
 * Extraction Relay Key, the bottom slot takes a blank plain Relay Key, and the synthetic action
 * slots carry the Upload/Bind buttons and extracted-key row selection to the server.
 */
public class ContainerKeycardReverseEngineeringStation extends Container {

    public static final int GUI_WIDTH = 176;
    public static final int GUI_HEIGHT = 232;

    public static final int SLOT_EXTRACTION_KEY_X = 34;
    public static final int SLOT_EXTRACTION_KEY_Y = 34;
    public static final int SLOT_FRESH_RELAY_KEY_X = 34;
    public static final int SLOT_FRESH_RELAY_KEY_Y = 82;

    public static final int UPLOAD_BUTTON_X = 8;
    public static final int UPLOAD_BUTTON_Y = 53;
    public static final int UPLOAD_BUTTON_WIDTH = 68;
    public static final int UPLOAD_BUTTON_HEIGHT = 16;

    public static final int BIND_BUTTON_X = 8;
    public static final int BIND_BUTTON_Y = 101;
    public static final int BIND_BUTTON_WIDTH = 68;
    public static final int BIND_BUTTON_HEIGHT = 16;

    public static final int PLAYER_X = 8;
    public static final int PLAYER_Y = 148;
    public static final int HOTBAR_Y = 208;

    public static final int MACHINE_SLOT_COUNT = 2;
    public static final int PLAYER_SLOT_START = 2;
    public static final int PLAYER_SLOT_COUNT = 36;
    public static final int PLAYER_SLOT_END = PLAYER_SLOT_START + PLAYER_SLOT_COUNT;

    /** Fake slot ids used to send the Upload and Bind buttons to the server. */
    public static final int UPLOAD_ACTION_SLOT = -2;
    public static final int BIND_ACTION_SLOT = -3;
    /** Row selection ids occupy this base and below, staying clear of vanilla's -999 drop id. */
    public static final int ROW_ACTION_SLOT_BASE = -1000;

    private static final Predicate<ItemStack> EXTRACTION_ONLY =
            TileEntityKeycardReverseEngineeringStation::isExtractionKey;
    private static final Predicate<ItemStack> FRESH_RELAY_ONLY =
            TileEntityKeycardReverseEngineeringStation::isFreshRelayKey;

    private final TileEntityKeycardReverseEngineeringStation tile;

    public ContainerKeycardReverseEngineeringStation(InventoryPlayer playerInventory,
                                                     TileEntityKeycardReverseEngineeringStation tile) {
        this.tile = tile;

        addSlotToContainer(new SlotStation(tile,
                TileEntityKeycardReverseEngineeringStation.SLOT_EXTRACTION_KEY,
                SLOT_EXTRACTION_KEY_X, SLOT_EXTRACTION_KEY_Y, EXTRACTION_ONLY));
        addSlotToContainer(new SlotStation(tile,
                TileEntityKeycardReverseEngineeringStation.SLOT_FRESH_RELAY_KEY,
                SLOT_FRESH_RELAY_KEY_X, SLOT_FRESH_RELAY_KEY_Y, FRESH_RELAY_ONLY));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9,
                        PLAYER_X + col * 18, PLAYER_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInventory, col, PLAYER_X + col * 18, HOTBAR_Y));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tile.isUsableByPlayer(player);
    }

    public static int rowActionSlot(int row) {
        return ROW_ACTION_SLOT_BASE - row;
    }

    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickTypeIn, EntityPlayer player) {
        if (slotId == UPLOAD_ACTION_SLOT) {
            if (!player.world.isRemote) {
                tile.uploadExtractionKey();
                detectAndSendChanges();
            }
            // Returning the client's carried stack confirms the synthetic click without moving it.
            return player.inventory.getItemStack();
        }
        if (slotId == BIND_ACTION_SLOT) {
            if (!player.world.isRemote) {
                tile.bindSelectedKey();
                detectAndSendChanges();
            }
            return player.inventory.getItemStack();
        }
        if (slotId <= ROW_ACTION_SLOT_BASE) {
            if (!player.world.isRemote) {
                tile.selectKey(ROW_ACTION_SLOT_BASE - slotId);
                detectAndSendChanges();
            }
            return player.inventory.getItemStack();
        }
        return super.slotClick(slotId, dragType, clickTypeIn, player);
    }

    /** Shift-click: machine slots empty into the player inventory; player items fill their slot. */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;

        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();

        if (index >= 0 && index < MACHINE_SLOT_COUNT) {
            if (!mergeItemStack(stack, PLAYER_SLOT_START, PLAYER_SLOT_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (index >= PLAYER_SLOT_START && index < PLAYER_SLOT_END) {
            if (TileEntityKeycardReverseEngineeringStation.isExtractionKey(stack)) {
                if (!mergeItemStack(stack, 0, 1, false)) return ItemStack.EMPTY;
            } else if (TileEntityKeycardReverseEngineeringStation.isFreshRelayKey(stack)) {
                if (!mergeItemStack(stack, 1, 2, false)) return ItemStack.EMPTY;
            } else {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }

        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }

    /** A machine slot with a hard item-type whitelist and a one-item limit. */
    private static class SlotStation extends Slot {

        private final Predicate<ItemStack> allowed;

        SlotStation(IInventory inventory, int index, int x, int y, Predicate<ItemStack> allowed) {
            super(inventory, index, x, y);
            this.allowed = allowed;
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return !stack.isEmpty() && allowed.test(stack);
        }

        @Override
        public int getSlotStackLimit() {
            return 1;
        }
    }
}
