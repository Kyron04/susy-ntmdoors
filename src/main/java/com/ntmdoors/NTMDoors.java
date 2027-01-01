// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors;

import com.ntmdoors.block.BlockBarredFence;
import com.ntmdoors.block.BlockChainLinkFence;
import com.ntmdoors.block.BlockChainLinkFence2x2;
import com.ntmdoors.block.BlockChainLinkFence3x3;
import com.ntmdoors.block.BlockChainLinkFenceWide;
import com.ntmdoors.block.BlockChainLinkFenceWideCorner;
import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.block.BlockDesk;
import com.ntmdoors.block.BlockMonitorOnly;
import com.ntmdoors.command.CommandStasis;
import com.ntmdoors.concrete.ConcreteSet;
import com.ntmdoors.config.ModConfig;
import com.ntmdoors.config.SecurityShroudConfig;
import com.ntmdoors.hlblocks.HLBlocksContent;
import com.ntmdoors.item.ItemRfidCard;
import com.ntmdoors.proxy.CommonProxy;
import com.ntmdoors.registry.ModContent;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.util.Names;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

@Mod(modid = NTMDoors.MODID, name = "NTM Doors", version = "1.0.103",
        acceptedMinecraftVersions = "[1.12.2]", dependencies = "required-after:chisel")
public class NTMDoors {

    public static final String MODID = "ntmdoors";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @Mod.Instance(NTMDoors.MODID)
    public static NTMDoors INSTANCE;

    @SidedProxy(clientSide = "com.ntmdoors.proxy.ClientProxy", serverSide = "com.ntmdoors.proxy.CommonProxy")
    public static CommonProxy proxy;

