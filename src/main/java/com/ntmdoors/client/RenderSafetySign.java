// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockSafetySign;
import com.ntmdoors.block.ChainLinkFenceSupport;
import com.ntmdoors.sign.SafetySignLayout;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.tile.TileEntitySafetySign;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/**
 * Draws the flat safety sign face and the player's live body text in the template's contrast
 * colour. The face has no separate frame mesh: a single textured quad sits almost flush against
 * the wall (0.0005 block), with a -1/-1 polygon depth offset to prevent z-fighting and alpha-tested
 * rounded corners. Chain-link fence mounts slide the whole face and text back toward the fence by
 * the fence's per-cell mount inset so they match the shifted collision box. Standing signs draw a
 * small oak wooden post from the floor and translate the same wall-authored face/text up and back
 * onto the front of the post. The room plaque
 * selects one of seven headerless colour face textures and matching text colour from its skin
 * index; all other templates use their single default face. The player lines are drawn live from
 * {@link SignBodyFont} with a stronger -2/-2 polygon offset so they stay visible in front of the
 * face at long range.
 */
@SideOnly(Side.CLIENT)
public class RenderSafetySign extends DeviceRenderer<TileEntitySafetySign> {

    public static final ResourceLocation MODEL =
            new ResourceLocation(NTMDoors.MODID, "models/doors/safety_sign.obj");
    public static final ResourceLocation POST_TEXTURE = new ResourceLocation(NTMDoors.MODID,
            "textures/models/doors/safety_sign/post.png");
    public static final String GROUP_FACE = "Face";

    private static final ResourceLocation[][] FACE_TEXTURES = buildFaceTextures();

    private static ResourceLocation[][] buildFaceTextures() {
        SafetySignTemplate[] templates = SafetySignTemplate.values();
        ResourceLocation[][] textures = new ResourceLocation[templates.length][];
        for (SafetySignTemplate template : templates) {
            int skinCount = template.getSkinCount();
            ResourceLocation[] skins = new ResourceLocation[skinCount];
            for (int skin = 0; skin < skinCount; skin++) {
                skins[skin] = new ResourceLocation(NTMDoors.MODID,
                        "textures/models/doors/safety_sign/"
                                + template.getFaceTextureId(skin) + ".png");
            }
            textures[template.ordinal()] = skins;
        }
        return textures;
    }

    /** Flat printed face texture for one template's default skin. */
    public static ResourceLocation faceTexture(SafetySignTemplate template) {
        return faceTexture(template, 0);
    }

    /** Flat printed face texture for a template and colour skin index (wrapped into range). */
    public static ResourceLocation faceTexture(SafetySignTemplate template, int skinIndex) {
        return FACE_TEXTURES[template.ordinal()][template.normalizeSkin(skinIndex)];
    }

