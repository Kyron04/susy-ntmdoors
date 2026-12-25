// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.network.MessageSafetySignText;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.sign.SafetySignLayout;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.sign.SafetySignText;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

import java.io.IOException;

/**
 * Simple vanilla-style editor for a flat wall-mounted safety sign: dimmed world, a live plate
 * preview on the left, four plain text fields on the right, small Clear and Shift buttons and
 * Cancel/Done at the bottom. Clear empties every line; Shift cycles the active line. No custom
 * panel, frames or helper chrome.
 */
@SideOnly(Side.CLIENT)
public class GuiSafetySign extends GuiScreen {

    private static final int BASE_WIDTH = 520;
    private static final int BASE_HEIGHT = 280;
    private static final float MAX_GUI_SCALE = 1.5F;

    private static final int TITLE_Y = 20;
    private static final int PREVIEW_X = 78;
    private static final int PREVIEW_Y = 54;
    private static final int PREVIEW_WIDTH = 140;
    private static final int PREVIEW_HEIGHT = 105;

    private static final int FIELD_X = 258;
    private static final int FIELD_TOP = 54;
    private static final int FIELD_WIDTH = 184;
    private static final int FIELD_HEIGHT = 20;
    private static final int FIELD_STEP = 24;

    private static final int SMALL_BUTTON_X = 170;
    private static final int SMALL_BUTTON_WIDTH = 60;
    private static final int SMALL_BUTTON_HEIGHT = 20;
    private static final int CLEAR_Y = 166;
    private static final int SHIFT_Y = 190;

    private static final int BOTTOM_BUTTON_WIDTH = 160;
    private static final int BOTTOM_BUTTON_HEIGHT = 22;
    private static final int CANCEL_X = 78;
    private static final int DONE_X = 282;
    private static final int BOTTOM_BUTTON_Y = 232;

    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int BUTTON_BORDER = 0xFF20A8B8;
    private static final int BUTTON_BORDER_HOVER = 0xFF6FE6F0;
    private static final int BUTTON_FILL_HOVER = 0xFF112629;

    private final BlockPos pos;
    private final SafetySignTemplate template;
    private final String[] initialLines;

    private GuiTextField[] fields;
    private int focusedIndex;
    private int screenLeft;
    private int screenTop;
    private float guiScale = 1F;

    public GuiSafetySign(BlockPos pos, SafetySignTemplate template, String[] lines) {
        this.pos = pos;
        this.template = template == null ? SafetySignTemplate.WARNING : template;
        this.initialLines = SafetySignText.sanitizeLines(lines);
    }

    public boolean isFor(BlockPos other) {
        return pos != null && pos.equals(other);
    }

    @Override
    public void initGui() {
        super.initGui();
        guiScale = Math.max(0.5F, Math.min(MAX_GUI_SCALE,
                Math.min((width - 8F) / BASE_WIDTH, (height - 8F) / BASE_HEIGHT)));
        screenLeft = Math.round((width - BASE_WIDTH * guiScale) * 0.5F);
        screenTop = Math.round((height - BASE_HEIGHT * guiScale) * 0.5F);

        String[] seed = initialLines;
        int keepFocus = focusedIndex;
        if (fields != null) {
            seed = new String[SafetySignText.LINE_COUNT];
            for (int i = 0; i < fields.length; i++) {
                seed[i] = SafetySignText.sanitizeLine(fields[i].getText());
                if (fields[i].isFocused()) keepFocus = i;
            }
        }

        fields = new GuiTextField[SafetySignText.LINE_COUNT];
        for (int i = 0; i < fields.length; i++) {
            GuiTextField field = new GuiTextField(i, fontRenderer, FIELD_X,
                    FIELD_TOP + i * FIELD_STEP, FIELD_WIDTH, FIELD_HEIGHT);
            field.setMaxStringLength(SafetySignText.MAX_LINE_LENGTH);
            field.setEnableBackgroundDrawing(true);
            field.setTextColor(TEXT_WHITE);
            field.setDisabledTextColour(0xFF707070);
            field.setText(SafetySignText.sanitizeLine(seed[i]));
            fields[i] = field;
        }
        focusedIndex = Math.max(0, Math.min(fields.length - 1, keepFocus));
        setFocus(focusedIndex);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (fields != null) {
            for (GuiTextField field : fields) field.updateCursorCounter();
        }
    }

    private int toBaseX(int mouseX) {
        return (int) Math.floor((mouseX - screenLeft) / guiScale);
    }

    private int toBaseY(int mouseY) {
        return (int) Math.floor((mouseY - screenTop) / guiScale);
    }

    private String[] currentLines() {
        String[] lines = SafetySignText.emptyLines();
        if (fields != null) {
            for (int i = 0; i < fields.length; i++) {
                lines[i] = SafetySignText.sanitizeLine(fields[i].getText());
            }
        }
        return lines;
    }

    private void setFocus(int index) {
        if (fields == null) return;
        focusedIndex = Math.max(0, Math.min(fields.length - 1, index));
        for (int i = 0; i < fields.length; i++) {
            fields[i].setFocused(i == focusedIndex);
        }
        fields[focusedIndex].setCursorPositionEnd();
    }

    private void clearFields() {
        if (fields == null) return;
        for (GuiTextField field : fields) field.setText("");
        setFocus(0);
    }

    private static boolean inRect(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) return;
        int bx = toBaseX(mouseX);
        int by = toBaseY(mouseY);

