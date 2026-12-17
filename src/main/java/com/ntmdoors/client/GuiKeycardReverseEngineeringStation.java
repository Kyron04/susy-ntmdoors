// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.gui.ContainerKeycardReverseEngineeringStation;
import com.ntmdoors.tile.TileEntityKeycardReverseEngineeringStation;
import com.ntmdoors.util.ModSounds;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * Keycard Reverse Engineering Station GUI, styled like the Keycard Programmer's light-metal
 * casing and dark machine face. The left panel holds the Extraction Relay Key slot, Upload
 * button, fresh Relay Key slot and Bind button. The right panel lists uploaded extracted keys in
 * a scrolling two-line row view (name above, serial below).
 */
@SideOnly(Side.CLIENT)
public class GuiKeycardReverseEngineeringStation extends GuiContainer {

    private static final int COLOUR = 0xFFE8E8E8;
    private static final int MUTED = 0xFFAFAFAF;
    private static final int DIM = 0xFF8A8A8A;
    private static final int DARK_TEXT = 0xFF2B2B2E;
    private static final float BUTTON_VOLUME = 0.8F;

    private static final int LEFT_CENTER = 42;
    private static final int PANEL_DIVIDER = 78;

    private static final int LIST_LEFT = 82;
    private static final int LIST_WIDTH = 74;
    private static final int LIST_TOP = 38;
    private static final int ROW_STEP = 20;
    private static final int ROW_HEIGHT = 19;
    private static final int VISIBLE_ROWS = 4;
    private static final int SCROLL_TRACK_X = 163;
    private static final int SCROLL_TRACK_WIDTH = 3;
    private static final int SCROLL_TRACK_TOP = 38;
    private static final int SCROLL_TRACK_BOTTOM = 116;
    private static final int SCROLL_ARROW_X = 158;
    private static final int SCROLL_ARROW_WIDTH = 14;
    private static final int SCROLL_UP_Y = 20;
    private static final int SCROLL_UP_HEIGHT = 14;
    private static final int SCROLL_DOWN_Y = 117;
    private static final int SCROLL_DOWN_HEIGHT = 14;

    private final TileEntityKeycardReverseEngineeringStation tile;
    private int scroll;
    private String status = "";
    private int statusTicks;

    public GuiKeycardReverseEngineeringStation(InventoryPlayer playerInventory,
                                               TileEntityKeycardReverseEngineeringStation tile) {
        super(new ContainerKeycardReverseEngineeringStation(playerInventory, tile));
        this.tile = tile;
        this.xSize = ContainerKeycardReverseEngineeringStation.GUI_WIDTH;
        this.ySize = ContainerKeycardReverseEngineeringStation.GUI_HEIGHT;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (statusTicks > 0) statusTicks--;
        clampScroll();
    }

    private void clampScroll() {
        int max = maxScroll(tile.getExtractedKeys().size());
        if (scroll > max) scroll = max;
        if (scroll < 0) scroll = 0;
    }

    private static int maxScroll(int keyCount) {
        return Math.max(0, keyCount - VISIBLE_ROWS);
    }

    private void changeScroll(int delta) {
        int max = maxScroll(tile.getExtractedKeys().size());
        scroll = Math.max(0, Math.min(max, scroll + delta));
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;

        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        int x = mouseX - guiLeft;
        int y = mouseY - guiTop;
        if (x < PANEL_DIVIDER || x >= xSize - 4 || y < 20 || y >= 138) return;
        changeScroll(wheel > 0 ? -1 : 1);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        // Standard container GUIs darken the world first.
        this.drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawSlotTooltip(mouseX, mouseY);
    }

    // ------------------------------------------------------------ background

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GuiContainerStyle.resetGuiState();
        GlStateManager.pushMatrix();
        GlStateManager.translate(guiLeft, guiTop, 0F);
        GlStateManager.color(1F, 1F, 1F, 1F);

        GuiContainerStyle.drawCasing(xSize, ySize);

