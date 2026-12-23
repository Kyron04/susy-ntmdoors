// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.armor;

import com.ntmdoors.config.SecurityShroudConfig;
import com.ntmdoors.util.ResourceLocations;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Set;

/**
 * Shared checks for the Security Shroud and for any other armor a pack adds to the config lists.
 * Nothing here is tied to the built-in item classes, so a configured helmet from another mod gets
 * the same identity concealment and counts toward the full set.
 */
public final class SecurityShroudLogic {

    private SecurityShroudLogic() {
    }

    public static boolean isEnabled() {
        return SecurityShroudConfig.enabled();
    }

    /** True when the entity wears a configured helmet. Also used for name-tagged non-players. */
    public static boolean wearsHelmet(@Nullable EntityLivingBase entity) {
        return entity != null && isConfiguredHelmet(entity.getItemStackFromSlot(EntityEquipmentSlot.HEAD));
    }

    public static boolean wearsChestplate(@Nullable EntityLivingBase entity) {
        return entity != null
                && isConfiguredChestplate(entity.getItemStackFromSlot(EntityEquipmentSlot.CHEST));
    }

    public static boolean wearsLeggings(@Nullable EntityLivingBase entity) {
        return entity != null
                && isConfiguredLeggings(entity.getItemStackFromSlot(EntityEquipmentSlot.LEGS));
    }

    public static boolean wearsBoots(@Nullable EntityLivingBase entity) {
        return entity != null && isConfiguredBoots(entity.getItemStackFromSlot(EntityEquipmentSlot.FEET));
    }

    public static boolean isConfiguredHelmet(@Nullable ItemStack stack) {
        return isArmorForSlot(stack, EntityEquipmentSlot.HEAD, SecurityShroudConfig.helmetItems());
    }

    public static boolean isConfiguredChestplate(@Nullable ItemStack stack) {
        return isArmorForSlot(stack, EntityEquipmentSlot.CHEST, SecurityShroudConfig.chestplateItems());
    }

    public static boolean isConfiguredLeggings(@Nullable ItemStack stack) {
        return isArmorForSlot(stack, EntityEquipmentSlot.LEGS, SecurityShroudConfig.leggingsItems());
    }

    public static boolean isConfiguredBoots(@Nullable ItemStack stack) {
        return isArmorForSlot(stack, EntityEquipmentSlot.FEET, SecurityShroudConfig.bootsItems());
    }

    /**
     * True when the entity has a configured item in every armor slot. When
     * {@code unity.RequireWorn} is false, a player may instead carry the four pieces anywhere in
     * their inventory; non-player entities must always wear them. With energy enabled each piece
     * must also have charge remaining.
     */
    public static boolean hasFullSet(@Nullable EntityLivingBase entity) {
        if (entity == null || !isEnabled() || !SecurityShroudConfig.unityEnabled()) return false;
        return findConfiguredStack(entity, EntityEquipmentSlot.HEAD, true) != null
                && findConfiguredStack(entity, EntityEquipmentSlot.CHEST, true) != null
                && findConfiguredStack(entity, EntityEquipmentSlot.LEGS, true) != null
                && findConfiguredStack(entity, EntityEquipmentSlot.FEET, true) != null;
    }

    public static boolean hidesNameTag(@Nullable EntityLivingBase entity) {
        return isEnabled()
                && SecurityShroudConfig.hideNameTags()
                && wearsHelmet(entity)
                && ShroudArmorEnergy.hasEnergy(entity.getItemStackFromSlot(EntityEquipmentSlot.HEAD));
    }

    public static boolean bypassesWeaponsBindings(@Nullable EntityPlayer player) {
        return isEnabled()
                && SecurityShroudConfig.bypassWeaponsBindings()
                && wearsChestplate(player)
                && ShroudArmorEnergy.hasEnergy(player.getItemStackFromSlot(EntityEquipmentSlot.CHEST));
    }

    public static boolean preventsLethalFallDamage(@Nullable EntityLivingBase entity) {
        return isEnabled()
                && SecurityShroudConfig.preventLethalFallDamage()
                && wearsBoots(entity)
                && ShroudArmorEnergy.hasEnergy(entity.getItemStackFromSlot(EntityEquipmentSlot.FEET));
    }

