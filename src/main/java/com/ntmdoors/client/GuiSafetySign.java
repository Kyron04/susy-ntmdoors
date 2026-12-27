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
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.io.IOException;

/**
 * Simple vanilla-style editor for a flat wall-mounted safety sign: dimmed world, a live plate
 * preview on the left, two plain text fields on the right for the room plaque, four for header
 * signs or six for headerless colour signs, small Clear, Shift and Size buttons, and Cancel/Done
 * at the bottom. Clear empties
 * every line; Shift cycles the active line; Size cycles the saved text scale preset. No custom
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

    private static final int SMALL_BUTTON_X = 78;
    private static final int SMALL_BUTTON_Y = 166;
    private static final int SMALL_BUTTON_WIDTH = 64;
    private static final int SMALL_BUTTON_GAP = 4;
    private static final int SHIFT_BUTTON_X = SMALL_BUTTON_X + SMALL_BUTTON_WIDTH + SMALL_BUTTON_GAP;
    private static final int SMALL_BUTTON_HEIGHT = 20;
    private static final int SIZE_BUTTON_X = SMALL_BUTTON_X;
    private static final int SIZE_BUTTON_Y = 190;
    private static final int SIZE_BUTTON_WIDTH = SMALL_BUTTON_WIDTH * 2 + SMALL_BUTTON_GAP;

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
    private final int skinIndex;

    private GuiTextField[] fields;
    private int focusedIndex;
    private int textScale;
    private int screenLeft;
    private int screenTop;
    private float guiScale = 1F;

    public GuiSafetySign(BlockPos pos, SafetySignTemplate template, String[] lines,
                         int textScale, int skinIndex) {
        this.pos = pos;
        this.template = template == null ? SafetySignTemplate.WARNING : template;
        this.initialLines = SafetySignText.sanitizeLines(lines, this.template.getLineCount());
        this.textScale = SafetySignText.normalizeTextScale(textScale);
        this.skinIndex = this.template.normalizeSkin(skinIndex);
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

        int lineCount = template.getLineCount();
        String[] seed = initialLines;
        int keepFocus = focusedIndex;
        if (fields != null) {
            seed = new String[lineCount];
            for (int i = 0; i < fields.length && i < lineCount; i++) {
                seed[i] = SafetySignText.sanitizeLine(fields[i].getText());
                if (fields[i].isFocused()) keepFocus = i;
            }
        }

        fields = new GuiTextField[lineCount];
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
        String[] lines = SafetySignText.emptyLines(template.getLineCount());
        if (fields != null) {
            for (int i = 0; i < lines.length && i < fields.length; i++) {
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

        if (inRect(bx, by, SMALL_BUTTON_X, SMALL_BUTTON_Y, SMALL_BUTTON_WIDTH,
                SMALL_BUTTON_HEIGHT)) {
            clearFields();
            return;
        }
        if (inRect(bx, by, SHIFT_BUTTON_X, SMALL_BUTTON_Y, SMALL_BUTTON_WIDTH,
                SMALL_BUTTON_HEIGHT)) {
            if (fields != null) setFocus((focusedIndex + 1) % fields.length);
            return;
        }
        if (inRect(bx, by, SIZE_BUTTON_X, SIZE_BUTTON_Y, SIZE_BUTTON_WIDTH,
                SMALL_BUTTON_HEIGHT)) {
            textScale = SafetySignText.nextTextScale(textScale);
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
            ModNetwork.INSTANCE.sendToServer(
                    new MessageSafetySignText(pos, currentLines(), textScale));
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
        String[] lines = currentLines();
        drawSignPreview(lines, textScale);
        if (fields != null) {
            for (GuiTextField field : fields) field.drawTextBox();
        }
        drawSimpleButton(bx, by, SMALL_BUTTON_X, SMALL_BUTTON_Y, SMALL_BUTTON_WIDTH,
                SMALL_BUTTON_HEIGHT, "Clear");
        drawSimpleButton(bx, by, SHIFT_BUTTON_X, SMALL_BUTTON_Y, SMALL_BUTTON_WIDTH,
                SMALL_BUTTON_HEIGHT, "Shift");
        drawSimpleButton(bx, by, SIZE_BUTTON_X, SIZE_BUTTON_Y, SIZE_BUTTON_WIDTH,
                SMALL_BUTTON_HEIGHT, sizeButtonLabel(lines));
        drawSimpleButton(bx, by, CANCEL_X, BOTTOM_BUTTON_Y, BOTTOM_BUTTON_WIDTH,
                BOTTOM_BUTTON_HEIGHT, "Cancel");
        drawSimpleButton(bx, by, DONE_X, BOTTOM_BUTTON_Y, BOTTOM_BUTTON_WIDTH,
                BOTTOM_BUTTON_HEIGHT, "Done");

        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private String sizeButtonLabel(String[] lines) {
        int fitted = SignBodyFont.effectiveScalePercent(lines, template, textScale);
        if (fitted < textScale) return "Size: " + textScale + "% (fit " + fitted + "%)";
        return "Size: " + textScale + "%";
    }

    private void drawSignPreview(String[] lines, int scalePercent) {
        mc.getTextureManager().bindTexture(RenderSafetySign.faceTexture(template, skinIndex));
        GlStateManager.color(1F, 1F, 1F, 1F);
        // Source UV span is the whole 260x200 face; destination is the smaller preview rectangle.
        drawScaledCustomSizeModalRect(PREVIEW_X, PREVIEW_Y, 0F, 0F,
                SafetySignLayout.TEXTURE_WIDTH, SafetySignLayout.TEXTURE_HEIGHT,
                PREVIEW_WIDTH, PREVIEW_HEIGHT,
                SafetySignLayout.TEXTURE_WIDTH, SafetySignLayout.TEXTURE_HEIGHT);

        float previewScale = PREVIEW_WIDTH / (float) SafetySignLayout.TEXTURE_WIDTH;
        boolean fogEnabled = GL11.glIsEnabled(GL11.GL_FOG);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.disableLighting();
        GL11.glDisable(GL11.GL_LIGHTING);
        GlStateManager.disableFog();
        GL11.glDisable(GL11.GL_FOG);
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.02F);
        GL14.glBlendEquation(GL14.GL_FUNC_ADD);
        GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.pushMatrix();
        GlStateManager.translate(PREVIEW_X + PREVIEW_WIDTH * 0.5F,
                PREVIEW_Y + PREVIEW_HEIGHT * template.getBodyCenterV(), 0.05F);
        GlStateManager.scale(previewScale, previewScale, 1F);
        SignBodyFont.drawLines(lines, template.getSkin(skinIndex).getTextColor(), template,
                scalePercent);
        GlStateManager.popMatrix();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        GlStateManager.disableAlpha();
        if (fogEnabled) {
            GlStateManager.enableFog();
            GL11.glEnable(GL11.GL_FOG);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        GL11.glColor4f(1F, 1F, 1F, 1F);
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
