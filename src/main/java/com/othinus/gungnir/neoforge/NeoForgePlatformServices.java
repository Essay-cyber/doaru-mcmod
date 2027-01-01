package com.othinus.gungnir.neoforge;

import com.othinus.gungnir.GungnirMod;
import com.othinus.gungnir.item.AaaArmorItem;
import com.othinus.gungnir.platform.PlatformServices;
import com.othinus.gungnir.screen.MagicCoreScreenHandler;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * NeoForge 1.21.4 平台 SPI 实现：
 * 使用单一稳健 CustomPacketPayload 透传任意通道 ID + 字节流载荷，零通道冲突、双端全兼容。
 */
public final class NeoForgePlatformServices implements PlatformServices {

    private static final Map<ResourceLocation, ServerPacketHandler> SERVER_HANDLERS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Consumer<FriendlyByteBuf>> CLIENT_HANDLERS = new ConcurrentHashMap<>();

    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playBidirectional(
                RawPayload.TYPE,
                RawPayload.STREAM_CODEC,
                new DirectionalPayloadHandler<>(
                        NeoForgePlatformServices::handleClient,
                        NeoForgePlatformServices::handleServer
                )
        );
    }

    @Override
    public void registerServerReceiver(ResourceLocation id, ServerPacketHandler handler) {
        SERVER_HANDLERS.put(id, handler);
    }

    @Override
    public void registerClientReceiver(ResourceLocation id, Consumer<FriendlyByteBuf> handler) {
        CLIENT_HANDLERS.put(id, handler);
    }

    @Override
    public void sendToServer(ResourceLocation id, FriendlyByteBuf buf) {
        byte[] bytes = new byte[buf.readableBytes()];
        buf.getBytes(buf.readerIndex(), bytes);
        PacketDistributor.sendToServer(new RawPayload(id, bytes));
    }

    @Override
    public void sendToPlayer(ServerPlayer player, ResourceLocation id, FriendlyByteBuf buf) {
        byte[] bytes = new byte[buf.readableBytes()];
        buf.getBytes(buf.readerIndex(), bytes);
        PacketDistributor.sendToPlayer(player, new RawPayload(id, bytes));
    }

    @Override
    public AaaArmorItem createAaaArmorItem() {
        return new AaaArmorItem();
    }

    @Override
    public MenuType<MagicCoreScreenHandler> createMagicCoreMenuType() {
        return new MenuType<>(MagicCoreScreenHandler::new, FeatureFlags.VANILLA_SET);
    }

    @Override
    public String getPlatformName() {
        return "neoforge";
    }

    private static void handleServer(RawPayload pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(pkt.data()));
                try {
                    ServerPacketHandler handler = SERVER_HANDLERS.get(pkt.channelId());
                    if (handler != null) {
                        handler.handle(sp.getServer(), sp, buf);
                    }
                } finally {
                    buf.release();
                }
            }
        });
    }

    private static void handleClient(RawPayload pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(pkt.data()));
            try {
                Consumer<FriendlyByteBuf> handler = CLIENT_HANDLERS.get(pkt.channelId());
                if (handler != null) {
                    handler.accept(buf);
                }
            } finally {
                buf.release();
            }
        });
    }

    public record RawPayload(ResourceLocation channelId, byte[] data) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<RawPayload> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(GungnirMod.MOD_ID, "main"));

        public static final StreamCodec<FriendlyByteBuf, RawPayload> STREAM_CODEC = StreamCodec.of(
                (out, pkt) -> {
                    out.writeResourceLocation(pkt.channelId());
                    out.writeByteArray(pkt.data());
                },
                in -> new RawPayload(in.readResourceLocation(), in.readByteArray())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
