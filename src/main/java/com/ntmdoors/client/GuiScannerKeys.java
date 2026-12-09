// SPDX-License-Identifier: LGPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.item.ItemDeveloperKeycard;
import com.ntmdoors.item.ItemOperatorKeycard;
import com.ntmdoors.network.MessageScannerKey;
import com.ntmdoors.network.MessageScannerOption;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.tile.TileEntityKeycardScanner;
import com.ntmdoors.tile.TileEntityKeycardScanner.BiometricId;
import com.ntmdoors.util.Biometrics;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Scanner console, reached after a correct security code. Page one transfers access entries: the
 * left column lists the private keys and biometric identities that currently open the scanner's
 * doors, the right column lists the entries on the held Operator Keycard that are not assigned
 * yet. Page two is the scanner's settings; page three is the red-tinted Redstone event page.
 */
@SideOnly(Side.CLIENT)
public class GuiScannerKeys extends GuiScreen {

    private static final int PANEL_WIDTH = 344;
    private static final int PANEL_HEIGHT = 196;

    private static final int PAGE_COUNT = 3;

    private static final int LIST_TOP = 46;
    private static final int LIST_HEIGHT = 102;
    private static final int ROW_HEIGHT = 22;
    private static final int LIST_WIDTH = 150;
    private static final int LEFT_X = 12;
    private static final int RIGHT_X = 182;
    private static final int SCROLL_WIDTH = 3;

    /** Settings page: rows are stacked and scroll once there are more than fit. */
    private static final int OPTION_TOP = 46;
    private static final int OPTION_HEIGHT = 26;
    private static final int OPTION_AREA = 102;
    private static final int PILL_WIDTH = 54;
    private static final int PILL_HEIGHT = 14;

    private static final int ARROW_SIZE = 18;
    private static final int ARROW_Y = 159;

    private static final int[] SETTINGS_OPTIONS = {
            MessageScannerOption.MATCH_HOLDER,
            MessageScannerOption.LOCKDOWN,
            MessageScannerOption.LOCKOUT,
            MessageScannerOption.IGNORE_KEYS,
            MessageScannerOption.IGNORE_IDS,
            MessageScannerOption.FORCE_OPEN,
            MessageScannerOption.FORCE_CLOSE,
            MessageScannerOption.RESET_CODE
    };
    private static final int[] REDSTONE_OPTIONS = {
            MessageScannerOption.REDSTONE_SCAN_FAIL,
            MessageScannerOption.REDSTONE_SCAN_SUCCESS,
            MessageScannerOption.REDSTONE_MATCH_FAIL,
            MessageScannerOption.REDSTONE_MATCH_SUCCESS,
            MessageScannerOption.REDSTONE_KEY_FAIL,
            MessageScannerOption.REDSTONE_KEY_SUCCESS,
            MessageScannerOption.REDSTONE_BIOMETRIC_FAIL,
            MessageScannerOption.REDSTONE_BIOMETRIC_SUCCESS,
            MessageScannerOption.REDSTONE_LOCKOUT
    };

    private static final int RED_PANEL = 0xFF2A0F12;
    private static final int RED_RULE = 0xFF6A2A2A;
    private static final int RED_HOVER = 0xFF3A1418;

    private static final int COLOUR = 0xFFE8E8E8;
    private static final int MUTED = 0xFFAFAFAF;
    private static final int DIM = 0xFF8A8A8A;
    private static final int HEADING = 0xFFDCDCDC;
    private static final int HOVER = 0xFF3A3D42;
    private static final int RULE = 0xFF4A4A4E;
    private static final int WARNING = 0xFFFFAA55;

    private final BlockPos pos;

    private int left;
    private int top;
    private int page;
    private int scrollLeft;
    private int scrollRight;
    private int scrollOptions;
    private int scrollRedstone;
    private int lastMouseX;
    private int lastMouseY;

