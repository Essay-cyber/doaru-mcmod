package com.othinus.gungnir.forge;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.platform.PlatformServices;
import com.othinus.gungnir.screen.MagicCoreScreenHandler;
import io.netty.buffer.Unpooled;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Forge 1.20.1 平台 SPI 实现：
 * 使用单一稳健 SimpleChannel 透传任意通道 ID + 字节流载荷，零通道冲突、双端全兼容。
 */
public final class ForgePlatformServices implements PlatformServices {

    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GungnirMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static final Map<ResourceLocation, ServerPacketHandler> SERVER_HANDLERS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Consumer<FriendlyByteBuf>> CLIENT_HANDLERS = new ConcurrentHashMap<>();
    private static boolean channelInitialized = false;

    public static void ensureChannelInit() {
        if (channelInitialized) return;
        channelInitialized = true;
        CHANNEL.registerMessage(0, RawPacket.class, RawPacket::encode, RawPacket::decode, RawPacket::handle);
    }

    @Override
    public void registerServerReceiver(ResourceLocation id, ServerPacketHandler handler) {
        ensureChannelInit();
        SERVER_HANDLERS.put(id, handler);
    }

    @Override
    public void registerClientReceiver(ResourceLocation id, Consumer<FriendlyByteBuf> handler) {
        ensureChannelInit();
        CLIENT_HANDLERS.put(id, handler);
    }

    @Override
    public void sendToServer(ResourceLocation id, FriendlyByteBuf buf) {
        ensureChannelInit();
        byte[] bytes = new byte[buf.readableBytes()];
        buf.getBytes(buf.readerIndex(), bytes);
        CHANNEL.sendToServer(new RawPacket(id, bytes));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, ResourceLocation id, FriendlyByteBuf buf) {
        ensureChannelInit();
        byte[] bytes = new byte[buf.readableBytes()];
        buf.getBytes(buf.readerIndex(), bytes);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RawPacket(id, bytes));
    }

    @Override
    public AaaArmorItem createAaaArmorItem() {
        return new ForgeAaaArmorItem();
    }

    @Override
    public MenuType<MagicCoreScreenHandler> createMagicCoreMenuType() {
        return new MenuType<>(MagicCoreScreenHandler::new, FeatureFlags.VANILLA_SET);
    }

    @Override
    public String getPlatformName() {
        return "forge";
    }

    @Override
    public boolean isExternalSlashBladeLoaded() {
        return ModList.get().isLoaded("slashblade");
    }

    @Override
    public ItemStack resolveNamedSlashBlade(HolderLookup.Provider registries, String bladePath, ItemStack fallback) {
        if (!isExternalSlashBladeLoaded()) return fallback;
        return com.othinus.gungnir.forge.compat.slashblade.ToaruSlashBladeCompat
                .resolveNamedBlade(registries, bladePath, fallback);
    }

    @Override
    public boolean isExternalCoronzonBlade(ItemStack stack) {
        if (!isExternalSlashBladeLoaded()) return false;
        return com.othinus.gungnir.forge.compat.slashblade.ToaruSlashBladeCompat
                .isCoronzonSlashBlade(stack);
    }

    public record RawPacket(ResourceLocation channelId, byte[] data) {
        static void encode(RawPacket pkt, FriendlyByteBuf out) {
            out.writeResourceLocation(pkt.channelId);
            out.writeByteArray(pkt.data);
        }

        static RawPacket decode(FriendlyByteBuf in) {
            ResourceLocation id = in.readResourceLocation();
            byte[] bytes = in.readByteArray();
            return new RawPacket(id, bytes);
        }

        static void handle(RawPacket pkt, Supplier<NetworkEvent.Context> ctxSup) {
            NetworkEvent.Context ctx = ctxSup.get();
            NetworkDirection dir = ctx.getDirection();
            ctx.enqueueWork(() -> {
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(pkt.data));
                try {
                    if (dir == NetworkDirection.PLAY_TO_SERVER) {
                        ServerPlayer sp = ctx.getSender();
                        if (sp != null) {
                            ServerPacketHandler handler = SERVER_HANDLERS.get(pkt.channelId);
                            if (handler != null) {
                                MinecraftServer server = sp.getServer();
                                handler.handle(server, sp, buf);
                            }
                        }
                    } else if (dir == NetworkDirection.PLAY_TO_CLIENT) {
                        Consumer<FriendlyByteBuf> handler = CLIENT_HANDLERS.get(pkt.channelId);
                        if (handler != null) {
                            handler.accept(buf);
                        }
                    }
                } finally {
                    buf.release();
                }
            });
            ctx.setPacketHandled(true);
        }
    }
}
