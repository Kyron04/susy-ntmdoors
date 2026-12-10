// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.item.ItemDeveloperKeycard;
import com.ntmdoors.item.ItemOperatorKeycard;
import com.ntmdoors.network.MessageDampenerArea;
import com.ntmdoors.network.MessageDampenerKey;
import com.ntmdoors.network.MessageDampenerOption;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.tile.TileEntityCognitiveDampener;
import com.ntmdoors.tile.TileEntityCognitiveDampener.BiometricId;
import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;
import com.ntmdoors.util.Biometrics;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Cognitive Dampener console. Page one transfers private keys and biometric identities from the
 * carried Operator Keycard; page two holds the master, access and status-effect toggles. Compact
 * dampeners get a third page that selects the 5x5x5 volume their effects apply to.
 */
@SideOnly(Side.CLIENT)
public class GuiCognitiveDampener extends GuiScreen {

    private static final int PANEL_WIDTH = 344;
    private static final int PANEL_HEIGHT = 196;
    private static final int NORMAL_PAGE_COUNT = 2;

    private static final int LIST_TOP = 46;
    private static final int LIST_HEIGHT = 102;
    private static final int ROW_HEIGHT = 22;
    private static final int LIST_WIDTH = 150;
    private static final int LEFT_X = 12;
    private static final int RIGHT_X = 182;
    private static final int SCROLL_WIDTH = 3;

    private static final int OPTION_TOP = 46;
    private static final int OPTION_HEIGHT = 24;
    private static final int OPTION_AREA = 102;
    private static final int PILL_WIDTH = 54;
    private static final int PILL_HEIGHT = 14;

    private static final int ARROW_SIZE = 18;
    private static final int ARROW_Y = 159;

    /** Bound Area page: one 5x5 footprint grid, depth shown as opacity. */
    private static final int AREA_GRID_X = 24;
    private static final int AREA_GRID_Y = 46;
    private static final int AREA_CELL = 20;
    private static final int AREA_ACTION_X = 136;
    private static final int AREA_FULL_Y = 112;
    private static final int AREA_CLEAR_Y = 132;
    private static final int AREA_ACTION_WIDTH = 100;
    private static final int AREA_ACTION_HEIGHT = 16;
    private static final int AREA_FILL = 0x00E85A1E;
    private static final int AREA_CENTRE_EDGE = 0xFF6A1A08;
    private static final int AREA_CENTRE = 0xFFFF7A2A;

    private static final int[] SETTINGS_OPTIONS = {
            MessageDampenerOption.ENABLED,
            MessageDampenerOption.MATCH_HOLDER,
            MessageDampenerOption.IGNORE_KEYS,
            MessageDampenerOption.IGNORE_IDS,
            MessageDampenerOption.EFFECT_BLINDNESS,
            MessageDampenerOption.EFFECT_SLOWNESS,
            MessageDampenerOption.EFFECT_MINING_FATIGUE,
            MessageDampenerOption.EFFECT_NAUSEA,
            MessageDampenerOption.EFFECT_WEAKNESS,
            MessageDampenerOption.EFFECT_HUNGER,
            MessageDampenerOption.EFFECT_CHAOS
    };

    /** The compact plate adds its own redstone binding switch to the settings page. */
    private static final int[] COMPACT_SETTINGS_OPTIONS = {
            MessageDampenerOption.ENABLED,
            MessageDampenerOption.MATCH_HOLDER,
            MessageDampenerOption.IGNORE_KEYS,
            MessageDampenerOption.IGNORE_IDS,
            MessageDampenerOption.EFFECT_BLINDNESS,
            MessageDampenerOption.EFFECT_SLOWNESS,
            MessageDampenerOption.EFFECT_MINING_FATIGUE,
            MessageDampenerOption.EFFECT_NAUSEA,
            MessageDampenerOption.EFFECT_WEAKNESS,
            MessageDampenerOption.EFFECT_HUNGER,
            MessageDampenerOption.EFFECT_CHAOS,
            MessageDampenerOption.REDSTONE_ACTIVITIES
    };

    private static final int COLOUR = 0xFFE8E8E8;
    private static final int MUTED = 0xFFAFAFAF;
    private static final int DIM = 0xFF8A8A8A;
    private static final int HEADING = 0xFFDCDCDC;
    private static final int HOVER = 0xFF3A3D42;
    private static final int RULE = 0xFF4A4A4E;

