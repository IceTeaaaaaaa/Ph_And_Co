package com.bruno.ph_and_co.item;

import com.bruno.ph_and_co.PhAndCoMod;
import com.bruno.ph_and_co.block.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PhAndCoMod.MOD_ID);

    // -------------------------------------------------------------
    // Heated Plates and Ingots
    // -------------------------------------------------------------
    public static final DeferredItem<Item> HEATED_IRON_PLATE = ITEMS.registerSimpleItem("heated_iron_plate", new Item.Properties());
    public static final DeferredItem<Item> HEATED_GOLD_PLATE = ITEMS.registerSimpleItem("heated_gold_plate", new Item.Properties());
    public static final DeferredItem<Item> HEATED_COPPER_PLATE = ITEMS.registerSimpleItem("heated_copper_plate", new Item.Properties());
    public static final DeferredItem<Item> HEATED_BRASS_PLATE = ITEMS.registerSimpleItem("heated_brass_plate", new Item.Properties());
    public static final DeferredItem<Item> HEATED_STEEL_PLATE = ITEMS.registerSimpleItem("heated_steel_plate", new Item.Properties());
    public static final DeferredItem<Item> HEATED_SILVER_PLATE = ITEMS.registerSimpleItem("heated_silver_plate", new Item.Properties());
    public static final DeferredItem<Item> HEATED_GOLD_INGOT = ITEMS.registerSimpleItem("heated_gold_ingot", new Item.Properties());
    public static final DeferredItem<Item> HEATED_BRASS_INGOT = ITEMS.registerSimpleItem("heated_brass_ingot", new Item.Properties());
    public static final DeferredItem<Item> GOLD_PLATE = ITEMS.registerSimpleItem("gold_plate", new Item.Properties());
    public static final DeferredItem<Item> BRASS_PLATE = ITEMS.registerSimpleItem("brass_plate", new Item.Properties());
    public static final DeferredItem<Item> SILVER_PLATE = ITEMS.registerSimpleItem("silver_plate", new Item.Properties());
    public static final DeferredItem<Item> REINFORCED_STEEL_PLATE = ITEMS.registerSimpleItem("reinforced_steel_plate", new Item.Properties());

    // -------------------------------------------------------------
    // Silver Chain & Piping Items
    // -------------------------------------------------------------
    public static final DeferredItem<Item> RAW_SILVER = ITEMS.registerSimpleItem("raw_silver", new Item.Properties());
    public static final DeferredItem<Item> SILVER_INGOT = ITEMS.registerSimpleItem("silver_ingot", new Item.Properties());
    public static final DeferredItem<Item> SILVER_NUGGET = ITEMS.registerSimpleItem("silver_nugget", new Item.Properties());

    public static final DeferredItem<Item> COPPER_PIPING = ITEMS.registerSimpleItem("copper_piping", new Item.Properties());
    public static final DeferredItem<Item> SILVER_PIPING = ITEMS.registerSimpleItem("silver_piping", new Item.Properties());
    public static final DeferredItem<Item> GOLD_PIPING = ITEMS.registerSimpleItem("gold_piping", new Item.Properties());


    // -------------------------------------------------------------
    // Incomplete materials
    // -------------------------------------------------------------
    public static final DeferredItem<Item> INCOMPLETE_NAILS = ITEMS.registerSimpleItem("incomplete_nails", new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_NAILS_STEEL = ITEMS.registerSimpleItem("incomplete_nails_steel", new Item.Properties());
    public static final DeferredItem<Item> INCOMPLETE_REINFORCED_STEEL_PLATE = ITEMS.registerSimpleItem("incomplete_reinforced_steel_plate", new Item.Properties());


    // -------------------------------------------------------------
    // Chemical Powders and Compounds
    // -------------------------------------------------------------
    public static final Supplier<Item> MORTAR = ITEMS.register("mortar", () -> new MortarItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> MORTAR_BASE = ITEMS.registerSimpleItem("mortar_base", new Item.Properties());
    public static final DeferredItem<Item> PESTLE = ITEMS.registerSimpleItem("pestle", new Item.Properties());


    public static final DeferredItem<Item> SILICA = ITEMS.registerSimpleItem("silica", new Item.Properties());
    public static final DeferredItem<Item> SALT = ITEMS.registerSimpleItem("salt", new Item.Properties());
    public static final DeferredItem<Item> CALCIUM = ITEMS.registerSimpleItem("calcium", new Item.Properties());
    public static final DeferredItem<Item> MAGNESIUM = ITEMS.registerSimpleItem("magnesium", new Item.Properties());
    public static final DeferredItem<Item> SULFUR = ITEMS.registerSimpleItem("sulfur", new Item.Properties());
    public static final DeferredItem<Item> CRUSHED_ANDESITE = ITEMS.registerSimpleItem("crushed_andesite", new Item.Properties());

    // -------------------------------------------------------------
    // Glass & Jars
    // -------------------------------------------------------------
    public static final DeferredItem<Item> GLASS_POWDER = ITEMS.registerSimpleItem("glass_powder", new Item.Properties());
    public static final DeferredItem<Item> REINFORCED_GLASS = ITEMS.registerSimpleItem("reinforced_glass", new Item.Properties());
    public static final DeferredItem<Item> HEATED_GLASS_PANEL = ITEMS.registerSimpleItem("heated_glass_panel", new Item.Properties());
    public static final DeferredItem<Item> SHATTERED_GLASS = ITEMS.registerSimpleItem("shattered_glass", new Item.Properties());
    public static final DeferredItem<Item> LOOSE_SAND = ITEMS.registerSimpleItem("loose_sand", new Item.Properties());
    public static final DeferredItem<Item> MOLTEN_GLASS_BLOB = ITEMS.registerSimpleItem("molten_glass_blob", new Item.Properties());
    public static final DeferredItem<Item> GLASS_JAR = ITEMS.register("glass_jar",
            () -> new GlassJarItem(ModBlocks.GLASS_JAR.get(), new Item.Properties()));
    public static final DeferredItem<Item> WATER_JAR = ITEMS.register("water_jar",
            () -> new BlockItem(ModBlocks.WATER_JAR.get(), new Item.Properties()));
    public static final DeferredItem<Item> BRINE_JAR = ITEMS.register("brine_jar",
            () -> new BlockItem(ModBlocks.BRINE_JAR.get(), new Item.Properties().craftRemainder(GLASS_JAR.get())));
    public static final DeferredItem<Item> BRINE_BUCKET = ITEMS.registerSimpleItem("brine_bucket",
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));


    // -------------------------------------------------------------
    // Crops and Oils
    // -------------------------------------------------------------
    public static final DeferredItem<Item> SUNFLOWER_SEEDS = ITEMS.register("sunflower_seeds",
            () -> new ItemNameBlockItem(ModBlocks.SUNFLOWER_CROP.get(), new Item.Properties()));
    public static final DeferredItem<Item> SUNFLOWER_OIL_JAR = ITEMS.register("sunflower_oil_jar",
            () -> new BlockItem(ModBlocks.SUNFLOWER_OIL_JAR.get(), new Item.Properties().craftRemainder(GLASS_JAR.get())));
    public static final DeferredItem<Item> SUNFLOWER_OIL_BUCKET = ITEMS.registerSimpleItem("sunflower_oil_bucket",
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));


    // -------------------------------------------------------------
    // Clock work & Forging Press Molds
    // -------------------------------------------------------------
    public static final DeferredItem<Item> NAIL = ITEMS.registerSimpleItem("nail", new Item.Properties());
    public static final DeferredItem<Item> NAIL_STEEL = ITEMS.registerSimpleItem("nail_steel", new Item.Properties());
    public static final DeferredItem<Item> BRASS_SCREW = ITEMS.registerSimpleItem("brass_screw", new Item.Properties());
    public static final DeferredItem<Item> RUDIMENTARY_COMPONENT = ITEMS.registerSimpleItem("rudimentary_component", new Item.Properties());
    public static final DeferredItem<Item> ESSENTIAL_COMPONENT = ITEMS.registerSimpleItem("essential_component", new Item.Properties());
    public static final DeferredItem<Item> SOPHISTICATED_COMPONENT = ITEMS.registerSimpleItem("sophisticated_component", new Item.Properties());
    public static final DeferredItem<Item> FLAWLESS_COMPONENT = ITEMS.registerSimpleItem("flawless_component", new Item.Properties());

    public static final DeferredItem<Item> COMPONENT_MOLD = ITEMS.register("component_mold",
            () -> new BlockItem(ModBlocks.COMPONENT_MOLD.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SWORD_BLADE_MOLD = ITEMS.register("sword_blade_mold",
            () -> new BlockItem(ModBlocks.SWORD_BLADE_MOLD.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> PICKAXE_HEAD_MOLD = ITEMS.register("pickaxe_head_mold",
            () -> new BlockItem(ModBlocks.PICKAXE_HEAD_MOLD.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> AXE_HEAD_MOLD = ITEMS.register("axe_head_mold",
            () -> new BlockItem(ModBlocks.AXE_HEAD_MOLD.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SHOVEL_HEAD_MOLD = ITEMS.register("shovel_head_mold",
            () -> new BlockItem(ModBlocks.SHOVEL_HEAD_MOLD.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> HOE_HEAD_MOLD = ITEMS.register("hoe_head_mold",
            () -> new BlockItem(ModBlocks.HOE_HEAD_MOLD.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> NAIL_MOLD = ITEMS.register("nail_mold",
            () -> new BlockItem(ModBlocks.NAIL_MOLD.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SCREW_MOLD = ITEMS.register("screw_mold",
            () -> new BlockItem(ModBlocks.SCREW_MOLD.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> PIPING_MOLD = ITEMS.register("piping_mold",
            () -> new BlockItem(ModBlocks.PIPING_MOLD.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> IRON_SCRAP = ITEMS.registerSimpleItem("iron_scrap", new Item.Properties());
    public static final DeferredItem<Item> STEEL_SCRAP = ITEMS.registerSimpleItem("steel_scrap", new Item.Properties());
}
