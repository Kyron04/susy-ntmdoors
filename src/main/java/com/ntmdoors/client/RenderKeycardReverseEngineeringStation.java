// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockKeycardProgrammer;
import com.ntmdoors.block.BlockKeycardReverseEngineeringStation;
import com.ntmdoors.tile.TileEntityKeycardReverseEngineeringStation;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

/**
 * Renders the Keycard Reverse Engineering Station placeholder with the Keycard Programmer's
 * console model in black. The two programmer buttons, front label and lit indicator pass are
 * omitted; the recessed screen is black with glowing green code.
 */
@SideOnly(Side.CLIENT)
public class RenderKeycardReverseEngineeringStation
        extends DeviceRenderer<TileEntityKeycardReverseEngineeringStation> {

    public static final ResourceLocation TEXTURE = new ResourceLocation(NTMDoors.MODID,
            "textures/models/doors/keycard_reverse_engineering_station.png");
    public static final ResourceLocation MODEL = RenderKeycardProgrammer.MODEL;

    /** Programmer groups drawn for the station; "Buttons" is deliberately left out. */
    private static final String[] GROUPS = {
            "Skirt", "Body", "Screen", "Trim", "Slit", "Vents", "HandPanel", "Light", "HandLight"
    };

    private static final String[] CODE_LINES = {
            "#include <card.h>",
            "int bypass(card_t *c) {",
            "  uint8_t key[16];",
            "  dump(c, key);",
            "  if (!verify(c, key))",
            "    return -1;",
            "  inject(c, key);",
            "  return unlock(c);",
            "}"
    };
    private static final String STATUS_LINE = "> ACCESS GRANTED";
    private static final int TEXT_GREEN = 0xFF38FF6A;

    private static final float TEXT_SCALE = 0.0025F;
    private static final float SCREEN_BACKING_LIFT = 0.002F;
    private static final float SCREEN_TEXT_LIFT = 0.003F;
    /** Backing quad in text pixels, covering the recessed glass while leaving the bevel visible. */
    private static final float BACKING_HALF_WIDTH = 73.6F;
    private static final float BACKING_HALF_HEIGHT = 48.3F;
    private static final int TEXT_LEFT = -66;
    private static final int TEXT_TOP = -44;
    private static final int LINE_HEIGHT = 9;
    private static final float TEXT_MAX_WIDTH = 132F;
    private static final long CURSOR_BLINK_TICKS = 10L;

    @Override
    protected void renderDevice(TileEntityKeycardReverseEngineeringStation te, double x, double y,
                                 double z, float partialTicks, int destroyStage, float alpha) {
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockKeycardReverseEngineeringStation)) return;
        EnumFacing facing = state.getValue(BlockKeycardReverseEngineeringStation.FACING);

        ObjModel model = ObjModel.get(MODEL);
        if (model == null) return;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y, z + 0.5);
        GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);

        GlStateManager.color(1F, 1F, 1F, 1F);
        bindTexture(TEXTURE);
        for (String group : GROUPS) model.draw(group);

        // The code screen is a light source, matching the programmer's fullbright screen text.
        float brightnessX = OpenGlHelper.lastBrightnessX;
        float brightnessY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        boolean lit = GL11.glIsEnabled(GL11.GL_LIGHTING);
        GlStateManager.disableLighting();
        drawScreen(te.getWorld().getTotalWorldTime());
        if (lit) GlStateManager.enableLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, brightnessX, brightnessY);

        GlStateManager.popMatrix();
    }

    /**
     * Draws the black screen backing and green terminal text on the sloped glass. The transform
     * matches the programmer's screen text so the two blocks keep the same screen plane.
     */
    private static void drawScreen(long worldTime) {
        GlStateManager.pushMatrix();
        applyScreenPlane(SCREEN_BACKING_LIFT);
        drawBacking();
        GlStateManager.popMatrix();

        GlStateManager.pushMatrix();
        applyScreenPlane(SCREEN_TEXT_LIFT);
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        GlStateManager.color(1F, 1F, 1F, 1F);
        for (int i = 0; i < CODE_LINES.length; i++) {
            drawLine(font, CODE_LINES[i], TEXT_TOP + i * LINE_HEIGHT);
        }
        int statusY = TEXT_TOP + CODE_LINES.length * LINE_HEIGHT;
        drawLine(font, STATUS_LINE, statusY);
        if ((worldTime / CURSOR_BLINK_TICKS) % 2L == 0L) {
            int cursorX = TEXT_LEFT + font.getStringWidth(STATUS_LINE) + 1;
            font.drawString("_", cursorX, statusY, TEXT_GREEN);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private static void applyScreenPlane(float lift) {
        GlStateManager.translate(
                BlockKeycardProgrammer.SCREEN_CENTER_X,
                BlockKeycardProgrammer.screenY(BlockKeycardProgrammer.SCREEN_CENTER_Z) + lift,
                BlockKeycardProgrammer.SCREEN_CENTER_Z);
        GlStateManager.rotate(-BlockKeycardProgrammer.SCREEN_TILT, 1F, 0F, 0F);
        GlStateManager.rotate(90F, 1F, 0F, 0F);
        // X is mirrored so the glyphs read upright from the front of the console.
        GlStateManager.scale(-TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
    }

    private static void drawBacking() {
        GlStateManager.disableTexture2D();
        GlStateManager.color(0F, 0F, 0F, 1F);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex3f(-BACKING_HALF_WIDTH, -BACKING_HALF_HEIGHT, 0F);
        GL11.glVertex3f(-BACKING_HALF_WIDTH, BACKING_HALF_HEIGHT, 0F);
        GL11.glVertex3f(BACKING_HALF_WIDTH, BACKING_HALF_HEIGHT, 0F);
        GL11.glVertex3f(BACKING_HALF_WIDTH, -BACKING_HALF_HEIGHT, 0F);
        GL11.glEnd();
        GlStateManager.enableTexture2D();
    }

    /** Draws one left-aligned line, shrinking it only if it would overflow the glass. */
    private static void drawLine(FontRenderer font, String text, int y) {
        int width = font.getStringWidth(text);
        float scale = width > TEXT_MAX_WIDTH ? TEXT_MAX_WIDTH / width : 1F;
        GlStateManager.pushMatrix();
        if (scale < 1F) GlStateManager.scale(scale, scale, scale);
        font.drawString(text, Math.round(TEXT_LEFT / scale), y, TEXT_GREEN);
        GlStateManager.popMatrix();
    }
}
