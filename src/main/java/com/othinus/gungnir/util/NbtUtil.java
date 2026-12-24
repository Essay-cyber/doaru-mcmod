package com.othinus.gungnir.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;

import java.util.function.Consumer;

/**
 * 1.21.4 ItemStack 自定义数据组件（DataComponentTypes.CUSTOM_DATA）辅助工具，
 * 用于替代 1.20.1 的 stack.getNbt() / stack.getOrCreateNbt()。
 */
public final class NbtUtil {

    private NbtUtil() {}

    /**
     * 获取 ItemStack 上自定义 NBT 的副本（只读安全；不存在时返回空 NbtCompound）。
     */
    public static NbtCompound getNbt(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new NbtCompound();
        NbtComponent comp = stack.get(DataComponentTypes.CUSTOM_DATA);
        return comp == null ? new NbtCompound() : comp.copyNbt();
    }

    /**
     * 判断 ItemStack 是否带有自定义数据组件。
     */
    public static boolean hasNbt(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.contains(DataComponentTypes.CUSTOM_DATA);
    }

    /**
     * 修改并写回 ItemStack 的自定义 NBT 数据。
     */
    public static void updateNbt(ItemStack stack, Consumer<NbtCompound> updater) {
        if (stack == null || stack.isEmpty()) return;
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, updater);
    }

    public static int getInt(ItemStack stack, String key) {
        return getNbt(stack).getInt(key);
    }

    public static void putInt(ItemStack stack, String key, int value) {
        updateNbt(stack, nbt -> nbt.putInt(key, value));
    }

    public static boolean getBoolean(ItemStack stack, String key) {
        return getNbt(stack).getBoolean(key);
    }

    public static void putBoolean(ItemStack stack, String key, boolean value) {
        updateNbt(stack, nbt -> nbt.putBoolean(key, value));
    }

    public static String getString(ItemStack stack, String key) {
        return getNbt(stack).getString(key);
    }

    public static void putString(ItemStack stack, String key, String value) {
        updateNbt(stack, nbt -> nbt.putString(key, value));
    }
}
