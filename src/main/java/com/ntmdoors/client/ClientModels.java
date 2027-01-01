// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockBarredFence;
import com.ntmdoors.block.BlockChainLinkFence;
import com.ntmdoors.block.BlockChainLinkFence2x2;
import com.ntmdoors.block.BlockChainLinkFence3x3;
import com.ntmdoors.block.BlockChainLinkFenceWide;
import com.ntmdoors.block.BlockChainLinkFenceWideCorner;
import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.concrete.ItemConcreteSlab;
import com.ntmdoors.hlblocks.ItemBlockGroup;
import com.ntmdoors.item.ItemArmorCage;
import com.ntmdoors.item.ItemArmorCageRamp;
import com.ntmdoors.item.ItemBarredFence;
import com.ntmdoors.item.ItemBlockConcreteVariant;
import com.ntmdoors.item.ItemChainLinkFence;
import com.ntmdoors.item.ItemChainLinkFence2x2;
import com.ntmdoors.item.ItemChainLinkFence3x3;
import com.ntmdoors.item.ItemChainLinkFenceWide;
import com.ntmdoors.item.ItemChainLinkFenceWideCorner;
import com.ntmdoors.item.ItemDoorBlock;
import com.ntmdoors.item.ItemRazorWire;
import com.ntmdoors.item.ItemSafetySign;
import com.ntmdoors.item.ItemVentDeco;
import com.ntmdoors.registry.ModContent;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.util.ResourceLocations;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = NTMDoors.MODID, value = Side.CLIENT)
public class ClientModels {

    private static final ModelResourceLocation EMPTY =
            new ModelResourceLocation(NTMDoors.MODID + ":door_empty", "normal");
    private static final ModelResourceLocation DOOR_ITEM =
            new ModelResourceLocation(NTMDoors.MODID + ":door_item", "inventory");
    private static final ModelResourceLocation REINFORCED_GLASS_SLAB_MODEL =
            new ModelResourceLocation(NTMDoors.MODID + ":reinforced_glass_slab", "normal");

    @SubscribeEvent
    public static void onModelBake(ModelBakeEvent e) {
        BulletproofGlassModel.install(e);
        ReinforcedGlassSlabModel.install(e);
    }

