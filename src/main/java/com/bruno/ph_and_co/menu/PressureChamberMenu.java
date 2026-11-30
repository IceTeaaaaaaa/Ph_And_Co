package com.bruno.ph_and_co.menu;

import com.bruno.ph_and_co.blockentity.HeavyTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PressureChamberMenu extends AbstractContainerMenu {
    private final Container chamberInventory;
    public final ContainerData data;
    @Nullable
    private final BlockPos controllerPos;

    public PressureChamberMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(2), new SimpleContainerData(10), null);
    }

    public PressureChamberMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, resolveClientContainer(playerInventory, extraData), new SimpleContainerData(10));
    }

    private static Container resolveClientContainer(Inventory playerInventory, @Nullable FriendlyByteBuf extraData) {
        if (extraData != null && extraData.readableBytes() >= 8) {
            BlockPos pos = extraData.readBlockPos();
            BlockEntity be = playerInventory.player.level().getBlockEntity(pos);
            if (be instanceof HeavyTankBlockEntity tankBe) {
                HeavyTankBlockEntity master = tankBe.getMasterControllerBE();
                return master != null ? master : tankBe;
            }
        }
        return new SimpleContainer(2);
    }

    public PressureChamberMenu(int containerId, Inventory playerInventory, Container chamberInventory, ContainerData data) {
        this(containerId, playerInventory, chamberInventory, data,
                (chamberInventory instanceof HeavyTankBlockEntity be) ? be.getBlockPos() : null);
    }

    public PressureChamberMenu(int containerId, Inventory playerInventory, Container chamberInventory, ContainerData data, @Nullable BlockPos controllerPos) {
        super(ModMenus.PRESSURE_CHAMBER_MENU.get(), containerId);
        this.chamberInventory = chamberInventory;
        this.data = data;
        this.controllerPos = controllerPos;

        checkContainerSize(chamberInventory, 2);
        checkContainerDataCount(data, 10);
        chamberInventory.startOpen(playerInventory.player);

        // Input slot
        this.addSlot(new Slot(chamberInventory, 0, 50, 34));

        // Output slot
        this.addSlot(new Slot(chamberInventory, 1, 112, 34) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });

        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);
        this.addDataSlots(data);
    }

    @Nullable
    public HeavyTankBlockEntity getControllerBE(Player player) {
        if (chamberInventory instanceof HeavyTankBlockEntity be) {
            HeavyTankBlockEntity master = be.getMasterControllerBE();
            return master != null ? master : be;
        }
        if (controllerPos != null && player.level().getBlockEntity(controllerPos) instanceof HeavyTankBlockEntity be) {
            HeavyTankBlockEntity master = be.getMasterControllerBE();
            return master != null ? master : be;
        }
        return null;
    }

    public int getProgress() {
        return data.get(0);
    }

    public int getMaxProgress() {
        return Math.max(1, data.get(1));
    }

    public int getCurrentTemp() {
        return data.get(2);
    }

    public int getTargetTemp() {
        return data.get(3);
    }

    public int getAmbientTemp() {
        return data.get(4);
    }

    public int getColdWaterAmount() {
        return data.get(5);
    }

    public int getHotWaterAmount() {
        return data.get(6);
    }

    public int getMoltenAmount() {
        return data.get(7);
    }

    public int getMoltenFluidTypeId() {
        return data.get(8);
    }

    public int getTankCapacity() {
        return Math.max(HeavyTankBlockEntity.CAPACITY_PER_BLOCK, data.get(9));
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (chamberInventory instanceof HeavyTankBlockEntity controller) {
            if (id == 6) {
                // Extract 1,000 mB of Molten Liquid into an Empty Bucket (cursor or player inventory)
                if (controller.moltenTank.getFluidAmount() >= 1000) {
                    int fluidId = controller.getMoltenFluidTypeId();
                    Item bucketItem = HeavyTankBlockEntity.getBucketForMoltenFluidId(fluidId);
                    if (bucketItem != null) {
                        ItemStack carried = this.getCarried();
                        if (carried.is(Items.BUCKET)) {
                            controller.moltenTank.drain(1000, IFluidHandler.FluidAction.EXECUTE);
                            if (carried.getCount() == 1) {
                                this.setCarried(new ItemStack(bucketItem));
                            } else {
                                carried.shrink(1);
                                ItemStack filled = new ItemStack(bucketItem);
                                if (!player.getInventory().add(filled)) {
                                    player.drop(filled, false);
                                }
                            }
                            player.level().playSound(null, controller.getBlockPos(), SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0f, 1.0f);
                            return true;
                        }
                        Inventory inv = player.getInventory();
                        for (int i = 0; i < inv.getContainerSize(); i++) {
                            ItemStack s = inv.getItem(i);
                            if (s.is(Items.BUCKET)) {
                                controller.moltenTank.drain(1000, IFluidHandler.FluidAction.EXECUTE);
                                s.shrink(1);
                                ItemStack filled = new ItemStack(bucketItem);
                                if (s.isEmpty()) {
                                    inv.setItem(i, filled);
                                } else if (!inv.add(filled)) {
                                    player.drop(filled, false);
                                }
                                player.level().playSound(null, controller.getBlockPos(), SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0f, 1.0f);
                                return true;
                            }
                        }
                    }
                }
                return false;
            } else if (id == 7) {
                // Shift-click on Molten Output Tank flushes/clears the molten tank
                if (!controller.moltenTank.isEmpty()) {
                    controller.moltenTank.setFluid(net.neoforged.neoforge.fluids.FluidStack.EMPTY);
                    controller.onFluidStackChanged();
                    player.level().playSound(null, controller.getBlockPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 1.2f);
                    return true;
                }
                return false;
            } else if (id >= 10 && id <= 82) {
                // Temperature slider: id = 10 + step (0..72), where each step = 25 °C (700..2500 °C)
                float desiredTemp = HeavyTankBlockEntity.MIN_PRESSURE_CHAMBER_TEMP + (id - 10) * 25.0f;
                controller.setTargetTemperature(desiredTemp);
                return true;
            } else if (id == 99) {
                // Reset all port modes to DEFAULT
                controller.resetAllPortModes();
                player.level().playSound(null, controller.getBlockPos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.6f, 1.0f);
                return true;
            } else if (id >= 100 && id < 200) {
                // Interactive 3D Chamber block click: cycle port mode for block at index (id - 100)
                int blockIdx = id - 100;
                List<BlockPos> memberPositions = controller.getMemberBlockPositions();
                if (blockIdx >= 0 && blockIdx < memberPositions.size()) {
                    BlockPos targetWorldPos = memberPositions.get(blockIdx);
                    controller.cyclePortMode(targetWorldPos);
                    player.level().playSound(null, targetWorldPos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.7f, 1.25f);
                    return true;
                }
                return false;
            }

            int delta = switch (id) {
                case 0 -> -100;
                case 1 -> -25;
                case 2 -> 25;
                case 3 -> 100;
                case 4 -> -500;
                case 5 -> 500;
                default -> 0;
            };
            if (delta != 0) {
                controller.adjustTargetTemperature(delta);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return chamberInventory.stillValid(player);
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        this.chamberInventory.stopOpen(player);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            itemstack = slotStack.copy();
            if (index < 2) {
                if (!this.moveItemStackTo(slotStack, 2, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(slotStack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
            if (slotStack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return itemstack;
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int l = 0; l < 9; ++l) {
                this.addSlot(new Slot(playerInventory, l + i * 9 + 9, 8 + l * 18, 84 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(Inventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 142));
        }
    }
}
