package slimeknights.neo.neoforge.network.registration;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import slimeknights.neo.neoforge.network.handling.IPayloadContext;
import slimeknights.neo.neoforge.network.handling.IPayloadHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Emulation of NeoForge's PayloadRegistrar on top of Fabric networking.
 * Server side receivers are registered immediately. Client receivers are collected in {@link #CLIENT_HANDLERS}
 * and wired by the client entry point, since client networking classes only exist in the client source set.
 */
public class PayloadRegistrar {
  /** A pending client side receiver, installed by the client entry point */
  public record ClientHandler<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type, IPayloadHandler<T> handler) {}

  public static final List<ClientHandler<?>> CLIENT_HANDLERS = new ArrayList<>();

  private final String version;

  public PayloadRegistrar(String version) {
    this.version = version;
  }

  public String version() {
    return version;
  }

  public <T extends CustomPacketPayload> PayloadRegistrar playToServer(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
    PayloadTypeRegistry.serverboundPlay().register(type, codec);
    ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.handle(payload, new ServerContext(context.player(), context.responseSender())));
    return this;
  }

  public <T extends CustomPacketPayload> PayloadRegistrar playToClient(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
    PayloadTypeRegistry.clientboundPlay().register(type, codec);
    CLIENT_HANDLERS.add(new ClientHandler<>(type, handler));
    return this;
  }

  public <T extends CustomPacketPayload> PayloadRegistrar playBidirectional(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, IPayloadHandler<T> handler) {
    playToServer(type, codec, handler);
    CLIENT_HANDLERS.add(new ClientHandler<>(type, handler));
    PayloadTypeRegistry.clientboundPlay().register(type, codec);
    return this;
  }

  /** Context for packets received on the server */
  private record ServerContext(ServerPlayer serverPlayer, net.fabricmc.fabric.api.networking.v1.PacketSender sender) implements IPayloadContext {
    @Override
    public Player player() {
      return serverPlayer;
    }

    @Override
    public PacketFlow flow() {
      return PacketFlow.SERVERBOUND;
    }

    @Override
    public void reply(CustomPacketPayload payload) {
      ServerPlayNetworking.send(serverPlayer, payload);
    }
  }
}
