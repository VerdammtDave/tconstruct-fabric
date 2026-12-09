package slimeknights.tconstruct.library.recipe;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import slimeknights.neo.neoforge.network.handling.IPayloadContext;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.network.TinkerNetwork;
import slimeknights.tconstruct.library.utils.FuelUtil;

import java.util.HashMap;
import java.util.Map;

/** Sends the burn times of solid fuels to clients, the book and recipe displays show them but a client cannot resolve them on its own */
public record SyncFuelTimesPacket(Map<Identifier,Integer> times) implements CustomPacketPayload {
  public static final Type<SyncFuelTimesPacket> TYPE = new Type<>(TConstruct.getResource("sync_fuel_times"));
  public static final StreamCodec<RegistryFriendlyByteBuf, SyncFuelTimesPacket> STREAM_CODEC = ByteBufCodecs.map(HashMap::new, Identifier.STREAM_CODEC, ByteBufCodecs.VAR_INT)
    .map(SyncFuelTimesPacket::new, packet -> new HashMap<>(packet.times))
    .mapStream(buf -> buf);

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }

  /** Runs on the client */
  public void handle(IPayloadContext context) {
    context.enqueueWork(() -> FuelUtil.setClientTimes(times));
  }

  /** Sends the burn times to the player */
  public static void sendTo(MinecraftServer server, ServerPlayer player) {
    TinkerNetwork.getInstance().sendTo(new SyncFuelTimesPacket(FuelUtil.collectTimes(server.overworld())), player);
  }
}
