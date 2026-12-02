package com.tero.teromod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;

/** One slot for the Abyssal Sigil. Placing it starts the ritual and closes the screen. */
public class DragonAltarMenu extends AbstractContainerMenu {
    public static final int GUI_WIDTH = 176;
    public static final int GUI_HEIGHT = 222;
    private final Container container = new SimpleContainer(1);
    private final BlockPos pos;
    private boolean triggered;

    public DragonAltarMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    public DragonAltarMenu(int id, Inventory inventory, BlockPos pos) {
        super(ModMenus.DRAGON_ALTAR.get(), id);
        this.pos = pos;
        this.playerRef = inventory.player;
        addSlot(new Slot(container, 0, 80, 108) {
            @Override
            public boolean mayPlace(@NonNull ItemStack stack) {
                return stack.is(ModItems.ABYSSAL_SIGIL.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 140 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 198));
        }
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (triggered || !(inventoryPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (!container.getItem(0).is(ModItems.ABYSSAL_SIGIL.get())) {
            return;
        }
        triggered = true;
        if (player.level().getBlockEntity(pos) instanceof DragonAltarBlockEntity altar && altar.beginSummon(player)) {
            container.setItem(0, ItemStack.EMPTY);
            player.closeContainer();
        } else {
            triggered = false;
            {
                ItemStack returned = container.removeItemNoUpdate(0);
                if (!returned.isEmpty() && !player.getInventory().add(returned) && player.level() instanceof net.minecraft.server.level.ServerLevel serverlevel)  {
                    player.spawnAtLocation(serverlevel, returned);
                }
            }
        }
    }

    private final Player playerRef;

    private Player inventoryPlayer() {
        return playerRef;
    }

    @Override
    public @NonNull ItemStack quickMoveStack(@NonNull Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (slotIndex == 0) {
            if (!moveItemStackTo(stack, 1, 37, true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return original;
    }

    @Override
    public void removed(@NonNull Player player) {
        super.removed(player);
        this.clearContainer(player, container);
    }

    @Override
    public boolean stillValid(@NonNull Player player) {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0
                && player.level().getBlockState(pos).is(ModBlocks.DRAGON_ALTAR.get());
    }
}
