// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockArmorCage;
import com.ntmdoors.block.BlockArmorCageRamp;
import com.ntmdoors.block.BlockArmorCageWall;
import com.ntmdoors.tile.TileEntityArmorCage;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderArmorStand;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.nio.DoubleBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws the static armor cage and armor cage ramp OBJs from the core cell's render anchor. Both
 * models are NORTH-authored and grouped by material; each material group uses its own 16x16 noise
 * tile. The armor cage's glass groups (static rear arc and the three front panels, including the
 * wide centre panel that replaced the old centre stay) are drawn after the opaque shell with
 * blending and without depth writes, and its lamp lenses are drawn fullbright with a soft warm
 * tint (one interior ceiling lamp above the stand, plus the two exterior amber side indicators).
 *
 * <p>Armor mounted on the interior stand is drawn through the vanilla armor-stand armor layer on
 * a render-only dummy stand at the pad position, scaled to match the static dark wood stand in
 * the cage OBJ; the wooden stand geometry itself stays part of the cage model.</p>
 *
 * <p>The four front panels reproduce the preview's drop animation: when the cage OPEN state
 * changes they all move together straight down into the base on a slow, uniform 3 s
 * ease-in-out move, allowing the player to walk into the chamber. A local glClipPlane at the top
 * of the base deck cuts off everything below the cage deck line, so the descending glass
 * retracts into the base and is never visible below the cage or clipping through the base or the
 * ground.</p>
 */
@SideOnly(Side.CLIENT)
public class RenderArmorCage extends DeviceRenderer<TileEntityArmorCage> {

    public static final ResourceLocation CAGE_MODEL =
            new ResourceLocation(NTMDoors.MODID, "models/doors/armor_cage.obj");
    public static final ResourceLocation WALL_CAGE_MODEL =
            new ResourceLocation(NTMDoors.MODID, "models/doors/armor_cage_wall_mount.obj");
    public static final ResourceLocation RAMP_MODEL =
            new ResourceLocation(NTMDoors.MODID, "models/doors/armor_cage_ramp.obj");

    private static final String TEXTURE_ROOT = "textures/models/doors/armor_cage/";
    private static final String GLASS = "CageGlass";
    private static final String OLD_PANEL_GROUP = "CageGlassPanel";
    private static final String LAMP = "CageLamp";
    private static final String LAMP_AMBER = "CageLampAmber";
    private static final String FALLBACK_MATERIAL = "CageSteel";
    /** Warm, slightly dimmed fullbright tint so the single ceiling lamp does not glare. */
    private static final float LAMP_TINT_R = 0.85F;
    private static final float LAMP_TINT_G = 0.81F;
    private static final float LAMP_TINT_B = 0.70F;
    private static final EntityEquipmentSlot[] STAND_SLOTS = {
            EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST,
            EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET
    };

    /** Render-only dummy stand used to draw the vanilla armor layers inside the cage. */
    private static RenderArmorStand armorStandRenderer;
    private static EntityArmorStand standArmorDummy;
    private static World standArmorDummyWorld;

    /** Front glass panel groups (left outer, wide centre panel, right outer). */
    private static final String[] PANEL_GROUPS = {
            "Chamber_GlassPanel_LeftOuter",
            "Chamber_GlassPanel_Center",
            "Chamber_GlassPanel_RightOuter"
    };
    static final float[] CLOSED_PANELS = {0F, 0F, 0F};

    /** The glass tile is translucent (alpha 128); the pass halves it again to ~0.25 opacity. */
    static final float GLASS_TINT_ALPHA = 0.5F;
    /** Preview glass drop in world blocks: (GLASS_TOP - GLASS_BOTTOM + 0.06) * 1.25. */
    private static final float PANEL_DROP_BLOCKS = 2.1675F;
    private static final float PANEL_DURATION_MS = 3000F;
    /**
     * Top of the base deck in core-local block coordinates (design 0.906 * 1.25 + 0.004 lift):
     * the glass is clipped below this line while it descends into the base.
     */
    private static final double GLASS_CLIP_Y = 1.136D;
    private static final DoubleBuffer CLIP_BUFFER = BufferUtils.createDoubleBuffer(4);

    private static final Map<String, ResourceLocation> MATERIAL_TEXTURES = new LinkedHashMap<>();
    /** Every distinct texture file, for the resource-reload asset check. */
    public static final List<ResourceLocation> TEXTURES;
    /** Per-anchor client glass animation state; weak keys drop unloaded anchors automatically. */
    private static final Map<TileEntityArmorCage, PanelAnimation> ANIMATIONS = new WeakHashMap<>();