    @Override
    protected void renderDevice(TileEntitySafetySign te, double x, double y, double z,
                                float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) return;
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockSafetySign)) return;
        ObjModel model = ObjModel.get(MODEL);
        if (model == null) return;

        EnumFacing facing = state.getValue(BlockSafetySign.FACING);
        SafetySignTemplate template = te.getTemplate();
        int skinIndex = te.getSkinIndex();
        SafetySignTemplate skin = template.getSkin(skinIndex);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5D, y, z + 0.5D);
        GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);
        BlockSafetySign.Mount mount = state.getValue(BlockSafetySign.MOUNT);
        if (mount == BlockSafetySign.Mount.STANDING) {
            // Post rises from the floor behind the plate; then shift the wall-authored face and
            // text up and forward onto the post's front plane.
            drawPost();
            GlStateManager.translate(0D, SafetySignLayout.STANDING_SHIFT_Y,
                    SafetySignLayout.STANDING_SHIFT_Z);
        } else if (mount == BlockSafetySign.Mount.FENCE) {
            // Chain-link fence mounts slide the plate back to the fence's nearest surface; local +Z
            // points toward the support block, matching the shifted collision/selection box.
            BlockPos supportPos = te.getPos().offset(facing.getOpposite());
            double mountInset = ChainLinkFenceSupport.mountInset(te.getWorld(), supportPos,
                    te.getWorld().getBlockState(supportPos), facing);
            if (mountInset != 0D) {
                GlStateManager.translate(0D, 0D, mountInset);
            }
        }

        // The printed face has rounded transparent corners; cut them out instead of blending depth.
        // A small depth offset keeps the nearly flush face stable against the supporting wall.
        GlStateManager.enablePolygonOffset();
        GlStateManager.doPolygonOffset(-1.0F, -1.0F);
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        bindTexture(faceTexture(template, skinIndex));
        model.draw(GROUP_FACE);
        GlStateManager.disableAlpha();
        GlStateManager.disablePolygonOffset();

        if (te.hasText()) {
            GlStateManager.pushMatrix();
            // Keep fixed-function lighting, colour material and fog from tinting the glyph colours
            // (white text must match the white sign borders). Shader packs ignore these disables
            // and light the glyphs in the deferred pass, so SignBodyFont supplies per-vertex
            // normals matching the printed face's orientation instead of inheriting a flipped one.
            boolean fogEnabled = GL11.glIsEnabled(GL11.GL_FOG);
            GlStateManager.disableLighting();
            GL11.glDisable(GL11.GL_LIGHTING);
            GlStateManager.disableColorMaterial();
            GL11.glDisable(GL11.GL_COLOR_MATERIAL);
            GlStateManager.disableFog();
            GL11.glDisable(GL11.GL_FOG);
            GlStateManager.translate(0D, template.getTextCenterY(), SafetySignLayout.TEXT_Z);
            // Face the viewer for a NORTH-authored sign: text X runs to the viewer's right and
            // text Y (downwards) maps to local -Y. Logical face pixels match the 260x200 face.
            GlStateManager.rotate(180F, 0F, 1F, 0F);
            float textScale = SafetySignLayout.FACE_TEXEL_WORLD_SIZE;
            GlStateManager.scale(textScale, -textScale, textScale);
            // At long range the face's -1/-1 polygon offset outweighs the tiny TEXT_Z separation.
            // A stronger -2/-2 offset keeps live glyphs in front of the face at every distance.
            GlStateManager.enablePolygonOffset();
            GlStateManager.doPolygonOffset(-2F, -2F);
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.02F);
            GlStateManager.enableBlend();
            GL14.glBlendEquation(GL14.GL_FUNC_ADD);
            GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ZERO);
            SignBodyFont.drawLines(te.getLines(), skin.getTextColor(), template,
                    te.getTextScale());
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
            GlStateManager.disableAlpha();
            GlStateManager.disablePolygonOffset();
            GL11.glColor4f(1F, 1F, 1F, 1F);
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.enableLighting();
            GL11.glEnable(GL11.GL_LIGHTING);
            GlStateManager.enableColorMaterial();
            GL11.glEnable(GL11.GL_COLOR_MATERIAL);
            if (fogEnabled) {
                GlStateManager.enableFog();
                GL11.glEnable(GL11.GL_FOG);
            }
            GlStateManager.popMatrix();
        }

        GlStateManager.popMatrix();
    }

    /** Draws the small oak wooden standing-sign post in NORTH-authored cell space (y 0..POST_TOP). */
    private static void drawPost() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(POST_TEXTURE);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
        float h = SafetySignLayout.POST_WIDTH * 0.5F;
        float top = SafetySignLayout.POST_TOP;
        // North, south, west, east, top and bottom faces with outward normals for shader packs.
        postQuad(buffer, -h, 0F, -h, h, 0F, -h, h, top, -h, -h, top, -h, 0F, 0F, -1F);
        postQuad(buffer, h, 0F, h, -h, 0F, h, -h, top, h, h, top, h, 0F, 0F, 1F);
        postQuad(buffer, -h, 0F, h, -h, 0F, -h, -h, top, -h, -h, top, h, -1F, 0F, 0F);
        postQuad(buffer, h, 0F, -h, h, 0F, h, h, top, h, h, top, -h, 1F, 0F, 0F);
        postQuad(buffer, -h, top, -h, h, top, -h, h, top, h, -h, top, h, 0F, 1F, 0F);
        postQuad(buffer, -h, 0F, h, h, 0F, h, h, 0F, -h, -h, 0F, -h, 0F, -1F, 0F);
        tessellator.draw();
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private static void postQuad(BufferBuilder buffer,
                                 float x1, float y1, float z1, float x2, float y2, float z2,
                                 float x3, float y3, float z3, float x4, float y4, float z4,
                                 float nx, float ny, float nz) {
        postVertex(buffer, x1, y1, z1, 0F, 1F, nx, ny, nz);
        postVertex(buffer, x2, y2, z2, 1F, 1F, nx, ny, nz);
        postVertex(buffer, x3, y3, z3, 1F, 0F, nx, ny, nz);
        postVertex(buffer, x4, y4, z4, 0F, 0F, nx, ny, nz);
    }

    private static void postVertex(BufferBuilder buffer, float x, float y, float z, float u,
                                   float v, float nx, float ny, float nz) {
        buffer.pos(x, y, z).tex(u, v).color(255, 255, 255, 255).normal(nx, ny, nz).endVertex();
    }
}
