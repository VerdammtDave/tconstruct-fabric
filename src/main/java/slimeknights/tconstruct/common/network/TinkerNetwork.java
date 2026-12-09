package slimeknights.tconstruct.common.network;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import slimeknights.neo.neoforge.network.event.RegisterPayloadHandlersEvent;
import slimeknights.neo.neoforge.network.registration.PayloadRegistrar;
import slimeknights.tconstruct.library.materials.definition.UpdateMaterialsPacket;
import slimeknights.tconstruct.library.materials.stats.UpdateMaterialStatsPacket;
import slimeknights.tconstruct.library.materials.traits.UpdateMaterialTraitsPacket;
import slimeknights.tconstruct.library.modifiers.UpdateModifiersPacket;
import slimeknights.tconstruct.library.tools.definition.UpdateToolDefinitionDataPacket;
import slimeknights.tconstruct.library.tools.layout.UpdateTinkerSlotLayoutsPacket;
import slimeknights.tconstruct.tables.network.StationTabPacket;
import slimeknights.tconstruct.tables.network.TinkerStationRenamePacket;
import slimeknights.tconstruct.tables.network.TinkerStationSelectionPacket;
import slimeknights.tconstruct.tables.network.UpdateCraftingRecipePacket;
import slimeknights.tconstruct.tables.network.UpdateModifierWorktableButtonsPacket;
import slimeknights.tconstruct.tables.network.UpdatePartBuilderButtonsPacket;
import slimeknights.tconstruct.tables.network.UpdateStationScreenPacket;
import slimeknights.tconstruct.tables.network.UpdateTinkerStationRecipePacket;
import slimeknights.tconstruct.tools.network.EntityMovementChangePacket;
import slimeknights.tconstruct.tools.network.InteractWithAirPacket;
import slimeknights.tconstruct.tools.network.SyncProjectileModifiersPacket;
import slimeknights.tconstruct.tools.network.TinkerControlPacket;

import javax.annotation.Nullable;

/**
 * Base network class for all tinkers logic, backed by Fabric networking.
 * <p>
 * In general, if you need to send packets you should use your own network class
 */
public class TinkerNetwork {
  private static TinkerNetwork instance = null;

  private TinkerNetwork() {
  }

  /** Gets the instance of the network */
  public static TinkerNetwork getInstance() {
    if (instance == null) {
      throw new IllegalStateException("Attempt to call network getInstance before network is setup");
    }
    return instance;
  }

  /** Called during mod construction to setup the network */
  public static void setup() {
    if (instance != null) {
      return;
    }
    instance = new TinkerNetwork();
  }