    public static final CreativeTabs TAB = new CreativeTabs(MODID) {
        @Override
        public ItemStack createIcon() {
            return ModContent.DOORS.isEmpty() ? new ItemStack(Items.IRON_DOOR)
                    : new ItemStack(Item.getItemFromBlock(ModContent.DOORS.get(0)));
        }

        /**
         * Fixed order instead of registry order: normal doors, their locked and security twins, then
         * the tools and cards. Keeping the lists separate means the order does not depend on
         * registration.
         */
        @Override
        public void displayAllRelevantItems(NonNullList<ItemStack> items) {
            for (BlockDoorGeneric door : displayOrder(ModContent.NORMAL_DOORS)) items.add(new ItemStack(door));
            for (BlockDoorGeneric door : displayOrder(ModContent.LOCKED_DOORS)) items.add(new ItemStack(door));
            for (BlockDoorGeneric door : displayOrder(ModContent.SECURITY_DOORS)) items.add(new ItemStack(door));
            // The placeholder Stasis threshold doors are still doors, so they sit with the rest.
            items.add(new ItemStack(ModContent.VOID_DOOR));
            items.add(new ItemStack(ModContent.VOID_EXIT_DOOR));
            items.add(new ItemStack(ModContent.SCREWDRIVER));
            items.add(new ItemStack(ModContent.KEYPAD));
            items.add(new ItemStack(ModContent.KEYCARD_SCANNER));
            items.add(new ItemStack(ModContent.KEYCARD_PROGRAMMER));
            items.add(new ItemStack(ModContent.KEYCARD_REVERSE_ENGINEERING_STATION));
            items.add(new ItemStack(ModContent.SAFE));
            items.add(new ItemStack(ModContent.BIOMETRIC_SAFE));
            for (ItemRfidCard card : ModContent.RFID_CARDS) items.add(new ItemStack(card));
            for (ItemRfidCard card : ModContent.UAC_CARDS) items.add(new ItemStack(card));
            for (ItemRfidCard card : ModContent.SCP_CARDS) items.add(new ItemStack(card));
            for (ItemRfidCard card : ModContent.O5_CARDS) items.add(new ItemStack(card));
            for (ItemRfidCard card : ModContent.VOID_IDEA_CARDS) items.add(new ItemStack(card));
            items.add(new ItemStack(ModContent.APERTURE_SCIENCE_KEYCARD));
            items.add(new ItemStack(ModContent.DEVELOPER_KEYCARD));
            for (ItemRfidCard card : ModContent.LEVEL_ACCESS_CARDS) items.add(new ItemStack(card));
            items.add(new ItemStack(ModContent.BIOMETRIC_KEYCARD));
            items.add(new ItemStack(ModContent.OPERATOR_KEYCARD));
            items.add(new ItemStack(ModContent.BIOMETRIC_OPERATOR_KEYCARD));
            items.add(new ItemStack(ModContent.CREATIVE_KEYCARD));
            items.add(new ItemStack(ModContent.KYN_KEYCARD));
            items.add(new ItemStack(ModContent.RELAY_KEY));
            items.add(new ItemStack(ModContent.BIOMETRIC_RELAY_KEY));
            items.add(new ItemStack(ModContent.KEYCARD_HOLDER));
            items.add(new ItemStack(ModContent.DOCUMENTS_FOLDER));
            items.add(new ItemStack(ModContent.SAFE_BINDING_KEY));
            items.add(new ItemStack(ModContent.REDSTONE_RELAY_KEY));
            items.add(new ItemStack(ModContent.MOTION_RELAY_KEY));
            items.add(new ItemStack(ModContent.TERMINAL_RELAY_KEY));
            items.add(new ItemStack(ModContent.TERMINAL_BACKUP_KEY));
            items.add(new ItemStack(ModContent.WEAPONS_RELAY_KEY));
            items.add(new ItemStack(ModContent.UNDEFINED_RELAY_KEY));
            items.add(new ItemStack(ModContent.BREAKER_RELAY_KEY));
            items.add(new ItemStack(ModContent.EMANCIPATION_RELAY_KEY));
            items.add(new ItemStack(ModContent.COGNITIVE_RELAY_KEY));
            items.add(new ItemStack(ModContent.EXTRACTION_RELAY_KEY));
            items.add(new ItemStack(ModContent.CREATIVE_RELAY_KEY));
            items.add(new ItemStack(ModContent.ENERGY_RELAY_KEY));
            items.add(new ItemStack(ModContent.REDSTONE_GATE));
            items.add(new ItemStack(ModContent.ENERGY_GATE));
            items.add(new ItemStack(ModContent.SPEAKER));
            items.add(new ItemStack(ModContent.COGNITIVE_DAMPENER));
            items.add(new ItemStack(ModContent.COMPACT_COGNITIVE_DAMPENER));
            items.add(new ItemStack(ModContent.VOID_FABRIC));
            items.add(new ItemStack(ModContent.AMNESTIC_PILLS));
            items.add(new ItemStack(ModContent.MOTION_SENSOR));
            items.add(new ItemStack(ModContent.MONITOR_SETUP));
            items.add(new ItemStack(ModContent.TRIPLE_MONITOR_SETUP));
            items.add(new ItemStack(ModContent.DUAL_MONITOR_SETUP));
            items.add(new ItemStack(ModContent.DUAL_MONITOR_SETUP_2X2));
            items.add(new ItemStack(ModContent.SINGLE_MONITOR_SETUP));
            items.add(new ItemStack(ModContent.SPATIAL_DISRUPTER));
            items.add(new ItemStack(ModContent.THERMITE_CHARGE));
            items.add(new ItemStack(ModContent.EMANCIPATION_GRILL));
            items.add(new ItemStack(ModContent.EMANCIPATION_GRILL_HORIZONTAL));
            // The armor cages sit next to the grills in the tab.
            items.add(new ItemStack(ModContent.ARMOR_CAGE));
            items.add(new ItemStack(ModContent.ARMOR_CAGE_WALL));
            items.add(new ItemStack(ModContent.REDSTONE_MONOCLE));
            items.add(new ItemStack(ModContent.ENERGY_MONOCLE));
            items.add(new ItemStack(ModContent.SECURITY_SHROUD_HELMET));
            items.add(new ItemStack(ModContent.SECURITY_SHROUD_CHESTPLATE));
            items.add(new ItemStack(ModContent.SECURITY_SHROUD_LEGGINGS));
            items.add(new ItemStack(ModContent.SECURITY_SHROUD_BOOTS));
            items.add(new ItemStack(ModContent.WRAITH_HELMET));
            items.add(new ItemStack(ModContent.WRAITH_CHESTPLATE));
            items.add(new ItemStack(ModContent.WRAITH_LEGGINGS));
            items.add(new ItemStack(ModContent.WRAITH_BOOTS));
            ConcreteSet.addCreativeStacks(items);
            HLBlocksContent.addCreativeStacks(items);
            // New crafting components and desk-only blocks go at the end.
            items.add(new ItemStack(ModContent.ID_CHIP));
            items.add(new ItemStack(ModContent.MONITOR_SCREEN));
            items.add(new ItemStack(ModContent.UNCASED_USB));
            items.add(new ItemStack(ModContent.CIRCUIT_BOARD));
            items.add(new ItemStack(ModContent.CARD_READER));
            items.add(new ItemStack(ModContent.RFID_CHIP));
            for (BlockDesk desk : ModContent.DESKS) items.add(new ItemStack(desk));
            for (BlockMonitorOnly monitor : ModContent.MONITORS) items.add(new ItemStack(monitor));
            // Newest barred fence pieces sit at the very bottom of the registry/tab.
            for (BlockBarredFence fence : ModContent.BARRED_FENCE_BLOCKS) items.add(new ItemStack(fence));
            // Chain-link fence pieces follow them at the bottom.
            for (BlockChainLinkFence fence : ModContent.CHAIN_LINK_FENCE_BLOCKS) items.add(new ItemStack(fence));
            // Wide chain-link fences sit after the other chain-link fences at the bottom.
            for (BlockChainLinkFenceWide fence : ModContent.WIDE_CHAIN_LINK_FENCE_BLOCKS) {
                items.add(new ItemStack(fence));
            }
            // 2x2 chain-link fences sit after the wide chain-link fences at the bottom.
            for (BlockChainLinkFence2x2 fence : ModContent.TWO_BY_TWO_CHAIN_LINK_FENCE_BLOCKS) {
                items.add(new ItemStack(fence));
            }
            // 1 by 2 wide corner pieces sit after the 2x2 chain-link fences at the bottom.
            for (BlockChainLinkFenceWideCorner fence : ModContent.WIDE_CORNER_CHAIN_LINK_FENCE_BLOCKS) {
                items.add(new ItemStack(fence));
            }
            // 3 by 3 chain-link fence pieces follow the earlier chain-link fences.
            for (BlockChainLinkFence3x3 fence : ModContent.THREE_BY_THREE_CHAIN_LINK_FENCE_BLOCKS) {
                items.add(new ItemStack(fence));
            }
            // 3 by 1 chain-link fence pieces sit at the very bottom of the tab.
            for (BlockChainLinkFence3x3 fence : ModContent.THREE_BY_ONE_CHAIN_LINK_FENCE_BLOCKS) {
                items.add(new ItemStack(fence));
            }
            // Chain-link fence T and four-way junctions follow the 3 by 1 pieces at the bottom.
            for (BlockChainLinkFenceWideCorner fence : ModContent.WIDE_CORNER_CHAIN_LINK_FENCE_JUNCTIONS) {
                items.add(new ItemStack(fence));
            }
            for (BlockChainLinkFence fence : ModContent.CHAIN_LINK_FENCE_JUNCTIONS) {
                items.add(new ItemStack(fence));
            }
            for (BlockChainLinkFence3x3 fence : ModContent.THREE_BY_THREE_CHAIN_LINK_FENCE_JUNCTIONS) {
                items.add(new ItemStack(fence));
            }
            // The armor cage ramp sits after the fences.
            items.add(new ItemStack(ModContent.ARMOR_CAGE_RAMP));
            // The static deco vent sits at the very bottom of the tab, as requested.
            items.add(new ItemStack(ModContent.VENT_DECO));
            // Razor Wire follows the deco vent at the bottom of the tab.
            items.add(new ItemStack(ModContent.RAZOR_WIRE));
            // Safety sign templates follow Razor Wire at the bottom of the tab.
            for (SafetySignTemplate template : SafetySignTemplate.values()) {
                items.add(new ItemStack(ModContent.SAFETY_SIGN, 1, template.ordinal()));
            }
            // Reinforced Glass sits after the safety signs at the bottom of the tab.
            items.add(new ItemStack(ModContent.BULLETPROOF_GLASS));
            // Reinforced Glass Slab follows Reinforced Glass at the bottom of the tab.
            items.add(new ItemStack(ModContent.REINFORCED_GLASS_SLAB));
        }

        @Override
        public String getTranslationKey() {
            // Fallback so the tab name never shows a raw translation key.
            String key = "itemGroup." + getTabLabel();
            return Names.canTranslate(key) ? key : "Closedsecurity";
        }
    };