        if (inRect(bx, by, SMALL_BUTTON_X, CLEAR_Y, SMALL_BUTTON_WIDTH, SMALL_BUTTON_HEIGHT)) {
            clearFields();
            return;
        }
        if (inRect(bx, by, SMALL_BUTTON_X, SHIFT_Y, SMALL_BUTTON_WIDTH, SMALL_BUTTON_HEIGHT)) {
            if (fields != null) setFocus((focusedIndex + 1) % fields.length);
            return;
        }
        if (inRect(bx, by, CANCEL_X, BOTTOM_BUTTON_Y, BOTTOM_BUTTON_WIDTH,
                BOTTOM_BUTTON_HEIGHT)) {
            mc.displayGuiScreen(null);
            return;
        }
        if (inRect(bx, by, DONE_X, BOTTOM_BUTTON_Y, BOTTOM_BUTTON_WIDTH, BOTTOM_BUTTON_HEIGHT)) {
            save();
            return;
        }
        if (fields != null) {
            for (int i = 0; i < fields.length; i++) {
                GuiTextField field = fields[i];
                if (inRect(bx, by, field.x, field.y, field.width, field.height)) {
                    setFocus(i);
                    field.mouseClicked(bx, by, mouseButton);
                    return;
                }
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            save();
            return;
        }
        if (keyCode == Keyboard.KEY_TAB && fields != null) {
            int step = isShiftKeyDown() ? -1 : 1;
            setFocus((focusedIndex + step + fields.length) % fields.length);
            return;
        }
        if (fields != null && fields[focusedIndex].textboxKeyTyped(typedChar, keyCode)) {
            GuiTextField field = fields[focusedIndex];
            String clean = SafetySignText.sanitizeLine(field.getText());
            if (!clean.equals(field.getText())) {
                field.setText(clean);
                field.setCursorPositionEnd();
            }
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    private void save() {
        if (pos != null) {
            ModNetwork.INSTANCE.sendToServer(new MessageSafetySignText(pos, currentLines()));
        }
        mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int bx = toBaseX(mouseX);
        int by = toBaseY(mouseY);

        GlStateManager.pushMatrix();
        GlStateManager.translate(screenLeft, screenTop, 0F);
        GlStateManager.scale(guiScale, guiScale, 1F);
        GlStateManager.color(1F, 1F, 1F, 1F);

        drawCenteredString(fontRenderer, "Edit sign message", BASE_WIDTH / 2, TITLE_Y, TEXT_WHITE);
        drawSignPreview(currentLines());
        if (fields != null) {
            for (GuiTextField field : fields) field.drawTextBox();
        }
        drawSimpleButton(bx, by, SMALL_BUTTON_X, CLEAR_Y, SMALL_BUTTON_WIDTH,
                SMALL_BUTTON_HEIGHT, "Clear");
        drawSimpleButton(bx, by, SMALL_BUTTON_X, SHIFT_Y, SMALL_BUTTON_WIDTH,
                SMALL_BUTTON_HEIGHT, "Shift");
        drawSimpleButton(bx, by, CANCEL_X, BOTTOM_BUTTON_Y, BOTTOM_BUTTON_WIDTH,
                BOTTOM_BUTTON_HEIGHT, "Cancel");
        drawSimpleButton(bx, by, DONE_X, BOTTOM_BUTTON_Y, BOTTOM_BUTTON_WIDTH,
                BOTTOM_BUTTON_HEIGHT, "Done");

        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private void drawSignPreview(String[] lines) {
        mc.getTextureManager().bindTexture(RenderSafetySign.faceTexture(template));
        GlStateManager.color(1F, 1F, 1F, 1F);
        // Source UV span is the whole 260x200 face; destination is the smaller preview rectangle.
        drawScaledCustomSizeModalRect(PREVIEW_X, PREVIEW_Y, 0F, 0F,
                SafetySignLayout.TEXTURE_WIDTH, SafetySignLayout.TEXTURE_HEIGHT,
                PREVIEW_WIDTH, PREVIEW_HEIGHT,
                SafetySignLayout.TEXTURE_WIDTH, SafetySignLayout.TEXTURE_HEIGHT);

        float previewScale = SafetySignLayout.previewFontScale(PREVIEW_WIDTH);
        int colour = 0xFF000000 | template.getTextColor();
        GlStateManager.pushMatrix();
        GlStateManager.translate(PREVIEW_X + PREVIEW_WIDTH * 0.5F,
                PREVIEW_Y + PREVIEW_HEIGHT * SafetySignLayout.BODY_CENTER_V, 0F);
        GlStateManager.scale(previewScale, previewScale, 1F);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line == null || line.isEmpty()) continue;
            int width = fontRenderer.getStringWidth(line);
            if (width <= 0) continue;
            float fit = width > SafetySignText.MAX_LINE_WIDTH
                    ? SafetySignText.MAX_LINE_WIDTH / width : 1F;
            GlStateManager.pushMatrix();
            GlStateManager.translate(0F, SafetySignText.lineY(i), 0F);
            if (fit < 1F) GlStateManager.scale(fit, 1F, 1F);
            fontRenderer.drawString(line, -width / 2, 0, colour, false);
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private void drawSimpleButton(int mouseX, int mouseY, int x, int y, int width, int height,
                                  String label) {
        boolean hover = inRect(mouseX, mouseY, x, y, width, height);
        drawRect(x, y, x + width, y + height, hover ? BUTTON_BORDER_HOVER : BUTTON_BORDER);
        drawRect(x + 1, y + 1, x + width - 1, y + height - 1,
                hover ? BUTTON_FILL_HOVER : 0xFF000000);
        drawCenteredString(fontRenderer, label, x + width / 2, y + (height - 8) / 2, TEXT_WHITE);
    }
}
