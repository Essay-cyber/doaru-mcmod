package com.othinus.gungnir.platform;

import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.screen.MagicCoreScreenHandler;
import io.netty.buffer.Unpooled;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.ServiceLoader;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 极简零前置多加载器平台桥接 SPI（支持 Forge / NeoForge 共享 common 代码）。
 */
public interface PlatformServices {

    PlatformServices INSTANCE = load();

    static PlatformServices load() {
        return ServiceLoader.load(PlatformServices.class, PlatformServices.class.getClassLoader())
                .findFirst()
                .orElseGet(() -> {
                    for (String cls : new String[]{
                            "com.othinus.gungnir.forge.ForgePlatformServices",
                            "com.othinus.gungnir.neoforge.NeoForgePlatformServices"
                    }) {
                        try {
                            return (PlatformServices) Class.forName(cls).getDeclaredConstructor().newInstance();
                        } catch (Throwable ignored) {
                        }
                    }
                    throw new IllegalStateException("Failed to load PlatformServices implementation!");
                });
    }

    /** 服务端网络包处理器（在服务端主线程调用）。 */
    @FunctionalInterface
    interface ServerPacketHandler {
        void handle(MinecraftServer server, ServerPlayer player, FriendlyByteBuf buf);
    }

    /** 注册 C2S（客户端 -> 服务端）网络通道。 */
    void registerServerReceiver(ResourceLocation id, ServerPacketHandler handler);

    /** 注册 S2C（服务端 -> 客户端）网络通道（仅客户端调用）。 */
    void registerClientReceiver(ResourceLocation id, Consumer<FriendlyByteBuf> handler);

    /** 客户端向服务端发送字节流包。 */
    void sendToServer(ResourceLocation id, FriendlyByteBuf buf);

    /** 服务端向指定玩家发送字节流包。 */
    void sendToPlayer(ServerPlayer player, ResourceLocation id, FriendlyByteBuf buf);

    /** 构造各平台专属的 A.A.A. 鞘翅胸甲实现（Forge: IForgeItem 鞘翅接口 / NeoForge: 原生 GLIDER 组件）。 */
    AaaArmorItem createAaaArmorItem();

    /** 构造魔导核心匣 MenuType（在 Forge / NeoForge 端各自构造 MenuType）。 */
    MenuType<MagicCoreScreenHandler> createMagicCoreMenuType();

    /** 辅助方法：创建空 FriendlyByteBuf。 */
    static FriendlyByteBuf createBuf() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    /** 辅助方法：获取平台名称（"forge" / "neoforge"）。 */
    String getPlatformName();

    /** 是否已加载外部正版《拔刀剑：重锋 (SlashBlade: Resharped)》模组。 */
    default boolean isExternalSlashBladeLoaded() {
        return false;
    }

    /**
     * 若已加载正版拔刀剑，返回对应的原生 SlashBlade 名刀 ItemStack（如 gungnir:shichiten_shichitou）；
     * 否则原样返回模组内置的 fallback 武器。
     */
    default ItemStack resolveNamedSlashBlade(HolderLookup.Provider registries, String bladePath, ItemStack fallback) {
        return fallback;
    }

    /** 判断某 ItemStack 是否为正版拔刀剑形态的「科隆尊 · 火焰剑」（带有 gungnir:coronzon_abyss SE）。 */
    default boolean isExternalCoronzonBlade(ItemStack stack) {
        return false;
    }
}
