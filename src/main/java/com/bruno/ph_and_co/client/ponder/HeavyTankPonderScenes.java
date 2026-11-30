package com.bruno.ph_and_co.client.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public class HeavyTankPonderScenes {

    public static void tier1Greenhouse(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("heavy_tank_greenhouse", "Tier 1 Heavy Tank: Greenhouse Vaporizer (1x1)");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos burnerPos = util.grid().at(3, 1, 3);
        BlockPos tankPos = util.grid().at(3, 2, 3);
        BlockPos valvePos = util.grid().at(3, 3, 3);

        // Step 1: Show Blaze Burner and 1x1 Heavy Tank
        scene.world().showSection(util.select().position(burnerPos), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(tankPos), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(70)
                .text("A single 1x1 Heavy Tank placed above a Blaze Burner acts as a Greenhouse Vaporizer.")
                .pointAt(util.vector().blockSurface(tankPos, Direction.WEST))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        // Step 2: Show Fluid Valve on top & farmland around
        scene.world().showSection(util.select().position(valvePos), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(1, 1, 1, 5, 1, 5), Direction.UP);
        scene.idle(15);

        scene.overlay().showText(80)
                .text("Pump Water into the tank (32,000 mB shared capacity) and place an open Create Fluid Valve directly on top.")
                .pointAt(util.vector().blockSurface(valvePos, Direction.WEST))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(90);

        // Step 3: Show Glass Roof enclosure
        scene.world().showSection(util.select().fromTo(1, 2, 1, 5, 4, 5), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showOutline(PonderPalette.GREEN, "greenhouse_area", util.select().fromTo(1, 1, 1, 5, 4, 5), 80);
        scene.overlay().showText(85)
                .text("When heated under a Glass Roof, warm steam hydrates farmland and accelerates crop growth across a 9x9 area—even in freezing biomes!")
                .pointAt(util.vector().topOf(util.grid().at(2, 1, 2)))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(95);

        scene.markAsFinished();
    }

    public static void tier2PressureChamber(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("heavy_tank_pressure_chamber", "Tier 2 Heavy Tank: Pressure Chamber & Radiator Cooling Loop");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(10);

        // 2x2 Blaze Burners at (2..3, 1, 2..3) and 2x2x2 Heavy Tank at (2..3, 2..3, 2..3)
        scene.world().showSection(util.select().fromTo(2, 1, 2, 3, 1, 3), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(2, 2, 2, 3, 3, 3), Direction.DOWN);
        scene.idle(15);

        BlockPos chamberFront = util.grid().at(2, 2, 2);
        scene.overlay().showOutline(PonderPalette.OUTPUT, "chamber_core", util.select().fromTo(2, 2, 2, 3, 3, 3), 75);
        scene.overlay().showText(75)
                .text("Arranging Heavy Tanks in a 2x1 or 2x2 footprint above Blaze Burners forms a Pressure Chamber (up to 6 blocks tall).")
                .pointAt(util.vector().blockSurface(chamberFront, Direction.WEST))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        // Explain temperature range & 3D I/O port configurator
        scene.overlay().showControls(util.vector().blockSurface(chamberFront, Direction.NORTH), Pointing.RIGHT, 60)
                .rightClick();
        scene.overlay().showText(85)
                .text("Right-click to open the Pressure Chamber UI. Use the 3D Port Configurator panel on the right to click any block and assign Cold Water In, Hot Water Out, or Molten Out ports!")
                .pointAt(util.vector().blockSurface(chamberFront, Direction.NORTH))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(95);

        // Show Heavy Pipes, Heavy Pump, and Radiator cooling loop
        scene.world().showSection(util.select().fromTo(0, 1, 0, 6, 4, 6), Direction.UP);
        scene.idle(15);

        BlockPos radiatorPos = util.grid().at(5, 2, 3);
        BlockPos pumpPos = util.grid().at(4, 2, 2);

        scene.overlay().showOutline(PonderPalette.BLUE, "radiator_loop", util.select().position(radiatorPos), 85);
        scene.overlay().showText(85)
                .text("Without cooling, a Pressure Chamber runs at 1,350 °C to 2,500 °C. To reach 700 °C–1,350 °C for safe metal reheating, circulate Cold Water and pump Hot Water through a Copper, Silver, or Gold Radiator!")
                .pointAt(util.vector().blockSurface(radiatorPos, Direction.UP))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(95);

        scene.overlay().showText(80)
                .text("Heavy Fluid Pipes and Heavy Mechanical Pumps move fluids with 4x the efficiency and 4x the pipe range (64 blocks) of standard Copper Pipes.")
                .pointAt(util.vector().blockSurface(pumpPos, Direction.UP))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.markAsFinished();
    }

    public static void tier3HeaterCore(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("heavy_tank_heater_core", "Tier 3 Heavy Tank: 3x3 Heater Core");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(10);

        // 3x3 Blaze Burners at (2..4, 1, 2..4)
        scene.world().showSection(util.select().fromTo(2, 1, 2, 4, 1, 4), Direction.DOWN);
        scene.idle(10);

        // 3x3x2 Heavy Tank Heater Core at (2..4, 2..3, 2..4)
        scene.world().showSection(util.select().fromTo(2, 2, 2, 4, 3, 4), Direction.DOWN);
        scene.idle(15);

        BlockPos coreCenter = util.grid().at(2, 2, 2);
        scene.overlay().showOutline(PonderPalette.RED, "heater_core", util.select().fromTo(2, 2, 2, 4, 3, 4), 80);
        scene.overlay().showText(80)
                .text("A 3x3 Heavy Tank multiblock (1 to 6 blocks tall) above 9 Blaze Burners forms a massive Heater Core.")
                .pointAt(util.vector().blockSurface(coreCenter, Direction.WEST))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(90);

        // Show surrounding pipes/snow area
        scene.world().showSection(util.select().fromTo(0, 1, 0, 6, 4, 6), Direction.UP);
        scene.idle(15);

        scene.overlay().showText(85)
                .text("Supply Water and fuel the 9 Blaze Burners below: the Heater Core boils Water into Hot Water while radiating intense ambient warmth that melts snow and protects nearby players from freezing! Taller cores expand the heating radius.")
                .pointAt(util.vector().topOf(util.grid().at(3, 3, 3)))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(95);

        scene.markAsFinished();
    }
}
