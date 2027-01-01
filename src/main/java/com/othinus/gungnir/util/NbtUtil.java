package com.othinus.gungnir.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.function.Consumer;

/**
 * 1.21.4 ItemStack 自定义数据组件（DataComponents.CUSTOM_DATA）辅助工具，
 * 用于替代 1.20.1 的 stack.getTag() / stack.getOrCreateTag()。
 */
public final class NbtUtil {

    private NbtUtil() {}

    public static CompoundTag getTag(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new CompoundTag();
        CustomData comp = stack.get(DataComponents.CUSTOM_DATA);
        return comp == null ? new CompoundTag() : comp.copyTag();
    }

    public static boolean hasTag(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.has(DataComponents.CUSTOM_DATA);
    }

    public static void updateTag(ItemStack stack, Consumer<CompoundTag> updater) {
        if (stack == null || stack.isEmpty()) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, updater);
    }

    public static int getInt(ItemStack stack, String key) {
        return getTag(stack).getInt(key);
    }

    public static void putInt(ItemStack stack, String key, int value) {
        updateTag(stack, tag -> tag.putInt(key, value));
    }

    public static long getLong(ItemStack stack, String key) {
        return getTag(stack).getLong(key);
    }

    public static void putLong(ItemStack stack, String key, long value) {
        updateTag(stack, tag -> tag.putLong(key, value));
    }

    public static boolean getBoolean(ItemStack stack, String key) {
        return getTag(stack).getBoolean(key);
    }

    public static void putBoolean(ItemStack stack, String key, boolean value) {
        updateTag(stack, tag -> tag.putBoolean(key, value));
    }

    public static String getString(ItemStack stack, String key) {
        return getTag(stack).getString(key);
    }

    public static void putString(ItemStack stack, String key, String value) {
        updateTag(stack, tag -> tag.putString(key, value));
    }
}