    static {
        texture("CageSteel", "armor_cage_steel.png");
        texture("CageSteelDark", "armor_cage_steel_dark.png");
        texture("CagePlate", "armor_cage_plate.png");
        texture("CageGreen", "armor_cage_green.png");
        texture("CageLiner", "armor_cage_liner.png");
        texture("CageGlass", "armor_cage_glass.png");
        texture("CageGlassPanel", "armor_cage_glass.png");
        for (String panel : PANEL_GROUPS) texture(panel, "armor_cage_glass.png");
        texture("CageLamp", "armor_cage_lamp.png");
        texture("CageLampAmber", "armor_cage_lamp_amber.png");
        texture("CagePortOrange", "armor_cage_port_orange.png");
        texture("Hazard", "armor_cage_hazard.png");
        texture("CageStandBlack", "armor_cage_stand_black.png");
        texture("CageDarkWood", "armor_cage_dark_wood.png");
        texture("CageBlack", "armor_cage_black.png");
        TEXTURES = Collections.unmodifiableList(new ArrayList<>(
                new LinkedHashSet<>(MATERIAL_TEXTURES.values())));
    }

    private static void texture(String material, String file) {
        MATERIAL_TEXTURES.put(material, new ResourceLocation(NTMDoors.MODID, TEXTURE_ROOT + file));
    }

    /** Drops cached client animation states after a resource or world reload. */
    public static void clearAnimationCache() {
        ANIMATIONS.clear();
    }

    /** The multiblock spans several cells; let Forge test the full render box, not the anchor chunk. */
    @Override
    public boolean isGlobalRenderer(TileEntityArmorCage te) {
        return true;
    }

    @Override
    protected void renderDevice(TileEntityArmorCage te, double x, double y, double z,
                                float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) return;
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        boolean ramp;
        boolean wall = false;
        EnumFacing facing;
        boolean open = false;
        if (state.getBlock() instanceof BlockArmorCage) {
            ramp = false;
            wall = state.getBlock() instanceof BlockArmorCageWall;
            facing = state.getValue(BlockArmorCage.FACING);
            open = state.getValue(BlockArmorCage.OPEN);
        } else if (state.getBlock() instanceof BlockArmorCageRamp) {
            ramp = true;
            facing = state.getValue(BlockArmorCageRamp.FACING);
        } else {
            return;
        }
        ObjModel model = ObjModel.get(ramp ? RAMP_MODEL : (wall ? WALL_CAGE_MODEL : CAGE_MODEL));
        if (model == null) return;

        float[] panelDrops = CLOSED_PANELS;
        if (!ramp) {
            PanelAnimation animation = ANIMATIONS.get(te);
            if (animation == null) {
                animation = new PanelAnimation(open);
                ANIMATIONS.put(te, animation);
            }
            panelDrops = animation.update(open);
        }

