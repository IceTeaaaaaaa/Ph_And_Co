package com.bruno.ph_and_co.datagen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PhAndCoAssetGenerator {

    private PhAndCoAssetGenerator() {}

    public static void generateMissingAssets(Path assetsRoot) {
        try {
            Path blockTex = assetsRoot.resolve("textures/block");
            Path itemTex = assetsRoot.resolve("textures/item");
            Path ponderDir = assetsRoot.resolve("ponder");
            Files.createDirectories(blockTex);
            Files.createDirectories(itemTex);
            Files.createDirectories(ponderDir);

            generateTextures(blockTex, itemTex);
            generatePonderStructures(ponderDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate PhAndCo assets", e);
        }
    }

    private static float noise(int x, int y, int seed) {
        int n = x * 374761393 + y * 668265263 + seed * 1442695041;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 0xFF) / 255.0f;
    }

    private static int argb(int r, int g, int b, int a) {
        int ca = Math.max(0, Math.min(255, a));
        int cr = Math.max(0, Math.min(255, r));
        int cg = Math.max(0, Math.min(255, g));
        int cb = Math.max(0, Math.min(255, b));
        return (ca << 24) | (cr << 16) | (cg << 8) | cb;
    }

    private static int rgb(int r, int g, int b) {
        return argb(r, g, b, 255);
    }

    private static void saveOre(Path path, int[] baseRgb, int[] veinRgb, int[] hiRgb, int seed) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int[][] veins = {{3,4},{4,4},{5,3},{10,5},{11,5},{11,6},{5,10},{6,10},{6,11},{11,11},{12,11},{4,12},{9,8},{10,8}};
        int[][] his = {{4,4},{11,5},{6,10},{11,11}};
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int v = Math.round((noise(x, y, seed) - 0.5f) * 22);
                boolean isHi = false, isVein = false;
                for (int[] h : his) if (h[0] == x && h[1] == y) { isHi = true; break; }
                for (int[] vn : veins) if (vn[0] == x && vn[1] == y) { isVein = true; break; }
                if (isHi) img.setRGB(x, y, rgb(hiRgb[0], hiRgb[1], hiRgb[2]));
                else if (isVein) img.setRGB(x, y, rgb(veinRgb[0], veinRgb[1], veinRgb[2]));
                else img.setRGB(x, y, rgb(baseRgb[0] + v, baseRgb[1] + v, baseRgb[2] + v));
            }
        }
        ImageIO.write(img, "PNG", path.toFile());
    }

    private static void saveMetalBlock(Path path, int[] mainRgb, int[] edgeRgb, int[] hiRgb, boolean raw, int seed) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int v = Math.round((noise(x, y, seed) - 0.5f) * (raw ? 28 : 12));
                if (!raw && (x == 0 || y == 0)) img.setRGB(x, y, rgb(hiRgb[0], hiRgb[1], hiRgb[2]));
                else if (!raw && (x == 15 || y == 15)) img.setRGB(x, y, rgb(edgeRgb[0], edgeRgb[1], edgeRgb[2]));
                else {
                    int[] b = (!raw && ((x + y) % 8 == 0)) ? hiRgb : mainRgb;
                    img.setRGB(x, y, rgb(b[0] + v, b[1] + v, b[2] + v));
                }
            }
        }
        ImageIO.write(img, "PNG", path.toFile());
    }

    private static void saveRadiatorSide(Path path, int[] frame, int[] fin, int[] dark) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int[] c;
                if (x <= 1 || x >= 14 || y <= 1 || y >= 14) c = (x == 0 || x == 15 || y == 0 || y == 15) ? dark : frame;
                else if (y == 4 || y == 11) c = frame;
                else c = (x % 2 == 0) ? fin : dark;
                img.setRGB(x, y, rgb(c[0], c[1], c[2]));
            }
        }
        ImageIO.write(img, "PNG", path.toFile());
    }

    private static void saveRadiatorTop(Path path, int[] frame, int[] port, int[] dark) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int[] c;
                if (x == 0 || x == 15 || y == 0 || y == 15) c = dark;
                else if (x >= 5 && x <= 10 && y >= 5 && y <= 10) c = (x >= 6 && x <= 9 && y >= 6 && y <= 9) ? port : dark;
                else c = frame;
                img.setRGB(x, y, rgb(c[0], c[1], c[2]));
            }
        }
        ImageIO.write(img, "PNG", path.toFile());
    }

    private static void savePipingMold(Path path) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int[] c;
                if (x == 0 || x == 15 || y == 0 || y == 15) c = new int[]{65, 70, 76};
                else if ((x >= 4 && x <= 6 && y >= 3 && y <= 12) || (x >= 9 && x <= 11 && y >= 3 && y <= 12)) c = new int[]{38, 42, 46};
                else c = new int[]{105, 112, 120};
                img.setRGB(x, y, rgb(c[0], c[1], c[2]));
            }
        }
        ImageIO.write(img, "PNG", path.toFile());
    }

    private static void saveItemDisc(Path path, int[] fill, int[] border, int[] hi, float rx, float ry) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                float dx = (x - 7.5f) / rx;
                float dy = (y - 7.5f) / ry;
                float d = dx * dx + dy * dy;
                if (d <= 1.0f) {
                    int[] c = (d >= 0.72f) ? border : ((dx + dy < -0.35f) ? hi : fill);
                    img.setRGB(x, y, rgb(c[0], c[1], c[2]));
                } else {
                    img.setRGB(x, y, 0x00000000);
                }
            }
        }
        ImageIO.write(img, "PNG", path.toFile());
    }

    private static void savePipingItem(Path path, int[] fill, int[] border, int[] hi) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (y >= 2 && y <= 13 && x >= 3 && x <= 12) {
                    int[] c = (x == 3 || x == 12 || y == 2 || y == 13) ? border : ((x == 4 || x == 5) ? hi : fill);
                    img.setRGB(x, y, rgb(c[0], c[1], c[2]));
                } else {
                    img.setRGB(x, y, 0x00000000);
                }
            }
        }
        ImageIO.write(img, "PNG", path.toFile());
    }

    private static void generateTextures(Path blockTex, Path itemTex) throws IOException {
        saveOre(blockTex.resolve("silver_ore.png"), new int[]{125,125,125}, new int[]{195,208,220}, new int[]{235,244,252}, 11);
        saveOre(blockTex.resolve("deepslate_silver_ore.png"), new int[]{78,78,84}, new int[]{190,205,218}, new int[]{235,244,252}, 22);
        saveMetalBlock(blockTex.resolve("raw_silver_block.png"), new int[]{182,195,206}, new int[]{130,145,158}, new int[]{225,235,245}, true, 33);
        saveMetalBlock(blockTex.resolve("silver_block.png"), new int[]{208,218,228}, new int[]{156,168,180}, new int[]{240,247,255}, false, 44);

        saveRadiatorSide(blockTex.resolve("copper_radiator_side.png"), new int[]{198,110,78}, new int[]{224,135,98}, new int[]{110,58,42});
        saveRadiatorTop(blockTex.resolve("copper_radiator_top.png"), new int[]{198,110,78}, new int[]{74,148,212}, new int[]{110,58,42});
        saveRadiatorSide(blockTex.resolve("silver_radiator_side.png"), new int[]{195,208,220}, new int[]{225,236,245}, new int[]{112,124,136});
        saveRadiatorTop(blockTex.resolve("silver_radiator_top.png"), new int[]{195,208,220}, new int[]{74,148,212}, new int[]{112,124,136});
        saveRadiatorSide(blockTex.resolve("gold_radiator_side.png"), new int[]{235,192,52}, new int[]{252,222,90}, new int[]{145,108,24});
        saveRadiatorTop(blockTex.resolve("gold_radiator_top.png"), new int[]{235,192,52}, new int[]{74,148,212}, new int[]{145,108,24});

        savePipingMold(blockTex.resolve("piping_mold.png"));
        savePipingMold(itemTex.resolve("piping_mold.png"));

        saveItemDisc(itemTex.resolve("raw_silver.png"), new int[]{188,200,212}, new int[]{118,130,142}, new int[]{235,245,255}, 5.0f, 4.5f);
        saveItemDisc(itemTex.resolve("silver_ingot.png"), new int[]{210,220,230}, new int[]{138,148,160}, new int[]{242,248,255}, 5.5f, 3.5f);
        saveItemDisc(itemTex.resolve("silver_nugget.png"), new int[]{210,220,230}, new int[]{138,148,160}, new int[]{242,248,255}, 3.0f, 3.0f);
        saveItemDisc(itemTex.resolve("silver_plate.png"), new int[]{212,222,232}, new int[]{140,152,165}, new int[]{244,250,255}, 5.5f, 5.5f);
        saveItemDisc(itemTex.resolve("heated_silver_plate.png"), new int[]{245,165,95}, new int[]{195,85,35}, new int[]{255,230,170}, 5.5f, 5.5f);
        saveItemDisc(itemTex.resolve("molten_silver_bucket.png"), new int[]{216,226,234}, new int[]{130,138,146}, new int[]{255,220,160}, 5.2f, 5.5f);

        savePipingItem(itemTex.resolve("copper_piping.png"), new int[]{210,118,82}, new int[]{128,66,44}, new int[]{242,162,126});
        savePipingItem(itemTex.resolve("silver_piping.png"), new int[]{205,216,228}, new int[]{132,144,156}, new int[]{242,248,255});
        savePipingItem(itemTex.resolve("gold_piping.png"), new int[]{240,198,56}, new int[]{156,116,24}, new int[]{255,236,120});
        savePipingItem(itemTex.resolve("heavy_fluid_pipe.png"), new int[]{142,152,164}, new int[]{78,86,96}, new int[]{198,118,82});
        saveItemDisc(itemTex.resolve("heavy_pump.png"), new int[]{135,145,158}, new int[]{72,80,90}, new int[]{218,155,72}, 5.5f, 5.5f);
    }

    private record PaletteEntry(String name, Map<String, String> props) {
        static PaletteEntry of(String name, String... kv) {
            Map<String, String> m = new LinkedHashMap<>();
            for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
            return new PaletteEntry(name, m);
        }
    }

    private record BlockEntry(int x, int y, int z, int state) {}

    private static void saveStructureNbt(Path path, int sx, int sy, int sz, List<PaletteEntry> palette, List<BlockEntry> blocks) throws IOException {
        CompoundTag root = new CompoundTag();
        root.putInt("DataVersion", 3953);

        ListTag sizeTag = new ListTag();
        sizeTag.add(IntTag.valueOf(sx));
        sizeTag.add(IntTag.valueOf(sy));
        sizeTag.add(IntTag.valueOf(sz));
        root.put("size", sizeTag);

        ListTag paletteTag = new ListTag();
        for (PaletteEntry p : palette) {
            CompoundTag pt = new CompoundTag();
            pt.putString("Name", p.name());
            if (!p.props().isEmpty()) {
                CompoundTag propsTag = new CompoundTag();
                p.props().forEach(propsTag::putString);
                pt.put("Properties", propsTag);
            }
            paletteTag.add(pt);
        }
        root.put("palette", paletteTag);

        ListTag blocksTag = new ListTag();
        for (BlockEntry b : blocks) {
            CompoundTag bt = new CompoundTag();
            bt.putInt("state", b.state());
            ListTag posTag = new ListTag();
            posTag.add(IntTag.valueOf(b.x()));
            posTag.add(IntTag.valueOf(b.y()));
            posTag.add(IntTag.valueOf(b.z()));
            bt.put("pos", posTag);
            blocksTag.add(bt);
        }
        root.put("blocks", blocksTag);
        root.put("entities", new ListTag());

        NbtIo.writeCompressed(root, path);
    }

    private static void addFloor(List<BlockEntry> blocks, int sx, int sz, int stateA, int stateB) {
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                blocks.add(new BlockEntry(x, 0, z, ((x + z) % 2 == 0) ? stateA : stateB));
            }
        }
    }

    private static void generatePonderStructures(Path ponderDir) throws IOException {
        // 1. Tier 1 Greenhouse (7x5x7)
        {
            List<PaletteEntry> pal = List.of(
                    PaletteEntry.of("minecraft:air"), // 0
                    PaletteEntry.of("minecraft:polished_andesite"), // 1
                    PaletteEntry.of("minecraft:smooth_stone"), // 2
                    PaletteEntry.of("create:blaze_burner", "blaze", "kindled"), // 3
                    PaletteEntry.of("ph_and_co:heavy_tank"), // 4
                    PaletteEntry.of("create:fluid_valve", "facing", "up", "enabled", "true"), // 5
                    PaletteEntry.of("minecraft:farmland", "moisture", "7"), // 6
                    PaletteEntry.of("minecraft:wheat", "age", "7"), // 7
                    PaletteEntry.of("minecraft:glass") // 8
            );
            List<BlockEntry> b = new ArrayList<>();
            addFloor(b, 7, 7, 1, 2);
            for (int x = 2; x <= 4; x++) {
                for (int z = 2; z <= 4; z++) {
                    if (x == 3 && z == 3) continue;
                    b.add(new BlockEntry(x, 1, z, 6));
                    b.add(new BlockEntry(x, 2, z, 7));
                }
            }
            b.add(new BlockEntry(3, 1, 3, 3));
            b.add(new BlockEntry(3, 2, 3, 4));
            b.add(new BlockEntry(3, 3, 3, 5));
            for (int x = 1; x <= 5; x++) {
                for (int z = 1; z <= 5; z++) {
                    b.add(new BlockEntry(x, 4, z, 8));
                }
            }
            saveStructureNbt(ponderDir.resolve("heavy_tank_tier1_greenhouse.nbt"), 7, 5, 7, pal, b);
        }

        // 2. Tier 2 Pressure Chamber & Radiator Cooling Loop (7x5x7)
        {
            List<PaletteEntry> pal = List.of(
                    PaletteEntry.of("minecraft:air"), // 0
                    PaletteEntry.of("minecraft:polished_andesite"), // 1
                    PaletteEntry.of("minecraft:smooth_stone"), // 2
                    PaletteEntry.of("create:blaze_burner", "blaze", "kindled"), // 3
                    PaletteEntry.of("ph_and_co:heavy_tank"), // 4
                    PaletteEntry.of("ph_and_co:heavy_pump", "facing", "east"), // 5
                    PaletteEntry.of("ph_and_co:heavy_fluid_pipe", "east", "true", "west", "true", "north", "false", "south", "false", "up", "false", "down", "false"), // 6
                    PaletteEntry.of("ph_and_co:copper_radiator", "facing", "north"), // 7
                    PaletteEntry.of("ph_and_co:silver_radiator", "facing", "north"), // 8
                    PaletteEntry.of("ph_and_co:gold_radiator", "facing", "north") // 9
            );
            List<BlockEntry> b = new ArrayList<>();
            addFloor(b, 7, 7, 1, 2);
            for (int x = 2; x <= 3; x++) {
                for (int z = 2; z <= 3; z++) {
                    b.add(new BlockEntry(x, 1, z, 3));
                    b.add(new BlockEntry(x, 2, z, 4));
                    b.add(new BlockEntry(x, 3, z, 4));
                }
            }
            b.add(new BlockEntry(4, 2, 2, 5));
            b.add(new BlockEntry(5, 2, 2, 6));
            b.add(new BlockEntry(5, 2, 3, 7));
            b.add(new BlockEntry(4, 2, 3, 6));
            b.add(new BlockEntry(5, 1, 4, 8));
            b.add(new BlockEntry(5, 1, 5, 9));
            saveStructureNbt(ponderDir.resolve("heavy_tank_tier2_pressure_chamber.nbt"), 7, 5, 7, pal, b);
        }

        // 3. Tier 3 Heater Core 3x3 (7x5x7)
        {
            List<PaletteEntry> pal = List.of(
                    PaletteEntry.of("minecraft:air"), // 0
                    PaletteEntry.of("minecraft:polished_andesite"), // 1
                    PaletteEntry.of("minecraft:snow_block"), // 2
                    PaletteEntry.of("create:blaze_burner", "blaze", "seething"), // 3
                    PaletteEntry.of("ph_and_co:heavy_tank"), // 4
                    PaletteEntry.of("ph_and_co:heavy_pump", "facing", "east") // 5
            );
            List<BlockEntry> b = new ArrayList<>();
            addFloor(b, 7, 7, 1, 2);
            for (int x = 2; x <= 4; x++) {
                for (int z = 2; z <= 4; z++) {
                    b.add(new BlockEntry(x, 1, z, 3));
                    b.add(new BlockEntry(x, 2, z, 4));
                    b.add(new BlockEntry(x, 3, z, 4));
                }
            }
            b.add(new BlockEntry(1, 2, 3, 5));
            saveStructureNbt(ponderDir.resolve("heavy_tank_tier3_heater_core.nbt"), 7, 5, 7, pal, b);
        }
    }
}
