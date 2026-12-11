// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Full-screen black or white fade used by the debug Stasis doors. The screen is opened before the
 * server teleports, stays opaque while the destination world loads, and fades out when the server
 * sends the reveal packet.
 */
@SideOnly(Side.CLIENT)
public final class GuiStasisFade extends GuiScreen {

    private static final int FADE_OUT_TICKS = 20;
    private static final int FADE_IN_TICKS = 30;
    /** Keep the screen covered for a moment after the destination reports ready. */
    private static final int REVEAL_HOLD_TICKS = 10;
    /** Do not leave the player staring at an opaque screen forever if the reveal is lost. */
    private static final int HOLD_TIMEOUT_TICKS = 1200;
    private static final float FADE_OUT_STEP = 255.0F / FADE_OUT_TICKS;
    private static final float FADE_IN_STEP = 255.0F / FADE_IN_TICKS;

    private static GuiStasisFade active;
    /** True between the START packet arriving and the screen being opened on the client thread. */
    private static volatile boolean pending;
    /** True if the reveal arrived before the screen-open task ran. */
    private static boolean revealPending;

    private final boolean white;
    private float alpha;
    private int holdTicks;
    private int revealHoldTicks;
    private boolean fadeInRequested;
    private boolean fadingIn;
    private boolean finished;

    private GuiStasisFade(boolean white) {
        this.white = white;
    }

    public static boolean isActive() {
        return active != null;
    }

    public static boolean isActiveOrPending() {
        return active != null || pending;
    }

    public static GuiScreen activeScreen() {
        return active;
    }

    /** Called on the network thread before the screen-open task reaches the client thread. */
    public static void markPending() {
        pending = true;
        revealPending = false;
    }

    public static void start(boolean white) {
        pending = false;
        if (active != null) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) {
            revealPending = false;
            return;
        }
        active = new GuiStasisFade(white);
        if (revealPending) {
            revealPending = false;
            active.alpha = 255.0F;
            active.fadeInRequested = true;
        }
        mc.displayGuiScreen(active);
    }

    public static void reveal() {
        if (active != null) {
            active.fadeInRequested = true;
        } else {
            revealPending = true;
        }
    }

    /** Covers the screen immediately when the client changes dimension. */
    public static void forceOpaque() {
        if (active != null && !active.fadingIn) active.alpha = 255.0F;
    }

    public static void abort() {
        pending = false;
        revealPending = false;
        GuiStasisFade screen = active;
        if (screen == null) return;
        active = null;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen == screen) mc.displayGuiScreen(null);
    }

    @Override
    public void updateScreen() {
        if (finished) return;

        if (!fadingIn) {
            if (alpha < 255.0F) {
                alpha = Math.min(255.0F, alpha + FADE_OUT_STEP);
            }
            if (alpha >= 255.0F) {
                if (fadeInRequested) {
                    if (++revealHoldTicks >= REVEAL_HOLD_TICKS) {
                        fadingIn = true;
                        revealHoldTicks = 0;
                    }
                } else if (++holdTicks >= HOLD_TIMEOUT_TICKS) {
                    fadingIn = true;
                    holdTicks = 0;
                }
            }
        } else {
            alpha -= FADE_IN_STEP;
            if (alpha <= 0.0F) {
                alpha = 0.0F;
                finished = true;
                active = null;
                Minecraft mc = Minecraft.getMinecraft();
                if (mc.currentScreen == this) mc.displayGuiScreen(null);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        int opacity = Math.max(0, Math.min(255, (int) alpha));
        if (opacity <= 0) return;
        int color = (opacity << 24) | (white ? 0xFFFFFF : 0x000000);
        drawRect(0, 0, width, height, color);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        // Input is intentionally swallowed until the transition finishes.
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        // Input is intentionally swallowed until the transition finishes.
    }
}
