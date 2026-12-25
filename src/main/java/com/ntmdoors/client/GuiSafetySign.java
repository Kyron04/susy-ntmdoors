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
 * Live editor for a wall-mounted safety sign. The preview uses the exact template texture and the
 * same four-line, centred body layout as the world renderer, so the player sees the finished plate
 * while typing. Four vanilla text fields hold up to sixteen characters each; DONE sends the lines
 * to the server, ESC cancels without saving.
 */
@SideOnly(Side.CLIENT)
public class GuiSafetySign extends GuiScreen {

    private static final int PANEL_WIDTH = 348;
    private static final int PANEL_HEIGHT = 236;
    private static final float MAX_GUI_SCALE = 1.35F;

    private static final int PREVIEW_X = 16;
    private static final int PREVIEW_Y = 32;
    private static final int PREVIEW_WIDTH = 200;
    private static final int PREVIEW_HEIGHT = 154;
    // The 4:3 printed face sits centred inside the preview's 0.5 px (here 7 screen px) steel frame.
    private static final int FACE_WIDTH = 186;
    private static final int FACE_HEIGHT = 140;
    private static final int FACE_X = PREVIEW_X + (PREVIEW_WIDTH - FACE_WIDTH) / 2;
    private static final int FACE_Y = PREVIEW_Y + (PREVIEW_HEIGHT - FACE_HEIGHT) / 2;

    private static final int FIELD_X = 224;
    private static final int FIELD_WIDTH = 112;
    private static final int FIELD_HEIGHT = 18;
    private static final int FIELD_TOP = 44;
    private static final int FIELD_STEP = 26;
    private static final int BUTTON_WIDTH = 112;
    private static final int BUTTON_HEIGHT = 20;
    private static final int DONE_Y = 150;
    private static final int CANCEL_Y = 174;

