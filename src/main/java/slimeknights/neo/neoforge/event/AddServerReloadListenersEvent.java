package slimeknights.neo.neoforge.event;

import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import slimeknights.neo.bus.api.Event;
import slimeknights.neo.fml.event.IModBusEvent;
import slimeknights.neo.neoforge.common.conditions.ICondition;

/** Lets mods add data pack reload listeners. Registration goes straight to Fabric's resource loader. */
public class AddServerReloadListenersEvent extends Event implements IModBusEvent {
  public void addListener(Identifier id, PreparableReloadListener listener) {
    // every listener gets the tag aware registry lookup of the reload before it parses data
    ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(id, new PreparableReloadListener() {
      @Override
      public CompletableFuture<Void> reload(SharedState state, Executor prepareExecutor, PreparationBarrier barrier, Executor applyExecutor) {
        slimeknights.mantle.util.JsonHelper.setReloadLookup(state.get(ResourceLoader.REGISTRY_LOOKUP_KEY));
        return listener.reload(state, prepareExecutor, barrier, applyExecutor);
      }

      @Override
      public void prepareSharedState(SharedState state) {
        listener.prepareSharedState(state);
      }

      @Override
      public String getName() {
        return listener.getName();
      }
    });
  }

  /** Adds a listener and passes it the registry lookup that is used for the reload before it starts */
  public void addListener(Identifier id, PreparableReloadListener listener, Consumer<HolderLookup.Provider> lookupConsumer) {
    addListener(id, new PreparableReloadListener() {
      @Override
      public CompletableFuture<Void> reload(SharedState state, Executor prepareExecutor, PreparationBarrier barrier, Executor applyExecutor) {
        lookupConsumer.accept(state.get(ResourceLoader.REGISTRY_LOOKUP_KEY));
        return listener.reload(state, prepareExecutor, barrier, applyExecutor);
      }

      @Override
      public void prepareSharedState(SharedState state) {
        listener.prepareSharedState(state);
      }

      @Override
      public String getName() {
        return listener.getName();
      }
    });
  }

  /** Context for evaluating load conditions while data loads; tags are read from the registries when asked */
  public ICondition.IContext getConditionContext() {
    return slimeknights.neo.neoforge.common.conditions.LiveConditionContext.INSTANCE;
  }
}
