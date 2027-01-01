package com.othinus.gungnir.screen;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.magic.MagicCoreInventory;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 「魔导核心匣」6 格专属槽位容器逻辑（支持 Shift 快速装卸与类型校验，仅允许放入魔法核心/卢恩石板）。
 */
public class MagicCoreScreenHandler extends AbstractContainerMenu {

    private final Container coreInventory;

    public MagicCoreScreenHandler(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(MagicCoreInventory.SLOT_COUNT));
    }

    public MagicCoreScreenHandler(int syncId, Inventory playerInventory, Container coreInventory) {
        super(GungnirMod.MAGIC_CORE_SCREEN_HANDLER, syncId);
        checkContainerSize(coreInventory, MagicCoreInventory.SLOT_COUNT);
        this.coreInventory = coreInventory;
        coreInventory.startOpen(playerInventory.player);

        // 顶部 6 格专属魔导核心槽位（居中横向排布）
        int startX = 35;
        int coreY = 26;
        for (int i = 0; i < MagicCoreInventory.SLOT_COUNT; i++) {
            this.addSlot(new Slot(coreInventory, i, startX + i * 18, coreY) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return MagicCoreInventory.isMagicCore(stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        // 玩家主背包 3×9
        int invY = 64;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
            }
        }

        // 玩家快捷栏 1×9
        int hotbarY = 122;
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, hotbarY));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasItem()) {
            ItemStack original = slot.getItem();
            newStack = original.copy();
            if (slotIndex < MagicCoreInventory.SLOT_COUNT) {
                if (!this.moveItemStackTo(original, MagicCoreInventory.SLOT_COUNT, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!MagicCoreInventory.isMagicCore(original)
                        || !this.moveItemStackTo(original, 0, MagicCoreInventory.SLOT_COUNT, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (original.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return newStack;
    }
}