    @SubscribeEvent
    public static void onModelRegistry(ModelRegistryEvent e) {
        // The dynamic slab model reads the listed FACING from the blockstate itself, so route
        // every facing variant to one placeholder/baked-model key.
        ModelLoader.setCustomStateMapper(ModContent.REINFORCED_GLASS_SLAB, new StateMapperBase() {
            @Override
            protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                return REINFORCED_GLASS_SLAB_MODEL;
            }
        });
        for (BlockDoorGeneric block : ModContent.DOORS) {
            invisible(block);
            // Like HBM's ItemRenderLibraryDoors: draw the OBJ in the inventory instead of a flat icon.
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderDoorItem.INSTANCE);
        }
        for (BlockBarredFence block : ModContent.BARRED_FENCE_BLOCKS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderBarredFenceItem.INSTANCE);
        }
        for (BlockChainLinkFence block : ModContent.CHAIN_LINK_FENCE_BLOCKS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderChainLinkFenceItem.INSTANCE);
        }
        for (BlockChainLinkFenceWide block : ModContent.WIDE_CHAIN_LINK_FENCE_BLOCKS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderChainLinkFenceItem.INSTANCE);
        }
        for (BlockChainLinkFence2x2 block : ModContent.TWO_BY_TWO_CHAIN_LINK_FENCE_BLOCKS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderChainLinkFenceItem.INSTANCE);
        }
        for (BlockChainLinkFenceWideCorner block : ModContent.WIDE_CORNER_CHAIN_LINK_FENCE_BLOCKS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderChainLinkFenceItem.INSTANCE);
        }
        for (BlockChainLinkFence3x3 block : ModContent.THREE_BY_THREE_CHAIN_LINK_FENCE_BLOCKS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderChainLinkFenceItem.INSTANCE);
        }
        for (BlockChainLinkFence3x3 block : ModContent.THREE_BY_ONE_CHAIN_LINK_FENCE_BLOCKS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderChainLinkFenceItem.INSTANCE);
        }
        for (BlockChainLinkFenceWideCorner block : ModContent.WIDE_CORNER_CHAIN_LINK_FENCE_JUNCTIONS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderChainLinkFenceItem.INSTANCE);
        }
        for (BlockChainLinkFence block : ModContent.CHAIN_LINK_FENCE_JUNCTIONS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderChainLinkFenceItem.INSTANCE);
        }
        for (BlockChainLinkFence3x3 block : ModContent.THREE_BY_THREE_CHAIN_LINK_FENCE_JUNCTIONS) {
            invisible(block);
            Item.getItemFromBlock(block).setTileEntityItemStackRenderer(RenderChainLinkFenceItem.INSTANCE);
        }
        invisible(ModContent.ARMOR_CAGE);
        invisible(ModContent.ARMOR_CAGE_WALL);
        invisible(ModContent.ARMOR_CAGE_RAMP);
        Item.getItemFromBlock(ModContent.ARMOR_CAGE)
                .setTileEntityItemStackRenderer(RenderArmorCageItem.INSTANCE);
        Item.getItemFromBlock(ModContent.ARMOR_CAGE_WALL)
                .setTileEntityItemStackRenderer(RenderArmorCageItem.INSTANCE);
        Item.getItemFromBlock(ModContent.ARMOR_CAGE_RAMP)
                .setTileEntityItemStackRenderer(RenderArmorCageItem.INSTANCE);
        invisible(ModContent.KEYPAD);
        invisible(ModContent.KEYCARD_PROGRAMMER);
        invisible(ModContent.KEYCARD_REVERSE_ENGINEERING_STATION);
        invisible(ModContent.VENT_DECO);
        Item.getItemFromBlock(ModContent.VENT_DECO)
                .setTileEntityItemStackRenderer(RenderVentDecoItem.INSTANCE);
        invisible(ModContent.RAZOR_WIRE);
        Item.getItemFromBlock(ModContent.RAZOR_WIRE)
                .setTileEntityItemStackRenderer(RenderRazorWireItem.INSTANCE);
        invisible(ModContent.SAFETY_SIGN);

        // Sweep the item registry rather than listing items by hand.
        for (Item item : Item.REGISTRY) {
            ResourceLocation name = item.getRegistryName();
            if (name == null || !NTMDoors.MODID.equals(ResourceLocations.namespace(name))) continue;
            if (item instanceof ItemSafetySign) {
                safetySign((ItemSafetySign) item);
            } else if (item instanceof ItemDoorBlock || item instanceof ItemVentDeco
                    || item instanceof ItemRazorWire
                    || item instanceof ItemBarredFence
                    || item instanceof ItemChainLinkFence || item instanceof ItemChainLinkFenceWide
                    || item instanceof ItemChainLinkFence2x2
                    || item instanceof ItemChainLinkFenceWideCorner
                    || item instanceof ItemChainLinkFence3x3
                    || item instanceof ItemArmorCage
                    || item instanceof ItemArmorCageRamp) {
                // door_item is the builtin/entity 3D item model; the custom item renderer draws the OBJ.
                ModelLoader.setCustomModelResourceLocation(item, 0, DOOR_ITEM);
            } else if (item instanceof ItemBlockGroup) {
                hlGroup((ItemBlockGroup) item);
            } else if (item instanceof ItemConcreteSlab) {
                slabVariants((ItemConcreteSlab) item);
            } else if (item instanceof ItemBlockConcreteVariant) {
                variants((ItemBlockConcreteVariant) item);
            } else {
                inventory(item);
            }
        }
    }

    /** Each safety sign template metadata uses its own flat 64x64 plate icon. */
    private static void safetySign(ItemSafetySign item) {
        for (SafetySignTemplate template : SafetySignTemplate.values()) {
            ModelLoader.setCustomModelResourceLocation(item, template.ordinal(),
                    new ModelResourceLocation(new ResourceLocation(NTMDoors.MODID,
                            "safety_sign_" + template.getId()), "inventory"));
        }
    }

    /** Metadata concrete cubes use one item model per variant. */
    private static void variants(ItemBlockConcreteVariant item) {
        for (int meta = 0; meta < item.variantCount(); meta++) {
            ModelLoader.setCustomModelResourceLocation(item, meta, new ModelResourceLocation(
                    new ResourceLocation(NTMDoors.MODID, item.modelName(meta)), "inventory"));
        }
    }

    /** Metadata slab items use the existing half-slab item model for each variant. */
    private static void slabVariants(ItemConcreteSlab item) {
        for (int meta = 0; meta < item.variantCount(); meta++) {
            ModelLoader.setCustomModelResourceLocation(item, meta, new ModelResourceLocation(
                    new ResourceLocation(NTMDoors.MODID, item.itemModel(meta)), "inventory"));
        }
    }

    /** HL group items point at their blockstate variant, so the inventory icon is the 3D block. */
    private static void hlGroup(ItemBlockGroup item) {
        for (int meta = 0; meta < item.getVariantCount(); meta++) {
            ModelLoader.setCustomModelResourceLocation(item, meta,
                    new ModelResourceLocation(item.getRegistryName(),
                            "variant=" + item.getVariantName(meta)));
        }
    }

    private static void invisible(Block block) {
        ModelLoader.setCustomStateMapper(block, new StateMapperBase() {
            @Override
            protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                return EMPTY;
            }
        });
    }

    private static void inventory(Item item) {
        if (item == null || item.getRegistryName() == null) return;
        ModelLoader.setCustomModelResourceLocation(item, 0,
                new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
}