    /** Moves each 3x3 door directly after its 2x2 counterpart for creative-tab display. */
    private static List<BlockDoorGeneric> displayOrder(List<BlockDoorGeneric> doors) {
        List<BlockDoorGeneric> out = new ArrayList<>(doors);
        for (int i = 0; i < out.size(); i++) {
            BlockDoorGeneric door = out.get(i);
            String name = door.decl.name;
            if (!name.endsWith("_3x3")) continue;
            String base = name.substring(0, name.length() - 4);
            int baseIndex = -1;
            for (int j = 0; j < out.size(); j++) {
                if (out.get(j).decl.name.equals(base)) {
                    baseIndex = j;
                    break;
                }
            }
            if (baseIndex >= 0 && baseIndex < i) {
                out.remove(i);
                out.add(baseIndex + 1, door);
                i = baseIndex + 1;
            }
        }
        return out;
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // Read the armor tuning before any item is constructed, so durability/protection values
        // and the configurable armor lists are available from the first registration.
        ModConfig.loadAll(event.getSuggestedConfigurationFile().getParentFile());
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new CommandStasis());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        // Every item is registered now, so this is the first safe point to report bad config
        // entries for pack authors.
        SecurityShroudConfig.logUnresolvedItems();
        proxy.postInit(event);
    }
}