        // dark machine face and the player-inventory well below it
        drawRect(4, 20, xSize - 4, 138, 0xFF0B0B0D);
        drawRect(5, 21, xSize - 5, 137, 0xFF1B1B1E);
        drawRect(PANEL_DIVIDER + 1, 21, xSize - 5, 137, 0xFF151517);
        drawRect(PANEL_DIVIDER - 1, 21, PANEL_DIVIDER + 1, 137, 0xFF08080A);
        drawRect(PANEL_DIVIDER, 21, PANEL_DIVIDER + 1, 137, 0xFF4A4A4E);
        drawRect(4, 140, xSize - 4, 228, 0xFF0B0B0D);
        drawRect(5, 141, xSize - 5, 227, 0xFF1B1B1E);

        drawListPanel(mouseX, mouseY);
        drawButton(ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_X,
                ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_Y,
                ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_WIDTH,
                ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_HEIGHT, mouseX, mouseY);
        drawButton(ContainerKeycardReverseEngineeringStation.BIND_BUTTON_X,
                ContainerKeycardReverseEngineeringStation.BIND_BUTTON_Y,
                ContainerKeycardReverseEngineeringStation.BIND_BUTTON_WIDTH,
                ContainerKeycardReverseEngineeringStation.BIND_BUTTON_HEIGHT, mouseX, mouseY);