    public GuiScannerKeys(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public void initGui() {
        super.initGui();
        left = (width - PANEL_WIDTH) / 2;
        top = (height - PANEL_HEIGHT) / 2;
        page = 0;
        scrollLeft = 0;
        scrollRight = 0;
        scrollOptions = 0;
        scrollRedstone = 0;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // ------------------------------------------------------------ data

    private TileEntityKeycardScanner scanner() {
        TileEntity te = mc.world == null ? null : mc.world.getTileEntity(pos);
        return te instanceof TileEntityKeycardScanner ? (TileEntityKeycardScanner) te : null;
    }

    private boolean doorsMoving() {
        TileEntityKeycardScanner scanner = scanner();
        return scanner != null && scanner.isDoorsMoving();
    }

    private boolean lockedOut() {
        TileEntityKeycardScanner scanner = scanner();
        return scanner != null && scanner.isLockedOut();
    }

    private boolean optionValue(int option) {
        TileEntityKeycardScanner scanner = scanner();
        switch (option) {
            case MessageScannerOption.MATCH_HOLDER:
                return scanner == null || scanner.isMatchHolder();
            case MessageScannerOption.LOCKDOWN:
                return scanner != null && scanner.isLockdown();
            case MessageScannerOption.LOCKOUT:
                return scanner != null && scanner.isLockoutMode();
            case MessageScannerOption.IGNORE_KEYS:
                return scanner != null && scanner.isIgnoreKeys();
            case MessageScannerOption.IGNORE_IDS:
                return scanner != null && scanner.isIgnoreIds();
            case MessageScannerOption.REDSTONE_SCAN_FAIL:
                return scanner != null && scanner.isRedstoneEvent(TileEntityKeycardScanner.RS_SCAN_FAIL);
            case MessageScannerOption.REDSTONE_SCAN_SUCCESS:
                return scanner != null && scanner.isRedstoneEvent(TileEntityKeycardScanner.RS_SCAN_SUCCESS);
            case MessageScannerOption.REDSTONE_MATCH_FAIL:
                return scanner != null && scanner.isRedstoneEvent(TileEntityKeycardScanner.RS_MATCH_FAIL);
            case MessageScannerOption.REDSTONE_MATCH_SUCCESS:
                return scanner != null && scanner.isRedstoneEvent(TileEntityKeycardScanner.RS_MATCH_SUCCESS);
            case MessageScannerOption.REDSTONE_KEY_FAIL:
                return scanner != null && scanner.isRedstoneEvent(TileEntityKeycardScanner.RS_KEY_FAIL);
            case MessageScannerOption.REDSTONE_KEY_SUCCESS:
                return scanner != null && scanner.isRedstoneEvent(TileEntityKeycardScanner.RS_KEY_SUCCESS);
            case MessageScannerOption.REDSTONE_BIOMETRIC_FAIL:
                return scanner != null && scanner.isRedstoneEvent(TileEntityKeycardScanner.RS_BIOMETRIC_FAIL);
            case MessageScannerOption.REDSTONE_BIOMETRIC_SUCCESS:
                return scanner != null && scanner.isRedstoneEvent(TileEntityKeycardScanner.RS_BIOMETRIC_SUCCESS);
            case MessageScannerOption.REDSTONE_LOCKOUT:
                return scanner != null && scanner.isRedstoneEvent(TileEntityKeycardScanner.RS_LOCKOUT);
            default:
                return false;
        }
    }

    private static boolean optionIsAction(int option) {
        return option == MessageScannerOption.FORCE_OPEN
                || option == MessageScannerOption.FORCE_CLOSE
                || option == MessageScannerOption.RESET_CODE;
    }

    private List<Entry> assigned() {
        TileEntityKeycardScanner scanner = scanner();
        if (scanner == null) return Collections.emptyList();

        List<Entry> out = new ArrayList<>();
        for (BiometricId id : scanner.getAssignedIds()) out.add(Entry.identity(id));
        for (PrivateKeys.Key key : scanner.getAssignedKeys()) out.add(Entry.key(key));
        return out;
    }

    private List<Entry> available() {
        ItemStack card = operatorCard();
        if (card.isEmpty()) return Collections.emptyList();

        boolean redacted = ItemDeveloperKeycard.isRedacted(card);
        List<Entry> assigned = assigned();
        List<Entry> out = new ArrayList<>();
        if (Biometrics.isBound(card)) {
            String uuid = Biometrics.ownerUuid(card);
            if (!hasValue(assigned, uuid)) {
                out.add(redacted
                        ? new Entry(true, Biometrics.label("Unknown"), "Unknown", uuid)
                        : Entry.identity(new BiometricId(uuid, Biometrics.ownerName(card))));
            }
        }
        for (PrivateKeys.Key key : PrivateKeys.get(card)) {
            if (!hasValue(assigned, key.serial)) {
                out.add(redacted ? new Entry(false, "Unknown", "Unknown", key.serial) : Entry.key(key));
            }
        }
        return out;
    }

    private static boolean hasValue(List<Entry> entries, String value) {
        for (Entry entry : entries) {
            if (entry.value.equals(value)) return true;
        }
        return false;
    }

    private ItemStack operatorCard() {
        return HeldItems.find(mc.player, ItemOperatorKeycard.class);
    }

    // ------------------------------------------------------------ input

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;

        if (page == 0) {
            if (inLeftList(lastMouseX, lastMouseY)) {
                scrollLeft = clampScroll(scrollLeft + (wheel > 0 ? -ROW_HEIGHT : ROW_HEIGHT),
                        assigned().size(), LIST_HEIGHT);
            } else if (inRightList(lastMouseX, lastMouseY)) {
                scrollRight = clampScroll(scrollRight + (wheel > 0 ? -ROW_HEIGHT : ROW_HEIGHT),
                        available().size(), LIST_HEIGHT);
            }
        } else if (page == 1 && inOptionsArea(lastMouseX, lastMouseY)) {
            // Unclamped here: the draw call clamps against the real option count.
            scrollOptions += wheel > 0 ? -OPTION_HEIGHT : OPTION_HEIGHT;
        } else if (page == 2 && inOptionsArea(lastMouseX, lastMouseY)) {
            scrollRedstone += wheel > 0 ? -OPTION_HEIGHT : OPTION_HEIGHT;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            if (inArrow(mouseX, mouseY, false)) {
                changePage(-1);
                return;
            }
            if (inArrow(mouseX, mouseY, true)) {
                changePage(1);
                return;
            }

            if (page == 0) {
                List<Entry> assigned = assigned();
                int leftRow = rowAt(mouseX, mouseY, LEFT_X, scrollLeft, assigned.size());
                if (leftRow >= 0) {
                    send(assigned.get(leftRow), false);
                    return;
                }

                List<Entry> available = available();
                int rightRow = rowAt(mouseX, mouseY, RIGHT_X, scrollRight, available.size());
                if (rightRow >= 0) {
                    send(available.get(rightRow), true);
                    return;
                }
            } else if (page == 1 && !doorsMoving()) {
                int option = settingsOptionAt(mouseX, mouseY);
                if (option >= 0) {
                    boolean action = optionIsAction(option);
                    ModNetwork.INSTANCE.sendToServer(
                            new MessageScannerOption(pos, option, action || !optionValue(option)));
                    return;
                }
            } else if (page == 2) {
                int option = redstoneOptionAt(mouseX, mouseY);
                if (option >= 0) {
                    ModNetwork.INSTANCE.sendToServer(
                            new MessageScannerOption(pos, option, !optionValue(option)));
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    private void send(Entry entry, boolean assign) {
        ModNetwork.INSTANCE.sendToServer(
                new MessageScannerKey(pos, entry.value, assign, entry.biometric));
    }

    private void changePage(int delta) {
        page = (page + delta + PAGE_COUNT) % PAGE_COUNT;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (MonitorReturnContext.handleEscape()) return;
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    private int rowAt(int mouseX, int mouseY, int listX, int scroll, int count) {
        if (!inList(mouseX, mouseY, listX)) return -1;
        int row = (mouseY - (top + LIST_TOP) + scroll) / ROW_HEIGHT;
        return row >= 0 && row < count ? row : -1;
    }

    private boolean inLeftList(int mouseX, int mouseY) {
        return inList(mouseX, mouseY, LEFT_X);
    }

    private boolean inRightList(int mouseX, int mouseY) {
        return inList(mouseX, mouseY, RIGHT_X);
    }

    private boolean inList(int mouseX, int mouseY, int listX) {
        int x = left + listX;
        int y = top + LIST_TOP;
        return mouseX >= x && mouseX < x + LIST_WIDTH
                && mouseY >= y && mouseY < y + LIST_HEIGHT;
    }

    private boolean inOptionsArea(int mouseX, int mouseY) {
        return mouseX >= left + 8 && mouseX < left + PANEL_WIDTH - 8
                && mouseY >= top + OPTION_TOP && mouseY < top + OPTION_TOP + OPTION_AREA;
    }

    private int settingsOptionAt(int mouseX, int mouseY) {
        if (!inOptionsArea(mouseX, mouseY)) return -1;
        int clamped = clampOptionsScroll(scrollOptions, SETTINGS_OPTIONS.length);
        int row = (mouseY - (top + OPTION_TOP) + clamped) / OPTION_HEIGHT;
        return row >= 0 && row < SETTINGS_OPTIONS.length ? SETTINGS_OPTIONS[row] : -1;
    }

    private int redstoneOptionAt(int mouseX, int mouseY) {
        if (!inOptionsArea(mouseX, mouseY)) return -1;
        int clamped = clampOptionsScroll(scrollRedstone, REDSTONE_OPTIONS.length);
        int row = (mouseY - (top + OPTION_TOP) + clamped) / OPTION_HEIGHT;
        return row >= 0 && row < REDSTONE_OPTIONS.length ? REDSTONE_OPTIONS[row] : -1;
    }

    private boolean inOption(int index, int mouseX, int mouseY, int scroll, int count) {
        if (!inOptionsArea(mouseX, mouseY)) return false;
        int y = top + OPTION_TOP + index * OPTION_HEIGHT - clampOptionsScroll(scroll, count);
        return mouseY >= y && mouseY < y + OPTION_HEIGHT - 2;
    }

    private boolean inArrow(int mouseX, int mouseY, boolean right) {
        int x = right ? left + PANEL_WIDTH - 12 - ARROW_SIZE : left + 12;
        int y = top + ARROW_Y;
        return mouseX >= x && mouseX < x + ARROW_SIZE && mouseY >= y && mouseY < y + ARROW_SIZE;
    }

    private static int clampScroll(int scroll, int count, int height) {
        return Math.max(0, Math.min(maxScroll(count, height), scroll));
    }

    private static int maxScroll(int count, int height) {
        return Math.max(0, count * ROW_HEIGHT - height);
    }

    private static int clampOptionsScroll(int scroll, int count) {
        int max = Math.max(0, count * OPTION_HEIGHT - OPTION_AREA);
        return Math.max(0, Math.min(max, scroll));
    }

    // ------------------------------------------------------------ drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        drawDefaultBackground();

        // Same light metal frame and dark face as the card viewer and programmer.
        drawRect(left - 1, top - 1, left + PANEL_WIDTH + 1, top + PANEL_HEIGHT + 1, COLOUR);
        drawRect(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF111111);
        drawRect(left + 1, top + 1, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xFF2B2B2E);
        drawRect(left + 1, top + 1, left + PANEL_WIDTH - 1, top + 2, 0xFF3C3C40);
        if (page == 2) {
            drawRect(left + 1, top + 1, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, RED_PANEL);
        }

        if (page == 0) drawKeysPage(mouseX, mouseY);
        else if (page == 1) drawOptionsPage(mouseX, mouseY);
        else drawRedstonePage(mouseX, mouseY);

        drawFooter(mouseX, mouseY);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawKeysPage(int mouseX, int mouseY) {
        List<Entry> assigned = assigned();
        List<Entry> available = available();
        int count = assigned.size();
        drawTitle(count == 0 ? "Nothing assigned"
                : count + (count == 1 ? " entry assigned" : " entries assigned"));
        drawHeadings();
        scrollLeft = clampScroll(scrollLeft, assigned.size(), LIST_HEIGHT);
        scrollRight = clampScroll(scrollRight, available.size(), LIST_HEIGHT);

        drawList(LEFT_X, assigned, scrollLeft, mouseX, mouseY, "nothing assigned");
        drawList(RIGHT_X, available, scrollRight, mouseX, mouseY,
                operatorCard().isEmpty() ? "hold an Operator Keycard" : "nothing available");
        drawScrollbar(LEFT_X + LIST_WIDTH + 2, top + LIST_TOP, LIST_HEIGHT,
                assigned.size(), ROW_HEIGHT, scrollLeft);
        drawScrollbar(RIGHT_X + LIST_WIDTH + 2, top + LIST_TOP, LIST_HEIGHT,
                available.size(), ROW_HEIGHT, scrollRight);
    }

    private void drawOptionsPage(int mouseX, int mouseY) {
        drawTitle("OPTIONS");
        drawString(fontRenderer, "TOGGLES", left + 12, top + 29, HEADING);
        drawRect(left + 12, top + 40, left + PANEL_WIDTH - 12, top + 41, RULE);

        scrollOptions = clampOptionsScroll(scrollOptions, SETTINGS_OPTIONS.length);
        GuiClip.begin(left + 8, top + OPTION_TOP, PANEL_WIDTH - 16, OPTION_AREA);
        for (int i = 0; i < SETTINGS_OPTIONS.length; i++) {
            int y = top + OPTION_TOP + i * OPTION_HEIGHT - scrollOptions;
            if (y + OPTION_HEIGHT < top + OPTION_TOP || y > top + OPTION_TOP + OPTION_AREA) continue;
            drawOption(SETTINGS_OPTIONS[i], i, y, mouseX, mouseY, scrollOptions, SETTINGS_OPTIONS.length,
                    !doorsMoving());
        }
        GuiClip.end();
        drawScrollbar(left + PANEL_WIDTH - 8, top + OPTION_TOP, OPTION_AREA,
                SETTINGS_OPTIONS.length, OPTION_HEIGHT, scrollOptions);
    }

    private void drawRedstonePage(int mouseX, int mouseY) {
        drawTitle("REDSTONE");
        drawString(fontRenderer, "EVENT OUTPUTS", left + 12, top + 29, 0xFFF0C0C0);
        drawRect(left + 12, top + 40, left + PANEL_WIDTH - 12, top + 41, RED_RULE);

        scrollRedstone = clampOptionsScroll(scrollRedstone, REDSTONE_OPTIONS.length);
        GuiClip.begin(left + 8, top + OPTION_TOP, PANEL_WIDTH - 16, OPTION_AREA);
        for (int i = 0; i < REDSTONE_OPTIONS.length; i++) {
            int y = top + OPTION_TOP + i * OPTION_HEIGHT - scrollRedstone;
            if (y + OPTION_HEIGHT < top + OPTION_TOP || y > top + OPTION_TOP + OPTION_AREA) continue;
            drawOption(REDSTONE_OPTIONS[i], i, y, mouseX, mouseY, scrollRedstone, REDSTONE_OPTIONS.length,
                    true);
        }
        GuiClip.end();
        drawScrollbar(left + PANEL_WIDTH - 8, top + OPTION_TOP, OPTION_AREA,
                REDSTONE_OPTIONS.length, OPTION_HEIGHT, scrollRedstone);
    }

    private void drawTitle(String rightLabel) {
        drawString(fontRenderer, "KEYCARD SCANNER", left + 12, top + 10, COLOUR);
        drawString(fontRenderer, rightLabel,
                left + PANEL_WIDTH - 12 - fontRenderer.getStringWidth(rightLabel), top + 10, MUTED);
        drawRect(left + 12, top + 22, left + PANEL_WIDTH - 12, top + 23, RULE);
    }

    private void drawHeadings() {
        drawString(fontRenderer, "ASSIGNED KEYS/IDS", left + LEFT_X, top + 29, HEADING);
        drawString(fontRenderer, "AVAILABLE KEYS/IDS", left + RIGHT_X, top + 29, DIM);
        drawRect(left + 12, top + 40, left + PANEL_WIDTH - 12, top + 41, RULE);

        // Vertical divider between the two columns, like the mockup's centre seam.
        int divider = left + 172;
        drawRect(divider, top + 22, divider + 1, top + 150, 0xFF18181A);
        drawRect(divider + 1, top + 22, divider + 2, top + 150, 0xFF4A4A4E);
    }

    private void drawList(int listX, List<Entry> entries, int scroll,
                          int mouseX, int mouseY, String emptyText) {
        int x = left + listX;
        int y = top + LIST_TOP;

        if (entries.isEmpty()) {
            drawCenteredString(fontRenderer, emptyText, x + LIST_WIDTH / 2, y + 42, DIM);
            return;
        }

        GuiClip.begin(x, y, LIST_WIDTH, LIST_HEIGHT);
        for (int i = 0; i < entries.size(); i++) {
            int rowY = y + i * ROW_HEIGHT - scroll;
            if (rowY + ROW_HEIGHT < y || rowY > y + LIST_HEIGHT) continue;

            boolean hovered = mouseX >= x && mouseX < x + LIST_WIDTH
                    && mouseY >= Math.max(y, rowY) && mouseY < Math.min(y + LIST_HEIGHT, rowY + ROW_HEIGHT - 2);
            if (hovered) {
                drawRect(x, rowY, x + LIST_WIDTH, rowY + ROW_HEIGHT - 2, HOVER);
            }

            Entry entry = entries.get(i);
            drawString(fontRenderer, trim(entry.label, LIST_WIDTH - 8), x + 4, rowY + 3,
                    hovered ? 0xFFFFFFFF : COLOUR);
            drawString(fontRenderer, entry.detail, x + 4, rowY + 13, MUTED);
        }
        GuiClip.end();
    }

    /** One settings row: label and hint on the left, an ON/OFF pill on the right. */
    private void drawOption(int option, int index, int y, int mouseX, int mouseY,
                            int scroll, int count, boolean enabled) {
        boolean on = optionValue(option);
        boolean hovered = enabled && inOption(index, mouseX, mouseY, scroll, count);
        if (hovered) {
            drawRect(left + 8, y - 3, left + PANEL_WIDTH - 8, y + OPTION_HEIGHT - 5,
                    page == 2 ? RED_HOVER : 0xFF232326);
        }

        int textColour = enabled ? COLOUR : DIM;
        drawString(fontRenderer, optionLabel(option), left + 16, y, textColour);
        drawString(fontRenderer, optionHint(option), left + 16, y + 10,
                enabled ? MUTED : DIM);

        boolean action = optionIsAction(option);
        int x = left + PANEL_WIDTH - 12 - PILL_WIDTH;
        int pillY = y + 1;
        int fill;
        int edge;
        int text;
        if (!enabled) {
            fill = 0xFF2A2A2A;
            edge = 0xFF4A4A4A;
            text = 0xFF777777;
        } else if (option == MessageScannerOption.RESET_CODE) {
            fill = 0xFF3A3030;
            edge = 0xFF8A6A6A;
            text = 0xFFE6C8C8;
        } else if (action) {
            fill = 0xFF2E3136;
            edge = 0xFF8A8A90;
            text = 0xFFE8E8E8;
        } else if (on) {
            fill = 0xFF344434;
            edge = 0xFF7FA87F;
            text = 0xFFD6F0D6;
        } else {
            fill = 0xFF3A3030;
            edge = 0xFF8A6A6A;
            text = 0xFFE6C8C8;
        }
        drawRect(x, pillY, x + PILL_WIDTH, pillY + PILL_HEIGHT, fill);
        drawRect(x, pillY, x + PILL_WIDTH, pillY + 1, edge);
        drawRect(x, pillY + PILL_HEIGHT - 1, x + PILL_WIDTH, pillY + PILL_HEIGHT,
                !enabled ? 0xFF1A1A1A : option == MessageScannerOption.RESET_CODE
                        ? 0xFF241C1C : action ? 0xFF1D1F22 : on ? 0xFF223022 : 0xFF241C1C);
        String state = option == MessageScannerOption.RESET_CODE ? "RESET"
                : action ? (option == MessageScannerOption.FORCE_OPEN ? "OPEN" : "CLOSE")
                : on ? "ON" : "OFF";
        drawCenteredString(fontRenderer, state, x + PILL_WIDTH / 2, pillY + 3, text);
    }

    private static String optionLabel(int option) {
        switch (option) {
            case MessageScannerOption.MATCH_HOLDER:
                return "Match biometric holder";
            case MessageScannerOption.LOCKDOWN:
                return "Lockdown mode";
            case MessageScannerOption.LOCKOUT:
                return "Lockout mode";
            case MessageScannerOption.IGNORE_KEYS:
                return "Ignore private keys";
            case MessageScannerOption.IGNORE_IDS:
                return "Ignore biometric IDs";
            case MessageScannerOption.FORCE_OPEN:
                return "Override door locks";
            case MessageScannerOption.FORCE_CLOSE:
                return "Force close";
            case MessageScannerOption.RESET_CODE:
                return "Reset security code";
            case MessageScannerOption.REDSTONE_SCAN_FAIL:
                return "Scan fail";
            case MessageScannerOption.REDSTONE_SCAN_SUCCESS:
                return "Scan success";
            case MessageScannerOption.REDSTONE_MATCH_FAIL:
                return "Match holder fail";
            case MessageScannerOption.REDSTONE_MATCH_SUCCESS:
                return "Match holder success";
            case MessageScannerOption.REDSTONE_KEY_FAIL:
                return "Private key fail";
            case MessageScannerOption.REDSTONE_KEY_SUCCESS:
                return "Private key success";
            case MessageScannerOption.REDSTONE_BIOMETRIC_FAIL:
                return "Biometric fail";
            case MessageScannerOption.REDSTONE_BIOMETRIC_SUCCESS:
                return "Biometric success";
            case MessageScannerOption.REDSTONE_LOCKOUT:
                return "Lockout";
            default:
                return "";
        }
    }

    private static String optionHint(int option) {
        switch (option) {
            case MessageScannerOption.MATCH_HOLDER:
                return "Biometric cards only work for their owner.";
            case MessageScannerOption.LOCKDOWN:
                return "Locks the doors. Everyone is refused.";
            case MessageScannerOption.LOCKOUT:
                return "3 failures lock it for 5 minutes.";
            case MessageScannerOption.IGNORE_KEYS:
                return "Assigned private keys are ignored.";
            case MessageScannerOption.IGNORE_IDS:
                return "Assigned biometric IDs are ignored.";
            case MessageScannerOption.FORCE_OPEN:
                return "Force open, ignoring locks and keys.";
            case MessageScannerOption.FORCE_CLOSE:
                return "Closes bound doors.";
            case MessageScannerOption.RESET_CODE:
                return "Clears the code; the next entry sets a new one.";
            case MessageScannerOption.REDSTONE_SCAN_FAIL:
                return "Card refused.";
            case MessageScannerOption.REDSTONE_SCAN_SUCCESS:
                return "Access granted.";
            case MessageScannerOption.REDSTONE_MATCH_FAIL:
                return "Wrong holder.";
            case MessageScannerOption.REDSTONE_MATCH_SUCCESS:
                return "Holder matched.";
            case MessageScannerOption.REDSTONE_KEY_FAIL:
                return "No assigned key.";
            case MessageScannerOption.REDSTONE_KEY_SUCCESS:
                return "Assigned key found.";
            case MessageScannerOption.REDSTONE_BIOMETRIC_FAIL:
                return "No assigned ID.";
            case MessageScannerOption.REDSTONE_BIOMETRIC_SUCCESS:
                return "Assigned ID found.";
            case MessageScannerOption.REDSTONE_LOCKOUT:
                return "Lockout starts.";
            default:
                return "";
        }
    }

    private String trim(String text, int maxWidth) {
        if (fontRenderer.getStringWidth(text) <= maxWidth) return text;
        String cut = text;
        while (!cut.isEmpty() && fontRenderer.getStringWidth(cut + "...") > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "...";
    }

    private void drawScrollbar(int x, int y, int height, int count, int rowHeight, int scroll) {
        int max = Math.max(0, count * rowHeight - height);
        if (max <= 0) return;

        drawRect(x, y, x + SCROLL_WIDTH, y + height, 0xFF1B1B1E);

        int thumb = Math.max(14, height * height / (count * rowHeight));
        int travel = height - thumb;
        int offset = (int) ((long) scroll * travel / max);
        drawRect(x, y + offset, x + SCROLL_WIDTH, y + offset + thumb, 0xFFB4B4B4);
    }

    private void drawFooter(int mouseX, int mouseY) {
        drawRect(left + 12, top + 152, left + PANEL_WIDTH - 12, top + 153, RULE);
        drawPageArrows(mouseX, mouseY);

        String hint;
        int colour = MUTED;
        if (page == 0) {
            hint = "Click a key or ID to move it - ESC to close";
        } else if (page == 2) {
            hint = "Each ON event pulses every bound Redstone Gate";
        } else if (lockedOut()) {
            hint = "Lockout active - disable Lockout mode";
            colour = WARNING;
        } else if (doorsMoving()) {
            hint = "Doors are moving - wait";
            colour = WARNING;
        } else {
            hint = "Changes apply to this scanner and its doors";
        }
        drawCenteredString(fontRenderer, hint, left + PANEL_WIDTH / 2, top + 164, colour);
        drawCenteredString(fontRenderer, (page + 1) + "/" + PAGE_COUNT,
                left + PANEL_WIDTH / 2, top + 180, DIM);
    }

    private void drawPageArrows(int mouseX, int mouseY) {
        drawArrow(left + 12, top + ARROW_Y, false, mouseX, mouseY);
        drawArrow(left + PANEL_WIDTH - 12 - ARROW_SIZE, top + ARROW_Y, true, mouseX, mouseY);
    }

    private void drawArrow(int x, int y, boolean right, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + ARROW_SIZE
                && mouseY >= y && mouseY < y + ARROW_SIZE;
        drawRect(x, y, x + ARROW_SIZE, y + ARROW_SIZE, hovered ? HOVER : 0xFF232326);
        drawRect(x, y, x + ARROW_SIZE, y + 1, RULE);
        drawRect(x, y + ARROW_SIZE - 1, x + ARROW_SIZE, y + ARROW_SIZE, 0xFF151517);

        int centreX = x + ARROW_SIZE / 2;
        int centreY = y + ARROW_SIZE / 2;
        for (int i = 0; i < 5; i++) {
            int dx = right ? 4 - i : i - 4;
            drawRect(centreX + dx, centreY - i, centreX + dx + 1, centreY + 1 + i, COLOUR);
        }
    }

    /** One row: a private key or a biometric identity. */
    private static final class Entry {

        final boolean biometric;
        final String label;
        final String detail;
        final String value;

        private Entry(boolean biometric, String label, String detail, String value) {
            this.biometric = biometric;
            this.label = label;
            this.detail = detail;
            this.value = value;
        }

        static Entry key(PrivateKeys.Key key) {
            return new Entry(false, key.name, key.serial, key.serial);
        }

        static Entry identity(BiometricId id) {
            return new Entry(true, Biometrics.label(id.name), shortId(id.uuid), id.uuid);
        }

        private static String shortId(String uuid) {
            return uuid.length() > 8 ? uuid.substring(0, 8) : uuid;
        }
    }
}
