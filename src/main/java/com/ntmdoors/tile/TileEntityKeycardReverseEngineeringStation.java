// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.item.ItemExtractionRelayKey;
import com.ntmdoors.registry.ModContent;
import com.ntmdoors.util.ModSounds;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Keycard Reverse Engineering Station. The station owns two slots and a persistent list of
 * extracted private keys.
 *
 * <ul>
 *     <li>slot 0: an Extraction Relay Key whose stored private keys can be uploaded</li>
 *     <li>slot 1: a blank plain Relay Key that receives the selected uploaded key on Bind</li>
 * </ul>
 *
 * <p>Upload copies keys from the Extraction Relay Key into the station's list without clearing
 * them from the key. Bind writes the selected key onto the fresh Relay Key using the name
 * {@code Engineered <original name>} and the original serial, so the resulting key is clearly
 * marked as engineered while still authorizing the same devices.</p>
 */
public class TileEntityKeycardReverseEngineeringStation extends TileEntitySynced
        implements IInventory {

    public static final int SLOT_COUNT = 2;
    public static final int SLOT_EXTRACTION_KEY = 0;
    public static final int SLOT_FRESH_RELAY_KEY = 1;

    public static final String ENGINEERED_PREFIX = "Engineered ";
    private static final float SOUND_VOLUME = 0.8F;

    public enum UploadFailure {
        NONE,
        EMPTY,
        INVALID_KEY,
        NO_KEYS,
        ALREADY_UPLOADED
    }

    public enum BindFailure {
        NONE,
        EMPTY_KEY,
        INVALID_KEY,
        KEY_NOT_FRESH,
        NO_SELECTION
    }

    private final ItemStack[] slots = new ItemStack[SLOT_COUNT];
    private final List<PrivateKeys.Key> extractedKeys = new ArrayList<>();
    private String selectedSerial = "";

    public TileEntityKeycardReverseEngineeringStation() {
        Arrays.fill(slots, ItemStack.EMPTY);
    }

    // ------------------------------------------------------------ inventory

    @Override
    public int getSizeInventory() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : slots) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return index >= 0 && index < SLOT_COUNT ? slots[index] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        if (index < 0 || index >= SLOT_COUNT) return ItemStack.EMPTY;
        ItemStack stack = slots[index];
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack taken = stack.splitStack(count);
        if (stack.isEmpty()) slots[index] = ItemStack.EMPTY;
        markDirty();
        return taken;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        if (index < 0 || index >= SLOT_COUNT) return ItemStack.EMPTY;
        ItemStack stack = slots[index];
        slots[index] = ItemStack.EMPTY;
        if (!stack.isEmpty()) markDirty();
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index < 0 || index >= SLOT_COUNT) return;
        slots[index] = stack == null ? ItemStack.EMPTY : stack;
        if (!slots[index].isEmpty() && slots[index].getCount() > getInventoryStackLimit()) {
            slots[index].setCount(getInventoryStackLimit());
        }
        markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        if (world == null || world.getTileEntity(pos) != this) return false;
        return player.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
                <= 64D;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        if (index == SLOT_EXTRACTION_KEY) return isExtractionKey(stack);
        if (index == SLOT_FRESH_RELAY_KEY) return isFreshRelayKey(stack);
        return false;
    }

    @Override
    public int getField(int id) {
        return 0;
    }

    @Override
    public void setField(int id, int value) {
    }

    @Override
    public int getFieldCount() {
        return 0;
    }

    @Override
    public void clear() {
        Arrays.fill(slots, ItemStack.EMPTY);
        markDirty();
    }

    @Override
    public String getName() {
        return "container.ntmdoors.keycard_reverse_engineering_station";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TextComponentTranslation(getName());
    }

    // ------------------------------------------------------------ item rules

    public static boolean isExtractionKey(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ItemExtractionRelayKey;
    }

    public static boolean isPlainRelayKey(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == ModContent.RELAY_KEY;
    }

    public static boolean isFreshRelayKey(ItemStack stack) {
        return isPlainRelayKey(stack) && PrivateKeys.isBlank(stack);
    }

    /** Builds the bound key name while keeping the original serial untouched. */
    public static String engineeredName(String original) {
        if (original == null || original.isEmpty()) return "Engineered";
        if (original.startsWith(ENGINEERED_PREFIX)) {
            return original.length() > PrivateKeys.NAME_LENGTH
                    ? original.substring(0, PrivateKeys.NAME_LENGTH) : original;
        }
        int room = PrivateKeys.NAME_LENGTH - ENGINEERED_PREFIX.length();
        String tail = original.length() > room ? original.substring(0, room) : original;
        return ENGINEERED_PREFIX + tail;
    }

    // ------------------------------------------------------------ uploaded keys

    public List<PrivateKeys.Key> getExtractedKeys() {
        return Collections.unmodifiableList(extractedKeys);
    }

    public String getSelectedSerial() {
        return selectedSerial;
    }

    @Nullable
    public PrivateKeys.Key getSelectedKey() {
        if (selectedSerial.isEmpty()) return null;
        for (PrivateKeys.Key key : extractedKeys) {
            if (key.serial.equals(selectedSerial)) return key;
        }
        return null;
    }

    private boolean hasExtractedSerial(String serial) {
        for (PrivateKeys.Key key : extractedKeys) {
            if (key.serial.equals(serial)) return true;
        }
        return false;
    }

    /** Checks the top slot without changing anything. */
    public UploadFailure getUploadFailure() {
        ItemStack stack = slots[SLOT_EXTRACTION_KEY];
        if (stack.isEmpty()) return UploadFailure.EMPTY;
        if (!isExtractionKey(stack)) return UploadFailure.INVALID_KEY;
        List<PrivateKeys.Key> keys = PrivateKeys.get(stack);
        if (keys.isEmpty()) return UploadFailure.NO_KEYS;
        for (PrivateKeys.Key key : keys) {
            if (!hasExtractedSerial(key.serial)) return UploadFailure.NONE;
        }
        return UploadFailure.ALREADY_UPLOADED;
    }

    /** Server side: copies the Extraction Relay Key's private keys into the station list. */
    public boolean uploadExtractionKey() {
        if (world == null || world.isRemote) return false;
        if (getUploadFailure() != UploadFailure.NONE) return false;

        ItemStack stack = slots[SLOT_EXTRACTION_KEY];
        boolean changed = false;
        String firstAdded = null;
        for (PrivateKeys.Key key : PrivateKeys.get(stack)) {
            if (hasExtractedSerial(key.serial)) continue;
            extractedKeys.add(new PrivateKeys.Key(key.name, key.serial));
            if (firstAdded == null) firstAdded = key.serial;
            changed = true;
        }
        if (!changed) return false;

        if (getSelectedKey() == null) selectedSerial = firstAdded == null ? "" : firstAdded;
        markDirty();
        world.playSound(null, pos, ModSounds.SCANNER_BUTTON3, SoundCategory.BLOCKS,
                SOUND_VOLUME, 1F);
        sync();
        return true;
    }

    /** Server side: selects one uploaded key by its list index. */
    public boolean selectKey(int index) {
        if (world == null || world.isRemote || index < 0 || index >= extractedKeys.size()) {
            return false;
        }
        String serial = extractedKeys.get(index).serial;
        if (serial.equals(selectedSerial)) return true;
        selectedSerial = serial;
        sync();
        return true;
    }

    // ------------------------------------------------------------ Bind

    /** Checks the selection and fresh Relay Key slot without changing anything. */
    public BindFailure getBindFailure() {
        ItemStack fresh = slots[SLOT_FRESH_RELAY_KEY];
        if (fresh.isEmpty()) return BindFailure.EMPTY_KEY;
        if (!isPlainRelayKey(fresh)) return BindFailure.INVALID_KEY;
        if (!PrivateKeys.isBlank(fresh)) return BindFailure.KEY_NOT_FRESH;
        if (getSelectedKey() == null) return BindFailure.NO_SELECTION;
        return BindFailure.NONE;
    }

    /**
     * Server side: writes the selected extracted key onto the fresh Relay Key with the Engineered
     * name prefix and the original serial.
     */
    public boolean bindSelectedKey() {
        if (world == null || world.isRemote) return false;
        if (getBindFailure() != BindFailure.NONE) return false;
        PrivateKeys.Key selected = getSelectedKey();
        if (selected == null) return false;

        ItemStack fresh = slots[SLOT_FRESH_RELAY_KEY];
        if (!PrivateKeys.add(fresh, engineeredName(selected.name), selected.serial)) return false;
        markDirty();
        world.playSound(null, pos, ModSounds.SCANNER_BUTTON3, SoundCategory.BLOCKS,
                SOUND_VOLUME, 1F);
        sync();
        return true;
    }

    // ------------------------------------------------------------ drops / persistence

    /** Drops both stored items into the world; called when the block is broken. */
    public void dropContents(World world, BlockPos pos) {
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = slots[i];
            if (stack.isEmpty()) continue;
            InventoryHelper.spawnItemStack(world, pos.getX() + 0.5D, pos.getY() + 0.5D,
                    pos.getZ() + 0.5D, stack);
            slots[i] = ItemStack.EMPTY;
        }
        markDirty();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slots[i].isEmpty()) continue;
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) i);
            slots[i].writeToNBT(entry);
            items.appendTag(entry);
        }
        tag.setTag("Items", items);
        tag.setTag("ExtractedKeys", PrivateKeys.toList(extractedKeys));
        tag.setString("SelectedKey", selectedSerial);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        Arrays.fill(slots, ItemStack.EMPTY);
        NBTTagList items = tag.getTagList("Items", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound entry = items.getCompoundTagAt(i);
            int slot = entry.getByte("Slot") & 0xFF;
            if (slot >= 0 && slot < SLOT_COUNT) {
                slots[slot] = new ItemStack(entry);
            }
        }
        extractedKeys.clear();
        if (tag.hasKey("ExtractedKeys", Constants.NBT.TAG_LIST)) {
            extractedKeys.addAll(PrivateKeys.fromList(
                    tag.getTagList("ExtractedKeys", Constants.NBT.TAG_COMPOUND)));
        }
        selectedSerial = tag.getString("SelectedKey");
        if (getSelectedKey() == null) selectedSerial = "";
    }

    /**
     * The default TESR limit is 64 blocks, which makes the station vanish long before the terrain
     * does. Let the normal chunk and frustum checks decide visibility instead.
     */
    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }
}