    public static boolean grantsMovementSpeed(@Nullable EntityLivingBase entity) {
        return isEnabled()
                && wearsLeggings(entity)
                && ShroudArmorEnergy.hasEnergy(entity.getItemStackFromSlot(EntityEquipmentSlot.LEGS));
    }

    public static boolean ignoresMotionSensors(@Nullable EntityLivingBase entity) {
        return isEnabled()
                && SecurityShroudConfig.ignoreMotionSensors()
                && hasFullSet(entity);
    }

    public static boolean ignoresEmancipationGrills(@Nullable EntityLivingBase entity) {
        return isEnabled()
                && SecurityShroudConfig.ignoreEmancipationGrills()
                && hasFullSet(entity);
    }

    /**
     * Finds the stack that supplies one Unity slot: worn pieces when RequireWorn is true (or for
     * non-players), otherwise a player's carried pieces. With energy enabled only a piece with
     * charge remaining satisfies the slot.
     */
    @Nullable
    static ItemStack findConfiguredStack(@Nullable EntityLivingBase entity,
                                         EntityEquipmentSlot slot, boolean requirePowered) {
        if (entity == null) return null;
        if (SecurityShroudConfig.unityRequiresWorn() || !(entity instanceof EntityPlayer)) {
            ItemStack worn = entity.getItemStackFromSlot(slot);
            return configuredForSlot(worn, slot) && (!requirePowered || ShroudArmorEnergy.hasEnergy(worn))
                    ? worn : null;
        }
        EntityPlayer player = (EntityPlayer) entity;
        ItemStack stack = findInStacks(player.inventory.mainInventory, slot, requirePowered);
        if (stack != null) return stack;
        stack = findInStacks(player.inventory.armorInventory, slot, requirePowered);
        if (stack != null) return stack;
        return findInStacks(player.inventory.offHandInventory, slot, requirePowered);
    }

    @Nullable
    private static ItemStack findInStacks(NonNullList<ItemStack> stacks, EntityEquipmentSlot slot,
                                          boolean requirePowered) {
        for (ItemStack stack : stacks) {
            if (configuredForSlot(stack, slot)
                    && (!requirePowered || ShroudArmorEnergy.hasEnergy(stack))) {
                return stack;
            }
        }
        return null;
    }

    private static boolean configuredForSlot(@Nullable ItemStack stack, EntityEquipmentSlot slot) {
        if (slot == EntityEquipmentSlot.HEAD) return isConfiguredHelmet(stack);
        if (slot == EntityEquipmentSlot.CHEST) return isConfiguredChestplate(stack);
        if (slot == EntityEquipmentSlot.LEGS) return isConfiguredLeggings(stack);
        if (slot == EntityEquipmentSlot.FEET) return isConfiguredBoots(stack);
        return false;
    }

    /**
     * True when the stack is a wearable armor piece for the requested slot and its registry name
     * is in the configured list. Slot checking keeps a helmet listed as a chestplate, or a
     * non-armor item, from satisfying the full-set check while carried.
     */
    private static boolean isArmorForSlot(@Nullable ItemStack stack, EntityEquipmentSlot slot,
                                          @Nullable Set<String> items) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof ItemArmor)) {
            return false;
        }
        return ((ItemArmor) stack.getItem()).armorType == slot && matches(stack, items);
    }

    /**
     * Matches a registry name against the configured set. {@code modid:*} accepts any item from
     * that mod, which lets a pack enroll a whole armor set without listing every piece.
     */
    public static boolean matches(@Nullable ItemStack stack, @Nullable Set<String> items) {
        if (stack == null || stack.isEmpty() || items == null || items.isEmpty()) return false;
        Item item = stack.getItem();
        ResourceLocation id = Item.REGISTRY.getNameForObject(item);
        if (id == null) return false;
        String key = id.toString().toLowerCase(Locale.ROOT);
        String wildcard = ResourceLocations.namespace(id).toLowerCase(Locale.ROOT) + ":*";
        return items.contains(key) || items.contains(wildcard);
    }
}