    private final BlockPos pos;

    private int left;
    private int top;
    private int page;
    private int scrollLeft;
    private int scrollRight;
    private int scrollOptions;
    private int lastMouseX;
    private int lastMouseY;

    public GuiCognitiveDampener(BlockPos pos) {
        this.pos = pos;
    }

    /** True when this screen is already open for the same dampener. */
    public boolean isFor(BlockPos pos) {
        return this.pos.equals(pos);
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
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // ------------------------------------------------------------ data

    private TileEntityCognitiveDampener dampener() {
        TileEntity te = mc.world == null ? null : mc.world.getTileEntity(pos);
        return te instanceof TileEntityCognitiveDampener ? (TileEntityCognitiveDampener) te : null;
    }

    /** The compact variant, or null when this console belongs to a full dampener. */
    private TileEntityCompactCognitiveDampener compact() {
        TileEntity te = mc.world == null ? null : mc.world.getTileEntity(pos);
        return te instanceof TileEntityCompactCognitiveDampener
                ? (TileEntityCompactCognitiveDampener) te : null;
    }

    private int pageCount() {
        return compact() == null ? NORMAL_PAGE_COUNT : NORMAL_PAGE_COUNT + 1;
    }

    private int[] settingsOptions() {
        return compact() == null ? SETTINGS_OPTIONS : COMPACT_SETTINGS_OPTIONS;
    }

    private boolean optionValue(int option) {
        TileEntityCognitiveDampener dampener = dampener();
        switch (option) {
            case MessageDampenerOption.ENABLED:
                return dampener == null || dampener.isEnabled();
            case MessageDampenerOption.MATCH_HOLDER:
                return dampener == null || dampener.isMatchHolder();
            case MessageDampenerOption.IGNORE_KEYS:
                return dampener != null && dampener.isIgnoreKeys();
            case MessageDampenerOption.IGNORE_IDS:
                return dampener != null && dampener.isIgnoreIds();
            case MessageDampenerOption.EFFECT_BLINDNESS:
                return dampener == null
                        || dampener.isEffectEnabled(TileEntityCognitiveDampener.EFFECT_BLINDNESS);
            case MessageDampenerOption.EFFECT_SLOWNESS:
                return dampener == null
                        || dampener.isEffectEnabled(TileEntityCognitiveDampener.EFFECT_SLOWNESS);
            case MessageDampenerOption.EFFECT_MINING_FATIGUE:
                return dampener == null
                        || dampener.isEffectEnabled(TileEntityCognitiveDampener.EFFECT_MINING_FATIGUE);
            case MessageDampenerOption.EFFECT_NAUSEA:
                return dampener == null
                        || dampener.isEffectEnabled(TileEntityCognitiveDampener.EFFECT_NAUSEA);
            case MessageDampenerOption.EFFECT_WEAKNESS:
                return dampener == null
                        || dampener.isEffectEnabled(TileEntityCognitiveDampener.EFFECT_WEAKNESS);
            case MessageDampenerOption.EFFECT_HUNGER:
                return dampener == null
                        || dampener.isEffectEnabled(TileEntityCognitiveDampener.EFFECT_HUNGER);
            case MessageDampenerOption.EFFECT_CHAOS:
                return dampener != null
                        && dampener.isEffectEnabled(TileEntityCognitiveDampener.EFFECT_CHAOS);
            case MessageDampenerOption.REDSTONE_ACTIVITIES: {
                TileEntityCompactCognitiveDampener compact = compact();
                return compact != null && compact.isRedstoneActivities();
            }
            default:
                return false;
        }
    }

    private List<Entry> assigned() {
        TileEntityCognitiveDampener dampener = dampener();
        if (dampener == null) return Collections.emptyList();

        List<Entry> out = new ArrayList<>();
        for (BiometricId id : dampener.getAssignedIds()) out.add(Entry.identity(id));
        for (PrivateKeys.Key key : dampener.getAssignedKeys()) out.add(Entry.key(key));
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

    /** The console can be opened with the card in the inventory, so search the whole inventory. */
    private ItemStack operatorCard() {
        return HeldItems.findInInventory(mc.player, ItemOperatorKeycard.class);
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
            scrollOptions += wheel > 0 ? -OPTION_HEIGHT : OPTION_HEIGHT;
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
            } else if (page == 1) {
                int option = settingsOptionAt(mouseX, mouseY);
                if (option >= 0) {
                    ModNetwork.INSTANCE.sendToServer(
                            new MessageDampenerOption(pos, option, !optionValue(option)));
                    return;
                }
            }
        }

        if (page == 2 && (mouseButton == 0 || mouseButton == 1)) {
            int cell = areaCellAt(mouseX, mouseY);
            if (cell >= 0) {
                int[] depths = currentDepths();
                int centre = TileEntityCompactCognitiveDampener.CENTER
                        + TileEntityCompactCognitiveDampener.CENTER
                        * TileEntityCompactCognitiveDampener.GRID_SIZE;
                if (mouseButton == 0) {
                    depths[cell] = Math.min(TileEntityCompactCognitiveDampener.MAX_DEPTH,
                            depths[cell] + 1);
                    if (depths[centre] < 1) depths[centre] = 1;
                    sendAreaDepths(depths);
                } else {
                    if (depths[cell] <= 0) return;
                    depths[cell] = Math.max(0, depths[cell] - 1);
                    if (cell == centre) depths[cell] = Math.max(1, depths[cell]);
                    sendAreaDepths(depths);
                }
                return;
            }

            if (mouseButton == 0) {
                int action = areaActionAt(mouseX, mouseY);
                if (action == 0) {
                    int[] depths = new int[TileEntityCompactCognitiveDampener.GRID_SIZE
                            * TileEntityCompactCognitiveDampener.GRID_SIZE];
                    Arrays.fill(depths, TileEntityCompactCognitiveDampener.MAX_DEPTH);
                    sendAreaDepths(depths);
                    return;
                }
                if (action == 1) {
                    ModNetwork.INSTANCE.sendToServer(
                            new MessageDampenerArea(pos, true, new byte[0]));
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    private void send(Entry entry, boolean assign) {
        ModNetwork.INSTANCE.sendToServer(
                new MessageDampenerKey(pos, entry.value, assign, entry.biometric));
    }

    // ------------------------------------------------------------ bound area

    private int[] currentDepths() {
        int[] depths = new int[TileEntityCompactCognitiveDampener.GRID_SIZE
                * TileEntityCompactCognitiveDampener.GRID_SIZE];
        TileEntityCompactCognitiveDampener compact = compact();
        if (compact == null || !compact.hasArea()) return depths;
        for (int v = 0; v < TileEntityCompactCognitiveDampener.GRID_SIZE; v++) {
            for (int u = 0; u < TileEntityCompactCognitiveDampener.GRID_SIZE; u++) {
                depths[u + v * TileEntityCompactCognitiveDampener.GRID_SIZE] =
                        compact.getAreaDepth(u, v);
            }
        }
        return depths;
    }

    private void sendAreaDepths(int[] depths) {
        byte[] bytes = new byte[depths.length];
        for (int i = 0; i < depths.length; i++) bytes[i] = (byte) depths[i];
        ModNetwork.INSTANCE.sendToServer(new MessageDampenerArea(pos, false, bytes));
    }

    /** Grid index u + v*GRID_SIZE, or -1 when the mouse is outside the 5x5 footprint. */
    private int areaCellAt(int mouseX, int mouseY) {
        int x = mouseX - (left + AREA_GRID_X);
        int y = mouseY - (top + AREA_GRID_Y);
        int size = AREA_CELL * TileEntityCompactCognitiveDampener.GRID_SIZE;
        if (x < 0 || y < 0 || x >= size || y >= size) return -1;
        return x / AREA_CELL + (y / AREA_CELL) * TileEntityCompactCognitiveDampener.GRID_SIZE;
    }

    private int areaActionAt(int mouseX, int mouseY) {
        int x = left + AREA_ACTION_X;
        if (mouseX >= x && mouseX < x + AREA_ACTION_WIDTH) {
            if (mouseY >= top + AREA_FULL_Y && mouseY < top + AREA_FULL_Y + AREA_ACTION_HEIGHT) {
                return 0;
            }
            if (mouseY >= top + AREA_CLEAR_Y && mouseY < top + AREA_CLEAR_Y + AREA_ACTION_HEIGHT) {
                return 1;
            }
        }
        return -1;
    }

    private void changePage(int delta) {
        int count = pageCount();
        page = (page + delta + count) % count;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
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
        int[] options = settingsOptions();
        int clamped = clampOptionsScroll(scrollOptions, options.length);
        int row = (mouseY - (top + OPTION_TOP) + clamped) / OPTION_HEIGHT;
        return row >= 0 && row < options.length ? options[row] : -1;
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
        page = Math.min(page, pageCount() - 1);
        drawDefaultBackground();

        drawRect(left - 1, top - 1, left + PANEL_WIDTH + 1, top + PANEL_HEIGHT + 1, COLOUR);
        drawRect(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFF111111);
        drawRect(left + 1, top + 1, left + PANEL_WIDTH - 1, top + PANEL_HEIGHT - 1, 0xFF2B2B2E);
        drawRect(left + 1, top + 1, left + PANEL_WIDTH - 1, top + 2, 0xFF3C3C40);

        if (page == 0) drawKeysPage(mouseX, mouseY);
        else if (page == 1) drawOptionsPage(mouseX, mouseY);
        else drawAreaPage(mouseX, mouseY);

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
                operatorCard().isEmpty() ? "carry an Operator Keycard" : "nothing available");
        drawScrollbar(LEFT_X + LIST_WIDTH + 2, top + LIST_TOP, LIST_HEIGHT,
                assigned.size(), ROW_HEIGHT, scrollLeft);
        drawScrollbar(RIGHT_X + LIST_WIDTH + 2, top + LIST_TOP, LIST_HEIGHT,
                available.size(), ROW_HEIGHT, scrollRight);
    }

    private void drawOptionsPage(int mouseX, int mouseY) {
        drawTitle("SETTINGS");
        drawString(fontRenderer, "TOGGLES", left + 12, top + 29, HEADING);
        drawRect(left + 12, top + 40, left + PANEL_WIDTH - 12, top + 41, RULE);

        int[] options = settingsOptions();
        scrollOptions = clampOptionsScroll(scrollOptions, options.length);
        GuiClip.begin(left + 8, top + OPTION_TOP, PANEL_WIDTH - 16, OPTION_AREA);
        for (int i = 0; i < options.length; i++) {
            int y = top + OPTION_TOP + i * OPTION_HEIGHT - scrollOptions;
            if (y + OPTION_HEIGHT < top + OPTION_TOP || y > top + OPTION_TOP + OPTION_AREA) continue;
            drawOption(options[i], i, y, mouseX, mouseY, scrollOptions);
        }
        GuiClip.end();
        drawScrollbar(left + PANEL_WIDTH - 8, top + OPTION_TOP, OPTION_AREA,
                options.length, OPTION_HEIGHT, scrollOptions);
    }

    private void drawAreaPage(int mouseX, int mouseY) {
        TileEntityCompactCognitiveDampener compact = compact();
        boolean bound = compact != null && compact.hasArea();
        int[] depths = currentDepths();
        int selected = 0;
        for (int depth : depths) selected += depth;

        drawTitle(bound ? selected + " blocks" : "UNBOUND");
        drawString(fontRenderer, "MAX 5 x 5 x 5", left + 24, top + 29, HEADING);
        drawRect(left + 12, top + 40, left + PANEL_WIDTH - 12, top + 41, RULE);

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        for (int v = 0; v < TileEntityCompactCognitiveDampener.GRID_SIZE; v++) {
            for (int u = 0; u < TileEntityCompactCognitiveDampener.GRID_SIZE; u++) {
                int x = left + AREA_GRID_X + u * AREA_CELL;
                int y = top + AREA_GRID_Y + v * AREA_CELL;
                drawAreaCell(x, y,
                        depths[u + v * TileEntityCompactCognitiveDampener.GRID_SIZE],
                        mouseX, mouseY);
            }
        }

        // The plate sits at the centre of the footprint, regardless of selected depths.
        int centreX = left + AREA_GRID_X
                + TileEntityCompactCognitiveDampener.CENTER * AREA_CELL + AREA_CELL / 2;
        int centreY = top + AREA_GRID_Y
                + TileEntityCompactCognitiveDampener.CENTER * AREA_CELL + AREA_CELL / 2;
        drawRect(centreX - 3, centreY - 3, centreX + 4, centreY + 4, AREA_CENTRE_EDGE);
        drawRect(centreX - 2, centreY - 2, centreX + 3, centreY + 3, AREA_CENTRE);
        GlStateManager.disableBlend();

        drawString(fontRenderer, "LEFT CLICK +1 DEPTH", left + 136, top + 52, COLOUR);
        drawString(fontRenderer, "RIGHT CLICK -1 DEPTH", left + 136, top + 64, COLOUR);
        drawString(fontRenderer, "OPACITY = DEPTH", left + 136, top + 76, MUTED);
        drawString(fontRenderer, "CENTER DOT = DAMPENER", left + 136, top + 88, MUTED);
        drawString(fontRenderer, "SELECTED: " + selected, left + 136, top + 100, MUTED);

        drawActionButton(AREA_ACTION_X, AREA_FULL_Y, AREA_ACTION_WIDTH,
                "Full 5x5x5", areaActionAt(mouseX, mouseY) == 0);
        drawActionButton(AREA_ACTION_X, AREA_CLEAR_Y, AREA_ACTION_WIDTH,
                "Clear", areaActionAt(mouseX, mouseY) == 1);
    }

    private void drawAreaCell(int x, int y, int depth, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + AREA_CELL
                && mouseY >= y && mouseY < y + AREA_CELL;
        drawRect(x, y, x + AREA_CELL, y + AREA_CELL, hovered ? 0xFF2A2D32 : 0xFF1B1B1E);

        if (depth > 0) {
            int alpha = Math.min(210, 55 + depth * 31);
            int colour = (alpha << 24) | AREA_FILL;
            drawRect(x + 1, y + 1, x + AREA_CELL - 1, y + AREA_CELL - 1, colour);
        }

        drawRect(x, y, x + AREA_CELL, y + 1, RULE);
        drawRect(x, y, x + 1, y + AREA_CELL, RULE);
        drawRect(x + AREA_CELL - 1, y, x + AREA_CELL, y + AREA_CELL, RULE);
        drawRect(x, y + AREA_CELL - 1, x + AREA_CELL, y + AREA_CELL, RULE);
        drawString(fontRenderer, String.valueOf(depth), x + 2, y + 2,
                depth > 0 ? 0xFFFFFFFF : 0xFF6A6A6A);
    }

    private void drawActionButton(int x, int y, int width, String label, boolean hovered) {
        int ax = left + x;
        drawRect(ax, top + y, ax + width, top + y + AREA_ACTION_HEIGHT,
                hovered ? HOVER : 0xFF232326);
        drawRect(ax, top + y, ax + width, top + y + 1, RULE);
        drawRect(ax, top + y + AREA_ACTION_HEIGHT - 1, ax + width,
                top + y + AREA_ACTION_HEIGHT, 0xFF151517);
        drawCenteredString(fontRenderer, label, ax + width / 2, top + y + 4, COLOUR);
    }

    private void drawTitle(String rightLabel) {
        drawString(fontRenderer, "COGNITIVE DAMPENER", left + 12, top + 10, COLOUR);
        drawString(fontRenderer, rightLabel,
                left + PANEL_WIDTH - 12 - fontRenderer.getStringWidth(rightLabel), top + 10, MUTED);
        drawRect(left + 12, top + 22, left + PANEL_WIDTH - 12, top + 23, RULE);
    }

    private void drawHeadings() {
        drawString(fontRenderer, "ASSIGNED KEYS/IDS", left + LEFT_X, top + 29, HEADING);
        drawString(fontRenderer, "AVAILABLE KEYS/IDS", left + RIGHT_X, top + 29, DIM);
        drawRect(left + 12, top + 40, left + PANEL_WIDTH - 12, top + 41, RULE);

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
                    && mouseY >= Math.max(y, rowY)
                    && mouseY < Math.min(y + LIST_HEIGHT, rowY + ROW_HEIGHT - 2);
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
    private void drawOption(int option, int index, int y, int mouseX, int mouseY, int scroll) {
        boolean on = optionValue(option);
        boolean hovered = inOption(index, mouseX, mouseY, scroll, settingsOptions().length);
        if (hovered) {
            drawRect(left + 8, y - 3, left + PANEL_WIDTH - 8, y + OPTION_HEIGHT - 5, 0xFF232326);
        }

        drawString(fontRenderer, optionLabel(option), left + 16, y, COLOUR);
        drawString(fontRenderer, optionHint(option), left + 16, y + 10, MUTED);

        int x = left + PANEL_WIDTH - 12 - PILL_WIDTH;
        int pillY = y + 1;
        int fill = on ? 0xFF344434 : 0xFF3A3030;
        int edge = on ? 0xFF7FA87F : 0xFF8A6A6A;
        int text = on ? 0xFFD6F0D6 : 0xFFE6C8C8;
        drawRect(x, pillY, x + PILL_WIDTH, pillY + PILL_HEIGHT, fill);
        drawRect(x, pillY, x + PILL_WIDTH, pillY + 1, edge);
        drawRect(x, pillY + PILL_HEIGHT - 1, x + PILL_WIDTH, pillY + PILL_HEIGHT,
                on ? 0xFF223022 : 0xFF241C1C);
        drawCenteredString(fontRenderer, on ? "ON" : "OFF", x + PILL_WIDTH / 2, pillY + 3, text);
    }

    private static String optionLabel(int option) {
        switch (option) {
            case MessageDampenerOption.ENABLED:
                return "Enabled";
            case MessageDampenerOption.MATCH_HOLDER:
                return "Match user";
            case MessageDampenerOption.IGNORE_KEYS:
                return "Ignore private keys";
            case MessageDampenerOption.IGNORE_IDS:
                return "Ignore biometric IDs";
            case MessageDampenerOption.EFFECT_BLINDNESS:
                return "Blindness";
            case MessageDampenerOption.EFFECT_SLOWNESS:
                return "Slowness";
            case MessageDampenerOption.EFFECT_MINING_FATIGUE:
                return "Mining fatigue";
            case MessageDampenerOption.EFFECT_NAUSEA:
                return "Nausea";
            case MessageDampenerOption.EFFECT_WEAKNESS:
                return "Weakness";
            case MessageDampenerOption.EFFECT_HUNGER:
                return "Hunger";
            case MessageDampenerOption.EFFECT_CHAOS:
                return "Chaos";
            case MessageDampenerOption.REDSTONE_ACTIVITIES:
                return "Redstone Activities";
            default:
                return "";
        }
    }

    private static String optionHint(int option) {
        switch (option) {
            case MessageDampenerOption.ENABLED:
                return "Master switch for the dampener.";
            case MessageDampenerOption.MATCH_HOLDER:
                return "Biometric cards only work for their owner.";
            case MessageDampenerOption.IGNORE_KEYS:
                return "Assigned private keys no longer bypass.";
            case MessageDampenerOption.IGNORE_IDS:
                return "Assigned biometric IDs no longer bypass.";
            case MessageDampenerOption.EFFECT_BLINDNESS:
                return "Darkens the player's view.";
            case MessageDampenerOption.EFFECT_SLOWNESS:
                return "Reduces movement speed.";
            case MessageDampenerOption.EFFECT_MINING_FATIGUE:
                return "Slows mining.";
            case MessageDampenerOption.EFFECT_NAUSEA:
                return "Warps the view.";
            case MessageDampenerOption.EFFECT_WEAKNESS:
                return "Reduces attack damage.";
            case MessageDampenerOption.EFFECT_HUNGER:
                return "Drains food.";
            case MessageDampenerOption.EFFECT_CHAOS:
                return "Kills after 2 minutes; Shroud negates it.";
            case MessageDampenerOption.REDSTONE_ACTIVITIES:
                return "A powered linked gate activates the field.";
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
        if (page == 0) hint = "Click a key or ID to move it - ESC to close";
        else if (page == 1) hint = "Changes apply to this dampener";
        else hint = "Left click adds depth, right click removes it";
        drawCenteredString(fontRenderer, hint, left + PANEL_WIDTH / 2, top + 164, MUTED);
        drawCenteredString(fontRenderer, (page + 1) + "/" + pageCount(),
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
