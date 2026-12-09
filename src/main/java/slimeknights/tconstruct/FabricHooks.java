package slimeknights.tconstruct;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import slimeknights.neo.neoforge.common.CommonHooks;
import slimeknights.neo.neoforge.common.NeoForge;
import slimeknights.neo.neoforge.event.OnDatapackSyncEvent;
import slimeknights.neo.neoforge.event.entity.EntityJoinLevelEvent;
import slimeknights.neo.neoforge.event.entity.player.PlayerEvent;
import slimeknights.neo.neoforge.event.entity.player.PlayerInteractEvent;
import slimeknights.neo.neoforge.event.level.block.BreakBlockEvent;
import slimeknights.neo.neoforge.event.server.ServerStartedEvent;
import slimeknights.neo.neoforge.event.server.ServerStoppedEvent;
import slimeknights.neo.neoforge.event.server.ServerStoppingEvent;
import slimeknights.neo.neoforge.event.tick.PlayerTickEvent;
import slimeknights.neo.neoforge.network.PacketDistributor;
import slimeknights.neo.neoforge.server.ServerLifecycleHooks;

/** Connects Fabric callbacks to the emulated NeoForge event bus. Mixins (see the mixin package) cover what Fabric API has no callback for. */
final class FabricHooks {
  private FabricHooks() {}

  static void register() {
    // server lifecycle
    ServerLifecycleEvents.SERVER_STARTING.register(server -> {
      ServerLifecycleHooks.setCurrentServer(server);
      PacketDistributor.setServer(server);
    });
    ServerLifecycleEvents.SERVER_STARTED.register(server -> NeoForge.EVENT_BUS.post(new ServerStartedEvent(server)));
    ServerLifecycleEvents.SERVER_STOPPING.register(server -> NeoForge.EVENT_BUS.post(new ServerStoppingEvent(server)));
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
      NeoForge.EVENT_BUS.post(new ServerStoppedEvent(server));
      ServerLifecycleHooks.setCurrentServer(null);
    });
    // recipe caches must be empty before the new recipes register themselves while they are parsed
    ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, resourceManager) -> slimeknights.tconstruct.common.recipe.RecipeCacheInvalidator.reload(false));
    // fired for a joining player and for every player after a reload
    ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) ->
      NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(player.level().getServer().getPlayerList(), player)));

    // tags: TinkerTags and Mantle's tag preference listen for this
    net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents.TAGS_LOADED.register((registries, client) ->
      NeoForge.EVENT_BUS.post(new slimeknights.neo.neoforge.event.TagsUpdatedEvent(registries, client)));

    // players
    ServerPlayerEvents.JOIN.register(player -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player)));
    ServerPlayerEvents.JOIN.register(player -> slimeknights.tconstruct.library.recipe.SyncBookRecipesPacket.sendTo(player.level().getServer(), player));
    ServerPlayerEvents.JOIN.register(player -> slimeknights.tconstruct.library.recipe.SyncFuelTimesPacket.sendTo(player.level().getServer(), player));
    ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
      if (success) {
        server.getPlayerList().getPlayers().forEach(player -> slimeknights.tconstruct.library.recipe.SyncBookRecipesPacket.sendTo(server, player));
        server.getPlayerList().getPlayers().forEach(player -> slimeknights.tconstruct.library.recipe.SyncFuelTimesPacket.sendTo(server, player));
      }
    });
    ServerPlayerEvents.LEAVE.register(player -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(player)));
    ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> NeoForge.EVENT_BUS.post(new PlayerEvent.Clone(newPlayer, oldPlayer, !alive)));
    ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(newPlayer, false)));
    ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) ->
      NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(player, origin.dimension(), destination.dimension())));
    ServerTickEvents.END_SERVER_TICK.register(server -> {
      slimeknights.tconstruct.common.DeferredTasks.run();
      for (var player : server.getPlayerList().getPlayers()) {
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
      }
    });
    EntityTrackingEvents.START_TRACKING.register((entity, player) -> NeoForge.EVENT_BUS.post(new PlayerEvent.StartTracking(player, entity)));
    EntityTrackingEvents.STOP_TRACKING.register((entity, player) -> NeoForge.EVENT_BUS.post(new PlayerEvent.StopTracking(player, entity)));
    ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> NeoForge.EVENT_BUS.post(new EntityJoinLevelEvent(entity, level, false)));

    // block interaction
    AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
      BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), direction, pos, false);
      PlayerInteractEvent.LeftClickBlock event = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(player, hand, pos, direction,
        PlayerInteractEvent.LeftClickBlock.Action.START, hit, TriState.DEFAULT, TriState.DEFAULT));
      return event.isCanceled() ? InteractionResult.FAIL : InteractionResult.PASS;
    });
    // NeoForge's onItemUseFirst item hook: modifiable tools get the first chance on a block, before the block reacts
    UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
      var stack = player.getItemInHand(hand);
      if (!player.isSpectator() && stack.getItem() instanceof slimeknights.tconstruct.library.tools.item.ModifiableItem tool) {
        InteractionResult result = tool.onItemUseFirst(stack, new net.minecraft.world.item.context.UseOnContext(player, hand, hit));
        if (result != InteractionResult.PASS) {
          return result;
        }
      }
      return InteractionResult.PASS;
    });
    UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
      PlayerInteractEvent.RightClickBlock event = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, hand, hit.getBlockPos(), hit.getDirection(), hit, TriState.DEFAULT, TriState.DEFAULT));
      if (event.isCanceled()) {
        InteractionResult result = event.getCancellationResult();
        return result == null ? InteractionResult.SUCCESS : result;
      }
      return InteractionResult.PASS;
    });
    // vanilla block breaking; tool harvesting posts the event itself through CommonHooks, which guards against firing twice
    PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
      if (CommonHooks.isFiringBlockBreak()) {
        return true;
      }
      return !NeoForge.EVENT_BUS.post(new BreakBlockEvent(level, pos, state, player)).isCanceled();
    });
  }
}
