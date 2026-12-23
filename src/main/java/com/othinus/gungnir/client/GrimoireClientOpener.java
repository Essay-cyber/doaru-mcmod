package com.othinus.gungnir.client;

import net.minecraft.client.MinecraftClient;

/**
 * 客户端打开引导书界面辅助类（与服务端 Item 逻辑隔离，防止专服类加载错误）。
 */
public final class GrimoireClientOpener {

    private GrimoireClientOpener() {}

    public static void openNorseGrimoire() {
        MinecraftClient.getInstance().setScreen(new NorseGrimoireScreen(0));
    }

    public static void openChristianGrimoire() {
        MinecraftClient.getInstance().setScreen(new NorseGrimoireScreen(1));
    }

    public static void openGoldenGrimoire() {
        MinecraftClient.getInstance().setScreen(new NorseGrimoireScreen(2));
    }
}
