package com.othinus.gungnir.screen;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.magic.MagicCoreInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/**
 * 「魔导核心匣」6 格专属槽位容器逻辑（支持 Shift 快速装卸与类型校验，仅允许放入魔法核心/卢恩石板）。
 */
public class MagicCoreScreenHandler extends ScreenHandler {

    private final Inventory coreInventory;

    public MagicCoreScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(MagicCoreInventory.SLOT_COUNT));
    }

    public MagicCoreScreenHandler(int syncId, PlayerInventory playerInventory, Inventory coreInventory) {
        super(GungnirMod.MAGIC_CORE_SCREEN_HANDLER, syncId);
        checkSize(coreInventory, MagicCoreInventory.SLOT_COUNT);
        this.coreInventory = coreInventory;
        coreInventory.onOpen(playerInventory.player);

        // 顶部 6 格专属魔导核心槽位（居中横向排布）
        int startX = 35;
        int coreY = 26;
        for (int i = 0; i < MagicCoreInventory.SLOT_COUNT; i++) {
            this.addSlot(new Slot(coreInventory, i, startX + i * 18, coreY) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return MagicCoreInventory.isMagicCore(stack);
                }

                @Override
                public int getMaxItemCount() {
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
    public boolean canUse(PlayerEntity player) {
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasStack()) {
            ItemStack original = slot.getStack();
            newStack = original.copy();
            if (slotIndex < MagicCoreInventory.SLOT_COUNT) {
                if (!this.insertItem(original, MagicCoreInventory.SLOT_COUNT, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!MagicCoreInventory.isMagicCore(original)
                        || !this.insertItem(original, 0, MagicCoreInventory.SLOT_COUNT, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (original.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }
        }
        return newStack;
    }
}