  /** Registers TConstruct custom payloads. */
  public static void registerPackets(RegisterPayloadHandlersEvent event) {
    PayloadRegistrar registrar = event.registrar("2");
    registrar.playToServer(slimeknights.mantle.network.packet.DropLecternBookPacket.TYPE, slimeknights.mantle.network.packet.DropLecternBookPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.mantle.network.packet.OpenLecternBookPacket.TYPE, slimeknights.mantle.network.packet.OpenLecternBookPacket.STREAM_CODEC, slimeknights.mantle.network.ClientPacketBridge::handle);
    registrar.playToClient(slimeknights.mantle.network.packet.OpenNamedBookPacket.TYPE, slimeknights.mantle.network.packet.OpenNamedBookPacket.STREAM_CODEC, slimeknights.mantle.network.ClientPacketBridge::handle);
    registrar.playToServer(slimeknights.mantle.network.packet.UpdateHeldPagePacket.TYPE, slimeknights.mantle.network.packet.UpdateHeldPagePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToServer(slimeknights.mantle.network.packet.UpdateInventoryPagePacket.TYPE, slimeknights.mantle.network.packet.UpdateInventoryPagePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToServer(slimeknights.mantle.network.packet.UpdateLecternPagePacket.TYPE, slimeknights.mantle.network.packet.UpdateLecternPagePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.tconstruct.library.recipe.SyncFuelTimesPacket.TYPE, slimeknights.tconstruct.library.recipe.SyncFuelTimesPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.tconstruct.library.recipe.SyncBookRecipesPacket.TYPE, slimeknights.tconstruct.library.recipe.SyncBookRecipesPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateMaterialsPacket.TYPE, UpdateMaterialsPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateMaterialStatsPacket.TYPE, UpdateMaterialStatsPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateMaterialTraitsPacket.TYPE, UpdateMaterialTraitsPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateModifiersPacket.TYPE, UpdateModifiersPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.tconstruct.library.modifiers.fluid.UpdateFluidEffectsPacket.TYPE, slimeknights.tconstruct.library.modifiers.fluid.UpdateFluidEffectsPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateToolDefinitionDataPacket.TYPE, UpdateToolDefinitionDataPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateTinkerSlotLayoutsPacket.TYPE, UpdateTinkerSlotLayoutsPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateNeighborsPacket.TYPE, UpdateNeighborsPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(SyncPersistentDataPacket.TYPE, SyncPersistentDataPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(EntityMovementChangePacket.TYPE, EntityMovementChangePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(SyncProjectileModifiersPacket.TYPE, SyncProjectileModifiersPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(InventorySlotSyncPacket.TYPE, InventorySlotSyncPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateCraftingRecipePacket.TYPE, UpdateCraftingRecipePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateModifierWorktableButtonsPacket.TYPE, UpdateModifierWorktableButtonsPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdatePartBuilderButtonsPacket.TYPE, UpdatePartBuilderButtonsPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateTinkerStationRecipePacket.TYPE, UpdateTinkerStationRecipePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(UpdateStationScreenPacket.TYPE, UpdateStationScreenPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.tconstruct.smeltery.network.FluidUpdatePacket.TYPE, slimeknights.tconstruct.smeltery.network.FluidUpdatePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.tconstruct.smeltery.network.FaucetActivationPacket.TYPE, slimeknights.tconstruct.smeltery.network.FaucetActivationPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.tconstruct.smeltery.network.ChannelFlowPacket.TYPE, slimeknights.tconstruct.smeltery.network.ChannelFlowPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.tconstruct.smeltery.network.StructureUpdatePacket.TYPE, slimeknights.tconstruct.smeltery.network.StructureUpdatePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.tconstruct.smeltery.network.StructureErrorPositionPacket.TYPE, slimeknights.tconstruct.smeltery.network.StructureErrorPositionPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToClient(slimeknights.tconstruct.smeltery.network.SmelteryTankUpdatePacket.TYPE, slimeknights.tconstruct.smeltery.network.SmelteryTankUpdatePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToServer(slimeknights.tconstruct.smeltery.network.SmelteryFluidClickedPacket.TYPE, slimeknights.tconstruct.smeltery.network.SmelteryFluidClickedPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToServer(StationTabPacket.TYPE, StationTabPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToServer(TinkerStationRenamePacket.TYPE, TinkerStationRenamePacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToServer(TinkerStationSelectionPacket.TYPE, TinkerStationSelectionPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToServer(TinkerControlPacket.TYPE, TinkerControlPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
    registrar.playToServer(InteractWithAirPacket.TYPE, InteractWithAirPacket.STREAM_CODEC, (payload, context) -> payload.handle(context));
  }

  /** Sends a vanilla packet to the given player */
  public void sendVanillaPacket(Entity player, Packet<?> packet) {
    if (player instanceof ServerPlayer serverPlayer) {
      serverPlayer.connection.send(packet);
    }
  }

  /** Sends a vanilla packet to the entity if it is a player */
  public void sendVanillaPacket(Packet<?> packet, Entity entity) {
    sendVanillaPacket(entity, packet);
  }

  /** Same as {@link #sendToClientsAround(Object, ServerLevel, BlockPos)}, but checks that the world is a serverworld */
  public void sendToClientsAround(Object msg, @Nullable LevelAccessor world, BlockPos position) {
    if (world instanceof ServerLevel server) {
      sendToClientsAround(msg, server, position);
    }
  }

  /** Sends a message to the server (client side only) */
  public void sendToServer(Object msg) {
    if (msg instanceof CustomPacketPayload payload) {
      net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(payload);
    }
  }

  /** Sends a message to the given player */
  public void sendTo(Object msg, ServerPlayer player) {
    if (msg instanceof CustomPacketPayload payload && !(player instanceof net.fabricmc.fabric.api.entity.FakePlayer)) {
      ServerPlayNetworking.send(player, payload);
    }
  }

  /** Sends a message to all clients around the given position */
  public void sendToClientsAround(Object msg, ServerLevel level, BlockPos position) {
    if (msg instanceof CustomPacketPayload payload) {
      for (ServerPlayer player : PlayerLookup.tracking(level, position)) {
        ServerPlayNetworking.send(player, payload);
      }
    }
  }

  /** Sends a packet to all entities tracking the given entity and the entity itself */
  public void sendToTrackingAndSelf(Object msg, Entity entity) {
    if (msg instanceof CustomPacketPayload payload) {
      for (ServerPlayer player : PlayerLookup.tracking(entity)) {
        ServerPlayNetworking.send(player, payload);
      }
      if (entity instanceof ServerPlayer self) {
        ServerPlayNetworking.send(self, payload);
      }
    }
  }

  /** Sends a packet to all entities tracking the given entity */
  public void sendToTracking(Object msg, Entity entity) {
    if (msg instanceof CustomPacketPayload payload) {
      for (ServerPlayer player : PlayerLookup.tracking(entity)) {
        ServerPlayNetworking.send(player, payload);
      }
    }
  }

  /** Sends a packet to the whole player list, or just the targeted player when given */
  public void sendToPlayerList(@Nullable ServerPlayer targetedPlayer, PlayerList playerList, Object msg) {
    if (targetedPlayer != null) {
      sendTo(msg, targetedPlayer);
    } else {
      for (ServerPlayer player : playerList.getPlayers()) {
        sendTo(msg, player);
      }
    }
  }
}
