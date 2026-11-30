package com.bruno.ph_and_co.block;

import com.bruno.ph_and_co.item.HeavyTankItem;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlocks {
    public static final String MOD_ID = "ph_and_co";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredBlock<Block> HEAVY_TANK = registerHeavyTankBlock("heavy_tank",
            () -> new HeavyTankBlock(BlockBehaviour.Properties.of()
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<ForgingPressBlock> FORGING_PRESS = registerBlock("forging_press",
            () -> new ForgingPressBlock(BlockBehaviour.Properties.of()
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    // -------------------------------------------------------------
    // Silver Ores & Storage Blocks
    // -------------------------------------------------------------
    public static final DeferredBlock<DropExperienceBlock> SILVER_ORE = registerBlock("silver_ore",
            () -> new DropExperienceBlock(UniformInt.of(0, 2), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE)
                    .mapColor(MapColor.STONE)
                    .strength(3.0f, 3.0f)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_SILVER_ORE = registerBlock("deepslate_silver_ore",
            () -> new DropExperienceBlock(UniformInt.of(0, 2), BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE)
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(4.5f, 3.0f)
                    .sound(SoundType.DEEPSLATE)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> RAW_SILVER_BLOCK = registerBlock("raw_silver_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK)
                    .mapColor(MapColor.RAW_IRON)
                    .strength(5.0f, 6.0f)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> SILVER_BLOCK = registerBlock("silver_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                    .mapColor(MapColor.METAL)
                    .strength(5.0f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    // -------------------------------------------------------------
    // 3-Tier Radiators
    // -------------------------------------------------------------
    public static final DeferredBlock<RadiatorBlock> COPPER_RADIATOR = registerBlock("copper_radiator",
            () -> new RadiatorBlock(RadiatorBlock.Tier.COPPER, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<RadiatorBlock> SILVER_RADIATOR = registerBlock("silver_radiator",
            () -> new RadiatorBlock(RadiatorBlock.Tier.SILVER, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<RadiatorBlock> GOLD_RADIATOR = registerBlock("gold_radiator",
            () -> new RadiatorBlock(RadiatorBlock.Tier.GOLD, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(3.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    // -------------------------------------------------------------
    // Heavy Pipe & Heavy Mechanical Pump (4x Efficiency)
    // -------------------------------------------------------------
    public static final DeferredBlock<HeavyFluidPipeBlock> HEAVY_FLUID_PIPE = registerBlock("heavy_fluid_pipe",
            () -> new HeavyFluidPipeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredBlock<HeavyPumpBlock> HEAVY_PUMP = registerBlock("heavy_pump",
            () -> new HeavyPumpBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    // -------------------------------------------------------------
    // 3D Press Mold Blocks (Items registered in ModItems)
    // -------------------------------------------------------------
    public static final DeferredBlock<PressMoldBlock> COMPONENT_MOLD = BLOCKS.register("component_mold",
            () -> new PressMoldBlock(PressMoldBlock.MoldType.COMPONENT, moldProperties()));

    public static final DeferredBlock<PressMoldBlock> SWORD_BLADE_MOLD = BLOCKS.register("sword_blade_mold",
            () -> new PressMoldBlock(PressMoldBlock.MoldType.SWORD_BLADE, moldProperties()));

    public static final DeferredBlock<PressMoldBlock> PICKAXE_HEAD_MOLD = BLOCKS.register("pickaxe_head_mold",
            () -> new PressMoldBlock(PressMoldBlock.MoldType.PICKAXE_HEAD, moldProperties()));

    public static final DeferredBlock<PressMoldBlock> AXE_HEAD_MOLD = BLOCKS.register("axe_head_mold",
            () -> new PressMoldBlock(PressMoldBlock.MoldType.AXE_HEAD, moldProperties()));

    public static final DeferredBlock<PressMoldBlock> SHOVEL_HEAD_MOLD = BLOCKS.register("shovel_head_mold",
            () -> new PressMoldBlock(PressMoldBlock.MoldType.SHOVEL_HEAD, moldProperties()));

    public static final DeferredBlock<PressMoldBlock> HOE_HEAD_MOLD = BLOCKS.register("hoe_head_mold",
            () -> new PressMoldBlock(PressMoldBlock.MoldType.HOE_HEAD, moldProperties()));

    public static final DeferredBlock<PressMoldBlock> NAIL_MOLD = BLOCKS.register("nail_mold",
            () -> new PressMoldBlock(PressMoldBlock.MoldType.NAIL, moldProperties()));

    public static final DeferredBlock<PressMoldBlock> SCREW_MOLD = BLOCKS.register("screw_mold",
            () -> new PressMoldBlock(PressMoldBlock.MoldType.SCREW, moldProperties()));

    public static final DeferredBlock<PressMoldBlock> PIPING_MOLD = BLOCKS.register("piping_mold",
            () -> new PressMoldBlock(PressMoldBlock.MoldType.PIPING, moldProperties()));

    public static final DeferredBlock<SunflowerCropBlock> SUNFLOWER_CROP = BLOCKS.register("sunflower_crop",
            () -> new SunflowerCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)
                    .noCollission()
                    .randomTicks()
                    .instabreak()
                    .sound(SoundType.CROP)
                    .pushReaction(PushReaction.DESTROY)));

    // -------------------------------------------------------------
    // Placeable Jar Blocks (Items registered in ModItems)
    // -------------------------------------------------------------
    public static final DeferredBlock<JarBlock> GLASS_JAR = BLOCKS.register("glass_jar",
            () -> new JarBlock(jarProperties()));

    public static final DeferredBlock<JarBlock> WATER_JAR = BLOCKS.register("water_jar",
            () -> new JarBlock(jarProperties()));

    public static final DeferredBlock<JarBlock> SUNFLOWER_OIL_JAR = BLOCKS.register("sunflower_oil_jar",
            () -> new JarBlock(jarProperties()));

    public static final DeferredBlock<JarBlock> BRINE_JAR = BLOCKS.register("brine_jar",
            () -> new JarBlock(jarProperties()));

    // -------------------------------------------------------------
    // Tempering Cauldrons (Oil & Brine)
    // -------------------------------------------------------------
    public static final DeferredBlock<ModLayeredCauldronBlock> OIL_CAULDRON = BLOCKS.register("oil_cauldron",
            () -> new ModLayeredCauldronBlock(
                    ModCauldronInteractions.OIL,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON),
                    false
            ));

    public static final DeferredBlock<ModLayeredCauldronBlock> BRINE_CAULDRON = BLOCKS.register("brine_cauldron",
            () -> new ModLayeredCauldronBlock(
                    ModCauldronInteractions.BRINE,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON),
                    true
            ));

    private static BlockBehaviour.Properties jarProperties() {
        return BlockBehaviour.Properties.of()
                .strength(0.4f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties moldProperties() {
        return BlockBehaviour.Properties.of()
                .strength(2.0f)
                .sound(SoundType.ANVIL)
                .noOcclusion()
                .pushReaction(PushReaction.NORMAL);
    }

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Supplier<T> block) {
        DeferredBlock<T> toReturn = BLOCKS.register(name, block);
        BLOCK_ITEMS.register(name, () -> new BlockItem(toReturn.get(), new Item.Properties()));
        return toReturn;
    }

    private static <T extends Block> DeferredBlock<T> registerHeavyTankBlock(String name, Supplier<T> block) {
        DeferredBlock<T> toReturn = BLOCKS.register(name, block);
        BLOCK_ITEMS.register(name, () -> new HeavyTankItem(toReturn.get(), new Item.Properties()));
        return toReturn;
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        BLOCK_ITEMS.register(eventBus);
    }
}