    private static final int COLOUR = 0xFFE8E8E8;
    private static final int MUTED = 0xFFAFAFAF;
    private static final int DIM = 0xFF8A8A8A;
    private static final int RULE = 0xFF4A4A4E;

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
                Math.min((width - 8F) / PANEL_WIDTH, (height - 8F) / PANEL_HEIGHT)));
        screenLeft = Math.round((width - PANEL_WIDTH * guiScale) * 0.5F);
        screenTop = Math.round((height - PANEL_HEIGHT * guiScale) * 0.5F);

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
            field.setTextColor(COLOUR);
            field.setDisabledTextColour(DIM);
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

    private static boolean inRect(int x, int y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        int bx = toBaseX(mouseX);
        int by = toBaseY(mouseY);
        if (mouseButton == 0) {
            if (inRect(bx, by, FIELD_X, DONE_Y, BUTTON_WIDTH, BUTTON_HEIGHT)) {
                save();
                return;
            }
            if (inRect(bx, by, FIELD_X, CANCEL_Y, BUTTON_WIDTH, BUTTON_HEIGHT)) {
                mc.displayGuiScreen(null);
                return;
            }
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

        drawPanel();
        drawSignPreview(currentLines());
        drawPreviewHelp();
        drawTextColumn();
        if (fields != null) {
            for (GuiTextField field : fields) field.drawTextBox();
        }
        drawButton(bx, by, DONE_Y, "DONE");
        drawButton(bx, by, CANCEL_Y, "CANCEL");
        drawCenteredString(fontRenderer, "ENTER saves", FIELD_X + BUTTON_WIDTH / 2, 204, DIM);
        drawCenteredString(fontRenderer, "ESC cancels", FIELD_X + BUTTON_WIDTH / 2, 216, DIM);

        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private void drawPanel() {
        drawRect(-1, -1, PANEL_WIDTH + 1, PANEL_HEIGHT + 1, COLOUR);
        drawRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT, 0xFF111111);
        drawRect(1, 1, PANEL_WIDTH - 1, PANEL_HEIGHT - 1, 0xFF2B2B2E);
        drawRect(1, 1, PANEL_WIDTH - 1, 22, 0xFF232326);
        drawRect(1, 22, PANEL_WIDTH - 1, 23, RULE);

        drawString(fontRenderer, "EDIT SAFETY SIGN", 12, 8, COLOUR);

        String label = template.getLabel();
        int chipWidth = fontRenderer.getStringWidth(label) + 12;
        int chipLeft = PANEL_WIDTH - 10 - chipWidth;
        drawRect(chipLeft - 1, 4, chipLeft + chipWidth + 1, 19, 0xFF0D0E0F);
        drawRect(chipLeft, 5, chipLeft + chipWidth, 18, 0xFF000000 | template.getHeaderColor());
        drawCenteredString(fontRenderer, label, chipLeft + chipWidth / 2, 8,
                0xFF000000 | template.getLabelColor());
    }

    private void drawSignPreview(String[] lines) {
        drawRect(PREVIEW_X + 2, PREVIEW_Y + 2, PREVIEW_X + PREVIEW_WIDTH + 2,
                PREVIEW_Y + PREVIEW_HEIGHT + 2, 0x55000000);
        drawRect(PREVIEW_X - 1, PREVIEW_Y - 1, PREVIEW_X + PREVIEW_WIDTH + 1,
                PREVIEW_Y + PREVIEW_HEIGHT + 1, 0xFF0A0B0C);
        drawRect(PREVIEW_X, PREVIEW_Y, PREVIEW_X + PREVIEW_WIDTH, PREVIEW_Y + PREVIEW_HEIGHT,
                0xFF4A5056);
        drawRect(PREVIEW_X, PREVIEW_Y, PREVIEW_X + PREVIEW_WIDTH, PREVIEW_Y + 2, 0xFF9AA1A8);
        drawRect(PREVIEW_X, PREVIEW_Y, PREVIEW_X + 2, PREVIEW_Y + PREVIEW_HEIGHT, 0xFF7C838A);
        drawRect(PREVIEW_X, PREVIEW_Y + PREVIEW_HEIGHT - 2, PREVIEW_X + PREVIEW_WIDTH,
                PREVIEW_Y + PREVIEW_HEIGHT, 0xFF2B2F33);
        drawRect(PREVIEW_X + PREVIEW_WIDTH - 2, PREVIEW_Y, PREVIEW_X + PREVIEW_WIDTH,
                PREVIEW_Y + PREVIEW_HEIGHT, 0xFF34393E);
        drawRect(FACE_X - 1, FACE_Y - 1, FACE_X + FACE_WIDTH + 1, FACE_Y + FACE_HEIGHT + 1,
                0xFF111315);

        mc.getTextureManager().bindTexture(RenderSafetySign.faceTexture(template));
        GlStateManager.color(1F, 1F, 1F, 1F);
        drawModalRectWithCustomSizedTexture(FACE_X, FACE_Y, 0F, 0F, FACE_WIDTH, FACE_HEIGHT,
                SafetySignLayout.TEXTURE_WIDTH, SafetySignLayout.TEXTURE_HEIGHT);

        float previewScale = SafetySignLayout.previewFontScale(FACE_WIDTH);
        int colour = 0xFF000000 | template.getTextColor();
        GlStateManager.pushMatrix();
        GlStateManager.translate(FACE_X + FACE_WIDTH * 0.5F,
                FACE_Y + FACE_HEIGHT * SafetySignLayout.BODY_CENTER_V, 0F);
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

    private void drawPreviewHelp() {
        int x = PREVIEW_X;
        int y = PREVIEW_Y + PREVIEW_HEIGHT + 8;
        drawString(fontRenderer, "4 lines, 16 characters each.", x, y, MUTED);
        drawString(fontRenderer, "Blank body allowed.", x, y + 12, MUTED);
        drawString(fontRenderer, "Anyone can right-click to edit.", x, y + 24, MUTED);
    }

    private void drawTextColumn() {
        drawString(fontRenderer, "BODY TEXT", FIELD_X, 32, 0xFFDCDCDC);
    }

    private void drawButton(int mouseX, int mouseY, int y, String label) {
        boolean hover = inRect(mouseX, mouseY, FIELD_X, y, BUTTON_WIDTH, BUTTON_HEIGHT);
        drawRect(FIELD_X, y, FIELD_X + BUTTON_WIDTH, y + BUTTON_HEIGHT, COLOUR);
        drawRect(FIELD_X + 1, y + 1, FIELD_X + BUTTON_WIDTH - 1, y + BUTTON_HEIGHT - 1,
                0xFF111111);
        drawRect(FIELD_X + 2, y + 2, FIELD_X + BUTTON_WIDTH - 2, y + BUTTON_HEIGHT - 2,
                hover ? 0xFF3C3C40 : 0xFF1B1B1E);
        drawCenteredString(fontRenderer, label, FIELD_X + BUTTON_WIDTH / 2,
                y + (BUTTON_HEIGHT - 8) / 2, hover ? 0xFFFFFFFF : COLOUR);
    }
}