        GlStateManager.pushMatrix();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.translate(x + 0.5D, y, z + 0.5D);
        GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);

        drawSolid(model, false);
        if (!ramp) {
            drawLampsFullbright(model);
            if (te.hasStandArmor()) {
                renderStandArmor(te, facing, partialTicks);
            }
            // Clip the glass at the top of the base deck so it can descend into the base without
            // ever being visible below the cage, through the base or through the ground.
            applyGlassClip();
            try {
                drawGlass(model, panelDrops, GLASS_TINT_ALPHA);
            } finally {
                GL11.glDisable(GL11.GL_CLIP_PLANE0);
            }
        }

        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    /** Draws every opaque group, optionally including the lamps when lighting is already off. */
    static void drawSolid(ObjModel model, boolean includeLamps) {
        ResourceLocation bound = null;
        for (String group : model.groups()) {
            if (isGlass(group)) continue;
            if (!includeLamps && isLamp(group)) continue;
            bound = bind(group, bound);
            model.draw(group);
        }
    }

    /** Draws the lamp lenses without directional shading so they read as lit. */
    static void drawLampsFullbright(ObjModel model) {
        boolean any = false;
        for (String group : model.groups()) {
            if (isLamp(group)) {
                any = true;
                break;
            }
        }
        if (!any) return;
        float brightnessX = OpenGlHelper.lastBrightnessX;
        float brightnessY = OpenGlHelper.lastBrightnessY;
        GlStateManager.disableLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        GlStateManager.color(LAMP_TINT_R, LAMP_TINT_G, LAMP_TINT_B, 1F);
        ResourceLocation bound = null;
        for (String group : model.groups()) {
            if (!isLamp(group)) continue;
            bound = bind(group, bound);
            model.draw(group);
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
                brightnessX, brightnessY);
        GlStateManager.enableLighting();
    }

    /**
     * Draws armor mounted on the interior stand using the vanilla armor-stand armor layer. The
     * dummy stand is never added to the world: it only supplies the armor stacks, pose and world
     * light position to the layer renderer while the OBJ provides the dark wooden stand.
     */
    private static void renderStandArmor(TileEntityArmorCage te, EnumFacing facing,
                                         float partialTicks) {
        World world = te.getWorld();
        if (world == null) return;
        if (armorStandRenderer == null) {
            armorStandRenderer = new ArmorOnlyStandRenderer(
                    Minecraft.getMinecraft().getRenderManager());
        }
        if (standArmorDummy == null || standArmorDummyWorld != world) {
            standArmorDummy = new EntityArmorStand(world);
            standArmorDummyWorld = world;
        }
        for (EntityEquipmentSlot slot : STAND_SLOTS) {
            ItemStack stack = te.getStandArmor(slot);
            standArmorDummy.setItemStackToSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        double wx = te.getPos().getX() + 0.5D
                + Facings.worldX(0.0D, BlockArmorCage.STAND_LOCAL_Z, facing);
        double wz = te.getPos().getZ() + 0.5D
                + Facings.worldZ(0.0D, BlockArmorCage.STAND_LOCAL_Z, facing);
        double wy = te.getPos().getY() + BlockArmorCage.STAND_FOOT_Y;
        standArmorDummy.setLocationAndAngles(wx, wy, wz, 180F, 0F);
        standArmorDummy.prevRotationYaw = standArmorDummy.rotationYaw = 180F;
        standArmorDummy.prevRenderYawOffset = standArmorDummy.renderYawOffset = 180F;
        standArmorDummy.prevRotationYawHead = standArmorDummy.rotationYawHead = 180F;
        standArmorDummy.rotationPitch = standArmorDummy.prevRotationPitch = 0F;
        standArmorDummy.motionX = 0.0D;
        standArmorDummy.motionY = 0.0D;
        standArmorDummy.motionZ = 0.0D;

        float savedX = OpenGlHelper.lastBrightnessX;
        float savedY = OpenGlHelper.lastBrightnessY;
        int packed = standArmorDummy.getBrightnessForRender();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
                (float) (packed % 65536), (float) (packed / 65536));
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(0.0D, BlockArmorCage.STAND_FOOT_Y,
                    BlockArmorCage.STAND_LOCAL_Z);
            GlStateManager.scale(BlockArmorCage.STAND_SCALE, BlockArmorCage.STAND_SCALE,
                    BlockArmorCage.STAND_SCALE);
            GlStateManager.color(1F, 1F, 1F, 1F);
            armorStandRenderer.doRender(standArmorDummy, 0.0D, 0.0D, 0.0D, 180F, partialTicks);
        } finally {
            GlStateManager.popMatrix();
            restoreWorldState(savedX, savedY);
        }
    }

    /** Restores the device-render baseline after the vanilla living renderer ran its layers. */
    private static void restoreWorldState(float brightnessX, float brightnessY) {
        GlStateManager.resetColor();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GL11.glEnable(GL11.GL_LIGHTING);
        GlStateManager.enableLighting();
        GL11.glEnable(GL11.GL_COLOR_MATERIAL);
        GlStateManager.enableColorMaterial();
        GlStateManager.colorMaterial(GL11.GL_FRONT_AND_BACK, GL11.GL_AMBIENT_AND_DIFFUSE);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.resetColor();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GlStateManager.disableCull();
        GL11.glEnable(GL11.GL_BLEND);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GlStateManager.enableDepth();
        GL11.glDepthMask(true);
        GlStateManager.depthMask(true);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GlStateManager.enableTexture2D();
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GlStateManager.disableAlpha();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GlStateManager.enableRescaleNormal();
        GL11.glEnable(GL11.GL_NORMALIZE);
        GlStateManager.enableNormalize();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, brightnessX, brightnessY);
    }

    /** Vanilla armor-stand renderer with the main wooden body skipped, keeping its armor layers. */
    private static final class ArmorOnlyStandRenderer extends RenderArmorStand {

        ArmorOnlyStandRenderer(RenderManager renderManager) {
            super(renderManager);
        }

        @Override
        protected void renderModel(EntityArmorStand entity, float limbSwing, float limbSwingAmount,
                                   float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            // The static dark wood stand geometry is drawn from the cage OBJ; only layers render.
        }
    }

    /**
     * Draws the static rear glass arc and the front glass panels with depth writes disabled.
     * {@code panelDrops} holds each panel's drop progress (0 closed, 1 fully dropped); in the world
     * pass the caller enables a clip plane at the top of the base deck so dropped parts below it
     * are cut off, and a fully dropped panel is skipped entirely.
     */
    static void drawGlass(ObjModel model, float[] panelDrops, float tintAlpha) {
        boolean hasStatic = false;
        boolean hasPanels = false;
        for (String group : model.groups()) {
            if (GLASS.equals(group) || OLD_PANEL_GROUP.equals(group)) hasStatic = true;
            if (panelIndex(group) >= 0) hasPanels = true;
        }
        if (!hasStatic && !hasPanels) return;

        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        GlStateManager.depthMask(false);
        ResourceLocation glassTexture = MATERIAL_TEXTURES.get(GLASS);
        if (glassTexture != null) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(glassTexture);
        }
        if (hasStatic) {
            GlStateManager.color(1F, 1F, 1F, tintAlpha);
            ResourceLocation bound = glassTexture;
            for (String group : model.groups()) {
                if (!GLASS.equals(group) && !OLD_PANEL_GROUP.equals(group)) continue;
                bound = bind(group, bound);
                model.draw(group);
            }
        }
        if (hasPanels && panelDrops != null) {
            GlStateManager.color(1F, 1F, 1F, tintAlpha);
            for (int i = 0; i < PANEL_GROUPS.length; i++) {
                String group = PANEL_GROUPS[i];
                if (!model.groups().contains(group)) continue;
                float drop = panelDrops[i];
                if (drop >= 0.999F) continue;
                GlStateManager.pushMatrix();
                GlStateManager.translate(0F, -PANEL_DROP_BLOCKS * drop, 0F);
                model.draw(group);
                GlStateManager.popMatrix();
            }
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.depthMask(depthMask);
    }

    /** Clips glass fragments below the base deck line in the current core-local model space. */
    private static void applyGlassClip() {
        CLIP_BUFFER.clear();
        CLIP_BUFFER.put(0.0D).put(1.0D).put(0.0D).put(-GLASS_CLIP_Y);
        CLIP_BUFFER.flip();
        GL11.glClipPlane(GL11.GL_CLIP_PLANE0, CLIP_BUFFER);
        GL11.glEnable(GL11.GL_CLIP_PLANE0);
    }

    private static float easeInOutCubic(float t) {
        return t < 0.5F ? 4F * t * t * t : 1F - (float) Math.pow(-2F * t + 2F, 3) / 2F;
    }

    private static int panelIndex(String group) {
        for (int i = 0; i < PANEL_GROUPS.length; i++) {
            if (PANEL_GROUPS[i].equals(group)) return i;
        }
        return -1;
    }

    private static boolean isGlass(String group) {
        return GLASS.equals(group) || OLD_PANEL_GROUP.equals(group) || panelIndex(group) >= 0;
    }

    private static boolean isLamp(String group) {
        return LAMP.equals(group) || LAMP_AMBER.equals(group);
    }

    private static ResourceLocation bind(String group, ResourceLocation bound) {
        ResourceLocation texture = MATERIAL_TEXTURES.get(group);
        if (texture == null) texture = MATERIAL_TEXTURES.get(FALLBACK_MATERIAL);
        if (texture != null && !texture.equals(bound)) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
            return texture;
        }
        return bound;
    }

    /** Per-anchor open/close animation state for the front glass panels (uniform move). */
    private static final class PanelAnimation {
        private boolean lastOpen;
        private boolean moving;
        private float current;
        private float from;
        private float to;
        private long startNanos;
        private final float[] values = new float[PANEL_GROUPS.length];

        PanelAnimation(boolean open) {
            lastOpen = open;
            current = open ? 1F : 0F;
            from = current;
            to = current;
            for (int i = 0; i < values.length; i++) values[i] = current;
        }

        float[] update(boolean open) {
            long now = System.nanoTime();
            if (open != lastOpen) {
                lastOpen = open;
                from = progress(now);
                to = open ? 1F : 0F;
                moving = Math.abs(to - from) > 1.0E-4F;
                startNanos = now;
            }
            if (!moving) {
                for (int i = 0; i < values.length; i++) values[i] = to;
                current = to;
                return values;
            }
            float elapsedMs = Math.max(0F, (now - startNanos) / 1000000.0F);
            float local = Math.min(elapsedMs / PANEL_DURATION_MS, 1F);
            float value = from + (to - from) * easeInOutCubic(local);
            for (int i = 0; i < values.length; i++) values[i] = value;
            if (local >= 1F) {
                moving = false;
                current = to;
                for (int i = 0; i < values.length; i++) values[i] = to;
            } else {
                current = value;
            }
            return values;
        }

        private float progress(long now) {
            if (!moving) return current;
            float elapsedMs = Math.max(0F, (now - startNanos) / 1000000.0F);
            float local = Math.min(elapsedMs / PANEL_DURATION_MS, 1F);
            return from + (to - from) * easeInOutCubic(local);
        }
    }
}