        drawSlotFrames();
        drawGhosts();
        GlStateManager.popMatrix();
    }

    private void drawListPanel(int mouseX, int mouseY) {
        List<PrivateKeys.Key> keys = tile.getExtractedKeys();
        clampScroll();
        int listBottom = LIST_TOP + VISIBLE_ROWS * ROW_STEP;
        drawRect(LIST_LEFT - 1, LIST_TOP - 1, LIST_LEFT + LIST_WIDTH + 1, listBottom - 1,
                0xFF08080A);

        for (int visible = 0; visible < VISIBLE_ROWS; visible++) {
            int index = scroll + visible;
            int y = LIST_TOP + visible * ROW_STEP;
            if (index >= keys.size()) continue;
            boolean selected = keys.get(index).serial.equals(tile.getSelectedSerial());
            boolean hover = isHovering(mouseX, mouseY, LIST_LEFT, y, LIST_WIDTH, ROW_HEIGHT);
            int fill = selected ? 0xFF34343A : hover ? 0xFF242428 : 0xFF18181B;
            drawRect(LIST_LEFT, y, LIST_LEFT + LIST_WIDTH, y + ROW_HEIGHT, fill);
            int border = selected ? 0xFFDEDEDE : 0xFF4A4A4E;
            drawBorder(LIST_LEFT, y, LIST_LEFT + LIST_WIDTH, y + ROW_HEIGHT, border);
        }

        int max = maxScroll(keys.size());
        drawScrollArrow(165, 27, true, scroll > 0);
        drawScrollArrow(165, 124, false, scroll < max);

        int trackHeight = SCROLL_TRACK_BOTTOM - SCROLL_TRACK_TOP;
        drawRect(SCROLL_TRACK_X, SCROLL_TRACK_TOP, SCROLL_TRACK_X + SCROLL_TRACK_WIDTH,
                SCROLL_TRACK_BOTTOM, 0xFF08080A);
        int total = keys.size();
        int thumbHeight = total <= VISIBLE_ROWS
                ? trackHeight
                : Math.max(10, trackHeight * VISIBLE_ROWS / total);
        int thumbY = max > 0
                ? SCROLL_TRACK_TOP + (trackHeight - thumbHeight) * scroll / max
                : SCROLL_TRACK_TOP;
        drawRect(SCROLL_TRACK_X, thumbY, SCROLL_TRACK_X + SCROLL_TRACK_WIDTH,
                thumbY + thumbHeight, 0xFFB4B4B4);
    }

    private void drawScrollArrow(int centerX, int centerY, boolean up, boolean enabled) {
        int colour = enabled ? 0xFFD8D8D8 : 0xFF555559;
        for (int i = 0; i < 5; i++) {
            int y = up ? centerY - 2 + i : centerY + 2 - i;
            drawRect(centerX - i, y, centerX + i + 1, y + 1, colour);
        }
    }

    private static void drawBorder(int left, int top, int right, int bottom, int colour) {
        drawRect(left, top, right, top + 1, colour);
        drawRect(left, bottom - 1, right, bottom, colour);
        drawRect(left, top, left + 1, bottom, colour);
        drawRect(right - 1, top, right, bottom, colour);
    }

    /** The custom background has no baked slot art, so every slot gets its frame here. */
    private void drawSlotFrames() {
        for (Slot slot : this.inventorySlots.inventorySlots) {
            GuiContainerStyle.drawSlotFrame(slot.xPos, slot.yPos);
        }
    }

    /** Draws the grey "requested item" silhouettes into still-empty machine slots. */
    private void drawGhosts() {
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);

        GlStateManager.disableDepth();
        GlStateManager.disableLighting();
        GlStateManager.disableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.colorMask(true, true, true, true);

        List<Slot> slots = inventorySlots.inventorySlots;
        if (slots.get(0).getStack().isEmpty()) {
            GuiContainerStyle.drawGhostPixels(GhostIcons.RELAY,
                    ContainerKeycardReverseEngineeringStation.SLOT_EXTRACTION_KEY_X,
                    ContainerKeycardReverseEngineeringStation.SLOT_EXTRACTION_KEY_Y);
        }
        if (slots.get(1).getStack().isEmpty()) {
            GuiContainerStyle.drawGhostPixels(GhostIcons.RELAY,
                    ContainerKeycardReverseEngineeringStation.SLOT_FRESH_RELAY_KEY_X,
                    ContainerKeycardReverseEngineeringStation.SLOT_FRESH_RELAY_KEY_Y);
        }

        GlStateManager.enableTexture2D();
        if (alpha) GlStateManager.enableAlpha();
        if (depth) GlStateManager.enableDepth();
        if (lighting) GlStateManager.enableLighting();
    }

    // ------------------------------------------------------------ foreground

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        GlStateManager.pushAttrib();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.enableAlpha();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();

        drawFittedString("Reverse Engineering Station", 8, 7, DARK_TEXT, xSize - 16);
        drawCenteredFitted("Extraction Key", LEFT_CENTER, 24, COLOUR, 68);
        drawButtonLabel("Upload", ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_X,
                ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_Y,
                ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_WIDTH,
                ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_HEIGHT);
        drawCenteredFitted("Relay Key", LEFT_CENTER, 72, COLOUR, 68);
        drawButtonLabel("Bind", ContainerKeycardReverseEngineeringStation.BIND_BUTTON_X,
                ContainerKeycardReverseEngineeringStation.BIND_BUTTON_Y,
                ContainerKeycardReverseEngineeringStation.BIND_BUTTON_WIDTH,
                ContainerKeycardReverseEngineeringStation.BIND_BUTTON_HEIGHT);

        drawFittedString("Extracted Keys", LIST_LEFT, 24, COLOUR, 74);
        drawListText();

        if (statusTicks > 0) {
            drawCenteredFitted(status, xSize / 2, 126, MUTED, 136);
        }

        GlStateManager.popAttrib();
    }

    private void drawListText() {
        List<PrivateKeys.Key> keys = tile.getExtractedKeys();
        int centerX = LIST_LEFT + LIST_WIDTH / 2;
        if (keys.isEmpty()) {
            drawCenteredFitted("No extracted keys", centerX, LIST_TOP + 25, MUTED,
                    LIST_WIDTH - 4);
            drawCenteredFitted("Upload an Extraction", centerX, LIST_TOP + 39, DIM,
                    LIST_WIDTH - 4);
            drawCenteredFitted("Relay Key to begin", centerX, LIST_TOP + 49, DIM,
                    LIST_WIDTH - 4);
            return;
        }
        for (int visible = 0; visible < VISIBLE_ROWS; visible++) {
            int index = scroll + visible;
            if (index >= keys.size()) break;
            PrivateKeys.Key key = keys.get(index);
            int y = LIST_TOP + visible * ROW_STEP;
            boolean selected = key.serial.equals(tile.getSelectedSerial());
            fontRenderer.drawString(trimToWidth(key.name, LIST_WIDTH - 6), LIST_LEFT + 3,
                    y + 1, selected ? 0xFFFFFFFF : COLOUR);
            fontRenderer.drawString(trimToWidth(key.serial, LIST_WIDTH - 6), LIST_LEFT + 3,
                    y + 10, selected ? COLOUR : MUTED);
        }
    }

    private String trimToWidth(String text, int maxWidth) {
        if (text == null) return "";
        if (fontRenderer.getStringWidth(text) <= maxWidth) return text;
        String ellipsis = "...";
        int room = Math.max(0, maxWidth - fontRenderer.getStringWidth(ellipsis));
        return fontRenderer.trimStringToWidth(text, room) + ellipsis;
    }

    private void drawFittedString(String text, int x, int y, int color, int maxWidth) {
        int width = fontRenderer.getStringWidth(text);
        if (width <= maxWidth) {
            fontRenderer.drawString(text, x, y, color);
            return;
        }
        float scale = (float) maxWidth / width;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0F);
        GlStateManager.scale(scale, scale, 1F);
        fontRenderer.drawString(text, 0, 0, color);
        GlStateManager.popMatrix();
    }

    private void drawCenteredFitted(String text, int centerX, int y, int color, int maxWidth) {
        int width = fontRenderer.getStringWidth(text);
        float scale = width > maxWidth ? (float) maxWidth / width : 1F;
        if (scale < 1F) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(centerX, y, 0F);
            GlStateManager.scale(scale, scale, 1F);
            fontRenderer.drawString(text, -width / 2, 0, color);
            GlStateManager.popMatrix();
        } else {
            fontRenderer.drawString(text, centerX - width / 2, y, color);
        }
    }

    private void drawButtonLabel(String text, int x, int y, int width, int height) {
        drawCenteredFitted(text, x + width / 2, y + (height - fontRenderer.FONT_HEIGHT) / 2,
                COLOUR, width - 4);
    }

    // ------------------------------------------------------------ tooltips

    /**
     * Slot tooltip for the item under the mouse, drawn after super.drawScreen() so it stays above
     * JEI/HEI's overlay. Empty machine slots show their requested item name.
     */
    private void drawSlotTooltip(int mouseX, int mouseY) {
        Slot slot = findSlot(mouseX, mouseY);
        if (slot == null) return;

        ItemStack stack = slot.getStack();
        if (!stack.isEmpty()) {
            GuiContainerStyle.withTooltipState(() -> this.renderToolTip(stack, mouseX, mouseY));
            return;
        }

        String name = ghostNameFor(slot.slotNumber);
        if (name != null) {
            GuiContainerStyle.drawSimpleTooltip(fontRenderer, Collections.singletonList(name),
                    mouseX, mouseY, width, height);
        }
    }

    @Override
    protected void renderHoveredToolTip(int mouseX, int mouseY) {
    }

    private Slot findSlot(int mouseX, int mouseY) {
        for (Slot slot : inventorySlots.inventorySlots) {
            if (!slot.isEnabled()) continue;
            int x = guiLeft + slot.xPos;
            int y = guiTop + slot.yPos;
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                return slot;
            }
        }
        return null;
    }

    private static String ghostNameFor(int slot) {
        switch (slot) {
            case 0:
                return "Extraction Relay Key";
            case 1:
                return "Relay Key";
            default:
                return null;
        }
    }

    // ------------------------------------------------------------ input

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            int x = mouseX - guiLeft;
            int y = mouseY - guiTop;

            if (inRect(x, y, SCROLL_ARROW_X, SCROLL_UP_Y,
                    SCROLL_ARROW_X + SCROLL_ARROW_WIDTH, SCROLL_UP_Y + SCROLL_UP_HEIGHT)) {
                changeScroll(-1);
                playClick();
                return;
            }
            if (inRect(x, y, SCROLL_ARROW_X, SCROLL_DOWN_Y,
                    SCROLL_ARROW_X + SCROLL_ARROW_WIDTH, SCROLL_DOWN_Y + SCROLL_DOWN_HEIGHT)) {
                changeScroll(1);
                playClick();
                return;
            }

            int row = rowAt(x, y);
            if (row >= 0) {
                int index = scroll + row;
                List<PrivateKeys.Key> keys = tile.getExtractedKeys();
                if (index >= 0 && index < keys.size()) {
                    String serial = keys.get(index).serial;
                    if (!serial.equals(tile.getSelectedSerial())) {
                        mc.playerController.windowClick(inventorySlots.windowId,
                                ContainerKeycardReverseEngineeringStation.rowActionSlot(index), 0,
                                ClickType.PICKUP, mc.player);
                        status = "";
                        statusTicks = 0;
                    }
                    playClick();
                    return;
                }
            }

            if (inRect(x, y, ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_X,
                    ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_Y,
                    ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_X
                            + ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_WIDTH,
                    ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_Y
                            + ContainerKeycardReverseEngineeringStation.UPLOAD_BUTTON_HEIGHT)) {
                TileEntityKeycardReverseEngineeringStation.UploadFailure failure =
                        tile.getUploadFailure();
                if (failure != TileEntityKeycardReverseEngineeringStation.UploadFailure.NONE) {
                    status = uploadFailureStatus(failure);
                    statusTicks = 80;
                } else {
                    status = "Extracted keys uploaded";
                    statusTicks = 60;
                    mc.playerController.windowClick(inventorySlots.windowId,
                            ContainerKeycardReverseEngineeringStation.UPLOAD_ACTION_SLOT, 0,
                            ClickType.PICKUP, mc.player);
                }
                playClick();
                return;
            }

            if (inRect(x, y, ContainerKeycardReverseEngineeringStation.BIND_BUTTON_X,
                    ContainerKeycardReverseEngineeringStation.BIND_BUTTON_Y,
                    ContainerKeycardReverseEngineeringStation.BIND_BUTTON_X
                            + ContainerKeycardReverseEngineeringStation.BIND_BUTTON_WIDTH,
                    ContainerKeycardReverseEngineeringStation.BIND_BUTTON_Y
                            + ContainerKeycardReverseEngineeringStation.BIND_BUTTON_HEIGHT)) {
                TileEntityKeycardReverseEngineeringStation.BindFailure failure =
                        tile.getBindFailure();
                if (failure != TileEntityKeycardReverseEngineeringStation.BindFailure.NONE) {
                    status = bindFailureStatus(failure);
                    statusTicks = 80;
                } else {
                    status = "Relay Key bound";
                    statusTicks = 60;
                    mc.playerController.windowClick(inventorySlots.windowId,
                            ContainerKeycardReverseEngineeringStation.BIND_ACTION_SLOT, 0,
                            ClickType.PICKUP, mc.player);
                }
                playClick();
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    private static int rowAt(int x, int y) {
        if (x < LIST_LEFT || x >= LIST_LEFT + LIST_WIDTH) return -1;
        int relative = y - LIST_TOP;
        if (relative < 0) return -1;
        int row = relative / ROW_STEP;
        if (row < 0 || row >= VISIBLE_ROWS) return -1;
        return relative - row * ROW_STEP < ROW_HEIGHT ? row : -1;
    }

    private static String uploadFailureStatus(
            TileEntityKeycardReverseEngineeringStation.UploadFailure failure) {
        switch (failure) {
            case EMPTY:
                return "Insert an Extraction Relay Key";
            case INVALID_KEY:
                return "Invalid extraction key";
            case NO_KEYS:
                return "No private keys to upload";
            case ALREADY_UPLOADED:
                return "Keys already uploaded";
            default:
                return "";
        }
    }

    private static String bindFailureStatus(
            TileEntityKeycardReverseEngineeringStation.BindFailure failure) {
        switch (failure) {
            case EMPTY_KEY:
                return "Insert a fresh Relay Key";
            case INVALID_KEY:
                return "Invalid Relay Key";
            case KEY_NOT_FRESH:
                return "Relay Key already has a key";
            case NO_SELECTION:
                return "Select an extracted key first";
            default:
                return "";
        }
    }

    private void playClick() {
        if (mc.player != null) {
            mc.player.playSound(ModSounds.BUTTON9, BUTTON_VOLUME, 1F);
        }
    }

    // ------------------------------------------------------------ drawing helpers

    private void drawButton(int x, int y, int width, int height, int mouseX, int mouseY) {
        boolean hover = isHovering(mouseX, mouseY, x, y, width, height);
        drawRect(x, y, x + width, y + height, hover ? 0xFF5C5C60 : 0xFF3E3E42);
        drawRect(x, y, x + width, y + 1, 0xFFB4B4B4);
        drawRect(x, y, x + 1, y + height, 0xFFB4B4B4);
        drawRect(x, y + height - 1, x + width, y + height, 0xFF151517);
        drawRect(x + width - 1, y, x + width, y + height, 0xFF151517);
    }

    private boolean isHovering(int mouseX, int mouseY, int x, int y, int width, int height) {
        int mx = mouseX - guiLeft;
        int my = mouseY - guiTop;
        return mx >= x && mx < x + width && my >= y && my < y + height;
    }

    private static boolean inRect(int x, int y, int left, int top, int right, int bottom) {
        return x >= left && x < right && y >= top && y < bottom;
    }
}
