// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.armor.SecurityShroudLogic;
import com.ntmdoors.armor.ShroudArmorEnergy;
import com.ntmdoors.config.EnergyConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Compact HUD panel for worn Security Shroud armor energy. It shows one labelled bar and the
 * current/max EU for each worn configured piece, just above the vanilla armor bar, so the energy
 * level is visible without opening the inventory tooltip. The panel can be disabled with
 * {@code energy.ShowArmorHud=false}.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = NTMDoors.MODID, value = Side.CLIENT)
public final class ShroudArmorHudOverlay {

    private static final EntityEquipmentSlot[] SLOTS = {
            EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST,
            EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET
    };
    private static final String[] LABELS = {"Helmet", "Chest", "Legs", "Boots"};
    private static final int ROW_HEIGHT = 11;
    private static final int BAR_X_OFFSET = 38;
    private static final int BAR_WIDTH = 42;
    private static final int BAR_HEIGHT = 5;

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ARMOR) return;
        if (!EnergyConfig.enabled() || !EnergyConfig.showArmorHud()) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        if (player == null || player.isSpectator() || mc.gameSettings.showDebugInfo) return;

        List<Integer> rows = new ArrayList<>();
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = player.getItemStackFromSlot(SLOTS[i]);
            if (isConfiguredPiece(stack, SLOTS[i])) {
                rows.add(i);
                stacks.add(stack);
            }
        }
        if (rows.isEmpty()) return;

        List<String> amounts = new ArrayList<>();
        int amountWidth = 0;
        for (ItemStack stack : stacks) {
            long stored = ShroudArmorEnergy.getStored(stack);
            long capacity = ShroudArmorEnergy.getCapacity(stack);
            String amount = String.format(Locale.ROOT, "%,d", stored) + "/"
                    + String.format(Locale.ROOT, "%,d", capacity) + " EU";
            amounts.add(amount);
            amountWidth = Math.max(amountWidth, mc.fontRenderer.getStringWidth(amount));
        }

        ScaledResolution resolution = event.getResolution();
        int left = resolution.getScaledWidth() / 2 - 91;
        int panelHeight = rows.size() * ROW_HEIGHT + 5;
        int top = resolution.getScaledHeight() - 49 - panelHeight - 8;
        int panelWidth = BAR_X_OFFSET + BAR_WIDTH + 6 + amountWidth + 6;
        Gui.drawRect(left - 2, top - 2, left - 2 + panelWidth, top - 2 + panelHeight,
                0x90060D14);
        Gui.drawRect(left - 2, top - 2, left - 2 + panelWidth, top - 1, 0xFF2C7FA8);
        GlStateManager.color(1F, 1F, 1F, 1F);

        int rowY = top;
        for (int row = 0; row < rows.size(); row++) {
            int index = rows.get(row);
            ItemStack stack = stacks.get(row);
            long stored = ShroudArmorEnergy.getStored(stack);
            long capacity = ShroudArmorEnergy.getCapacity(stack);
            mc.fontRenderer.drawStringWithShadow(LABELS[index], left, rowY + 2, 0xFF9BE7FF);

            int barX = left + BAR_X_OFFSET;
            int barY = rowY + 3;
            Gui.drawRect(barX - 1, barY - 1, barX + BAR_WIDTH + 1, barY + BAR_HEIGHT + 1,
                    0xFF0A2433);
            Gui.drawRect(barX, barY, barX + BAR_WIDTH, barY + BAR_HEIGHT, 0xFF102C3A);
            if (capacity > 0L && stored > 0L) {
                int filled = (int) Math.round((double) stored / (double) capacity * BAR_WIDTH);
                filled = Math.max(1, Math.min(BAR_WIDTH, filled));
                Gui.drawRect(barX, barY, barX + filled, barY + BAR_HEIGHT, 0xFF35C8FF);
            }
            GlStateManager.color(1F, 1F, 1F, 1F);
            mc.fontRenderer.drawStringWithShadow(amounts.get(row), barX + BAR_WIDTH + 6,
                    rowY + 2, stored > 0L ? 0xFFFFFFFF : 0xFFB0C0C8);
            rowY += ROW_HEIGHT;
        }
        GlStateManager.color(1F, 1F, 1F, 1F);
    }

    private static boolean isConfiguredPiece(ItemStack stack, EntityEquipmentSlot slot) {
        if (slot == EntityEquipmentSlot.HEAD) return SecurityShroudLogic.isConfiguredHelmet(stack);
        if (slot == EntityEquipmentSlot.CHEST) return SecurityShroudLogic.isConfiguredChestplate(stack);
        if (slot == EntityEquipmentSlot.LEGS) return SecurityShroudLogic.isConfiguredLeggings(stack);
        if (slot == EntityEquipmentSlot.FEET) return SecurityShroudLogic.isConfiguredBoots(stack);
        return false;
    }

    private ShroudArmorHudOverlay() {
    }
}
