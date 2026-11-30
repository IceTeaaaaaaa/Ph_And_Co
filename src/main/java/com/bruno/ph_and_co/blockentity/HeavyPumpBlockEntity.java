package com.bruno.ph_and_co.blockentity;

import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.data.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class HeavyPumpBlockEntity extends PumpBlockEntity {

    public static final int EFFICIENCY_MULTIPLIER = 4;

    private Couple<Boolean> sidesToUpdate = Couple.create(() -> false);
    private boolean pressureUpdate;
    private int refreshCooldown = 0;

    public HeavyPumpBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.HEAVY_PUMP_BE.get(), pos, state);
    }

    public HeavyPumpBlockEntity(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
        super(typeIn, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide()) {
            return;
        }

        // Periodically refresh pressure so newly attached pipe segments immediately receive 4x range and 4x transfer speed
        if (Math.abs(getSpeed()) > 0) {
            if (refreshCooldown-- <= 0) {
                refreshCooldown = 20;
                for (boolean front : Iterate.trueAndFalse) {
                    Direction side = getSide(front);
                    distributeHeavyPressureTo(side);
                }
            }
        }

        for (boolean front : Iterate.trueAndFalse) {
            if (!sidesToUpdate.get(front)) {
                continue;
            }
            sidesToUpdate.set(front, false);
            distributeHeavyPressureTo(getSide(front));
        }

        if (pressureUpdate) {
            pressureUpdate = false;
            for (boolean front : Iterate.trueAndFalse) {
                distributeHeavyPressureTo(getSide(front));
            }
        }
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (Math.abs(previousSpeed) != Math.abs(getSpeed())) {
            pressureUpdate = true;
        }
    }

    @Override
    public void updatePipesOnSide(Direction side) {
        if (!isSideAccessible(side)) {
            return;
        }
        updatePipeNetwork(isFront(side));
        FluidTransportBehaviour pipe = getBehaviour(FluidTransportBehaviour.TYPE);
        if (pipe != null) {
            pipe.wipePressure();
        }
    }

    @Override
    protected void updatePipeNetwork(boolean front) {
        sidesToUpdate.set(front, true);
    }

    @Override
    public void updatePressureChange() {
        this.pressureUpdate = false;
        BlockPos frontPos = worldPosition.relative(getFront());
        BlockPos backPos = worldPosition.relative(getFront().getOpposite());
        FluidPropagator.propagateChangedPipe(level, frontPos, level.getBlockState(frontPos));
        FluidPropagator.propagateChangedPipe(level, backPos, level.getBlockState(backPos));

        FluidTransportBehaviour pipe = getBehaviour(FluidTransportBehaviour.TYPE);
        if (pipe != null) {
            pipe.wipePressure();
        }
        sidesToUpdate.forEach(b -> true);
        this.pressureUpdate = true;
    }

    protected void distributeHeavyPressureTo(Direction side) {
        if (level == null || getSpeed() == 0.0F) {
            return;
        }

        BlockState pumpState = getBlockState();
        if (!(pumpState.getBlock() instanceof PumpBlock)) {
            return;
        }

        int maxRange = FluidPropagator.getPumpRange() * EFFICIENCY_MULTIPLIER; // 64 blocks (4x Create's 16)
        float effectivePressure = Math.abs(getSpeed()) * EFFICIENCY_MULTIPLIER; // 4x flow rate per RPM

        List<Pair<Integer, BlockPos>> frontier = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        Map<FluidTransportBehaviour, Set<Direction>> pipeGraph = new HashMap<>();
        Set<FluidTransportBehaviour> validEndpoints = new HashSet<>();

        boolean inbound = isPullingOnSide(isFront(side));
        frontier.add(Pair.of(0, worldPosition));

        while (!frontier.isEmpty()) {
            Pair<Integer, BlockPos> entry = frontier.remove(0);
            int distance = entry.getFirst();
            BlockPos currentPos = entry.getSecond();

            if (!level.isLoaded(currentPos) || visited.contains(currentPos)) {
                continue;
            }
            visited.add(currentPos);

            BlockState currentState = level.getBlockState(currentPos);
            FluidTransportBehaviour pipe = currentPos.equals(worldPosition)
                    ? getBehaviour(FluidTransportBehaviour.TYPE)
                    : FluidPropagator.getPipe(level, currentPos);
            if (pipe == null) {
                continue;
            }

            for (Direction face : FluidPropagator.getPipeConnections(currentState, pipe)) {
                if (currentPos.equals(worldPosition) && face != side) {
                    continue;
                }
                BlockPos target = currentPos.relative(face);
                if (!level.isLoaded(target)) {
                    continue;
                }

                if (pipe.canHaveFlowToward(currentState, face)) {
                    BlockState targetState = level.getBlockState(target);
                    FluidTransportBehaviour targetPipe = FluidPropagator.getPipe(level, target);
                    if (targetPipe == null) {
                        validEndpoints.add(pipe);
                    } else if (distance < maxRange
                            && targetPipe.canHaveFlowToward(targetState, face.getOpposite())
                            && !visited.contains(target)) {
                        BlockEntity targetBe = level.getBlockEntity(target);
                        if (!(targetBe instanceof PumpBlockEntity)) {
                            pipeGraph.computeIfAbsent(pipe, k -> new HashSet<>()).add(face);
                            frontier.add(Pair.of(distance + 1, target));
                        }
                    }
                }
            }
        }

        Map<FluidTransportBehaviour, Float> reached = new HashMap<>();
        List<Pair<Float, FluidTransportBehaviour>> bfs = new ArrayList<>();
        FluidTransportBehaviour startPipe = getBehaviour(FluidTransportBehaviour.TYPE);
        if (startPipe == null) {
            return;
        }

        bfs.add(Pair.of(effectivePressure, startPipe));
        reached.put(startPipe, effectivePressure);

        while (!bfs.isEmpty()) {
            Pair<Float, FluidTransportBehaviour> current = bfs.remove(0);
            float pressure = current.getFirst();
            FluidTransportBehaviour pipe = current.getSecond();
            Set<Direction> edges = pipeGraph.get(pipe);
            if (edges == null || edges.isEmpty()) {
                continue;
            }

            List<Pair<Direction, FluidTransportBehaviour>> validBranches = new ArrayList<>();
            for (Direction face : edges) {
                BlockPos target = pipe.getPos().relative(face);
                FluidTransportBehaviour targetPipe = FluidPropagator.getPipe(level, target);
                if (targetPipe != null && canReachValidEndpoint(targetPipe, pipeGraph, validEndpoints, new HashSet<>())) {
                    validBranches.add(Pair.of(face, targetPipe));
                }
            }

            if (validBranches.isEmpty()) {
                continue;
            }

            float dividedPressure = pressure / (float) validBranches.size();
            for (Pair<Direction, FluidTransportBehaviour> branch : validBranches) {
                Direction face = branch.getFirst();
                FluidTransportBehaviour targetPipe = branch.getSecond();
                pipe.addPressure(face, inbound, dividedPressure);
                targetPipe.addPressure(face.getOpposite(), !inbound, dividedPressure);
                if (!reached.containsKey(targetPipe)) {
                    reached.put(targetPipe, dividedPressure);
                    bfs.add(Pair.of(dividedPressure, targetPipe));
                }
            }
        }

        // Also ensure direct endpoint connections on the pump itself get the 4x pressure
        if (validEndpoints.contains(startPipe)) {
            startPipe.addPressure(side, inbound, effectivePressure);
        }
    }

    private boolean canReachValidEndpoint(
            FluidTransportBehaviour current,
            Map<FluidTransportBehaviour, Set<Direction>> pipeGraph,
            Set<FluidTransportBehaviour> validEndpoints,
            Set<FluidTransportBehaviour> seen
    ) {
        if (validEndpoints.contains(current)) {
            return true;
        }
        if (!seen.add(current) || level == null) {
            return false;
        }
        Set<Direction> dirs = pipeGraph.get(current);
        if (dirs == null) {
            return false;
        }
        for (Direction face : dirs) {
            FluidTransportBehaviour next = FluidPropagator.getPipe(level, current.getPos().relative(face));
            if (next != null && canReachValidEndpoint(next, pipeGraph, validEndpoints, seen)) {
                return true;
            }
        }
        return false;
    }

    private Direction getFront() {
        BlockState blockState = getBlockState();
        if (blockState.getBlock() instanceof PumpBlock) {
            return blockState.getValue(PumpBlock.FACING);
        }
        return Direction.UP;
    }

    private Direction getSide(boolean front) {
        Direction f = getFront();
        return front ? f : f.getOpposite();
    }

    private boolean isFront(Direction side) {
        return side == getFront();
    }

    private boolean isPullingOnSide(boolean front) {
        return !front;
    }
}
