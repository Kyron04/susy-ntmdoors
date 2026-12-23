// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.network.MessageTerminalBindAuth;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.util.MonitorPasswords;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

import java.io.IOException;

/**
 * Password prompt shown when a non-owner uses a Terminal Relay Key on a password-protected monitor
 * desk. A correct password starts the binding session on the held key; a wrong one keeps the
 * prompt open with an error.
 */
@SideOnly(Side.CLIENT)
public class GuiTerminalBindingPassword extends GuiScreen {

    private final BlockPos pos;
    private GuiTextField field;
    private String error = "";
    private boolean waiting;

    public GuiTerminalBindingPassword(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        int fieldWidth = 160;
        field = new GuiTextField(0, fontRenderer, width / 2 - fieldWidth / 2,
                height / 2 - 12, fieldWidth, 20);
        field.setMaxStringLength(MonitorPasswords.MAX_LENGTH);
        field.setFocused(true);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void updateScreen() {
        if (field != null) field.updateCursorCounter();
    }

    private int okX() {
        return width / 2 - 84;
    }

    private int cancelX() {
        return width / 2 + 4;
    }

    private int buttonY() {
        return height / 2 + 22;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) {
            super.mouseClicked(mouseX, mouseY, mouseButton);
            return;
        }
        if (inside(mouseX, mouseY, okX(), buttonY(), 80, 20)) {
            submit();
            return;
        }
        if (inside(mouseX, mouseY, cancelX(), buttonY(), 80, 20)) {
            mc.displayGuiScreen(null);
            return;
        }
        field.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            submit();
            return;
        }
        if (field.textboxKeyTyped(typedChar, keyCode)) return;
        super.keyTyped(typedChar, keyCode);
    }

    private void submit() {
        if (waiting) return;
        String password = field.getText();
        if (password == null || password.isEmpty()) {
            error = "Enter the terminal password";
            return;
        }
        waiting = true;
        error = "";
        ModNetwork.INSTANCE.sendToServer(new MessageTerminalBindAuth(
                pos, MonitorPasswords.hash(password)));
    }

    /** Called by the result packet when the server answers the password prompt. */
    public void handleResult(BlockPos resultPos, boolean accepted) {
        if (resultPos == null || !resultPos.equals(pos)) return;
        waiting = false;
        if (accepted) {
            mc.displayGuiScreen(null);
        } else {
            error = "Wrong password";
            field.setText("");
            field.setFocused(true);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int centerX = width / 2;
        int top = height / 2 - 62;
        drawRect(centerX - 110, top, centerX + 110, top + 120, 0xE6101014);
        drawRect(centerX - 108, top + 2, centerX + 108, top + 4, 0xFFFF8A1E);
        drawCenteredString(fontRenderer, "Terminal Relay Key", centerX, top + 10, 0xFFFF8A1E);
        drawCenteredString(fontRenderer, "Enter the monitor password to start binding",
                centerX, top + 26, 0xFFB0B0B0);
        drawCenteredString(fontRenderer, "Password", centerX, top + 42, 0xFFB0B0B0);
        field.drawTextBox();
        if (!error.isEmpty()) {
            drawCenteredString(fontRenderer, error, centerX, top + 64, 0xFFFF5A5A);
        }
        drawButton(okX(), buttonY(), 80, 20, "OK", mouseX, mouseY);
        drawButton(cancelX(), buttonY(), 80, 20, "Cancel", mouseX, mouseY);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawButton(int x, int y, int w, int h, String label, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        drawRect(x, y, x + w, y + h, hover ? 0xFF34343C : 0xFF24242A);
        drawRect(x, y, x + w, y + 1, 0xFF55555E);
        drawRect(x, y + h - 1, x + w, y + h, 0xFF111114);
        drawCenteredString(fontRenderer, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }
}
