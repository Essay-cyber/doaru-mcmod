package com.othinus.gungnir.client;

import com.othinus.gungnir.GungnirMod;
import net.minecraft.client.Minecraft;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 客户端「魔法特效增强」全局配置管理器：
 * - 默认关闭（标准模式），随时按 [O] 键或在模组配置/魔导核心匣/引导书中热切换，无需重启游戏；
 * - 配置持久化保存在 .minecraft/config/gungnir-vfx.properties。
 */
public final class VfxConfig {

    private static final String KEY_ENHANCED = "enhanced_vfx";
    private static volatile boolean enhancedVfx = false;
    private static boolean loaded = false;

    private VfxConfig() {}

    public static boolean isEnhanced() {
        if (!loaded) {
            load();
        }
        return enhancedVfx;
    }

    public static void setEnhanced(boolean enabled) {
        enhancedVfx = enabled;
        loaded = true;
        save();
    }

    public static boolean toggleEnhanced() {
        boolean next = !isEnhanced();
        setEnhanced(next);
        return next;
    }

    private static Path configPath() {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config")
                .resolve("gungnir-vfx.properties");
    }

    public static synchronized void load() {
        loaded = true;
        Path path = configPath();
        if (!Files.exists(path)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
            enhancedVfx = Boolean.parseBoolean(props.getProperty(KEY_ENHANCED, "false").trim());
        } catch (Throwable t) {
            enhancedVfx = false;
            GungnirMod.LOGGER.warn("读取特效增强配置失败，已回退默认关闭: {}", t.getMessage());
        }
    }

    public static synchronized void save() {
        Path path = configPath();
        Properties props = new Properties();
        props.setProperty(KEY_ENHANCED, Boolean.toString(enhancedVfx));
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                props.store(out, "Toaru: Phases & Magic - Enhanced VFX Config (enhanced_vfx=true/false)");
            }
        } catch (Throwable t) {
            GungnirMod.LOGGER.warn("保存特效增强配置失败: {}", t.getMessage());
        }
    }
}
