package com.bruno.ph_and_co.menu;

import com.bruno.ph_and_co.item.ModItems;
import com.bruno.ph_and_co.recipe.ChanceResult;
import com.bruno.ph_and_co.recipe.ModRecipes;
import com.bruno.ph_and_co.recipe.MortarRecipe;
import com.bruno.ph_and_co.recipe.MortarRecipeInput;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class MortarMenu extends AbstractContainerMenu {
    private final Container mortarInventory;
    public final ContainerData data;
    private final Player player;

    public int progress = 0;
    public int maxProgress = 20;
    private long lastTickTime = 0;
    @Nullable
    private ResourceLocation activeRecipeId = null;

    public MortarMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(8), new SimpleContainerData(2));
    }

    public MortarMenu(int containerId, Inventory playerInventory, Container mortarInventory, ContainerData data) {
        super(ModMenus.MORTAR_MENU.get(), containerId);
        this.mortarInventory = mortarInventory;
        this.data = data;
        this.player = playerInventory.player;

        checkContainerSize(mortarInventory, 8);
        mortarInventory.startOpen(this.player);

        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(mortarInventory, col + (row * 3), 20 + (col * 18), 17 + (row * 18)));
            }
        }


        for (int row = 0; row < 2; row++) {
            this.addSlot(new Slot(mortarInventory, 6 + row, 120, 29 + (row * 18)) {
                @Override
                public boolean mayPlace(@NotNull ItemStack stack) {
                    return false;
                }
            });
        }


        addPlayerInventory(playerInventory);
        addPlayerHotbar(playerInventory);
        this.addDataSlots(data);
    }


    public void tick() {
        if (this.player.level().isClientSide()) return;

        long currentTime = this.player.level().getGameTime();
        if (currentTime == this.lastTickTime) {
            return;
        }
        this.lastTickTime = currentTime;

        List<ItemStack> inputStacks = new ArrayList<>(6);
        for (int i = 0; i < 6; i++) inputStacks.add(this.slots.get(i).getItem());
        MortarRecipeInput recipeInput = new MortarRecipeInput(inputStacks);

        // Find the most specific matching recipe (most ingredient types / total required items first)
        Optional<RecipeHolder<MortarRecipe>> recipeOpt = this.player.level()
                .getRecipeManager()
                .getRecipesFor(ModRecipes.MORTAR_TYPE.get(), recipeInput, this.player.level())
                .stream()
                .max(Comparator.<RecipeHolder<MortarRecipe>>comparingInt(h -> h.value().ingredients().size())
                        .thenComparingInt(h -> h.value().ingredients().stream().mapToInt(SizedIngredient::count).sum()));

        if (recipeOpt.isPresent()) {
            RecipeHolder<MortarRecipe> holder = recipeOpt.get();
            MortarRecipe recipe = holder.value();

            if (!Objects.equals(this.activeRecipeId, holder.id())) {
                this.activeRecipeId = holder.id();
                this.progress = 0;
            }

            this.maxProgress = recipe.processTime();

            if (!canFitResult(recipe)) {
                this.data.set(0, this.progress);
                this.data.set(1, this.maxProgress);
                return;
            }

            this.progress++;

            this.data.set(0, this.progress);
            this.data.set(1, this.maxProgress);

            if (this.progress >= this.maxProgress) {
                craftItem(recipe);
                this.progress = 0;
                this.data.set(0, 0);
            }
        } else {
            this.activeRecipeId = null;
            this.progress = 0;
            this.data.set(0, 0);
            this.data.set(1, 20);
        }
    }


    private boolean canFitResult(MortarRecipe recipe) {
        ItemStack[] simOut = new ItemStack[]{
                this.slots.get(6).getItem().copy(),
                this.slots.get(7).getItem().copy()
        };

        for (ChanceResult chanceResult : recipe.results()) {
            ItemStack outputCopy = chanceResult.stack().copy();
            if (outputCopy.isEmpty()) continue;

            int remaining = outputCopy.getCount();
            for (int i = 1; i >= 0; i--) {
                ItemStack slotStack = simOut[i];
                if (slotStack.isEmpty()) {
                    int toPlace = Math.min(remaining, outputCopy.getMaxStackSize());
                    simOut[i] = outputCopy.copyWithCount(toPlace);
                    remaining -= toPlace;
                } else if (ItemStack.isSameItemSameComponents(slotStack, outputCopy)) {
                    int space = slotStack.getMaxStackSize() - slotStack.getCount();
                    if (space > 0) {
                        int toAdd = Math.min(remaining, space);
                        slotStack.grow(toAdd);
                        remaining -= toAdd;
                    }
                }
                if (remaining <= 0) break;
            }
            if (remaining > 0) return false;
        }
        return true;
    }

    private void craftItem(MortarRecipe recipe) {

        for (SizedIngredient sizedIng : recipe.ingredients()) {
            int remainingToConsume = sizedIng.count();
            for (int i = 0; i < 6; i++) {
                ItemStack slotStack = this.slots.get(i).getItem();
                if (!slotStack.isEmpty() && sizedIng.ingredient().test(slotStack)) {
                    int shrinkAmount = Math.min(remainingToConsume, slotStack.getCount());
                    slotStack.shrink(shrinkAmount);
                    remainingToConsume -= shrinkAmount;
                    if (remainingToConsume <= 0) break;
                }
            }
        }

        for (ChanceResult chanceResult : recipe.results()) {

            if (chanceResult.chance() < 1.0f && this.player.getRandom().nextFloat() >= chanceResult.chance()) {
                continue;
            }

            ItemStack outputCopy = chanceResult.stack().copy();
            int remaining = outputCopy.getCount();
            for (int i = 7; i >= 6 && remaining > 0; i--) {
                ItemStack outSlot = this.slots.get(i).getItem();
                if (outSlot.isEmpty()) {
                    int toPlace = Math.min(remaining, outputCopy.getMaxStackSize());
                    this.slots.get(i).set(outputCopy.copyWithCount(toPlace));
                    remaining -= toPlace;
                } else if (ItemStack.isSameItemSameComponents(outSlot, outputCopy)) {
                    int space = outSlot.getMaxStackSize() - outSlot.getCount();
                    if (space > 0) {
                        int toAdd = Math.min(remaining, space);
                        outSlot.grow(toAdd);
                        remaining -= toAdd;
                    }
                }
            }
        }

        this.player.level().playSound(null, this.player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);

    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().containerMenu instanceof MortarMenu mortarMenu) {
            mortarMenu.tick();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getMainHandItem().is(ModItems.MORTAR.get()) || player.getOffhandItem().is(ModItems.MORTAR.get());
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        this.clearContainer(player, this.mortarInventory);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack item_stack_1 = slot.getItem();
            itemstack = item_stack_1.copy();
            if (index < 8) {
                if (!this.moveItemStackTo(item_stack_1, 8, this.slots.size(), true)) return ItemStack.EMPTY;
            } else if (!this.moveItemStackTo(item_stack_1, 0, 6, false)) return ItemStack.EMPTY;
            if (item_stack_1.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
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
